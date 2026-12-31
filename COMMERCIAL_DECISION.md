# L5 — Commercial Decision & Go/No-Go Report (`COMMERCIAL_DECISION.md`)

- **Date:** 2026-12-31 (`UTC`)
- **Project:** Xsoft CMMS Android v7.1.0 (`com.aistudio.xsoftcmms.q7v2nm`)
- **Branch:** `chore/v7.1.0-ci-docs-gate` (`534e096` → `7c0b113`, reconstructed history)

---

## Phần A — Go / No-Go Matrix

| Dimension | Status | Ready? | Notes |
|---|---|---|---|
| Code completeness | `55` main + `51` test + `1` debug + `1` androidTest | **YES** | All features listed in `README.md` are implemented |
| Test coverage | `84.7%` L (`6,299/7,437`) / `63.8%` B; `215/215` pass (`50` suites) | **YES** | `data/ai` `94.2%` L / `83.3%` B; `core/rbac` `100.0%` L; `firestore.test.js` `11/11` |
| Security (MASVS L1) | Static/code controls done; device/Console items open | **PARTIAL** | `DEV-01/02/06`, `CON-01`, `DOM-03` still OPEN |
| Play Store compliance | In-app deletion + consent done; Privacy Policy/Data Safety not live | **PARTIAL** | `DOM-01`, `DOM-02`, Play Console forms OPEN |
| Device QA | Not executed on physical Android hardware | **NO** | `DEV-04`, `DEV-05`, `DEV-07`, `DEV-08`, `DEV-09`, `DEV-10` OPEN |
| R8 / Minify | `isMinifyEnabled = false` | **NO** | `DEV-01` OPEN |
| Firebase Console | Rules/indexes/OAuth/SHA/Play Integrity not verified on prod | **NO** | `CON-01..06` OPEN |
| Documentation | EN/VI README parity + `8` ADRs + `PROMPTS.md` + `CHANGELOG.md` | **YES** | `101/102` headings waived; `24 top + 4 indent = 28` fences |
| CI & Gates | Blocking `unit-tests`, coverage gate (`55.0%` L), `firestore-rules`, SARIF | **YES** | Local `CON-07`/`CON-08` waived (CI covers push/PR) |
| Legal | Proprietary `LICENSE` done; Privacy Policy & retention URL missing | **PARTIAL** | `DOM-01`, `DOM-02`, ToS pending |

---

## Phần B — Merge Readiness (`chore/v7.1.0-ci-docs-gate` → `main`)

- **Can this branch be merged into `main`?** **YES — with mandatory squash merge / manual import (do NOT `git apply` directly onto an existing repo).**
- **Why YES:** Production Kotlin code, tests (`215/215`), JaCoCo (`84.7%` L), Firestore rules (`11/11`), CI workflow, ADRs (`0001–0008`), docs, and security hygiene (`0` secrets, `0` forbidden files) are complete and verified.
- **How to merge safely (K6 risk mitigation):**
  - Because `534e096` is a root commit after the container reset, **K6 confirmed `git apply --check` exits `1` (`60` error lines; `58` `already exists in working directory` files + `2` `README.md` hunk errors)** on a mock repo with pre-existing source.
  - Therefore, use **squash merge** (or file-by-file diff import excluding optional `public/assets/aistudio/` prompt files `~120 KB`) rather than `git apply`.
  - Accept that the **original 6-commit history (`b5e7507..d7faa96`) is lost**.

---

## Phần C — Ship Readiness (Google Play Store Production)

- **Can we ship to Play Store Production right now?** **NO.**
- **Why NO:** All **`19` hard release blockers** remain OPEN (`DEV-01..10`, `CON-01..06`, `DOM-01..03`). Shipping without `CON-02` (upload keystore), `CON-03/04` (SHA/OAuth), `CON-05/06` (prod Firestore/rules/env), `DOM-01/02` (Privacy Policy/retention), and `DEV-08/10` (signed build + hardware smoke test) is technically blocked or violates Play Store policy. Also note history risk: **original `6` commits (`b5e7507..d7faa96`) were lost** in the container reset, so rollback can only revert the whole reconstructed merge commit rather than individual phases.
- **Estimated Effort to Full Production Readiness (person-days, `1 pd = 8h`, revised in M2):**
  - **`BLOCKED_DEVICE` (`DEV-01..10`):** **`~15.4` person-days** (`DEV-07` `5d`, `DEV-01` `2d`, `DEV-03` `2d`, `DEV-05` `2d`, `DEV-10` `2d`, `DEV-06` `1d`, `DEV-02` `2h`, `DEV-04` `3h`, `DEV-08` `3h`, `DEV-09` `3h` = `15.375 pd`)
  - **`BLOCKED_CONSOLE` (`CON-01..06`):** **`~2.1` person-days** (`CON-01` `1d`, `CON-02` `2h`, `CON-03` `1h`, `CON-04` `2h`, `CON-05` `2h`, `CON-06` `2h` = `2.125 pd`)
  - **`BLOCKED_DOMAIN` (`DOM-01..03`):** **`~1.5` person-days** (`DOM-01` `1d` incl. legal review, `DOM-02` `2h`, `DOM-03` `2h` = `1.500 pd`)
  - **Total Estimated Effort:** **`19.0` person-days** (`~7–8` weeks calendar under Staged Ship, or `~4–6` weeks with parallel owners).

