#!/usr/bin/env python3
"""Nova rebrand + interrupt + clean TTS + quiet continuous mic."""
import pathlib
import re

p = pathlib.Path("app/src/main/java/com/jarvis/assistant/MainActivity.kt")
s = p.read_text()
if s.strip() == "PLACEHOLDER" or len(s) < 1000:
    raise SystemExit("MainActivity placeholder")

replacements = [
    ('Text("JARVIS"', 'Text("Nova"'),
    ('"Привет. Я JARVIS."', '"Привет. Я Nova."'),
    ('"JARVIS думает…"', '"Nova думает…"'),
    ('"JARVIS назначен системным помощником Android"',
     '"Nova назначена системным помощником Android"'),
    ('"JARVIS пока не назначен. Подтверди выбор в настройках помощника Android."',
     '"Nova пока не назначена. Подтверди выбор в настройках помощника Android."'),
    ('"Подключение JARVIS не настроено.', '"Подключение Nova не настроено.'),
    ('title = { Text("Клиентский токен JARVIS") }',
     'title = { Text("Клиентский токен Nova") }'),
    ('"Открыл системный экран назначения JARVIS помощником Android. Подтверди выбор в системном окне; пока ты не подтвердил, JARVIS ещё не назначен."',
     '"Открыл системный экран назначения Nova помощником Android. Подтверди выбор в системном окне; пока ты не подтвердил, Nova ещё не назначена."'),
    ('"JARVIS уже выбран системным помощником"',
     '"Nova уже выбрана системным помощником"'),
    ('"Ожидаю подтверждения выбора JARVIS в системном окне"',
     '"Ожидаю подтверждения выбора Nova в системном окне"'),
]
for a, b in replacements:
    if a in s:
        s = s.replace(a, b)
        print("renamed:", a[:48])

speak_pat = re.compile(
    r'    private fun speakAnswer\(text: String, speakerId: Int\) \{.*?\n    \}\n',
    re.DOTALL,
)
new_speak = r'''    private fun stripForSpeech(raw: String): String {
        var t = raw
        t = t.replace(Regex("```[\\s\\S]*?```"), " ")
        t = t.replace(Regex("`([^`]+)`"), "$1")
        t = t.replace(Regex("\\*\\*([^*]+)\\*\\*"), "$1")
        t = t.replace(Regex("\\*([^*]+)\\*"), "$1")
        t = t.replace(Regex("_{1,2}([^_]+)_{1,2}"), "$1")
        t = t.replace(Regex("^#{1,6}\\s*", RegexOption.MULTILINE), "")
        t = t.replace(Regex("^\\s*[-*]\\s+", RegexOption.MULTILINE), "")
        t = t.replace(Regex("^\\s*\\d+\\.\\s+", RegexOption.MULTILINE), "")
        t = t.replace("---", " ")
        t = t.replace("***", " ")
        t = t.replace("**", " ")
        t = t.replace("*", " ")
        t = t.replace("#", " ")
        t = t.replace(Regex("\\s{2,}"), " ")
        return t.trim()
    }

    private fun interruptSpeech() {
        try { textToSpeech?.stop() } catch (_: Throwable) {}
        avatarSpeaking = false
        if (voiceMode) {
            android.os.Handler(mainLooper).postDelayed({
                if (voiceMode && !avatarSpeaking) resumeVoiceListening()
            }, 200)
        }
    }

    private fun speakAnswer(text: String, speakerId: Int) {
        val clean = stripForSpeech(text)
        if (clean.isBlank()) {
            if (voiceMode) {
                android.os.Handler(mainLooper).postDelayed({
                    if (voiceMode) resumeVoiceListening()
                }, 300)
            }
            return
        }
        avatarSpeaking = true
        try { recognizer?.stopListening() } catch (_: Exception) {}
        ttsExecutor.execute {
            try {
                val latch = java.util.concurrent.CountDownLatch(1)
                if (ttsReady) {
                    runOnUiThread {
                        try {
                            textToSpeech?.setSpeechRate(
                                UiPrefs.ttsSpeed(this@MainActivity).coerceIn(0.5f, 2f)
                            )
                            textToSpeech?.setOnUtteranceProgressListener(
                                object : android.speech.tts.UtteranceProgressListener() {
                                    override fun onStart(utteranceId: String?) {}
                                    override fun onDone(utteranceId: String?) { latch.countDown() }
                                    @Deprecated("Deprecated in Java")
                                    override fun onError(utteranceId: String?) { latch.countDown() }
                                }
                            )
                            val ok = textToSpeech?.speak(
                                clean, TextToSpeech.QUEUE_FLUSH, null, "nova-answer"
                            )
                            if (ok != TextToSpeech.SUCCESS) latch.countDown()
                        } catch (_: Throwable) {
                            latch.countDown()
                        }
                    }
                    latch.await(90, java.util.concurrent.TimeUnit.SECONDS)
                }
            } catch (_: Throwable) {
            } finally {
                runOnUiThread {
                    avatarSpeaking = false
                    if (voiceMode) {
                        android.os.Handler(mainLooper).postDelayed({
                            if (voiceMode && !avatarSpeaking) resumeVoiceListening()
                        }, 350)
                    }
                }
            }
        }
    }

'''
if speak_pat.search(s):
    s = speak_pat.sub(new_speak, s, count=1)
    print("replaced speakAnswer + strip + interrupt")
