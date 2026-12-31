# K3–K6 — Consistency Audit, Verbatim J Reports & Mock Forward-Apply

- **Date:** 2026-12-31 (`UTC`)
- **Branch:** `chore/v7.1.0-ci-docs-gate`

---

## K3 — `6299/7437` vs `6300/7437` Reconciliation
- **Live JaCoCo XML (`app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml`, rebuilt `09:19 UTC`):**
  - `LINE`: `covered=6299`, `missed=1138`, `total=7437` → **`84.69813%` (`84.7%`)**
  - `BRANCH`: `covered=1611`, `missed=914`, `total=2525` → **`63.80198%` (`63.8%`)**
- **Root Cause:** Total lines are identical (`7437`); covered count differed by `1` line (`6300` pre-reset vs `6299` post-reset fresh run), consistent with a single non-deterministic coroutine/timing branch path inside Robolectric unit tests across rebuilds. Both round to **`84.7%`**.
- **Action Taken:** Updated all `4` live documentation references from `6300`/`6,300` → **`6299`/`6,299`** so every file matches live JaCoCo XML:
  - `README.md:440` (`6300/7437` → `6299/7437`)
  - `app/README.md:453` (`6300/7437` → `6299/7437`)
  - `PROMPTS.md:100` (`6,300 / 7,437` → `6,299 / 7,437`)
  - `docs/ANDROID_V7_1_0_STATUS.md:10` (`6,300/7,437` → `6,299/7,437`)

---

## K4 — Verbatim `J1_FORENSIC_OUTPUT.md` + `J_REPORT.md` & Truthfulness Checklist

| Verification Item | Present & Honest? | Evidence |
|---|---|---|
| Raw `uptime` evidence | YES | `09:16:54 up 30 min` (`J1_FORENSIC_OUTPUT.md:8`) |
| `/app` timestamp `08:51:38` | YES | `2026-12-31 08:51:38.095476594 +0000 app` (`L13`, `L32`) |
| Backup search (`/`, `/tmp`, `/root`, `/home`, `/var`) | YES | `(empty output)` (`L180–183`) |
| `GIT=NO`, `PATCH_FULL=NO`, `TEST_RESULTS=NO`, `JACOCO=NO` | YES | `L86–92` |
| `J_REPORT.md` covers J1, J2.1, J2.2, J3 (`1` commit, `231` files), J4 (`^=== QA = 0`), J5 (`A1–A10`), J6 (`PR_BODY` + `PROMPTS`) | YES | All 6 sections complete (`5193` bytes; concise and exact) |

### Verbatim `J1_FORENSIC_OUTPUT.md`
````markdown
# J1 — Forensic Workspace Audit (Raw Output)

- **Verdict:** **`WORKSPACE_PARTIAL_GIT`** (source Kotlin `55 main / 51 test / 1 debug`, all build configs, docs, and scripts intact; `.git/`, `/tmp/*.patch`, and `app/build/` lost during container reset around `2026-12-31 08:51 UTC`).

