# Xsoft CMMS Android v7.1.0 — Release Readiness Status

Generated after verifying `./gradlew :app:testDebugUnitTest :app:jacocoTestReport` and `compile_applet` on the current cloud build workspace.

## 1. Status Matrix

| Area | Item | Status | Evidence / Blocker |
|---|---|---|---|
| **Tests** | Unit + Robolectric + Compose UI suite | **DONE** | `215` tests across `50` suites (`0` fail, `0` error, `0` skip) |
| **Coverage** | Overall JaCoCo coverage | **DONE** | **`84.7%` line** (`6,299/7,437`) / **`63.8%` branch** (`1,611/2,525`) |
| **Coverage** | Data layer (`com.example.data.*`) | **DONE** | **`91.2%` line** (`1,863/2,042`) / **`78.6%` branch** (`626/796`) |
| **Coverage** | `data/ai` gate (`>= 55.0%` line, `>= 46.0%` branch) | **DONE** | **`94.2%` line** (`507/538`) / **`83.3%` branch** (`220/264`); `VisionScannerService.kt`: `90.7%` / `78.9%` |
| **Coverage** | `core` & `core/rbac` | **DONE** | `core`: **`96.3%` line / `91.7%` branch** (`AppModule.kt` `100.0%`, `AppCheckHelper.kt` `95.6%`/`91.7%`); `core/rbac`: **`100.0%` line / `87.2%` branch** |
| **Firestore** | Zero-trust rules + RBAC matrix (`AdminRbacPolicyTest`) | **DONE** (local) / **BLOCKED_CONSOLE** (deploy) | Local emulator `11/11` tests pass (`firestore.test.js`); `AdminRbacPolicyTest` `6/6` (`48+8` action, `126+21` module combos); Console deploy/index parity **`CON-05` OPEN** |
| **Logging (A4)** | `AppLog` debug-gating + static audit | **DONE** (static) / **BLOCKED_DEVICE** (Logcat) | Migrated Auth/AppCheck/FirestoreErrors/Sync; release logcat check needs device (`DEV-02`) |
| **Resilience (A5)** | `ResilienceChecker` (root/debugger/tamper) | **PARTIAL** | Implemented non-blocking (`RESILIENCE_ENFORCE = false`, decided off), tested (`6/6`); release `EXPECTED_CERT_SHA256` & enforcement deferred |
| **App Check (A6)** | Play Integrity provider toggle | **BLOCKED_CONSOLE** | Code prep done (`APP_CHECK_PROVIDER = "recaptcha"` default + fallback, `AppCheckHelperTest` `11/11`); Console SHA-256 & Cloud project number required (`CON-01`) |
| **CI Security (A7/B5/D2/D8)** | `unit-tests`, `firestore-rules`, `sast`, `dependency-scan`, `npm-audit` | **DONE** (CI) / **WAIVED** (local `CON-07`, `CON-08`) | Blocking `unit-tests` (+ `scripts/check-coverage-gate.py`, `6/6` unittest), `firestore-rules`, `scripts/check-licenses.sh`; SARIF upload + `retention-days: 14`; local `Semgrep` (`CON-07`) & `PyYAML` (`CON-08`) unavailable in container — validated via `scripts/yaml_sanity.py` + `npx -y yaml-lint` and CI `sast` (`continue-on-error: true`) |
| **Network CT (A8)** | Certificate Transparency review & script | **DONE** (doc + script) | `docs/security/CERTIFICATE_TRANSPARENCY.md`, manual `scripts/check-ct.sh`; TLS pinning intentionally off |
| **Storage (A9)** | `SyncQueueCrypto` (AES-256-GCM envelope) | **PARTIAL** | Implemented (`SYNC_QUEUE_ENCRYPTED = false` default) + wired + tested (`5/5`); OEM keystore QA is **BLOCKED_DEVICE** (`DEV-06`) |
| **Docs (A3/A10/B6/B7/D1–D9)** | `README.md` ↔ `app/README.md` + `PROMPTS.md` + `RELEASE_BLOCKERS.md` + ADR-0008 | **DONE** | Exact measured counts, `100%` `%` parity, `19` release blockers + `2` tooling waivers in [`docs/RELEASE_BLOCKERS.md`](RELEASE_BLOCKERS.md), ADR-0001..0008 updated |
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

## 4. Known Low Coverage

| Package | Line | Branch | Reason | Waiver | Owner |
|---|---|---|---|---|---|
| `data/ar` (`ArGuidanceService.kt`) | `1.4% (1/71)` | `0.0% (0/51)` | `ArGuidanceService` wraps ARCore; Robolectric cannot run an ARCore session without an emulator or physical device | Accepted; covered by manual AR QA on device (`DEV-10`) | Android Lead |

## 5. Tooling Waivers

- **`CON-07` (Semgrep local unavailable):** `semgrep` binary and `pip` are absent in the cloud container; rely on CI `sast` job (`continue-on-error: true`, SARIF upload). Static secret grep on `app/` returned empty. Owner: Security / CI Owner.
- **`CON-08` (PyYAML unavailable):** `pip`, `ensurepip`, `sudo`, and `apt-get` are absent in the cloud container; validated `.github/workflows/android.yml` with `scripts/yaml_sanity.py` (0 errors) and `npx -y yaml-lint` (`✔`). Owner: Release / CI Owner.

## Container Reset Incident (J-Phase)
- **Date:** 2026-12-31
- **What happened:** The cloud container restarted/reset around `2026-12-31 08:51 UTC` (`uptime` `29 min` at J1 audit) between I-phase and J-phase.
- **What was lost:** `.git/` (original 6 commits `b5e7507..d7faa96`), `/tmp/pr-v7.1.0-ci-docs-FULL.patch`, `/tmp/pr-v7.1.0-ci-docs.patch`, and `app/build/` (prior `test-results/` and `jacocoTestReport.xml`).
- **What was preserved:** Full Kotlin source (`55` main, `51` test incl. manual `ReleaseMinificationSmokeTest.kt`, `1` debug, `1` androidTest), Gradle build configs, `README.md`, `app/README.md`, `CHANGELOG.md`, `PROMPTS.md`, `docs/*`, `scripts/*`, `H1–H3`, and `I1–I4`.
- **Reconstruction:** Re-initialized `.git` on branch `chore/v7.1.0-ci-docs-gate` with **single-commit history; original 6 commits lost**. Re-ran `./gradlew :app:testDebugUnitTest :app:jacocoTestReport --console=plain` and regenerated `/tmp/pr-v7.1.0-ci-docs-FULL.patch`.
- **Impact:** PR will have **1 commit** (not 6); reviewers should use **squash merge** when importing from the reconstructed repo/patch.

