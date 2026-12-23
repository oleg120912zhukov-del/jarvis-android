#!/usr/bin/env python3
from pathlib import Path
import re

p = Path("app/src/main/java/com/jarvis/assistant/MainActivity.kt")
s = p.read_text()

pat = re.compile(
    r"    private fun stripForSpeech\(raw: String\): String \{.*?\n    \}\n\n    private fun interruptSpeech",
    re.DOTALL,
)

new = """    private fun stripForSpeech(raw: String): String {
        var t = raw
        while (true) {
            val start = t.indexOf(\"```\")
            if (start < 0) break
            val end = t.indexOf(\"```\", start + 3)
            if (end < 0) { t = t.removeRange(start, t.length); break }
            t = t.removeRange(start, end + 3)
        }
        t = t.replace(\"**\", \" \")
        t = t.replace(\"__\", \" \")
        t = t.replace(\"*\", \" \")
        t = t.replace(\"_\", \" \")
        t = t.replace(\"`\", \" \")
        t = t.replace(\"#\", \" \")
        t = t.replace(\"---\", \" \")
        val sb = StringBuilder(t.length)
        var prevSpace = false
        for (ch in t) {
            if (ch == ' ' || ch.code == 9 || ch.code == 13) {
                if (!prevSpace) sb.append(' ')
                prevSpace = true
            } else {
                sb.append(ch)
                prevSpace = false
            }
        }
        return sb.toString().trim()
    }

    private fun interruptSpeech"""

m = pat.search(s)
if m:
    s = s[:m.start()] + new + s[m.end():]
    p.write_text(s)
    print("strip fixed")
else:
    print("strip pattern missing", "stripForSpeech" in s)
