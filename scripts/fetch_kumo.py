#!/usr/bin/env python3
"""Fetch exact Kumo mascot sources from Expressive Launcher (MIT) and adapt packages."""
import pathlib
import urllib.request

ROOT = pathlib.Path("app/src/main/java/com/jarvis/assistant/ui/kumo")
ROOT.mkdir(parents=True, exist_ok=True)

BASE = "https://raw.githubusercontent.com/kotlalipopus/expressive-launcher/main/app/src/main/java/com/example/expressivelauncher"

def fetch(path: str) -> str:
    url = f"{BASE}/{path}"
    print("fetch", url)
    with urllib.request.urlopen(url, timeout=30) as r:
        return r.read().decode("utf-8")

emotion = fetch("ai/MascotEmotion.kt")
emotion = emotion.replace(
    "package com.example.expressivelauncher.ai",
    "package com.jarvis.assistant.ui.kumo",
)
(ROOT / "MascotEmotion.kt").write_text(emotion)
print("MascotEmotion", len(emotion))

char = fetch("ui/assistant/MascotCharacter.kt")
char = char.replace("package com.example.expressivelauncher.ui.assistant", "package com.jarvis.assistant.ui.kumo")
char = char.replace("import com.example.expressivelauncher.ai.", "import com.jarvis.assistant.ui.kumo.")
char = char.replace("import com.example.expressivelauncher.data.AiCharacterStyle\n", "")
char = char.replace("import com.example.expressivelauncher.ui.LocalHaptics\n", "")
char = char.replace("import com.example.expressivelauncher.ui.components.HapticGroup\n", "")
char = char.replace("import com.example.expressivelauncher.ui.components.HapticKind\n", "")
char = char.replace("import com.example.expressivelauncher.ui.theme.accentColors\n", "")
char = char.replace("@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)\n\n", "")
char = char.replace("    val haptics = LocalHaptics.current\n", "")
char = char.replace("                haptics.play(HapticKind.CLICK, HapticGroup.TOUCH)\n", "")
char = char.replace("    val ac = accentColors()\n", "    val ac = cs\n")
char = char.replace("ac.panel", "cs.surface")
char = char.replace("ac.field", "cs.surfaceVariant")

if "import com.materialkolor.hct.Hct" in char:
    char = char.replace("import com.materialkolor.hct.Hct\n", "")
    stub = '''
private object Hct {
    fun fromInt(argb: Int): HctVal = HctVal(argb)
    fun from(hue: Double, chroma: Double, tone: Double): HctVal {
        val h = ((hue % 360.0) + 360.0) % 360.0
        val s = (chroma / 100.0).coerceIn(0.0, 1.0).toFloat()
        val v = (tone / 100.0).coerceIn(0.0, 1.0).toFloat()
        val c = android.graphics.Color.HSVToColor(floatArrayOf(h.toFloat(), s, v))
        return HctVal(c)
    }
}
private class HctVal(private val argb: Int) {
    val hue: Double get() {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(argb, hsv)
        return hsv[0].toDouble()
    }
    val chroma: Double get() {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(argb, hsv)
        return (hsv[1] * 60.0)
    }
    val tone: Double get() {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(argb, hsv)
        return (hsv[2] * 100.0)
    }
    fun toInt(): Int = argb
}
'''
    lines = char.split("\n")
    last = 0
    for i, l in enumerate(lines):
        if l.startswith("import "):
            last = i
    lines.insert(last + 1, stub)
    char = "\n".join(lines)

(ROOT / "MascotCharacter.kt").write_text(char)
print("MascotCharacter", len(char))

style = "package com.jarvis.assistant.ui.kumo\n\nenum class AiCharacterStyle { CLASSIC_BLUE, DYNAMIC }\n"
(ROOT / "AiCharacterStyle.kt").write_text(style)
print("done")
