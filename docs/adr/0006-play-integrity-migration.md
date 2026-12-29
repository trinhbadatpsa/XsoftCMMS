# ADR-0006: Migrate App Check from Recaptcha to Play Integrity

## Status
Proposed (deferred to v7.2.0)

## Context
- v7.1.0 uses `RecaptchaAppCheckProviderFactory` (AI Studio default).
- On Android, Play Integrity is the recommended production provider for Firebase App Check.
- Migration requires Play/release SHA-256 registration and swapping the App Check provider factory.

## Decision
Defer migration to v7.2.0. Continue with `RecaptchaAppCheckProviderFactory` (and `DebugAppCheckProviderFactory` in debug builds) for v7.1.0.

## Consequences
- (+) v7.1.0 ships without disrupting existing Firebase AI Logic provisioning.
- (-) Recaptcha provider is less idiomatic than Play Integrity on native Android builds.
- (-) Enterprise security audits may flag non-Play-Integrity App Check enforcement.

## Migration Plan (v7.2.0)
1. Register release SHA-256 fingerprint in Firebase Console → App Check → Apps → Play Integrity.
2. Replace `RecaptchaAppCheckProviderFactory` with `PlayIntegrityAppCheckProviderFactory` in `AppCheckHelper.kt`.
3. Remove `R.string.recaptcha_site_key` from `firebase_applet_config.xml` after cutover.
4. Enable Play Integrity enforcement for Firestore and Firebase AI Logic.
5. Run a 24-hour soak test on internal testing track.

## Revisit Triggers
- Google deprecates Recaptcha App Check for Android.
- Enterprise customer requires Play Integrity attestation.
- Any App Check bypass incident.