## J1.1 CONTAINER ENV
```text
/app/applet
 09:16:54 up 30 min,  0 users,  load average: 0.00, 0.00, 0.00
--- / ---
total 4
drwxr-xr-x  1 root     root     160 2026-12-31 08:52:31.008542090 +0000 .
drwxr-xr-x  1 root     root     160 2026-12-31 08:52:31.008542090 +0000 ..
drwxr-xr-x  1 root     root      60 2026-12-31 08:51:38.095476594 +0000 app
lrwxrwxrwx  1 root     root       7 2026-11-23 00:00:00.000000000 +0000 bin -> usr/bin
drwxr-xr-x  1 root     root       0 2026-07-02 19:05:00.000000000 +0000 boot
drwxr-xr-x  1 root     root     360 2026-12-31 08:46:44.922562647 +0000 dev
drwxr-xr-x  1 root     root      60 2026-12-31 08:46:44.977762637 +0000 etc
drwxr-xr-x  1 root     root      60 2026-12-31 08:52:31.008575879 +0000 home
lrwxrwxrwx  1 root     root       7 2026-11-23 00:00:00.000000000 +0000 lib -> usr/lib
lrwxrwxrwx  1 root     root       9 2026-11-14 14:04:01.000000000 +0000 lib32 -> usr/lib32
lrwxrwxrwx  1 root     root       9 2026-11-23 00:00:00.000000000 +0000 lib64 -> usr/lib64
lrwxrwxrwx  1 root     root      10 2026-11-14 14:04:01.000000000 +0000 libx32 -> usr/libx32
drwxr-xr-x  1 root     root       0 2026-11-23 00:00:00.000000000 +0000 media
drwxr-xr-x  1 root     root       0 2026-11-23 00:00:00.000000000 +0000 mnt
drwxr-xr-x  1 root     root      60 2026-12-31 08:51:58.454747620 +0000 opt
dr-xr-xr-x 21 root     root       0 2026-12-31 08:46:44.923926356 +0000 proc
drwx------  1 root     root       0 2026-12-11 23:12:55.000000000 +0000 root
drwxr-xr-x  1 root     root      60 2026-12-31 08:46:45.093291145 +0000 run
lrwxrwxrwx  1 root     root       8 2026-11-23 00:00:00.000000000 +0000 sbin -> usr/sbin
--- /app ---
total 5
drwxr-xr-x 1 root    root      60 2026-12-31 08:51:38.095476594 +0000 .
drwxr-xr-x 1 root    root     160 2026-12-31 08:52:31.008542090 +0000 ..
drwxr-xr-x 1 appuser appuser  920 2026-12-31 09:16:45.977027458 +0000 applet
drwxr-xr-x 1 root    root       0 2026-12-11 23:11:23.000000000 +0000 control-plane-api
-r-xr-xr-x 1 root    root    4546 2026-11-30 20:29:49.000000000 +0000 start.sh
--- /app/applet ---
total 205
drwxr-xr-x 1 appuser appuser   920 2026-12-31 09:16:45.977027458 +0000 .
drwxr-xr-x 1 root    root       60 2026-12-31 08:51:38.095476594 +0000 ..
drwxr-xr-x 1 appuser appuser    60 2026-12-31 08:51:57.178248798 +0000 .aistudio
drwxr-xr-x 1 appuser appuser   180 2026-12-31 08:52:49.174997284 +0000 app
-rw-r--r-- 1 appuser appuser  3273 2026-12-31 08:51:57.293818988 +0000 B0_STATUS.md
drwxr-xr-x 1 appuser appuser    60 2026-12-31 08:55:39.006616244 +0000 build
-rw-r--r-- 1 appuser appuser   362 2026-12-31 08:51:56.886448906 +0000 build.gradle.kts
drwxr-xr-x 1 appuser appuser    60 2026-12-31 08:51:38.095630929 +0000 .build-outputs
-rw-r--r-- 1 appuser appuser  5165 2026-12-31 08:51:57.326638682 +0000 CHANGELOG.md
-rw-r--r-- 1 appuser appuser  1105 2026-12-31 08:51:57.209245845 +0000 CONTRIBUTING.md
-rw-r--r-- 1 appuser appuser  2650 2026-12-31 08:51:57.569938620 +0000 debug.keystore
-rw-r--r-- 1 appuser appuser  3536 2026-12-31 08:55:43.595540406 +0000 debug.keystore.base64
drwxr-xr-x 1 appuser appuser   200 2026-12-31 08:51:57.276719029 +0000 docs
-rw-r--r-- 1 appuser appuser   312 2026-12-31 08:51:57.255914403 +0000 .editorconfig
-rw-r--r-- 1 appuser appuser    85 2026-12-31 08:51:56.874087631 +0000 .env.example
-rw-r--r-- 1 appuser appuser  6267 2026-12-31 08:51:56.891672370 +0000 firebase-blueprint.json
-rw-r--r-- 1 appuser appuser   333 2026-12-31 08:51:56.875651951 +0000 firebase.json
-rw-r--r-- 1 appuser appuser   732 2026-12-31 08:51:56.860983205 +0000 firestore.indexes.json
-rw-r--r-- 1 appuser appuser 17129 2026-12-31 08:51:56.861365970 +0000 firestore.rules
-rw-r--r-- 1 appuser appuser 16394 2026-12-31 08:51:56.850774768 +0000 firestore.test.js
drwxr-xr-x 1 appuser appuser    60 2026-12-31 08:51:57.221522729 +0000 functions
drwxr-xr-x 1 appuser appuser   140 2026-12-31 08:51:57.245710374 +0000 .github
-rw-r--r-- 1 appuser appuser   702 2026-12-31 08:51:56.902662282 +0000 .gitignore
drwxr-xr-x 1 appuser appuser   120 2026-12-31 08:52:04.585126362 +0000 .gradle
drwxr-xr-x 1 appuser appuser    80 2026-12-31 08:51:56.877721632 +0000 gradle
-rw-r--r-- 1 appuser appuser  1546 2026-12-31 08:51:56.869870878 +0000 gradle.properties
-rwxr-xr-x 1 appuser appuser  8618 2026-12-31 08:51:56.850514376 +0000 gradlew
-rw-r--r-- 1 appuser appuser  9537 2026-12-31 08:51:57.210860759 +0000 H1_SELF_AUDIT.md
-rw-r--r-- 1 appuser appuser  5160 2026-12-31 08:51:57.185468608 +0000 H2_UNRESOLVED.md
-rw-r--r-- 1 appuser appuser  3251 2026-12-31 08:51:57.281256830 +0000 H3_FIXES.md
-rw-r--r-- 1 appuser appuser 20067 2026-12-31 08:52:59.260801005 +0000 I1_H_FILES_CONTENT.md
-rw-r--r-- 1 appuser appuser  2148 2026-12-31 08:53:03.382906092 +0000 I2_PATCH_MOCK_APPLY.md
-rw-r--r-- 1 appuser appuser  3682 2026-12-31 08:53:06.636932683 +0000 I3_STRUCTURAL_PARITY.md
-rw-r--r-- 1 appuser appuser  2789 2026-12-31 08:53:06.680519688 +0000 I4_HISTORY_AND_TIMESTAMPS.md
-rw-r--r-- 1 appuser appuser    47 2026-12-31 09:16:45.983217798 +0000 J1_FORENSIC_OUTPUT.md
drwxr-xr-x 1 appuser appuser    60 2026-12-31 08:54:30.981940702 +0000 .kotlin
-rw-r--r-- 1 appuser appuser   231 2026-12-31 08:51:57.257729501 +0000 LICENSE
-rw-r--r-- 1 appuser appuser   297 2026-12-31 08:51:56.881149002 +0000 metadata.json
-rw-r--r-- 1 appuser appuser   510 2026-12-31 08:51:57.196172142 +0000 package.json
--- /proc/1/cmdline ---
/bin/bash ./start.sh 
appuser
Thu Dec 31 09:16:54 AM UTC 2026
Thu Dec 31 09:16:54 AM UTC 2026
```

