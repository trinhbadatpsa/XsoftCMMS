# Changelog

All notable changes to Xsoft CMMS Android are documented in this file.
Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/)
Versioning: [Semantic Versioning](https://semver.org/spec/v2.0.0.html)

## [7.1.0] - 2026-12-29
### Added
- AR Repair Guidance (`ArRepairScreen`, `ArRepairViewModel`, `ArGuidanceService`, `ArAvailability`) with optional ARCore detection and CameraX 2D fallback.
- `AuthRepository` + `AuthViewModel` using Jetpack Credential Manager (`GetSignInWithGoogleOption`).
- Named Cloud Firestore DB support, zero-trust per-user security rules (`/users/{uid}` profile + `updatedBy` + owner delete), and composite indexes (`firestore.indexes.json`).
- Firebase AI Logic Vision failover (`gemini-4-hydrogen` → `gemini-3.5-flash-lite`) with App Check enforcement (`AppCheckException`) and offline `LOCAL` defect fallback.
- Firebase Crashlytics + Analytics (opt-in GDPR/CCPA consent via `AnalyticsConsentStore` + `AnalyticsConsentScreen` + Settings switch).
- In-app `AccountDeletionScreen` + `AuthViewModel.deleteAccount()` for Google Play Data Safety compliance.
- `network_security_config.xml` (`cleartextTrafficPermitted="false"` + optional commented TLS pinning).
- Persistent offline sync queue (`context.filesDir/xsoft_sync_ops.json`), exponential backoff, `SyncConflictResolver`, and live `SyncStatusBadge`.
- IoT roadmap stubs (`FeatureFlags.IOT_ENABLED = false`), ADRs (`docs/adr/0001-0005`), UI preview mockups (`docs/screenshots/`), and `docs/assetlinks.json.example`.
- `backup_rules.xml`, `data_extraction_rules.xml`, `locales_config.xml` + `values-vi/strings.xml`, `baseline-prof.txt` + `androidx.profileinstaller:1.4.0`.
- Root `package.json` for rules tests, `.editorconfig`, `.github/workflows/android.yml`, `.github/dependabot.yml`, PR/Issue templates, `LICENSE`, `CONTRIBUTING.md`, and JaCoCo coverage report (`:app:jacocoTestReport`).
- `BuildConfig.IS_DEBUG` flag on `debug` and `release` build types.
- Expanded unit/Robolectric test suite (15 test files, 48 tests, MockK + Turbine) and `ReleaseMinificationSmokeTest` manual R8 checklist.

### Changed
- Bumped `minSdk` from `24` to `26` (Android 8.0+) and `versionName` to `"7.1.0"` (`VERSION_CODE` env support).
- Expanded codebase to 48 main + 1 debug-only + 10 unit test + 1 instrumented test template = 60 Kotlin files.
- Removed unused annotation-processor Gradle plugin; standardized on Manual DI (`AppModule`).
- Moved `FirestoreRulesValidator` to `app/src/debug/` so release APKs exclude it.
- Synced `README.md` (EN) and `app/README.md` (VI) with verified toolchain versions (`Gradle 9.3.1`, `AGP 9.1.1`, `Kotlin 2.4.21`, `Compose BOM 2024.09.00`, `Firebase BOM 35.1.0`).

### Fixed
- Google Sign-In SHA-1/SHA-256 verification guidance for `ApiException: 10`.
- App Check troubleshooting and explicit `AppCheckException` handling for AI Vision.
- Offline sync queue resumes remaining pending ops after process death mid-drain.

## [7.0.0] - 2026-12-28
### Added
- Initial native Android (Kotlin + Jetpack Compose + Material 3) rewrite ported from `trinhbadatpsa/XsoftCMMS` (`xsoft-cmms-v7.0.0.zip`).
- Google Sign-In, Dashboard, Operations Logbook (`BM.QT.KT.04.03`), Equipment Register, Maintenance/Work Orders, AI Vision Scanner, and Reports.

### Removed
- Self-hosted NestJS / PostgreSQL / Redis / PgBouncer / Mosquitto / Next.js stack (replaced by Firebase Firestore, Firebase Auth, and Firebase AI Logic).
