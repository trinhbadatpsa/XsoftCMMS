# Sync Queue Encryption (`xsoft_sync_ops.json`)

Status: **Implemented (opt-in via `FeatureFlags.SYNC_QUEUE_ENCRYPTED = false`)**
Related Control: OWASP MASVS-STORAGE (Task A9)

## 1. Data Classification

`context.filesDir/xsoft_sync_ops.json` stores queued offline Firestore operations (`SyncOp`) until connectivity is restored:

| Field | Sensitivity | Notes |
|---|---|---|
| `id`, `collection`, `docId`, `op` | Internal | Structural identifiers (UUID, collection name, document ID) |
| `payload` | **Confidential / Potentially PII** | Work order descriptions, technician notes, equipment readings, or user-entered field values |
| `enqueuedAt`, `attempts`, `status` | Low | Operational metadata for conflict resolution & exponential backoff |
| `lastError` | Low–Medium | Error message from failed Firestore write |

Because `payload` may hold customer facility notes, asset details, or user-authored maintenance logs, encrypting the queue file at rest improves defense-in-depth on rooted/compromised devices or backup extraction paths.

## 2. Risk Analysis (Plaintext Storage)

- **Standard non-rooted device:** Protected by Android app-private sandbox (`context.filesDir`, mode `0700`) and file-based encryption (FBE) on Android 10+.
- **Rooted device / physical dump:** An attacker with root access can inspect `xsoft_sync_ops.json` directly in plaintext.
- **Unencrypted backup:** Prevented separately if `android:allowBackup="false"` / restricted data extraction rules are enforced.
- **Availability risk:** Losing or corrupting the encryption key (e.g., keystore invalidation after lock-screen reset on certain OEMs) could drop unsynced field operations if not handled gracefully.

## 3. Options Evaluated

| Option | Library / Mechanism | Pros | Cons |
|---|---|---|---|
| **A. `androidx.security:security-crypto` (`EncryptedFile`)** | Jetpack Security Crypto (`1.1.0-alpha06` / deprecated `1.0.0`) | Standardized API | `1.1.0-alpha06` is alpha and `1.0.0` is deprecated; adds extra dependency and Tink transitives |
| **B. Platform `AndroidKeyStore` AES-256-GCM envelope** *(Chosen)* | `javax.crypto.Cipher` + `KeyGenParameterSpec` (`SyncQueueCrypto.kt`) | Zero extra dependencies, non-deprecated platform API, easy JVM/Robolectric unit testing via key provider injection, full control over envelope versioning (`ENC:v1:`) and legacy plaintext fallback | ~80 lines of well-contained crypto wrapper code to maintain |
| **C. Plaintext in app sandbox** | `File.writeText` | Zero risk of keystore invalidation | Fails enterprise MASVS-STORAGE expectations for offline PII/work-order payloads |

## 4. Decision & Implementation

We chose **Option B** — `com.example.data.sync.SyncQueueCrypto` (`ENC:v1:<base64-iv>:<base64-ciphertext>` using AES-256-GCM with 128-bit auth tag and hardware-backed `AndroidKeyStore` key alias `xsoft_sync_queue_aes_key`):

- **Default flag:** `FeatureFlags.SYNC_QUEUE_ENCRYPTED = false` for v7.1.0 to avoid disrupting existing offline queues or automated upgrades until device QA validates keystore stability across OEMs.
- **Backwards compatibility:** `SyncQueueCrypto.readText()` detects whether the file starts with `ENC:v1:`. If not, it reads legacy plaintext JSON seamlessly and encrypts on the next write once the flag is enabled.
- **Migration path (v7.2.0):**
  1. Run Robolectric + device QA (lock/unlock, process death, upgrade from plaintext `xsoft_sync_ops.json`, corrupted envelope handling).
  2. Flip `FeatureFlags.SYNC_QUEUE_ENCRYPTED = true` (or bind to Remote Config).
  3. Apply the same wrapper to `xsoft_offline_queue.json` if legacy submission queue remains active.
  4. Monitor Crashlytics for `AEADBadTagException` / `KeyStoreException` during the 24-hour soak test.

## 5. Verification

- Unit tests: `app/src/test/java/com/example/data/sync/SyncQueueCryptoTest.kt` (plaintext default, AES-256-GCM round-trip, legacy plaintext read compatibility, corrupted envelope rejection).
- Device QA: **BLOCKED** in cloud build environment (requires physical Android device to verify OEM `AndroidKeyStore` behavior).
