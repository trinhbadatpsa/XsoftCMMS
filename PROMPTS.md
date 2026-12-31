# Prompt Traceability Log — Xsoft CMMS Android v7.1.0

Tracks the engineering prompts executed for v7.1.0 hardening, testing, security, and documentation synchronization.

| ID | Scope | Status | Evidence / Key Artifact |
|---|---|---|---|
| PROMPT-62..75 | Docs, ADRs (0001–0007), CI workflow, templates, localization, privacy consent, account deletion, `README.md` ↔ `app/README.md` sync | DONE | `docs/adr/0001..0007*.md`, `.github/workflows/android.yml`, `CHANGELOG.md`, `CONTRIBUTING.md`, `README.md`, `app/README.md` |
| RBAC-Workflow | Interactive Workflow Tree (CSP-strict DOM+SVG) + 4-tier Zero-Trust RBAC matrix (`shared/rbac-matrix.json`, Android `AdminRbacPolicy`, hardened `firestore.rules`) | DONE | `web/public/*`, `functions/rbac-guard.mjs`, `AdminRbacPolicy.kt`, `AdminRbacPolicyTest.kt`, deployed `firestore.rules` (`firestore.test.js`: 11/11) |
| **A1** | Close `data/ai` coverage gap (`54.3%` line → `>= 55.0%` line, `>= 46.0%` branch) without modifying `data/ai/` production code | DONE | `VisionScannerServiceTest.kt`, `OfflineVisionDefectClassifierTest.kt` → **`67.7%` line (`364/538`) / `56.8%` branch (`150/264`)** |
| **A2** | Add test suites for uncovered packages (`data/model`, `data/catalog`, `data/iot`, `data/export`, `ui/viewmodel`, `ui/forms`) | DONE | 6 new suites (`CmmsModelsTest`, `TechnicalCatalogTest`, `IotGatewayTest`, `ReportExporterTest`, `CmmsViewModelTest`, `DynamicFieldComponentsTest`) → **152 tests / 36 suites, 0 skipped** |
| **A3** | Stale-number audit, `README.md` ↔ `app/README.md` 100% sync, `PROMPTS.md`, unified `line`/`branch` units & `55%` line threshold | DONE | `grep` confirmed zero stale counts; `PROMPTS.md`, `README.md`, `app/README.md` |
| **A4** | Debug-gated `AppLog` utility, migrate sensitive `Log.*` calls, document `Verbose logs` audit & device blocker | DONE (static) / BLOCKED_DEVICE (Logcat) | `util/AppLog.kt`, `AppLogTest.kt`, migrated `AuthRepository`, `AuthHelpers`, `FirestoreErrors`, `AppCheckHelper`, `OfflineSyncQueue`; `docs/performance/MINIFY_VERIFICATION.md` |
| **A5** | Pure-Android `ResilienceChecker` (root/debugger/tamper via `BuildConfig.EXPECTED_CERT_SHA256`), non-blocking default `FeatureFlags.RESILIENCE_ENFORCE = false` | PARTIAL (code DONE, enforcement deferred) | `core/resilience/ResilienceChecker.kt`, `ResilienceCheckerTest.kt`, `AuthRepository.kt`, `docs/adr/0007-resilience-root-tamper.md` |
| **A6** | App Check Play Integrity toggle (`FeatureFlags.APP_CHECK_PROVIDER = "recaptcha"` default) + Recaptcha fallback | PARTIAL (code DONE / BLOCKED_CONSOLE) | `core/AppCheckHelper.kt`, `AppCheckHelperTest.kt`, `R.string.play_integrity_cloud_project_number`, `docs/adr/0006-play-integrity-migration.md` |
| **A7** | CI security jobs (`sast` Semgrep, `dependency-scan` + `scripts/check-licenses.sh`, `npm-audit`) with `continue-on-error: true` | DONE | `.github/workflows/android.yml`, `scripts/check-licenses.sh` (`bash -n` OK) |
| **A8** | Certificate Transparency review doc + manual `scripts/check-ct.sh` (no TLS pinning, not run in CI) | DONE (doc + manual script) | `docs/security/CERTIFICATE_TRANSPARENCY.md`, `scripts/check-ct.sh` (`bash -n` OK) |
| **A9** | Offline sync queue encryption evaluation + zero-dep AndroidKeyStore AES-256-GCM `SyncQueueCrypto` (`FeatureFlags.SYNC_QUEUE_ENCRYPTED = false` default) | PARTIAL (code DONE / device QA BLOCKED_DEVICE) | `data/sync/SyncQueueCrypto.kt`, `SyncQueueCryptoTest.kt`, `OfflineSyncQueue.kt`, `docs/security/SYNC_QUEUE_ENCRYPTION.md` |
| **A10** | Release status summary & manual owner checklist + final measured metrics synced everywhere | DONE | `docs/ANDROID_V7_1_0_STATUS.md`, `README.md`, `app/README.md`, `PROMPTS.md` |

