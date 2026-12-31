# L3 — Feature Done Matrix (`DONE_MATRIX.md`)

- **Source of Truth:** Verified directly against `app/src/main/java/**` (`55` files), `app/src/test/java/**` (`51` files = `50` automated suites + `1` manual checklist), and live XML results in `app/build/test-results/testDebugUnitTest/*.xml` (`50` suites / **`215` tests** / `0` failures / `0` skipped, rebuilt `2026-12-31 09:19 UTC`).

## 1. Complete Feature-by-Feature Matrix (`18` Features)

| # | Feature | Code | Tests (Live XML Count) | Docs | Device QA | Status |
|---:|---|---|---|---|---|---|
| 1 | Google Sign-In | `AuthRepository` + `AuthViewModel` (DONE) | `AuthRepositoryTest` (`15`) + `AuthViewModelTest` (`9`) + `AuthHelpersTest` (`7`) + `AuthScreenTest` (`3`) (DONE) | README (DONE) | `DEV-10`, `CON-03`, `CON-04` (BLOCKED) | **PARTIAL** |
| 2 | Dashboard | `DashboardScreen` (DONE) | `DashboardScreenTest` (`3`) (DONE) | README (DONE) | `DEV-10`, `DEV-07` (BLOCKED) | **PARTIAL** |
| 3 | Operations Logbook (`BM.QT.KT.04.03`) | `OperationsScreen` + `OperationLogDialog` + `OperationFormsCatalog` (DONE) | `OperationsScreenTest` (`4`) + `OperationFormsCatalogTest` (`2`) + `SignaturePadCanvasTest` (`1`) (DONE) | README (DONE) | `DEV-10` (BLOCKED) | **PARTIAL** |
| 4 | Equipment Register | `EquipmentScreen` + `TechnicalCatalog` (DONE) | `EquipmentScreenTest` (`3`) + `TechnicalCatalogTest` (`3`) (DONE) | README (DONE) | `DEV-10` (BLOCKED) | **PARTIAL** |
| 5 | Maintenance & Work Orders | `MaintenanceScreen` + `CmmsRepository` (DONE) | `MaintenanceScreenTest` (`3`) + `CmmsRepositoryTest` (`17`) + `CmmsRepositoryValidationTest` (`3`) (DONE) | README (DONE) | `DEV-10` (BLOCKED) | **PARTIAL** |
| 6 | AI Vision Scanner | `CameraAiScreen` + `VisionScannerService` + `OfflineVisionDefectClassifier` (DONE) | `CameraAiScreenTest` (`3`) + `VisionScannerServiceTest` (`16`) + `OfflineVisionDefectClassifierTest` (`10`) + `ThinkingLevelCompatTest` (`4`) (DONE — `94.2%` L / `83.3%` B) | README (DONE) | `DEV-10`, `CON-01` (BLOCKED) | **PARTIAL** |
| 7 | AR Repair Guidance | `ArRepairScreen` + `ArRepairViewModel` + `ArGuidanceService` + `ArAvailability` (DONE) | `ArRepairScreenTest` (`2`) + `ArRepairViewModelTest` (`2`) + `ArGuidanceOverlayTest` (`2`) + `ArGuidanceServiceTest` (`2`) + `ArGuidanceAndVisionTest` (`2`) (`data/ar` `1.4%` L WAIVED) | README (DONE) | `DEV-10` (BLOCKED) | **PARTIAL** |
| 8 | Offline Sync Queue & Crypto | `OfflineSyncQueue` + `SyncConflictResolver` + `SyncQueueCrypto` (`false` default) (DONE) | `OfflineSyncQueueTest` (`11`) + `SyncQueueCryptoTest` (`5`) + `ConnectivityMonitorTest` (`9`) (DONE) | `SYNC_QUEUE_ENCRYPTION.md` (DONE) | `DEV-10`, `DEV-06` (BLOCKED) | **PARTIAL** |
| 9 | Reports (`CSV` / `XLSX`) | `ReportsScreen` + `ReportExporter` (DONE; no PDF) | `ReportsScreenTest` (`2`) + `ReportExporterTest` (`3`) (DONE) | README (DONE) | `DEV-10` (BLOCKED) | **PARTIAL** |
| 10 | Quick Inventory | `InventoryQuickScreen` (DONE) | `InventoryQuickScreenTest` (`2`) (DONE) | README (DONE) | `DEV-10` (BLOCKED) | **PARTIAL** |
| 11 | Cross Audit | `CrossAuditScreen` (DONE) | `CrossAuditScreenTest` (`1`) (DONE) | README (DONE) | `DEV-10` (BLOCKED) | **PARTIAL** |
| 12 | Workflow Approval | `WorkflowApprovalScreen` (DONE) | `WorkflowApprovalScreenTest` (`3`) (DONE) | README (DONE) | `DEV-10` (BLOCKED) | **PARTIAL** |
| 13 | Account Deletion (Play Data Safety) | `AccountDeletionScreen` + `AuthViewModel.deleteAccount()` (DONE) | `AccountDeletionScreenTest` (`3`) (DONE) | README (DONE) | `DEV-10`, `DOM-01`/`DOM-02` (BLOCKED) | **PARTIAL** |
| 14 | Analytics Consent (GDPR/CCPA) | `AnalyticsConsentScreen` + `AnalyticsConsentStore` (DONE) | `AnalyticsConsentScreenTest` (`2`) + `AnalyticsConsentStoreTest` (`4`) (DONE) | README (DONE) | `DEV-10`, `DOM-01` (BLOCKED) | **PARTIAL** |
| 15 | RBAC 4-Tier Matrix | `AdminRbacPolicy` + `shared/rbac-matrix.json` + `functions/rbac-guard.mjs` (DONE) | `AdminRbacPolicyTest` (`6` — `48+8` action, `126+21` module combos; `100.0%` L) (DONE) | README + ADR (DONE) | N/A (policy logic) | **DONE** |
| 16 | Resilience Checker | `ResilienceChecker` (`RESILIENCE_ENFORCE=false` default) (DONE) | `ResilienceCheckerTest` (`6`) (DONE) | `ADR-0007` (DONE) | `CON-02` (`EXPECTED_CERT_SHA256`), `DEV-01` (BLOCKED) | **PARTIAL** |
| 17 | App Check (`recaptcha` + Play Integrity prep) | `AppCheckHelper` (DONE) | `AppCheckHelperTest` (`11` — `95.6%` L / `91.7%` B) (DONE) | `ADR-0006` (DONE) | `CON-01` (BLOCKED) | **PARTIAL** |
| 18 | Firestore Security Rules | `firestore.rules` + `firestore.indexes.json` (DONE) | `firestore.test.js` (`11/11` emulator tests) (DONE) | README (DONE) | `CON-05` Console deploy parity (BLOCKED) | **PARTIAL** |

