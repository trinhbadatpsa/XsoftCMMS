# B0 Baseline Verification Status

Verified prior to starting Tasks **B1 → B7** (zero production or test edits performed before writing this snapshot).

## 1. Metrics Parity (Measured vs README)

| Metric | Measured Report | README (`README.md` / `app/README.md`) | Match? | Notes |
|---|---|---|---|---|
| Unit & UI test count | `152` (0 fail, 0 error, 0 skip) | `152` (0 skip) | Yes | Verified from `app/build/test-results/testDebugUnitTest/TEST-*.xml` |
| Unit test suites | `36` | `36` | Yes | 37 `.kt` files incl. manual `ReleaseMinificationSmokeTest.kt` |
| Overall line coverage | `55.3%` (`4116/7437`) | `55.3%` (`4116/7437`) | Yes | JaCoCo XML |
| Overall branch coverage | `40.2%` (`1016/2525`) | `40.2%` (`1016/2525`) | Yes | JaCoCo XML |
| Data layer (`com.example.data.*`) line | `73.7%` (`1504/2042`) | `73.7%` (`1504/2042`) | Yes | JaCoCo XML |
| Data layer branch | `55.7%` (`443/796`) | `55.7%` (`443/796`) | Yes | JaCoCo XML |
| `data/ai` line / branch | `67.7%` (`364/538`) / `56.8%` (`150/264`) | `67.7%` / `56.8%` | Yes | Exceeds A1 gate (`55%` / `46%`) |
| `VisionScannerService.kt` line / branch | `47.7%` (`159/333`) / `36.7%` (`61/166`) | `47.7%` / `36.7%` | Yes | Below B1b target (`>= 70%` / `>= 55%`) |
| `core` line / branch | `22.2%` (`18/81`) / `33.3%` (`12/36`) | `22.2%` / `33.3%` | Yes | Below B1 target (`>= 60%` / `>= 50%`) |
| `ui/screens` branch | `34.6%` (`308/889`) | `34.6%` | Yes | Below B2 target (`>= 45%`) |
| `data/sync` branch | `45.6%` (`52/114`) | `45.6%` | Yes | Below B2 target (`>= 55%`) |
| `data/repository` branch | `47.5%` (`58/122`) | `47.5%` | Yes | Below B2 target (`>= 55%`) |
| Firestore rules tests (`npm run test:rules`) | `11/11` passed (`exit 0`) | `11` | Yes | Log saved at `/tmp/b0-rules.log` |

## 2. Structural Checks
- `app/src/test/java/com/example/core/AppModuleTest.kt`: **MISSING** (expected before B1).
- `.github/workflows/android.yml` coverage gate: **MISSING** (expected before B5).

## 3. Pending Tasks (B1–B7)
- **B1** (pending): Raise `com.example.core` from `22.2%` line / `33.3%` branch to `>= 60%` line / `>= 50%` branch (`AppModuleTest.kt` + expand `AppCheckHelperTest.kt`).
- **B1b** (pending): Raise `VisionScannerService.kt` from `47.7%` line / `36.7%` branch to `>= 70%` line / `>= 55%` branch.
- **B2** (pending): Raise branch coverage: `ui/screens` (`34.6% → >= 45%`), `data/sync` (`45.6% → >= 55%`), `data/repository` (`47.5% → >= 55%`).
- **B3** (pending): Add missing suites (`AuthScreenTest`, `AuthHelpersTest`, `ArRepairScreenTest`, `ArRepairViewModelTest`, `CmmsComponentsTest`, `MainShellTest`, `OperationFormsCatalogTest`, `SensorReadingTest`).
- **B4** (pending): Re-verify 4-tier RBAC parity (`Web 8/8`, `firestore.test.js 11/11`, `AdminRbacPolicyTest 3/3`) + add `scripts/verify-rbac-sync.mjs`.
- **B5** (pending): Tighten `.github/workflows/android.yml` (coverage gate, `continue-on-error: false` where clean, `release-verify`, `instrumented-test`).
- **B6** (pending): Finalize enforcement decisions in ADRs (`RESILIENCE_ENFORCE`, `SYNC_QUEUE_ENCRYPTED`, `APP_CHECK_PROVIDER`, `isMinifyEnabled`) & MASVS tags.
- **B7** (pending): Update `docs/ANDROID_V7_1_0_STATUS.md`, `README.md`, `app/README.md`, and `PROMPTS.md` with exact post-B1–B6 verified metrics.
