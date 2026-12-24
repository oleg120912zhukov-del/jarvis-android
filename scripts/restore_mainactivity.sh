#!/usr/bin/env bash
set -euo pipefail
MA=app/src/main/java/com/jarvis/assistant/MainActivity.kt
GOOD=ace6635baf0eb38207b9856443da127826888a3b

if ! git cat-file -e "$GOOD:$MA" 2>/dev/null; then
  echo "Fetching history for $GOOD..."
  git fetch --deepen=500 origin main || true
fi

echo "Restoring liquid-glass MainActivity from $GOOD"
git show "$GOOD:$MA" > "$MA"
python3 scripts/apply_stage1_to_liquid.py

python3 << 'PY'
from pathlib import Path
p = Path("app/src/main/java/com/jarvis/assistant/MainActivity.kt")
ma = p.read_text()

# Key hints (video-style)
ma = ma.replace(
    'supportingText = { Text("console.groq.com") }',
    'supportingText = { Text("console.groq.com/keys · Create API Key · gsk_…") }',
)
ma = ma.replace(
    'supportingText = { Text("aistudio.google.com") }',
    'supportingText = { Text("aistudio.google.com/apikey · Create API key · AIza…") }',
)
ma = ma.replace(
    'supportingText = { Text("developers.sber.ru") }',
    'supportingText = { Text("developers.sber.ru/studio · Authorization key · без VPN") }',
)

# Logo + Chat/Live under title (match indentation of ace6635 liquid UI)
old = """                                title = {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("JARVIS", style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            if (busy) "Выполняю запрос…" else statusText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },"""
new = """                                title = {
                                    Column(horizontalAlignment = Alignment.Start) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("● ", color = Color(0xFF7AD7FF), style = MaterialTheme.typography.titleLarge)
                                            Text("JARVIS", style = MaterialTheme.typography.titleLarge)
                                        }
                                        Row {
                                            Text("Чат  ", color = Color(0xFFFFEAF2), style = MaterialTheme.typography.labelMedium)
                                            Text("Live", color = Color(0xFFF0A9C9), style = MaterialTheme.typography.labelMedium)
                                        }
                                        Text(
                                            if (busy) "Выполняю запрос…" else statusText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },"""
if old in ma:
    ma = ma.replace(old, new, 1)
    print("title updated")
else:
    print("WARN: title block not found")

p.write_text(ma)
assert "ACTION_ASSISTANT_LAUNCH" in ma or "ACTION_ASSISTANT_LAUNCH" in Path("scripts/patches/companion_new.txt").read_text()
print("OK", p.stat().st_size)
PY

# Ensure markers from stage-1
if ! grep -q "llmRouter.chat" "$MA"; then
  echo "stage-1 markers missing"
  exit 1
fi
echo "MainActivity OK ($(wc -c < "$MA") bytes)"
