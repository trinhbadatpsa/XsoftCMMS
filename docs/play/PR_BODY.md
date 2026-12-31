# chore(v7.1.0): harden tests, coverage gate, CI, ADRs, docs parity

## Summary
Closes release-readiness engineering items **B0–B7**, **C1–C10**, **D1–D9**, **E1–E7**, **F1–F7**, **G1–G6**, and **H1–H3** (honest self-audit corrections) for Xsoft CMMS Android v7.1.0 with zero changes to production Kotlin code, `applicationId`, SDK targets, `libs.versions.toml`, `signingConfigs`, or `firestore.rules`.

- **Automated Tests & Coverage:** `215/215` unit/Robolectric/Compose UI tests passing across `50` suites (`0` failed, `0` skipped) + `11/11` Firestore emulator rules tests. JaCoCo overall **`84.7%` line / `63.8%` branch**, data layer **`91.2%` line / `78.6%` branch**, `data/ai` **`94.2%` line / `83.3%` branch**, `core` **`96.3%` line / `91.7%` branch**, `core/rbac` **`100.0%` line / `87.2%` branch**. `data/ar` (`ArGuidanceService.kt`) waiver documented consistently at **`1.4%` (`1/71`) line / `0.0%` (`0/51`) branch**.
- **RBAC Matrix:** Expanded `AdminRbacPolicyTest` to verify full `6×8` role×action (`48 + 8` null denials) and `6×21` role×module (`126 + 21` null denials) matrix.
- **CI Hardening:** Updated `.github/workflows/android.yml` (`concurrency` cancel-in-progress, blocking `unit-tests`, `firestore-rules`, `scripts/check-coverage-gate.py`, and `scripts/check-licenses.sh`, Code Scanning SARIF upload, and `retention-days: 14` on artifacts).
- **Script Unit Tests:** Added `scripts/test_check_coverage_gate.py` (`6/6` XML fixtures) and `scripts/yaml_sanity.py` + `scripts/test_yaml_sanity.py` (`4/4` YAML fixtures).
- **ADRs & Documentation Parity:** Updated `docs/adr/0001..0007`, added `docs/adr/0008-test-strategy-and-coverage-gate.md`, synced `README.md` (EN) ↔ `app/README.md` (VI) (`100%` `%` token parity, identical `docs/*` links, `24/24` code fences, `13/13` tables, `101/102` headings waived for `app/README.md:168`), updated `PROMPTS.md`, `CHANGELOG.md`, `docs/ANDROID_V7_1_0_STATUS.md`, `docs/performance/MINIFY_VERIFICATION.md`, and `docs/play/RELEASE_NOTES_v7.1.0.md`.
- **Release Blockers & QA Artifacts:** Added `docs/RELEASE_BLOCKERS.md` (**`19` hard release blockers + `2` container tooling waivers `CON-07`/`CON-08` = `21` total IDs**), tagged all `53` open `[ ]` items in both READMEs with `BLOCKED_DEVICE` / `BLOCKED_CONSOLE` / `BLOCKED_DOMAIN` + owner, and added `scripts/qa-device-checklist.sh`, `scripts/check-gitignore.sh`, and `docs/play/QA_DEVICE_REPORT_TEMPLATE.md`.

## How to Apply (Patch Artifact Instructions)
> This branch is a fresh `git init` repo; `b5e7507` is the root commit (**no remote; patch applies to empty repo only**). Apply the FULL patch to an empty repo, or merge the branch directly. No conflicts expected on an empty base; apply against a pre-existing `main` repo has **not** been tested here.

- **Apply FULL patch onto empty base:** `/tmp/pr-v7.1.0-ci-docs-FULL.patch` (**`6` commits**: `b5e7507`, `66d493a`, `36ad0af`, `5fe227c`, `51477bd`, + H-phase self-audit commit; exact size: **see `ls -la /tmp/pr-v7.1.0-ci-docs-FULL.patch`** — hardcoded estimates removed to avoid self-referential drift).
- **Do NOT apply incremental patch alone:** `/tmp/pr-v7.1.0-ci-docs.patch` only contains `66d493a` (kept as optional reference only; see `ls -la`).

## Test Plan
```bash
npx -y yaml-lint .github/workflows/android.yml
python3 -m unittest scripts/test_check_coverage_gate.py -v
bash scripts/check-gitignore.sh
bash -n scripts/*.sh
python3 scripts/check-coverage-gate.py app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml
./gradlew :app:testDebugUnitTest --tests "*AdminRbacPolicyTest"
npm run test:rules
diff <(grep -oE '[0-9]+\.[0-9]%' README.md | sort -u) \
     <(grep -oE '[0-9]+\.[0-9]%' app/README.md | sort -u)
```

## DoD Checklist
- [x] CI YAML validated (`npx -y yaml-lint`, exit `0`; `PyYAML` unavailable in cloud build container).
- [x] `scripts/test_check_coverage_gate.py`: `6/6` fixtures pass.
- [x] `README.md` ↔ `app/README.md` `%` tokens, tables, and `docs/*` links match identically.
- [x] `docs/RELEASE_BLOCKERS.md` cross-references all open `[ ]` items in both READMEs.
- [x] QA artifacts created (`qa-device-checklist.sh`, `QA_DEVICE_REPORT_TEMPLATE.md`, `check-gitignore.sh`).
- [x] Secret scan empty; `firebase-admin` & `@firebase/rules-unit-testing` confirmed Apache-2.0.
- [x] JaCoCo XML ↔ README EN ↔ README VI verified `100%` match.
- [x] `docs/play/RELEASE_NOTES_v7.1.0.md` synced without advertising `BLOCKED_*` features.

## Open Release Blockers & Waivers
Tracked in [`docs/RELEASE_BLOCKERS.md`](../RELEASE_BLOCKERS.md) (`19` hard release blockers + `2` container tooling waivers = `21` total IDs):
- `BLOCKED_DEVICE` (10): `DEV-01`..`DEV-10` (R8/minify, release Logcat, Baseline Profile, 6 live screenshots, 24h soak/ANR, `SyncQueueCrypto` OEM QA, 4×4×2×2 QA matrix, Android Studio/APK build, localization/backup check, interactive feature smoke tests).
- `BLOCKED_CONSOLE` (6 hard): `CON-01`..`CON-06` (Play Integrity, production upload keystore, SHA-1/SHA-256, OAuth consent screen, Console rules/indexes/debug tokens, `.env`/`google-services.json` alignment).
- `BLOCKED_DOMAIN` (3): `DOM-01`..`DOM-03` (Privacy Policy URL, data retention statement, App Links `assetlinks.json`).
- **Tooling Waivers (2, separate from hard blockers):** `CON-07` (local Semgrep unavailable; CI `sast` runs on push/PR) and `CON-08` (local `PyYAML` unavailable; validated via `scripts/yaml_sanity.py` + `npx -y yaml-lint`).

## Rollback Plan
1. Revert this PR commit (`git revert <commit_sha>`) — zero schema, Firestore rule, or runtime Kotlin changes are included.
2. Restore previous CI workflow behavior if any newly blocking job produces an unexpected environment failure.
