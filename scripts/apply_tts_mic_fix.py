#!/usr/bin/env python3
"""Aggressive TTS punctuation strip + silence mic beeps."""
from pathlib import Path
import re

p = Path("app/src/main/java/com/jarvis/assistant/MainActivity.kt")
s = p.read_text()
if len(s) < 1000:
    raise SystemExit("MainActivity missing")

# 1) stripForSpeech
pat_strip = re.compile(
    r"    private fun stripForSpeech\(raw: String\): String \{.*?\n    \}\n",
    re.DOTALL,
)
new_strip = r"""    private fun stripForSpeech(raw: String): String {
        var t = raw
        while (true) {
            val start = t.indexOf("```")
            if (start < 0) break
            val end = t.indexOf("```", start + 3)
            if (end < 0) { t = t.removeRange(start, t.length); break }
            t = t.removeRange(start, end + 3)
        }
        t = t.replace("**", " ")
        t = t.replace("__", " ")
        t = t.replace("`", " ")
        t = t.replace("#", " ")
        val out = StringBuilder(t.length)
        var prevSpace = false
        for (ch in t) {
            val code = ch.code
            val isDash = ch == '-' || code == 0x2013 || code == 0x2014
            val isNl = code == 10
            val keep = ch.isLetterOrDigit() || ch == '.' || isDash || isNl || ch == ' '
            if (!keep) {
                if (!prevSpace) out.append(' ')
                prevSpace = true
                continue
            }
            if (ch == ' ' || isNl) {
                if (!prevSpace) out.append(if (isNl) ch else ' ')
                prevSpace = true
            } else {
                out.append(ch)
                prevSpace = false
            }
        }
        return out.toString().trim()
    }

"""
m = pat_strip.search(s)
if m:
    s = s[:m.start()] + new_strip + s[m.end():]
    print("stripForSpeech updated")
else:
    print("WARN stripForSpeech not found")

# 2) Remove ToneGenerator
if "ToneGenerator" in s:
    s = re.sub(
        r"\s*try \{\s*val tg = android\.media\.ToneGenerator[\s\S]*?catch \(_: Exception\) \{\}\s*",
        "\n",
        s,
        count=3,
    )
    print("removed ToneGenerator", s.count("ToneGenerator"))
else:
    print("no ToneGenerator")

# 2b) Clean leftovers from partial ToneGenerator removal
s = re.sub(
    r"voiceMode = true\s*\}, 300\)\s*\} catch \(_: Exception\) \{\}\s*",
    "voiceMode = true\n",
    s,
)
s = re.sub(
    r"voiceMode = true\n\}, 300\)\n\s*\} catch \(_: Exception\) \{\}\n",
    "voiceMode = true\n",
    s,
)

# 3) withMutedBeep once
if s.count("fun withMutedBeep") == 0:
    helper = r"""    private fun withMutedBeep(block: () -> Unit) {
        val am = try { getSystemService(AUDIO_SERVICE) as android.media.AudioManager } catch (_: Exception) { null }
        val streams = intArrayOf(
            android.media.AudioManager.STREAM_SYSTEM,
            android.media.AudioManager.STREAM_NOTIFICATION,
            android.media.AudioManager.STREAM_RING,
            android.media.AudioManager.STREAM_MUSIC,
            android.media.AudioManager.STREAM_ALARM
        )
        val saved = IntArray(streams.size) { -1 }
        if (am != null) {
            for (i in streams.indices) {
                try {
                    saved[i] = am.getStreamVolume(streams[i])
                    am.setStreamVolume(streams[i], 0, 0)
                } catch (_: Exception) {}
            }
        }
        try { block() } finally {
            android.os.Handler(mainLooper).postDelayed({
                if (am != null) {
                    for (i in streams.indices) {
                        try { if (saved[i] >= 0) am.setStreamVolume(streams[i], saved[i], 0) } catch (_: Exception) {}
                    }
                }
            }, 900)
        }
    }

"""
    anchor = "    private fun resumeVoiceListening"
    if anchor in s:
        s = s.replace(anchor, helper + anchor, 1)
        print("added withMutedBeep")
    else:
        s = s.replace("    private fun stopVoice", helper + "    private fun stopVoice", 1)
        print("added withMutedBeep before stop")
elif s.count("fun withMutedBeep") > 1:
    parts = s.split("    private fun withMutedBeep(block: () -> Unit)")
    if len(parts) > 2:
        first_body_end = parts[1].find("    private fun ")
        kept = parts[0] + "    private fun withMutedBeep(block: () -> Unit)" + parts[1][:first_body_end]
        rest = "".join(parts[2:])
        idx = rest.find("    private fun ")
        if idx >= 0:
            rest = rest[idx:]
        s = kept + rest
        print("deduped withMutedBeep")

# 4) Replace resumeVoiceListening body
pat_resume = re.compile(
    r"    private fun resumeVoiceListening\(\) \{.*?\n    \}\n\n    private fun stopVoice",
    re.DOTALL,
)
new_resume = r"""    private fun resumeVoiceListening() {
        if (!voiceMode || avatarSpeaking) return
        val sr = recognizer ?: return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1200L)
        }
        try {
            withMutedBeep { sr.startListening(intent) }
        } catch (_: Exception) {
            android.os.Handler(mainLooper).postDelayed({
                if (voiceMode && !avatarSpeaking) resumeVoiceListening()
            }, 800)
        }
    }

    private fun stopVoice"""
m = pat_resume.search(s)
if m:
    s = s[:m.start()] + new_resume + s[m.end():]
    print("resume updated")
else:
    print("WARN resume not found")

# 5) Wrap bare startListening
s = s.replace(
    "try { sr.startListening(intent) } catch (e: Exception)",
    "try { withMutedBeep { sr.startListening(intent) } } catch (e: Exception)",
)
s = s.replace(
    "try { sr.startListening(intent) } catch (_: Exception)",
    "try { withMutedBeep { sr.startListening(intent) } } catch (_: Exception)",
)
while "withMutedBeep { withMutedBeep {" in s:
    s = s.replace(
        "withMutedBeep { withMutedBeep { sr.startListening(intent) } }",
        "withMutedBeep { sr.startListening(intent) }",
    )

p.write_text(s)
print("done", len(s), "Tone", s.count("ToneGenerator"), "mute", s.count("fun withMutedBeep"))