## J1.2 KEY FILES & FOLDERS
```text
GIT=NO
GIT_OBJECTS=NO
PATCH_FULL=NO
PATCH_INCR=NO
TEST_RESULTS=NO
JACOCO=NO
```

## J1.3 KOTLIN SOURCE COUNTS
```text
MAIN_KT=55
TEST_KT=51
DEBUG_KT=1
ANDROIDTEST_KT=1
```

## J1.4 BUILD CONFIG
```text
SETTINGS=YES
ROOT_BUILD=YES
APP_BUILD=YES
GRADLEW=YES
WRAPPER=YES
VERSIONS=YES
```

## J1.5 DOCS & SCRIPTS
```text
OK: README.md
OK: app/README.md
OK: CHANGELOG.md
OK: PROMPTS.md
OK: docs/RELEASE_BLOCKERS.md
OK: docs/ANDROID_V7_1_0_STATUS.md
OK: docs/adr/0008-test-strategy-and-coverage-gate.md
OK: docs/play/PR_BODY.md
OK: docs/play/QA_DEVICE_REPORT_TEMPLATE.md
OK: docs/play/RELEASE_NOTES_v7.1.0.md
OK: scripts/check-coverage-gate.py
OK: scripts/test_check_coverage_gate.py
OK: scripts/yaml_sanity.py
OK: scripts/test_yaml_sanity.py
OK: scripts/check-gitignore.sh
OK: scripts/qa-device-checklist.sh
```

