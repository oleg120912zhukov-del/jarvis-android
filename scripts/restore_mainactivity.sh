#!/usr/bin/env bash
set -euo pipefail
MA=app/src/main/java/com/jarvis/assistant/MainActivity.kt
PARTS_DIR=scripts/ma_parts
if ls "$PARTS_DIR"/b64_*.txt >/dev/null 2>&1; then
  cat "$PARTS_DIR"/b64_*.txt | base64 -d > "$MA"
  echo "Decoded MainActivity ($(wc -c < "$MA") bytes)"
fi
if [[ ! -f "$MA" ]] || ! grep -q "console.groq.com/keys" "$MA"; then
  echo "MainActivity missing expected markers — abort"
  exit 1
fi
echo "MainActivity OK"
