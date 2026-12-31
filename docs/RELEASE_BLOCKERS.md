# Release Blockers — Xsoft CMMS v7.1.0

Tracks every open (`[ ]`) release-readiness item that cannot be completed inside the cloud build container.
Every unchecked item across `README.md` / `app/README.md` (Screenshot Refresh Checklist, Firebase Deployment Checklist, Release QA Test Matrix Sign-Off, Google Play Data Safety Form, OWASP MASVS Checklist, and Section 5 Android Device QA Checklist) maps to an ID below.

## Summary Table

| Category | Count | Meaning |
|---|---|---|
| `BLOCKED_DEVICE` | 10 | Requires a physical Android device (API 26–34+), ADB, or Android Studio workstation |
| `BLOCKED_CONSOLE` | 6 | Requires Firebase Console, Google Cloud, Play Console credentials, or production upload keystore |
| `BLOCKED_DOMAIN` | 3 | Requires a publisher-owned public HTTPS domain |
| **Hard Release Blockers Subtotal** | **19** | **All open `[ ]` items cross-referenced below (`+ 2` tooling waivers = `21` total IDs)** |

| ID | Category | Owner | Summary | Criteria (Close Condition) | Evidence / Reference | Status |
|---|---|---|---|---|---|---|
| `DEV-01` | `BLOCKED_DEVICE` | QA Lead | R8 / minify rollout (`isMinifyEnabled = true`) | Release build with `isMinifyEnabled = true` passes sign-in, AI Vision, AR Repair, offline sync, zero `ClassNotFoundException`/`NoSuchFieldException`, Crashlytics `mapping.txt` deobfuscates | [`docs/performance/MINIFY_VERIFICATION.md`](performance/MINIFY_VERIFICATION.md), `ReleaseMinificationSmokeTest.kt`, README OWASP `MASVS-CODE` & Known Limitations | OPEN |
| `DEV-02` | `BLOCKED_DEVICE` | QA Lead | Release Logcat verbose log audit | Zero `v/d/i` log lines from `AppLog` / app packages on a signed release build captured via `adb logcat` | [`docs/performance/MINIFY_VERIFICATION.md`](performance/MINIFY_VERIFICATION.md), README OWASP `MASVS-CODE` | OPEN |
| `DEV-03` | `BLOCKED_DEVICE` | Performance Owner | Startup benchmark & Baseline Profile | Cold start `< 1.5s` (Pixel 6 API 34), warm start `< 500ms`, frame drop `< 5%`; real `:baselineprofile` rules committed to `app/src/main/baseline-prof.txt` | [`docs/performance/STARTUP_BENCHMARK.md`](performance/STARTUP_BENCHMARK.md), README Performance | OPEN |
| `DEV-04` | `BLOCKED_DEVICE` | QA Lead | 6 live device screenshots (Play listing) | Replace mockups in `docs/screenshots/*.jpg` with live API 34 captures (`auth`, `dashboard`, `operations`, `equipment`, `ai-vision`, `ar-repair`) using `scripts/qa-device-checklist.sh screenshots` | README Refresh Checklist, [`docs/play/RELEASE_NOTES_v7.1.0.md`](play/RELEASE_NOTES_v7.1.0.md) | OPEN |
| `DEV-05` | `BLOCKED_DEVICE` | QA Lead | 24h soak test (Crashlytics + ANR) | Zero Crashlytics crashes and zero new ANRs in Play Vitals during 24h soak run (`scripts/qa-device-checklist.sh soak --duration 24h`) | README Release QA Test Matrix Sign-Off, [`docs/play/QA_DEVICE_REPORT_TEMPLATE.md`](play/QA_DEVICE_REPORT_TEMPLATE.md) | OPEN |
| `DEV-06` | `BLOCKED_DEVICE` | Security Owner | `SyncQueueCrypto` OEM keystore QA | Enable `FeatureFlags.SYNC_QUEUE_ENCRYPTED = true` on API 26/29/33/34 OEM devices; verify AES-256-GCM envelope write, legacy plaintext read, and no `KeyPermanentlyInvalidatedException` regressions | [`docs/security/SYNC_QUEUE_ENCRYPTION.md`](security/SYNC_QUEUE_ENCRYPTION.md), README `MASVS-STORAGE` & Section 5 Offline Sync | OPEN |
| `DEV-07` | `BLOCKED_DEVICE` | QA Lead | Release QA Test Matrix (4×4×2×2) | Complete 4 devices (Pixel 6 API 34, Galaxy A14 API 33, Redmi 9A API 29, Emulator API 26) × 4 network × 2 permission × 2 build type scenarios and record in report | README Release QA Test Matrix & Section 5 Features/AR/Offline Sync, [`docs/play/QA_DEVICE_REPORT_TEMPLATE.md`](play/QA_DEVICE_REPORT_TEMPLATE.md) | OPEN |
| `DEV-08` | `BLOCKED_DEVICE` | Android Lead | Android Studio Gradle Sync & local debug/release APK build | Open project in Android Studio Ladybug+, Gradle Sync succeeds, `./gradlew :app:assembleDebug` and `./gradlew :app:assembleRelease` succeed cleanly | README Section 5 Build & Test (`assembleDebug`, `assembleRelease`, Gradle Sync) | OPEN |
| `DEV-09` | `BLOCKED_DEVICE` | QA Lead | Localization & backup exclusion verification on device | Per-app language switch works (Android 13+) and `adb backup -f backup.ab` contains zero `xsoft_sync_ops.json` or `firebase_app_check.xml` | README Backup/Restore Testing & Section 5 Docs & Operations | OPEN |
| `DEV-10` | `BLOCKED_DEVICE` | QA Lead | Feature, AR Repair & Offline Sync interactive smoke checks | Sign-In, Dashboard, Operations (`BM.QT.KT.04.03` + signature), Equipment CRUD, Maintenance terminal lock, AI Vision (`CLOUD_PRIMARY`/`CLOUD_FALLBACK`/`LOCAL`/`AppCheckException`), ARCore + CameraX fallback, queue drain/kill-resume/conflict/backoff all pass | README Section 5 (Features on Device, AR Repair Guidance, Offline Sync) | OPEN |
| `CON-01` | `BLOCKED_CONSOLE` | Firebase Owner | App Check Play Integrity migration | Register release SHA-256 in Firebase Console → App Check → Play Integrity, populate `R.string.play_integrity_cloud_project_number`, soak-test, flip `FeatureFlags.APP_CHECK_PROVIDER = "play_integrity"` | [ADR-0006](adr/0006-play-integrity-migration.md), README OWASP `MASVS-RESILIENCE` & Firebase Deployment Checklist | OPEN |
| `CON-02` | `BLOCKED_CONSOLE` | Release Engineer | Production upload keystore (`.jks`) | Generate `my-upload-key.jks` (`alias upload`), back up offline outside Git, configure `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`, `VERSION_CODE`, `EXPECTED_CERT_SHA256` in CI secrets | README Section 5 `assembleRelease`, [ADR-0007](adr/0007-resilience-root-tamper.md) | OPEN |
| `CON-03` | `BLOCKED_CONSOLE` | Firebase Owner | SHA-1 / SHA-256 fingerprint registration | Register both debug and release SHA-1 and SHA-256 in Firebase Console and verify `google-services.json` `certificate_hash` matches (prevents `ApiException: 10`) | README Firebase Console Setup Step 3 & Firebase Deployment Checklist | OPEN |
| `CON-04` | `BLOCKED_CONSOLE` | Firebase Owner | Google Sign-In OAuth consent screen publish | Publish OAuth consent screen (External/Internal, support email, app name, scopes `email`/`profile`/`openid`) in Google Cloud / Firebase Console | README Firebase Console Setup Step 4 & Firebase Deployment Checklist | OPEN |
| `CON-05` | `BLOCKED_CONSOLE` | Firebase Owner | Firestore rules, indexes & App Check debug tokens verified in Console | Verify `firebase deploy --only firestore:rules,firestore:indexes` matches `firestore.rules`, all composite indexes show **Enabled**, and dev debug tokens are registered under Manage debug tokens | README Firebase Deployment Checklist | OPEN |
| `CON-06` | `BLOCKED_CONSOLE` | Firebase Owner | Project `.env` & `app/google-services.json` environment alignment | Confirm `.env` (from `.env.example`) and `app/google-services.json` match the target Firebase project (and plan dev/prod split per ADR-0005) | [ADR-0005](adr/0005-shared-firebase-project-risk.md), README Firebase Deployment Checklist & Section 5 Build & Test | OPEN |
| `DOM-01` | `BLOCKED_DOMAIN` | Product / Legal Owner | Public Privacy Policy URL | Host Privacy Policy at `https://<domain>/privacy` (TLS 1.2+), link in Play Console Data Safety form and app About / Settings screen | README Google Play Data Safety Form (`Required Implementations`) | OPEN |
| `DOM-02` | `BLOCKED_DOMAIN` | Product / Legal Owner | Data retention statement | Publish explicit retention & deletion timelines matching `AccountDeletionScreen` inside Privacy Policy and Play Console form | README Google Play Data Safety Form (`Required Implementations`) | OPEN |
| `DOM-03` | `BLOCKED_DOMAIN` | Release / Web Owner | App Links `assetlinks.json` hosting | If App Links are enabled, host [`docs/assetlinks.json.example`](assetlinks.json.example) at `https://<domain>/.well-known/assetlinks.json` with release SHA-256 and pass `adb shell pm get-app-links` | README Deep Links & OWASP `MASVS-PLATFORM`, [`docs/assetlinks.json.example`](assetlinks.json.example) | OPEN |

