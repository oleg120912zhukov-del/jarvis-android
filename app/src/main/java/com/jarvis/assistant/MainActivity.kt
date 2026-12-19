package com.jarvis.assistant

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

private const val BACKEND_URL = "https://jarvis-gpt-backend.onrender.com"
private const val KEY_ALIAS = "jarvis-client-token-key"
private const val HISTORY_KEY_ALIAS = "jarvis-chat-history-key"

private data class ChatMessage(val role: String, val content: String)

class MainActivity : ComponentActivity() {
    private var recognizedText by mutableStateOf("")
    private var statusText by mutableStateOf("Система готова")
    private var pendingVoiceStart = false
    private lateinit var tokenStore: SecureTokenStore
    private lateinit var historyStore: SecureChatHistoryStore
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false

    private val audioPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingVoiceStart) {
            pendingVoiceStart = false
            launchSpeechRecognition()
        } else if (!granted) {
            statusText = "Для голосового ввода нужен доступ к микрофону"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tokenStore = SecureTokenStore(this)
        historyStore = SecureChatHistoryStore(this)
        textToSpeech = TextToSpeech(this) { result ->
            if (result == TextToSpeech.SUCCESS) {
                val languageResult = textToSpeech?.setLanguage(Locale.forLanguageTag("ru-RU"))
                ttsReady = languageResult != TextToSpeech.LANG_MISSING_DATA &&
                    languageResult != TextToSpeech.LANG_NOT_SUPPORTED
                if (!ttsReady) statusText = "Русский голос не установлен. Проверь синтез речи Google."
            } else {
                statusText = "Не удалось запустить голосовой движок"
            }
        }
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFF00D9FF),
                background = Color(0xFF07111B),
                surface = Color(0xFF101F2D)
            )) {
                var token by remember { mutableStateOf(tokenStore.load().orEmpty()) }
                var messages by remember { mutableStateOf(historyStore.load()) }
                var busy by remember { mutableStateOf(false) }
                var voiceReplies by remember { mutableStateOf(true) }
                var replyText by remember { mutableStateOf("Привет! Я JARVIS. Напиши сообщение или воспользуйся голосовым вводом.") }
                val scope = rememberCoroutineScope()

                Surface(Modifier.fillMaxSize(), color = Color(0xFF07111B)) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("J.A.R.V.I.S.", color = Color(0xFF00D9FF), fontSize = 32.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("Личный ИИ-ассистент", color = Color.LightGray)
                        Spacer(Modifier.height(18.dp))
                        Text(statusText, color = Color(0xFF8FEAFF))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Озвучивать ответы JARVIS", color = Color.White)
                            Switch(checked = voiceReplies, onCheckedChange = { voiceReplies = it })
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = token,
                            onValueChange = { token = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Клиентский токен JARVIS") },
                            placeholder = { Text("Вставь токен из Render") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                try {
                                    tokenStore.save(token.trim())
                                    statusText = "Токен сохранён в защищённом хранилище телефона"
                                } catch (_: Exception) {
                                    statusText = "Не удалось безопасно сохранить токен"
                                }
                            },
                            enabled = token.isNotBlank() && !busy
                        ) { Text("Сохранить токен") }
                        Spacer(Modifier.height(14.dp))
                        if (messages.isEmpty()) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF102536))
                            ) {
                                Text(replyText, modifier = Modifier.padding(16.dp), color = Color.White)
                            }
                        } else {
                            messages.forEach { item ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (item.role == "user") Color(0xFF12394A) else Color(0xFF102536)
                                    )
                                ) {
                                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                        Text(
                                            if (item.role == "user") "ТЫ" else "JARVIS",
                                            color = Color(0xFF00D9FF),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(item.content, color = Color.White)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                            OutlinedButton(
                                onClick = {
                                    messages = emptyList()
                                    historyStore.clear()
                                    replyText = "История очищена. Начнём новый разговор!"
                                    statusText = "История диалога удалена с телефона"
                                },
                                enabled = !busy
                            ) { Text("Очистить историю") }
                        }
                        Spacer(Modifier.height(14.dp))
                        OutlinedTextField(
                            value = recognizedText,
                            onValueChange = { recognizedText = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Сообщение для JARVIS") },
                            placeholder = { Text("Например: расскажи о космосе") }
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { requestVoiceInput() },
                                modifier = Modifier.weight(1f),
                                enabled = !busy
                            ) { Text("Говорить") }
                            Button(
                                onClick = {
                                    val userText = recognizedText.trim()
                                    val activeToken = token.trim()
                                    if (activeToken.isBlank()) {
                                        statusText = "Сначала введи и сохрани клиентский токен"
                                    } else if (userText.isNotBlank() && !busy) {
                                        busy = true
                                        statusText = "Отправляю запрос в GPT…"
                                        val updated = (messages + ChatMessage("user", userText)).takeLast(20)
                                        messages = updated
                                        historyStore.save(updated)
                                        scope.launch {
                                            try {
                                                val answer = withContext(Dispatchers.IO) {
                                                    JarvisApi.send(BACKEND_URL, activeToken, updated)
                                                }
                                                messages = (updated + ChatMessage("assistant", answer)).takeLast(20)
                                                historyStore.save(messages)
                                                replyText = answer
                                                recognizedText = ""
                                                statusText = "Ответ получен"
                                                if (voiceReplies) speakAnswer(answer)
                                            } catch (e: Exception) {
                                                statusText = e.message ?: "Не удалось связаться с сервером"
                                            } finally {
                                                busy = false
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                enabled = !busy && recognizedText.isNotBlank()
                            ) {
                                if (busy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                else Text("Отправить")
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                val lastAnswer = messages.lastOrNull { it.role == "assistant" }?.content
                                    ?: replyText
                                if (lastAnswer.isNotBlank()) speakAnswer(lastAnswer)
                            },
                            enabled = !busy
                        ) { Text("Повторить голосом") }
                        Spacer(Modifier.height(18.dp))
                        Text(
                            "Сервер: jarvis-gpt-backend.onrender.com",
                            color = Color.Gray,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text("Версия 0.3.0", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    private fun speakAnswer(text: String) {
        if (!ttsReady || textToSpeech == null) {
            statusText = "Голосовой движок ещё загружается или русский голос недоступен"
            return
        }
        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis-answer")
    }

    override fun onDestroy() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        super.onDestroy()
    }

    private fun requestVoiceInput() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            statusText = "На устройстве нет доступного сервиса распознавания речи"
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED
        ) {
            launchSpeechRecognition()
        } else {
            pendingVoiceStart = true
            audioPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun launchSpeechRecognition() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Слушаю команду")
        }
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(intent, REQUEST_SPEECH)
        } catch (_: Exception) {
            statusText = "Не удалось запустить распознавание речи"
        }
    }

    @Deprecated("Deprecated by Android; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_SPEECH && resultCode == RESULT_OK) {
            val matches = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            recognizedText = matches?.firstOrNull().orEmpty()
            statusText = if (recognizedText.isBlank()) "Речь не распознана" else "Команда распознана"
        }
    }

    companion object { private const val REQUEST_SPEECH = 1001 }
}

private object JarvisApi {
    fun send(baseUrl: String, token: String, messages: List<ChatMessage>): String {
        val connection = (URL("$baseUrl/v1/chat").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 45000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Authorization", "Bearer $token")
        }
        try {
            val array = JSONArray()
            messages.forEach { item ->
                array.put(JSONObject().put("role", item.role).put("content", item.content))
            }
            val body = JSONObject().put("messages", array).toString()
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = try { JSONObject(responseText) } catch (_: Exception) { JSONObject() }
            if (code !in 200..299) {
                val detail = json.optString("error", "HTTP $code")
                throw IllegalStateException("Ошибка сервера ($code): $detail")
            }
            return json.optString("reply").takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Сервер вернул пустой ответ")
        } finally {
            connection.disconnect()
        }
    }
}

private class SecureTokenStore(context: Context) {
    private val prefs = context.getSharedPreferences("jarvis_secure_settings", Context.MODE_PRIVATE)

    fun save(token: String) {
        require(token.isNotBlank()) { "Токен пустой" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getKey())
        val encrypted = cipher.doFinal(token.toByteArray(Charsets.UTF_8))
        val packed = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(encrypted, Base64.NO_WRAP)
        check(prefs.edit().putString("client_token", packed).commit()) {
            "Не удалось сохранить токен"
        }
    }

    fun load(): String? {
        val packed = prefs.getString("client_token", null) ?: return null
        return try {
            val parts = packed.split(":")
            require(parts.size == 2)
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun getKey(): javax.crypto.SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is javax.crypto.SecretKey) return existing
        val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(
            android.security.keystore.KeyGenParameterSpec.Builder(
                KEY_ALIAS,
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
 
private class SecureChatHistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("jarvis_chat_history", Context.MODE_PRIVATE)

    fun save(messages: List<ChatMessage>) {
        val array = JSONArray()
        messages.takeLast(20).forEach { item ->
            array.put(JSONObject().put("role", item.role).put("content", item.content))
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getKey())
        val encrypted = cipher.doFinal(array.toString().toByteArray(Charsets.UTF_8))
        val packed = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(encrypted, Base64.NO_WRAP)
        check(prefs.edit().putString("history", packed).commit()) {
            "Не удалось сохранить историю"
        }
    }

    fun load(): List<ChatMessage> {
        val packed = prefs.getString("history", null) ?: return emptyList()
        return try {
            val parts = packed.split(":")
            require(parts.size == 2)
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getKey(), GCMParameterSpec(128, iv))
            val array = JSONArray(String(cipher.doFinal(encrypted), Charsets.UTF_8))
            (0 until array.length()).mapNotNull { index ->
                val item = array.optJSONObject(index) ?: return@mapNotNull null
                val role = item.optString("role")
                val content = item.optString("content")
                if (role in listOf("user", "assistant") && content.isNotBlank()) {
                    ChatMessage(role, content)
                } else null
            }.takeLast(20)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun clear() {
        check(prefs.edit().remove("history").commit()) { "Не удалось очистить историю" }
    }

    private fun getKey(): javax.crypto.SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(HISTORY_KEY_ALIAS, null)
        if (existing is javax.crypto.SecretKey) return existing
        val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(
            android.security.keystore.KeyGenParameterSpec.Builder(
                HISTORY_KEY_ALIAS,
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