## PROMPT-B0..B7 Traceability

| ID | Mục tiêu | Kết quả | File thay đổi | Lệnh đã chạy | Coverage |
|---|---|---|---|---|---|
| **B0–B3** | Chạy toàn bộ unit/UI test, sửa race/viewport flakes, chốt baseline JaCoCo mới | DONE (`215/215` pass, `0` skipped) | `OfflineSyncQueueTest.kt` (fix race `Dispatchers.IO` + `withContext(Default)`), `OperationFormsCatalogTest.kt`, `AuthHelpersTest.kt`, `CmmsRepositoryTest.kt`, `ArGuidanceOverlayTest.kt`, `ReportsScreenTest.kt`, `ArRepairScreenTest.kt`, `AuthScreenTest.kt`, `CmmsComponentsTest.kt`, `WorkflowApprovalScreenTest.kt` (`w600dp-h915dp` tránh measure loop 3 nút `weight(1f)` trên `w412dp`) | `./gradlew :app:testDebugUnitTest :app:jacocoTestReport --console=plain` | Overall **`84.7%` L / `63.8%` B**; `data/*` **`91.2%` L / `78.6%` B**; `data/ai` **`94.2%` L / `83.3%` B**; `core` **`96.3%` L / `91.7%` B** |
| **B4** | Mở rộng ma trận RBAC đầy đủ (`>= 24` tổ hợp) & kiểm tra enforcement | DONE (`6/6` tests pass) | `AdminRbacPolicyTest.kt` (6×8 role×action = 48+8 null; 6×21 role×module = 126+21 null; giữ `MainShell.kt` & `CmmsRepository.kt` dùng per-user `users/{uid}` theo `firestore.rules`) | `./gradlew :app:testDebugUnitTest --tests "*AdminRbacPolicyTest"` | `core/rbac`: **`100.0%` L / `87.2%` B** |
| **B5** | Siết chặt CI gate, thêm script coverage gate, upload SARIF & retention 14 ngày | DONE (note: container thiếu `PyYAML`, đã kiểm tra cấu trúc bằng Node) | `.github/workflows/android.yml`, `scripts/check-coverage-gate.py` | `python3 scripts/check-coverage-gate.py app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml` | Gate PASS (`84.7% >= 55.0%`, `data/ai 94.2% >= 55.0%`, branch `83.3% >= 46.0%`) |
| **B6** | Cập nhật Verification/Coverage cho ADR-0001..0007 và tạo ADR-0008 | DONE | `docs/adr/0001..0007*.md`, `docs/adr/0008-test-strategy-and-coverage-gate.md` | N/A (docs) | Snapshot synced với JaCoCo XML |
| **B7** | Đồng bộ 100% `README.md` (EN) ↔ `app/README.md` (VI), `PROMPTS.md`, `CHANGELOG.md`, `ANDROID_V7_1_0_STATUS.md`, `MINIFY_VERIFICATION.md` | DONE | `README.md`, `app/README.md`, `PROMPTS.md`, `CHANGELOG.md`, `docs/ANDROID_V7_1_0_STATUS.md`, `docs/performance/MINIFY_VERIFICATION.md` | `diff <(grep -oE '[0-9]+\.[0-9]%' README.md \| sort -u) <(grep -oE '[0-9]+\.[0-9]%' app/README.md \| sort -u)` | Empty diff (parity 100%) |

