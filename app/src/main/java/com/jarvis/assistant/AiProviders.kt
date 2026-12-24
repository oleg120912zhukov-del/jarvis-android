package com.jarvis.assistant

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

/**
 * Cloud AI providers used by Nova/JARVIS.
 * Keys are stored only on-device in encrypted SharedPreferences.
 */
enum class AiProvider(val id: String, val displayName: String, val hint: String) {
    GROQ("groq", "Groq", "Основная быстрая модель (gsk_...)"),
    GEMINI("gemini", "Gemini", "Запасная цепочка (AIza...)"),
    GIGACHAT("gigachat", "GigaChat", "Бесплатно в РФ, без VPN (Authorization key)"),
    CUSTOM("custom", "Свой сервер", "OpenAI-совместимый endpoint")
}

enum class RoutingMode {
    HYBRID,   // Prefer cloud if key + network, else local
    CLOUD,    // Only cloud providers
    LOCAL     // Only on-device model
}

data class AiKeys(
    val groq: String = "",
    val gemini: String = "",
    val gigachat: String = "",
    val customUrl: String = "",
    val customKey: String = ""
)

data class LlmReply(
    val text: String,
    val providerUsed: String,
    val isLocal: Boolean = false
)

/**
 * Encrypted multi-key store (AES-GCM via Android Keystore).
 */
class AiKeyStore(context: Context) {
    private val prefs = context.getSharedPreferences("nova_ai_keys", Context.MODE_PRIVATE)
    private val keyAlias = "nova-ai-keys-aes"

    fun save(keys: AiKeys) {
        prefs.edit()
            .putString("groq", encrypt(keys.groq))
            .putString("gemini", encrypt(keys.gemini))
            .putString("gigachat", encrypt(keys.gigachat))
            .putString("custom_url", encrypt(keys.customUrl))
            .putString("custom_key", encrypt(keys.customKey))
            .apply()
    }

    fun load(): AiKeys = AiKeys(
        groq = decrypt(prefs.getString("groq", null)),
        gemini = decrypt(prefs.getString("gemini", null)),
        gigachat = decrypt(prefs.getString("gigachat", null)),
        customUrl = decrypt(prefs.getString("custom_url", null)),
        customKey = decrypt(prefs.getString("custom_key", null))
    )

    fun clear() {
        prefs.edit().clear().apply()
    }

