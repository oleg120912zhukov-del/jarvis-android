#!/usr/bin/env bash
set -euo pipefail
MA=app/src/main/java/com/jarvis/assistant/MainActivity.kt

if ! git cat-file -e cdef672:app/src/main/java/com/jarvis/assistant/MainActivity.kt 2>/dev/null; then
  git fetch --deepen=300 origin main || true
fi
git show cdef672:app/src/main/java/com/jarvis/assistant/MainActivity.kt > "$MA"
echo "Restored baseline from cdef672 ($(wc -c < "$MA") bytes)"

python3 << 'PY'
from pathlib import Path
p = Path("app/src/main/java/com/jarvis/assistant/MainActivity.kt")
ma = p.read_text()

# Remove duplicate pendingContactQuery
marker = '    private var pendingContactQuery = ""'
first = ma.find(marker)
if first >= 0:
    second = ma.find(marker, first + 1)
    if second >= 0:
        end = second + len(marker)
        if end < len(ma) and ma[end] == "\n":
            end += 1
        ma = ma[:second] + ma[end:]
        print("removed duplicate pendingContactQuery")

# Add ACTION_ASSISTANT_LAUNCH
if "const val ACTION_ASSISTANT_LAUNCH" not in ma:
    ma = ma.replace(
        "        const val EXTRA_START_VOICE_INPUT",
        '        const val ACTION_ASSISTANT_LAUNCH = "com.jarvis.assistant.ACTION_ASSISTANT_LAUNCH"\n        const val EXTRA_START_VOICE_INPUT',
        1,
    )
    print("added ACTION_ASSISTANT_LAUNCH")

# Expand key hints (video-style short how-to)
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

# Logo left of title + Chat/Live (simple)
old = '''                            title = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("JARVIS", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        if (busy) "Выполняю запрос…" else statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },'''
new = '''                            title = {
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
                            },'''
if old in ma:
    ma = ma.replace(old, new, 1)
    print("title updated")
else:
    print("title block not found (skip)")

p.write_text(ma)
assert "ACTION_ASSISTANT_LAUNCH" in ma
assert ma.count(marker) <= 1
print("OK", p.stat().st_size)
PY

if ! grep -q "ACTION_ASSISTANT_LAUNCH" "$MA"; then
  echo "missing ACTION_ASSISTANT_LAUNCH"
  exit 1
fi
echo "MainActivity OK ($(wc -c < "$MA") bytes)"
