package com.jarvis.assistant

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import java.util.Locale
import java.util.concurrent.Executors
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

private const val BACKEND_URL = "https://jarvis-gpt-backend.onrender.com"
private const val KEY_ALIAS = "jarvis-client-token-key"
private const val HISTORY_KEY_ALIAS = "jarvis-chat-history-key"
private const val MEMORY_KEY_ALIAS = "jarvis-long-term-memory-key"

data class ChatMessage(val role: String, val content: String)
data class MemoryEntry(val id: String, val label: String, val value: String)
data class AgentToolCall(val name: String, val arguments: JSONObject)
data class AgentToolResult(val name: String, val result: String)
data class AgentResponse(val reply: String, val toolCalls: List<AgentToolCall>)
private data class PhoneContact(val name: String, val number: String)

class MainActivity : ComponentActivity() {
    private var recognizedText by mutableStateOf("")
    private var statusText by mutableStateOf("Система готова")
    private var pendingVoiceStart = false
    private var pendingAssistantVoiceSubmit = false
    private var pendingContactQuery = ""
    private lateinit var tokenStore: SecureTokenStore
    private lateinit var historyStore: SecureChatHistoryStore
    private lateinit var memoryStore: SecureMemoryStore
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private lateinit var supertonicEngine: SupertonicTtsEngine
    private lateinit var localLlmEngine: LocalLlmEngine
    private lateinit var apiKeysStore: ApiKeysStore
    private lateinit var llmRouter: LlmRouter
    private val ttsExecutor = Executors.newSingleThreadExecutor()

