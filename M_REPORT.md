# M_REPORT — Phase M Verification & Corrections

- **Date:** 2026-12-31 (`UTC`)
- **Branch:** `chore/v7.1.0-ci-docs-gate`
- **Base before M:** `a5ed204` (`534e096` → `7c0b113` → `a5ed204`)

## Summary of M1–M7 Results

| Step | Finding / Decision | Action Taken |
|---|---|---|
| **M1** | `debug.keystore.base64` (`3536B`) exists on disk but is **NOT tracked** (`git ls-files` empty), explicitly ignored at **`.gitignore:12:debug.keystore.base64`**. | **Option A (docs corrected):** Updated `README.md` (`L110, L125, L532–535`), `app/README.md` (`L93, L108, L549–552`), and logged correction in `CHANGELOG.md:8`. |
| **M2** | Prior `~16.6 pd` underestimated `DEV-01` (`1d`) and `DOM-01` (`4h`) and rounded `DEV` sum (`14.375` → `13.5`). Exact revised effort (`1 pd = 8h`): **`DEV = 15.375 pd`**, **`CON = 2.125 pd`**, **`DOM = 1.500 pd`** → **`19.0 pd` total** (`DEV-01` bumped to `2d`, `DOM-01` bumped to `1d` incl. legal review; `DEV-07` `5d`, `DEV-10` `2d`, `DEV-03` `2d`, `DEV-05` `2d`, `CON-01` `1d`). | Updated `COMMERCIAL_READINESS.md`, `COMMERCIAL_DECISION.md` (Phần C + Next Actions #2/#8), and `GAP_ANALYSIS.md`. Path timelines verified: Fast `2–3w` (`~6.0 pd`), Thorough `4–6w` (`~19.0 pd`), Staged `7–8w` (`~19.0 pd`, Recommended). |
| **M3** | `COMMERCIAL_READINESS.md` verified **6/6 sections** above all minimums: Play Store **`17` rows** (`>=12`), Firebase Console **`9` steps** (`1..6, 6b, 7, 8`), Legal **`8` rows** (`>=6`), Blockers **`19` hard + `2` waivers**, Tech Debt **`8` rows** (`>=6`), Paths **`3`**. | Updated Path 1/2/3 effort figures to `~6.0 pd` / `~19.0 pd`. |
| **M4** | `COMMERCIAL_DECISION.md` verified **5/5 sections**, `12` Next Actions all with deadlines (`Week 1..Week 6`), K6 conflict (`60` error lines, `58` files), `MERGE_NOW_SHIP_LATER`. | Added explicit `6`-commit-loss rollback limitation under Phần C. |
| **M5** | `PR_BODY.md` already said `24 top-level + 4 indented = 28`, while `README.md` and `app/README.md` checklist lines still said `code fences (24)`. | Synced both `README.md` and `app/README.md` to `code fences (24 top-level + 4 indented = 28)`. |
| **M6** | Zero live `6300` references remained; `6300` appears only in historical notes (`PROMPTS.md:104`, `GAP_ANALYSIS.md:96`). `CHANGELOG.md` used `6,299/7,437`. | Normalized `CHANGELOG.md:8` to `6299/7437`. |
| **M7** | `public/assets/aistudio/` has `4` tracked non-secret text files (`~120 KB`). Root `.aistudio/` is untracked (`?? .aistudio/`). | **Option C (`defer`):** Recorded explicit note in `GAP_ANALYSIS.md` — kept untouched pending owner decision (retain vs remove before `main`). |

## Honest Note on Effort vs Prior `~40%` Estimate
- Revised total effort **`19.0 pd`** (up `+2.4 pd` from `16.6 pd`) breaks down as:
  - **`BLOCKED_DEVICE` (`DEV-01..10`):** `15.375 pd` (`80.9%` of remaining effort ≈ **`~32.4%`** of total project)
  - **`BLOCKED_CONSOLE` (`CON-01..06`):** `2.125 pd` (`11.2%` of remaining effort ≈ **`~4.5%`** of total project)
  - **`BLOCKED_DOMAIN` (`DOM-01..03`):** `1.500 pd` (`7.9%` of remaining effort ≈ **`~3.1%`** of total project)