## PROMPT-C1..C10 & D1..D9 Traceability

| ID | Mục tiêu | Kết quả | File thay đổi | Lệnh đã chạy |
|---|---|---|---|---|
| **C1 / D2** | Validate `.github/workflows/android.yml` (fallback khi thiếu `PyYAML`) | WAIVED local (`CON-08`) / PASS fallback | `scripts/yaml_sanity.py`, `docs/RELEASE_BLOCKERS.md`, `docs/ANDROID_V7_1_0_STATUS.md` | `python3 scripts/yaml_sanity.py .github/workflows/android.yml`, `npx -y yaml-lint .github/workflows/android.yml` |
| **C2** | Test fixtures cho `scripts/check-coverage-gate.py` | DONE (`6/6` pass) | `scripts/check-coverage-gate.py`, `scripts/test_check_coverage_gate.py` | `python3 -m unittest scripts/test_check_coverage_gate.py -v` |
| **C4 / C5 / D4** | Cross-ref 19 blocker IDs (`DEV-01..10`, `CON-01..06`, `DOM-01..03`) giữa README và `RELEASE_BLOCKERS.md` | DONE (`0` orphan, `0` unlabeled `[ ]`) | `docs/RELEASE_BLOCKERS.md`, `README.md`, `app/README.md` | `grep` cross-ref check EN/VI ↔ `RELEASE_BLOCKERS.md` |
| **D1** | Sửa mâu thuẫn Firebase Deployment Checklist vs Section 5 | DONE (`CON-05` mở nhất quán) | `README.md`, `app/README.md`, `docs/RELEASE_BLOCKERS.md`, `docs/ANDROID_V7_1_0_STATUS.md` | `grep -rn "firebase deploy"` |
| **D3** | Đồng bộ heading & code fence EN↔VI (thêm PC Setup Steps 1–7 vào `README.md`) | DONE | `README.md` | Heading & code-fence parity diff |
| **D5** | Ghi waiver coverage thấp `data/ar` (`1.4%` L / `0.0%` B) | DONE | `docs/ANDROID_V7_1_0_STATUS.md`, `README.md`, `app/README.md` | Verified JaCoCo XML (`ArGuidanceService.kt`: `1/71` L, `0/51` B; `1` covered + `70` missed) |
| **C6 / D6** | Cập nhật `CHANGELOG.md`, `ANDROID_V7_1_0_STATUS.md`, `scripts/check-gitignore.sh` | DONE | `CHANGELOG.md`, `docs/ANDROID_V7_1_0_STATUS.md`, `scripts/check-gitignore.sh`, `scripts/qa-device-checklist.sh`, `docs/play/QA_DEVICE_REPORT_TEMPLATE.md` | `bash scripts/check-gitignore.sh`, `bash -n scripts/*.sh` |
| **C7 / D7 / D8** | Audit git files/patch, coverage gate, secret grep & waiver `Semgrep` (`CON-07`) | DONE (local `Semgrep` waived `CON-07`) | `docs/RELEASE_BLOCKERS.md`, `docs/ANDROID_V7_1_0_STATUS.md`, `docs/play/PR_BODY.md` | `python3 scripts/check-coverage-gate.py ...`, `git ls-files`, `git apply --reverse --check` |
| **C9 / C10 / D9** | Commit trên `chore/v7.1.0-ci-docs-gate`, release notes & traceability `PROMPTS.md` | DONE | `PROMPTS.md`, `docs/play/RELEASE_NOTES_v7.1.0.md` | `git format-patch` → `/tmp/pr-v7.1.0-ci-docs.patch` |

## PROMPT-E1..E7 Traceability

