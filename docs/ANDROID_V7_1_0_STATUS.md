# Xsoft CMMS Android v7.1.0 — Release Readiness Status

Generated after verifying `./gradlew :app:testDebugUnitTest :app:jacocoTestReport` and `compile_applet` on the current cloud build workspace.

## 1. Status Matrix

| Area | Item | Status | Evidence / Blocker |
|---|---|---|---|
| **Tests** | Unit + Robolectric + Compose UI suite | **DONE** | `152` tests across `36` suites (`0` fail, `0` error, `0` skip) |
| **Coverage** | Overall JaCoCo coverage | **DONE** | **`55.3%` line** (`4,116/7,437`) / **`40.2%` branch** (`1,016/2,525`) |
| **Coverage** | Data layer (`com.example.data.*`) | **DONE** | **`73.7%` line** (`1,504/2,042`) / **`55.7%` branch** (`443/796`) |
| **Coverage** | `data/ai` gate (`>= 55.0%` line, `>= 46.0%` branch) | **DONE** | **`67.7%` line** (`364/538`) / **`56.8%` branch** (`150/264`); zero prod edits to `data/ai/` |
| **Firestore** | Zero-trust rules + 4-tier RBAC deployment | **DONE** | `firestore.rules` deployed; `firestore.test.js` `11/11` passing |
| **Logging (A4)** | `AppLog` debug-gating + static audit | **DONE** (static) / **BLOCKED_DEVICE** (Logcat) | Migrated Auth/AppCheck/FirestoreErrors/Sync; release logcat check needs device |
| **Resilience (A5)** | `ResilienceChecker` (root/debugger/tamper) | **PARTIAL** | Implemented non-blocking (`RESILIENCE_ENFORCE = false`), tested; release `EXPECTED_CERT_SHA256` & enforcement deferred |
| **App Check (A6)** | Play Integrity provider toggle | **BLOCKED_CONSOLE** | Code prep done (`APP_CHECK_PROVIDER = "recaptcha"` default + fallback); Console SHA-256 & Cloud project number required |
| **CI Security (A7)** | `sast`, `dependency-scan`, `npm-audit` | **DONE** | Added to `.github/workflows/android.yml` (`continue-on-error: true`); `scripts/check-licenses.sh` added |
| **Network CT (A8)** | Certificate Transparency review & script | **DONE** (doc + script) | `docs/security/CERTIFICATE_TRANSPARENCY.md`, manual `scripts/check-ct.sh`; TLS pinning intentionally off |
| **Storage (A9)** | `SyncQueueCrypto` (AES-256-GCM envelope) | **PARTIAL** | Implemented (`SYNC_QUEUE_ENCRYPTED = false` default) + wired + tested; OEM keystore QA is **BLOCKED_DEVICE** |
| **Docs (A3/A10)** | `README.md` ↔ `app/README.md` + `PROMPTS.md` | **DONE** | Exact measured counts synced; zero stale references |
| **R8 / Minify** | `isMinifyEnabled = true` on release | **BLOCKED_DEVICE** | Kept `false` safely; requires upload keystore + device smoke test matrix |
| **Release Signing** | Production upload keystore (`.jks`) | **BLOCKED_CONSOLE** | Requires owner-generated keystore (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) |
| **Performance** | Startup benchmark & Baseline Profile | **BLOCKED_DEVICE** | Requires Pixel 6 (API 34), Galaxy A14 (API 33), Redmi 9A (API 29) |
| **Play Listing** | 6 live device screenshots | **BLOCKED_DEVICE** | Currently UI mockups in `docs/screenshots/*.jpg` |
| **Privacy / Legal** | Public Privacy Policy & data retention URL | **BLOCKED_DOMAIN** | Requires public HTTPS domain hosted by owner |

## 2. Legend
- **DONE** — Implemented and verified in this environment.
- **PARTIAL** — Code & unit tests complete; intentionally behind a safe default feature flag pending QA/Console rollout.
- **BLOCKED_DEVICE** — Requires a physical Android device / ADB (unavailable in cloud build container).
- **BLOCKED_CONSOLE** — Requires Firebase Console / Google Play Console admin credentials or release keystore.
- **BLOCKED_DOMAIN** — Requires a public HTTPS domain owned by the publisher.

## 3. Manual Owner Checklist (Before Play Store Production Launch)
1. **Upload Keystore & Release Signing:** Generate `my-upload-key.jks` (`alias upload`), back it up securely outside Git, and configure `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`, `VERSION_CODE`, and `EXPECTED_CERT_SHA256` in CI secrets.
2. **Play Integrity on Firebase Console:** Register release SHA-256 fingerprint under *App Check → Apps → Play Integrity*, populate `R.string.play_integrity_cloud_project_number`, verify soak test, then flip `FeatureFlags.APP_CHECK_PROVIDER = "play_integrity"`.
3. **Privacy Policy URL:** Publish a public Privacy Policy at `https://<your-domain>/privacy` and link it in Google Play Console Data Safety form.
4. **Data Retention Statement:** Publish clear retention/deletion timelines matching `AccountDeletionScreen` behavior.
5. **6 Real Device Screenshots:** Capture live screenshots (`auth`, `dashboard`, `operations`, `equipment`, `ai-vision`, `ar-repair`) on API 34 hardware and replace `docs/screenshots/*.jpg`.
6. **Startup Benchmark & Baseline Profile:** Measure cold/warm start and frame drops on **Pixel 6 (API 34)**, **Samsung Galaxy A14 (API 33)**, and **Xiaomi Redmi 9A (API 29)** per `docs/performance/STARTUP_BENCHMARK.md`.
7. **Release QA Matrix with `isMinifyEnabled = true`:** Run the full `docs/performance/MINIFY_VERIFICATION.md` smoke test (Google Sign-In, AI Vision, AR Repair, Offline Sync + `SyncQueueCrypto`, Release Logcat zero `v/d/i`, Crashlytics `mapping.txt`) before switching `isMinifyEnabled = true`.
8. **Manual CT Verification:** Run `./scripts/check-ct.sh` from a workstation with `openssl` during enterprise security reviews.
