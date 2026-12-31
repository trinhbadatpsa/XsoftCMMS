# Xsoft CMMS (Android v7.1.0)

[![Android CI](https://github.com/trinhbadatpsa/XsoftCMMS/actions/workflows/android.yml/badge.svg?branch=main)](https://github.com/trinhbadatpsa/XsoftCMMS/actions/workflows/android.yml)
[![Version](https://img.shields.io/badge/version-7.1.0-blue.svg)](CHANGELOG.md)
[![minSdk](https://img.shields.io/badge/minSdk-26-green.svg)](https://developer.android.com/guide/topics/manifest/uses-sdk-element)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-purple.svg)](gradle/libs.versions.toml)
[![License](https://img.shields.io/badge/license-Proprietary-red.svg)](LICENSE)

Native Android (**Kotlin + Jetpack Compose + Material 3**, **Android 8.0+ / API 26+**) CMMS application rewritten and hardened from the imported `trinhbadatpsa/XsoftCMMS` repository. Contains **55 main Kotlin source files + 1 debug-only file (`src/debug/`) + 51 unit test files (+1 instrumented test template = 108 total)**.

- **Package / Application ID**: `com.aistudio.xsoftcmms.q7v2nm` (`namespace = "com.example"`)
- **SDK**: `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26` (Android 8.0+)
- **Release Versioning**: `versionName = "7.1.0"`, `versionCode` read from `VERSION_CODE` env var (default `1`)
- **DI**: Manual DI via `AppModule` object (zero annotation processors)
- **Export Archive**: `xsoft-cmms-v7.1.0-*.tar.gz`
- **Project Governance**: [LICENSE](LICENSE) · [CHANGELOG.md](CHANGELOG.md) · [CONTRIBUTING.md](CONTRIBUTING.md)

> Note: `namespace = "com.example"` is intentional — the Kotlin package path reflects the original codebase, while `applicationId = "com.aistudio.xsoftcmms.q7v2nm"` is the shipped Play Store identifier. Both are decoupled by design.

## Screenshots (UI Preview Mockups)
> These are illustrative UI preview mockups matching the app's Obsidian/Gold/Crimson Material 3 theme; replace them with live device captures after QA on physical hardware.

| Screen | Preview |
|---|---|
| Auth (Google Sign-In) | ![Auth](docs/screenshots/auth.jpg) |
| Dashboard + Sync Badge | ![Dashboard](docs/screenshots/dashboard.jpg) |
| Operations Logbook | ![Operations](docs/screenshots/operations.jpg) |
| Equipment Register + AR Entry | ![Equipment](docs/screenshots/equipment.jpg) |
| AI Vision Scanner | ![AI Vision](docs/screenshots/ai-vision.jpg) |
| AR Repair Guidance | ![AR Repair](docs/screenshots/ar-repair.jpg) |

### Screenshot Files
| File | Screen | Note | Status |
|---|---|---|---|
| `docs/screenshots/auth.jpg` | Auth | Google Sign-In via Credential Manager | Mockup → replace after QA |
| `docs/screenshots/dashboard.jpg` | Dashboard | 17-system dashboard + Sync Badge header | Mockup → replace after QA |
| `docs/screenshots/operations.jpg` | Operations | BM.QT.KT.04.03 logbook + signature canvas | Mockup → replace after QA |
| `docs/screenshots/equipment.jpg` | Equipment | Equipment register + AR Repair button | Mockup → replace after QA |
| `docs/screenshots/ai-vision.jpg` | AI Vision | AI camera reading HMI/gauges | Mockup → replace after QA |
| `docs/screenshots/ar-repair.jpg` | AR Repair | AR overlay anchored to RepairStep | Mockup → replace after QA |

### Capturing Real Screenshots
1. Install debug APK on a physical device (API 26+).
2. Navigate to each screen.
3. Capture with `adb exec-out screencap -p > docs/screenshots/<name>.jpg` (or Android Studio's screenshot tool).
4. Replace the corresponding mockup file and update `Status` to `Live (YYYY-MM-DD)`.

### Refresh Checklist (after QA)
- [ ] `BLOCKED_DEVICE` (`DEV-04`, owner: QA Lead) — `auth.jpg` — Auth (Google Sign-In) — capture on API 34 device ([`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md)).
- [ ] `BLOCKED_DEVICE` (`DEV-04`, owner: QA Lead) — `dashboard.jpg` — Dashboard + Sync Badge ([`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md)).
- [ ] `BLOCKED_DEVICE` (`DEV-04`, owner: QA Lead) — `operations.jpg` — Operations Logbook (BM.QT.KT.04.03) ([`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md)).
- [ ] `BLOCKED_DEVICE` (`DEV-04`, owner: QA Lead) — `equipment.jpg` — Equipment Register + AR button ([`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md)).
- [ ] `BLOCKED_DEVICE` (`DEV-04`, owner: QA Lead) — `ai-vision.jpg` — AI Vision Scanner (`CLOUD_PRIMARY`) ([`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md)).
- [ ] `BLOCKED_DEVICE` (`DEV-04`, owner: QA Lead) — `ar-repair.jpg` — AR Repair Guidance ([`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md)).
- [ ] `BLOCKED_DEVICE` (`DEV-04`, owner: QA Lead) — Update `Status` column to `Live (YYYY-MM-DD)` ([`docs/play/QA_DEVICE_REPORT_TEMPLATE.md`](docs/play/QA_DEVICE_REPORT_TEMPLATE.md)).

## Features Ported
- **Google Sign-In & Cloud Sync**: Jetpack Credential Manager (`GetSignInWithGoogleOption`) via `AuthRepository` / `AuthViewModel` backed by Cloud Firestore (provisioned custom named database with zero-trust per-user security rules and `updatedBy` stamping).
- **Dashboard & Control Room Overview**: Real-time KPI summary across technical systems, equipment status, and pending maintenance tasks.
- **Operations Logbook (`Sổ vận hành`)**: Dynamic technical checklist forms (`BM.QT.KT.04.03`), anomaly threshold evaluation, and digital signature pad (`SignaturePadCanvas`).
- **Equipment Register (`Thiết bị`)**: Full asset CRUD, status tracking, maintenance/repair counts, cycle scheduling, and quick launch into **AR Repair Guidance**.
- **Maintenance & Work Orders (`Bảo trì`)**: Preventive (`PM`), corrective (`CM`), and inspection work orders with checklist completion, terminal-state locking once `COMPLETED`, and automatic asset updates.
- **AI Vision Scanner (`Camera AI`)**: Multimodal HMI/gauge reading powered by Firebase AI Logic (`gemini-4-hydrogen` with `ThinkingLevel.LOW` and automatic failover to `gemini-3.5-flash-lite` with `ThinkingLevel.MINIMAL`) protected by Firebase App Check, paired with offline `LOCAL` defect classification.
- **AR Repair Guidance (`ar_repair/{assetId}`)**: Optional ARCore availability detection (`ArAvailability`) with graceful CameraX 2D preview fallback, projected step anchors (`RepairStep`, `AnchorType`, `Vec3`), and linked checklist completion synced to Firestore.
- **Offline Sync Queue & Status Badge**: Connectivity monitoring (`ConnectivityMonitor`), `SyncOp` persistence in internal app storage (`context.filesDir/xsoft_sync_ops.json`) so queued operations survive process death mid-drain, exponential backoff (`MAX_SYNC_ATTEMPTS = 5`), timestamp-based conflict resolution (`SyncConflictResolver`), and live `SyncStatusBadge` in the top header.
- **Reports, Inventory & Cross Audit**: BM.QT.KT.04.03 report export, quick inventory, cross-audit checklists, and workflow approval screens.

### Localization
- Default locale: English (`app/src/main/res/values/strings.xml`).
- Vietnamese: `app/src/main/res/values-vi/strings.xml`.
- Per-app language (Android 13+): configured via `app/src/main/res/xml/locales_config.xml` and `android:localeConfig` in `AndroidManifest.xml` (**Settings → Apps → Xsoft CMMS → Language**).
- Add a new locale: create `values-<code>/strings.xml` and declare it in `res/xml/locales_config.xml`.

### SyncConflictResolver Algorithm
When draining a queued `SyncOp`, the resolver compares `local.enqueuedAt` (UTC epoch ms) against `remoteUpdatedAt`:
- `SKIP`: `remoteUpdatedAt > local.enqueuedAt` (server is strictly newer; local write is marked `CONFLICT` and skipped).
- `MERGE_FIELDS`: `remoteUpdatedAt == local.enqueuedAt && local.op == OpType.UPDATE` (tie on updates; merge fields instead of blind overwrite).
- `APPLY`: all other cases (local write is newer or creating a new record).

Terminal-state protection: `firestore.rules` rejects updates once a `WorkOrder` `status` is `COMPLETED` or `CANCELLED`, regardless of client timestamp.

## Requirements & Secrets
- **JDK**: JDK 17 or JDK 21 (verified with Eclipse Adoptium `21.0.13.1` in this environment)
- **IDE**: Android Studio Ladybug (2024.2.1)+ or Meerkat
- **Android SDK**: Platform 36 (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`), Build-Tools 35.0.0+
- **Gradle Wrapper**: `9.3.1` (verified via `./gradlew --version` — build time `2026-01-29`, `gradle/wrapper/gradle-wrapper.properties`)
- **Android Gradle Plugin (AGP)**: `9.1.1` (`gradle/libs.versions.toml`)
- **Kotlin**: `2.4.21` (`gradle/libs.versions.toml`; Gradle 9.3.1 embedded Kotlin DSL runtime is `2.2.21`)
- **Compose BOM**: `2024.09.00` (`gradle/libs.versions.toml`)
- **Firebase BOM**: `35.1.0` (`gradle/libs.versions.toml`)
- **Secrets Gradle Plugin**: `2.0.1` (`gradle/libs.versions.toml`)
- **BuildConfig**: `buildFeatures.buildConfig = true` is enabled in `app/build.gradle.kts` (provides `BuildConfig.DEBUG` and `BuildConfig.IS_DEBUG`)
- **Firebase CLI**: `npm install -g firebase-tools` (for `firebase emulators:exec` / `firebase deploy`)
- **Node.js**: 20+ (for running `firestore.test.js` with `node --test` / `npm run test:rules`)
- **Secrets & Configuration**: `.env` (copied from `.env.example`, managed by the Secrets Gradle Plugin — do **not** store API keys in `local.properties`) and `app/google-services.json`.

> **Verified Versions Note**: The versions above are exact pinned values verified in this workspace as of `2026-12-29` (`./gradlew --version` build time `2026-01-29`, `gradle/libs.versions.toml`). Release notes:
> - Gradle 9.3.1: https://docs.gradle.org/9.3.1/release-notes.html
> - AGP 9.1.1: https://developer.android.com/build/releases/past-releases/agp-9-1-0-release-notes
> - Kotlin 2.4.21: https://kotlinlang.org/docs/whatsnew24.html
> - Firebase BOM 35.1.0: https://firebase.google.com/support/release-notes/android
> Do not downgrade without validating compatibility across all plugins.

### Secrets & Git Safety
- `.env` **must not** be committed. Copy from `.env.example`.
- `*.jks` / `*.keystore` keystores **must not** be committed.
- `app/google-services.json` — commit only for shared template projects; ignore for private enterprise projects (uncomment the corresponding line in `.gitignore`).
- Verify `.gitignore` covers: `.env`, `*.jks`, `local.properties`, `*.apk`, `*.aab`, emulator logs, and test reports.

> Android Studio auto-generates `~/.android/debug.keystore`; `debug.keystore.base64` is **not** shipped in this git repo (ignored by `.gitignore:12`). For deterministic debug signing across CI/devices, commit your own `debug.keystore.base64` and un-ignore it in `.gitignore`.

### Firebase Console Setup (one-time, per project)

#### 1. Create / select a Firebase project
- Firebase Console → **Add project** → name it `xsoft-cmms` (or your enterprise name).
- Enable **Google Analytics** (recommended).

#### 2. Register Android app
- Project Settings → **Your apps** → **Add app** → **Android**.
- Android package name: `com.aistudio.xsoftcmms.q7v2nm` (matches `applicationId`).
- App nickname: `Xsoft CMMS Android`.

#### 3. Register SHA-1 / SHA-256 (REQUIRED for Google Sign-In)
- Get fingerprints from your machine:
  ```bash
  # Debug (~/.android/debug.keystore or your local debug.keystore)
  keytool -list -v -keystore debug.keystore \
    -alias androiddebugkey -storepass android -keypass android
  # Release
  keytool -list -v -keystore my-upload-key.jks -alias upload
  ```
- Copy both **SHA-1** and **SHA-256** into Project Settings → **Your apps** → Android app → **Add fingerprint**.
- Download the updated `google-services.json` and place it at `app/google-services.json`.
- If you skip this step, Google Sign-In fails with `ApiException: 10 (DEVELOPER_ERROR)`.

> **Verify SHA-1 in `google-services.json`**: After downloading, open the file and confirm `oauth_client[].android_info[].certificate_hash` matches your keystore SHA-1 (lowercase hex, no colons). Mismatch → `ApiException: 10`.

#### 4. Enable Google Sign-In
- Firebase Console → **Authentication** → **Sign-in method** → **Google** → **Enable**.
- Configure the OAuth consent screen (External/Internal, support email, app name, scopes: `email`, `profile`, `openid`).
- Confirm `default_web_client_id` is generated inside `google-services.json` (used by `AuthRepository.kt` via `GetSignInWithGoogleOption`).

#### 5. Create named Firestore database
- Firebase Console → **Firestore Database** → **Create database** (Native mode, Start in production mode).
- Database ID (do **not** use `(default)`): this workspace is provisioned with `ai-studio-android-xsoftcmm-bbebf201-ecd9-486e-bf12-aff1da4f5c5d`. For a standalone project, create a named DB (e.g., `xsoft-cmms-prod`).

> The named database ID is read from `R.string.firestore_database_id` in `app/src/main/res/values/firebase_applet_config.xml`. Update both `AppModule.kt` usage (if changed) and this string resource when migrating projects.

- Region: choose closest to your users (e.g., `asia-southeast1`).
- Deploy security rules and indexes:
  ```bash
  firebase deploy --only firestore:rules,firestore:indexes
  ```

#### 6. Enable Firebase AI Logic
- Firebase Console → **Build** → **AI Logic** → **Get started**.
- Enable **Gemini Developer API** (Vertex AI is not required).
- Verify models are available: `gemini-4-hydrogen` (primary) and `gemini-3.5-flash-lite` (fallback).
- Do **not** place a Gemini API key in `.env` — Firebase AI Logic authenticates through Firebase App Check.

#### 6b. Enable Crashlytics
- Firebase Console → **Build** → **Crashlytics** → **Enable**.
- Rebuild and run the app once to confirm `"Crashlytics: enabled"` in logcat.
- Verify custom keys `version_name`, `is_debug`, and `vision_source` appear on recorded events.

#### 7. Configure App Check (REQUIRED for AI Vision & Firestore hardening)
- Firebase Console → **Build** → **App Check** → **Apps** → select the Android app.
- **Debug provider (dev)**: `DebugAppCheckProviderFactory` is installed in [`app/src/main/java/com/example/core/AppCheckHelper.kt`](app/src/main/java/com/example/core/AppCheckHelper.kt) when `BuildConfig.DEBUG` is true. Copy the debug token UUID from logcat (`DebugAppCheckProvider`) or pass it via intent extra `FIREBASE_APPCHECK_DEBUG_TOKEN`, then register it under **Manage debug tokens**.
- **Release provider**: this workspace uses `RecaptchaAppCheckProviderFactory` with `R.string.recaptcha_site_key` from `firebase_applet_config.xml`.

> **Note on `RecaptchaAppCheckProviderFactory` vs Play Integrity**: `AppCheckHelper` supports switching between `"recaptcha"` (default) and `"play_integrity"` via `FeatureFlags.APP_CHECK_PROVIDER` (see [ADR-0006](docs/adr/0006-play-integrity-migration.md)). If `R.string.play_integrity_cloud_project_number` is empty, it falls back cleanly to Recaptcha. To cut over:
> 1. Register release SHA-256 in Firebase Console → App Check → Apps → Play Integrity.
> 2. Populate `R.string.play_integrity_cloud_project_number`.
> 3. Flip `FeatureFlags.APP_CHECK_PROVIDER = "play_integrity"`.

- Enable enforcement for Firestore and AI Logic only after every client sends valid App Check tokens.

#### 8. Verify deployment
- Run the app on a physical device and sign in with Google → confirm `users/{uid}` is created with `lastLoginAt`.
- Run AI Vision online → confirm `source = CLOUD_PRIMARY` (`gemini-4-hydrogen`).
- If you see `PERMISSION_DENIED`, verify the App Check debug token (debug) or release provider key (release).

## ProGuard / R8 Notes
`app/proguard-rules.pro` ships keep rules for:
- Firebase core + Firestore + POJO serialization (`com.example.data.model.**`, `SyncOp`, `SensorReading`)
- Firebase AI Logic (`com.google.ai.**`, `com.google.firebase.ai.**`)
- Jetpack Credential Manager (`androidx.credentials.**`, `com.google.android.libraries.identity.googleid.**`)
- ARCore (`com.google.ar.core.**`, `com.google.ar.**`)
- CameraX (`androidx.camera.**`)
- Kotlin Coroutines volatile fields

If you add a new data class stored in Firestore, add a `-keep` rule for its package in `app/proguard-rules.pro`.

## Architecture & Directory Highlights
- `app/src/main/java/com/example/core/` — Manual DI (`AppModule`), `AppCheckHelper`
- `app/src/main/java/com/example/ar/` — `ArAvailability`, `ArGuidanceEngine`
- `app/src/main/java/com/example/data/ar/` — `ArGuidanceService`
- `app/src/main/java/com/example/data/auth/` — `AuthRepository` (Credential Manager)
- `app/src/main/java/com/example/data/ai/` — `VisionScannerService`, `VisionResult`, `ThinkingLevelCompat`, `OfflineVisionDefectClassifier`
- `app/src/main/java/com/example/data/firestore/` — `FirestoreErrors` (`firestoreExceptionToUiMessage`)
- `app/src/debug/java/com/example/data/export/` — `FirestoreRulesValidator` (debug-only; excluded from release APKs)
- `app/src/main/java/com/example/data/repository/` — `CmmsRepository`
- `app/src/main/java/com/example/data/sync/` — `OfflineSyncQueue`, `SyncConflictResolver`
- `app/src/main/java/com/example/data/iot/` — Deferred IoT stubs (`FeatureFlags.IOT_ENABLED = false`)
- `app/src/main/java/com/example/ui/` — Compose screens (`ar/`, `auth/`, `components/`, `forms/`, `screens/`, `theme/`, `viewmodel/`, `MainShell.kt`)
- `firestore.rules`, `firestore.indexes.json`, `firebase.json`, `package.json` — Zero-trust Firestore config, composite indexes & rules test runner

## Directory Structure
```text
├── .editorconfig                     # Code style rules
├── .github/
│   ├── dependabot.yml                # Weekly Gradle, npm & Actions updates
│   ├── PULL_REQUEST_TEMPLATE.md
│   ├── PULL_REQUEST_TEMPLATE.vi.md   # Vietnamese PR template
│   ├── ISSUE_TEMPLATE/{bug_report,bug_report.vi,feature_request}.md
│   └── workflows/android.yml         # CI: unit-tests, debug-apk, firestore-rules, sast, dependency-scan, npm-audit
├── .gitignore                        # Secrets, keystores, build outputs, IDE, logs
├── .env.example                      # Secrets Gradle Plugin template
├── LICENSE                           # Proprietary license
├── CHANGELOG.md                      # Version history (7.0.0 → 7.1.0)
├── CONTRIBUTING.md                   # Contribution guide
├── package.json                      # Node deps & test:rules script (@firebase/rules-unit-testing)
├── build.gradle.kts
├── settings.gradle.kts
├── gradle/
│   ├── libs.versions.toml            # Version Catalog (Compose BOM, Firebase BOM, Credential Manager, CameraX, ARCore, ProfileInstaller, Coroutines, Robolectric)
│   └── wrapper/gradle-wrapper.properties # Gradle 9.3.1
├── firebase.json                     # Firestore rules + indexes + emulator (port 8085)
├── firestore.rules                   # Zero-trust per-user rules
├── firestore.indexes.json            # Composite indexes
├── firestore.test.js                 # Firestore emulator rules test suite (11 tests)
├── PROMPTS.md                        # Prompt traceability log (PROMPT-62..75 + A1..A10 + B0..B7)
├── scripts/{check-licenses,check-ct}.sh # CI license check & manual CT verification script
├── scripts/check-coverage-gate.py    # JaCoCo coverage gate enforcement script
├── README.md                         # English documentation (this file)
├── docs/
│   ├── adr/
│   │   ├── 0001-mqtt-iot-deferred.md
│   │   ├── 0002-2fa-passkey-deferred.md
│   │   ├── 0003-digital-twin-3d-deferred.md
│   │   ├── 0004-minio-worm-deferred.md
│   │   ├── 0005-shared-firebase-project-risk.md
│   │   ├── 0006-play-integrity-migration.md
│   │   ├── 0007-resilience-root-tamper.md
│   │   └── 0008-test-strategy-and-coverage-gate.md
│   ├── ANDROID_V7_1_0_STATUS.md      # Release readiness status & owner checklist
│   ├── security/
│   │   ├── CERTIFICATE_TRANSPARENCY.md # CT posture & manual openssl verification
│   │   └── SYNC_QUEUE_ENCRYPTION.md  # SyncQueueCrypto AES-256-GCM evaluation
│   ├── performance/
│   │   ├── STARTUP_BENCHMARK.md      # Physical device startup & Baseline Profile guide
│   │   └── MINIFY_VERIFICATION.md    # R8 / minify smoke test & verbose log audit
│   ├── play/
│   │   └── RELEASE_NOTES_v7.1.0.md   # Play Store submission copy template
│   ├── assetlinks.json.example       # Optional App Links verification template
│   └── screenshots/                  # 6 UI preview mockups
└── app/
    ├── build.gradle.kts              # Module config (applicationId, minSdk=26, versionName=7.1.0, BuildConfig.IS_DEBUG, JaCoCo, signingConfigs)
    ├── google-services.json          # Firebase project configuration
    ├── proguard-rules.pro            # R8 / ProGuard keep rules
    ├── README.md                     # Vietnamese documentation & build guide
    └── src/
        ├── debug/java/com/example/
        │   └── data/export/FirestoreRulesValidator.kt   # Debug-only pre-flight validator
        ├── main/
        │   ├── AndroidManifest.xml   # CAMERA, INTERNET, ARCore optional, backup/locale config
        │   ├── baseline-prof.txt     # Startup Baseline Profile placeholder
        │   ├── res/
        │   │   ├── values/
        │   │   │   ├── firebase_applet_config.xml    # R.string.firestore_database_id, R.string.recaptcha_site_key
        │   │   │   ├── strings.xml                   # Default English strings
        │   │   │   └── themes.xml
        │   │   ├── values-vi/
        │   │   │   └── strings.xml                   # Vietnamese translations
        │   │   └── xml/
        │   │       ├── backup_rules.xml
        │   │       ├── data_extraction_rules.xml
        │   │       ├── file_paths.xml
        │   │       ├── locales_config.xml
        │   │       └── network_security_config.xml
        │   └── java/com/example/
        │       ├── MainActivity.kt   # Entry point + enableEdgeToEdge()
        │       ├── core/{AppModule,AppCheckHelper}.kt
        │       ├── core/rbac/AdminRbacPolicy.kt
        │       ├── core/resilience/ResilienceChecker.kt
        │       ├── ar/{ArAvailability,ArGuidanceEngine}.kt
        │       ├── data/
        │       │   ├── ai/{VisionScannerService,VisionResult,ThinkingLevelCompat,OfflineVisionDefectClassifier}.kt
        │       │   ├── ar/ArGuidanceService.kt
        │       │   ├── auth/AuthRepository.kt
        │       │   ├── catalog/{TechnicalCatalog,OperationFormsCatalog}.kt
        │       │   ├── export/ReportExporter.kt
        │       │   ├── firestore/FirestoreErrors.kt
        │       │   ├── iot/{FeatureFlags,IotGateway,SensorReading}.kt
        │       │   ├── model/CmmsModels.kt
        │       │   ├── privacy/AnalyticsConsentStore.kt
        │       │   ├── repository/CmmsRepository.kt
        │       │   └── sync/{OfflineSyncQueue,SyncConflictResolver,SyncQueueCrypto}.kt
        │       ├── ui/
        │       │   ├── MainShell.kt
        │       │   ├── ar/{ArRepairScreen,ArRepairViewModel}.kt
        │       │   ├── auth/{AuthScreen,AuthHelpers,AuthViewModel}.kt
        │       │   ├── components/CmmsComponents.kt   # Includes SyncStatusBadge
        │       │   ├── forms/{DynamicFieldComponents,SignaturePadCanvas}.kt
        │       │   ├── screens/{AccountDeletionScreen,AnalyticsConsentScreen,
        │       │   │            ArGuidanceOverlay,DashboardScreen,EquipmentScreen,
        │       │   │            MaintenanceScreen,OperationsScreen,OperationLogDialog,
        │       │   │            ReportsScreen,WorkflowApprovalScreen,InventoryQuickScreen,
        │       │   │            CrossAuditScreen,CameraAiScreen}.kt
        │       │   ├── theme/{Color,Theme,Type}.kt
        │       │   └── viewmodel/CmmsViewModel.kt
        │       └── util/{AppLog,ConnectivityMonitor,ImageCompressor}.kt
        ├── test/java/com/example/    # JUnit + Robolectric + Compose UI + MockK + Turbine (51 files: 50 suites / 215 tests + 1 manual checklist)
        │   ├── ArGuidanceAndVisionTest.kt
        │   ├── ExampleRobolectricTest.kt
        │   ├── ExampleUnitTest.kt
        │   ├── ReleaseMinificationSmokeTest.kt
        │   ├── ar/ArGuidanceServiceTest.kt
        │   ├── core/{AppCheckHelperTest,AppModuleTest,NetworkSecurityConfigTest}.kt
        │   ├── core/rbac/AdminRbacPolicyTest.kt
        │   ├── core/resilience/ResilienceCheckerTest.kt
        │   ├── data/ai/{OfflineVisionDefectClassifierTest,ThinkingLevelCompatTest,VisionScannerServiceTest}.kt
        │   ├── data/auth/{AuthRepositoryTest,AuthViewModelTest}.kt
        │   ├── data/catalog/{OperationFormsCatalogTest,TechnicalCatalogTest}.kt
        │   ├── data/export/ReportExporterTest.kt
        │   ├── data/firestore/FirestoreErrorsTest.kt
        │   ├── data/iot/{IotGatewayTest,SensorReadingTest}.kt
        │   ├── data/model/CmmsModelsTest.kt
        │   ├── data/privacy/AnalyticsConsentStoreTest.kt
        │   ├── data/repository/{CmmsRepositoryTest,CmmsRepositoryValidationTest}.kt
        │   ├── data/sync/{OfflineSyncQueueTest,SyncQueueCryptoTest}.kt
        │   ├── ui/MainShellTest.kt
        │   ├── ui/ar/{ArRepairScreenTest,ArRepairViewModelTest}.kt
        │   ├── ui/auth/{AuthHelpersTest,AuthScreenTest}.kt
        │   ├── ui/components/CmmsComponentsTest.kt
        │   ├── ui/forms/{DynamicFieldComponentsTest,SignaturePadCanvasTest}.kt
        │   ├── ui/screens/{AccountDeletionScreenTest,AnalyticsConsentScreenTest,
        │   │               ArGuidanceOverlayTest,CameraAiScreenTest,CrossAuditScreenTest,
        │   │               DashboardScreenTest,EquipmentScreenTest,InventoryQuickScreenTest,
        │   │               MaintenanceScreenTest,OperationsScreenTest,ReportsScreenTest,
        │   │               WorkflowApprovalScreenTest}.kt
        │   ├── ui/viewmodel/CmmsViewModelTest.kt
        │   └── util/{AppLogTest,ConnectivityMonitorTest,ImageCompressorTest}.kt
        └── androidTest/java/com/example/
            └── ExampleInstrumentedTest.kt
```

## Test Suite
Runs on the local JVM with JUnit 4, Robolectric (`sdk = [36]`), Compose UI Test (`ui-test-junit4`), `kotlinx-coroutines-test`, MockK, and Turbine (**215 unit & UI tests passing across 50 suites, 0 skipped**, plus 1 manual R8 checklist file), and **11 Firestore emulator rules tests** (`firestore.test.js`).

### Test Breakdown (215 total)
| File | Tests | Scope |
|---|---|---|
| `CmmsRepositoryTest` | 17 | asset CRUD + bounds + `updatedBy`, log sanitization, WO open force, completed lock, CM batch completion, `observeCollections` snapshots, `PERMISSION_DENIED` |
| `VisionScannerServiceTest` | 16 | `CLOUD_PRIMARY`, `CLOUD_FALLBACK` (429/503/`RESOURCE_EXHAUSTED`/`DEADLINE_EXCEEDED`), 400/401/403/AppCheck non-fallback, dual fail, timeout, URI/drawable decode, `scanImagesForForm`, `inspectEquipmentDefect` |
| `AuthRepositoryTest` | 15 | `currentUser`, `authState` null→user→null (Turbine), `signIn` success/cancel/`ApiException(10)`/invalid cred/missing Activity, `signOut`, `deleteAccount` success & failures |
| `AppCheckHelperTest` | 11 | debug override, `"recaptcha"` default, `"play_integrity"` with project number, fallback when missing, `ensureAppCheckToken` success/failure |
| `OfflineSyncQueueTest` | 11 | enqueue + drain, backoff 5× to `FAILED`, conflict `SKIP`, resume after kill, connectivity `start`/`stop` lifecycle |
| `OfflineVisionDefectClassifierTest` | 10 | overheat, corrosion, leak, crack, mixed overheat+leak priority, unknown fallback, partial corrupt JSON, corrupt cache safety, 15-item cap, WO template mapping |
| `AuthViewModelTest` | 9 | Turbine `Loading`→`Error`/`Success`, thrown exception, duplicate-call guard, cancellation, `signOut`, `deleteAccount` |
| `ConnectivityMonitorTest` | 9 | initial offline, refresh, callback transitions, null service, `awaitOnline`, transport labels, `SecurityException` fallback |
| `AuthHelpersTest` | 7 | Credential Manager nonce, Google ID token parsing, activity lookup, error mapping |
| `AdminRbacPolicyTest` | 6 | 1:1 shared matrix check, non-escalation, scope summary, full 6×8 role×action (48+8 null) & 6×21 role×module (126+21 null) matrix |
| `ResilienceCheckerTest` | 6 | root/test-keys/mounts/debugger/tamper SHA-256 checks, `NONE`/`MULTIPLE` signals |
| `SyncQueueCryptoTest` | 5 | plaintext default, AES-256-GCM envelope round-trip, legacy plaintext read, corrupt rejection |
| `AnalyticsConsentStoreTest` | 4 | defaults `false`, `setConsent(true/false)`, concurrent last-wins |
| `CmmsModelsTest` | 4 | `ScheduleUtils`, `AnomalyEvaluator`, `WorkOrder`/enum helpers |
| `CmmsViewModelTest` | 4 | initial state, filtering, anomaly handling, CRUD forwarding |
| `ImageCompressorTest` | 4 | no-upscale, scale-down ≤1920px, deterministic SHA-256, missing file |
| `IotGatewayTest` | 4 | `FeatureFlags.IOT_ENABLED == false`, `DisabledIotGateway`, `MqttIotGateway` guard, `SensorReading` |
| `OperationsScreenTest` | 4 | active form render, month shifts, scanner dialog, search input |
| `ThinkingLevelCompatTest` | 4 | `LOW` (0), `MINIMAL` (128), `MEDIUM`/`HIGH`, unknown fallback |
| `AccountDeletionScreenTest` | 3 | confirm success, failure error display, cancel callback |
| `AppModuleTest` | 3 | singleton identity, non-null provider graph, default `FeatureFlags` |
| `AuthScreenTest` | 3 | Google Sign-In button, loading/error states, retry callback |
| `CameraAiScreenTest` | 3 | screen & buttons, offline rust sample card, create WO callback |
| `CmmsRepositoryValidationTest` | 3 | debug-only `FirestoreRulesValidator`, `SyncConflictResolver` |
| `DashboardScreenTest` | 3 | empty state seed button, error banner, AI scan & export callbacks |
| `EquipmentScreenTest` | 3 | list item render, add dialog trigger, AR repair callback |
| `MaintenanceScreenTest` | 3 | open WO complete, completed state label, new WO dialog |
| `ReportExporterTest` | 3 | CSV/XLSX asset register & BM.QT.KT.04.03 month export, FileProvider failure |
| `TechnicalCatalogTest` | 3 | 17 technical systems, forms catalog, unique codes |
| `WorkflowApprovalScreenTest` | 3 | RBAC-gated Approve/Return/Reject controls (`w600dp-h915dp` viewport) |
| `AnalyticsConsentScreenTest` | 2 | Enable → `true`, Skip → `false` |
| `AppLogTest` | 2 | debug-gated `v/d/i`, always-on `w/e` |
| `ArGuidanceAndVisionTest` | 2 | AR session step navigation, offline defect classifier |
| `ArGuidanceOverlayTest` | 2 | 3D fallback overlay render & step switching |
| `ArGuidanceServiceTest` | 2 | ordered `RepairStep` loading + checklist sync, `ArAvailability` fallback |
| `ArRepairScreenTest` | 2 | camera permission / fallback UI & step controls |
| `ArRepairViewModelTest` | 2 | AR session step transitions & completion callback |
| `FirestoreErrorsTest` | 2 | code mapping, nested cause unwrap |
| `InventoryQuickScreenTest` | 2 | quick stock render & adjustment callback |
| `NetworkSecurityConfigTest` | 2 | `cleartextTrafficPermitted="false"`, system trust anchor |
| `OperationFormsCatalogTest` | 2 | BM.QT.KT.04.03 form catalog schema & unique field keys |
| `ReportsScreenTest` | 2 | report export controls & period scroll (`w412dp-h915dp`) |
| `CmmsComponentsTest` | 1 | `SyncStatusBadge` & shared UI components (`w412dp-h1400dp`) |
| `CrossAuditScreenTest` | 1 | cross-audit checklist render |
| `DynamicFieldComponentsTest` | 1 | renders all 11 dynamic field types & callbacks |
| `ExampleRobolectricTest` | 1 | baseline Robolectric smoke test |
| `ExampleUnitTest` | 1 | baseline JVM smoke test |
| `MainShellTest` | 1 | bottom nav destinations & shell state |
| `SensorReadingTest` | 1 | `SensorReading` validation & defaults |
| `SignaturePadCanvasTest` | 1 | stroke ordering, undo, clear |

### Coverage (JaCoCo)
Run `./gradlew :app:jacocoTestReport` → HTML report at `app/build/reports/jacoco/jacocoTestReport/html/index.html` and XML at `app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml`. CI enforces `scripts/check-coverage-gate.py` and uploads HTML + XML reports (`retention-days: 14`).

**Quality Gate Target**: **55.0% line** overall threshold (`data/ai` gate: `>= 55.0%` line / `>= 46.0%` branch — exceeded). All figures below use unified **line** / **branch** metrics.

**Baseline → Current (v7.1.0)**: overall moved from `10.3% line / 8.7% branch` to **`84.7% line / 63.8% branch`**. Combined data layer (`com.example.data.*`) coverage is **`91.2% line / 78.6% branch`**.

| Package | Line % | Branch % |
|---|---|---|
| `ar` | 75.2% (124/165) | 54.2% (13/24) |
| `core` | 96.3% (78/81) | 91.7% (33/36) |
| `core/rbac` | 100.0% (131/131) | 87.2% (34/39) |
| `core/resilience` | 75.9% (44/58) | 49.2% (32/65) |
| `data/ai` | **94.2% (507/538)** | **83.3% (220/264)** |
| `data/ar` | 1.4% (1/71) | 0.0% (0/51) |
| `data/auth` | 79.4% (77/97) | 66.7% (16/24) |
| `data/catalog` | 98.5% (193/196) | 100.0% (2/2) |
| `data/export` | 97.4% (262/269) | 82.1% (87/106) |
| `data/firestore` | 79.0% (49/62) | 56.9% (29/51) |
| `data/iot` | 100.0% (11/11) | N/A (0/0) |
| `data/model` | 99.5% (184/185) | 78.3% (47/60) |
| `data/privacy` | 100.0% (13/13) | 100.0% (2/2) |
| `data/repository` | 94.3% (266/282) | 99.2% (121/122) |
| `data/sync` | 94.3% (300/318) | 89.5% (102/114) |
| **Data layer (`com.example.data.*`)** | **91.2% (1863/2042)** | **78.6% (626/796)** |
| `ui` (`MainShell`) | 73.3% (308/420) | 45.7% (37/81) |
| `ui/ar` | 81.5% (410/503) | 52.0% (103/198) |
| `ui/auth` | 95.4% (355/372) | 78.9% (71/90) |
| `ui/components` | 88.2% (157/178) | 80.8% (21/26) |
| `ui/forms` | 72.5% (187/258) | 46.2% (54/117) |
| `ui/screens` | 82.2% (2271/2764) | 56.6% (503/889) |
| `ui/theme` | 100.0% (132/132) | N/A (0/0) |
| `ui/viewmodel` | 80.1% (125/156) | 33.8% (25/74) |
| `util` | 98.3% (115/117) | 79.7% (59/74) |
| `root` (`MainActivity`/`Application`) | 0.0% (0/60) | 0.0% (0/16) |
| **Overall (incl. Compose UI)** | **84.7% (6299/7437)** | **63.8% (1611/2525)** |

`data/ai` breakdown: `OfflineVisionDefectClassifier.kt` **100.0% line / 89.5% branch**, `ThinkingLevelCompat.kt` **100.0% line / 100.0% branch**, `VisionResult.kt` **100.0% line**, `VisionScannerService.kt` **90.7% line / 78.9% branch**. `core` breakdown: `AppModule.kt` **100.0% line**, `AppCheckHelper.kt` **95.6% line / 91.7% branch**.

> Note: `data/ar` (`ArGuidanceService.kt`) is at **1.4% line / 0.0% branch** coverage because ARCore session cannot run in Robolectric; covered by manual AR QA on device (`DEV-10`). See [`docs/ANDROID_V7_1_0_STATUS.md`](docs/ANDROID_V7_1_0_STATUS.md).

## CI (GitHub Actions)
Workflow: [`.github/workflows/android.yml`](.github/workflows/android.yml)
Runs on every push/PR to `main` or `develop` (JDK 21, `concurrency` with `cancel-in-progress: true`):
- Job `unit-tests` (**blocking**): 215 JVM/Robolectric/Compose UI tests + JaCoCo coverage report + `scripts/check-coverage-gate.py` + uploads `test-reports` & `jacoco-report` (`retention-days: 14`)
- Job `debug-apk`: `:app:assembleDebug` + `app-debug.apk` artifact (`retention-days: 14`)
- Job `firestore-rules` (**blocking**): 11 emulator tests via `firestore.test.js`
- Job `sast` (`continue-on-error: true`): Semgrep `p/kotlin` + `p/android` + Code Scanning upload (`github/codeql-action/upload-sarif@v3`) + `sarif` artifact (`retention-days: 14`)
- Job `dependency-scan` (**blocking on `scripts/check-licenses.sh`**): Gradle runtime dependency tree + `scripts/check-licenses.sh` (blocks GPL/AGPL/LGPL/SSPL) + non-blocking `license-checker --summary` + `dependency-report` artifact (`retention-days: 14`)
- Job `npm-audit` (`continue-on-error: true`): `npm audit --audit-level=high`

> Local tooling waivers (cloud build container): **`CON-07`** (Semgrep CLI unavailable locally; runs in CI `sast` job on push/PR) and **`CON-08`** (`PyYAML` unavailable; validated via `scripts/yaml_sanity.py` + `npx -y yaml-lint`). See [`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md).

### Dependabot
[`.github/dependabot.yml`](.github/dependabot.yml) opens weekly PRs for:
- Gradle dependencies (grouped: Firebase, AndroidX, Kotlin)
- npm dependencies (`package.json`)
- GitHub Actions versions

## Deferred Features & Architecture Decision Records (ADRs)
- [ADR-0001: Live MQTT / IoT Sensor Ingestion](docs/adr/0001-mqtt-iot-deferred.md)
- [ADR-0002: Server-Side 2FA & Passkey Management](docs/adr/0002-2fa-passkey-deferred.md)
- [ADR-0003: 3D Digital Twin Web Views](docs/adr/0003-digital-twin-3d-deferred.md)
- [ADR-0004: MinIO WORM Log Archiving](docs/adr/0004-minio-worm-deferred.md)
- [ADR-0005: Shared Firebase Project for Debug and Release](docs/adr/0005-shared-firebase-project-risk.md)
- [ADR-0006: Migrate App Check from Recaptcha to Play Integrity](docs/adr/0006-play-integrity-migration.md)
- [ADR-0007: Resilience — Root Detection and Anti-Tamper](docs/adr/0007-resilience-root-tamper.md)
- [ADR-0008: Test Strategy and Coverage Gate](docs/adr/0008-test-strategy-and-coverage-gate.md)

## Known Limitations
- **Minimum Android Version**: Android 8.0 (API 26) or newer.
- **ARCore Optional**: Devices without ARCore support or camera permission fall back to CameraX 2D preview / simulated overlay.
- **App Check & Cloud AI**: Cloud AI Vision calls require network connectivity and valid Firebase App Check attestation; offline defect classification runs locally on-device.
- **Network Security & CT**: `network_security_config.xml` enforces `cleartextTrafficPermitted="false"` (verified via `NetworkSecurityConfigTest`). Google-managed CAs provide embedded SCTs; TLS pinning is intentionally disabled to avoid rotation outages. See [`docs/security/CERTIFICATE_TRANSPARENCY.md`](docs/security/CERTIFICATE_TRANSPARENCY.md) and manual `scripts/check-ct.sh`.
- **Crash Reporting**: Firebase Crashlytics + Analytics enabled. View crashes at Firebase Console → Crashlytics. Non-fatal exceptions from `AppCheckHelper` are recorded with custom keys (`version_name`, `is_debug`, `vision_source`).
- **ANR Monitoring**: Android Vitals (Play Console) tracks ANRs after release. Local testing: `adb shell am monitor` → trigger ANR → `adb bugreport`.
- **Offline Sync Persistence & Optional Encryption**: `SyncOp` items persist in `context.filesDir/xsoft_sync_ops.json` wrapped by `SyncQueueCrypto` (`FeatureFlags.SYNC_QUEUE_ENCRYPTED = false` default; zero-dep AndroidKeyStore AES-256-GCM envelope with legacy plaintext read compatibility — see [`docs/security/SYNC_QUEUE_ENCRYPTION.md`](docs/security/SYNC_QUEUE_ENCRYPTION.md)).
- **Backup Rules**: `android:allowBackup="false"` plus explicit exclusions for `xsoft_sync_ops.json`, `xsoft_offline_queue.json`, and `firebase_app_check.xml` (`backup_rules.xml` + `data_extraction_rules.xml`) prevent leaking queued ops or App Check tokens across devices.
- **Baseline Profile**: `androidx.profileinstaller:1.4.0` and placeholder `app/src/main/baseline-prof.txt` are included; generated Macrobenchmark rules should be captured on an API 33+ device before Play Store launch. See [`docs/performance/STARTUP_BENCHMARK.md`](docs/performance/STARTUP_BENCHMARK.md) and [Baseline Profiles guide](https://developer.android.com/topic/performance/baselineprofiles/overview).
- **Release Minification Rollout**: `isMinifyEnabled = false` is kept as safe default (see [`docs/performance/MINIFY_VERIFICATION.md`](docs/performance/MINIFY_VERIFICATION.md) and `ReleaseMinificationSmokeTest.kt`). To enable:
  1. Run `./gradlew :app:assembleRelease` with `isMinifyEnabled = true`.
  2. Install APK on a physical device.
  3. Sign in with Google (test Credential Manager reflection).
  4. Open AI Vision (test Firebase AI Logic).
  5. Open AR Repair (test ARCore reflection).
  6. Open Offline Sync queue (test Firestore serialization).
  7. Verify no `ClassNotFoundException` / `NoSuchFieldException` in logcat.
  8. If crash: add `-keep` rule in `proguard-rules.pro`, rebuild, retest.
  9. Once green: run full Release QA Test Matrix (Section 5).
  10. Commit `isMinifyEnabled = true` + updated `proguard-rules.pro`.
- **Release Versioning**: `versionCode` reads `VERSION_CODE` from the environment (default `1`); `versionName = "7.1.0"`.
- **Debug-only Validator**: `FirestoreRulesValidator` lives in `app/src/debug/` and is excluded from release APKs.

## Build & Release Commands

### Step 1: Open Project in Android Studio
1. Extract export package `xsoft-cmms-v7.1.0-*.tar.gz`.
2. Open **Android Studio Ladybug+** → **File → Open** → select project root (containing `settings.gradle.kts`).
3. Wait for Gradle Sync to complete.

### Step 2: Configure `local.properties` (`sdk.dir` on PC only)
> Note: Only create `local.properties` on a local machine if Gradle cannot locate the Android SDK automatically. **Do not** place API keys in `local.properties`.

```properties
# Windows:
sdk.dir=C:\\Users\\<User>\\AppData\\Local\\Android\\Sdk

# macOS:
sdk.dir=/Users/<User>/Library/Android/sdk

# Linux:
sdk.dir=/home/<User>/Android/Sdk
```

### Step 3: Configure Secrets & Firebase
```bash
cp .env.example .env
# Fill real values (if integrating third-party services) into .env
```
- When connecting to a separate enterprise Firebase project, download `google-services.json` from Firebase Console and place it at `app/google-services.json`.

### Step 4: Generate Keystore for Release / Play Store
Run once and store the `.jks` file safely outside Git:

```bash
keytool -genkey -v -keystore my-upload-key.jks -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

For debug builds, Android Studio auto-generates `~/.android/debug.keystore`. If you maintain your own local `debug.keystore` (not shipped in git), inspect SHA-1 / SHA-256:
```bash
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
```

### Step 5: Build Debug APK
```bash
./gradlew --version
./gradlew :app:assembleDebug
```
Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

Install directly onto a physical Android device over USB debugging:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Step 6: Build Release APK & App Bundle (`.aab`)
```bash
export VERSION_CODE="$(git rev-list --count HEAD)"  # or positive integer
export KEYSTORE_PATH="$(pwd)/my-upload-key.jks"
export STORE_PASSWORD="<STORE_PASSWORD>"
export KEY_PASSWORD="<KEY_PASSWORD>"

./gradlew :app:assembleRelease :app:bundleRelease
```
Outputs:
- **Release APK**: `app/build/outputs/apk/release/app-release.apk`
- **Release AAB (Google Play)**: `app/build/outputs/bundle/release/app-release.aab`

#### Debug vs Release Application IDs
- **Current Workspace**: Both `debug` and `release` share `com.aistudio.xsoftcmms.q7v2nm` so `app/google-services.json` and the AI Studio streaming emulator stay aligned (using `BuildConfig.IS_DEBUG` to distinguish build types).
- **Optional Side-by-Side Installs**: To install debug and release simultaneously on one device, add `applicationIdSuffix = ".debug"` and `versionNameSuffix = "-debug"` under `buildTypes.debug`, register `com.aistudio.xsoftcmms.q7v2nm.debug` (+ SHA-1/SHA-256) as a second Android app in Firebase Console, and download the updated `google-services.json`.

### Step 7: Run Unit Tests, JaCoCo Coverage & Firestore Rules Tests
```bash
./gradlew :app:testDebugUnitTest :app:jacocoTestReport
npm run test:rules
```

## Google Play Release
1. Build AAB: `./gradlew :app:bundleRelease` (with `VERSION_CODE` and upload keystore env vars set).
2. Upload to **Play Console → Internal testing → Create new release**.
3. Add internal testers (email list) → Save → Review → Start rollout.
4. After QA passes: promote to **Closed testing** → **Open testing** → **Production**.
5. Enable **Play App Signing** (recommended) and keep the upload keystore backed up safely.
- Release notes template: [`docs/play/RELEASE_NOTES_v7.1.0.md`](docs/play/RELEASE_NOTES_v7.1.0.md)

## Firebase Deployment Checklist
Before shipping any APK (see [`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md)):

| Check | Owner / Evidence / Status |
|---|---|
| - [ ] `firebase deploy --only firestore:rules,firestore:indexes` succeeded. | Firebase Owner / `firestore.rules`, `firestore.indexes.json` / `BLOCKED_CONSOLE` (`CON-05`) |
| - [ ] Deployed rules match local `firestore.rules` (verify via `firebase firestore:rules:get`). | Firebase Owner / Console diff output / `BLOCKED_CONSOLE` (`CON-05`) |
| - [ ] Composite indexes are built (Firebase Console → Firestore → Indexes → all **Enabled**). | Firebase Owner / Console screenshot / `BLOCKED_CONSOLE` (`CON-05`) |
| - [ ] App Check providers configured for Firestore and AI Logic (Debug for dev, `RecaptchaAppCheckProviderFactory` / optional Play Integrity for release). | Firebase Owner / [ADR-0006](docs/adr/0006-play-integrity-migration.md) / `BLOCKED_CONSOLE` (`CON-01`) |
| - [ ] Debug tokens registered for dev machines (Firebase Console → App Check → Manage debug tokens). | Firebase Owner / Manage debug tokens list / `BLOCKED_CONSOLE` (`CON-05`) |
| - [ ] Google Sign-In OAuth consent screen published. | Firebase Owner / Cloud Console OAuth screen / `BLOCKED_CONSOLE` (`CON-04`) |
| - [ ] SHA-1 and SHA-256 registered for both debug and release keystores. | Firebase Owner / `keytool -list -v` + Console fingerprints / `BLOCKED_CONSOLE` (`CON-03`) |
| - [ ] `app/google-services.json` matches the active Firebase project. | Firebase Owner / [ADR-0005](docs/adr/0005-shared-firebase-project-risk.md) / `BLOCKED_CONSOLE` (`CON-06`) |

## Troubleshooting (Common Build & Runtime Errors)
1. **`SDK location not found`**: Open in Android Studio (auto-generates `local.properties`) or export `ANDROID_SDK_ROOT=/path/to/Android/Sdk`.
2. **`Keystore file 'my-upload-key.jks' not found` or `wrong alias`**: Export `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD`, and verify `-alias upload` matches `app/build.gradle.kts`.
3. **`Unsupported class file major version` / JDK version mismatch**: Select **JDK 17** or **JDK 21** under *Settings → Build Tools → Gradle → Gradle JDK*.
4. **`Execution failed for task ':app:processDebugGoogleServices'`**: Confirm the Android app package name in `app/google-services.json` matches `applicationId` (`com.aistudio.xsoftcmms.q7v2nm`).
5. **`INSTALL_FAILED_UPDATE_INCOMPATIBLE`**: The installed APK uses a different keystore signature — run `adb uninstall com.aistudio.xsoftcmms.q7v2nm` (or `.debug` if using `applicationIdSuffix = ".debug"`) and reinstall.
6. **`ApiException: 10 (DEVELOPER_ERROR)` during Google Sign-In**: SHA-1/SHA-256 fingerprints are missing from Firebase Console — see **Firebase Console Setup (Step 3)** and re-download `google-services.json`.
7. **`PERMISSION_DENIED` when calling AI Vision**: App Check token is unregistered (debug) or release attestation is misconfigured — see **Firebase Console Setup (Step 7)**.
8. **`firebase: command not found`**: Install Firebase CLI globally via `npm install -g firebase-tools`.
9. **`Cannot find module 'firebase-admin'` (or `@firebase/rules-unit-testing`)**: Run `npm install` in the repo root (uses `package.json`).

---

## Firebase Project Separation Strategy (Recommended for production)

**Current state (v7.1.0)**: Debug and release share `applicationId = com.aistudio.xsoftcmms.q7v2nm` and the same Firebase project (see [ADR-0005](docs/adr/0005-shared-firebase-project-risk.md)). This is a **security risk** for production:
- Any developer with `~/.android/debug.keystore` can authenticate to prod Firestore (if debug SHA-1 is registered).
- Debug builds can pollute production data.

**Recommended separation**:
1. Create two Firebase projects: `xsoft-cmms-prod` and `xsoft-cmms-dev`.
2. Add `applicationIdSuffix = ".dev"` to `buildTypes.debug`.
3. Register `com.aistudio.xsoftcmms.q7v2nm.dev` in `xsoft-cmms-dev`.
4. Place two files at `app/src/debug/google-services.json` and `app/src/release/google-services.json`.
5. Maintain separate `firestore.rules` per project (dev relaxed; prod strict).
6. Use separate App Check debug tokens per project.
7. Enable `googleServices.disableVersionCheck = true` if needed.

**If keeping the shared project (v7.1.0 default)**:
- Keep `firestore.rules` strict (verified by `firestore.test.js`).
- Register debug SHA-1 only for internal testers.
- Monitor Firestore logs for unexpected writes and enforce App Check after QA.

---

## Release QA Test Matrix

### Devices (minimum coverage)
| Device | Android Version | API | Why |
|---|---|---|---|
| Pixel 6 | Android 14 | 34 | Reference, ARCore supported |
| Samsung Galaxy A14 | Android 13 | 33 | Mid-range, ARCore optional |
| Xiaomi Redmi 9A | Android 10 | 29 | Low-end, no ARCore |
| Emulator | Android 8.0 | 26 | `minSdk` floor |

### Network Scenarios
| Scenario | Steps | Pass Criteria |
|---|---|---|
| Online | Default network | Sign-In OK, AI Vision `CLOUD_PRIMARY`, Sync online |
| Offline | Airplane mode | Queue `pendingCount > 0`, badge visible |
| Flaky | Toggle airplane mode 3× | Queue drains, no duplicate writes |
| Slow | Network Throttle → 3G | No ANR; requests time out gracefully |

### Permission Scenarios
| Permission | Scenario | Pass Criteria |
|---|---|---|
| Camera | Deny | AR Repair falls back to CameraX 2D; AI Vision prompts for permission |
| Camera | Grant | AR overlay + AI Vision work normally |
| Network | Airplane mode | Offline mode UI; queue persists |

### Build Type Scenarios
| Build | ApplicationId | Expected |
|---|---|---|
| Debug | `com.aistudio.xsoftcmms.q7v2nm` | Firebase prod; `BuildConfig.IS_DEBUG == true` |
| Release | `com.aistudio.xsoftcmms.q7v2nm` | Firebase prod; `BuildConfig.IS_DEBUG == false`; `isMinifyEnabled = false` |

### Sign-Off
- [ ] `BLOCKED_DEVICE` (`DEV-07`, owner: QA Lead) — All matrix rows pass ([`docs/play/QA_DEVICE_REPORT_TEMPLATE.md`](docs/play/QA_DEVICE_REPORT_TEMPLATE.md)).
- [ ] `BLOCKED_DEVICE` (`DEV-05`, owner: QA Lead) — Zero Crashlytics crashes in 24h soak test (`scripts/qa-device-checklist.sh soak --duration 24h`).
- [ ] `BLOCKED_DEVICE` (`DEV-05`, owner: QA Lead) — No new ANRs in Play Vitals ([`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md)).

---

## Google Play Data Safety Form (required)

### Data Collected
| Type | Collected | Shared | Purpose | Optional |
|---|---|---|---|---|
| Email | Yes | No | Account (Google Sign-In) | No |
| Name | Yes | No | Account | No |
| User ID (Firebase UID) | Yes | No | Account | No |
| App activity (WorkOrder, Equipment logs) | Yes | No | App functionality | No |
| Crash logs (Crashlytics) | Yes | No | Diagnostics | No |
| Analytics (Firebase Analytics) | Yes | No | Analytics | Yes |
| Camera (AI Vision, AR Repair) | Yes (on-device or Firebase AI) | No | App functionality | Yes |
| Files (sync queue) | Yes | No | App functionality | No |

### Data Security
- Data encrypted in transit (TLS 1.2+).
- Data encrypted at rest (Firebase Firestore default).
- Users can delete their account via **Reports → Account & Settings → Delete Account & Data** (`AccountDeletionScreen`) or email `<support@domain>`.
- Privacy Policy URL: `https://<your-domain>/privacy` (host publicly before Play submission).

### Required Implementations (verify before submit)
- [x] In-app **Account Deletion** screen (`AccountDeletionScreen` + `AuthViewModel.deleteAccount()`).
- [ ] `BLOCKED_DOMAIN` (`DOM-01`) — Public Privacy Policy URL — owner: Product / Legal Owner — criteria: hosted `https://<domain>/privacy` + link from app About ([`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md)).
- [ ] `BLOCKED_DOMAIN` (`DOM-02`) — Data retention statement — owner: Product / Legal Owner — criteria: documented in Privacy Policy + Play Console form ([`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md)).

---

## OWASP MASVS Checklist (L1 — baseline)

### MASVS-STORAGE
- [x] No secrets in SharedPreferences/logs/source.
- [x] `.env` excluded via `.gitignore`.
- [x] Evaluated & implemented opt-in AES-256-GCM encryption for `xsoft_sync_ops.json` (`SyncQueueCrypto`, default `SYNC_QUEUE_ENCRYPTED = false` — see [`docs/security/SYNC_QUEUE_ENCRYPTION.md`](docs/security/SYNC_QUEUE_ENCRYPTION.md)).
- [ ] `BLOCKED_DEVICE` (`DEV-06`, owner: Security Owner) — OEM keystore QA for `SyncQueueCrypto` (`SYNC_QUEUE_ENCRYPTED = true` on API 26/29/33/34, zero `KeyPermanentlyInvalidatedException` regressions).
- [x] App Check token managed by Firebase SDK.

### MASVS-CRYPTO
- [x] TLS 1.2+ enforced by Firebase SDK.
- [x] Standard platform `AndroidKeyStore` AES-256-GCM only (no custom crypto algorithms).
- [x] No hardcoded keys.

### MASVS-AUTH
- [x] Google Sign-In uses Credential Manager (not deprecated `GoogleSignIn`).
- [x] Firebase Auth tokens are short-lived with automatic refresh.
- [x] App Check attestation enforced before AI Logic calls.
- [x] Sign-out clears credential state and local UI state.

### MASVS-NETWORK
- [x] `network_security_config.xml` present (optional commented TLS pinning).
- [x] `cleartextTrafficPermitted="false"`.
- [x] Certificate Transparency posture documented + manual `scripts/check-ct.sh` provided (see [`docs/security/CERTIFICATE_TRANSPARENCY.md`](docs/security/CERTIFICATE_TRANSPARENCY.md)).

### MASVS-PLATFORM
- [x] `allowBackup="false"` plus backup/data extraction rules exclude sensitive files.
- [x] `FileProvider` (`file_paths.xml`) scopes shared exports.
- [ ] `BLOCKED_DOMAIN` (`DOM-03`, owner: Release / Web Owner) — Validate any enabled App Links (`assetlinks.json`) hosted at `https://<domain>/.well-known/assetlinks.json` (see [`docs/assetlinks.json.example`](docs/assetlinks.json.example) & [`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md)).
- [x] No unvalidated `WebView`.

### MASVS-CODE
- [ ] `BLOCKED_DEVICE` (`DEV-01`, owner: QA Lead) — Enable `isMinifyEnabled = true` for release after QA — criteria: release smoke test passes with zero `ClassNotFoundException` / `NoSuchFieldException` (see [`docs/performance/MINIFY_VERIFICATION.md`](docs/performance/MINIFY_VERIFICATION.md)).
- [x] `debuggable false` for release builds.
- [ ] `BLOCKED_DEVICE` (`DEV-02`, owner: QA Lead) — Verbose logs: static migration to `AppLog` DONE; device Release Logcat verification (`zero v/d/i lines`) — see [`docs/performance/MINIFY_VERIFICATION.md`](docs/performance/MINIFY_VERIFICATION.md).
- [x] No `WebView.setJavaScriptEnabled(true)`.

### MASVS-RESILIENCE
- [x] Root detection heuristic implemented (non-blocking default `RESILIENCE_ENFORCE = false` — see [ADR-0007](docs/adr/0007-resilience-root-tamper.md)).
- [x] Anti-tamper signature check implemented (`BuildConfig.EXPECTED_CERT_SHA256` from env, non-blocking default — see [ADR-0007](docs/adr/0007-resilience-root-tamper.md)).
- [ ] `BLOCKED_CONSOLE` (`CON-01`, owner: Firebase Owner) — Play Integrity App Check cutover (code prep DONE via `FeatureFlags.APP_CHECK_PROVIDER`; Console SHA-256 & Cloud project number pending — see [ADR-0006](docs/adr/0006-play-integrity-migration.md)).

### MASVS-PRIVACY
- [x] Camera permission requested at use-time.
- [x] Analytics opt-in (`AnalyticsConsentScreen` + `AnalyticsConsentStore`).
- [x] In-app Account Deletion (`AccountDeletionScreen`).

### TLS Pinning (Optional)
Firebase endpoints are protected by Google-managed CAs. TLS pinning is **not recommended** unless you maintain a rotation process before certificate expiry. Uncomment the `domain-config` block in `app/src/main/res/xml/network_security_config.xml` if required by enterprise policy.

---

## Dependency License Audit

### Gradle Dependencies (main & test)
| Dependency | License | Compatible with Proprietary |
|---|---|---|
| Kotlin stdlib | Apache-2.0 | ✅ |
| Jetpack Compose | Apache-2.0 | ✅ |
| Firebase (BOM 35.1.0) | Apache-2.0 | ✅ |
| Credential Manager | Apache-2.0 | ✅ |
| CameraX | Apache-2.0 | ✅ |
| ARCore | Apache-2.0 (SDK) / Google ARCore Terms | ⚠️ Check TOS |
| Google Play Services | Google Terms | ⚠️ Check TOS |
| Kotlinx Coroutines | Apache-2.0 | ✅ |
| DataStore Preferences | Apache-2.0 | ✅ |
| Robolectric (test) | MIT | ✅ |
| JUnit 4 (test) | EPL-1.0 | ✅ |
| MockK (test) | Apache-2.0 | ✅ |
| Turbine (test) | Apache-2.0 | ✅ |

### npm Dependencies (test)
| Dependency | License | Compatible |
|---|---|---|
| `firebase-admin` | Apache-2.0 | ✅ |
| `@firebase/rules-unit-testing` | Apache-2.0 | ✅ |

### How to Audit
```bash
# Gradle dependency tree
./gradlew :app:dependencies > app-deps.txt
# Optional license report plugin: add com.github.jk1.dependency-license-report
# npm
npx license-checker --summary
```
Forbidden licenses: GPL / AGPL / LGPL, SSPL, unreviewed custom commercial. Recommended: Apache-2.0, MIT, BSD-2/3, ISC.

---

## Accessibility (a11y)

### Implemented
- Material 3 color contrast ratios ≥ 4.5:1 (Obsidian/Gold/Crimson palette).
- Descriptive `contentDescription` on icon buttons (`MainShell`, `ArRepairScreen`, `EquipmentScreen`, `ReportsScreen`).
- Touch targets ≥ 48dp across primary controls.
- Font scaling uses `sp` for text and `dp` for layout.

### Not Implemented (Known Limitations)
- Full keyboard navigation across every form.
- Screen reader deep-link announcements.
- Custom high-contrast mode flags.

### Testing
- Enable TalkBack: **Settings → Accessibility → TalkBack**.
- Test **Settings → Display → Font size → Largest**.
- `adb shell settings put secure enabled_accessibility_services com.google.android.marvin.talkback/com.google.android.marvin.talkback.TalkBackService`.

---

## Performance

### Baseline Profile
- `app/src/main/baseline-prof.txt` is a starter placeholder.
- Generate real rules on hardware with a `:baselineprofile` Macrobenchmark module and replace `app/src/main/baseline-prof.txt`.

### Startup Metrics (v7.1.0 baseline)
| Metric | Value | Target |
|---|---|---|
| Cold start (Pixel 6, API 34) | _measure on device_ | < 1.5s |
| Warm start | _measure on device_ | < 500ms |
| Frame drop during scroll | _measure on device_ | < 5% |

### How to Measure
Full procedure: [`docs/performance/STARTUP_BENCHMARK.md`](docs/performance/STARTUP_BENCHMARK.md)
- Cold start: `adb shell am start -W -n com.aistudio.xsoftcmms.q7v2nm/com.example.MainActivity` (3× median).
- Frame drop: `adb shell dumpsys gfxinfo com.aistudio.xsoftcmms.q7v2nm framestats`.

---

## Analytics & Telemetry

### Enabled
- Firebase Analytics (opt-in on first launch via `AnalyticsConsentScreen`).
- Firebase Crashlytics (crashes + non-fatal exceptions).
- Firebase Performance Monitoring (optional; not bundled by default).

### GDPR / CCPA Compliance
- First-launch prompt: `"Enable analytics to help improve Xsoft CMMS"` → **Enable** / **Skip**.
- Disabled by default until explicit consent; persisted in Jetpack DataStore (`xsoft_privacy_prefs` → `user_consent_analytics`).
- Toggle anytime under **Reports → Account & Settings → Anonymous Analytics**.

### Data Collected
- Screen views, session duration, crash reports, device model, OS version.
- **No PII**: no email, no user ID, no location.

---

## Backup/Restore Testing

### Verify Backup Exclusion
```bash
# Android 11- (API 29-30)
adb backup -f backup.ab -apk com.aistudio.xsoftcmms.q7v2nm
# Extract backup.ab (android-backup-extractor) and verify xsoft_sync_ops.json is NOT present.
```

### Android 12+ (API 31+)
- **Settings → Google → Backup → Back up now**.
- Confirm `xsoft_sync_ops.json` and `firebase_app_check.xml` are excluded.

### Restore Test
1. Uninstall and reinstall app.
2. Restore from Google Drive backup (if applicable).
3. Verify `pendingCount = 0` and fresh sign-in is required.

### Failure Modes
- `xsoft_sync_ops.json` restored → verify `android:allowBackup="false"` and `data_extraction_rules.xml`.
- `firebase_app_check.xml` restored → App Check re-attests on first request.

---

## Deep Links (Optional)
To enable verified App Links (`https://xsoftcmms.example.com/...`), host [`docs/assetlinks.json.example`](docs/assetlinks.json.example) at `https://<your-domain>/.well-known/assetlinks.json` with your release SHA-256 fingerprint, add the `autoVerify="true"` intent filter to `AndroidManifest.xml`, and verify with:
```bash
adb shell pm get-app-links com.aistudio.xsoftcmms.q7v2nm
```

---

## 5. Android Device QA Checklist

### Build & Test
- [ ] `BLOCKED_DEVICE` (`DEV-08`, owner: Android Lead) — Android Studio Ladybug+ → Gradle Sync passes without errors.
- [ ] `BLOCKED_CONSOLE` (`CON-06`, owner: Firebase Owner) — `.env` (from `.env.example`) and `app/google-services.json` are valid for the target Firebase project.
- [x] `./gradlew --version` reports Gradle `9.3.1` + JDK 17/21.
- [x] `./gradlew :app:testDebugUnitTest` — **215 tests pass (50 suites, 0 skipped)**.
- [x] `./gradlew :app:jacocoTestReport` — HTML/XML reports exist (**`84.7%` line overall / `91.2%` line data layer** — see 5.1).
- [ ] `BLOCKED_DEVICE` (`DEV-08`, owner: Android Lead) — `./gradlew :app:assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`.
- [ ] `BLOCKED_CONSOLE` (`CON-02`, owner: Release Engineer) — `./gradlew :app:assembleRelease` with `VERSION_CODE`/`KEYSTORE_PATH`/`STORE_PASSWORD`/`KEY_PASSWORD` → APK signed with alias `upload`.
- [x] `npm run test:rules` → **11 Firestore rules tests pass** (port 8085).
- [ ] `BLOCKED_CONSOLE` (`CON-05`, owner: Firebase Owner) — `firebase deploy --only firestore:rules,firestore:indexes` verified in Console (local rules tests pass; no deploy log recorded in workspace).

### 5.1. Coverage Status (baseline 10.3% line / 8.7% branch → 84.7% line / 63.8% branch overall; 91.2% line data layer)
- [x] Open `app/build/reports/jacoco/jacocoTestReport/html/index.html`.
- [x] `data/ai` gate (`>= 55.0%` line / `>= 46.0%` branch) exceeded: **`94.2%` line / `83.3%` branch**.
- [x] Verified package suites across `core` (`96.3%` line), `core/rbac` (`100.0%` line), `core/resilience` (`75.9%` line), `data/model` (`99.5%` line), `data/catalog` (`98.5%` line), `data/export` (`97.4%` line), `data/iot` (`100.0%` line), `data/repository` (`94.3%` line), `data/sync` (`94.3%` line), `ui/viewmodel` (`80.1%` line), `ui/forms` (`72.5%` line), `ui/screens` (`82.2%` line), `util` (`98.3%` line).
- [x] Do not commit if coverage regresses below the `55.0%` line threshold (enforced in CI via `scripts/check-coverage-gate.py`). See [`docs/ANDROID_V7_1_0_STATUS.md`](docs/ANDROID_V7_1_0_STATUS.md) and [`PROMPTS.md`](PROMPTS.md).

### Features on Device (Android 8.0+ / API 26+)
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Google Sign-In via Credential Manager → enters `MainShell`, Firestore has `users/{uid}.lastLoginAt`.
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Dashboard shows technical systems + realtime KPIs.
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Operations Logbook: create `BM.QT.KT.04.03`, anomaly threshold evaluation, `SignaturePadCanvas` signature.
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Equipment Register: full CRUD; AR Repair button opens AR screen.
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Maintenance: create PM/CM/Inspection; `COMPLETED` locks terminal state; asset auto-updated.
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — AI Vision:
  - [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Online → `VisionResult.source = CLOUD_PRIMARY` (`gemini-4-hydrogen`, `ThinkingLevel.LOW`).
  - [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Simulated primary failure → `source = CLOUD_FALLBACK` (`gemini-3.5-flash-lite`, `ThinkingLevel.MINIMAL`).
  - [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Offline → `source = LOCAL`.
  - [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Missing App Check token → UI shows `AppCheckException`.
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Reports / Inventory / Cross Audit / Workflow Approval: open and export `BM.QT.KT.04.03`.
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Analytics consent prompt & toggle + in-app Account Deletion work cleanly.

### AR Repair Guidance
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — ARCore device → AR overlay with `RepairStep` anchors; step changes update overlay.
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Non-ARCore / camera denied → CameraX 2D preview fallback.
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Completing a step with `checklistItemId` → WorkOrder checklist synced to Firestore.

### Offline Sync
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Network loss → queue persisted to `xsoft_sync_ops.json`, `SyncStatusBadge` `pendingCount` increments.
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Network restored → auto-drain, `pendingCount` returns to 0.
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Kill app mid-drain → reopen preserves `pendingCount` and resumes.
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Conflict: newer server `updatedAt` → `SyncConflictResolver` SKIP.
- [ ] `BLOCKED_DEVICE` (`DEV-10`, owner: QA Lead) — Backoff: `MAX_SYNC_ATTEMPTS = 5`, delay grows with attempts.

### Docs & Operations
- [x] README EN and VI match 100% on `%` tokens, tables (`13`), code fences (`24 top-level + 4 indented = 28`), and `docs/*` links (features, `minSdk=26`, `versionName=7.1.0`, tree, tests, Firebase Console Setup, Troubleshooting, Section 5).
- [x] 8 ADR files exist in `docs/adr/`, 6 UI mockups in `docs/screenshots/`, and `docs/assetlinks.json.example`.
- [x] `FirestoreRulesValidator` only in `app/src/debug/` (absent from release APK).
- [ ] `BLOCKED_DEVICE` (`DEV-09`, owner: QA Lead) — Localization: language switch in **Settings → Apps → Xsoft CMMS → Language** works (Android 13+).
- [ ] `BLOCKED_DEVICE` (`DEV-09`, owner: QA Lead) — Backup rules: `adb backup -f backup.ab -apk com.aistudio.xsoftcmms.q7v2nm` contains no `xsoft_sync_ops.json`.
- [ ] `BLOCKED_DEVICE` (`DEV-03`, owner: Performance Owner) — Startup benchmark & Baseline Profile: cold start `< 1.5s`, warm start `< 500ms`, frame drop `< 5%`, real `:baselineprofile` rules committed to `app/src/main/baseline-prof.txt`.