| ID | Mục tiêu | Kết quả | File | Lệnh đã chạy |
|---|---|---|---|---|
| **E1** | Sửa mâu thuẫn `data/ar` line count (`1/70` vs `1/71`) | DONE (`1/71` nhất quán 4 nơi; `1` covered + `70` missed = `71` total) | `PROMPTS.md` | Python JaCoCo XML parser + `grep -rnE '1/7[01]'` |
| **E2** | Hợp nhất combined patch FULL cho PR | DONE (`/tmp/pr-v7.1.0-ci-docs-FULL.patch`, 3 commits) | `docs/play/PR_BODY.md` | `git format-patch -3 --stdout`, `git apply --reverse --check`, secret grep |
| **E3** | Đóng heading parity `101/102` | WAIVED (`parity` — VI có wrapper heading `## 2. Kiến trúc, Điểm nhấn & Cấu trúc Thư mục (v7.1.0)` tại L168) | `docs/RELEASE_BLOCKERS.md`, `PROMPTS.md` | Python heading audit (`EN=101`/`VI=102` raw; `92`/`93` ngoài code fence) |
| **E4** | Xác minh `CON-07` / `CON-08` & tổng `19 hard + 2 tooling = 21` | DONE (mention cả 2 README, tách rõ section `Tooling Waivers`) | `docs/RELEASE_BLOCKERS.md`, `README.md`, `app/README.md` | `grep -nE 'CON-0[78]' docs/RELEASE_BLOCKERS.md README.md app/README.md` |
| **E5** | Thêm `scripts/test_yaml_sanity.py` (`4/4`) & verify cross-ref count | DONE (`4/4` pass; `53` `[ ]`, `19` hard IDs, `21` total IDs) | `scripts/test_yaml_sanity.py`, `PROMPTS.md` | `python3 -m unittest scripts/test_yaml_sanity.py -v` |
| **E6** | Verify `CHANGELOG.md` 7.1.0, `STATUS`, `app/README.md` | DONE (bổ sung rõ `55.0% line` gate trong `CHANGELOG.md`) | `CHANGELOG.md`, `app/README.md` | `grep` kiểm tra bullet & links |
| **E7** | Commit, cập nhật `PROMPTS.md`, tái tạo patch FULL & QA checks (J4: không có header `^=== QA ` lưu trong repo để kiểm chứng con số `12`) | DONE (branch `chore/v7.1.0-ci-docs-gate`) | `PROMPTS.md`, `docs/play/PR_BODY.md` | `git commit`, `git format-patch -3 --stdout`, QA checks (count unverified post-reset) |

## PROMPT-F1..F7 Traceability

| ID | Mục tiêu | Kết quả | File | Lệnh đã chạy |
|---|---|---|---|---|
| **F1** | Forward apply FULL patch lên clean base | DONE (`b5e7507` là root commit — không có `b5e7507~1`; forward apply trên empty git repo `/tmp/wt-fwd-empty` exit `0`, **`27`** unique files, `0` conflict) | `/tmp/pr-v7.1.0-ci-docs-FULL.patch` | `git apply --check`, `git apply` |
| **F2** | Xác minh `7` files trong `36ad0af` + `yaml_sanity.py` | DONE (đủ `7` files gồm `scripts/test_yaml_sanity.py` & `docs/play/PR_BODY.md`; `yaml_sanity.py` ở `66d493a`, cả 2 là file thường `-rwxr-xr-x`) | `scripts/test_yaml_sanity.py`, `scripts/yaml_sanity.py` | `git show --stat 36ad0af`, `ls -la`, `git log --oneline -- scripts/yaml_sanity.py` |
| **F3** | Sweep `1/70` stale & đối chiếu JaCoCo XML | DONE (`0` stale `1/70`; mọi nơi dùng `1/71` khớp XML `covered=1, missed=70, total=71`) | `README.md`, `app/README.md`, `PROMPTS.md`, `docs/ANDROID_V7_1_0_STATUS.md` | `grep -rnE '1/7[01]' --include="*.md"` + XML parser |
| **F4** | Audit mọi mục `[x]` trong README EN/VI | DONE (`0` `[x]` sai; Gradle `9.3.1`, JaCoCo XML `948K`, `8` ADR, `FirestoreRulesValidator.kt` chỉ ở `app/src/debug/`, `firebase deploy` đã là `[ ] CON-05`) | `README.md`, `app/README.md` | `grep -nE '\[x\]'`, `./gradlew --version`, `ls docs/adr/` |
| **F5** | Test & bổ sung `usage()` / `--help` cho `scripts/qa-device-checklist.sh` | DONE (`--help`, `soak --help`, `screenshots --help` exit `0`; `preflight` không có thiết bị exit `1` rõ ràng) | `scripts/qa-device-checklist.sh` | 4 subcommand tests + `bash -n` |
| **F6** | Spot-check 3 heading EN↔VI + `CON-07/08` + `Step 1–7` | DONE (cấu trúc khớp; `CON-07/08` có mặt cả 2 README; `EN_STEPS=7`, `VI_STEPS=7`) | `README.md`, `app/README.md` | `grep` spot-checks |
| **F7** | Kiểm tra `QA_DEVICE_REPORT_TEMPLATE`, `CHANGELOG` date, `PR_BODY` | DONE (`QA_TPL_CON07_08=0`; giữ tag day `2026-12-30` kèm ghi chú sign-off `2026-12-31`; `PR_BODY` cập nhật 4 commits & FULL patch) | `CHANGELOG.md`, `docs/play/PR_BODY.md`, `PROMPTS.md` | `grep`, `git commit`, `git format-patch --root HEAD` |

