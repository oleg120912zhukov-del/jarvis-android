#!/usr/bin/env bash
set -euo pipefail
MA=app/src/main/java/com/jarvis/assistant/MainActivity.kt
SIZE=$(wc -c < "$MA" || echo 0)
echo "Current MainActivity size: $SIZE"
GOOD=cdef672fa72ba963271a030901e6c950527c941f
echo "Restoring MainActivity from $GOOD"
git show "$GOOD:$MA" > "$MA"

python3 << 'PY'
from pathlib import Path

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
    print("added ACTION_ASSISTANT_LAUNCH")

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
    print("removed duplicate pendingContactQuery")

# 4) Replace entire bottomBar block up to Scaffold content lambda
start = text.find("bottomBar = {")
if start < 0:
    raise SystemExit("bottomBar not found")
end = text.find(") { padding ->", start)
if end < 0:
    raise SystemExit("Scaffold content lambda not found after bottomBar")

new_bottom = '''bottomBar = {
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
                    }
                '''

text = text[:start] + new_bottom + text[end:]
print("patched bottomBar")

# 5) Fix LazyColumn .align (not valid outside BoxScope)
text = text.replace(
    "modifier = Modifier.fillMaxWidth(0.92f).align(if (isUser) Alignment.End else Alignment.Start)",
    "modifier = Modifier.fillMaxWidth()",
)
print("patched LazyColumn align")

p.write_text(text)
print("MainActivity size:", p.stat().st_size)

# LlmRouter internal
lr = Path("app/src/main/java/com/jarvis/assistant/LlmRouter.kt")
if lr.exists():
    t = lr.read_text()
    if "\ninternal class LlmRouter(" not in t:
        t = t.replace("\nclass LlmRouter(", "\ninternal class LlmRouter(", 1)
    if "\ninternal data class RouterMessage" not in t:
        t = t.replace("\ndata class RouterMessage", "\ninternal data class RouterMessage", 1)
    if "\ninternal data class RouterResult" not in t:
        t = t.replace("\ndata class RouterResult", "\ninternal data class RouterResult", 1)
    while "internal internal " in t:
        t = t.replace("internal internal ", "internal ")
    lr.write_text(t)
    print("LlmRouter patched")
PY