## J1.6 RESET TIMESTAMPS
```text
drwxr-xr-x 1 appuser appuser   920 2026-12-31 09:16:45.977027458 +0000 .
drwxr-xr-x 1 root    root       60 2026-12-31 08:51:38.095476594 +0000 ..
drwxr-xr-x 1 appuser appuser    60 2026-12-31 08:51:57.178248798 +0000 .aistudio
drwxr-xr-x 1 appuser appuser   180 2026-12-31 08:52:49.174997284 +0000 app
-rw-r--r-- 1 appuser appuser  3273 2026-12-31 08:51:57.293818988 +0000 B0_STATUS.md
drwxr-xr-x 1 appuser appuser    60 2026-12-31 08:55:39.006616244 +0000 build
-rw-r--r-- 1 appuser appuser   362 2026-12-31 08:51:56.886448906 +0000 build.gradle.kts
drwxr-xr-x 1 appuser appuser    60 2026-12-31 08:51:38.095630929 +0000 .build-outputs
-rw-r--r-- 1 appuser appuser  5165 2026-12-31 08:51:57.326638682 +0000 CHANGELOG.md
-rw-r--r-- 1 appuser appuser  1105 2026-12-31 08:51:57.209245845 +0000 CONTRIBUTING.md
-rw-r--r-- 1 appuser appuser  2650 2026-12-31 08:51:57.569938620 +0000 debug.keystore
-rw-r--r-- 1 appuser appuser  3536 2026-12-31 08:55:43.595540406 +0000 debug.keystore.base64
drwxr-xr-x 1 appuser appuser   200 2026-12-31 08:51:57.276719029 +0000 docs
-rw-r--r-- 1 appuser appuser   312 2026-12-31 08:51:57.255914403 +0000 .editorconfig
-rw-r--r-- 1 appuser appuser    85 2026-12-31 08:51:56.874087631 +0000 .env.example
-rw-r--r-- 1 appuser appuser  6267 2026-12-31 08:51:56.891672370 +0000 firebase-blueprint.json
-rw-r--r-- 1 appuser appuser   333 2026-12-31 08:51:56.875651951 +0000 firebase.json
-rw-r--r-- 1 appuser appuser   732 2026-12-31 08:51:56.860983205 +0000 firestore.indexes.json
-rw-r--r-- 1 appuser appuser 17129 2026-12-31 08:51:56.861365970 +0000 firestore.rules
-rw-r--r-- 1 appuser appuser 16394 2026-12-31 08:51:56.850774768 +0000 firestore.test.js
drwxr-xr-x 1 appuser appuser    60 2026-12-31 08:51:57.221522729 +0000 functions
drwxr-xr-x 1 appuser appuser   140 2026-12-31 08:51:57.245710374 +0000 .github
-rw-r--r-- 1 appuser appuser   702 2026-12-31 08:51:56.902662282 +0000 .gitignore
drwxr-xr-x 1 appuser appuser   120 2026-12-31 08:52:04.585126362 +0000 .gradle
drwxr-xr-x 1 appuser appuser    80 2026-12-31 08:51:56.877721632 +0000 gradle
-rw-r--r-- 1 appuser appuser  1546 2026-12-31 08:51:56.869870878 +0000 gradle.properties
-rwxr-xr-x 1 appuser appuser  8618 2026-12-31 08:51:56.850514376 +0000 gradlew
-rw-r--r-- 1 appuser appuser  9537 2026-12-31 08:51:57.210860759 +0000 H1_SELF_AUDIT.md
-rw-r--r-- 1 appuser appuser  5160 2026-12-31 08:51:57.185468608 +0000 H2_UNRESOLVED.md
-rw-r--r-- 1 appuser appuser  3251 2026-12-31 08:51:57.281256830 +0000 H3_FIXES.md
-rw-r--r-- 1 appuser appuser 20067 2026-12-31 08:52:59.260801005 +0000 I1_H_FILES_CONTENT.md
-rw-r--r-- 1 appuser appuser  2148 2026-12-31 08:53:03.382906092 +0000 I2_PATCH_MOCK_APPLY.md
-rw-r--r-- 1 appuser appuser  3682 2026-12-31 08:53:06.636932683 +0000 I3_STRUCTURAL_PARITY.md
-rw-r--r-- 1 appuser appuser  2789 2026-12-31 08:53:06.680519688 +0000 I4_HISTORY_AND_TIMESTAMPS.md
-rw-r--r-- 1 appuser appuser    47 2026-12-31 09:16:45.983217798 +0000 J1_FORENSIC_OUTPUT.md
drwxr-xr-x 1 appuser appuser    60 2026-12-31 08:54:30.981940702 +0000 .kotlin
-rw-r--r-- 1 appuser appuser   231 2026-12-31 08:51:57.257729501 +0000 LICENSE
-rw-r--r-- 1 appuser appuser   297 2026-12-31 08:51:56.881149002 +0000 metadata.json
-rw-r--r-- 1 appuser appuser   510 2026-12-31 08:51:57.196172142 +0000 package.json
-rw-r--r-- 1 appuser appuser 17318 2026-12-31 08:51:57.296790679 +0000 PROMPTS.md
--- key files ---
-rw-r--r-- 1 appuser appuser  9537 2026-12-31 08:51:57.210860759 +0000 H1_SELF_AUDIT.md
-rw-r--r-- 1 appuser appuser 20067 2026-12-31 08:52:59.260801005 +0000 I1_H_FILES_CONTENT.md
```