---

## Phần D — Final Recommendation

### Decision: **`MERGE_NOW_SHIP_LATER`**
- **Rationale:** Code, automated tests (`215/215`, `84.7%` L), CI gates, and docs are production-grade and zero secrets exist, so locking them into `main` via squash merge avoids losing more work after the container reset. However, production release **must wait** until all P0 blockers (Internal Testing) and P1/P2 blockers (Closed/Open/Production) are closed with real hardware and Console evidence.
- **Conditions Required:**
  - *Owner decision:* Accept single/reconstructed history (squash merge), decide whether to remove `public/assets/aistudio/` (`~120 KB`), and approve **Path 3 (Staged Ship)**.
  - *Technical conditions:* Complete `CON-01..06`, `DEV-01..10` (logcat, R8, `SyncQueueCrypto`, 4-device QA matrix, 24h soak, Baseline Profile).
  - *Legal conditions:* Publish Privacy Policy (`DOM-01`), data retention statement (`DOM-02`), confirm CCPA "Do Not Sell", export compliance, and Terms of Service.
- **Target Timeline:**
  - **Week 1–2:** Squash merge + close P0 (`CON-02..06`, `DOM-01..02`, `DEV-08`, `DEV-10`) → **Internal Testing**.
  - **Week 3–4:** Close P1 (`DEV-01`, `DEV-02`, `DEV-04`, `DEV-06`, `DEV-07`, `CON-01`) → **Closed Testing**.
  - **Week 5–6:** Close P2 (`DEV-03`, `DEV-05`, `DEV-09`) → **Open Testing**.
  - **Week 7–8:** Play Vitals green → **Staged Production (`10% → 50% → 100%`)**.

---

## Phần E — Prioritized Next Actions

| # | Action | Owner | Effort | Blocker | Target |
|---:|---|---|---|---|---|
| 1 | Approve squash merge (optionally drop `public/assets/aistudio/`) | Owner | `1h` | — | Week 1 |
| 2 | Publish Privacy Policy (`https://<domain>/privacy`, incl. legal review) & retention statement | Product / Legal | `1.25d` | `DOM-01`, `DOM-02` | Week 1 |
| 3 | Generate production upload `.jks`, offline backup & CI secrets | Release Engineer | `2h` | `CON-02` | Week 1 |
| 4 | Align prod Firebase `.env` / `google-services.json`, register SHA-1/256, publish OAuth, deploy rules/indexes | Firebase Owner | `7h` | `CON-03`, `CON-04`, `CON-05`, `CON-06` | Week 1 |
| 5 | Android Studio Gradle Sync + signed `assembleDebug`/`assembleRelease` | Android Lead | `3h` | `DEV-08` | Week 1 |
| 6 | Interactive hardware smoke test (Auth, Ops, Equip, AI Vision, AR, Sync) | QA Lead | `2d` | `DEV-10` | Week 2 |
| 7 | Capture `6` live API 34 screenshots for Play listing | QA Lead | `3h` | `DEV-04` | Week 3 |
| 8 | R8 minify verification (`isMinifyEnabled = true`) & Release Logcat audit | Android Lead / QA | `2.25d` | `DEV-01`, `DEV-02` | Week 3 |
| 9 | `SyncQueueCrypto` OEM keystore QA & Play Integrity cutover | Security / Firebase | `2d` | `DEV-06`, `CON-01` | Week 4 |
| 10 | Release QA Test Matrix (`4×4×2×2`) | QA Lead | `5d` | `DEV-07` | Week 4 |
| 11 | 24h soak test + localization/backup exclusion check | QA Lead | `2.4d` | `DEV-05`, `DEV-09` | Week 5 |
| 12 | Macrobenchmark + real `:baselineprofile` rules (+ optional `assetlinks.json`) | Performance / Web | `2.25d` | `DEV-03`, `DOM-03` | Week 6 |