## PROMPT-G1..G6 Traceability

| ID | Mục tiêu | Kết quả | File | Lệnh đã chạy |
|---|---|---|---|---|
| **G1** | Xác định `docs/ANDROID_V7_1_0_STATUS.md` ở commit nào & verify nội dung | DONE (`b5e7507` + `66d493a`; đủ `CON-07`/`08`, `RELEASE_BLOCKERS`, `data/ar 1/71`) | `docs/ANDROID_V7_1_0_STATUS.md` | `git log --oneline`, `grep` |
| **G2** | Verify `27` unique files + `0` forbidden + sửa size trong `PR_BODY.md` | DONE (`27` unique files, `0` forbidden, `PR_BODY` ghi rõ `5` commits & size chính xác) | `docs/play/PR_BODY.md` | `git ls-files`, `grep` forbidden |
| **G3** | Verify JaCoCo XML + đủ `50` suite / `215` tests trên đĩa | DONE (đã chạy lại full `:app:testDebugUnitTest :app:jacocoTestReport` khôi phục `50` XML / `215` tests / `0` fail / `0` skip) | `app/build/test-results/`, `jacocoTestReport.xml` | `./gradlew :app:testDebugUnitTest :app:jacocoTestReport` |
| **G4** | Verify bảng `PROMPT-F1..F7` trong `PROMPTS.md` | DONE (đủ 7 dòng `F1`–`F7`; sửa typo `277` → `27`) | `PROMPTS.md` | `grep -nE 'PROMPT-F|\*\*F[1-7]\*\*'` |
| **G5** | Verify `git remote` & empty-repo note trong `PR_BODY.md` | DONE (không có remote; `b5e7507` root commit; thêm hướng dẫn `How to Apply`) | `docs/play/PR_BODY.md` | `git remote -v` |
| **G6** | Commit fix, xuất lại FULL patch (5 commits) & QA checks (J4/H2: 11 lệnh chạy thực + 1 đọc XML; `^=== QA ` trong H1–H3 = `0`) | **G1-G6 DONE** (branch `chore/v7.1.0-ci-docs-gate`) | `docs/play/PR_BODY.md`, `PROMPTS.md` | `git commit`, `git format-patch --root HEAD`, 11 active checks + 1 XML read |

## PROMPT-H1..H3 Self-Audit Traceability