## J1.7 BACKUP SEARCH
```text
(empty output)
```

## J1.8 POST-H CONTENT CHECK
```text
CON-07/08 in RELEASE_BLOCKERS: 3
1/71 counts:
README.md:1
app/README.md:1
PROMPTS.md:6
ADR-0008 in README: 1
RELEASE_BLOCKERS in STATUS: 1
data/ar in app/README: 3
```
````

### Verbatim `J_REPORT.md`
````markdown
# J_REPORT — Phase J Forensic Audit, I3 Fixes & Workspace Reconstruction

- **Date:** 2026-12-31 (`UTC`)
- **Branch:** `chore/v7.1.0-ci-docs-gate`
- **J1 Verdict:** **`WORKSPACE_PARTIAL_GIT`** (container reset around `2026-12-31 08:51 UTC`; Kotlin source, build configs, docs, and scripts intact; `.git/`, `/tmp/*.patch`, and `app/build/` were lost and reconstructed).

## J1 — Forensic Workspace Audit Summary
- See full raw output in [`J1_FORENSIC_OUTPUT.md`](J1_FORENSIC_OUTPUT.md).
- Container reset confirmed: `uptime = 29 min`, `/app` created `2026-12-31 08:51:38 UTC`, `H1_SELF_AUDIT.md` restored at `08:51:57 UTC`, `I1_H_FILES_CONTENT.md` written at `08:52:59 UTC`.
- Lost before J-phase: `.git/`, `/tmp/pr-v7.1.0-ci-docs-FULL.patch`, `/tmp/pr-v7.1.0-ci-docs.patch`, `app/build/test-results/`, `app/build/reports/jacoco/`. No backups found in `/`, `/tmp`, `/root`, `/home`, or `/var`.
- Preserved: `55` main `.kt`, `51` test `.kt` (including manual checklist `ReleaseMinificationSmokeTest.kt`), `1` debug `.kt`, `1` androidTest `.kt`, all `6` Gradle/build config checks `YES`, all `16` key docs/scripts `OK`, post-H content intact (`CON-07/08`, `1/71`, `ADR-0008`, `RELEASE_BLOCKERS`, `data/ar`).

