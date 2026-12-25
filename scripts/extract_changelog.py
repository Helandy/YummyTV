#!/usr/bin/env python3
"""Extract release notes for a specific version from CHANGELOG.md."""

from __future__ import annotations

import pathlib
import re
import sys

SECTION_HEADER_RE = re.compile(
    r"^##\s+\[?v?(?P<version>[0-9]+(?:\.[0-9]+){1,3}(?:-[A-Za-z0-9.]+)?)\]?(?:\s+.*)?$"
)


def extract_changelog(changelog_text: str, version: str) -> str:
    target = version.strip().lstrip("v")
    if not target:
        raise ValueError("Version must not be empty.")

    lines = changelog_text.splitlines()
    collecting = False
    section_lines: list[str] = []

    for line in lines:
        stripped = line.strip()
        if stripped.startswith("## "):
            if collecting:
                break
            match = SECTION_HEADER_RE.match(stripped)
            if match and match.group("version") == target:
                collecting = True
            continue
        if collecting:
            section_lines.append(line.rstrip())

    if not collecting:
        raise ValueError(
            f"Section '## {target}' was not found in CHANGELOG.md. "
            f"Add a '## {target}' section before releasing."
        )

    body = "\n".join(section_lines).strip()
    if not body:
        raise ValueError(
            f"Section '## {target}' in CHANGELOG.md is empty. "
            f"Add release notes before releasing."
        )

    return body + "\n"


def main(argv: list[str]) -> int:
    if len(argv) not in (2, 3):
        print(f"Usage: {argv[0]} <version> [changelog_path]", file=sys.stderr)
        return 2

    version = argv[1]
    changelog_path = pathlib.Path(argv[2]) if len(argv) == 3 else pathlib.Path("CHANGELOG.md")

    if not changelog_path.is_file():
        print(f"ERROR: Changelog file not found: {changelog_path}", file=sys.stderr)
        return 1

    try:
        notes = extract_changelog(changelog_path.read_text(encoding="utf-8"), version)
    except ValueError as err:
        print(f"ERROR: {err}", file=sys.stderr)
        return 1

    sys.stdout.write(notes)
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv))
