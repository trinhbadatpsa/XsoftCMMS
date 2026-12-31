# R8 / Minify Verification

## Environment Note
This build environment has no physical Android device, no ADB access, and no release upload keystore (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`). Therefore, `isMinifyEnabled = false` is intentionally kept as the safe default in `app/build.gradle.kts`, and the `signingConfigs` block is preserved unchanged.

## APK Size
| Build | APK size | AAB size |
|---|---|---|
| `isMinifyEnabled = false` (v7.1.0 debug) | _measure via `./gradlew :app:assembleDebug`_ | N/A |
| `isMinifyEnabled = false` (v7.1.0 release) | _measure with upload keystore_ | _measure with upload keystore_ |
| `isMinifyEnabled = true` (release test) | _measure after device QA_ | _measure after device QA_ |

## Device Smoke Test Matrix (Required Before Flipping to `true`)
| Feature | Result | Notes |
|---|---|---|
| Google Sign-In (`CredentialManager`) | Pending device run | Verify `default_web_client_id` & auth keep rules |
| AI Vision (`Firebase.ai` + `ThinkingLevel`) | Pending device run | Verify `com.google.firebase.ai.**` keep rules |
| AR Repair (ARCore + CameraX 2D fallback) | Pending device run | Verify ARCore reflection keep rules |
| Offline Sync (`xsoft_sync_ops.json`) | Pending device run | Verify JSON serialization round-trip |
| Crashlytics + mapping upload | Pending device run | Verify `mapping.txt` deobfuscates stack traces |

See also the full **Release QA Test Matrix** (Section 5) in [`README.md`](../../README.md#release-qa-test-matrix).

## Verbose logs (MASVS-CODE, Task A4)
Static review completed for `android.util.Log.*` across `app/src/main/java`. Sensitive auth/sync/app-check paths now route through `com.example.util.AppLog` (`v/d/i` gated on `BuildConfig.DEBUG`; `w/e` preserved for diagnostics without dumping credentials/PII).

| File | Status | Notes |
|---|---|---|
| `util/AppLog.kt` | Implemented | Debug-gated `v/d/i`; unit-tested in `AppLogTest.kt` |
| `data/auth/AuthRepository.kt` | Migrated | All `Log.*` replaced with `AppLog.*` |
| `ui/auth/AuthHelpers.kt` | Migrated | All `Log.w/e` replaced with `AppLog.w/e` |
| `data/firestore/FirestoreErrors.kt` | Migrated | `Log.e` replaced with `AppLog.e` |
| `core/AppCheckHelper.kt` | Migrated | All `Log.*` replaced with `AppLog.*` |
| `data/sync/OfflineSyncQueue.kt` | Migrated | All `Log.i/w` replaced with `AppLog.i/w` |
| `data/ai/VisionScannerService.kt` | Audited (unchanged) | Kept untouched per Task A1 constraint (no production edits to `data/ai/`); follow-up migration to `AppLog` planned for v7.2.0 |
| `ui/viewmodel/CmmsViewModel.kt` | Audited (`Log.w` only) | Non-sensitive error tag logging |
| `ar/ArAvailability.kt` | Audited (`Log.w` only) | ARCore availability warning |

- **Static review:** DONE
- **Logcat verification on Release build (device):** **BLOCKED_DEVICE** (no physical device / ADB in cloud build environment). Confirm zero `v/d/i` lines under release build + R8 `assumenosideeffects` rule before flipping `isMinifyEnabled = true`.

## Decision
- [ ] Enable `isMinifyEnabled = true` for v7.2.0
- [x] Keep `isMinifyEnabled = false` for v7.1.0 — reason: Release signing keystore and physical Android device QA are not available in this cloud build environment. All 6 ProGuard keep-rule groups are already prepared in `app/proguard-rules.pro` and the manual checklist is documented in `app/src/test/java/com/example/ReleaseMinificationSmokeTest.kt`.

