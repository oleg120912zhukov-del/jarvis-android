#!/usr/bin/env bash
set -euo pipefail
MA=app/src/main/java/com/jarvis/assistant/MainActivity.kt
PARTS_DIR=scripts/ma_parts
if [[ -d "$PARTS_DIR" ]] && ls "$PARTS_DIR"/part*.txt >/dev/null 2>&1; then
  cat "$PARTS_DIR"/part0.txt "$PARTS_DIR"/part1.txt "$PARTS_DIR"/part2.txt "$PARTS_DIR"/part3.txt > "$MA"
  echo "Restored MainActivity from parts ($(wc -c < "$MA") bytes)"
fi
if [[ ! -f "$MA" ]] || ! grep -q "console.groq.com/keys" "$MA"; then
  echo "MainActivity missing expected markers — abort"
  exit 1
fi
echo "MainActivity OK ($(wc -c < "$MA") bytes)"
