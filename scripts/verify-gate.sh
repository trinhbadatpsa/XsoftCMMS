#!/usr/bin/env bash
set -euo pipefail

echo "=== [1/5] Syntax checks (JS / MJS / TS / SH) ==="
while IFS= read -r -d '' f; do
  node --check "$f"
done < <(find web functions scripts firestore.test.js -type f \( -name '*.js' -o -name '*.mjs' \) ! -path '*/node_modules/*' -print0)
bash -n scripts/verify-gate.sh
echo "PASS: syntax checks"

echo "=== [2/5] Strict CSP scan (no inline handlers/styles or unsafe DOM sinks) ==="
if grep -rnE '(onclick|onload|onerror|style)=' web/public --include='*.html'; then
  echo "FAIL: inline HTML event handler or style attribute detected"
  exit 1
fi
if grep -rnE '\.(innerHTML|outerHTML)|insertAdjacentHTML' web --include='*.js' --include='*.mjs' --exclude-dir=tests; then
  echo "FAIL: unsafe DOM HTML sink detected in web/"
  exit 1
fi
echo "PASS: strict CSP scan"

echo "=== [3/5] Plaintext private key scan ==="
if grep -rnE 'BEGIN [A-Z0-9 ]*PRIVATE KEY' . --exclude-dir=.git --exclude-dir=node_modules --exclude-dir=build --exclude-dir=.gradle --exclude-dir=.build-outputs; then
  echo "FAIL: plaintext private key found in repository"
  exit 1
fi
echo "PASS: no plaintext private keys"

echo "=== [4/5] Web RBAC + Workflow API + Cookie Isolation Tests ==="
node --test web/tests/rbac-and-workflow.test.mjs

echo "=== [5/5] Firestore Emulator Security Rules & 1:1 RBAC Parity Tests ==="
npm run test:rules

echo "=== VERIFY GATE PASSED ==="
