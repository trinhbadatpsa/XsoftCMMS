# Changelog

All notable changes to Xsoft CMMS Android are documented in this file.
Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/)
Versioning: [Semantic Versioning](https://semver.org/spec/v2.0.0.html)

## [7.1.0] - 2026-12-30
> Note: `2026-12-30` (tag day); final PR sign-off completed `2026-12-31`. After a container reset on `2026-12-31 08:51 UTC`, `.git/` was reconstructed as a single commit (`534e096`; original 6 commits lost) and tests/JaCoCo were freshly rebuilt (`50` suites / `215` tests / `6299/7437 = 84.7%` line). Docs: corrected `debug.keystore.base64` claim (never tracked in git; ignored by `.gitignore:12`).
### Added
- AR Repair Guidance (`ArRepairScreen`, `ArRepairViewModel`, `ArGuidanceService`, `ArAvailability`) with optional ARCore detection and CameraX 2D fallback.
- `AuthRepository` + `AuthViewModel` using Jetpack Credential Manager (`GetSignInWithGoogleOption`).
- Named Cloud Firestore DB support, zero-trust per-user security rules (`/users/{uid}` profile + `updatedBy` + owner delete), and composite indexes (`firestore.indexes.json`).
- Firebase AI Logic Vision failover (`gemini-4-hydrogen` → `gemini-3.5-flash-lite`) with App Check enforcement (`AppCheckException`) and offline `LOCAL` defect fallback.
- Firebase Crashlytics + Analytics (opt-in GDPR/CCPA consent via `AnalyticsConsentStore` + `AnalyticsConsentScreen` + Settings switch).
- In-app `AccountDeletionScreen` + `AuthViewModel.deleteAccount()` for Google Play Data Safety compliance.
- `network_security_config.xml` (`cleartextTrafficPermitted="false"` + optional commented TLS pinning).
- Persistent offline sync queue (`context.filesDir/xsoft_sync_ops.json`), exponential backoff, `SyncConflictResolver`, and live `SyncStatusBadge`.
- IoT roadmap stubs (`FeatureFlags.IOT_ENABLED = false`), ADRs (`docs/adr/0001-0008`, incl. ADR-0008 Test Strategy and Coverage Gate), UI preview mockups (`docs/screenshots/`), and `docs/assetlinks.json.example`.
- `backup_rules.xml`, `data_extraction_rules.xml`, `locales_config.xml` + `values-vi/strings.xml`, `baseline-prof.txt` + `androidx.profileinstaller:1.4.0`.
- Root `package.json` for rules tests, `.editorconfig`, `.github/workflows/android.yml`, `.github/dependabot.yml`, PR/Issue templates, `LICENSE`, `CONTRIBUTING.md`, JaCoCo coverage report (`:app:jacocoTestReport`), and `scripts/check-coverage-gate.py`.
- `BuildConfig.IS_DEBUG` flag on `debug` and `release` build types.
- Expanded unit/Robolectric/Compose UI test suite (**215 tests across 50 suites, 0 skipped** + 11 Firestore emulator rules tests) and `ReleaseMinificationSmokeTest` manual R8 checklist.
- Full RBAC matrix verification in `AdminRbacPolicyTest` (6×8 role×action = 48+8 null-role denials; 6×21 role×module = 126+21 null-role denials).

### Changed
- Bumped `minSdk` from `24` to `26` (Android 8.0+) and `versionName` to `"7.1.0"` (`VERSION_CODE` env support).
- Expanded codebase to 55 main + 1 debug-only + 51 unit test + 1 instrumented test template = 108 Kotlin files; JaCoCo coverage reached **84.7% line / 63.8% branch overall**, **91.2% line / 78.6% branch data layer**, and **94.2% line / 83.3% branch `data/ai`**.
- Tightened `.github/workflows/android.yml` (`concurrency` cancel-in-progress, blocking `unit-tests` + `55.0% line` CI coverage gate + `firestore-rules` + `scripts/check-licenses.sh`, Code Scanning SARIF upload via `github/codeql-action/upload-sarif@v3`, and `retention-days: 14` on all artifacts).
- Removed unused annotation-processor Gradle plugin; standardized on Manual DI (`AppModule`).
- Moved `FirestoreRulesValidator` to `app/src/debug/` so release APKs exclude it.
- Synced `README.md` (EN) and `app/README.md` (VI) with verified toolchain versions (`Gradle 9.3.1`, `AGP 9.1.1`, `Kotlin 2.4.21`, `Compose BOM 2024.09.00`, `Firebase BOM 35.1.0`), `100%` percentage parity, and matching PC Setup Steps 1–7.
- Added [`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md) (`19` hard release blockers + `2` container tooling waivers `CON-07`/`CON-08` = `21` total IDs + heading parity waiver), `scripts/yaml_sanity.py` + `scripts/test_yaml_sanity.py` (`4/4` tests), `scripts/test_check_coverage_gate.py` (`6/6` tests), `scripts/qa-device-checklist.sh`, and expanded `scripts/check-gitignore.sh` (`11` required ignore rules).
- Aligned Section 5 Firebase deploy check in both READMEs to `BLOCKED_CONSOLE (CON-05)` and documented the `data/ar` (`ArGuidanceService.kt`, `1.4%` line `1/71` / `0.0%` branch `0/51`) low-coverage waiver in `docs/ANDROID_V7_1_0_STATUS.md`.

### Fixed
- Google Sign-In SHA-1/SHA-256 verification guidance for `ApiException: 10`.
- App Check troubleshooting and explicit `AppCheckException` handling for AI Vision.
- Offline sync queue resumes remaining pending ops after process death mid-drain.
- Stabilized `OfflineSyncQueueTest` connectivity lifecycle test race and Compose viewport tests (`ReportsScreenTest`, `WorkflowApprovalScreenTest`, `ArRepairScreenTest`, `AuthScreenTest`, `CmmsComponentsTest`).

## [7.0.0] - 2026-12-28
### Added
- Initial native Android (Kotlin + Jetpack Compose + Material 3) rewrite ported from `trinhbadatpsa/XsoftCMMS` (`xsoft-cmms-v7.0.0.zip`).
- Google Sign-In, Dashboard, Operations Logbook (`BM.QT.KT.04.03`), Equipment Register, Maintenance/Work Orders, AI Vision Scanner, and Reports.

### Removed
- Self-hosted NestJS / PostgreSQL / Redis / PgBouncer / Mosquitto / Next.js stack (replaced by Firebase Firestore, Firebase Auth, and Firebase AI Logic).