## Cross-Reference Index (README Checklists → Blocker IDs)

- **README Screenshot Refresh Checklist:** `auth.jpg`, `dashboard.jpg`, `operations.jpg`, `equipment.jpg`, `ai-vision.jpg`, `ar-repair.jpg`, update status column → **`DEV-04`**.
- **README Firebase Deployment Checklist:**
  - `firebase deploy --only firestore:rules,firestore:indexes` → **`CON-05`** (no deploy log in workspace; requires Console deploy & parity verification; also mirrored in Section 5 Build & Test).
  - Deployed rules match `firestore.rules` (`firebase firestore:rules:get`) → **`CON-05`**.
  - Composite indexes **Enabled** → **`CON-05`**.
  - App Check providers configured (Debug / Recaptcha / optional Play Integrity) → **`CON-01`**.
  - Debug tokens registered in Manage debug tokens → **`CON-05`**.
  - OAuth consent screen published → **`CON-04`**.
  - SHA-1 & SHA-256 registered for debug & release keystores → **`CON-03`**.
  - `app/google-services.json` matches active Firebase project → **`CON-06`**.
- **README Release QA Test Matrix (Sign-Off):**
  - All matrix rows pass → **`DEV-07`**.
  - Zero Crashlytics crashes in 24h soak test → **`DEV-05`**.
  - No new ANRs in Play Vitals → **`DEV-05`**.
