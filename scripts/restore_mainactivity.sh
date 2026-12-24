#!/usr/bin/env bash
set -euo pipefail
MA=app/src/main/java/com/jarvis/assistant/MainActivity.kt
GOOD=ace6635baf0eb38207b9856443da127826888a3b
echo "Restoring liquid-glass MainActivity from $GOOD"
git show "$GOOD:$MA" > "$MA"
python3 scripts/apply_stage1_to_liquid.py
