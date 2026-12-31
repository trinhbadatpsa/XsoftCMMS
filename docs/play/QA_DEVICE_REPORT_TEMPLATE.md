# Device QA Report — Xsoft CMMS v7.1.0

## Metadata
- **Device Model:** `<e.g. Pixel 6 / Galaxy A14 / Redmi 9A / Emulator>`
- **Android Version / API:** `<e.g. Android 14 / API 34>`
- **ARCore Supported:** `<Yes / No>`
- **App Version:** `7.1.0 (versionCode: <N>)`
- **Application ID:** `com.aistudio.xsoftcmms.q7v2nm`
- **Build Type:** `<debug / release (isMinifyEnabled=false|true)>`
- **Keystore SHA-256:** `<hex fingerprint>`
- **Tester / Date:** `<name> / <YYYY-MM-DD>`

## Network Scenarios
| Scenario | Steps | Result (PASS/FAIL/N/A) | Notes / Screenshot Ref |
|---|---|---|---|
| Online | Default network: Sign-In, AI Vision `CLOUD_PRIMARY`, Firestore sync | `<PASS/FAIL/N/A>` | `<ref>` |
| Offline | Airplane mode: create op, `pendingCount > 0`, `SyncStatusBadge` visible | `<PASS/FAIL/N/A>` | `<ref>` |
| Flaky | Toggle airplane mode 3×: queue drains, zero duplicate writes | `<PASS/FAIL/N/A>` | `<ref>` |
| Slow (3G) | Throttle to 3G: no ANR, graceful timeout | `<PASS/FAIL/N/A>` | `<ref>` |

## Permission Scenarios
| Permission | Scenario | Result (PASS/FAIL/N/A) | Notes / Screenshot Ref |
|---|---|---|---|
| Camera | Deny: AR Repair falls back to CameraX 2D; AI Vision prompts | `<PASS/FAIL/N/A>` | `<ref>` |
| Camera | Grant: AR overlay & AI Vision operate normally | `<PASS/FAIL/N/A>` | `<ref>` |
| Network | Airplane mode: offline UI & queue persisted across kill | `<PASS/FAIL/N/A>` | `<ref>` |

## Feature Scenarios
| Feature | Expected Criteria | Result (PASS/FAIL/N/A) | Screenshot Ref |
|---|---|---|---|
| Google Sign-In | Credential Manager enters `MainShell`; `users/{uid}.lastLoginAt` written | `<PASS/FAIL/N/A>` | `docs/screenshots/live/auth.jpg` |
| Dashboard | Technical systems + realtime KPIs + sync badge | `<PASS/FAIL/N/A>` | `docs/screenshots/live/dashboard.jpg` |
| Operations Logbook | `BM.QT.KT.04.03` creation, anomaly check, `SignaturePadCanvas` | `<PASS/FAIL/N/A>` | `docs/screenshots/live/operations.jpg` |
| Equipment Register | Full CRUD + AR Repair launch button | `<PASS/FAIL/N/A>` | `docs/screenshots/live/equipment.jpg` |
| Maintenance / WO | PM/CM/Inspection; `COMPLETED` terminal lock; asset updated | `<PASS/FAIL/N/A>` | `<ref>` |
| AI Vision Scanner | `CLOUD_PRIMARY`, `CLOUD_FALLBACK`, `LOCAL`, `AppCheckException` | `<PASS/FAIL/N/A>` | `docs/screenshots/live/ai-vision.jpg` |
| AR Repair Guidance | Anchored `RepairStep` overlay / CameraX fallback / checklist sync | `<PASS/FAIL/N/A>` | `docs/screenshots/live/ar-repair.jpg` |
| Reports / Inventory / Cross Audit / Workflow | Open & export `BM.QT.KT.04.03` | `<PASS/FAIL/N/A>` | `<ref>` |
| Privacy & Deletion | Analytics opt-in prompt/toggle + in-app Account Deletion | `<PASS/FAIL/N/A>` | `<ref>` |
| Localization & Backup | Language switch (API 13+); `adb backup` excludes `xsoft_sync_ops.json` | `<PASS/FAIL/N/A>` | `<ref>` |
| Release Logcat / Soak | Zero `v/d/i` lines in release; zero crashes/ANRs in 24h soak | `<PASS/FAIL/N/A>` | `/tmp/qa-soak-<ts>.log` |

## Sign-Off
- **Tester:** `<name>`
- **Date:** `<YYYY-MM-DD>`
- **Open Blockers (IDs from `docs/RELEASE_BLOCKERS.md`):** `<e.g. DEV-01, CON-01, DOM-01 or None>`
- **Release Recommendation:** `<GO / NO-GO>`