- **README Google Play Data Safety Form (`Required Implementations`):**
  - Public Privacy Policy URL hosted → **`DOM-01`**.
  - Data retention statement published → **`DOM-02`**.
- **README OWASP MASVS Checklist:**
  - `MASVS-STORAGE`: `SyncQueueCrypto` OEM keystore QA → **`DEV-06`**.
  - `MASVS-PLATFORM`: App Links (`assetlinks.json`) → **`DOM-03`**.
  - `MASVS-CODE`: `isMinifyEnabled = true` → **`DEV-01`**.
  - `MASVS-CODE`: Verbose logs Release Logcat check → **`DEV-02`**.
  - `MASVS-RESILIENCE`: Play Integrity App Check cutover → **`CON-01`**.
- **README Section 5 (`Android Device QA Checklist`):**
  - Gradle Sync → **`DEV-08`**; `.env` & `google-services.json` → **`CON-06`**; `assembleDebug` → **`DEV-08`**; `assembleRelease` → **`CON-02` / `DEV-08`**; `firebase deploy` → **`CON-05`**.
  - Features on Device (Sign-In, Dashboard, Operations, Equipment, Maintenance, AI Vision 4 sub-checks, Reports/Inventory/Cross Audit/Workflow, Analytics/Deletion) → **`DEV-10`** (`DEV-07`).
  - AR Repair Guidance (3 checks) → **`DEV-10`**.
  - Offline Sync (5 checks) → **`DEV-10` / `DEV-06`**.
  - Localization & Backup rules (device) → **`DEV-09`**.
  - Startup benchmark & Baseline Profile → **`DEV-03`**.

> **Mapping Note:** The `53` open (`[ ]`) lines in each README intentionally group into `19` unique hard release blocker IDs (`DEV-01..10`, `CON-01..06`, `DOM-01..03`) so each owner tracks a single closeable work item instead of duplicate IDs per sub-check. Zero orphan blocker IDs and zero unlabeled `[ ]` lines remain. Separate from those 19 hard blockers, **`2` local tooling waivers** (`CON-07`, `CON-08`) bring the total IDs tracked in this document to **`21`**.

## Tooling Waivers (Local Cloud Container)

| ID | Category | Owner | Summary | Reason / Waiver | Evidence / Fallback | Status |
|---|---|---|---|---|---|---|
| `CON-07` | `BLOCKED_CONSOLE` (tooling) | Security / CI Owner (DevOps) | Local Semgrep SAST scan unavailable | `semgrep` binary and `pip` are not installed in the cloud build container; rely on CI `sast` job (`returntocorp/semgrep-action@v1`, `continue-on-error: true`, SARIF upload) on push/PR | `.github/workflows/android.yml` (`sast` job), `docs/ANDROID_V7_1_0_STATUS.md`; static secret grep on `app/` returned empty | WAIVED (LOCAL) / CI |
| `CON-08` | `BLOCKED_CONSOLE` (tooling) | Release / CI Owner (DevOps) | Local PyYAML validation unavailable | `pip`, `ensurepip`, `sudo`, and `apt-get` are absent in the container; validated workflow YAML using zero-dependency `scripts/yaml_sanity.py` + `npx -y yaml-lint` | `scripts/yaml_sanity.py` (`0` errors), `scripts/test_yaml_sanity.py` (`4/4` pass), `npx -y yaml-lint` (`✔`) | WAIVED (LOCAL) / CI |

## Documentation Parity Waivers

| Item | Status | Owner | Reason | Evidence |
|---|---|---|---|---|
| `README.md` (`101` headings) vs `app/README.md` (`102` headings) | `WAIVED (parity)` | Docs Owner | `app/README.md` line 168 contains one extra Vietnamese section wrapper heading (`## 2. Kiến trúc, Điểm nhấn & Cấu trúc Thư mục (v7.1.0)`) that groups existing sub-sections; all other sections, `%` tokens, `docs/*` links, code fences (`24/24`), and tables (`13/13`) match `100%`. | `PROMPTS.md` (`E3`), heading audit (`EN=101`/`VI=102` raw; `92`/`93` outside code fences) |
