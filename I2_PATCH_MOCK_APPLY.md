# I2 — Mock Pre-Existing Source Repo Patch Apply Check

- **Verified At:** 2026-12-31 (`Dec 31 08:52 UTC`)
- **Status:** **BLOCKED / NOT VERIFIED (NO PATCH & NO `.git/` IN CONTAINER)**

## Exact Evidence

| Target | Command | Output |
|---|---|---|
| `/tmp/pr-v7.1.0-ci-docs-FULL.patch` | `ls -la /tmp/` | Only `hsperfdata_appuser` and `run` — **patch file does not exist** |
| `.git/` repository | `ls -la .git` / `git status` | `ls: cannot access '.git': No such file or directory` / `fatal: not a git repository (or any of the parent directories): .git` |

## Impact on I2 Verification
- Creating `/tmp/wt-mock` with dummy pre-existing files (`README.md`, `app/README.md`, `CHANGELOG.md`, `PROMPTS.md`, `AdminRbacPolicyTest.kt`, `0001-mqtt-iot-deferred.md`, `android.yml`, `settings.gradle.kts`, `build.gradle.kts`) and running `git -C /tmp/wt-mock apply --check /tmp/pr-v7.1.0-ci-docs-FULL.patch` **cannot be executed** because `/tmp/pr-v7.1.0-ci-docs-FULL.patch` is absent and there is no `.git/` directory from which to regenerate `git format-patch`.
- Do **NOT** fabricate a synthetic patch to simulate apply results.
- **Note on `docs/play/PR_BODY.md`:** `PR_BODY.md:14` already states honestly: *"(no remote; patch applies to empty repo only) ... apply against a pre-existing `main` repo has not been tested here."* No edits were made to `docs/play/PR_BODY.md` so as not to violate the read-only verification scope while `.git/` is missing.

## Direct Answer
- **Can the patch apply onto a repo with existing source?** **NO / NOT VERIFIED** — `/tmp/pr-v7.1.0-ci-docs-FULL.patch` and `.git/` are missing from this container snapshot, and prior H-phase verification only tested forward-apply on an empty `git init` repo.

## How to Run I2 Once Patch Is Restored
```bash
git init /tmp/wt-mock
# Seed dummy README.md, app/README.md, CHANGELOG.md, PROMPTS.md,
# app/src/test/java/com/example/core/rbac/AdminRbacPolicyTest.kt,
# docs/adr/0001-mqtt-iot-deferred.md, .github/workflows/android.yml,
# settings.gradle.kts, build.gradle.kts and commit
git -C /tmp/wt-mock apply --check /tmp/pr-v7.1.0-ci-docs-FULL.patch
rm -rf /tmp/wt-mock
```