else:
    print("WARN: speakAnswer not found")

if "fun resumeVoiceListening" not in s:
    s = s.replace(
        "    private fun stopVoice() {",
        """    private fun resumeVoiceListening() {
        if (!voiceMode || avatarSpeaking) return
        val sr = recognizer ?: return
        try {
            val am = getSystemService(AUDIO_SERVICE) as android.media.AudioManager
            am.adjustStreamVolume(android.media.AudioManager.STREAM_NOTIFICATION, android.media.AudioManager.ADJUST_MUTE, 0)
            am.adjustStreamVolume(android.media.AudioManager.STREAM_SYSTEM, android.media.AudioManager.ADJUST_MUTE, 0)
        } catch (_: Exception) {}
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try { sr.startListening(intent) } catch (_: Exception) {
            android.os.Handler(mainLooper).postDelayed({
                if (voiceMode && !avatarSpeaking) resumeVoiceListening()
            }, 800)
        }
        android.os.Handler(mainLooper).postDelayed({
            try {
                val am = getSystemService(AUDIO_SERVICE) as android.media.AudioManager
                am.adjustStreamVolume(android.media.AudioManager.STREAM_NOTIFICATION, android.media.AudioManager.ADJUST_UNMUTE, 0)
                am.adjustStreamVolume(android.media.AudioManager.STREAM_SYSTEM, android.media.AudioManager.ADJUST_UNMUTE, 0)
            } catch (_: Exception) {}
        }, 600)
    }

    private fun stopVoice() {""",
    )
    print("added resumeVoiceListening")

vms_pat = re.compile(r"VoiceModeScreen\([^)]*\)\s*\{\s*stopVoice\(\)\s*\}")
vms_new = """VoiceModeScreen(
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
if vms_pat.search(s):
    s = vms_pat.sub(vms_new, s, count=1)
    print("VoiceModeScreen wired")
else:
    print("WARN: VoiceModeScreen pattern mismatch")

if "ToneGenerator" not in s:
    s = s.replace(
        "        voiceMode = true\n",
        """        voiceMode = true
        try {
            val tg = android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC, 60)
            tg.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 120)
            android.os.Handler(mainLooper).postDelayed({ try { tg.release() } catch (_: Exception) {} }, 300)
        } catch (_: Exception) {}
""",
        1,
    )
    print("mic start tone")

s = s.replace(
    'override fun onError(error: Int) { voiceMode = false; voiceRms = 0f; autoSubmitVoice = false; if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT) statusText = "Ошибка распознавания ($error)" }',
    'override fun onError(error: Int) { voiceRms = 0f; if (voiceMode) { android.os.Handler(mainLooper).postDelayed({ if (voiceMode && !avatarSpeaking) resumeVoiceListening() }, 400) } else { autoSubmitVoice = false }; if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT && error != SpeechRecognizer.ERROR_CLIENT) statusText = "Ошибка распознавания ($error)" }',
)
s = s.replace(
    'override fun onResults(results: Bundle?) { voiceMode = false; voiceRms = 0f; recognizedText = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty() }',
    'override fun onResults(results: Bundle?) { voiceRms = 0f; recognizedText = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty(); autoSubmitVoice = true }',
)

p.write_text(s)
print("nova patch done", len(s))
