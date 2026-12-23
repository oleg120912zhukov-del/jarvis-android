#!/usr/bin/env python3
"""Disable volume muting around mic."""
from pathlib import Path
import re

p = Path("app/src/main/java/com/jarvis/assistant/MainActivity.kt")
s = p.read_text()

pat = re.compile(
    r"    private fun withMutedBeep\(block: \(\) -> Unit\) \{.*?\n    \}\n",
    re.DOTALL,
)
new = r"""    private fun withMutedBeep(block: () -> Unit) {
        block()
    }

"""
m = pat.search(s)
if m:
    s = s[:m.start()] + new + s[m.end():]
    print("unmuted withMutedBeep")
else:
    print("withMutedBeep not found (ok)")

p.write_text(s)
print("done")
