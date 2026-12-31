#!/usr/bin/env bash
set -euo pipefail

# Validates .gitignore covers required secrets, signing, build, and test-report patterns.
# Note: app/google-services.json may be intentionally commented out in shared template repos.

GITIGNORE="${1:-.gitignore}"
if [[ ! -f "$GITIGNORE" ]]; then
  echo "ERROR: $GITIGNORE not found." >&2
  exit 2
fi

REQUIRED_PATTERNS=(
  '.env'
  '*.jks'
  '*.keystore'
  'local.properties'
  '*.apk'
  '*.aab'
  'build/'
  '.gradle/'
  'test-results/'
  'app/build/reports/'
  'app/build/test-results/'
)

MISSING=()
for pat in "${REQUIRED_PATTERNS[@]}"; do
  if ! grep -Fxq "$pat" "$GITIGNORE"; then
    MISSING+=("$pat")
  fi
done

if grep -Fxq 'app/google-services.json' "$GITIGNORE"; then
  echo "INFO: app/google-services.json is ignored (private project mode)."
elif grep -Eq '^#.*google-services\.json' "$GITIGNORE"; then
  echo "INFO: app/google-services.json is present as a commented template entry (uncomment for private repos)."
else
  MISSING+=('app/google-services.json')
fi

if [[ ${#MISSING[@]} -gt 0 ]]; then
  echo "GITIGNORE CHECK FAILED — missing patterns:" >&2
  for m in "${MISSING[@]}"; do
    echo "  - $m" >&2
  done
  exit 1
fi

echo "GITIGNORE CHECK PASSED (${#REQUIRED_PATTERNS[@]} required patterns + google-services.json guidance present)."
exit 0
