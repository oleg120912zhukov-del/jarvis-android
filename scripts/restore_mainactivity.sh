#!/usr/bin/env bash
set -euo pipefail
MA=app/src/main/java/com/jarvis/assistant/MainActivity.kt
APPLY=scripts/apply_video_keys_ui.py
if [[ -f scripts/apply_b64_0.txt ]]; then
  cat scripts/apply_b64_0.txt scripts/apply_b64_1.txt | base64 -d > "$APPLY"
fi
if [[ -f "$MA" ]] && grep -q "console.groq.com/keys" "$MA"; then
  echo "MainActivity already complete ($(wc -c < "$MA") bytes)"
  exit 0
fi
if git cat-file -e cdef672:app/src/main/java/com/jarvis/assistant/MainActivity.kt 2>/dev/null; then
  git show cdef672:app/src/main/java/com/jarvis/assistant/MainActivity.kt > "$MA"
  echo "Restored baseline from cdef672"
fi
python3 "$APPLY"
if ! grep -q "console.groq.com/keys" "$MA"; then
  echo "MainActivity missing expected markers — abort"
  exit 1
fi
echo "MainActivity OK ($(wc -c < "$MA") bytes)"
