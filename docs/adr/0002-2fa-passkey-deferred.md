# ADR-0002: Defer Server-Side 2FA & Passkey Management

## Status
Deferred

## Context
The v7.0.0 web/backend stack managed custom TOTP/2FA secrets and WebAuthn passkeys inside NestJS. This Android app delegates identity and session security directly to Firebase Authentication using Google Sign-In via Jetpack Credential Manager (`GetSignInWithGoogleOption`).

## Decision
Rely exclusively on Google Sign-In (and any 2-Step Verification / Passkey policies already enforced by the user's Google Account / Workspace). Do not implement custom server-side TOTP storage or password-based authentication inside the Android client.

## Consequences
- Eliminates password/secret storage risks and removes custom auth maintenance overhead.
- Users inherit strong hardware-backed passkey and 2FA enforcement managed by Google Identity.

## Revisit Triggers
- Requirement to support non-Google enterprise IdPs (SAML/OIDC) or dedicated offline PIN re-authentication for hazardous shift handoffs.