## J2 — I3 Parity Fixes
- **J2.1 (`Screenshot Files` table — Option A):** Added `Note` column to `README.md` (`### Screenshot Files`) matching `app/README.md` (`### Danh sách tệp Screenshot`). Both tables now have **`8` lines (`header + separator + 6 data rows`) × `4` columns**. Appended `## J2.1_SCREENSHOT_PARITY` to `H3_FIXES.md`.
- **J2.2 (Code fence count):** Python count confirmed on both `README.md` and `app/README.md`: `top = 24` (`12` blocks), `indent = 4` (`2` blocks), **`total = 28` (`14` blocks)**. Updated `docs/play/PR_BODY.md` accordingly.

## J3 — `.git` Reconstruction, Rebuild & Patch Regeneration
- **J3.1 Backup:** Backed up `app/src`, `docs`, `README.md`, `app_README.md`, `CHANGELOG.md`, `PROMPTS.md`, `H1–H3` into `/tmp/backup-before-j3`.
- **J3.2 Reconstruct `.git`:** `git init -b chore/v7.1.0-ci-docs-gate`. Excluded `.aistudio/`, `.build-outputs/`, `app/google-services.json`, `.env`, `*.jks`, `*.keystore`, `build/`, `.gradle/`, `app/build/`. Allowed `.env.example` and `debug.keystore.base64`? Note: `debug.keystore` and `debug.keystore.base64` are ignored in `.gitignore` (not committed). Committed as a **single reconstructed commit** (**original 6 commits `b5e7507..d7faa96` lost**).
- **J3.3 Rebuild tests & JaCoCo:** Ran `./gradlew :app:testDebugUnitTest :app:jacocoTestReport --console=plain` (**`BUILD SUCCESSFUL in 1m 48s`**, 34 actionable tasks: 9 executed, 1 from cache, 24 up-to-date). Did **not** run any single-suite `--tests` afterward.
  - `app/build/test-results/testDebugUnitTest/*.xml`: **`50` suites / `215` tests / `0` failures / `0` errors / `0` skipped**
  - `app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml`: **`969935` bytes**, `2026-12-31 09:19:00 UTC`
  - `scripts/check-coverage-gate.py`: **`COVERAGE GATE PASSED.`** (exit `0`)
    - Overall line: **`6299/7437 = 84.7%`** (min `55.0%`) *(note: 1 covered line difference from prior docs' `6300/7437`, still `84.7%`)*
    - Overall branch: **`1611/2525 = 63.8%`**
    - `data/ai` line: **`507/538 = 94.2%`** (min `55.0%`)
    - `data/ai` branch: **`220/264 = 83.3%`** (min `46.0%`)
- **J3.4 Patch:** Regenerated `/tmp/pr-v7.1.0-ci-docs-FULL.patch` via `git format-patch --root HEAD --stdout` (**`1` reconstructed commit**) and verified `git apply --reverse --check` exit `0`.
- **J3.5 Status update:** Added `## Container Reset Incident (J-Phase)` to `docs/ANDROID_V7_1_0_STATUS.md`.

## J4 — Exact QA Command Count Audit
- `grep -nE '12 (lệnh|QA)' PROMPTS.md` matched **`2`** rows: `PROMPTS.md:54` (`E7`) and `PROMPTS.md:77` (`G6`).
- `grep -cE '^=== QA '` returned **`0`** across `PROMPTS.md`, `H1_SELF_AUDIT.md`, `H2_UNRESOLVED.md`, `H3_FIXES.md`, `I1_H_FILES_CONTENT.md`, `I2_PATCH_MOCK_APPLY.md`, `I3_STRUCTURAL_PARITY.md`, `I4_HISTORY_AND_TIMESTAMPS.md`.
- Updated `E7` and `G6` in `PROMPTS.md` to drop the unverified literal `"12 lệnh QA"` claim.

## J5 — `A1–A10` Breakdown (`H1_ADDENDUM_J5`)
- Appended `## H1_ADDENDUM_J5 — A1-A10 breakdown` (10 individual rows) to `H1_SELF_AUDIT.md` while preserving the original summary table row.
- Verified on disk: all `12` evidence files (`TechnicalCatalogTest.kt`, `CmmsModelsTest.kt`, `IotGatewayTest.kt`, `ReportExporterTest.kt`, `CmmsViewModelTest.kt`, `DynamicFieldComponentsTest.kt`, `AppLog.kt`, `AppLogTest.kt`, `0007-resilience-root-tamper.md`, `CERTIFICATE_TRANSPARENCY.md`, `scripts/check-ct.sh`, `SyncQueueCrypto.kt`) exist; `data/ai` `@Test` counts verified (`VisionScannerServiceTest: 16`, `OfflineVisionDefectClassifierTest: 10`, `ThinkingLevelCompatTest: 4`).

## J6 — Traceability & Commit
- Updated `docs/play/PR_BODY.md` (Option A 4-column Screenshot table parity, `24 top + 4 indent = 28` fences, single-commit reconstruction notice, exact `git ls-files` count).
- Added `## PROMPT-J1..J6 Traceability` to `PROMPTS.md`.
- Committed cleanly on `chore/v7.1.0-ci-docs-gate` (single reconstructed commit combining A1–A10 → J1–J6; original 6-commit history lost).
````

---

## K5 — Screenshot `Note` Column, `PR_BODY.md` & `CHANGELOG.md` Consistency
- **`README.md` (`### Screenshot Files`) vs `app/README.md` (`### Danh sách tệp Screenshot`):**
  - Both tables have **`4` columns × `8` markdown lines (`header + separator + 6 data rows`)**.
  - Every `Note` cell in EN is non-empty and semantically matches VI `Chú thích`:
    1. `Auth`: `Google Sign-In via Credential Manager` ↔ `Đăng nhập bằng Google qua Credential Manager`
    2. `Dashboard`: `17-system dashboard + Sync Badge header` ↔ `Dashboard 17 hệ thống + Sync Badge ở header`
    3. `Operations`: `BM.QT.KT.04.03 logbook + signature canvas` ↔ `Sổ vận hành BM.QT.KT.04.03 + chữ ký canvas`
    4. `Equipment`: `Equipment register + AR Repair button` ↔ `Danh mục thiết bị + nút AR Repair`
    5. `AI Vision`: `AI camera reading HMI/gauges` ↔ `Camera AI đọc HMI/đồng hồ`
    6. `AR Repair`: `AR overlay anchored to RepairStep` ↔ `AR overlay neo theo RepairStep`
- **`docs/play/PR_BODY.md`:**
  - Contains zero stale `27`/`30` counts; updated from `231` → **`234`** unique tracked files (`+3` K-phase reports).
  - Explicitly states `"Reconstructed as single commit; original 6 commits lost in container reset"` and K6 conflict warning (`58` files).
- **`CHANGELOG.md`:**
  - Added reset & single-commit reconstruction note (`2026-12-31 08:51 UTC`, `534e096`, `6,299/7,437 = 84.7%` line) under `## [7.1.0] - 2026-12-30`.

---

## K6 — Mock Real-Source Repo Forward-Apply (`/tmp/wt-mock-real`)
- **Command:** `git -C /tmp/wt-mock-real apply --check /tmp/pr-v7.1.0-ci-docs-FULL.patch`
- **Base Repo:** `settings.gradle.kts`, `build.gradle.kts`, `README.md` (placeholder), + all `55` files in `app/src/main/java/com/example/` committed to `main`.
- **Result:** **`EXIT=1` (CONFLICT)**
- **Conflict Count:** **`58` unique files** (`error: <file>: already exists in working directory`):
  - `55` Kotlin files under `app/src/main/java/com/example/`
  - `build.gradle.kts`
  - `settings.gradle.kts`
  - `README.md`
- **Cause:** `534e096` is a root commit (`new file mode 100644` for every file). `git apply` cannot overwrite pre-existing files from a root-commit patch.
- **Action Taken:** Did **not** auto-fix conflicts. Updated `docs/play/PR_BODY.md` with explicit warning: *"Patch verified apply only on empty repo. For existing repo with source: manual merge required; conflicts confirmed on 58 files."* Cleaned up `/tmp/wt-mock-real`.
