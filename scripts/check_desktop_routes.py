"""Compare explicit Navigation 3 registrations by key, independent of screen filenames."""

from pathlib import Path
import re

FEATURE = Path(__file__).resolve().parents[1] / "feature"
ENTRY = re.compile(r"^\s*entry\s*<\s*([\w.]+)\s*>", re.MULTILINE)


def registrations(directory: Path) -> set[str]:
    return {
        key
        for source in directory.rglob("*.kt")
        for key in ENTRY.findall(source.read_text(encoding="utf-8"))
    }


def main() -> None:
    mobile = set()
    desktop = set()
    for feature in sorted(FEATURE.iterdir()):
        if not feature.is_dir():
            continue
        android_keys = registrations(feature / "ui-mobile/src/main")
        desktop_keys = registrations(feature / "ui-desktop/src/main")
        print(f"{feature.name:20} {len(android_keys):2} {len(desktop_keys):2}")
        mobile.update(android_keys)
        desktop.update(desktop_keys)

    shared = registrations(FEATURE / "commonScreen/presentation/src/androidMain")
    shared.update(registrations(FEATURE / "update/ui-common-android/src/main"))
    if not mobile or not shared or not desktop:
        raise SystemExit("No entries found for a source set. Check the source paths and Navigation DSL.")
    print(f"Mobile: {len(mobile)}, shared Android: {len(shared)}, Desktop: {len(desktop)}")
    expected = mobile | shared
    print("Desktop only:", sorted(desktop - expected))
    print("Android only:", sorted(expected - desktop))
    missing = expected - desktop - {"PlayerSetupDestination"}
    if missing:
        raise SystemExit(f"Missing Desktop entries: {sorted(missing)}")


if __name__ == "__main__":
    main()