    private val audioPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingVoiceStart) {
            pendingVoiceStart = false
            launchSpeechRecognition()
        } else if (!granted) {
            pendingAssistantVoiceSubmit = false
            statusText = "Нужен доступ к микрофону"
        }
    }

    private val contactsPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) searchContacts(pendingContactQuery)
        else statusText = "Нет разрешения на контакты"
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tokenStore = SecureTokenStore(this)
        historyStore = SecureChatHistoryStore(this)
        memoryStore = SecureMemoryStore(this)
        supertonicEngine = SupertonicTtsEngine(this)
        localLlmEngine = LocalLlmEngine(this)
        apiKeysStore = ApiKeysStore(this)
        llmRouter = LlmRouter(
            context = this,
            keysStore = apiKeysStore,
            localEngine = localLlmEngine,
            backendTokenProvider = { tokenStore.load() }
        )
        textToSpeech = TextToSpeech(this) { result ->
            if (result == TextToSpeech.SUCCESS) {
                val languageResult = textToSpeech?.setLanguage(Locale.forLanguageTag("ru-RU"))
                ttsReady = languageResult != TextToSpeech.LANG_MISSING_DATA &&
                    languageResult != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }
        setContent {
            val scheme = darkColorScheme(
                primary = Color(0xFFE9A0C2),
                onPrimary = Color(0xFF211820),
                background = Color(0xFF17151A),
                onBackground = Color(0xFFFFEAF2),
                surface = Color(0xFF211F23),
                onSurface = Color(0xFFFFEAF2),
                surfaceVariant = Color(0xFF302B31),
                onSurfaceVariant = Color(0xFFD0BBC6)
            )
            MaterialTheme(colorScheme = scheme, typography = Typography()) {
                var messages by remember { mutableStateOf(historyStore.load()) }
                var draft by remember { mutableStateOf("") }
                var busy by remember { mutableStateOf(false) }
                var voiceReplies by remember { mutableStateOf(true) }
                var token by remember { mutableStateOf(tokenStore.load().orEmpty()) }
                var routingMode by remember { mutableStateOf(apiKeysStore.getRoutingMode()) }
                var showAiSettings by remember { mutableStateOf(false) }
                var tokenDraft by remember { mutableStateOf(token) }
                var groqKeyDraft by remember { mutableStateOf(apiKeysStore.loadKey(LlmProvider.GROQ).orEmpty()) }
                var geminiKeyDraft by remember { mutableStateOf(apiKeysStore.loadKey(LlmProvider.GEMINI).orEmpty()) }
                var gigaKeyDraft by remember { mutableStateOf(apiKeysStore.loadKey(LlmProvider.GIGACHAT).orEmpty()) }
                val scope = rememberCoroutineScope()
                val listState = androidx.compose.foundation.lazy.rememberLazyListState()

                val submitMessage: (String) -> Unit = { raw ->
                    val text = raw.trim()
                    if (text.isNotBlank() && !busy) {
                        draft = ""
                        val userMessage = ChatMessage("user", text)
                        val updated = (messages + userMessage).takeLast(20)
                        messages = updated
                        historyStore.save(updated)
                        busy = true
                        scope.launch {
                            try {
                                val routerMessages = updated.map { RouterMessage(it.role, it.content) }
                                val first = llmRouter.chat(routerMessages, memoryStore.load())
                                var answer = first.reply
                                var usedProvider = first.provider
                                if (first.toolCalls.isNotEmpty()) {
                                    val results = first.toolCalls.map { call ->
                                        AgentToolResult(call.name, executeAgentTool(call.name, call.arguments))
                                    }
                                    val second = llmRouter.chat(routerMessages, memoryStore.load(), results)
                                    answer = second.reply
                                    usedProvider = second.provider
                                } else if (usedProvider == LlmProvider.LOCAL) {
                                    val parsed = try { JSONObject(answer) } catch (_: Exception) { JSONObject() }
                                    val toolName = parsed.optString("tool")
                                    val allowed = setOf(
                                        "launch_installed_app", "open_settings", "media_volume",
                                        "search_youtube", "prepare_message_share", "prepare_telegram_message",
                                        "prepare_whatsapp_message", "search_contacts", "open_contact_dialer", "read_screen"
                                    )
                                    answer = if (toolName in allowed) {
                                        val args = parsed.optJSONObject("arguments") ?: JSONObject()
                                        "Результат: " + executeAgentTool(toolName, args)
                                    } else {
                                        parsed.optString("reply").takeIf { it.isNotBlank() } ?: answer
                                    }
                                }
                                statusText = "Ответ от ${usedProvider.displayName}"
                                messages = (updated + ChatMessage("assistant", answer)).takeLast(20)
                                historyStore.save(messages)
                                if (voiceReplies) speakAnswer(answer)
                            } catch (e: Exception) {
                                val error = e.message ?: "Не удалось получить ответ"
                                messages = (updated + ChatMessage("assistant", "Ошибка: $error")).takeLast(20)
                                historyStore.save(messages)
                            } finally {
                                busy = false
                            }
                        }
                    }
                }

                LaunchedEffect(recognizedText) {
                    val spoken = recognizedText.trim()
                    if (spoken.isNotBlank()) {
                        recognizedText = ""
                        draft = spoken
                        if (pendingAssistantVoiceSubmit) {
                            pendingAssistantVoiceSubmit = false
                            submitMessage(spoken)
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    topBar = {
                        CenterAlignedTopAppBar(
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = Color(0xA8322C35),
                                titleContentColor = Color(0xFFFFEAF2),
                                actionIconContentColor = Color(0xFFF0A9C9)
                            ),
                            title = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("JARVIS", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        if (busy) "Выполняю запрос…" else statusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            actions = {
                                TextButton(onClick = {
                                    if (!LocalModelDownload.isReady(this@MainActivity)) {
                                        if (LocalModelDownload.isDownloading(this@MainActivity)) {
                                            statusText = "Модель ещё загружается"
                                        } else {
                                            try {
                                                LocalModelDownload.start(this@MainActivity)
                                                statusText = "Загрузка Qwen 0.5B (~491 МБ)"
                                            } catch (e: Exception) {
                                                statusText = e.message ?: "Ошибка загрузки"
                                            }
                                        }
                                    } else {
                                        val next = when (routingMode) {
                                            RoutingMode.HYBRID -> RoutingMode.CLOUD
                                            RoutingMode.CLOUD -> RoutingMode.LOCAL
                                            RoutingMode.LOCAL -> RoutingMode.HYBRID
                                        }
                                        routingMode = next
                                        apiKeysStore.setRoutingMode(next)
                                        statusText = "Режим: ${next.displayName}"
                                    }
                                }) {
                                    val ready = LocalModelDownload.isReady(this@MainActivity)
                                    val downloading = LocalModelDownload.isDownloading(this@MainActivity)
                                    Text(
                                        if (downloading) "Загрузка…"
                                        else if (!ready) "Скачать модель"
                                        else when (routingMode) {
                                            RoutingMode.HYBRID -> "Гибрид ✓"
                                            RoutingMode.CLOUD -> "Облако ✓"
                                            RoutingMode.LOCAL -> "Локально ✓"
                                        }
                                    )
                                }
                                TextButton(onClick = {
                                    groqKeyDraft = apiKeysStore.loadKey(LlmProvider.GROQ).orEmpty()
                                    geminiKeyDraft = apiKeysStore.loadKey(LlmProvider.GEMINI).orEmpty()
                                    gigaKeyDraft = apiKeysStore.loadKey(LlmProvider.GIGACHAT).orEmpty()
                                    tokenDraft = token
                                    showAiSettings = true
                                }) { Text("ИИ и ключи") }
                                IconButton(onClick = { voiceReplies = !voiceReplies }) {
                                    Icon(
                                        if (voiceReplies) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                        contentDescription = null
                                    )
                                }
                                IconButton(onClick = {
                                    messages = listOf(ChatMessage("assistant", "История очищена. Чем займёмся?"))
                                    historyStore.clear()
                                    historyStore.save(messages)
                                }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                                }
                            }
                        )
                    },
                    bottomBar = {
                        Surface(
                            tonalElevation = 0.dp,
                            color = Color(0xA82A252D),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = draft,
                                    onValueChange = { draft = it },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text("Спроси JARVIS…") },
                                    singleLine = true
                                )
                                IconButton(onClick = { requestVoiceInput(false) }) {
                                    Icon(Icons.Filled.Mic, contentDescription = null)
                                }
                                IconButton(onClick = { submitMessage(draft) }, enabled = !busy) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                                }
                            }
                        }
                    }
                ) { padding ->
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF17151A), Color(0xFF211820), Color(0xFF17151A))
                                )
                            )
                    ) {
                        androidx.compose.foundation.lazy.LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            items(messages) { msg ->
                                val isUser = msg.role == "user"
                                Surface(
                                    color = if (isUser) Color(0xFF513443) else Color(0xFF302B31),
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth(0.92f).align(
                                        if (isUser) Alignment.End else Alignment.Start
                                    )
                                ) {
                                    Text(
                                        msg.content,
                                        modifier = Modifier.padding(12.dp),
                                        color = Color(0xFFFFEAF2)
                                    )
                                }
                            }
                        }
                    }
                }

                if (showAiSettings) {
                    AlertDialog(
                        onDismissRequest = { showAiSettings = false },
                        title = { Text("ИИ и модели") },
                        text = {
                            Column(
                                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Режим: ${routingMode.displayName}")
                                Text(
                                    "Гибрид: Groq → Gemini → GigaChat → Локально",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HorizontalDivider()
                                OutlinedTextField(
                                    value = groqKeyDraft,
                                    onValueChange = { groqKeyDraft = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Groq API Key") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation()
                                )
                                OutlinedTextField(
                                    value = geminiKeyDraft,
                                    onValueChange = { geminiKeyDraft = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Gemini API Key") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation()
                                )
                                OutlinedTextField(
                                    value = gigaKeyDraft,
                                    onValueChange = { gigaKeyDraft = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("GigaChat Authorization key") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation()
                                )
                                OutlinedTextField(
                                    value = tokenDraft,
                                    onValueChange = { tokenDraft = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Токен сервера JARVIS (опционально)") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation()
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                try {
                                    apiKeysStore.saveKey(LlmProvider.GROQ, groqKeyDraft.trim())
                                    apiKeysStore.saveKey(LlmProvider.GEMINI, geminiKeyDraft.trim())
                                    apiKeysStore.saveKey(LlmProvider.GIGACHAT, gigaKeyDraft.trim())
                                    val t = tokenDraft.trim()
                                    if (t.isNotEmpty()) {
                                        tokenStore.save(t)
                                        token = t
                                    } else {
                                        tokenStore.clear()
                                        token = ""
                                    }
                                    statusText = "Ключи сохранены"
                                    showAiSettings = false
                                } catch (e: Exception) {
                                    statusText = e.message ?: "Ошибка сохранения"
                                }
                            }) { Text("Сохранить") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showAiSettings = false }) { Text("Отмена") }
                        }
                    )
                }
            }
        }
        if (intent?.getBooleanExtra(EXTRA_START_VOICE_INPUT, false) == true) {
            window.decorView.post { requestVoiceInput(fromAssistant = true) }
        }
    }

    companion object {
        const val ACTION_ASSISTANT_LAUNCH = "com.jarvis.assistant.ACTION_ASSISTANT_LAUNCH"
        const val EXTRA_START_VOICE_INPUT = "extra_start_voice_input"
    }

    private fun requestVoiceInput(fromAssistant: Boolean) {
        pendingAssistantVoiceSubmit = fromAssistant
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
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
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Слушаю…")
        }
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(intent, 1001)
        } catch (_: Exception) {
            statusText = "Распознавание речи недоступно"
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001 && resultCode == RESULT_OK) {
            val results = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            recognizedText = results?.firstOrNull().orEmpty()
        }
    }

    private fun speakAnswer(text: String) {
        if (!ttsReady) return
        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis-reply")
    }

    private fun executeAgentTool(name: String, args: JSONObject): String {
        return try {
            when (name) {
                "open_settings" -> {
                    startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    "Открыты настройки"
                }
                "media_volume" -> {
                    val am = getSystemService(AUDIO_SERVICE) as AudioManager
                    val dir = if (args.optString("direction") == "down") AudioManager.ADJUST_LOWER else AudioManager.ADJUST_RAISE
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI)
                    "Громкость изменена"
                }
                "search_youtube" -> {
                    val q = args.optString("query")
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(q)}"))
                    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    "Поиск на YouTube: $q"
                }
                "launch_installed_app" -> {
                    val app = args.optString("app_name")
                    "Открытие приложений по имени пока упрощено: $app"
                }
                "search_contacts" -> {
                    searchContacts(args.optString("query"))
                    "Ищу контакты…"
                }
                "open_contact_dialer" -> {
                    val q = args.optString("query")
                    startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(q)}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    "Открыт набор номера"
                }
                "read_screen" -> "Чтение экрана требует Accessibility"
                "prepare_message_share", "prepare_telegram_message", "prepare_whatsapp_message" -> {
                    val msg = args.optString("message")
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, msg)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(Intent.createChooser(send, "Поделиться"))
                    "Черновик сообщения"
                }
                else -> "Неизвестный инструмент: $name"
            }
        } catch (e: Exception) {
            "Ошибка инструмента: ${e.message}"
        }
    }

    private fun searchContacts(query: String) {
        pendingContactQuery = query
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            contactsPermission.launch(Manifest.permission.READ_CONTACTS)
            return
        }
        statusText = "Поиск контактов: $query"
    }

    override fun onDestroy() {
        textToSpeech?.shutdown()
        localLlmEngine.release()
        super.onDestroy()
    }
}

