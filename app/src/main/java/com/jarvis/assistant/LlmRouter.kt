package com.jarvis.assistant

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Central brain of Nova.
 *
 * Routing modes:
 * - HYBRID  → try cloud providers in order, fall back to local model
 * - CLOUD   → only cloud (fails if no key / no network)
 * - LOCAL   → only on-device GGUF model
 *
 * Cloud order (when keys present):
 *   1. Groq   (fast, primary)
 *   2. Gemini (backup)
 *   3. GigaChat
 *   4. Custom OpenAI-compatible server
 */
class LlmRouter(
    private val context: Context,
    private val keyStore: AiKeyStore,
    private val localEngine: LocalLlmEngine
) {
    var routingMode: RoutingMode = RoutingMode.HYBRID
    var preferCloud: Boolean = true
    var useAiModel: Boolean = true

    private val defaultSystemPrompt = """
        Ты Nova — умный русскоязычный голосовой ассистент на Android.
        Отвечай кратко, по делу и дружелюбно. Обращайся на «ты», если пользователь не просит иначе.
        Если нужно выполнить действие на телефоне — верни только JSON вида:
        {"tool":"ИМЯ","arguments":{...}}
        Иначе отвечай обычным текстом.
        Не выдумывай, что действие уже выполнено.
    """.trimIndent()

    /**
     * Main entry point. Call from a coroutine (IO dispatcher preferred).
     */
    suspend fun generate(
        messages: List<Pair<String, String>>,
        systemPrompt: String = defaultSystemPrompt
    ): LlmReply = withContext(Dispatchers.IO) {
        if (!useAiModel) {
            return@withContext LlmReply(
                text = "Режим ИИ выключен. Включи «Использовать ИИ-модель» в настройках.",
                providerUsed = "none"
            )
        }

        val keys = keyStore.load()
        val hasNetwork = isOnline()

        when (routingMode) {
            RoutingMode.LOCAL -> {
                return@withContext callLocal(messages)
            }
            RoutingMode.CLOUD -> {
                if (!hasNetwork) throw IllegalStateException("Нет сети. Переключись в Гибрид или Локально.")
                return@withContext callCloudChain(keys, messages, systemPrompt)
            }
            RoutingMode.HYBRID -> {
                if (preferCloud && hasNetwork) {
                    try {
                        return@withContext callCloudChain(keys, messages, systemPrompt)
                    } catch (e: Exception) {
                        // fall through to local
                    }
                }
                // Local fallback
                return@withContext try {
                    callLocal(messages)
                } catch (localError: Exception) {
                    if (hasNetwork) {
                        callCloudChain(keys, messages, systemPrompt)
                    } else {
                        throw IllegalStateException(
                            "Нет ни облака, ни локальной модели. " +
                            "Добавь API-ключ или скачай локальную модель. " +
                            "(${localError.message})"
                        )
                    }
                }
            }
        }
    }

    private fun callCloudChain(
        keys: AiKeys,
        messages: List<Pair<String, String>>,
        system: String
    ): LlmReply {
        val errors = mutableListOf<String>()

        if (keys.groq.isNotBlank()) {
            try {
                val text = CloudProviders.callGroq(keys.groq, messages, system)
                return LlmReply(text, "Groq")
            } catch (e: Exception) {
                errors += "Groq: ${e.message}"
            }
        }

        if (keys.gemini.isNotBlank()) {
            try {
                val text = CloudProviders.callGemini(keys.gemini, messages, system)
                return LlmReply(text, "Gemini")
            } catch (e: Exception) {
                errors += "Gemini: ${e.message}"
            }
        }

        if (keys.gigachat.isNotBlank()) {
            try {
                val text = CloudProviders.callGigaChat(keys.gigachat, messages, system)
                return LlmReply(text, "GigaChat")
            } catch (e: Exception) {
                errors += "GigaChat: ${e.message}"
            }
        }

        if (keys.customUrl.isNotBlank()) {
            try {
                val text = CloudProviders.callCustom(keys.customUrl, keys.customKey, messages, system)
                return LlmReply(text, "Custom")
            } catch (e: Exception) {
                errors += "Custom: ${e.message}"
            }
        }

        val msg = if (errors.isEmpty()) {
            "Нет ни одного настроенного облачного ключа. Добавь Groq / Gemini / GigaChat в настройках."
        } else {
            "Все облачные провайдеры недоступны:\n" + errors.joinToString("\n")
        }
        throw IllegalStateException(msg)
    }

    private suspend fun callLocal(messages: List<Pair<String, String>>): LlmReply {
        val text = localEngine.reply(messages)
        return LlmReply(text = text, providerUsed = "Local", isLocal = true)
    }

    private fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
               caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    fun availableProviders(): List<AiProvider> {
        val keys = keyStore.load()
        return buildList {
            if (keys.groq.isNotBlank()) add(AiProvider.GROQ)
            if (keys.gemini.isNotBlank()) add(AiProvider.GEMINI)
            if (keys.gigachat.isNotBlank()) add(AiProvider.GIGACHAT)
            if (keys.customUrl.isNotBlank()) add(AiProvider.CUSTOM)
        }
    }
}
