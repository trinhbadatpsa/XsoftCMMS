#!/usr/bin/env python3
"""Unit tests for scripts/check-coverage-gate.py covering all edge cases."""
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT_PATH = Path(__file__).resolve().parent / "check-coverage-gate.py"


def build_jacoco_xml(
    overall_line_cov: int,
    overall_line_miss: int,
    overall_branch_cov: int = 50,
    overall_branch_miss: int = 50,
    include_ai: bool = True,
    ai_line_cov: int = 60,
    ai_line_miss: int = 40,
    ai_branch_cov: int = 50,
    ai_branch_miss: int = 50,
) -> str:
    ai_block = ""
    if include_ai:
        ai_block = (
            '  <package name="com/example/data/ai">\n'
            f'    <counter type="LINE" missed="{ai_line_miss}" covered="{ai_line_cov}"/>\n'
            f'    <counter type="BRANCH" missed="{ai_branch_miss}" covered="{ai_branch_cov}"/>\n'
            "  </package>\n"
        )
    return (
        '<?xml version="1.0" encoding="UTF-8"?>\n'
        '<report name="app">\n'
        f"{ai_block}"
        f'  <counter type="LINE" missed="{overall_line_miss}" covered="{overall_line_cov}"/>\n'
        f'  <counter type="BRANCH" missed="{overall_branch_miss}" covered="{overall_branch_cov}"/>\n'
        "</report>\n"
    )


class CheckCoverageGateTest(unittest.TestCase):
    def setUp(self) -> None:
        self.tmpdir = tempfile.TemporaryDirectory(dir="/tmp", prefix="jacoco_gate_")
        self.base = Path(self.tmpdir.name)

    def tearDown(self) -> None:
        self.tmpdir.cleanup()

    def run_gate(self, xml_path: Path) -> subprocess.CompletedProcess[str]:
        return subprocess.run(
            [sys.executable, str(SCRIPT_PATH), str(xml_path)],
            capture_output=True,
            text=True,
            check=False,
        )

    def test_coverage_ok(self) -> None:
        p = self.base / "coverage_ok.xml"
        p.write_text(build_jacoco_xml(60, 40, ai_line_cov=60, ai_line_miss=40, ai_branch_cov=50, ai_branch_miss=50))
        res = self.run_gate(p)
        self.assertEqual(res.returncode, 0, msg=res.stdout + res.stderr)
        self.assertIn("COVERAGE GATE PASSED", res.stdout)

    def test_coverage_low_overall(self) -> None:
        p = self.base / "coverage_low_overall.xml"
        p.write_text(build_jacoco_xml(50, 50, ai_line_cov=60, ai_line_miss=40, ai_branch_cov=50, ai_branch_miss=50))
        res = self.run_gate(p)
        self.assertEqual(res.returncode, 1, msg=res.stdout + res.stderr)
        self.assertIn("OVERALL line 50.0% < 55.0%", res.stderr)

    def test_coverage_low_ai_line(self) -> None:
        p = self.base / "coverage_low_ai_line.xml"
        p.write_text(build_jacoco_xml(60, 40, ai_line_cov=50, ai_line_miss=50, ai_branch_cov=50, ai_branch_miss=50))
        res = self.run_gate(p)
        self.assertEqual(res.returncode, 1, msg=res.stdout + res.stderr)
        self.assertIn("data/ai line 50.0% < 55.0%", res.stderr)

    def test_coverage_low_ai_branch(self) -> None:
        p = self.base / "coverage_low_ai_branch.xml"
        p.write_text(build_jacoco_xml(60, 40, ai_line_cov=50, ai_line_miss=50, ai_branch_cov=40, ai_branch_miss=60))
        res = self.run_gate(p)
        self.assertEqual(res.returncode, 1, msg=res.stdout + res.stderr)
        self.assertIn("data/ai branch 40.0% < 46.0%", res.stderr)

    def test_coverage_missing_ai(self) -> None:
        p = self.base / "coverage_missing_ai.xml"
        p.write_text(build_jacoco_xml(60, 40, include_ai=False))
        res = self.run_gate(p)
        self.assertEqual(res.returncode, 1, msg=res.stdout + res.stderr)
        self.assertIn("com/example/data/ai not found", res.stderr)

    def test_coverage_missing_xml(self) -> None:
        p = self.base / "coverage_missing_xml.xml"
        res = self.run_gate(p)
        self.assertEqual(res.returncode, 2, msg=res.stdout + res.stderr)
        self.assertIn("not found", res.stderr)


if __name__ == "__main__":
    unittest.main()