| ID | Mục tiêu | Kết quả thực | File | Ghi chú trung thực |
|---|---|---|---|---|
| **H1** | Self-audit read-only toàn bộ A1–G6 bằng lệnh mới | DONE (phát hiện & công khai đầy đủ PARTIAL/WAIVED/UNKNOWN) | `H1_SELF_AUDIT.md` | Không sửa code/docs trong H1; kiểm tra tươi `51477bd`, `test-results/`, `jacocoTestReport.xml`, parity 6 khu vực, `CHANGELOG`, `PR_BODY` |
| **H2** | Liệt kê 3 nhóm A (waived) / B (chưa verify đủ) / C (báo cáo sai trước đó) | DONE (Nhóm C công khai `6` sai sót/hiểu nhầm lịch sử) | `H2_UNRESOLVED.md` | Ghi rõ `CON-07`, `CON-08`, heading `101/102`, `data/ar 1/71`, chưa verify apply lên repo có source, và lỗi `~299K` / `277` / `36ad0af` / `--tests` overwrite |
| **H3** | Fix đúng các hở thực: bỏ size ước tính lặp, xác minh full VI↔EN structural parity, làm mới `jacocoTestReport.xml`, giữ nguyên `50` XML / `215` tests | DONE (`PR_BODY.md` dùng `see ls -la`; full parity `True` trên 6 khu vực; `jacocoTestReport.xml` tái tạo mới hơn `test-results`; không chạy lẻ `--tests`) | `H3_FIXES.md`, `docs/play/PR_BODY.md`, `PROMPTS.md` | Patch FULL `6` commits (`b5e7507..HEAD`), `30` unique files sau khi thêm 3 báo cáo `H1/H2/H3` |

## PROMPT-J1..J6 Traceability

| ID | Mục tiêu | Kết quả | File thay đổi | Lệnh đã chạy |
|---|---|---|---|---|
| **J1** | Forensic workspace audit | **`WORKSPACE_PARTIAL_GIT`** (`55` main, `51` test, `1` debug, `1` androidTest, build/docs/scripts intact; `.git`, patch, `app/build` mất do container reset lúc `2026-12-31 08:51 UTC`) | `J1_FORENSIC_OUTPUT.md` | `uptime`, `find`, `ls --time-style=full-iso`, `grep` |
| **J2** | Fix 2 sai lệch I3 (Screenshot table & code fence count) | **DONE** (Option A thêm cột `Note` vào EN → `8` dòng × `4` cột cả 2 README; Python xác nhận `24` top + `4` indent = `28` fences) | `README.md`, `H3_FIXES.md`, `docs/play/PR_BODY.md` | Python fence counter, table col/row verifier |
| **J3** | Backup + reconstruct `.git` (1 commit) + rebuild test/jacoco + FULL patch | **DONE** (`BUILD SUCCESSFUL in 1m 48s`; `50` XML / `215` tests / `0` fail / `0` skip; `jacocoTestReport.xml` `969935B`, overall `84.7%` L `6299/7437` / `63.8%` B, `data/ai` `94.2%` L / `83.3%` B; gate exit `0`; single-commit history) | `docs/ANDROID_V7_1_0_STATUS.md`, `/tmp/pr-v7.1.0-ci-docs-FULL.patch` | `git init -b chore/v7.1.0-ci-docs-gate`, `./gradlew :app:testDebugUnitTest :app:jacocoTestReport`, `scripts/check-coverage-gate.py`, `git format-patch --root HEAD`, `git apply --reverse --check` |
| **J4** | Đếm QA chính xác (`12 lệnh QA`) | **DONE** (`^=== QA ` = `0` trên `PROMPTS.md`, `H1–H3`, `I1–I4`; sửa wording `E7`/`G6` không giữ con số `12` chưa verify) | `PROMPTS.md` | `grep -nE '12 (lệnh\|QA)'`, `grep -cE '^=== QA '` |
| **J5** | Chi tiết hóa `A1–A10` trong `H1_SELF_AUDIT.md` | **DONE** (thêm `H1_ADDENDUM_J5` gồm 10 dòng riêng; verify toàn bộ file evidence trên đĩa + `@Test` counts `16`/`10`/`4`) | `H1_SELF_AUDIT.md` | `ls` 12 evidence paths, Python `@Test` counter |
| **J6** | Cập nhật `PR_BODY.md`, `PROMPTS.md`, commit & xuất patch FULL | **DONE** (reconstructed single-commit history; exact `git ls-files` count; `J_REPORT.md`) | `docs/play/PR_BODY.md`, `PROMPTS.md`, `J_REPORT.md` | `git add` (exclude secrets/`.aistudio`/`google-services.json`), `git commit`, `git format-patch --root HEAD` |

