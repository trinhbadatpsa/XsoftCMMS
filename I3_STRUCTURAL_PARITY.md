# I3 — Structural Parity Audit (`README.md` EN vs `app/README.md` VI)

- **Verified At:** 2026-12-31 (`Dec 31 08:52 UTC`)
- **Files Checked:** `README.md` (EN), `app/README.md` (VI), `app/src/test/**/*.kt`, `.github/workflows/android.yml`, `docs/RELEASE_BLOCKERS.md`

## 1. Exact Comparison Across All 6 Claimed Structural Areas

| # | Area | `README.md` (EN) | `app/README.md` (VI) | Equal? | Notes |
|---|---|---|---|---|---|
| 1 | `COVERAGE_ROWS` | `27` rows (L412) | `27` rows (L425) | **YES** | Exact match |
| 2 | `TEST_BREAKDOWN_ROWS` | `50` rows, sum = `215` (L352) | `50` rows, sum = `215` (L365) | **YES** (EN↔VI) / **50 vs 51 on disk** | Disk has **`51`** `.kt` files under `app/src/test`! The 51st file is `ReleaseMinificationSmokeTest.kt` (`object ReleaseMinificationSmokeTest`, manual R8 KDoc checklist — **not** an automated JUnit test class). `CHANGELOG.md:22,27` accurately says `51 unit test` Kotlin files and `215 tests across 50 suites`. Both READMEs mention `ReleaseMinificationSmokeTest.kt` in the file tree (`README.md:317`, `app/README.md:330`) and R8 rollout section (`README.md:484`, `app/README.md:499`). |
| 3 | `CI_JOBS` | `6` (`debug-apk`, `dependency-scan`, `firestore-rules`, `npm-audit`, `sast`, `unit-tests`) | `6` (`debug-apk`, `dependency-scan`, `firestore-rules`, `npm-audit`, `sast`, `unit-tests`) | **YES** | Matches all 6 jobs in `.github/workflows/android.yml` |
| 4 | `BUILD_STEPS` | `['1','2','3','4','5','6','7']` | `['1','2','3','4','5','6','7']` | **YES** | Exact match |
| 5 | `ADRS_MENTIONED` | `ADR-0001..ADR-0008` | `ADR-0001..ADR-0008` | **YES** | Exact match |
| 6 | `KNOWN_LIMITATIONS_TOP_BULLETS` | `12` (`## Known Limitations`) | `12` (`## Hạn chế đã biết (Known Limitations)`) | **YES** | Exact match |

## 2. Additional Parity Checks & Minor Discrepancies Found

| Metric | `README.md` (EN) | `app/README.md` (VI) | Status / Finding |
|---|---|---|---|
| `%` tokens (`[0-9]+\.[0-9]%`) | identical set | identical set | `PCT_DIFF=EMPTY` |
| `docs/*` links | identical set | identical set | `DOCS_LINKS_DIFF=EMPTY` |
| Headings (raw `^#`) | `101` | `102` | `WAIVED (parity)` — extra VI wrapper heading at `app/README.md:168` (`## 2. Kiến trúc, Điểm nhấn & Cấu trúc Thư mục (v7.1.0)`) |
| Headings (outside fences) | `92` | `93` | Same `+1` waived wrapper heading |
| Code fences (`^``` `) | `24` lines (`12` blocks) | `24` lines (`12` blocks) | Equal; **caveat:** `strip().startswith("```")` counts **`28` lines (`14` blocks)** on both sides due to 2 indented `  ```bash` blocks (`README.md:125-131,151-153` and `app/README.md:108-114,134-136`) |
| Tables count | `13` | `13` | Equal count; **discrepancy found:** `Screenshot Files` table (`README.md:33`) has **3 columns** (`File | Screen | Status`), while `app/README.md:34` has **4 columns** (`Tệp | Màn hình | Chú thích | Trạng thái`). Both have `6` rows. |

## 3. Direct Answer to Question 3
- **Is the structural parity claim `"6 khu vực EQUAL"` accurate?** **YES** for the 6 specific named areas (`COVERAGE_ROWS 27=27`, `TEST_BREAKDOWN_ROWS 50/215=50/215`, `CI_JOBS 6=6`, `BUILD_STEPS 1..7=1..7`, `ADRS 0001..0008=0001..0008`, `KNOWN_LIMITATIONS 12=12`), **with 3 clarifying caveats:**
  1. Disk has **`51`** `.kt` files under `app/src/test`, because `ReleaseMinificationSmokeTest.kt` is a manual R8 checklist object (`0` automated tests), not a 51st suite.
  2. `Screenshot Files` table has `3` columns in EN vs `4` columns in VI (not part of the 6 named areas).
  3. Indented code fences give `28` fence lines (`14` blocks) each instead of the unindented count `24` (`12` blocks) cited in `PR_BODY.md` / `RELEASE_BLOCKERS.md`.
