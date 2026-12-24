#!/usr/bin/env bash
set -euo pipefail
MA=app/src/main/java/com/jarvis/assistant/MainActivity.kt
SIZE=$(wc -c < "$MA" || echo 0)
echo "Current MainActivity size: $SIZE"
GOOD=cdef672fa72ba963271a030901e6c950527c941f
# Always restore from known-good stage-1 full UI source, then apply compile patches
echo "Restoring MainActivity from $GOOD"
git show "$GOOD:$MA" > "$MA"

python3 << 'PY'
from pathlib import Path
import re

p = Path("app/src/main/java/com/jarvis/assistant/MainActivity.kt")
text = p.read_text()

# 1) ACTION_ASSISTANT_LAUNCH
if "ACTION_ASSISTANT_LAUNCH" not in text:
    old = '''    companion object {
        const val EXTRA_START_VOICE_INPUT = "extra_start_voice_input"
    }'''
    new = '''    companion object {
        const val ACTION_ASSISTANT_LAUNCH = "com.jarvis.assistant.ACTION_ASSISTANT_LAUNCH"
        const val EXTRA_START_VOICE_INPUT = "extra_start_voice_input"
    }'''
    if old not in text:
        raise SystemExit("companion block not found")
    text = text.replace(old, new, 1)

# 2) public types
for name in ["ChatMessage", "MemoryEntry", "AgentToolCall", "AgentToolResult", "AgentResponse"]:
    text = text.replace(f"internal data class {name}", f"data class {name}")
text = text.replace("internal object JarvisApi", "object JarvisApi")

# 3) remove duplicate pendingContactQuery
lines = text.splitlines(keepends=True)
idxs = [i for i, l in enumerate(lines) if l.strip() == 'private var pendingContactQuery = ""']
if len(idxs) >= 2:
    del lines[idxs[-1]]
    text = ''.join(lines)

# 4) Fix bottomBar: Surface with border sometimes fails overload resolution.
#    Replace with simple Box + Column that always compiles.
old_bottom = '''                    bottomBar = {
                        // NOTE: rest of UI preserved from original - simplified for this commit to restore functionality
                        Surface(
                            tonalElevation = 0.dp,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x66F4C8DC)),
                            color = Color(0xA82A252D),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = draft,
                                        onValueChange = { draft = it },
                                        modifier = Modifier.weight(1f),
                                        placeholder = { Text("Спроси JARVIS…") },
                                        singleLine = true
                                    )
                                    IconButton(onClick = { requestVoiceInput(fromAssistant = false) }) {
                                        Icon(Icons.Filled.Mic, contentDescription = "Голос")
                                    }
                                    IconButton(onClick = { submitMessage(draft) }, enabled = !busy) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Отправить")
                                    }
                                }
                            }
                        }
                    }'''

new_bottom = '''                    bottomBar = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xA82A252D))
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = draft,
                                    onValueChange = { draft = it },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text("Спроси JARVIS…") },
                                    singleLine = true
                                )
                                IconButton(onClick = { requestVoiceInput(fromAssistant = false) }) {
                                    Icon(Icons.Filled.Mic, contentDescription = "Голос")
                                }
                                IconButton(onClick = { submitMessage(draft) }, enabled = !busy) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Отправить")
                                }
                            }
                        }
                    }'''

if old_bottom in text:
    text = text.replace(old_bottom, new_bottom, 1)
    print("patched bottomBar")
else:
    # softer match: replace Surface(...border...) block inside bottomBar
    pattern = r"bottomBar = \{[\s\S]*?Surface\([\s\S]*?\) \{[\s\S]*?Column\(modifier = Modifier\.fillMaxWidth\(\)\.padding\(12\.dp\)\) \{[\s\S]*?\}\s*\}\s*\}"
    m = re.search(pattern, text)
    if not m:
        raise SystemExit("bottomBar block not found for patch")
    text = text[:m.start()] + new_bottom + text[m.end():]
    print("patched bottomBar via regex")

# 5) Fix LazyColumn .align (BoxScope only) — causes cascade errors
text = text.replace(
    "modifier = Modifier.fillMaxWidth(0.92f).align(if (isUser) Alignment.End else Alignment.Start)",
    "modifier = Modifier.fillMaxWidth()",
)

p.write_text(text)
print("MainActivity size:", p.stat().st_size)

# LlmRouter internal
lr = Path("app/src/main/java/com/jarvis/assistant/LlmRouter.kt")
if lr.exists():
    t = lr.read_text()
    t = t.replace("\nclass LlmRouter(", "\ninternal class LlmRouter(", 1)
    t = t.replace("\ndata class RouterMessage", "\ninternal data class RouterMessage", 1)
    t = t.replace("\ndata class RouterResult", "\ninternal data class RouterResult", 1)
    t = t.replace("internal internal ", "internal ")
    # avoid double-internal on already-internal files
    while "internal internal " in t:
        t = t.replace("internal internal ", "internal ")
    lr.write_text(t)
    print("LlmRouter patched")
PY