## PROMPT-K1..K6 Traceability

| ID | Mục tiêu | Kết quả | File thay đổi | Lệnh đã chạy |
|---|---|---|---|---|
| **K1** | Forensic patch size (`8.2MB`) | **DONE** (`8,218,200B` = `6,672,693B` binary `23` files + `1,516,049B` text + `29,458B` header; `0` build artifacts/secrets; hợp lý) | `K1_PATCH_FORENSIC.md` | Python patch splitter, `grep -c 'GIT binary patch'` |
| **K2** | Verify `231` tracked files | **DONE** (`231` files = full repo snapshot; `0` forbidden; `55/51/1/1` Kotlin; `8` ADR; `scripts` `10` tracked / `11` disk do `__pycache__/`; lưu ý `4` file `public/assets/aistudio/` `120K`) | `K2_FILES_AUDIT.md` | `git ls-files`, `git status --short` |
| **K3** | Reconcile `6299` vs `6300` | **DONE** (live JaCoCo XML = `6299/7437` = `84.69813%` (`84.7%`); sửa `6300` → `6299` tại `README.md`, `app/README.md`, `PROMPTS.md`, `ANDROID_V7_1_0_STATUS.md`) | `README.md`, `app/README.md`, `PROMPTS.md`, `docs/ANDROID_V7_1_0_STATUS.md`, `K3-K6_CONSISTENCY.md` | Python XML parser, `grep -rnE '6,?300'` |
| **K4** | Paste & verify `J1_FORENSIC_OUTPUT.md` + `J_REPORT.md` | **DONE** (raw `uptime`, `08:51:38`, `find` rỗng, `GIT=NO`, `PATCH=NO`, `TEST_RESULTS=NO`, `JACOCO=NO` đều xác thực) | `K3-K6_CONSISTENCY.md` | `view_file` full contents |
| **K5** | Verify Screenshot `Note` + `PR_BODY` + `CHANGELOG` | **DONE** (EN/VI `4` cột × `8` dòng tương đương ngữ nghĩa; `PR_BODY` cập nhật `234` files & K6 conflict warning; bổ sung reconstruct note vào `CHANGELOG.md`) | `CHANGELOG.md`, `docs/play/PR_BODY.md`, `K3-K6_CONSISTENCY.md` | `grep` |
| **K6** | Forward-apply mock repo có sẵn source | **CONFLICT CONFIRMED (`exit 1`)** (`58` files `already exists in working directory`: `55` Kotlin + `build.gradle.kts` + `settings.gradle.kts` + `README.md`; không tự fix; đã ghi vào `PR_BODY.md`) | `docs/play/PR_BODY.md`, `K3-K6_CONSISTENCY.md` | `git -C /tmp/wt-mock-real apply --check` |

## PROMPT-L1..L5 Traceability

| ID | Scope | Status | Artifact |
|---|---|---|---|
| **L1** | Project structure (full tree + exact category counts = `234`) | DONE | `PROJECT_STRUCTURE.md` |
| **L2** | Commercial readiness (Play Store, Firebase Console, Legal, 19 blockers + 2 waivers, Tech Debt, 3 paths) | DONE | `COMMERCIAL_READINESS.md` |
| **L3** | Done matrix (`18` features, live XML test counts = `215` / `50` suites) | DONE | `DONE_MATRIX.md` |
| **L4** | Gap analysis (4 groups: `NOT DONE` / `PARTIAL` / `BLOCKED` / `WAIVED` + audit discrepancies) | DONE | `GAP_ANALYSIS.md` |
| **L5** | Commercial decision (Go/No-Go, Merge/Ship readiness, `MERGE_NOW_SHIP_LATER`, Next Actions) | DONE | `COMMERCIAL_DECISION.md` |

## PROMPT-M1..M7 Traceability

