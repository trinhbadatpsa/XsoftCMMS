# L2 — Commercial Readiness Report (`COMMERCIAL_READINESS.md`)

- **App:** Xsoft CMMS Android (`com.aistudio.xsoftcmms.q7v2nm`, `versionName = "7.1.0"`, `minSdk = 26`, `targetSdk = 36`, `compileSdk = 36.1`)
- **Snapshot:** Branch `chore/v7.1.0-ci-docs-gate`, HEAD `7c0b113`
- **Honest Summary:** **NOT ready to ship Google Play Store production today.** All `19` hard release blockers (`DEV-01..10`, `CON-01..06`, `DOM-01..03`) remain **OPEN** because they require physical Android devices, Firebase/Play Console credentials, upload keystore, or a public HTTPS domain.

---

## Phần A — Google Play Store Requirements

| Requirement | Status | Evidence / Blocker ID |
|---|---|---|
| Package name (`applicationId`) | DONE | `com.aistudio.xsoftcmms.q7v2nm` (`app/build.gradle.kts:20`) |
| Google Play App Signing / Upload keystore | **BLOCKED_CONSOLE** | `CON-02` (`my-upload-key.jks`, `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) |
| SHA-1 / SHA-256 fingerprints registered | **BLOCKED_CONSOLE** | `CON-03` (debug + release; prevents `ApiException: 10`) |
| Store listing title / description / icon | PARTIAL | Adaptive icon & EN/VI strings exist; Play Console listing copy/feature graphic not submitted |
| 6 live device screenshots | **BLOCKED_DEVICE** | `DEV-04` (currently UI mockups in `docs/screenshots/*.jpg`) |
| Content rating questionnaire | **BLOCKED_CONSOLE** | Play Console questionnaire not filled (expected: Everyone / Enterprise Utility) |
| Target audience / age rating | **BLOCKED_CONSOLE** | Industrial/enterprise CMMS audience (18+ / employees); not submitted in Console |
| Data Safety Form | PARTIAL | Defined in `README.md` (email, name, UID, app activity, crash logs, analytics, camera, files); not submitted in Play Console |
| Privacy Policy URL (`https://<domain>/privacy`) | **BLOCKED_DOMAIN** | `DOM-01` (TLS 1.2+ public URL not hosted yet) |
| Data retention statement | **BLOCKED_DOMAIN** | `DOM-02` (must match `AccountDeletionScreen` deletion behavior) |
| Account deletion (in-app + web URL) | PARTIAL | In-app **DONE** (`AccountDeletionScreen` + `AuthViewModel.deleteAccount()`); public web deletion link depends on `DOM-01`/`DOM-02` |
| Release tracks (Internal → Closed → Open → Production) | **BLOCKED_CONSOLE** | Requires signed AAB (`CON-02`) and QA matrix (`DEV-07`) |
| Signed App Bundle (`.aab`) | **BLOCKED_CONSOLE** | `CON-02` + `DEV-08` (local release build not yet signed with upload key) |
| 64-bit / `targetSdk = 36` | DONE | `targetSdk = 36`, `minSdk = 26`, pure Kotlin/Compose (`app/build.gradle.kts:21-22`) |
| Permissions justification (`CAMERA`, `INTERNET`, ARCore optional) | DONE (code) | Only `INTERNET` + `CAMERA` in `AndroidManifest.xml`; ARCore optional; zero broad storage permissions |
| App Links verification (`assetlinks.json`) | **BLOCKED_DOMAIN** | `DOM-03` (`docs/assetlinks.json.example` ready, domain not hosted) |
| R8 / Minify verification on release APK/AAB | **BLOCKED_DEVICE** | `DEV-01` (`isMinifyEnabled = false` safe default) |

---

## Phần B — Firebase Console Setup (9 documented steps in `README.md`)

| Step | Description | Status | Blocker ID | Owner |
|---|---|---|---|---|
| 1 | Create / select Firebase project | PARTIAL | `CON-06` (align `.env` & `app/google-services.json`; plan dev/prod split per ADR-0005) | Firebase Owner |
| 2 | Register Android app (`com.aistudio.xsoftcmms.q7v2nm`) | PARTIAL | `CON-06` (verify active project match) | Firebase Owner |
| 3 | Register SHA-1 / SHA-256 (debug & release) | **BLOCKED_CONSOLE** | `CON-03` | Firebase Owner |
| 4 | Enable Google Sign-In & publish OAuth consent screen | **BLOCKED_CONSOLE** | `CON-04` | Firebase Owner |
| 5 | Create named Firestore DB & deploy rules/indexes | **BLOCKED_CONSOLE** | `CON-05` (`firestore.rules` + `firestore.indexes.json` exist locally; Console deploy parity unverified) | Firebase Owner |
| 6 | Enable Firebase AI Logic (`gemini-4-hydrogen` → `gemini-3.5-flash-lite`) | **BLOCKED_CONSOLE** | `CON-06` (verify enabled on target prod project) | Firebase Owner |
| 6b | Enable Crashlytics | **BLOCKED_CONSOLE** | `CON-06` / `DEV-05` (verify crash symbol upload in Console) | Firebase Owner |
| 7 | Configure App Check (Debug / Recaptcha / Play Integrity cutover) | **BLOCKED_CONSOLE** | `CON-01` (register SHA-256 + `play_integrity_cloud_project_number`) | Firebase Owner |
| 8 | Verify deployment (rules get, indexes Enabled, debug tokens) | **BLOCKED_CONSOLE** | `CON-05` | Firebase Owner |

---

## Phần C — Legal & Compliance

| Item | Status | Notes / Blocker |
|---|---|---|
| `LICENSE` | DONE | Proprietary (`Copyright (c) 2024-2026 Xsoft CMMS. All rights reserved.`) |
| Privacy Policy URL | **BLOCKED_DOMAIN** | `DOM-01`: `https://<domain>/privacy` not hosted |
| Data Retention Statement | **BLOCKED_DOMAIN** | `DOM-02`: publish deletion/retention timelines aligned with `AccountDeletionScreen` |
| GDPR / CCPA Analytics Opt-In | DONE (code) | `AnalyticsConsentScreen` + `AnalyticsConsentStore` + Settings toggle |
| CCPA "Do Not Sell / Share" | REVIEW | Confirm with Legal whether enterprise-only app sells/shares personal info (if none, state explicitly in Privacy Policy) |
| COPPA | DONE (policy) | Target audience is adult industrial technicians/engineers (not children under 13) |
| Export Compliance (Cryptography) | REVIEW | Uses Android Keystore AES-256-GCM (`SyncQueueCrypto`, standard OS crypto API, flag `SYNC_QUEUE_ENCRYPTED = false` default) + TLS; confirm US EAR exemption in Play Console |
| Terms of Service (ToS) | OPEN (Legal) | Recommended before commercial B2B/enterprise rollout alongside Privacy Policy |

---

## Phần D — Release Blocker Breakdown (`19` Hard Blockers)

| ID | Category | Owner | Criteria (Short) | Effort | Impact | Priority |
|---|---|---|---|---|---|---|
| `CON-02` | `BLOCKED_CONSOLE` | Release Engineer | Generate upload `.jks`, offline backup, CI signing secrets + `EXPECTED_CERT_SHA256` | `2h` | Cannot publish AAB | **P0** |
| `CON-03` | `BLOCKED_CONSOLE` | Firebase Owner | Register debug/release SHA-1 & SHA-256 in Firebase Console | `1h` | Google Sign-In fails (`ApiException: 10`) | **P0** |
| `CON-04` | `BLOCKED_CONSOLE` | Firebase Owner | Publish OAuth consent screen (`email`/`profile`/`openid`) | `2h` | External users cannot sign in | **P0** |
| `CON-05` | `BLOCKED_CONSOLE` | Firebase Owner | Deploy & verify `firestore.rules`, composite indexes, debug tokens | `2h` | Data security / query errors | **P0** |
| `CON-06` | `BLOCKED_CONSOLE` | Firebase Owner | Align `.env` & `app/google-services.json` with target prod project | `2h` | Wrong backend / dev-prod leak | **P0** |
| `DOM-01` | `BLOCKED_DOMAIN` | Product / Legal Owner | Host public Privacy Policy at `https://<domain>/privacy` | `1d` | Play Store rejects listing (incl. legal review) | **P0** |
| `DOM-02` | `BLOCKED_DOMAIN` | Product / Legal Owner | Publish data retention & deletion statement matching app behavior | `2h` | Play Data Safety rejection | **P0** |
| `DEV-08` | `BLOCKED_DEVICE` | Android Lead | Android Studio Gradle Sync + local `assembleDebug`/`assembleRelease` | `3h` | Release build unverified | **P0** |
| `DEV-10` | `BLOCKED_DEVICE` | QA Lead | Interactive smoke checks (Sign-In, Ops, Equipment, AI Vision, AR, Sync) | `2d` | Core user journeys untested on hardware | **P0** |
| `DEV-01` | `BLOCKED_DEVICE` | QA Lead | R8/minify (`isMinifyEnabled = true`) smoke test + Crashlytics mapping | `2d` | Larger APK / unobfuscated code if off | **P1** |
| `DEV-02` | `BLOCKED_DEVICE` | QA Lead | Release Logcat audit (zero `v/d/i` lines) | `2h` | Potential sensitive log leak | **P1** |
| `DEV-04` | `BLOCKED_DEVICE` | QA Lead | Replace `6` mockups with live API 34 screenshots | `3h` | Play Store policy requires real screenshots | **P1** |
| `DEV-06` | `BLOCKED_DEVICE` | Security Owner | `SyncQueueCrypto` OEM keystore QA (API 26/29/33/34) | `1d` | Offline queue encryption disabled (`false`) | **P1** |
| `DEV-07` | `BLOCKED_DEVICE` | QA Lead | Full Release QA Test Matrix (`4` devices × `4` net × `2` perm × `2` build) | `5d` | OEM / low-RAM regressions | **P1** |
| `CON-01` | `BLOCKED_CONSOLE` | Firebase Owner | App Check Play Integrity migration & soak test | `1d` | Weaker attestation (`recaptcha` default) | **P1** |
| `DEV-05` | `BLOCKED_DEVICE` | QA Lead | 24h soak test (zero Crashlytics crashes / new ANRs) | `2d` | Stability / Play Vitals risk | **P2** |
| `DEV-09` | `BLOCKED_DEVICE` | QA Lead | Per-app language switch & `adb backup` exclusion check | `3h` | Locale/backup edge bugs | **P2** |
| `DEV-03` | `BLOCKED_DEVICE` | Performance Owner | Startup benchmark & real `:baselineprofile` rules | `2d` | Suboptimal cold start (`<1.5s` target) | **P2** |
| `DOM-03` | `BLOCKED_DOMAIN` | Release / Web Owner | Host `assetlinks.json` at `/.well-known/assetlinks.json` (if App Links enabled) | `2h` | Optional deep links unverified | **P3** |

### Tooling Waivers (non-release-blocking, separate from 19 hard blockers)

| ID | Category | Owner | Summary | Reason / Fallback |
|---|---|---|---|---|
| `CON-07` | `BLOCKED_CONSOLE` (tooling) | Security / CI Owner (DevOps) | Local Semgrep SAST unavailable | Container lacks `semgrep`/`pip`; CI `sast` job runs on push/PR (`continue-on-error: true`, SARIF upload) |
| `CON-08` | `BLOCKED_CONSOLE` (tooling) | Release / CI Owner (DevOps) | Local PyYAML unavailable | Container lacks `pip`/`apt-get`; validated via `scripts/yaml_sanity.py` (`4/4` tests) + `npx -y yaml-lint` |

---

## Phần E — Acceptable Tech Debt

| Item | Status | Reason | Owner | Risk if Ship |
|---|---|---|---|---|
| `data/ar` coverage `1.4% (1/71)` | WAIVED | ARCore cannot run inside Robolectric without physical device/emulator | Android Lead | Low if `DEV-10` AR QA passes |
| Heading parity `101/102` | WAIVED | Extra VI wrapper heading at `app/README.md:168` | Docs Owner | None (docs only) |
| `CON-07` local Semgrep | WAIVED | Absent in container; CI runs Semgrep on push/PR | DevOps | Low (mitigated by CI) |
| `CON-08` local PyYAML | WAIVED | Absent in container; `yaml_sanity.py` + `yaml-lint` pass | DevOps | None (CI YAML valid) |
| `isMinifyEnabled = false` | DEFERRED | Kept off safely until `DEV-01` R8 QA finishes | Android Lead | Medium (larger APK, unobfuscated bytecode) |
| TLS pinning disabled | WAIVED | Intentional to avoid certificate rotation outages | Security Owner | Low (standard HTTPS + `cleartextTrafficPermitted="false"`) |
| `debug.keystore.base64` | IGNORED | Exists on disk for deterministic debug signing; gitignored (not committed) | Release Engineer | None (debug only) |
| `public/assets/aistudio/` | REVIEW | `4` prompt text attachments (`~120 KB`) tracked in repo; non-secret | Owner | None (repo clutter only; clean before `main` if desired) |

---

## Phần F — Đề xuất con đường thương mại hóa (3 Paths)

| Path | Blockers Closed | Effort (person-days) | Timeline | Risk | Rollout Condition |
|---|---|---:|---|---|---|
| **Path 1 — Fast Ship** | **P0 only** (`CON-02..06`, `DOM-01..02`, `DEV-08`, `DEV-10`) + `DEV-04` (real screenshots for Play listing) | **`~6.0 pd`** | **`2–3` tuần** | **Cao** (`isMinifyEnabled=false`, no 4-device matrix, no 24h soak, no Play Integrity cutover) | Squash merge → Internal Testing → Closed Testing → Limited Production |
| **Path 2 — Thorough Ship** | **All P0 + P1 + P2** (`DEV-01..10`, `CON-01..06`, `DOM-01..02`; `DOM-03` optional) | **`~19.0 pd`** | **`4–6` tuần** | **Thấp** (full 4×4×2×2 matrix, R8 verified, 24h soak, Baseline Profile, Play Integrity) | Full QA sign-off (`QA_DEVICE_REPORT_TEMPLATE.md`) → Production 100% |
| **Path 3 — Staged Ship (Recommended)** | Week 1–2: P0 → Internal; Week 3–4: P1 (`DEV-01/02/04/06/07`, `CON-01`) → Closed; Week 5–6: P2 (`DEV-03/05/09`) → Open; Week 7–8: Production | **`~19.0 pd`** (spread) | **`7–8` tuần** | **Rất thấp** (real pilot feedback before R8/encryption/Play Integrity cutover) | Staged Play Console rollout (`10%` → `50%` → `100%`) |
