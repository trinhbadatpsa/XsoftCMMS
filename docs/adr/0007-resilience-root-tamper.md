# ADR-0007: Resilience — Root Detection and Anti-Tamper

## Status
Partially implemented (pure-Android `ResilienceChecker` **DONE**, non-blocking default `FeatureFlags.RESILIENCE_ENFORCE = false`; hardware-backed Play Integrity attestation deferred to v7.2.0)

## Context
OWASP MASVS-RESILIENCE recommends:
- Root detection
- Anti-tamper (APK signing signature / integrity check)
- Anti-debugging
- Anti-hooking

## Decision
Implement a zero-dependency pure-Android baseline in v7.1.0 (`com.example.core.resilience.ResilienceChecker`):
- **Root detection:** Heuristic check for common `su` binary paths, Magisk paths, and `Build.TAGS` (`test-keys`) — no external third-party root-detection dependency required.
- **Anti-debugging:** `Debug.isDebuggerConnected()` check.
- **Anti-tamper:** Compare runtime APK signing certificate SHA-256 against `BuildConfig.EXPECTED_CERT_SHA256` (injected from env `EXPECTED_CERT_SHA256`, never hardcoded; skipped when blank).
- **Non-blocking default:** Integrated lightly into `AuthRepository`; records a non-fatal diagnostic key (no PII) to Firebase Crashlytics when a signal is detected, and never hard-blocks users while `FeatureFlags.RESILIENCE_ENFORCE == false`.
- **Play Integrity attestation:** Covered separately by [ADR-0006](0006-play-integrity-migration.md).

## Consequences
- (+) Strengthens posture for enterprise MASVS-RESILIENCE audits with zero extra APK dependency overhead.
- (+) Avoids false-positive lockouts on developer devices or custom ROMs via non-blocking default.
- (-) Heuristic root checks can be bypassed by sophisticated hooking; Play Integrity remains required for high-assurance attestation.

## Migration Plan (v7.2.0)
1. Supply release `EXPECTED_CERT_SHA256` in CI/release environment variables.
2. Validate non-fatal Crashlytics telemetry during internal soak test for false positives.
3. Optionally evaluate `com.scottyab:rootbeer` (via `dependency-advisor`) if stronger root heuristics are required.
4. Decide whether to display a non-blocking warning banner or enable `FeatureFlags.RESILIENCE_ENFORCE` for enterprise-managed fleets.

## Revisit Triggers
- Enterprise customer requires root detection / anti-tamper controls.
- External penetration test or security audit finding.

## Verification
- `ResilienceCheckerTest`: **6 tests passing** (non-blocking mode with `RESILIENCE_ENFORCE = false`).
- Enforcement decision: **decided: off** for v7.1.0 to prevent false-positive lockouts on dev/custom-ROM devices prior to physical QA.
- Test coverage snapshot: `core/resilience` | 75.9% line | 49.2% branch | 2026-12-30.

