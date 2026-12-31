# K2 — Tracked Files Audit (`231` files at `534e096`)

- **Baseline Commit Audited:** `534e096` (`chore/v7.1.0-ci-docs-gate`)
- **Total Tracked Files:** **`231`** (`/tmp/files-231.txt`) — becomes **`234`** after adding `K1_PATCH_FORENSIC.md`, `K2_FILES_AUDIT.md`, and `K3-K6_CONSISTENCY.md`.
- **Why `231` instead of old `27–30`:** Prior branch (`b5e7507..d7faa96`) tracked only docs/scripts/tests on an empty `git init` repo. Commit `534e096` reconstructed the **entire repository** (`app/src`, `docs`, `scripts`, `gradle`, `web`, `functions`, `shared`, root configs).

## 1. Directory Breakdown (`git ls-files | cut -d/ -f1-2 | sort | uniq -c | sort -rn`)
```text
    140 app/src
      8 docs/adr
      6 docs/screenshots
      4 web/public
      4 public/assets
      3 .github/ISSUE_TEMPLATE
      3 docs/play
      2 gradle/wrapper
      2 docs/security
      2 docs/performance
      1 web/workflow-data.mjs
      1 web/tests
      1 web/server.mjs
      1 web/rbac-policy.mjs
      1 shared/rbac-matrix.json
      1 settings.gradle.kts
      1 scripts/yaml_sanity.py
      1 scripts/verify-gate.sh
      1 scripts/test_yaml_sanity.py
      1 scripts/test_check_coverage_gate.py
      1 scripts/set-admin-claim.mjs
      1 scripts/qa-device-checklist.sh
      1 scripts/check-licenses.sh
      1 scripts/check-gitignore.sh
      1 scripts/check-ct.sh
      1 scripts/check-coverage-gate.py
      1 README.md
      1 PROMPTS.md
      1 package.json
      1 metadata.json
      1 LICENSE
      1 J_REPORT.md
      1 J1_FORENSIC_OUTPUT.md
      1 I4_HISTORY_AND_TIMESTAMPS.md
      1 I3_STRUCTURAL_PARITY.md
      1 I2_PATCH_MOCK_APPLY.md
      1 I1_H_FILES_CONTENT.md
      1 H3_FIXES.md
      1 H2_UNRESOLVED.md
      1 H1_SELF_AUDIT.md
      1 gradlew
      1 gradle.properties
      1 gradle/libs.versions.toml
      1 .gitignore
      1 .github/workflows
      1 .github/PULL_REQUEST_TEMPLATE.vi.md
      1 .github/PULL_REQUEST_TEMPLATE.md
      1 .github/dependabot.yml
      1 functions/rbac-guard.mjs
      1 firestore.test.js
      1 firestore.rules
      1 firestore.indexes.json
      1 firebase.json
      1 firebase-blueprint.json
      1 .env.example
      1 .editorconfig
      1 docs/RELEASE_BLOCKERS.md
      1 docs/assetlinks.json.example
      1 docs/ANDROID_V7_1_0_STATUS.md
      1 CONTRIBUTING.md
      1 CHANGELOG.md
      1 build.gradle.kts
      1 B0_STATUS.md
      1 app/README.md
      1 app/proguard-rules.pro
      1 app/.gitignore
      1 app/build.gradle.kts
```

## 2. Safety & Count Verifications
| Check | Result | Status |
|---|---|---|
| Forbidden patterns (`.env$`, `.jks$`, `.keystore$`, `google-services.json$`, `build/`, `.gradle/`, `app/build/`, `.apk$`, `.aab$`, `.aistudio/`) | `EMPTY` | PASS |
| `debug.keystore*` in git | `EMPTY` (both `debug.keystore` and `debug.keystore.base64` are ignored by `.gitignore`) | PASS |
| `app/src/main/java/*.kt` | `55` | PASS |
| `app/src/test/java/*.kt` | `51` (incl. manual `ReleaseMinificationSmokeTest.kt`) | PASS |
| `app/src/debug/java/*.kt` | `1` | PASS |
| `app/src/androidTest/java/*.kt` | `1` | PASS |
| `docs/adr/000[0-9]-*.md` | `8` | PASS |
| `scripts/*` tracked vs `ls scripts/` | `10` tracked / `11` on disk (`__pycache__/` is properly gitignored) | PASS |
| `git status --short` (untracked) | Only `?? .aistudio/` and `?? app/google-services.json` | PASS |

## 3. Non-Secret Cleanup Note
- `public/assets/aistudio/` contains **`4` uploaded prompt attachments (`~120 KB`)** (`deepseek_text_20261231_2a2391_22a3e206.txt` + `3` `Paste_December_29__...` files). They are **not** secrets or build artifacts, so they were left untouched per constraints, but owners may optionally exclude `public/assets/aistudio/` before merging to production `main`.
