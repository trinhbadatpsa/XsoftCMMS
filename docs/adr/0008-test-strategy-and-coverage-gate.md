# ADR-0008: Test Strategy and Automated CI Coverage Gate

## Status
Accepted (enforced in `.github/workflows/android.yml`, 2026-12-30)

## Context
Xsoft CMMS v7.1.0 runs mission-critical maintenance operations, BM.QT.KT.04.03 logging, AI Vision defect/meter inspection, offline sync with conflict resolution, and 4-tier Zero-Trust RBAC. After closing the initial coverage gaps (152 tests / 55.3% line → **215 tests / 84.7% line**), an automated regression gate is required to keep test reliability and AI/data coverage from degrading on future pull requests.

## Decision
1. **Multi-layer automated test strategy:**
   - **215 JVM / Robolectric / Compose UI unit tests across 50 suites** (`0` failed, `0` skipped).
   - **11 Firestore Security Rules emulator tests** (`firestore.test.js`, port 8085).
   - Full 6-role × 8-action (`48` combinations + `8` null-role denials) and 6-role × 21-module (`126` combinations + `21` null-role denials) matrix verified in `AdminRbacPolicyTest`.
2. **Enforced CI coverage gate (`scripts/check-coverage-gate.py`):**
   - `OVERALL` line coverage **>= 55.0%** (measured: **84.7%** line / **63.8%** branch).
   - `com.example.data.ai` line coverage **>= 55.0%** (measured: **94.2%**) **AND** branch coverage **>= 46.0%** (measured: **83.3%**).
   - No commit/PR may merge if coverage regresses below these thresholds.
3. **CI blocking policy (`.github/workflows/android.yml`):**
   - `unit-tests` (including JaCoCo coverage gate) and `firestore-rules` run **blocking** (no `continue-on-error`).
   - `dependency-scan` blocks GPL/AGPL/LGPL/SSPL via `scripts/check-licenses.sh`; Node license summary remains informational.
   - `sast` (Semgrep with SARIF upload to Code Scanning) and `npm-audit` remain non-blocking (`continue-on-error: true`) pending baseline triage.

## How to Run Locally
```bash
# Full unit + Robolectric + Compose UI test suite and JaCoCo report
./gradlew :app:testDebugUnitTest :app:jacocoTestReport

# Verify coverage gate thresholds
python3 scripts/check-coverage-gate.py app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml

# Verify Firestore zero-trust security rules (emulator)
npm run test:rules
```

## Consequences
- (+) Prevents silent regressions in AI Vision failover, offline sync conflict resolution, repository validation, and RBAC matrix parity.
- (+) Provides deterministic CI artifacts (`test-reports`, `jacoco-report`, `app-debug.apk`, `sarif`) retained for 14 days.
- (-) Physical device QA (R8/minify smoke test, Baseline Profile, ANR soak, release Logcat verification) remains tracked separately as `BLOCKED_DEVICE`.

## Test coverage snapshot
- `OVERALL` | 84.7% line | 63.8% branch | 2026-12-30
- `data/*` | 91.2% line | 78.6% branch | 2026-12-30
- `data/ai` | 94.2% line | 83.3% branch | 2026-12-30
