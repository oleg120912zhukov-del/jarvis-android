package com.jarvis.assistant

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.k2fsa.sherpa.onnx.GenerationConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsSupertonicModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Offline Supertonic 3 engine. One model instance is reused when the speaker changes. */
class SupertonicTtsEngine(context: Context) {
    private val appContext = context.applicationContext
    @Volatile private var engine: OfflineTts? = null
    private val lock = Any()

    suspend fun speak(text: String, speakerId: Int) {
        require(speakerId in listOf(1, 7, 8)) { "Неподдерживаемый Speaker ID" }
        val tts = withContext(Dispatchers.IO) { getOrCreate() }
        val config = GenerationConfig().apply {
            setSid(speakerId)
            setSpeed(1.0f)
            setNumSteps(5)
            setExtra(mapOf("lang" to "ru"))
        }
        val audio = withContext(Dispatchers.Default) { tts.generateWithConfig(text, config) }
        withContext(Dispatchers.IO) { play(audio.samples, audio.sampleRate) }
    }

    private fun getOrCreate(): OfflineTts {
        engine?.let { return it }
        synchronized(lock) {
            engine?.let { return it }
            val modelName = "sherpa-onnx-supertonic-3-tts-int8-2026-05-11"
            val modelDir = File(appContext.filesDir, modelName)
            if (!hasModelFiles(modelDir)) downloadAndExtract(modelName, modelDir)

            val supertonic = OfflineTtsSupertonicModelConfig.builder()
                .setDurationPredictor(File(modelDir, "duration_predictor.int8.onnx").absolutePath)
                .setTextEncoder(File(modelDir, "text_encoder.int8.onnx").absolutePath)
                .setVectorEstimator(File(modelDir, "vector_estimator.int8.onnx").absolutePath)
                .setVocoder(File(modelDir, "vocoder.int8.onnx").absolutePath)
                .setTtsJson(File(modelDir, "tts.json").absolutePath)
                .setUnicodeIndexer(File(modelDir, "unicode_indexer.bin").absolutePath)
                .setVoiceStyle(File(modelDir, "voice.bin").absolutePath)
                .build()
            val model = OfflineTtsModelConfig.builder()
                .setSupertonic(supertonic)
                .setNumThreads(2)
                .setDebug(false)
                .setProvider("cpu")
                .build()
            val config = OfflineTtsConfig.builder().setModel(model).build()
            return OfflineTts(config).also { engine = it }
        }
    }

    private fun hasModelFiles(dir: File): Boolean = listOf(
        "duration_predictor.int8.onnx", "text_encoder.int8.onnx",
        "vector_estimator.int8.onnx", "vocoder.int8.onnx",
        "tts.json", "unicode_indexer.bin", "voice.bin"
    ).all { File(dir, it).isFile && File(dir, it).length() > 0L }

    private fun downloadAndExtract(modelName: String, targetDir: File) {
        val url = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/$modelName.tar.bz2"
        val archive = File(appContext.cacheDir, "$modelName.tar.bz2")
        val staging = File(appContext.cacheDir, "$modelName-extract")
        targetDir.deleteRecursively()
        archive.parentFile?.mkdirs()
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 30_000
            readTimeout = 120_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "JARVIS-Android")
        }
        try {
            connection.connect()
            check(connection.responseCode in 200..299) {
                "Не удалось загрузить модель (HTTP ${connection.responseCode})"
            }
            connection.inputStream.use { input ->
                archive.outputStream().buffered().use { output -> input.copyTo(output) }
            }
        } finally {
            connection.disconnect()
        }

        staging.deleteRecursively()
        staging.mkdirs()
        try {
            BufferedInputStream(archive.inputStream()).use { fileInput ->
                BZip2CompressorInputStream(fileInput).use { bz2 ->
                    TarArchiveInputStream(bz2).use { tar ->
                        while (true) {
                            val entry = tar.nextTarEntry ?: break
                            if (!entry.isFile) continue
                            val output = File(staging, entry.name).canonicalFile
                            require(output.path.startsWith(staging.canonicalPath + File.separator)) {
                                "Недопустимый путь в архиве модели"
                            }
                            output.parentFile?.mkdirs()
                            output.outputStream().buffered().use { tar.copyTo(it) }
                        }
                    }
                }
            }
            val nested = File(staging, modelName)
            val source = if (hasModelFiles(nested)) nested else staging
            check(hasModelFiles(source)) { "В архиве отсутствуют файлы Supertonic 3" }
            check(source.copyRecursively(targetDir, overwrite = true)) {
                "Не удалось сохранить модель Supertonic 3"
            }
        } finally {
            archive.delete()
            staging.deleteRecursively()
        }
    }

    private fun play(samples: FloatArray, sampleRate: Int) {
        val minBuffer = AudioTrack.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        require(minBuffer > 0) { "Не удалось подготовить аудиовыход" }
        val pcm = ShortArray(samples.size) { i ->
            (samples[i].coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuffer, pcm.size * 2))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            check(track.write(pcm, 0, pcm.size) >= 0) { "Не удалось передать звук на воспроизведение" }
            track.play()
            while (track.playState == AudioTrack.PLAYSTATE_PLAYING &&
                track.playbackHeadPosition < pcm.size
            ) Thread.sleep(20)
        } finally {
            track.stop()
            track.release()
        }
    }

    fun release() {
        synchronized(lock) {
            engine?.release()
            engine = null
        }
    }
}