object JarvisApi {
    fun send(
        baseUrl: String,
        token: String,
        messages: List<ChatMessage>,
        memories: List<MemoryEntry>,
        toolResults: List<AgentToolResult> = emptyList()
    ): AgentResponse {
        val connection = (java.net.URL("$baseUrl/v1/chat").openConnection() as java.net.HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 45000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Authorization", "Bearer $token")
        }
        try {
            val array = JSONArray()
            messages.forEach { array.put(JSONObject().put("role", it.role).put("content", it.content)) }
            val memoryArray = JSONArray()
            memories.takeLast(50).forEach {
                memoryArray.put(JSONObject().put("label", it.label).put("value", it.value))
            }
            val resultsArray = JSONArray()
            toolResults.forEach {
                resultsArray.put(JSONObject().put("name", it.name).put("result", it.result))
            }
            val body = JSONObject()
                .put("messages", array)
                .put("memories", memoryArray)
                .put("tool_results", resultsArray)
                .toString()
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = try { JSONObject(responseText) } catch (_: Exception) { JSONObject() }
            if (code !in 200..299) {
                throw IllegalStateException("Ошибка сервера ($code): ${json.optString("error", "HTTP $code")}")
            }
            val reply = json.optString("reply").takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Сервер вернул пустой ответ")
            val callsJson = json.optJSONArray("tool_calls") ?: JSONArray()
            val calls = (0 until callsJson.length()).mapNotNull { index ->
                val item = callsJson.optJSONObject(index) ?: return@mapNotNull null
                val name = item.optString("name")
                val args = try { JSONObject(item.optString("arguments", "{}")) } catch (_: Exception) { JSONObject() }
                if (name.isBlank()) null else AgentToolCall(name, args)
            }
            return AgentResponse(reply, calls)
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
        val packed = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(cipher.doFinal(token.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        prefs.edit().putString("token", packed).apply()
    }
    fun clear() { prefs.edit().remove("token").apply() }
    fun load(): String? {
        val packed = prefs.getString("token", null) ?: return null
        return try {
            val parts = packed.split(":"); require(parts.size == 2)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getKey(), GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (_: Exception) { null }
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
            ).setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build()
        )
        return generator.generateKey()
    }
}

private class SecureChatHistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("jarvis_chat_history", Context.MODE_PRIVATE)
    fun save(messages: List<ChatMessage>) {
        val array = JSONArray()
        messages.takeLast(40).forEach { array.put(JSONObject().put("role", it.role).put("content", it.content)) }
        prefs.edit().putString("messages", array.toString()).apply()
    }
    fun load(): List<ChatMessage> {
        val raw = prefs.getString("messages", null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                val role = item.optString("role"); val content = item.optString("content")
                if (role.isNotBlank() && content.isNotBlank()) ChatMessage(role, content) else null
            }
        } catch (_: Exception) { emptyList() }
    }
    fun clear() { prefs.edit().remove("messages").apply() }
}

