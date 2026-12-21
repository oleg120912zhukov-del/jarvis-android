package com.jarvis.assistant

import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsCallback
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsSupertonicModelConfig
import java.io.File

/**
 * One shared Supertonic 3 instance. Changing sid only changes GenerationConfig;
 * model files are copied from APK assets once and the native model is loaded once.
 */
internal class SupertonicTtsEngine(private val context: Context) {
    @Volatile private var tts: OfflineTts? = null

    @Synchronized
    private fun getTts(): OfflineTts {
        tts?.let { return it }
        val modelDir = File(context.filesDir, "supertonic-3")
        val required = listOf(
            "duration_predictor.int8.onnx",
            "text_encoder.int8.onnx",
            "vector_estimator.int8.onnx",
            "vocoder.int8.onnx",
            "tts.json",
            "unicode_indexer.bin",
            "voice.bin"
        )
        if (!required.all { File(modelDir, it).isFile && File(modelDir, it).length() > 0L }) {
            modelDir.deleteRecursively()
            check(modelDir.mkdirs()) { "Не удалось создать каталог модели Supertonic" }
            required.forEach { name ->
                context.assets.open("supertonic/$name").use { input ->
                    File(modelDir, name).outputStream().use { output -> input.copyTo(output) }
                }
            }
        }

        val supertonic = OfflineTtsSupertonicModelConfig.builder()
            .setDurationPredictor(File(modelDir, required[0]).absolutePath)
            .setTextEncoder(File(modelDir, required[1]).absolutePath)
            .setVectorEstimator(File(modelDir, required[2]).absolutePath)
            .setVocoder(File(modelDir, required[3]).absolutePath)
            .setTtsJson(File(modelDir, required[4]).absolutePath)
            .setUnicodeIndexer(File(modelDir, required[5]).absolutePath)
            .setVoiceStyle(File(modelDir, required[6]).absolutePath)
            .build()

        val model = OfflineTtsModelConfig.builder()
            .setSupertonic(supertonic)
            .setNumThreads(2)
            .setDebug(false)
            .build()
        val config = OfflineTtsConfig.builder().setModel(model).build()
        return OfflineTts(config).also { tts = it }
    }

    @Synchronized
    fun speak(text: String, speakerId: Int, speed: Float = 1.0f) {
        require(speakerId in listOf(1, 7, 8)) { "Неизвестный голос JARVIS" }
        val engine = getTts()
        val generation = GenerationConfig().apply {
            setSid(speakerId)
            setSpeed(speed.coerceIn(0.5f, 2.0f))
            setNumSteps(8)
            setExtra(mapOf("lang" to "ru"))
        }
        val audio = engine.generateWithConfigAndCallback(
            text,
            generation,
            object : OfflineTtsCallback {
                override fun invoke(samples: FloatArray): Int = 1
            }
        )
        val samples = audio.samples
        if (samples.isEmpty()) throw IllegalStateException("Supertonic не создал аудио")
        val pcm = ShortArray(samples.size) { index ->
            (samples[index].coerceIn(-1.0f, 1.0f) * 32767.0f).toInt().toShort()
        }
        val minBuffer = AudioTrack.getMinBufferSize(
            audio.sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        check(minBuffer > 0) { "Не удалось настроить аудиовыход" }
        val track = AudioTrack(
            AudioManager.STREAM_MUSIC,
            audio.sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minBuffer, 8192),
            AudioTrack.MODE_STREAM
        )
        try {
            track.play()
            var offset = 0
            while (offset < pcm.size) {
                val written = track.write(pcm, offset, pcm.size - offset)
                if (written < 0) throw IllegalStateException("Ошибка воспроизведения: $written")
                if (written == 0) Thread.sleep(10)
                else offset += written
            }
            while (track.playbackHeadPosition < pcm.size && track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                Thread.sleep(20)
            }
        } finally {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.stop()
            track.release()
        }
    }

    @Synchronized
    fun release() {
        tts?.release()
        tts = null
    }
}
