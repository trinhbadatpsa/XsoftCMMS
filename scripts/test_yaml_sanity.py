#!/usr/bin/env python3
"""Unit tests for scripts/yaml_sanity.py covering core YAML validation cases."""
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT_PATH = Path(__file__).resolve().parent / "yaml_sanity.py"


class YamlSanityTest(unittest.TestCase):
    def setUp(self) -> None:
        self.tmpdir = tempfile.TemporaryDirectory(dir="/tmp", prefix="yaml_sanity_")
        self.base = Path(self.tmpdir.name)

    def tearDown(self) -> None:
        self.tmpdir.cleanup()

    def run_checker(self, yaml_path: Path) -> subprocess.CompletedProcess[str]:
        return subprocess.run(
            [sys.executable, str(SCRIPT_PATH), str(yaml_path)],
            capture_output=True,
            text=True,
            check=False,
        )

    def test_valid_yaml(self) -> None:
        p = self.base / "valid_yaml.yml"
        p.write_text(
            "name: Android CI\n"
            "on:\n"
            "  push:\n"
            "    branches: [main, develop]\n"
            "jobs:\n"
            "  test:\n"
            "    runs-on: ubuntu-latest\n"
            "    steps:\n"
            "      - name: Check\n"
            "        if: always() && hashFiles('semgrep.sarif') != ''\n"
            "        run: echo ok\n",
            encoding="utf-8",
        )
        res = self.run_checker(p)
        self.assertEqual(res.returncode, 0, msg=res.stdout + res.stderr)
        self.assertIn("YAML SANITY CHECK PASSED", res.stdout)

    def test_tab_indent(self) -> None:
        p = self.base / "tab_indent.yml"
        p.write_text(
            "name: Bad Tabs\n"
            "jobs:\n"
            "\ttest:\n"
            "\t\truns-on: ubuntu-latest\n",
            encoding="utf-8",
        )
        res = self.run_checker(p)
        self.assertEqual(res.returncode, 1, msg=res.stdout + res.stderr)
        self.assertIn("tab character used for indentation", res.stderr)

    def test_duplicate_key(self) -> None:
        p = self.base / "duplicate_key.yml"
        p.write_text(
            "name: First\n"
            "name: Second\n"
            "jobs:\n"
            "  build:\n"
            "    runs-on: ubuntu-latest\n",
            encoding="utf-8",
        )
        res = self.run_checker(p)
        self.assertEqual(res.returncode, 1, msg=res.stdout + res.stderr)
        self.assertIn("duplicate mapping key 'name'", res.stderr)

    def test_unclosed_quote(self) -> None:
        p = self.base / "unclosed_quote.yml"
        p.write_text(
            "name: \"Unclosed value\n"
            "jobs:\n"
            "  build:\n"
            "    runs-on: ubuntu-latest\n",
            encoding="utf-8",
        )
        res = self.run_checker(p)
        self.assertEqual(res.returncode, 1, msg=res.stdout + res.stderr)
        self.assertIn("unclosed quote", res.stderr)


if __name__ == "__main__":
    unittest.main()
