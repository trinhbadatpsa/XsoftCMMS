# L4 — Gap Analysis (`GAP_ANALYSIS.md`)

- **Scope:** Honest 4-group gap analysis (`NOT DONE`, `PARTIAL`, `BLOCKED`, `WAIVED`) for Xsoft CMMS Android v7.1.0 (`chore/v7.1.0-ci-docs-gate`, `7c0b113`).
- **Rule:** Never mark an open device/Console/domain item as complete. All `19` hard blockers + `2` tooling waivers cross-reference [`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md).

---

## Nhóm 1 — `NOT DONE` (Chưa có code / tính năng CMMS chuẩn còn thiếu)

Đối chiếu `README.md` (`## Features Ported`) với `app/src/main/java/**`: toàn bộ feature liệt kê trong README đều **có code** (không phát hiện tính năng "ma" được quảng cáo nhưng thiếu code). Tuy nhiên, các tính năng CMMS chuẩn sau **chưa triển khai** (verified via grep: `0` hits trừ `tenantId` `2` hits tham chiếu mô hình):

| # | Missing Feature | Code Verification | Impact |
|---:|---|---|---|
| 1 | Multi-tenant isolation | `tenantId` appears `2` times only; runtime storage/rules remain per-user `/users/{uid}` | Cannot serve multiple isolated orgs in one DB yet |
| 2 | Push notifications (FCM) | `FirebaseMessaging` = `0` hits | No real-time WO alerts |
| 3 | Scheduled background jobs | `WorkManager` = `0` hits | Sync/reminders run only when app is active |
| 4 | Automated report scheduler | No scheduler code | Manual export only |
| 5 | PDF export | `PdfDocument` = `0` hits (`ReportExporter.kt` supports `CSV` and `XLSX` only) | Users needing printable PDF must convert from XLSX/CSV |
| 6 | Barcode / QR scanner | `Barcode`/`QrCode`/`MLKit` = `0` hits | No instant asset tag scanning |
| 7 | Photo attachment upload for Work Orders | Only AI Vision scan exists; no persistent WO photo gallery upload | Limits field evidence attached to WOs |
| 8 | Persistent audit log trail | `auditLog` = `0` hits | No immutable change history per record |
| 9 | Full offline editor + Backup/Restore UI | Offline queue exists, no dedicated local backup/restore screen | Limited manual recovery UX |
| 10 | Deferred Roadmap Items (ADRs 0001–0004) | MQTT/IoT (`IOT_ENABLED=false`), 2FA/Passkey, Digital Twin 3D, MinIO WORM | Documented as deferred post-v7.1.0 |

---

## Nhóm 2 — `PARTIAL` (Code có, nhưng chưa hoàn chỉnh hoặc chưa verify thiết bị)

| # | Feature / Control | Current State | Missing Piece / Blocker |
|---:|---|---|---|
| 1 | Google Sign-In | `AuthRepository` + `34` unit/UI tests | Real device QA + SHA-1/256 + OAuth (`DEV-10`, `CON-03`, `CON-04`) |
| 2 | AI Vision Scanner | `VisionScannerService` (`90.7%` L) + `OfflineVisionDefectClassifier` (`100.0%` L) | Live `CLOUD_PRIMARY` / `CLOUD_FALLBACK` / `LOCAL` / `AppCheckException` test on device (`DEV-10`, `CON-01`) |
| 3 | AR Repair Guidance | `ArRepairScreen` + `ArGuidanceService` + CameraX fallback | ARCore hardware test (`DEV-10`); `data/ar` `1.4%` line WAIVED |
| 4 | Offline Sync Queue | `OfflineSyncQueue` + `SyncConflictResolver` (`11` tests) | Live drain / process-kill resume / backoff test (`DEV-10`) |
| 5 | Backup Rules | `android:allowBackup="false"`, `backup_rules.xml`, `data_extraction_rules.xml` | `adb backup` exclusion verification on device (`DEV-09`) |
| 6 | Release Minify (R8) | ProGuard rules prepared; `isMinifyEnabled = false` | Signed release R8 smoke test & Crashlytics `mapping.txt` (`DEV-01`) |
| 7 | Baseline Profile | `app/src/main/baseline-prof.txt` placeholder | Real `:baselineprofile` Macrobenchmark run (`DEV-03`) |
| 8 | Verbose Logs | `AppLog` debug-gating migrated (`AppLogTest` `2/2`) | Signed release `adb logcat` check (`DEV-02`) |
| 9 | `SyncQueueCrypto` | AES-256-GCM envelope (`SYNC_QUEUE_ENCRYPTED=false`, `5` tests) | OEM keystore QA across API 26/29/33/34 (`DEV-06`) |
| 10 | Play Integrity App Check | Toggle implemented (`APP_CHECK_PROVIDER="recaptcha"`, `11` tests) | Console SHA-256 + project number + soak cutover (`CON-01`) |
| 11 | Localization (`en` / `vi`) | `locales_config.xml` + `values-vi/strings.xml` | Android 13+ per-app language switch QA on device (`DEV-09`) |

---

## Nhóm 3 — `BLOCKED` (`19` Hard Release Blockers — chờ external)

### `BLOCKED_DEVICE` (`10` IDs)
| ID | Owner | Summary / Criteria | Effort | Dependency |
|---|---|---|---|---|
| `DEV-01` | QA Lead | R8/minify (`isMinifyEnabled = true`) + Crashlytics mapping | `2d` | `CON-02`, `DEV-08` |
| `DEV-02` | QA Lead | Release Logcat zero `v/d/i` lines | `2h` | `CON-02`, `DEV-08` |
| `DEV-03` | Performance Owner | Startup benchmark & real `:baselineprofile` rules | `2d` | `DEV-08` |
| `DEV-04` | QA Lead | `6` live API 34 screenshots replacing mockups | `3h` | `DEV-08`, `CON-03` |
| `DEV-05` | QA Lead | `24h` soak test (0 Crashlytics crashes, 0 new ANRs) | `2d` | `DEV-08`, `CON-06` |
| `DEV-06` | Security Owner | `SyncQueueCrypto` OEM keystore QA (API 26/29/33/34) | `1d` | `DEV-08` |
| `DEV-07` | QA Lead | Release QA Test Matrix (`4×4×2×2`) | `5d` | `DEV-08`, `CON-03..06` |
| `DEV-08` | Android Lead | Android Studio Gradle Sync & `assembleDebug`/`assembleRelease` | `3h` | None (`CON-02` for release sign) |
| `DEV-09` | QA Lead | Localization & `adb backup` exclusion check on device | `3h` | `DEV-08` |
| `DEV-10` | QA Lead | Feature, AR Repair & Offline Sync interactive smoke checks | `2d` | `DEV-08`, `CON-03..06` |

### `BLOCKED_CONSOLE` (`6` hard IDs)
| ID | Owner | Summary / Criteria | Effort | Dependency |
|---|---|---|---|---|
| `CON-01` | Firebase Owner | App Check Play Integrity migration & soak | `1d` | `CON-02`, `CON-03` |
| `CON-02` | Release Engineer | Production upload `.jks` + CI signing secrets + `EXPECTED_CERT_SHA256` | `2h` | None |
| `CON-03` | Firebase Owner | Register debug/release SHA-1 & SHA-256 in Firebase Console | `1h` | `CON-02` (for release SHA) |
| `CON-04` | Firebase Owner | Publish Google Sign-In OAuth consent screen | `2h` | `CON-06`, `DOM-01` (for external publish) |
| `CON-05` | Firebase Owner | Deploy & verify `firestore.rules`, composite indexes, debug tokens | `2h` | `CON-06` |
| `CON-06` | Firebase Owner | Align `.env` & `app/google-services.json` with prod project (ADR-0005) | `2h` | None |

### `BLOCKED_DOMAIN` (`3` IDs)
| ID | Owner | Summary / Criteria | Effort | Dependency |
|---|---|---|---|---|
| `DOM-01` | Product / Legal Owner | Public Privacy Policy URL (`https://<domain>/privacy`, incl. legal review) | `1d` | Publisher domain |
| `DOM-02` | Product / Legal Owner | Data retention & deletion statement matching `AccountDeletionScreen` | `2h` | `DOM-01` |
| `DOM-03` | Release / Web Owner | Host `assetlinks.json` at `/.well-known/assetlinks.json` | `2h` | `CON-02`, publisher domain |

---

## Nhóm 4 — `WAIVED` (Chấp nhận nợ / giới hạn đã ghi nhận)

| # | Item | Waiver ID / Ref | Reason / Fallback | Owner |
|---:|---|---|---|---|
| 1 | `data/ar` low coverage (`1.4%` line `1/71`, `0.0%` branch `0/51`) | `ANDROID_V7_1_0_STATUS.md:49` | ARCore cannot run in Robolectric; covered manually by `DEV-10` | Android Lead |
| 2 | Heading parity `101/102` (`README.md` vs `app/README.md`) | `RELEASE_BLOCKERS.md:83` | Extra VI wrapper heading at `app/README.md:168` | Docs Owner |
| 3 | Local Semgrep SAST unavailable | `CON-07` (`RELEASE_BLOCKERS.md:76`) | Missing in container; CI `sast` runs on push/PR | DevOps |
| 4 | Local PyYAML unavailable | `CON-08` (`RELEASE_BLOCKERS.md:77`) | Missing in container; `yaml_sanity.py` (`4/4`) + `yaml-lint` pass | DevOps |
| 5 | TLS pinning disabled | `CERTIFICATE_TRANSPARENCY.md` | Avoids outage risk on cert rotation; relies on HTTPS + `cleartextTrafficPermitted="false"` | Security Owner |
| 6 | `isMinifyEnabled = false` (temporary) | `MINIFY_VERIFICATION.md` / `DEV-01` | Deferred safely until release R8 device matrix completes | Android Lead |

---

## Discrepancies Noted vs Prior Audit Notes (Read-Only Disclosure)
1. **`debug.keystore.base64` tracking note:** The Phase L prompt listed `debug.keystore.base64` as tracked; actual `git ls-files '*debug.keystore*'` is **empty** (both `debug.keystore` and `debug.keystore.base64` are gitignored on disk).
2. **Code fence count in older docs:** `RELEASE_BLOCKERS.md:83` still cites `24/24` code fences; actual count verified in J2.2 is **`24` top-level (`12` blocks) + `4` indented (`2` blocks) = `28` total (`14` blocks)** on both READMEs.
3. **Prior `6300/7437` vs live `6299/7437`:** Fixed in K3 across live docs (`README.md`, `app/README.md`, `PROMPTS.md`, `ANDROID_V7_1_0_STATUS.md`); immutable historical reports (`H1–K3`) were left unedited.
4. **Original `6`-commit history (`b5e7507..d7faa96`):** Permanently lost during the `2026-12-31 08:51 UTC` container reset; branch is now reconstructed (`534e096` → `7c0b113` → `a5ed204`).
5. **`public/assets/aistudio/` decision (M7 — Option C: `defer`):** Contains `4` tracked non-secret prompt text attachments (`~120 KB`). Kept untouched pending owner decision (retain for provenance vs remove before merging to `main`). Root `.aistudio/` remains untracked.
