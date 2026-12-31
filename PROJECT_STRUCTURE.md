# L1 — Project Structure (`PROJECT_STRUCTURE.md`)

- **Workspace:** `/app/applet` (mapped as `/`)
- **Branch:** `chore/v7.1.0-ci-docs-gate`
- **HEAD:** `7c0b113` (`2`-commit reconstructed history: `534e096` → `7c0b113`)
- **Total Tracked Files (`git ls-files | wc -l`):** **`234`** (before committing Phase L reports; **`239`** after committing `L1–L5`)

## 1. Top-Level Directory Summary

| Path | Tracked Files | Disk Size (bytes) | Role |
|---|---:|---:|---|
| `app/` | `144` | `3,321,295` | Native Android app (Kotlin/Compose/M3), unit/UI tests, resources, ProGuard, VI README |
| `docs/` | `24` | `2,977,535` | 8 ADRs, release blockers, status, security/perf guides, Play docs, 6 mockup screenshots |
| `(root)` | `32` | `244,567` | Gradle root, Firebase rules/indexes/tests, README/CHANGELOG/PROMPTS, B0/H/I/J/K audit trail |
| `public/` | `4` | `121,592` | Uploaded prompt attachment files (`public/assets/aistudio/`, ~120 KB — optional cleanup) |
| `web/` | `8` | `104,840` | Companion Node.js workflow tree & RBAC policy UI + unit tests |
| `gradle/` | `3` | `54,152` | Version catalog (`libs.versions.toml`) + Gradle wrapper (`jar`, `properties`) |
| `scripts/` | `10` | `28,767` | Coverage gate, YAML sanity, gitignore check, QA checklist, CT check, licenses, admin claim |
| `.github/` | `7` | `7,984` | CI workflow (`android.yml`), Dependabot, EN/VI PR & Issue templates |
| `shared/` | `1` | `4,916` | Shared 4-tier RBAC matrix (`rbac-matrix.json`) |
| `functions/` | `1` | `2,003` | Companion RBAC guard helper (`rbac-guard.mjs`) |
| **Total** | **`234`** | **`6,867,651`** | Exact match with `git ls-files` |

## 2. File Counts by Category (Mutually Exclusive — Sum = `234`)

