# I4 — Git History, Typo Sweep & Artifact Timestamps Audit

- **Verified At:** 2026-12-31 (`Dec 31 08:52 UTC`)

## 1. I4 — `docs/ANDROID_V7_1_0_STATUS.md` Verification

| Sub-check | Result | Evidence |
|---|---|---|
| Current file on disk contains `CON-07` / `CON-08` | **YES** | `L18`, `L53` (`CON-07`), `L54` (`CON-08`) |
| Current file on disk references `RELEASE_BLOCKERS` | **YES** | `L21` |
| Current file on disk records `data/ar` as `1/71` | **YES** | `L49`: `` `1.4% (1/71)` / `0.0% (0/51)` `` |
| Content at commit `66d493a` (`git show 66d493a:...`) | **UNKNOWN / BLOCKED** | `.git/` is absent in this container snapshot (`fatal: not a git repository`) |
| Diff `66d493a..HEAD` | **UNKNOWN / BLOCKED** | `.git/` absent |
| Confirm `36ad0af` does NOT contain `STATUS.md` | **UNKNOWN / BLOCKED** | `.git/` absent |

## 2. I5 — Typo `"277"`, `"12 lệnh QA"`, `^=== QA `, and `PR_BODY` `27`/`30` Audit

| Check | Exact Output / Matches | Verdict |
|---|---|---|
| `grep -rnE '\b277\b'` (`PROMPTS.md`, `H1–H3`, `docs/`, `README.md`, `app/README.md`, `CHANGELOG.md`) | `4` **historical meta-references only** (`PROMPTS.md:75`, `PROMPTS.md:84`, `H1_SELF_AUDIT.md:88`, `H2_UNRESOLVED.md:23`) — all describe fixing/disclosing the old `277`→`27` typo | CLEAN (0 active typos) |
| `"12 lệnh QA"` / `"12 QA"` | `PROMPTS.md:54` (`E7`: `12 lệnh QA` / `12 QA checks`), `PROMPTS.md:77` (`G6`: `12 lệnh QA` / `12 QA checks`), `H1_SELF_AUDIT.md:50` (`"12 QA checks"`), `H2_UNRESOLVED.md:25` (`"12 lệnh QA cuối"`) | `2` rows in `PROMPTS.md` (`E7`, `G6`) |
| `^=== QA ` in `H1–H3` | `NO_MATCH_HDR_QA` (`0` matches) | `0` raw QA transcript headers pasted in `H1–H3` |
| `27`/`30` unique files note in `docs/play/PR_BODY.md` | `NO_27_OR_30_IN_PR_BODY` (`0` matches for `27`, `30`, or `unique`) | **MISSING** in `PR_BODY.md` (mentioned only in `PROMPTS.md:85` and `H3_FIXES.md:38` as `30` unique files) |

## 3. I6 — Exact Timestamps of `test-results/*.xml` & `jacocoTestReport.xml`

| Artifact Path | Exists on Disk? | Result |
|---|---|---|
| `app/build/test-results/testDebugUnitTest/*.xml` | **NO** | `ls: cannot access 'app/build/test-results/': No such file or directory` |
| `app/build/reports/jacoco/jacocoTestReport/jacocoTestReport.xml` | **NO** | `ls: cannot access 'app/build/reports/': No such file or directory` |

- `app/build/` is **absent** in this container snapshot, so the historical H3 claim (`jacocoTestReport.xml` regenerated at `Dec 31 04:35`, newer than `test-results/*.xml`) **cannot be verified** via `ls --time-style=full-iso`.
- Running `:app:jacocoTestReport` now would generate brand-new `Dec 31 08:52+` files and would **not** prove the historical H3 timestamps; therefore it was intentionally not run to overwrite/obscure the audit state.
