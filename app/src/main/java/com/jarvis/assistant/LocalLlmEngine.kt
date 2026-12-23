package com.jarvis.assistant

import android.content.Context
import dev.ffmpegkit.llama.Llama
import dev.ffmpegkit.llama.LlamaConfig
import dev.ffmpegkit.llama.LlamaModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Optional on-device GGUF inference. Model weights are downloaded separately
 * and remain in app-private external files; no cloud/API key is used in Local mode.
 */
internal class LocalLlmEngine(context: Context) {
    private val modelFile = LocalModelDownload.modelFile(context)
    private val inferenceMutex = Mutex()

    @Volatile
    private var loaded: LlamaModel? = null

    suspend fun reply(messages: List<Pair<String, String>>): String =
        inferenceMutex.withLock {
            withContext(Dispatchers.IO) {
                check(modelFile.isFile && modelFile.length() >= LocalModelDownload.MIN_MODEL_BYTES) {
                    "Локальная модель не найдена или загружена не полностью. Открой JARVIS и дождись окончания загрузки Qwen."
                }

                val model = loaded ?: Llama.loadModel(
                    modelPath = modelFile.absolutePath,
                    config = LlamaConfig(
                        contextSize = 2048,
                        threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4),
                        gpuLayers = 0
                    )
                ).also { loaded = it }

                val transcript = messages.takeLast(8).joinToString("\n") { (role, content) ->
                    (if (role == "user") "Пользователь" else "JARVIS") + ": " + content.take(1800)
                }
                val system = """
                    Ты JARVIS — русскоязычный помощник Android. Отвечай кратко и честно.
                    Ты работаешь локально, без доступа к интернету и облачным сервисам.
                    Если пользователь просит выполнить действие на телефоне, верни только JSON:
                    {"tool":"ИМЯ_ИНСТРУМЕНТА","arguments":{...}}
                    Разрешённые инструменты:
                    launch_installed_app: {"app_name":"точное имя приложения"}
                    open_settings: {"section":"main|bluetooth|internet|display|sound|battery"}
                    media_volume: {"direction":"up|down"}
                    search_youtube: {"query":"текст"}
                    prepare_message_share: {"message":"текст"}
                    prepare_telegram_message: {"message":"текст"}
                    prepare_whatsapp_message: {"message":"текст"}
                    read_screen: {} — прочитать доступный текст текущего экрана (не читает поля ввода и пароли).
                    search_contacts: {"query":"имя"}
                    open_contact_dialer: {"query":"имя"}
                    Для обычного вопроса верни только JSON: {"reply":"ответ"}.
                    Не выдумывай результат действия. Не утверждай, что действие выполнено до результата инструмента.
                    Никогда не инициируй отправку сообщения или вызов самостоятельно: открывай только черновик/номеронабиратель, подтверждение остаётся пользователю.
                """.trimIndent()

                val result = Llama.complete(
                    model = model,
                    prompt = transcript,
                    systemPrompt = system,
                    maxTokens = 256
                )
                result.text.trim()
            }
        }

    fun release() {
        loaded?.let(Llama::releaseModel)
        loaded = null
    }
}
