import pathlib
p = pathlib.Path("app/src/main/java/com/jarvis/assistant/MainActivity.kt")
s = p.read_text()
if s.strip() == "PLACEHOLDER" or len(s) < 1000:
    raise SystemExit("MainActivity is still placeholder - abort")

old_speak = """    private fun speakAnswer(text: String, speakerId: Int) {
        avatarSpeaking = true
        ttsExecutor.execute {
            try { supertonicEngine.speak(text, speakerId, UiPrefs.ttsSpeed(this)) }
            catch (e: Exception) {
                val detail = e.message ?: "неизвестная ошибка"
                runOnUiThread {
                    statusText = "Supertonic 3 недоступен: $detail"
                    if (ttsReady) {
                        textToSpeech?.setSpeechRate(UiPrefs.ttsSpeed(this))
                        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis-answer-fallback")
                    }
                }
            } finally { runOnUiThread { avatarSpeaking = false } }
        }
    }"""

new_speak = """    private fun speakAnswer(text: String, speakerId: Int) {
        if (text.isBlank()) return
        avatarSpeaking = true
        ttsExecutor.execute {
            try {
                val latch = java.util.concurrent.CountDownLatch(1)
                var usedSystem = false
                if (ttsReady) {
                    runOnUiThread {
                        try {
                            textToSpeech?.setSpeechRate(UiPrefs.ttsSpeed(this@MainActivity).coerceIn(0.5f, 2f))
                            textToSpeech?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                                override fun onStart(utteranceId: String?) {}
                                override fun onDone(utteranceId: String?) { latch.countDown() }
                                @Deprecated("Deprecated in Java")
                                override fun onError(utteranceId: String?) { latch.countDown() }
                            })
                            val ok = textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis-answer")
                            usedSystem = ok == TextToSpeech.SUCCESS
                            if (!usedSystem) latch.countDown()
                        } catch (_: Throwable) { latch.countDown() }
                    }
                    latch.await(90, java.util.concurrent.TimeUnit.SECONDS)
                }
            } catch (_: Throwable) {
            } finally {
                runOnUiThread {
                    avatarSpeaking = false
                    if (voiceMode) {
                        android.os.Handler(mainLooper).postDelayed({
                            if (voiceMode) resumeVoiceListening()
                        }, 350)
                    }
                }
            }
        }
    }"""

if old_speak in s:
    s = s.replace(old_speak, new_speak)
    print("patched speakAnswer")
else:
    print("speakAnswer pattern missing")

s = s.replace(
    'override fun onError(error: Int) { voiceMode = false; voiceRms = 0f; autoSubmitVoice = false; if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT) statusText = "Ошибка распознавания ($error)" }',
    'override fun onError(error: Int) { voiceRms = 0f; if (voiceMode) { android.os.Handler(mainLooper).postDelayed({ if (voiceMode) resumeVoiceListening() }, 500) } else { autoSubmitVoice = false }; if (error != SpeechRecognizer.ERROR_NO_MATCH && error != SpeechRecognizer.ERROR_SPEECH_TIMEOUT && error != SpeechRecognizer.ERROR_CLIENT) statusText = "Ошибка распознавания ($error)" }'
)
s = s.replace(
    'override fun onResults(results: Bundle?) { voiceMode = false; voiceRms = 0f; recognizedText = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty() }',
    'override fun onResults(results: Bundle?) { voiceRms = 0f; recognizedText = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty(); autoSubmitVoice = true }'
)
s = s.replace(
    'VoiceModeScreen(UiPrefs.wall(this@MainActivity), voiceRms, avatarSpeaking || voiceRms > 0.12f, voicePartial) { stopVoice() }',
    'VoiceModeScreen(UiPrefs.wall(this@MainActivity), voiceRms, avatarSpeaking || voiceRms > 0.12f, voicePartial, continuous = true, statusLine = if (avatarSpeaking) "Говорю…" else if (voicePartial.isNotBlank()) voicePartial else "Live · слушаю") { stopVoice() }'
)

if "fun resumeVoiceListening" not in s:
    s = s.replace(
        "    private fun stopVoice() {",
        """    private fun resumeVoiceListening() {
        if (!voiceMode || avatarSpeaking) return
        val sr = recognizer ?: return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try { sr.startListening(intent) } catch (_: Exception) {
            android.os.Handler(mainLooper).postDelayed({ if (voiceMode && !avatarSpeaking) resumeVoiceListening() }, 800)
        }
    }

    private fun stopVoice() {"""
    )
    print("added resumeVoiceListening")

p.write_text(s)
print("done", len(s))
