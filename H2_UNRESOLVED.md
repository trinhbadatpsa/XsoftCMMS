# H2 — Điều chưa làm được (Unresolved Items)

- **Date:** 2026-12-31 (UTC; local container clock `2026-12-30T20:33:14-08:00`)
- **Branch:** `chore/v7.1.0-ci-docs-gate`
- **Audited HEAD:** `51477bd`

## Nhóm A — Container / Technical Limits (Waived)
- **`CON-07` (Local Semgrep SAST):** `semgrep` binary and `pip` are not installed in this cloud build container. Waiver documented in [`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md) (`line 76`) and [`docs/ANDROID_V7_1_0_STATUS.md`](docs/ANDROID_V7_1_0_STATUS.md) (`line 53`). Owner: **Security / CI Owner (DevOps)**. Fallback: CI `sast` job (`continue-on-error: true`, SARIF upload) on push/PR.
- **`CON-08` (Local PyYAML validation):** `pip`, `ensurepip`, `sudo`, and `apt-get` are absent in this container. Waiver documented in [`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md) (`line 77`) and [`docs/ANDROID_V7_1_0_STATUS.md`](docs/ANDROID_V7_1_0_STATUS.md) (`line 54`). Owner: **Release / CI Owner (DevOps)**. Fallback: `scripts/yaml_sanity.py` (`0` errors) + `scripts/test_yaml_sanity.py` (`4/4`) + `npx -y yaml-lint` (`✔`).
- **Heading Parity `101/102` (`README.md` vs `app/README.md`):** Extra Vietnamese wrapper heading at `app/README.md:168` (`## 2. Kiến trúc, Điểm nhấn & Cấu trúc Thư mục (v7.1.0)`). Waiver documented in [`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md) (`line 83`, `WAIVED (parity)`). Owner: **Docs Owner**.
- **`data/ar` Low Coverage (`1.4%` line `1/71`, `0.0%` branch `0/51`):** ARCore sessions cannot execute inside Robolectric without an emulator or physical device. Waiver documented in [`docs/ANDROID_V7_1_0_STATUS.md`](docs/ANDROID_V7_1_0_STATUS.md) (`line 49`). Owner: **Android Lead** (`DEV-10`).
- **19 Hard Release Blockers (`DEV-01..10`, `CON-01..06`, `DOM-01..03`):** Open and uncloseable inside the cloud container (physical Android devices, R8/minify QA, Baseline Profile, live screenshots, 24h soak, Firebase Console deploy/OAuth/Play Integrity, upload keystore, public Privacy Policy/App Links domain). Tracked in [`docs/RELEASE_BLOCKERS.md`](docs/RELEASE_BLOCKERS.md).

## Nhóm B — Chưa verify đủ (Real Verification Gaps)
1. **Patch forward-apply on a pre-existing source repo (`main`):** Not verified because `git remote -v` is empty and `b5e7507` is the root commit of a fresh local `git init` repo containing only `27` tracked docs/scripts/test files. *How to verify:* once pushed to a real remote, run `git worktree add /tmp/wt origin/main && git -C /tmp/wt apply --check /tmp/pr-v7.1.0-ci-docs-FULL.patch`.
2. **Human linguistic review of `app/README.md` (VI) prose:** Structural parity is now verified (`27` coverage rows, `50` test breakdown rows, `6` CI jobs, `7` build steps, `8` ADRs, `12` Known Limitations bullets — all `EQUAL=True`), but natural-language translation nuance has not been reviewed by a human editor. *How to verify:* assign a Vietnamese reviewer during PR review.
3. **`jacocoTestReport.xml` timestamp freshness:** `jacocoTestReport.xml` mtime (`Dec 31 03:08`) is older than restored `test-results/*.xml` mtime (`Dec 31 04:28`) because `:app:testDebugUnitTest` restored `FROM-CACHE` while `:app:jacocoTestReport` was `UP-TO-DATE`. *How to fix (optional in H3):* delete nothing or touch/re-run only when source changes; note honestly in H3 if kept cached vs regenerated.

## Nhóm C — Đã báo cáo sai / gây hiểu nhầm (Admitted Straightforwardly)
1. **Misstated `36ad0af` file list in E7 vs F2:** In E7, `docs/ANDROID_V7_1_0_STATUS.md` was implied alongside `36ad0af` edits, when `git show --stat 36ad0af` actually contains `docs/play/PR_BODY.md` (`STATUS.md` was committed earlier in `b5e7507` and `66d493a`).
2. **Confusing wording in G2/G4/G5 vs `51477bd` commit diff:** `51477bd` modified **2 files** (`PROMPTS.md` and `docs/play/PR_BODY.md`), NOT `STATUS.md` (which only required read-only verification in G1). Saying "G1–G6 updates" without spelling out immediately that `STATUS.md` had zero edits looked contradictory.
3. **Hardcoded patch size drift (`~289K` → `294K` → `~299K` → actual `302K`):** Repeatedly writing estimated patch sizes inside `PR_BODY.md` before committing caused self-referential drift (`PR_BODY.md:16` still reads `~299K` while `ls -la` reports **`308853` bytes = `302K`**).
4. **Typo `277` files in `PROMPTS.md` (`F1` row) before G4:** Concatenated terminal output without a newline (`27` + `7`) was mistakenly transcribed as `277` files in commit `5fe227c` (fixed to `27` in `51477bd`).
5. **Single-suite `--tests "*AdminRbacPolicyTest"` overwrote `test-results/`:** Running `--tests` in E7/F7 wiped the other `49` XML files on disk (leaving only `1` XML until G3 restored all `50` XMLs from Gradle cache).
6. **"12 lệnh QA cuối" in G6 counted an XML read as test execution:** Item #7 read the existing `AdminRbacPolicyTest.xml` header rather than freshly executing Gradle `--tests`, to avoid wiping the `50` XML files again — should have been labeled as "XML check" instead of implying a fresh command run.

SIGN-OFF: Release Engineering Agent | 2026-12-31T04:34Z | H2_COMPLETE (all waivers, gaps, and past errors disclosed)
