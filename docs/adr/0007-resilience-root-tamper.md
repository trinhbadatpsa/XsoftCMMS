# ADR-0007: Resilience — Root Detection and Anti-Tamper

## Status
Proposed (deferred to v7.2.0)

## Context
OWASP MASVS-RESILIENCE recommends:
- Root detection
- Anti-tamper (APK signing signature / integrity check)
- Anti-debugging
- Anti-hooking

## Decision
Implement after v7.1.0 launch:
- **Root detection**: Evaluate `com.scottyab:rootbeer` (after validating via `dependency-advisor`) — check on app start and show a non-blocking warning dialog (do not hard-block users on custom ROMs).
- **Anti-tamper**: Compare runtime APK signing certificate hash against an expected hash from Firebase Remote Config.
- **Play Integrity**: Covered separately by [ADR-0006](0006-play-integrity-migration.md).

## Consequences
- (+) Strengthens posture for enterprise MASVS-RESILIENCE audits.
- (-) Root detection can produce false positives on custom ROMs or developer devices.
- (-) Adds minor APK size overhead (~50 KB) and startup check complexity.

## Migration Plan (v7.2.0)
1. Validate the root-detection dependency with Play policy and license checks.
2. Run `RootDetection.check()` asynchronously after `MainActivity.onCreate`.
3. If rooted/tampered → display a non-blocking security notice dialog.
4. Record a non-fatal diagnostic key (no PII) to Firebase Crashlytics.

## Revisit Triggers
- Enterprise customer requires root detection / anti-tamper controls.
- External penetration test or security audit finding.
