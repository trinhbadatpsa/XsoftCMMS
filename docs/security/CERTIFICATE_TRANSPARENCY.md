# Certificate Transparency (CT) Review

Status: **Documented / Manual verification only**
Related Control: OWASP MASVS-NETWORK (Task A8)

## 1. Context

Xsoft CMMS communicates with Google-managed Firebase endpoints over TLS 1.2/1.3:

- `firestore.googleapis.com` (Cloud Firestore)
- `identitytoolkit.googleapis.com` (Firebase Auth)
- `firebaseinstallations.googleapis.com` (Firebase Installations / App Check)

## 2. Current Posture

- **Google-managed CA & CT:** Google Trust Services certificates served by `*.googleapis.com` include embedded Signed Certificate Timestamps (SCTs) verified in public Certificate Transparency logs (enforced by Chrome/Android root programs).
- **Android Network Security:** Standard system trust store is used without custom permissive `TrustManager` or cleartext HTTP exceptions.
- **TLS Certificate Pinning:** **Intentionally NOT enabled.** Google rotates TLS leaf and intermediate certificates frequently without advance per-app notice; hardcoding SPKI or certificate pins against `*.googleapis.com` carries a high risk of production outages on field technician devices that cannot immediately update.

## 3. Manual SCT Verification

Run the provided manual check script from a workstation with `openssl` and outbound network access (not executed in CI to avoid external network flakiness):

```bash
chmod +x scripts/check-ct.sh
./scripts/check-ct.sh
```

Or check an individual endpoint directly:

```bash
openssl s_client -connect firestore.googleapis.com:443 \
  -servername firestore.googleapis.com -status -tlsextdebug </dev/null 2>/dev/null \
  | grep -iE "CT SCT|Signed Certificate Timestamp|OCSP"
```

Expected output: TLS handshake succeeds (`Verify return code: 0 (ok)`) and certificate/TLS extensions report embedded SCTs (or check via `crt.sh` / Chrome DevTools Security panel for the active certificate serial).

## 4. Enterprise Audit Guidance

If an enterprise customer mandates explicit client-side CT enforcement:

1. Evaluate Android's native Certificate Transparency / Cronet or OkHttp CT interceptor (only after validating via `dependency-advisor` and license check).
2. Keep CT enforcement in report-only mode initially and track failure telemetry before blocking requests.
3. Revisit this document whenever moving away from Google-managed endpoints to a custom reverse proxy or self-hosted API domain.
