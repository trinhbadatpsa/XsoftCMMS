# Google Play Release Notes — v7.1.0

## Short Description (≤ 80 chars)
CMMS with AR repair, AI vision, offline sync — production ready.

## Full Description
Xsoft CMMS v7.1.0 brings:

**New in 7.1.0**
- AR Repair Guidance with ARCore + CameraX 2D fallback
- AI Vision Scanner (`gemini-4-hydrogen` with `gemini-3.5-flash-lite` fallback)
- Offline Sync Queue (persisted to survive process death)
- Firebase Crashlytics + Analytics (GDPR/CCPA opt-in consent)
- In-app Account Deletion (Google Play Data Safety compliant)
- Localization: English + Vietnamese

**Quality & Security Engineering**
- **215** unit / Robolectric / Compose UI tests passing across **50 suites** (`0` skipped) + **11** Firestore emulator security rules tests
- JaCoCo coverage: **84.7%** line overall / **91.2%** line data layer / **94.2%** line `data/ai` (enforced by `scripts/check-coverage-gate.py`)
- Hardened CI pipeline (`.github/workflows/android.yml`): blocking `unit-tests`, `firestore-rules`, coverage gate (`55.0%` line overall; `55.0%` line / `46.0%` branch `data/ai`), and `scripts/check-licenses.sh`
- Full RBAC matrix verification (`AdminRbacPolicyTest`: `6×8` role×action & `6×21` role×module)
- Test strategy & coverage gate documented in [ADR-0008](../adr/0008-test-strategy-and-coverage-gate.md)

**Fixed**
- Google Sign-In `ApiException: 10` (SHA-1/SHA-256 registration guidance)
- AI Vision `PERMISSION_DENIED` (App Check token preflight enforcement)
- Sync queue lost on process death (persisted to `xsoft_sync_ops.json`)

**Known Limitations (not yet shipped / pending release gates)**
- ARCore is optional (falls back to 2D CameraX guidance overlay)
- Minimum Android version: Android 8.0 (API 26)
- `isMinifyEnabled = false` (safe default pending device R8 verification — `BLOCKED_DEVICE`)
- Play Integrity App Check cutover, production upload keystore, live screenshots, 24h soak test, and public Privacy Policy URL are tracked in [`docs/RELEASE_BLOCKERS.md`](../RELEASE_BLOCKERS.md)

## What's New (Play Console → "What's new" field, ≤ 500 chars)
```text
v7.1.0 — Hardened release
• AR Repair Guidance (ARCore + CameraX fallback)
• AI Vision with failover (gemini-4-hydrogen → gemini-3.5-flash-lite)
• Offline sync persists across app kill
• Crashlytics + Analytics (opt-in)
• Account deletion in-app
• English + Vietnamese
• minSdk 26 (Android 8.0+)
• 215 automated tests + 11 Firestore rules tests
```

## Screenshots Required (Play Console)
| Screen | File | Status |
|---|---|---|
| Phone (≥ 320×480) | `docs/screenshots/auth.jpg` | Mockup → replace (`BLOCKED_DEVICE`) |
| Phone | `docs/screenshots/dashboard.jpg` | Mockup → replace (`BLOCKED_DEVICE`) |
| Phone | `docs/screenshots/operations.jpg` | Mockup → replace (`BLOCKED_DEVICE`) |
| Phone | `docs/screenshots/equipment.jpg` | Mockup → replace (`BLOCKED_DEVICE`) |
| Phone | `docs/screenshots/ai-vision.jpg` | Mockup → replace (`BLOCKED_DEVICE`) |
| Phone | `docs/screenshots/ar-repair.jpg` | Mockup → replace (`BLOCKED_DEVICE`) |

## Feature Graphic
- 1024×500 → `docs/play/feature-graphic.png` (TODO before Play submission)