| Category | Path | File Count | Status | Notes |
|---|---|---:|---|---|
| Main Kotlin | `app/src/main/java/**/*.kt` | `55` | DONE | UI, ViewModel, Repository, AI Vision, AR, Sync, RBAC, Resilience, AppLog |
| Test Kotlin (JUnit + Compose UI) | `app/src/test/java/**/*.kt` | `51` | DONE | `50` automated suites (`215` tests) + `1` manual checklist (`ReleaseMinificationSmokeTest.kt`) |
| Debug Kotlin | `app/src/debug/java/**/*.kt` | `1` | DONE | `FirestoreRulesValidator.kt` (excluded from release APKs) |
| AndroidTest template | `app/src/androidTest/java/**/*.kt` | `1` | DONE | `ExampleInstrumentedTest.kt` (no emulator runs allowed in container) |
| AndroidManifest | `app/src/main/AndroidManifest.xml` | `1` | DONE | `INTERNET`, `CAMERA`, ARCore optional, `allowBackup="false"`, `networkSecurityConfig` |
| Baseline Profile | `app/src/main/baseline-prof.txt` | `1` | PARTIAL | Placeholder rules (`DEV-03`: real Macrobenchmark pending) |
| Resource XML | `app/src/main/res/**/*.xml` | `14` | DONE | `values`, `values-vi`, `xml` (`backup_rules`, `data_extraction_rules`, `file_paths`, `locales_config`, `network_security_config`), adaptive icon XML |
| Resource Assets (binary) | `app/src/main/res/**/*.{jpg,png,ttf}` | `16` | DONE | `3` drawable JPGs, `10` launcher PNGs, `3` local TTF fonts |
| App Config & README | `app/{build.gradle.kts,proguard-rules.pro,.gitignore,README.md}` | `4` | DONE | `minSdk=26`, `targetSdk=36`, `versionName=7.1.0`, `isMinifyEnabled=false` |
| Firebase Config | `firestore.rules`, `firestore.indexes.json`, `firebase.json`, `firebase-blueprint.json` | `4` | DONE (local) | Console deploy parity `CON-05` OPEN |
| Firestore Rules Test | `firestore.test.js` | `1` | DONE | `11/11` emulator tests |
| Docs | `docs/**` | `24` | DONE | `8` ADRs, `6` screenshots, `3` play, `2` security, `2` perf, `RELEASE_BLOCKERS`, `STATUS`, `assetlinks.json.example` |
| Scripts | `scripts/*` | `10` | DONE | `11` entries on disk (`__pycache__/` properly gitignored) |
| CI & GitHub Templates | `.github/**` | `7` | DONE | `android.yml` (6 jobs), `dependabot.yml`, `5` EN/VI templates |
| Gradle & Wrapper | `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `gradlew`, `gradle/**` | `7` | DONE | Gradle `9.3.1`, AGP `9.1.1`, Kotlin `2.4.21` |
| Root Meta & Config | `README.md`, `CHANGELOG.md`, `PROMPTS.md`, `CONTRIBUTING.md`, `LICENSE`, `.gitignore`, `.env.example`, `.editorconfig`, `package.json`, `metadata.json` | `10` | DONE | Proprietary license; EN/VI parity verified |
| Audit Reports | `B0`, `H1–H3`, `I1–I4`, `J1`, `J_REPORT`, `K1–K3` | `13` | DONE | Preserved immutable audit trail |
| Legacy / Companion Web & RBAC | `web/**`, `functions/**`, `shared/**` | `10` | DONE | Companion workflow tree & RBAC guard/matrix |
| Uploaded Prompt Media | `public/assets/aistudio/*` | `4` | REVIEW | `~120 KB` text prompt attachments; optional removal before `main` |
| **Total** | | **`234`** | | Exact match with `git ls-files | wc -l` |

## 3. Special Items Check (Security & Untracked Status)

| Path | Git Status (`git status --short` / `git ls-files`) | Notes |
|---|---|---|
| `.aistudio/` | **UNTRACKED** (`?? .aistudio/`) | Internal AI Studio chat/media folder; excluded from `534e096` and `7c0b113`. |
| `app/google-services.json` | **UNTRACKED** (`?? app/google-services.json`) | Present on disk; excluded from git (line in `.gitignore` is currently commented template `# app/google-services.json` — uncomment for private enterprise repos). |
| `public/assets/aistudio/` | **TRACKED** (`4` files, `~120 KB`) | Uploaded prompt text files (`deepseek_text_20261231_...txt`, `3` `Paste_December_29__...`). Not secrets/artifacts; owner should decide keep vs remove before `main`. |
| `debug.keystore.base64` | **NOT TRACKED (ignored)** | **Correction vs prompt note:** `debug.keystore` and `debug.keystore.base64` both exist on disk but are **gitignored** in `.gitignore` (`git ls-files '*debug.keystore*'` returns empty). |
| `build/`, `.gradle/`, `app/build/`, `.kotlin/`, `scripts/__pycache__/` | **IGNORED** | Not tracked in git or patch. |

## 4. Full Tracked Repository Tree (`234` files, no depth limit)

```text
├── .github/
│   ├── ISSUE_TEMPLATE/
│   │   ├── bug_report.md
│   │   ├── bug_report.vi.md
│   │   └── feature_request.md
│   ├── workflows/
│   │   └── android.yml
│   ├── dependabot.yml
│   ├── PULL_REQUEST_TEMPLATE.md
│   └── PULL_REQUEST_TEMPLATE.vi.md
├── app/
│   ├── src/
│   │   ├── androidTest/
│   │   │   └── java/
│   │   │       └── com/
│   │   │           └── example/
│   │   │               └── ExampleInstrumentedTest.kt
│   │   ├── debug/
│   │   │   └── java/
│   │   │       └── com/
│   │   │           └── example/
│   │   │               └── data/
│   │   │                   └── export/
│   │   │                       └── FirestoreRulesValidator.kt
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── com/
│   │   │   │       └── example/
│   │   │   │           ├── ar/
│   │   │   │           │   ├── ArAvailability.kt
│   │   │   │           │   └── ArGuidanceEngine.kt
│   │   │   │           ├── core/
│   │   │   │           │   ├── rbac/
│   │   │   │           │   │   └── AdminRbacPolicy.kt
│   │   │   │           │   ├── resilience/
│   │   │   │           │   │   └── ResilienceChecker.kt
│   │   │   │           │   ├── AppCheckHelper.kt
│   │   │   │           │   └── AppModule.kt
│   │   │   │           ├── data/
│   │   │   │           │   ├── ai/
│   │   │   │           │   │   ├── OfflineVisionDefectClassifier.kt
│   │   │   │           │   │   ├── ThinkingLevelCompat.kt
│   │   │   │           │   │   ├── VisionResult.kt
│   │   │   │           │   │   └── VisionScannerService.kt
│   │   │   │           │   ├── ar/
│   │   │   │           │   │   └── ArGuidanceService.kt
│   │   │   │           │   ├── auth/
│   │   │   │           │   │   └── AuthRepository.kt
│   │   │   │           │   ├── catalog/
│   │   │   │           │   │   ├── OperationFormsCatalog.kt
│   │   │   │           │   │   └── TechnicalCatalog.kt
│   │   │   │           │   ├── export/
│   │   │   │           │   │   └── ReportExporter.kt
│   │   │   │           │   ├── firestore/
│   │   │   │           │   │   └── FirestoreErrors.kt
│   │   │   │           │   ├── iot/
│   │   │   │           │   │   ├── FeatureFlags.kt
│   │   │   │           │   │   ├── IotGateway.kt
│   │   │   │           │   │   └── SensorReading.kt
│   │   │   │           │   ├── model/
│   │   │   │           │   │   └── CmmsModels.kt
│   │   │   │           │   ├── privacy/
│   │   │   │           │   │   └── AnalyticsConsentStore.kt
│   │   │   │           │   ├── repository/
│   │   │   │           │   │   └── CmmsRepository.kt
│   │   │   │           │   └── sync/
│   │   │   │           │       ├── OfflineSyncQueue.kt
│   │   │   │           │       ├── SyncConflictResolver.kt
│   │   │   │           │       └── SyncQueueCrypto.kt
│   │   │   │           ├── ui/
│   │   │   │           │   ├── ar/
│   │   │   │           │   │   ├── ArRepairScreen.kt
│   │   │   │           │   │   └── ArRepairViewModel.kt
│   │   │   │           │   ├── auth/
│   │   │   │           │   │   ├── AuthHelpers.kt
│   │   │   │           │   │   ├── AuthScreen.kt
│   │   │   │           │   │   └── AuthViewModel.kt
│   │   │   │           │   ├── components/
│   │   │   │           │   │   └── CmmsComponents.kt
│   │   │   │           │   ├── forms/
│   │   │   │           │   │   ├── DynamicFieldComponents.kt
│   │   │   │           │   │   └── SignaturePadCanvas.kt
│   │   │   │           │   ├── screens/
│   │   │   │           │   │   ├── AccountDeletionScreen.kt
│   │   │   │           │   │   ├── AnalyticsConsentScreen.kt
│   │   │   │           │   │   ├── ArGuidanceOverlay.kt
│   │   │   │           │   │   ├── CameraAiScreen.kt
│   │   │   │           │   │   ├── CrossAuditScreen.kt
│   │   │   │           │   │   ├── DashboardScreen.kt
│   │   │   │           │   │   ├── EquipmentScreen.kt
│   │   │   │           │   │   ├── InventoryQuickScreen.kt
│   │   │   │           │   │   ├── MaintenanceScreen.kt
│   │   │   │           │   │   ├── OperationLogDialog.kt
│   │   │   │           │   │   ├── OperationsScreen.kt
│   │   │   │           │   │   ├── ReportsScreen.kt
│   │   │   │           │   │   └── WorkflowApprovalScreen.kt
│   │   │   │           │   ├── theme/
│   │   │   │           │   │   ├── Color.kt
│   │   │   │           │   │   ├── Theme.kt
│   │   │   │           │   │   └── Type.kt
│   │   │   │           │   ├── viewmodel/
│   │   │   │           │   │   └── CmmsViewModel.kt
│   │   │   │           │   └── MainShell.kt
│   │   │   │           ├── util/
│   │   │   │           │   ├── AppLog.kt
│   │   │   │           │   ├── ConnectivityMonitor.kt
│   │   │   │           │   └── ImageCompressor.kt
│   │   │   │           └── MainActivity.kt
│   │   │   ├── res/
│   │   │   │   ├── drawable/
│   │   │   │   │   ├── ic_cmms_emblem.jpg
│   │   │   │   │   ├── ic_launcher_background.xml
│   │   │   │   │   ├── ic_launcher_foreground.xml
│   │   │   │   │   ├── img_ai_gauge_scan.jpg
│   │   │   │   │   └── img_control_room_hero.jpg
│   │   │   │   ├── font/
│   │   │   │   │   ├── be_vietnam_pro.ttf
│   │   │   │   │   ├── jetbrains_mono.ttf
│   │   │   │   │   └── space_grotesk.ttf
│   │   │   │   ├── mipmap-anydpi-v26/
│   │   │   │   │   ├── ic_launcher.xml
│   │   │   │   │   └── ic_launcher_round.xml
│   │   │   │   ├── mipmap-hdpi/
│   │   │   │   │   ├── ic_launcher.png
│   │   │   │   │   └── ic_launcher_round.png
│   │   │   │   ├── mipmap-mdpi/
│   │   │   │   │   ├── ic_launcher.png
│   │   │   │   │   └── ic_launcher_round.png
│   │   │   │   ├── mipmap-xhdpi/
│   │   │   │   │   ├── ic_launcher.png
│   │   │   │   │   └── ic_launcher_round.png
│   │   │   │   ├── mipmap-xxhdpi/
│   │   │   │   │   ├── ic_launcher.png
│   │   │   │   │   └── ic_launcher_round.png
│   │   │   │   ├── mipmap-xxxhdpi/
│   │   │   │   │   ├── ic_launcher.png
│   │   │   │   │   └── ic_launcher_round.png
│   │   │   │   ├── values/
│   │   │   │   │   ├── colors.xml
│   │   │   │   │   ├── firebase_applet_config.xml
│   │   │   │   │   ├── strings.xml
│   │   │   │   │   └── themes.xml
│   │   │   │   ├── values-vi/
│   │   │   │   │   └── strings.xml
│   │   │   │   └── xml/
│   │   │   │       ├── backup_rules.xml
│   │   │   │       ├── data_extraction_rules.xml
│   │   │   │       ├── file_paths.xml
│   │   │   │       ├── locales_config.xml
│   │   │   │       └── network_security_config.xml
│   │   │   ├── AndroidManifest.xml
│   │   │   └── baseline-prof.txt
│   │   └── test/
│   │       └── java/
│   │           └── com/
│   │               └── example/
│   │                   ├── ar/
│   │                   │   └── ArGuidanceServiceTest.kt
│   │                   ├── core/
│   │                   │   ├── rbac/
│   │                   │   │   └── AdminRbacPolicyTest.kt
│   │                   │   ├── resilience/
│   │                   │   │   └── ResilienceCheckerTest.kt
│   │                   │   ├── AppCheckHelperTest.kt
│   │                   │   ├── AppModuleTest.kt
│   │                   │   └── NetworkSecurityConfigTest.kt
│   │                   ├── data/
│   │                   │   ├── ai/
│   │                   │   │   ├── OfflineVisionDefectClassifierTest.kt
│   │                   │   │   ├── ThinkingLevelCompatTest.kt
│   │                   │   │   └── VisionScannerServiceTest.kt
│   │                   │   ├── auth/
│   │                   │   │   ├── AuthRepositoryTest.kt
│   │                   │   │   └── AuthViewModelTest.kt
│   │                   │   ├── catalog/
│   │                   │   │   ├── OperationFormsCatalogTest.kt
│   │                   │   │   └── TechnicalCatalogTest.kt
│   │                   │   ├── export/
│   │                   │   │   └── ReportExporterTest.kt
│   │                   │   ├── firestore/
│   │                   │   │   └── FirestoreErrorsTest.kt
│   │                   │   ├── iot/
│   │                   │   │   ├── IotGatewayTest.kt
│   │                   │   │   └── SensorReadingTest.kt
│   │                   │   ├── model/
│   │                   │   │   └── CmmsModelsTest.kt
│   │                   │   ├── privacy/
│   │                   │   │   └── AnalyticsConsentStoreTest.kt
│   │                   │   ├── repository/
│   │                   │   │   ├── CmmsRepositoryTest.kt
│   │                   │   │   └── CmmsRepositoryValidationTest.kt
│   │                   │   └── sync/
│   │                   │       ├── OfflineSyncQueueTest.kt
│   │                   │       └── SyncQueueCryptoTest.kt
│   │                   ├── ui/
│   │                   │   ├── ar/
│   │                   │   │   ├── ArRepairScreenTest.kt
│   │                   │   │   └── ArRepairViewModelTest.kt
│   │                   │   ├── auth/
│   │                   │   │   ├── AuthHelpersTest.kt
│   │                   │   │   └── AuthScreenTest.kt
│   │                   │   ├── components/
│   │                   │   │   └── CmmsComponentsTest.kt
│   │                   │   ├── forms/
│   │                   │   │   ├── DynamicFieldComponentsTest.kt
│   │                   │   │   └── SignaturePadCanvasTest.kt
│   │                   │   ├── screens/
│   │                   │   │   ├── AccountDeletionScreenTest.kt
│   │                   │   │   ├── AnalyticsConsentScreenTest.kt
│   │                   │   │   ├── ArGuidanceOverlayTest.kt
│   │                   │   │   ├── CameraAiScreenTest.kt
│   │                   │   │   ├── CrossAuditScreenTest.kt
│   │                   │   │   ├── DashboardScreenTest.kt
│   │                   │   │   ├── EquipmentScreenTest.kt
│   │                   │   │   ├── InventoryQuickScreenTest.kt
│   │                   │   │   ├── MaintenanceScreenTest.kt
│   │                   │   │   ├── OperationsScreenTest.kt
│   │                   │   │   ├── ReportsScreenTest.kt
│   │                   │   │   └── WorkflowApprovalScreenTest.kt
│   │                   │   ├── viewmodel/
│   │                   │   │   └── CmmsViewModelTest.kt
│   │                   │   └── MainShellTest.kt
│   │                   ├── util/
│   │                   │   ├── AppLogTest.kt
│   │                   │   ├── ConnectivityMonitorTest.kt
│   │                   │   └── ImageCompressorTest.kt
│   │                   ├── ArGuidanceAndVisionTest.kt
│   │                   ├── ExampleRobolectricTest.kt
│   │                   ├── ExampleUnitTest.kt
│   │                   └── ReleaseMinificationSmokeTest.kt
│   ├── .gitignore
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── README.md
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
│   ├── performance/
│   │   ├── MINIFY_VERIFICATION.md
│   │   └── STARTUP_BENCHMARK.md
│   ├── play/
│   │   ├── PR_BODY.md
│   │   ├── QA_DEVICE_REPORT_TEMPLATE.md
│   │   └── RELEASE_NOTES_v7.1.0.md
│   ├── screenshots/
│   │   ├── ai-vision.jpg
│   │   ├── ar-repair.jpg
│   │   ├── auth.jpg
│   │   ├── dashboard.jpg
│   │   ├── equipment.jpg
│   │   └── operations.jpg
│   ├── security/
│   │   ├── CERTIFICATE_TRANSPARENCY.md
│   │   └── SYNC_QUEUE_ENCRYPTION.md
│   ├── ANDROID_V7_1_0_STATUS.md
│   ├── assetlinks.json.example
│   └── RELEASE_BLOCKERS.md
├── functions/
│   └── rbac-guard.mjs
├── gradle/
│   ├── wrapper/
│   │   ├── gradle-wrapper.jar
│   │   └── gradle-wrapper.properties
│   └── libs.versions.toml
├── public/
│   └── assets/
│       └── aistudio/
│           ├── deepseek_text_20261231_2a2391_22a3e206.txt
│           ├── Paste_December_29__2026_-_11_55AM_fa45cc09
│           ├── Paste_December_29__2026_-_12_09PM_6e066072
│           └── Paste_December_29__2026_-_2_23PM_45c1e68e
├── scripts/
│   ├── check-coverage-gate.py
│   ├── check-ct.sh
│   ├── check-gitignore.sh
│   ├── check-licenses.sh
│   ├── qa-device-checklist.sh
│   ├── set-admin-claim.mjs
│   ├── test_check_coverage_gate.py
│   ├── test_yaml_sanity.py
│   ├── verify-gate.sh
│   └── yaml_sanity.py
├── shared/
│   └── rbac-matrix.json
├── web/
│   ├── public/
│   │   ├── app.js
│   │   ├── index.html
│   │   ├── styles.css
│   │   └── workflow-tree.js
│   ├── tests/
│   │   └── rbac-and-workflow.test.mjs
│   ├── rbac-policy.mjs
│   ├── server.mjs
│   └── workflow-data.mjs
├── .editorconfig
├── .env.example
├── .gitignore
├── B0_STATUS.md
├── build.gradle.kts
├── CHANGELOG.md
├── CONTRIBUTING.md
├── firebase-blueprint.json
├── firebase.json
├── firestore.indexes.json
├── firestore.rules
├── firestore.test.js
├── gradle.properties
├── gradlew
├── H1_SELF_AUDIT.md
├── H2_UNRESOLVED.md
├── H3_FIXES.md
├── I1_H_FILES_CONTENT.md
├── I2_PATCH_MOCK_APPLY.md
├── I3_STRUCTURAL_PARITY.md
├── I4_HISTORY_AND_TIMESTAMPS.md
├── J1_FORENSIC_OUTPUT.md
├── J_REPORT.md
├── K1_PATCH_FORENSIC.md
├── K2_FILES_AUDIT.md
├── K3-K6_CONSISTENCY.md
├── LICENSE
├── metadata.json
├── package.json
├── PROMPTS.md
├── README.md
└── settings.gradle.kts
```