*(Additional tested infrastructure suites not shown as separate rows: `AppModuleTest` `3`, `NetworkSecurityConfigTest` `2`, `FirestoreErrorsTest` `2`, `IotGatewayTest` `4`, `SensorReadingTest` `1`, `CmmsModelsTest` `4`, `MainShellTest` `1`, `CmmsComponentsTest` `1`, `DynamicFieldComponentsTest` `1`, `CmmsViewModelTest` `4`, `AppLogTest` `2`, `ImageCompressorTest` `4`, `ExampleRobolectricTest` `1`, `ExampleUnitTest` `1` — total exact sum = **`215` tests across `50` suites**.)*

## 2. Classification Summary (3 Groups)

### A. `DONE + VERIFIED` (logic + tests + docs sufficient — no device required)
- **RBAC 4-Tier Matrix** (`AdminRbacPolicyTest` `6/6`, `100.0%` line / `87.2%` branch)
- **CI Security & Coverage Gates** (`.github/workflows/android.yml`, `scripts/check-coverage-gate.py` `6/6`, `scripts/test_yaml_sanity.py` `4/4`, `scripts/check-gitignore.sh`)
- **Documentation & ADRs** (`README.md` EN ↔ `app/README.md` VI parity, `ADR-0001..0008`, `CHANGELOG.md`, `PROMPTS.md`)
- **Core Unit/Domain Logic** (`CmmsModels`, `TechnicalCatalog`, `OperationFormsCatalog`, `AppModule`, `NetworkSecurityConfig`, `FirestoreErrors`, `ImageCompressor`, `ConnectivityMonitor`, `AppLog` static)

### B. `DONE + PENDING_DEVICE` (code + unit tests complete; awaiting physical hardware / Console)
- Google Sign-In (`DEV-10`, `CON-03`, `CON-04`)
- Dashboard, Operations Logbook, Equipment Register, Maintenance/Work Orders, Reports (`CSV`/`XLSX`), Quick Inventory, Cross Audit, Workflow Approval (`DEV-10`, `DEV-07`)
- AI Vision Scanner (`DEV-10`, `CON-01`)
- Account Deletion & Analytics Consent (`DEV-10`, `DOM-01`, `DOM-02`)
- Firestore Security Rules (`CON-05` Console deploy parity)
- `AppLog` release Logcat check (`DEV-02`) & Backup/Localization (`DEV-09`)

### C. `PARTIAL` (code exists, intentionally behind safe default flags or missing sub-feature / hardware coverage)
- **AR Repair Guidance** (`data/ar` `1.4%` line WAIVED; ARCore requires real device `DEV-10`)
- **Offline Sync Encryption (`SyncQueueCrypto`)** (`SYNC_QUEUE_ENCRYPTED = false`; needs OEM keystore QA `DEV-06`)
- **Resilience Checker** (`RESILIENCE_ENFORCE = false`; needs `EXPECTED_CERT_SHA256` from `CON-02`)
- **App Check Play Integrity** (`APP_CHECK_PROVIDER = "recaptcha"`; needs Console SHA-256 `CON-01`)
- **Release Minification (R8)** (`isMinifyEnabled = false`; needs `DEV-01` smoke test)
- **Baseline Profile** (`app/src/main/baseline-prof.txt` placeholder; needs `:baselineprofile` Macrobenchmark `DEV-03`)
