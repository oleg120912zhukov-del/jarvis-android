#!/usr/bin/env bash
set -euo pipefail
# MainActivity is now committed in full (liquid-glass + video key instructions + logo/tabs).
# Keep this script as a no-op safety net for CI.
MA=app/src/main/java/com/jarvis/assistant/MainActivity.kt
if [[ ! -f "$MA" ]] || ! grep -q "console.groq.com/keys" "$MA"; then
  echo "MainActivity missing expected markers — abort"
  exit 1
fi
echo "MainActivity OK ($(wc -c < "$MA") bytes)"
