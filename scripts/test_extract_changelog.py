import unittest

from extract_changelog import extract_changelog


SAMPLE_CHANGELOG = """# Changelog

Intro text.

## 2.2

- New feature A
- Bugfix B

## [2.1.1-beta] - 2026-12-26

- Beta fix

## v2.1

- YummyPlayer
- iOS target

## 2.10

- Ten release

## 1.33

- Last section item
"""


class ExtractChangelogTest(unittest.TestCase):
    def test_extracts_plain_heading(self) -> None:
        self.assertEqual(
            extract_changelog(SAMPLE_CHANGELOG, "2.2"),
            "- New feature A\n- Bugfix B\n",
        )

    def test_extracts_bracketed_beta_heading_with_date(self) -> None:
        self.assertEqual(
            extract_changelog(SAMPLE_CHANGELOG, "2.1.1-beta"),
            "- Beta fix\n",
        )

    def test_extracts_v_prefixed_heading_without_matching_2_10(self) -> None:
        self.assertEqual(
            extract_changelog(SAMPLE_CHANGELOG, "2.1"),
            "- YummyPlayer\n- iOS target\n",
        )
        self.assertEqual(
            extract_changelog(SAMPLE_CHANGELOG, "v2.1"),
            "- YummyPlayer\n- iOS target\n",
        )

    def test_extracts_last_section_to_eof(self) -> None:
        self.assertEqual(
            extract_changelog(SAMPLE_CHANGELOG, "1.33"),
            "- Last section item\n",
        )

    def test_raises_when_version_missing(self) -> None:
        with self.assertRaisesRegex(ValueError, "was not found"):
            extract_changelog(SAMPLE_CHANGELOG, "9.9")

    def test_raises_when_section_empty(self) -> None:
        changelog = "# Changelog\n\n## 2.3\n\n## 2.2\n\n- Something\n"
        with self.assertRaisesRegex(ValueError, "is empty"):
            extract_changelog(changelog, "2.3")


if __name__ == "__main__":
    unittest.main()