private class SecureMemoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("jarvis_memory", Context.MODE_PRIVATE)
    fun save(memories: List<MemoryEntry>) {
        val array = JSONArray()
        memories.takeLast(50).forEach {
            array.put(JSONObject().put("id", it.id).put("label", it.label).put("value", it.value))
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getKey())
        val packed = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(cipher.doFinal(array.toString().toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
        prefs.edit().putString("memories", packed).apply()
    }
    fun load(): List<MemoryEntry> {
        val packed = prefs.getString("memories", null) ?: return emptyList()
        return try {
            val parts = packed.split(":"); require(parts.size == 2)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getKey(), GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)))
            val array = JSONArray(String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), Charsets.UTF_8))
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                val id = item.optString("id"); val label = item.optString("label"); val value = item.optString("value")
                if (id.isNotBlank() && label.isNotBlank() && value.isNotBlank()) MemoryEntry(id, label, value) else null
            }.takeLast(50)
        } catch (_: Exception) { emptyList() }
    }
    private fun getKey(): javax.crypto.SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(MEMORY_KEY_ALIAS, null)
        if (existing is javax.crypto.SecretKey) return existing
        val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(
            android.security.keystore.KeyGenParameterSpec.Builder(
                MEMORY_KEY_ALIAS,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
                    android.security.keystore.KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build()
        )
        return generator.generateKey()
    }
}
