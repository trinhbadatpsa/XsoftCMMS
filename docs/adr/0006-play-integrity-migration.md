# ADR-0006: Migrate App Check from Recaptcha to Play Integrity

## Status
Code prep **DONE** (`FeatureFlags.APP_CHECK_PROVIDER = "recaptcha"` default); Console registration **BLOCKED_CONSOLE** (deferred cutover to v7.2.0)

## Context
- v7.1.0 defaults to `RecaptchaAppCheckProviderFactory` (AI Studio default).
- `com.google.firebase:firebase-appcheck-playintegrity` is now included and wired behind `FeatureFlags.APP_CHECK_PROVIDER` (`"recaptcha" | "play_integrity"`).
- On Android, Play Integrity is the recommended production provider for Firebase App Check once the release SHA-256 fingerprint and Cloud project number are registered.

## Decision
Keep `FeatureFlags.APP_CHECK_PROVIDER = "recaptcha"` as the safe default for v7.1.0 (with `DebugAppCheckProviderFactory` in debug builds). `AppCheckHelper.resolveAppCheckProviderFactory(...)` supports switching to `"play_integrity"` once `R.string.play_integrity_cloud_project_number` is supplied, and gracefully falls back to Recaptcha if the project number is empty.

## Consequences
- (+) v7.1.0 ships without disrupting existing Firebase AI Logic provisioning.
- (+) Switching to Play Integrity requires only Console registration, setting `play_integrity_cloud_project_number`, and toggling `APP_CHECK_PROVIDER`.
- (-) Recaptcha provider remains active until Play Integrity SHA-256 registration is completed.

## Migration Plan (Owner Checklist for v7.2.0)
1. Register release upload SHA-256 fingerprint in Firebase Console → App Check → Apps → Play Integrity.
2. Populate `R.string.play_integrity_cloud_project_number` (via non-committed config or resource override).
3. Flip `FeatureFlags.APP_CHECK_PROVIDER = "play_integrity"` (or bind to Remote Config).
4. Remove `R.string.recaptcha_site_key` from `firebase_applet_config.xml` after cutover.
5. Enable Play Integrity enforcement for Firestore and Firebase AI Logic.
6. Run a 24-hour soak test on internal testing track.

## Revisit Triggers
- Google deprecates Recaptcha App Check for Android.
- Enterprise customer requires Play Integrity attestation.
- Any App Check bypass incident.

## Verification
- `AppCheckHelperTest`: **11 tests passing** (covering debug, recaptcha, play_integrity, missing/blank siteKey fallback, token fetch valid/blank/error/cancellation, and `configureAppCheck`).
- Console registration (`play_integrity` SHA-256 + Cloud project number): **BLOCKED_CONSOLE**.
- Test coverage snapshot: `core` | 96.3% line | 91.7% branch | 2026-12-30 (`AppCheckHelper.kt`: 95.6% line / 91.7% branch).

