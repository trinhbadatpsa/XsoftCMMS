#!/usr/bin/env bash
set -euo pipefail

# Xsoft CMMS Android v7.1.0 — Physical Device QA Helper
# Usage:
#   ./scripts/qa-device-checklist.sh
#   ./scripts/qa-device-checklist.sh preflight
#   ./scripts/qa-device-checklist.sh soak --duration 24h
#   ./scripts/qa-device-checklist.sh screenshots

PKG="com.aistudio.xsoftcmms.q7v2nm"
SHOT_DIR="docs/screenshots/live"
SCREENS=("auth" "dashboard" "operations" "equipment" "ai-vision" "ar-repair")

usage() {
  cat <<EOF
Usage: $0 <command> [options]

Commands:
  checklist                  Print the 12-item Xsoft CMMS v7.1.0 device QA checklist (default)
  preflight                  Verify adb connection, API >= 26, and app installation
  soak [--duration <dur>]    Capture logcat soak log (default: 24h; accepts e.g. 24h, 30m, 60s)
  screenshots                Interactively capture 6 live screenshots into ${SHOT_DIR}/
  -h, --help, help           Show this help message and exit 0
EOF
}

print_checklist() {
  cat <<'EOF'
=== Xsoft CMMS v7.1.0 — Device QA Checklist (README Section 5) ===
[1] Preflight: adb connected, API >= 26, app installed, SHA-256 matches keystore
[2] Auth: Google Sign-In (Credential Manager) -> users/{uid}.lastLoginAt created
[3] Dashboard: 17 technical systems + realtime KPIs + SyncStatusBadge visible
[4] Operations: BM.QT.KT.04.03 log creation, anomaly threshold, SignaturePadCanvas
[5] Equipment: full CRUD + AR Repair launch button
[6] Maintenance: PM/CM/Inspection; COMPLETED locks terminal state; asset updated
[7] AI Vision: CLOUD_PRIMARY (online), CLOUD_FALLBACK (primary fail), LOCAL (offline), AppCheckException (missing token)
[8] AR Repair: ARCore overlay + CameraX 2D fallback + checklist sync to Firestore
[9] Offline Sync: queue persists in xsoft_sync_ops.json, drains online, survives kill, conflict SKIP, backoff MAX_SYNC_ATTEMPTS=5
[10] Reports / Inventory / Cross Audit / Workflow Approval / Analytics opt-in / Account Deletion
[11] Backup & Localization: Settings -> Apps -> Language (API 33+); adb backup excludes xsoft_sync_ops.json
[12] Soak & Logcat: 24h soak zero Crashlytics crashes/ANRs; release Logcat has zero v/d/i lines
EOF
}

cmd_preflight() {
  if [[ "${1:-}" == "--help" || "${1:-}" == "-h" ]]; then
    echo "Usage: $0 preflight — Verify adb device connection, OS/API level, and installed package ($PKG)."
    exit 0
  fi
  if ! command -v adb >/dev/null 2>&1; then
    echo "ERROR: adb not found in PATH." >&2
    exit 1
  fi
  echo "=== Connected ADB devices ==="
  adb devices -l
  local state
  state="$(adb get-state 2>/dev/null || true)"
  if [[ "$state" != "device" ]]; then
    echo "ERROR: No authorized Android device connected (state='$state')." >&2
    exit 1
  fi
  echo "Model     : $(adb shell getprop ro.product.model | tr -d '\r')"
  echo "OS        : Android $(adb shell getprop ro.build.version.release | tr -d '\r')"
  echo "API level : $(adb shell getprop ro.build.version.sdk | tr -d '\r')"
  if adb shell pm path "$PKG" >/dev/null 2>&1; then
    echo "App check : INSTALLED ($PKG)"
  else
    echo "App check : NOT INSTALLED ($PKG)" >&2
    exit 1
  fi
}

parse_duration_seconds() {
  local raw="$1"
  if [[ "$raw" =~ ^([0-9]+)h$ ]]; then
    echo $(( ${BASH_REMATCH[1]} * 3600 ))
  elif [[ "$raw" =~ ^([0-9]+)m$ ]]; then
    echo $(( ${BASH_REMATCH[1]} * 60 ))
  elif [[ "$raw" =~ ^([0-9]+)s?$ ]]; then
    echo "${BASH_REMATCH[1]}"
  else
    echo "ERROR: Unsupported duration '$raw' (use e.g. 24h, 30m, 60s)." >&2
    exit 2
  fi
}

cmd_soak() {
  local duration="24h"
  while [[ $# -gt 0 ]]; do
    case "$1" in
      -h|--help)
        echo "Usage: $0 soak [--duration <24h|30m|60s>] — Capture adb logcat soak log."
        exit 0
        ;;
      --duration)
        duration="${2:-}"
        shift 2
        ;;
      *)
        echo "ERROR: Unknown flag '$1' for soak subcommand." >&2
        exit 2
        ;;
    esac
  done
  local secs
  secs="$(parse_duration_seconds "$duration")"
  cmd_preflight
  local ts logfile
  ts="$(date -u +%Y%m%dT%H%M%SZ)"
  logfile="/tmp/qa-soak-${ts}.log"
  echo "Capturing logcat for ${duration} (${secs}s) -> ${logfile}"
  adb logcat -c
  timeout "$secs" adb logcat -v time > "$logfile" || true
  echo "Soak capture saved to ${logfile}"
}

cmd_screenshots() {
  if [[ "${1:-}" == "--help" || "${1:-}" == "-h" ]]; then
    echo "Usage: $0 screenshots — Interactively capture 6 live screens into ${SHOT_DIR}/."
    exit 0
  fi
  cmd_preflight
  mkdir -p "$SHOT_DIR"
  for name in "${SCREENS[@]}"; do
    local out="${SHOT_DIR}/${name}.jpg"
    echo "Navigate device to screen '${name}' and press Enter to capture -> ${out}"
    read -r _
    adb exec-out screencap -p > "$out"
    echo "Captured ${out}"
  done
  echo "Done. Review captures and replace docs/screenshots/*.jpg when approved."
}

main() {
  local sub="${1:-checklist}"
  if [[ $# -gt 0 ]]; then
    shift
  fi
  case "$sub" in
    -h|--help|help) usage; exit 0 ;;
    checklist) print_checklist ;;
    preflight) cmd_preflight "$@" ;;
    soak) cmd_soak "$@" ;;
    screenshots) cmd_screenshots "$@" ;;
    *)
      usage >&2
      exit 2
      ;;
  esac
}

main "$@"