    private fun encrypt(plain: String): String {
        if (plain.isBlank()) return ""
        val key = getOrCreateKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val combined = iv + encrypted
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String?): String {
        if (encoded.isNullOrBlank()) return ""
        return try {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            val iv = combined.copyOfRange(0, 12)
            val data = combined.copyOfRange(12, combined.size)
            val key = getOrCreateKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(data), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    private fun getOrCreateKey(): javax.crypto.SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (ks.containsAlias(keyAlias)) {
            return (ks.getEntry(keyAlias, null) as KeyStore.SecretKeyEntry).secretKey
        }
        val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(
            android.security.keystore.KeyGenParameterSpec.Builder(
                keyAlias,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
                    android.security.keystore.KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }
}

/**
 * Direct cloud callers. All return plain text reply or throw.
 */
object CloudProviders {

    fun callGroq(apiKey: String, messages: List<Pair<String, String>>, system: String): String {
        require(apiKey.isNotBlank()) { "Groq ключ не задан" }
        val body = JSONObject().apply {
            put("model", "llama-3.3-70b-versatile")
            put("temperature", 0.6)
            put("max_tokens", 1024)
            put("messages", buildMessages(system, messages))
        }
        return postJson(
            url = "https://api.groq.com/openai/v1/chat/completions",
            authHeader = "Bearer $apiKey",
            body = body
        ).let { extractOpenAiContent(it) }
    }

    fun callGemini(apiKey: String, messages: List<Pair<String, String>>, system: String): String {
        require(apiKey.isNotBlank()) { "Gemini ключ не задан" }
        val contents = JSONArray()
        messages.takeLast(12).forEach { (role, content) ->
            val part = JSONObject().put("text", content)
            val parts = JSONArray().put(part)
            val r = if (role == "user") "user" else "model"
            contents.put(JSONObject().put("role", r).put("parts", parts))
        }
        val body = JSONObject().apply {
            put("system_instruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            put("contents", contents)
            put("generationConfig", JSONObject()
                .put("temperature", 0.6)
                .put("maxOutputTokens", 1024))
        }
        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey"
        val response = postJson(url = url, authHeader = null, body = body)
        val candidates = response.optJSONArray("candidates") ?: throw IllegalStateException("Gemini: пустой ответ")
        val first = candidates.optJSONObject(0) ?: throw IllegalStateException("Gemini: нет кандидатов")
        val content = first.optJSONObject("content")
        val parts = content?.optJSONArray("parts")
        val text = parts?.optJSONObject(0)?.optString("text").orEmpty()
        if (text.isBlank()) throw IllegalStateException("Gemini вернул пустой текст")
        return text.trim()
    }

    fun callGigaChat(authKey: String, messages: List<Pair<String, String>>, system: String): String {
        require(authKey.isNotBlank()) { "GigaChat ключ не задан" }
        val token = getGigaChatAccessToken(authKey)
        val body = JSONObject().apply {
            put("model", "GigaChat")
            put("temperature", 0.6)
            put("max_tokens", 1024)
            put("messages", buildMessages(system, messages))
        }
        return postJson(
            url = "https://gigachat.devices.sberbank.ru/api/v1/chat/completions",
            authHeader = "Bearer $token",
            body = body
        ).let { extractOpenAiContent(it) }
    }

    fun callCustom(baseUrl: String, apiKey: String, messages: List<Pair<String, String>>, system: String): String {
        require(baseUrl.isNotBlank()) { "URL своего сервера не задан" }
        val url = baseUrl.trimEnd('/') + "/v1/chat/completions"
        val body = JSONObject().apply {
            put("model", "default")
            put("temperature", 0.6)
            put("max_tokens", 1024)
            put("messages", buildMessages(system, messages))
        }
        val auth = if (apiKey.isNotBlank()) "Bearer $apiKey" else null
        return postJson(url = url, authHeader = auth, body = body).let { extractOpenAiContent(it) }
    }

    fun testKey(provider: AiProvider, keys: AiKeys): String {
        val testMessages = listOf("user" to "Ответь одним словом: ок")
        val system = "Ты тестовый помощник. Отвечай очень коротко."
        return when (provider) {
            AiProvider.GROQ -> callGroq(keys.groq, testMessages, system)
            AiProvider.GEMINI -> callGemini(keys.gemini, testMessages, system)
            AiProvider.GIGACHAT -> callGigaChat(keys.gigachat, testMessages, system)
            AiProvider.CUSTOM -> callCustom(keys.customUrl, keys.customKey, testMessages, system)
        }
    }

    private fun buildMessages(system: String, messages: List<Pair<String, String>>): JSONArray {
        val arr = JSONArray()
        if (system.isNotBlank()) {
            arr.put(JSONObject().put("role", "system").put("content", system))
        }
        messages.takeLast(16).forEach { (role, content) ->
            arr.put(JSONObject().put("role", role).put("content", content.take(4000)))
        }
        return arr
    }

    private fun extractOpenAiContent(json: JSONObject): String {
        val choices = json.optJSONArray("choices") ?: throw IllegalStateException("Нет choices в ответе")
        val first = choices.optJSONObject(0) ?: throw IllegalStateException("Пустой choices")
        val message = first.optJSONObject("message")
        val content = message?.optString("content").orEmpty()
        if (content.isBlank()) throw IllegalStateException("Пустой content")
        return content.trim()
    }

    private fun getGigaChatAccessToken(authKey: String): String {
        val connection = (URL("https://ngw.devices.sberbank.ru:9443/api/v2/oauth").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 20000
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("RqUID", java.util.UUID.randomUUID().toString())
            setRequestProperty("Authorization", "Basic $authKey")
        }
        try {
            connection.outputStream.use { it.write("scope=GIGACHAT_API_PERS".toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = JSONObject(text)
            if (code !in 200..299) {
                throw IllegalStateException("GigaChat OAuth $code: ${json.optString("message", text)}")
            }
            return json.getString("access_token")
        } finally {
            connection.disconnect()
        }
    }

    private fun postJson(
        url: String,
        authHeader: String?,
        body: JSONObject
    ): JSONObject {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 60000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            if (authHeader != null) setRequestProperty("Authorization", authHeader)
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = try { JSONObject(text) } catch (_: Exception) { JSONObject().put("raw", text) }
            if (code !in 200..299) {
                val err = json.optString("error")
                    .ifBlank { json.optJSONObject("error")?.optString("message") }
                    .orEmpty()
                    .ifBlank { "HTTP $code" }
                throw IllegalStateException(err)
            }
            return json
        } finally {
            connection.disconnect()
        }
    }
}
