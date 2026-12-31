#!/usr/bin/env python3
"""JaCoCo coverage gate for Xsoft CMMS Android CI (ADR-0008).

Exits non-zero if any required threshold regresses:
  - OVERALL line coverage >= 55.0%
  - com/example/data/ai line coverage >= 55.0%
  - com/example/data/ai branch coverage >= 46.0%
"""
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

REPORT_PATH = Path(
    sys.argv[1]
    if len(sys.argv) > 1
    else "app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml"
)

OVERALL_LINE_MIN = 55.0
DATA_AI_LINE_MIN = 55.0
DATA_AI_BRANCH_MIN = 46.0


def counter_pct(element: ET.Element, kind: str) -> tuple[int, int, float]:
    for c in element.findall("counter"):
        if c.get("type") == kind:
            covered = int(c.get("covered", "0"))
            missed = int(c.get("missed", "0"))
            total = covered + missed
            pct = (100.0 * covered / total) if total > 0 else 0.0
            return covered, total, pct
    return 0, 0, 0.0


def main() -> int:
    if not REPORT_PATH.exists():
        print(f"ERROR: JaCoCo XML report not found: {REPORT_PATH}", file=sys.stderr)
        return 2

    root = ET.parse(REPORT_PATH).getroot()
    overall_cov, overall_tot, overall_line = counter_pct(root, "LINE")
    overall_bc, overall_bt, overall_branch = counter_pct(root, "BRANCH")

    data_ai_pkg = next(
        (p for p in root.findall("package") if p.get("name") == "com/example/data/ai"),
        None,
    )
    if data_ai_pkg is None:
        print("ERROR: Package com/example/data/ai not found in JaCoCo report.", file=sys.stderr)
        return 1

    ai_lc, ai_lt, ai_line = counter_pct(data_ai_pkg, "LINE")
    ai_bc, ai_bt, ai_branch = counter_pct(data_ai_pkg, "BRANCH")

    print(f"OVERALL line   : {overall_cov}/{overall_tot} = {overall_line:.1f}% (min {OVERALL_LINE_MIN:.1f}%)")
    print(f"OVERALL branch : {overall_bc}/{overall_bt} = {overall_branch:.1f}%")
    print(f"data/ai line   : {ai_lc}/{ai_lt} = {ai_line:.1f}% (min {DATA_AI_LINE_MIN:.1f}%)")
    print(f"data/ai branch : {ai_bc}/{ai_bt} = {ai_branch:.1f}% (min {DATA_AI_BRANCH_MIN:.1f}%)")

    failures = []
    if overall_line < OVERALL_LINE_MIN:
        failures.append(f"OVERALL line {overall_line:.1f}% < {OVERALL_LINE_MIN:.1f}%")
    if ai_line < DATA_AI_LINE_MIN:
        failures.append(f"data/ai line {ai_line:.1f}% < {DATA_AI_LINE_MIN:.1f}%")
    if ai_branch < DATA_AI_BRANCH_MIN:
        failures.append(f"data/ai branch {ai_branch:.1f}% < {DATA_AI_BRANCH_MIN:.1f}%")

    if failures:
        print("COVERAGE GATE FAILED:", "; ".join(failures), file=sys.stderr)
        return 1

    print("COVERAGE GATE PASSED.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
