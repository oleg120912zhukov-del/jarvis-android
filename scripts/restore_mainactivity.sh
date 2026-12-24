#!/usr/bin/env bash
set -euo pipefail
MA=app/src/main/java/com/jarvis/assistant/MainActivity.kt
APPLY=scripts/apply_video_keys_ui.py

# Decode apply script from base64 halves
if [[ -f scripts/apply.b64.0 ]]; then
  cat scripts/apply.b64.0 scripts/apply.b64.1 | base64 -d > "$APPLY"
elif [[ -f scripts/apply_video_keys_ui.py.a ]]; then
  if [[ -f scripts/apply_video_keys_ui.py.b ]]; then
    cat scripts/apply_video_keys_ui.py.a scripts/apply_video_keys_ui.py.b > "$APPLY"
  else
    cp scripts/apply_video_keys_ui.py.a "$APPLY"
  fi
fi

if [[ -f "$MA" ]] && grep -q "console.groq.com/keys" "$MA" && grep -q "ACTION_ASSISTANT_LAUNCH" "$MA" && grep -q "0xFF7AD7FF" "$MA" && ! grep -q 'private var pendingContactQuery = ""' "$MA" || true; then
  # Check duplicate count
  if [[ -f "$MA" ]] && grep -q "console.groq.com/keys" "$MA" && grep -q "ACTION_ASSISTANT_LAUNCH" "$MA" && grep -q "0xFF7AD7FF" "$MA"; then
    cnt=$(grep -c 'private var pendingContactQuery = ""' "$MA" || true)
    if [[ "$cnt" -le 1 ]]; then
      echo "MainActivity already complete ($(wc -c < "$MA") bytes)"
      exit 0
    fi
  fi
fi

if ! git cat-file -e cdef672:app/src/main/java/com/jarvis/assistant/MainActivity.kt 2>/dev/null; then
  echo "Fetching deeper history for cdef672..."
  git fetch --deepen=300 origin main || true
fi

if git cat-file -e cdef672:app/src/main/java/com/jarvis/assistant/MainActivity.kt 2>/dev/null; then
  git show cdef672:app/src/main/java/com/jarvis/assistant/MainActivity.kt > "$MA"
  echo "Restored baseline from cdef672 ($(wc -c < "$MA") bytes)"
else
  echo "ERROR: cannot find liquid MainActivity at cdef672"
  exit 1
fi

if [[ ! -f "$APPLY" ]]; then
  echo "ERROR: missing $APPLY"
  exit 1
fi

python3 "$APPLY"

if ! grep -q "console.groq.com/keys" "$MA" || ! grep -q "ACTION_ASSISTANT_LAUNCH" "$MA"; then
  echo "MainActivity missing expected markers after patch — abort"
  exit 1
fi
echo "MainActivity OK ($(wc -c < "$MA") bytes)"
