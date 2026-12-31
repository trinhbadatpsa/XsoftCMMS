# K1 — Patch Size Forensic Audit (`/tmp/pr-v7.1.0-ci-docs-FULL.patch`)

- **Audited Artifact:** `/tmp/pr-v7.1.0-ci-docs-FULL.patch` at commit `534e096` (`chore/v7.1.0-ci-docs-gate`)
- **Total Size:** **`8,218,200` bytes (~7.84 MiB / 8.2 MB)**
- **Total `diff --git` blocks:** **`231`**
- **Breakdown:**
  - `23` binary files: **`6,672,693` bytes (`81.2%`)**
  - `208` text files: **`1,516,049` bytes (`18.4%`)**
  - Commit/stat header: **`29,458` bytes (`0.4%`)**
  - Sum check: `6,672,693 + 1,516,049 + 29,458 = 8,218,200` bytes (exact match)

## 1. Top 20 Largest Entries in Patch

| Size (bytes) | File | Type |
|---:|---|---|
| `1,065,602` | `app/src/main/res/drawable/img_control_room_hero.jpg` | binary |
| `983,601` | `app/src/main/res/drawable/img_ai_gauge_scan.jpg` | binary |
| `778,753` | `docs/screenshots/ar-repair.jpg` | binary |
| `747,176` | `docs/screenshots/equipment.jpg` | binary |
| `602,724` | `docs/screenshots/dashboard.jpg` | binary |
| `559,524` | `docs/screenshots/ai-vision.jpg` | binary |
| `558,180` | `app/src/main/res/drawable/ic_cmms_emblem.jpg` | binary |
| `543,049` | `docs/screenshots/operations.jpg` | binary |
| `377,924` | `docs/screenshots/auth.jpg` | binary |
| `73,391` | `app/README.md` | text |
| `67,679` | `README.md` | text |
| `58,806` | `app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png` | binary |
| `58,171` | `app/src/main/res/mipmap-xxxhdpi/ic_launcher.png` | binary |
| `53,972` | `gradle/wrapper/gradle-wrapper.jar` | binary |
| `44,875` | `public/assets/aistudio/Paste_December_29__2026_-_12_09PM_6e066072` | text |
| `38,823` | `app/src/main/res/mipmap-xxhdpi/ic_launcher_round.png` | binary |
| `38,720` | `app/src/main/res/font/jetbrains_mono.ttf` | binary |
| `37,558` | `app/src/main/res/mipmap-xxhdpi/ic_launcher.png` | binary |
| `37,159` | `app/src/main/res/font/be_vietnam_pro.ttf` | binary |
| `34,058` | `public/assets/aistudio/Paste_December_29__2026_-_11_55AM_fa45cc09` | text |

## 2. All 23 Binary Files (`GIT binary patch` = `23`)
1. `app/src/main/res/drawable/img_control_room_hero.jpg` (`1,065,602`)
2. `app/src/main/res/drawable/img_ai_gauge_scan.jpg` (`983,601`)
3. `docs/screenshots/ar-repair.jpg` (`778,753`)
4. `docs/screenshots/equipment.jpg` (`747,176`)
5. `docs/screenshots/dashboard.jpg` (`602,724`)
6. `docs/screenshots/ai-vision.jpg` (`559,524`)
7. `app/src/main/res/drawable/ic_cmms_emblem.jpg` (`558,180`)
8. `docs/screenshots/operations.jpg` (`543,049`)
9. `docs/screenshots/auth.jpg` (`377,924`)
10. `app/src/main/res/mipmap-xxxhdpi/ic_launcher_round.png` (`58,806`)
11. `app/src/main/res/mipmap-xxxhdpi/ic_launcher.png` (`58,171`)
12. `gradle/wrapper/gradle-wrapper.jar` (`53,972`)
13. `app/src/main/res/mipmap-xxhdpi/ic_launcher_round.png` (`38,823`)
14. `app/src/main/res/font/jetbrains_mono.ttf` (`38,720`)
15. `app/src/main/res/mipmap-xxhdpi/ic_launcher.png` (`37,558`)
16. `app/src/main/res/font/be_vietnam_pro.ttf` (`37,159`)
17. `app/src/main/res/mipmap-xhdpi/ic_launcher_round.png` (`24,019`)
18. `app/src/main/res/font/space_grotesk.ttf` (`23,479`)
19. `app/src/main/res/mipmap-xhdpi/ic_launcher.png` (`22,918`)
20. `app/src/main/res/mipmap-hdpi/ic_launcher_round.png` (`18,074`)
21. `app/src/main/res/mipmap-hdpi/ic_launcher.png` (`17,258`)
22. `app/src/main/res/mipmap-mdpi/ic_launcher_round.png` (`13,878`)
23. `app/src/main/res/mipmap-mdpi/ic_launcher.png` (`13,325`)

## 3. Screenshots & Artifact/Secret Checks
- `docs/screenshots/*.jpg`: **`6/6` present** (`ai-vision.jpg`, `ar-repair.jpg`, `auth.jpg`, `dashboard.jpg`, `equipment.jpg`, `operations.jpg`).
- Build artifacts (`build/`, `.gradle/`, `app/build/`, `.aistudio/`): **`EMPTY`** (`0` hits).
- Secrets/binaries (`.apk`, `.aab`, `.jks`, `.keystore`, `.env`): **`EMPTY`** (`0` hits).

## 4. Conclusion
- **`8.2 MB` IS REASONABLE (NOT abnormal).** Unlike the old `27–30`-file docs-only patch (`~334 KB`), `534e096` reconstructs the full repository including `3` drawable JPGs (`2.61 MB`), `6` mockup screenshot JPGs (`3.61 MB`), `10` launcher PNGs (`0.30 MB`), `3` bundled TTF fonts (`0.10 MB`), and `gradle-wrapper.jar` (`0.05 MB`), plus `208` text files (`1.52 MB`). Zero unexpected binaries or build artifacts are present.
