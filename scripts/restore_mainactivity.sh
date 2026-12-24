#!/usr/bin/env bash
set -euo pipefail
MA=app/src/main/java/com/jarvis/assistant/MainActivity.kt
PARTS=scripts/ma_parts

if [[ -d "$PARTS" ]] && ls "$PARTS"/p*.txt >/dev/null 2>&1; then
  cat "$PARTS"/p*.txt > "$MA"
  echo "Assembled MainActivity from ma_parts ($(wc -c < "$MA") bytes)"
  if grep -q "console.groq.com/keys" "$MA" && grep -q "ACTION_ASSISTANT_LAUNCH" "$MA"; then
    echo "MainActivity OK"
    exit 0
  fi
  echo "Assembled file missing markers — abort"
  exit 1
fi

echo "ERROR: scripts/ma_parts missing"
exit 1
