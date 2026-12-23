#!/usr/bin/env python3
from pathlib import Path
p = Path("app/src/main/java/com/jarvis/assistant/MainActivity.kt")
s = p.read_text()
old = 'VoiceModeScreen(UiPrefs.wall(this@MainActivity), voiceRms, avatarSpeaking || voiceRms > 0.12f, voicePartial, continuous = true, statusLine = if (avatarSpeaking) "Говорю…" else if (voicePartial.isNotBlank()) voicePartial else "Live · слушаю") { stopVoice() }'
new = """VoiceModeScreen(
                            wall = UiPrefs.wall(this@MainActivity),
                            amplitude = voiceRms,
                            speaking = avatarSpeaking,
                            partial = voicePartial,
                            continuous = true,
                            statusLine = when {
                                avatarSpeaking -> "Говорю…"
                                voicePartial.isNotBlank() -> voicePartial
                                else -> "Live · слушаю"
                            },
                            onInterrupt = { interruptSpeech() },
                            onExit = { stopVoice() }
                        )"""
if old in s:
    p.write_text(s.replace(old, new))
    print("VMS fixed")
else:
    print("VMS already ok or missing", "onInterrupt" in s)
