# ADR-0005: Shared Firebase Project for Debug and Release

## Status
Accepted (temporary, v7.1.0)

## Context
AI Studio provisions one `google-services.json` per workspace. Splitting into separate dev and production Firebase projects requires manual setup outside AI Studio.

## Decision
Debug and release builds temporarily share `applicationId = com.aistudio.xsoftcmms.q7v2nm` and the same Firebase project, differentiated in code via `BuildConfig.IS_DEBUG`.

## Consequences
- (+) Zero-config workspace setup and consistent streaming emulator builds.
- (-) Security risk: anyone holding a registered debug keystore can authenticate against production Firestore.
- (-) Debug test data can pollute production collections.
- (-) Destructive tests cannot be executed safely against production.

## Mitigation
- Enforce strict zero-trust `firestore.rules` (verified by `firestore.test.js`).
- Register debug keystore SHA-1 fingerprints only for authorized internal testers.
- Enable Firebase App Check enforcement after QA.
- Follow the separation checklist in `README.md` (`applicationIdSuffix = ".dev"` + separate `app/src/debug/google-services.json` and `app/src/release/google-services.json`) before enterprise rollout.

## Revisit Triggers
- Production traffic exceeds 100 daily active users.
- Any unauthorized write or data-leak incident.
- Enterprise customer onboarding requiring isolated staging/production environments.

## Test coverage snapshot
- `data/firestore` | 79.0% line | 56.9% branch | 2026-12-30
- `core/rbac` | 100.0% line | 87.2% branch | 2026-12-30