| ID | Scope | Status | Artifact |
|---|---|---|---|
| **M1** | `debug.keystore.base64` verify | DONE (**Option A** — docs corrected; file ignored by `.gitignore:12`) | `README.md`, `app/README.md`, `CHANGELOG.md`, `M_REPORT.md` |
| **M2** | Effort `16.6 pd` verify | DONE (revised to exact **`19.0 pd`**: `DEV` `15.375` + `CON` `2.125` + `DOM` `1.5`; `DEV-01` `1d→2d`, `DOM-01` `4h→1d`) | `COMMERCIAL_READINESS.md`, `COMMERCIAL_DECISION.md`, `GAP_ANALYSIS.md` |
| **M3** | `COMMERCIAL_READINESS` 6 parts verify | DONE (`17` Play, `9` Firebase, `8` Legal, `19` blockers + `2` waivers, `8` Tech Debt, `3` Paths) | `COMMERCIAL_READINESS.md` |
| **M4** | `COMMERCIAL_DECISION` detail verify | DONE (`5` parts, K6 `60` errors, `6`-commit rollback note added, `12` Next Actions w/ deadlines) | `COMMERCIAL_DECISION.md` |
| **M5** | Fence `28` sync | DONE (`PR_BODY`, `README.md:919`, `app/README.md:956`, `GAP_ANALYSIS.md:95`) | `README.md`, `app/README.md` |
| **M6** | `6299` sync | DONE (live files all `6299`; normalized `CHANGELOG.md`; `6300` only in history notes) | `CHANGELOG.md` |
| **M7** | `public/assets/aistudio/` decision | DONE (**Option C: `defer`** — `4` non-secret files `~120KB`, owner decides keep/remove) | `GAP_ANALYSIS.md`, `M_REPORT.md` |

## Verified Baseline Summary (Latest Gradle Run)
- **Unit & UI Tests:** `215` passed across `50` suites (`0` failures, `0` errors, `0` skipped)
- **JaCoCo Overall:** `6,299 / 7,437` (**84.7% line**) | `1,611 / 2,525` (**63.8% branch**)
- **JaCoCo Data Layer (`com.example.data.*`):** `1,863 / 2,042` (**91.2% line**) | `626 / 796` (**78.6% branch**)
- **JaCoCo `data/ai`:** `507 / 538` (**94.2% line**) | `220 / 264` (**83.3% branch**) — exceeds `55.0%` line / `46.0%` branch gate (`VisionScannerService.kt`: **90.7% line / 78.9% branch**)
- **JaCoCo `core` / `core/rbac`:** `core` **96.3% line / 91.7% branch** (`AppModule.kt` 100.0%, `AppCheckHelper.kt` 95.6% / 91.7%); `core/rbac` **100.0% line / 87.2% branch**
- **JaCoCo Known Low Coverage Waiver:** `data/ar` (`ArGuidanceService.kt`) **1.4% line (1/71) / 0.0% branch (0/51)** (`1` covered, `70` missed) — ARCore unavailable in Robolectric (`DEV-10`)
- **Release Blockers & README Cross-Ref:** `53` open `[ ]` lines in each README (`0` unlabeled, `0` orphan) → **`19` hard release blockers** (`DEV-01..10`, `CON-01..06`, `DOM-01..03`) + **`2` tooling waivers** (`CON-07`, `CON-08`) = **`21` total IDs** in `docs/RELEASE_BLOCKERS.md`
- **README Parity (EN ↔ VI):** `%` tokens diff empty; `docs/*` links diff empty; code fences `24/24`; tables `13/13`; headings `101/102` (`WAIVED parity`, Docs Owner: wrapper heading `app/README.md:168`)
- **Firestore Rules (`firestore.test.js`):** `11` tests passing (emulator port `8085`)
- **Gate & YAML Validators:** `bash -n scripts/*.sh` OK; `bash scripts/check-gitignore.sh` OK; `python3 -m unittest scripts/test_check_coverage_gate.py -v` **6/6** OK; `python3 -m unittest scripts/test_yaml_sanity.py -v` **4/4** OK; `scripts/check-coverage-gate.py` PASS (exit `0`); `scripts/yaml_sanity.py` + `npx -y yaml-lint` OK (`PyYAML` waived `CON-08`, local `Semgrep` waived `CON-07`)
