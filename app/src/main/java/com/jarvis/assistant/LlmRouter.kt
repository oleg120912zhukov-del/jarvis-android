package com.jarvis.assistant

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

data class RouterMessage(val role: String, val content: String)

data class RouterResult(
    val reply: String,
    val provider: LlmProvider,
    val model: String? = null,
    val toolCalls: List<AgentToolCall> = emptyList()
)

/**
 * Hybrid router: tries cloud providers in order, then falls back to local model.
 * Order for Hybrid/Cloud: Groq → Gemini → GigaChat → Local.
 */
class LlmRouter(
    private val context: Context,
    private val keysStore: ApiKeysStore,
    private val localEngine: LocalLlmEngine,
    private val backendUrl: String = "https://jarvis-gpt-backend.onrender.com",
    private val backendTokenProvider: () -> String?
) {
    private val gigaChatToken = AtomicReference<Pair<String, Long>?>(null) // token to expiryMillis

    suspend fun chat(
        messages: List<RouterMessage>,
        memories: List<MemoryEntry> = emptyList(),
        toolResults: List<AgentToolResult> = emptyList()
    ): RouterResult = withContext(Dispatchers.IO) {
        val mode = keysStore.getRoutingMode()

        when (mode) {
            RoutingMode.LOCAL -> {
                return@withContext callLocal(messages)
            }
            RoutingMode.CLOUD, RoutingMode.HYBRID -> {
                val order = keysStore.getProviderOrder()
                val errors = mutableListOf<String>()

                for (provider in order) {
                    val key = keysStore.loadKey(provider)
                    if (key.isNullOrBlank()) {
                        errors += "${provider.displayName}: ключ не задан"
                        continue
                    }
                    try {
                        val result = when (provider) {
                            LlmProvider.GROQ -> callOpenAiCompatible(
                                baseUrl = "https://api.groq.com/openai/v1",
                                apiKey = key,
                                model = "llama-3.3-70b-versatile",
                                messages = messages,
                                memories = memories,
                                toolResults = toolResults,
                                provider = provider
                            )
                            LlmProvider.GEMINI -> callOpenAiCompatible(
                                baseUrl = "https://generativelanguage.googleapis.com/v1beta/openai",
                                apiKey = key,
                                model = "gemini-2.0-flash",
                                messages = messages,
                                memories = memories,
                                toolResults = toolResults,
                                provider = provider
                            )
                            LlmProvider.GIGACHAT -> callGigaChat(
                                authKey = key,
                                messages = messages,
                                memories = memories,
                                toolResults = toolResults
                            )
                            else -> continue
                        }
                        return@withContext result
                    } catch (e: Exception) {
                        Log.w("LlmRouter", "${provider.displayName} failed: ${e.message}")
                        errors += "${provider.displayName}: ${e.message?.take(120) ?: "ошибка"}"
                    }
                }

                // Optional: try the existing JARVIS backend as last cloud chance
                val backendToken = backendTokenProvider()
                if (!backendToken.isNullOrBlank()) {
                    try {
                        return@withContext callBackend(messages, memories, toolResults, backendToken)
                    } catch (e: Exception) {
                        errors += "JARVIS-сервер: ${e.message?.take(80)}"
                    }
                }

                if (mode == RoutingMode.HYBRID) {
                    try {
                        return@withContext callLocal(messages)
                    } catch (e: Exception) {
                        errors += "Локально: ${e.message?.take(80)}"
                    }
                }

                throw IllegalStateException(
                    "Ни один провайдер не ответил.\n" + errors.joinToString("\n")
                )
            }
        }
    }

    private suspend fun callLocal(messages: List<RouterMessage>): RouterResult {
        val pairs = messages.map { it.role to it.content }
        val raw = localEngine.reply(pairs)
        return RouterResult(reply = raw, provider = LlmProvider.LOCAL, model = "Qwen2.5-0.5B")
    }

    private fun callOpenAiCompatible(
        baseUrl: String,
        apiKey: String,
        model: String,
        messages: List<RouterMessage>,
        memories: List<MemoryEntry>,
        toolResults: List<AgentToolResult>,
        provider: LlmProvider
    ): RouterResult {
        val url = URL("$baseUrl/chat/completions")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 45000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Authorization", "Bearer $apiKey")
        }

        try {
            val body = buildOpenAiBody(model, messages, memories, toolResults)
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                val err = try { JSONObject(responseText).optString("error", responseText.take(200)) } catch (_: Exception) { responseText.take(200) }
                throw IllegalStateException("HTTP $code: $err")
            }

            val json = JSONObject(responseText)
            val choice = json.optJSONArray("choices")?.optJSONObject(0)
                ?: throw IllegalStateException("Пустой ответ провайдера")
            val message = choice.optJSONObject("message")
                ?: throw IllegalStateException("Нет message в ответе")

            val toolCallsJson = message.optJSONArray("tool_calls") ?: JSONArray()
            val calls = (0 until toolCallsJson.length()).mapNotNull { i ->
                val item = toolCallsJson.optJSONObject(i) ?: return@mapNotNull null
                val name = item.optJSONObject("function")?.optString("name") ?: item.optString("name")
                val argsStr = item.optJSONObject("function")?.optString("arguments") ?: item.optString("arguments", "{}")
                if (name.isBlank()) return@mapNotNull null
                val args = try { JSONObject(argsStr) } catch (_: Exception) { JSONObject() }
                AgentToolCall(name, args)
            }

            val content = message.optString("content").trim()
            val reply = if (content.isNotBlank()) content else if (calls.isNotEmpty()) "Сейчас выполню." else ""

            if (reply.isBlank() && calls.isEmpty()) throw IllegalStateException("Пустой ответ модели")

            return RouterResult(
                reply = reply,
                provider = provider,
                model = json.optString("model").ifBlank { model },
                toolCalls = calls
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun callGigaChat(
        authKey: String,
        messages: List<RouterMessage>,
        memories: List<MemoryEntry>,
        toolResults: List<AgentToolResult>
    ): RouterResult {
        val accessToken = obtainGigaChatToken(authKey)
        return callOpenAiCompatible(
            baseUrl = "https://api.giga.chat/v1",
            apiKey = accessToken,
            model = "GigaChat",
            messages = messages,
            memories = memories,
            toolResults = toolResults,
            provider = LlmProvider.GIGACHAT
        )
    }

    private fun obtainGigaChatToken(authKey: String): String {
        val cached = gigaChatToken.get()
        if (cached != null && System.currentTimeMillis() < cached.second - 60_000) {
            return cached.first
        }

        val url = URL("https://ngw.devices.sberbank.ru:9443/api/v2/oauth")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 12000
            readTimeout = 15000
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("RqUID", UUID.randomUUID().toString())
            setRequestProperty("Authorization", "Basic $authKey")
        }

        try {
            connection.outputStream.use { it.write("scope=GIGACHAT_API_PERS".toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                throw IllegalStateException("GigaChat OAuth HTTP $code: ${responseText.take(150)}")
            }

            val json = JSONObject(responseText)
            val token = json.optString("access_token")
            if (token.isBlank()) throw IllegalStateException("GigaChat не вернул access_token")
            val expiresIn = json.optLong("expires_at", 0L).let { at ->
                if (at > 1_000_000_000_000L) at else System.currentTimeMillis() + 25 * 60 * 1000L
            }
            gigaChatToken.set(token to expiresIn)
            return token
        } finally {
            connection.disconnect()
        }
    }

    private fun callBackend(
        messages: List<RouterMessage>,
        memories: List<MemoryEntry>,
        toolResults: List<AgentToolResult>,
        token: String
    ): RouterResult {
        val chatMessages = messages.map { ChatMessage(it.role, it.content) }
        val response = JarvisApi.send(backendUrl, token, chatMessages, memories, toolResults)
        return RouterResult(
            reply = response.reply,
            provider = LlmProvider.GROQ, // backend currently uses Groq
            model = "jarvis-backend",
            toolCalls = response.toolCalls
        )
    }

    private fun buildOpenAiBody(
        model: String,
        messages: List<RouterMessage>,
        memories: List<MemoryEntry>,
        toolResults: List<AgentToolResult>
    ): String {
        val systemParts = mutableListOf(
            "Ты — JARVIS, русскоязычный личный ИИ-агент на Android. Отвечай кратко и по делу."
        )
        if (memories.isNotEmpty()) {
            systemParts += "Память пользователя:\n" + memories.takeLast(20).joinToString("\n") { "- ${it.label}: ${it.value}" }
        }
        if (toolResults.isNotEmpty()) {
            systemParts += "Результаты действий на телефоне:\n" +
                toolResults.joinToString("\n") { "- ${it.name}: ${it.result}" }
        }

        val array = JSONArray()
        array.put(JSONObject().put("role", "system").put("content", systemParts.joinToString("\n\n")))
        messages.takeLast(16).forEach { msg ->
            array.put(JSONObject().put("role", msg.role).put("content", msg.content.take(3500)))
        }

        return JSONObject()
            .put("model", model)
            .put("messages", array)
            .put("max_tokens", 1024)
            .put("temperature", 0.7)
            .toString()
    }
}
