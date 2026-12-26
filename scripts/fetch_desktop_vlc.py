#!/usr/bin/env python3
"""
Подготавливает встроенные бинарники libVLC 3 (libvlc, libvlccore, plugins/)
в desktopApp/vlc-resources/<target>/vlc/ для Compose Desktop appResourcesRootDir.

Использование:
  python3 scripts/fetch_desktop_vlc.py              # автоопределение ОС и архитектуры
  python3 scripts/fetch_desktop_vlc.py --from-system # копировать из системного VLC (macOS/Linux)
"""

import argparse
import os
import platform
import shutil
import subprocess
import sys
import tempfile
import urllib.request
import zipfile
from pathlib import Path

VLC_VERSION = "3.0.21"
REPO_ROOT = Path(__file__).resolve().parent.parent
RESOURCES_ROOT = REPO_ROOT / "desktopApp" / "vlc-resources"


def detect_target() -> str:
    sys_name = platform.system().lower()
    machine = platform.machine().lower()
    is_arm64 = machine in ("arm64", "aarch64")
    if sys_name == "darwin":
        return "macos-arm64" if is_arm64 else "macos-x64"
    if sys_name == "windows":
        return "windows-x64"
    if sys_name == "linux":
        return "linux-arm64" if is_arm64 else "linux-x64"
    raise SystemExit(f"Unsupported platform: {sys_name} / {machine}")


def download_file(url: str, dest: Path) -> None:
    print(f"Downloading {url} -> {dest}")
    req = urllib.request.Request(url, headers={"User-Agent": "YummyTV-Build/1.0"})
    with urllib.request.urlopen(req, timeout=180) as resp, dest.open("wb") as out:
        shutil.copyfileobj(resp, out)


def copy_macos_vlc(macos_dir: Path, target_dir: Path) -> None:
    lib_src = macos_dir / "lib"
    plugins_src = macos_dir / "plugins"
    if not (lib_src / "libvlc.dylib").exists() or not plugins_src.is_dir():
        raise SystemExit(f"Invalid macOS VLC layout in {macos_dir}")

    if target_dir.exists():
        shutil.rmtree(target_dir)
    lib_dst = target_dir / "lib"
    lib_dst.mkdir(parents=True, exist_ok=True)
    for item in lib_src.iterdir():
        if item.name.startswith(("libvlc.", "libvlccore.")) and item.suffix == ".dylib":
            shutil.copy2(item, lib_dst / item.name, follow_symlinks=True)
    shutil.copytree(plugins_src, target_dir / "plugins", symlinks=False)
    print(f"Prepared macOS libVLC in {target_dir}")


def prepare_macos(target: str, from_system: bool) -> None:
    target_dir = RESOURCES_ROOT / target / "vlc"
    system_macos = Path("/Applications/VLC.app/Contents/MacOS")
    if from_system and system_macos.is_dir():
        copy_macos_vlc(system_macos, target_dir)
        return

    arch_suffix = "arm64" if target == "macos-arm64" else "intel64"
    url = f"https://get.videolan.org/vlc/{VLC_VERSION}/macosx/vlc-{VLC_VERSION}-{arch_suffix}.dmg"
    with tempfile.TemporaryDirectory() as tmp:
        dmg_path = Path(tmp) / f"vlc-{VLC_VERSION}-{arch_suffix}.dmg"
        mount_point = Path(tmp) / "mnt"
        mount_point.mkdir()
        download_file(url, dmg_path)
        subprocess.run(
            ["hdiutil", "attach", "-nobrowse", "-readonly", "-mountpoint", str(mount_point), str(dmg_path)],
            check=True,
        )
        try:
            copy_macos_vlc(mount_point / "VLC.app" / "Contents" / "MacOS", target_dir)
        finally:
            subprocess.run(["hdiutil", "detach", str(mount_point), "-force"], check=False)


def prepare_windows(target: str) -> None:
    target_dir = RESOURCES_ROOT / target / "vlc"
    url = f"https://get.videolan.org/vlc/{VLC_VERSION}/win64/vlc-{VLC_VERSION}-win64.zip"
    with tempfile.TemporaryDirectory() as tmp:
        zip_path = Path(tmp) / f"vlc-{VLC_VERSION}-win64.zip"
        download_file(url, zip_path)
        if target_dir.exists():
            shutil.rmtree(target_dir)
        target_dir.mkdir(parents=True, exist_ok=True)
        with zipfile.ZipFile(zip_path) as zf:
            prefix = f"vlc-{VLC_VERSION}/"
            for info in zf.infolist():
                if info.is_dir() or not info.filename.startswith(prefix):
                    continue
                rel = info.filename[len(prefix):]
                if rel in ("libvlc.dll", "libvlccore.dll") or rel.startswith("plugins/"):
                    out_path = target_dir / rel
                    out_path.parent.mkdir(parents=True, exist_ok=True)
                    with zf.open(info) as src, out_path.open("wb") as dst:
                        shutil.copyfileobj(src, dst)
    print(f"Prepared Windows libVLC in {target_dir}")


def prepare_linux(target: str) -> None:
    target_dir = RESOURCES_ROOT / target / "vlc"
    lib_candidates = [
        Path("/usr/lib/x86_64-linux-gnu"),
        Path("/usr/lib/aarch64-linux-gnu"),
        Path("/usr/lib64"),
        Path("/usr/lib"),
    ]
    lib_src = next((d for d in lib_candidates if (d / "libvlc.so.5").exists() or (d / "libvlc.so").exists()), None)
    if lib_src is None:
        raise SystemExit("System libvlc not found. Install libvlc5 and vlc-plugin-base first.")
    plugins_src = lib_src / "vlc" / "plugins"
    if not plugins_src.is_dir():
        raise SystemExit(f"VLC plugins directory not found at {plugins_src}")

    if target_dir.exists():
        shutil.rmtree(target_dir)
    lib_dst = target_dir / "lib"
    lib_dst.mkdir(parents=True, exist_ok=True)
    for pattern in ("libvlc.so*", "libvlccore.so*"):
        for item in lib_src.glob(pattern):
            if item.is_file():
                shutil.copy2(item, lib_dst / item.name, follow_symlinks=True)
    shutil.copytree(plugins_src, target_dir / "plugins", symlinks=False)
    print(f"Prepared Linux libVLC in {target_dir}")


def main() -> None:
    parser = argparse.ArgumentParser(description="Fetch libVLC runtime for Desktop packaging.")
    parser.add_argument("--target", default=None, help="Target platform (macos-arm64, macos-x64, windows-x64, linux-x64)")
    parser.add_argument("--from-system", action="store_true", help="Copy from installed system VLC if available")
    args = parser.parse_args()

    target = args.target or detect_target()
    if target.startswith("macos-"):
        prepare_macos(target, from_system=args.from_system)
    elif target.startswith("windows-"):
        prepare_windows(target)
    elif target.startswith("linux-"):
        prepare_linux(target)
    else:
        raise SystemExit(f"Unknown target: {target}")


if __name__ == "__main__":
    main()
