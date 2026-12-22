"""Check KMP source and Gradle boundaries without requiring an Android SDK."""

import os
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PACKAGE = re.compile(r"^package\s+([\w.]+)", re.MULTILINE)
PLATFORM = re.compile(r"^import\s+(?:java|javax|android|platform|kotlinx\.cinterop)\.", re.MULTILINE)
PROJECT = re.compile(r'project\(\s*"(:[\w:-]+)"\s*\)')
CROSS_SRCDIR = re.compile(r'srcDir\(\s*"\.\./(?!config/kmp-tests\b)')
DATA_IMPORT = re.compile(r"^import su\.afk\.yummy\.tv\.data\.", re.MULTILINE)


DESKTOP_BUSINESS_IMPORT = re.compile(
    r"^import (?:su\.afk\.yummy\.tv\.domain\.[\w.]+\.(?:usecase|repository)\.|java\.net\.HttpURLConnection\b)",
    re.MULTILINE,
)


def check_source(path):
    text = (ROOT / path).read_text(encoding="utf-8")
    package = PACKAGE.search(text)
    if not package or not re.match(r"su\.afk\.yummy\.tv(?:\.|$)", package[1]):
        yield "expected package under su.afk.yummy.tv"
    if "commonMain" in path.parts or "commonTest" in path.parts:
        if PLATFORM.search(text):
            yield "platform import in common code"
    if path.parts[0] == "feature":
        layer = path.parts[2]
        if layer.startswith("ui-") or layer in {"domain", "presentation", "api"}:
            if DATA_IMPORT.search(text):
                yield "feature data implementation outside data layer"
        if layer == "ui-desktop" and package:
            feature = path.parts[1].replace("-", "").lower()
            if path.parts[4] == "main" and feature not in {"player", "playersetup"}:
                if DESKTOP_BUSINESS_IMPORT.search(text):
                    yield "move network and domain operations out of desktop UI"
            expected = f"su.afk.yummy.tv.feature.{feature}.ui.desktop"
            if not (package[1] == expected or package[1].startswith(expected + ".")):
                yield f"expected desktop package under {expected}"


def check_dependencies(path):
    content = (ROOT / path).read_text(encoding="utf-8")
    if CROSS_SRCDIR.search(content):
        yield "cross-module kotlin.srcDir is forbidden"
    for target in PROJECT.findall(content):
        if not target.startswith(":feature:"):
            continue
        if path.parts[0] == "core":
            yield f"core depends on {target}"
        elif path.parts[0] == "feature":
            layer = path.parts[2]
            dependency = target.split(":")[-1]
            if dependency == "data":
                yield f"direct dependency on {target}"
            if layer in {"api", "domain", "data", "presentation"} and dependency.startswith("ui-"):
                yield f"{layer} depends on {target}"
            if layer in {"domain", "data", "api"} and dependency == "presentation":
                yield f"{layer} depends on {target}"


def main():
    errors = []
    count = 0
    for folder in ("core", "feature", "source", "desktopApp", "app"):
        for directory, children, files in os.walk(ROOT / folder):
            children[:] = [name for name in children if name not in {"build", "src", ".gradle"}]
            if "build.gradle.kts" not in files:
                continue
            build = Path(directory) / "build.gradle.kts"
            path = build.relative_to(ROOT)
            errors.extend(f"{path}: {msg}" for msg in check_dependencies(path))
            for source in (build.parent / "src").glob("*/kotlin/**/*.kt"):
                count += 1
                path = source.relative_to(ROOT)
                errors.extend(f"{path}: {msg}" for msg in check_source(path))
    if not count:
        raise SystemExit("No Kotlin sources found")
    if errors:
        raise SystemExit("\n".join(sorted(errors)))
    print(f"Checked {count} Kotlin files")


if __name__ == "__main__":
    main()
