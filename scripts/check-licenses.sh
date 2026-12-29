#!/usr/bin/env bash
set -euo pipefail

# License check for Gradle dependency tree output (Task A7).
# Usage: ./scripts/check-licenses.sh [path/to/app-deps.txt]

DEPS_FILE="${1:-app-deps.txt}"

if [[ ! -f "${DEPS_FILE}" ]]; then
  echo "ERROR: Dependency report not found: ${DEPS_FILE}" >&2
  echo "Generate it with: ./gradlew :app:dependencies --configuration releaseRuntimeClasspath > ${DEPS_FILE}" >&2
  exit 2
fi

# Flag strong copyleft / restricted licenses that may conflict with commercial distribution.
FORBIDDEN_PATTERN='(GPL-2\.0|GPL-3\.0|AGPL-3\.0|AGPL|LGPL-2\.1|LGPL-3\.0|LGPL|SSPL)'

if grep -inE "${FORBIDDEN_PATTERN}" "${DEPS_FILE}"; then
  echo "ERROR: Forbidden license pattern detected in ${DEPS_FILE}." >&2
  exit 1
fi

echo "OK: No forbidden license patterns (GPL/AGPL/LGPL/SSPL) found in ${DEPS_FILE}."
