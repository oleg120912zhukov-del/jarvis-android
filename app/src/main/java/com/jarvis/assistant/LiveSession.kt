package com.jarvis.assistant

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

/**
 * Continuous Live listening loop for JARVIS voice mode.
 * Restarts recognition after results/errors while active.
 */
class LiveSession(
    private val context: Context,
    private val onPartial: (String) -> Unit,
    private val onFinal: (String) -> Unit,
    private val onRms: (Float) -> Unit,
    private val onStatus: (String) -> Unit,
) {
    private var recognizer: SpeechRecognizer? = null
    @Volatile var active = false
        private set
    private val handler = Handler(Looper.getMainLooper())

    fun start() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onStatus("Нет сервиса распознавания речи")
            return
        }
        active = true
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).also { sr ->
                sr.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {
                        onRms(((rmsdB + 2f) / 12f).coerceIn(0f, 1f))
                    }
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onError(error: Int) {
                        onRms(0f)
                        if (!active) return
                        if (error != SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                            handler.postDelayed({ if (active) listen() }, 450)
                        }
                    }
                    override fun onResults(results: Bundle?) {
                        onRms(0f)
                        val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                        if (text.isNotBlank()) onFinal(text)
                        if (active) handler.postDelayed({ if (active) listen() }, 600)
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        onPartial(partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty())
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
        }
        listen()
    }

    private fun listen() {
        if (!active) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try {
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            handler.postDelayed({ if (active) listen() }, 700)
        }
    }

    fun stop() {
        active = false
        try { recognizer?.cancel() } catch (_: Exception) {}
        onRms(0f)
        onPartial("")
    }

    fun destroy() {
        stop()
        try { recognizer?.destroy() } catch (_: Exception) {}
        recognizer = null
    }
}
