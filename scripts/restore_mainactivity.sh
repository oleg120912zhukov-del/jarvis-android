#!/usr/bin/env bash
set -euo pipefail
MA=app/src/main/java/com/jarvis/assistant/MainActivity.kt
SIZE=$(wc -c < "$MA")
echo "Current MainActivity size: $SIZE"
if [ "$SIZE" -lt 40000 ]; then
  GOOD=cdef672fa72ba963271a030901e6c950527c941f
  echo "Restoring MainActivity from $GOOD"
  git show "$GOOD:$MA" > "$MA"
fi
if ! grep -q ACTION_ASSISTANT_LAUNCH "$MA"; then
  sed -i 's/const val EXTRA_START_VOICE_INPUT/const val ACTION_ASSISTANT_LAUNCH = "com.jarvis.assistant.ACTION_ASSISTANT_LAUNCH"\n        const val EXTRA_START_VOICE_INPUT/' "$MA"
fi
sed -i 's/^internal data class ChatMessage/data class ChatMessage/' "$MA"
sed -i 's/^internal data class MemoryEntry/data class MemoryEntry/' "$MA"
sed -i 's/^internal data class AgentToolCall/data class AgentToolCall/' "$MA"
sed -i 's/^internal data class AgentToolResult/data class AgentToolResult/' "$MA"
sed -i 's/^internal data class AgentResponse/data class AgentResponse/' "$MA"
sed -i 's/^internal object JarvisApi/object JarvisApi/' "$MA"
LR=app/src/main/java/com/jarvis/assistant/LlmRouter.kt
if [ -f "$LR" ]; then
  sed -i 's/^class LlmRouter(/internal class LlmRouter(/' "$LR"
  sed -i 's/^data class RouterMessage/internal data class RouterMessage/' "$LR"
  sed -i 's/^data class RouterResult/internal data class RouterResult/' "$LR"
  sed -i 's/internal internal /internal /g' "$LR"
fi
# remove duplicate pendingContactQuery declaration (keep first)
awk 'BEGIN{c=0} /^[[:space:]]*private var pendingContactQuery = ""[[:space:]]*$/{c++; if(c>1) next} {print}' "$MA" > "$MA.tmp"
mv "$MA.tmp" "$MA"
echo "MainActivity size after restore: $(wc -c < "$MA")"
