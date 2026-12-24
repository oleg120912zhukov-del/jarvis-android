#!/usr/bin/env python3
from pathlib import Path

p = Path("app/src/main/java/com/jarvis/assistant/MainActivity.kt")
ma = p.read_text()

if "apiKeysStore" not in ma:
    ma = ma.replace(
        "private lateinit var tokenStore: SecureTokenStore",
        "private lateinit var tokenStore: SecureTokenStore\n    private lateinit var apiKeysStore: ApiKeysStore\n    private lateinit var llmRouter: LlmRouter\n    private lateinit var localLlmEngine: LocalLlmEngine",
        1,
    )

if "apiKeysStore = ApiKeysStore" not in ma:
    ma = ma.replace(
        "        tokenStore = SecureTokenStore(this)\n",
        "        tokenStore = SecureTokenStore(this)\n"
        "        apiKeysStore = ApiKeysStore(this)\n"
        "        localLlmEngine = LocalLlmEngine(this)\n"
        "        llmRouter = LlmRouter(\n"
        "            context = this,\n"
        "            keysStore = apiKeysStore,\n"
        "            localEngine = localLlmEngine,\n"
        "            backendTokenProvider = { tokenStore.load() }\n"
        "        )\n",
        1,
    )

old = Path("scripts/patches/submit_old.txt").read_text()
new = Path("scripts/patches/submit_new.txt").read_text()
if old not in ma:
    raise SystemExit("submit block not found")
ma = ma.replace(old, new, 1)

if "ACTION_ASSISTANT_LAUNCH" not in ma:
    old_c = Path("scripts/patches/companion_old.txt").read_text()
    new_c = Path("scripts/patches/companion_new.txt").read_text()
    if old_c not in ma:
        raise SystemExit("companion not found")
    ma = ma.replace(old_c, new_c, 1)

# Shared types must be public so LlmRouter (separate file) can use them
for name in ["ChatMessage", "MemoryEntry", "AgentToolCall", "AgentToolResult", "AgentResponse"]:
    ma = ma.replace(f"private data class {name}", f"data class {name}")
    ma = ma.replace(f"internal data class {name}", f"data class {name}")
ma = ma.replace("private object JarvisApi", "object JarvisApi")
ma = ma.replace("internal object JarvisApi", "object JarvisApi")

if "import org.json.JSONObject" not in ma:
    ma = ma.replace("import java.util.Locale\n", "import java.util.Locale\nimport org.json.JSONObject\n")
if "import kotlinx.coroutines.Dispatchers" not in ma:
    ma = ma.replace(
        "import kotlinx.coroutines.launch",
        "import kotlinx.coroutines.Dispatchers\nimport kotlinx.coroutines.launch\nimport kotlinx.coroutines.withContext",
    )

lines = ma.splitlines(keepends=True)
idxs = [i for i, l in enumerate(lines) if l.strip() == 'private var pendingContactQuery = ""']
if len(idxs) >= 2:
    del lines[idxs[-1]]
    ma = "".join(lines)

for marker in ["Расскажи, что нужно", "Ключ API", "FFEAF2", "llmRouter.chat"]:
    if marker not in ma:
        raise SystemExit(f"marker missing: {marker}")

# Sanity: types must not be private
for name in ["ChatMessage", "MemoryEntry", "AgentToolCall", "AgentToolResult", "AgentResponse"]:
    if f"private data class {name}" in ma:
        raise SystemExit(f"still private: {name}")
if "private object JarvisApi" in ma:
    raise SystemExit("JarvisApi still private")

p.write_text(ma)
print("MainActivity ready:", p.stat().st_size)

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
