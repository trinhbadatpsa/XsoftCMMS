#!/usr/bin/env bash
set -euo pipefail

# Manual Certificate Transparency / TLS chain check for Firebase endpoints.
# Intentionally NOT run in CI to prevent external network flakiness.
# Requires: openssl

ENDPOINTS=(
  "firestore.googleapis.com"
  "identitytoolkit.googleapis.com"
  "firebaseinstallations.googleapis.com"
)

if ! command -v openssl >/dev/null 2>&1; then
  echo "ERROR: openssl is required to run check-ct.sh" >&2
  exit 2
fi

STATUS=0

for host in "${ENDPOINTS[@]}"; do
  echo "==> Checking ${host}:443"
  output="$(openssl s_client -connect "${host}:443" -servername "${host}" -status -tlsextdebug </dev/null 2>&1 || true)"

  if echo "${output}" | grep -q "Verify return code: 0 (ok)"; then
    echo "    TLS chain verification: OK"
  else
    echo "    TLS chain verification: FAILED" >&2
    STATUS=1
  fi

  if echo "${output}" | grep -qiE "SCT|Signed Certificate Timestamp|1\.3\.6\.1\.4\.1\.11129\.2\.4\.2"; then
    echo "    CT SCT indicator: PRESENT"
  else
    echo "    CT SCT indicator: NOT OBSERVED in openssl output (verify embedded X.509v3 SCT or crt.sh)" >&2
    STATUS=1
  fi
done

exit "${STATUS}"
