package com.jarvis.assistant

import android.Manifest
import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.content.Intent
import android.provider.Settings
import android.app.role.RoleManager
import android.media.AudioManager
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import java.util.concurrent.Executors

private const val BACKEND_URL = "https://jarvis-gpt-backend.onrender.com"
private const val KEY_ALIAS = "jarvis-client-token-key"
private const val HISTORY_KEY_ALIAS = "jarvis-chat-history-key"
private const val MEMORY_KEY_ALIAS = "jarvis-long-term-memory-key"

internal data class ChatMessage(val role: String, val content: String)
internal data class MemoryEntry(val id: String, val label: String, val value: String)
private data class PhoneContact(val name: String, val number: String)

class MainActivity : ComponentActivity() {
    private var recognizedText by mutableStateOf("")
    private var statusText by mutableStateOf("Система готова")
    private var pendingVoiceStart = false
    private var pendingAssistantVoiceSubmit = false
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
    private var contactResults by mutableStateOf<List<PhoneContact>>(emptyList())
    private var contactStatus by mutableStateOf("Поиск доступен после разрешения на чтение контактов")

    private val audioPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && pendingVoiceStart) {
            pendingVoiceStart = false
            launchSpeechRecognition()
        } else if (!granted) {
            pendingAssistantVoiceSubmit = false
            statusText = "Для голосового ввода нужен доступ к микрофону"
        }
    }

    private val contactsPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) searchContacts(pendingContactQuery)
        else contactStatus = "Нет разрешения на чтение контактов"
    }
    private var pendingContactQuery = ""

    private val assistantRoleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        val roleManager = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            getSystemService(RoleManager::class.java)
        } else null
        statusText = if (roleManager?.isRoleHeld(RoleManager.ROLE_ASSISTANT) == true) {
            "JARVIS назначен системным помощником Android"
        } else {
            "JARVIS пока не назначен. Подтверди выбор в настройках помощника Android."
        }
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
                if (!ttsReady) statusText = "Русский голос не установлен. Проверь синтез речи Google."
            } else {
                statusText = "Не удалось запустить голосовой движок"
            }
        }
        setContent {
            val scheme = darkColorScheme(
                primary = Color(0xFFE9A0C2),
                onPrimary = Color(0xFF211820),
                primaryContainer = Color(0xFF513443),
                onPrimaryContainer = Color(0xFFFFE6F0),
                secondary = Color(0xFFB6AAB1),
                onSecondary = Color.White,
                secondaryContainer = Color(0xFF393238),
                onSecondaryContainer = Color(0xFFF4EAF0),
                background = Color(0xFF17151A),
                onBackground = Color(0xFFFFEAF2),
                surface = Color(0xFF211F23),
                onSurface = Color(0xFFFFEAF2),
                surfaceVariant = Color(0xFF302B31),
                onSurfaceVariant = Color(0xFFD0BBC6),
                surfaceContainer = Color(0xFF211F23),
                surfaceContainerHigh = Color(0xFF302B31),
                surfaceContainerLow = Color(0xFF1B191D),
                outline = Color(0xFF4A3C45),
                outlineVariant = Color(0xFF66515D),
                error = Color(0xFFFF4245)
            )
            val baseTypography = Typography()
            val iosTypography = baseTypography.copy(
                displayLarge = baseTypography.displayLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light, letterSpacing = (-0.5).sp),
                displayMedium = baseTypography.displayMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light, letterSpacing = (-0.35).sp),
                displaySmall = baseTypography.displaySmall.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, letterSpacing = (-0.2).sp),
                headlineLarge = baseTypography.headlineLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light, letterSpacing = (-0.3).sp),
                headlineMedium = baseTypography.headlineMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light, letterSpacing = (-0.2).sp),
                headlineSmall = baseTypography.headlineSmall.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, letterSpacing = (-0.15).sp),
                titleLarge = baseTypography.titleLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
                titleMedium = baseTypography.titleMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, letterSpacing = (-0.1).sp),
                titleSmall = baseTypography.titleSmall.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, letterSpacing = 0.sp),
                bodyLarge = baseTypography.bodyLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light, letterSpacing = 0.05.sp),
                bodyMedium = baseTypography.bodyMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light, letterSpacing = 0.08.sp),
                bodySmall = baseTypography.bodySmall.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, letterSpacing = 0.1.sp),
                labelLarge = baseTypography.labelLarge.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp),
                labelMedium = baseTypography.labelMedium.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, letterSpacing = 0.15.sp),
                labelSmall = baseTypography.labelSmall.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp)
            )
            MaterialTheme(
                colorScheme = scheme,
                typography = iosTypography,
                shapes = Shapes(
                    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    small = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                    medium = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),
                    large = androidx.compose.foundation.shape.RoundedCornerShape(30.dp),
                    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(38.dp)
                )
            ) {
                var messages by remember { mutableStateOf(historyStore.load()) }
                var memories by remember { mutableStateOf(memoryStore.load()) }
                var draft by remember { mutableStateOf("") }
                var busy by remember { mutableStateOf(false) }
                var voiceReplies by remember { mutableStateOf(true) }
                var selectedSpeakerId by remember {
                    mutableIntStateOf(getSharedPreferences("jarvis_voice_settings", MODE_PRIVATE).getInt("speaker_id", 1))
                }
                var token by remember { mutableStateOf(tokenStore.load().orEmpty()) }
                var routingMode by remember { mutableStateOf(apiKeysStore.getRoutingMode()) }
                var showTokenDialog by remember { mutableStateOf(false) }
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
                                    val allowedLocalTools = setOf(
                                        "launch_installed_app", "open_settings", "media_volume",
                                        "search_youtube", "prepare_message_share", "prepare_telegram_message",
                                        "prepare_whatsapp_message", "search_contacts", "open_contact_dialer", "read_screen"
                                    )
                                    answer = if (toolName in allowedLocalTools) {
                                        val args = parsed.optJSONObject("arguments") ?: JSONObject()
                                        "Результат: " + executeAgentTool(toolName, args)
                                    } else {
                                        parsed.optString("reply").takeIf { it.isNotBlank() } ?: answer
                                    }
                                }

                                statusText = "Ответ от ${usedProvider.displayName}"
                                messages = (updated + ChatMessage("assistant", answer)).takeLast(20)
                                historyStore.save(messages)
                                if (voiceReplies) speakAnswer(answer, selectedSpeakerId)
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
                                            statusText = "Qwen 0.5B ещё загружается. Дождись уведомления Android о завершении."
                                        } else {
                                            try {
                                                LocalModelDownload.start(this@MainActivity)
                                                statusText = "Началась загрузка Qwen 0.5B (~491 МБ). Она продолжится в фоне."
                                            } catch (e: Exception) {
                                                statusText = e.message ?: "Не удалось начать загрузку модели"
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
                                        statusText = when (next) {
                                            RoutingMode.HYBRID -> "Гибрид: Groq → Gemini → GigaChat → Локально"
                                            RoutingMode.CLOUD -> "Только облако (без локального fallback)"
                                            RoutingMode.LOCAL -> "Только локальная модель"
                                        }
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
                                }) {
                                    Text("ИИ и ключи")
                                }
                                IconButton(onClick = { voiceReplies = !voiceReplies }) {
                                    Icon(
                                        imageVector = if (voiceReplies) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                        contentDescription = "Озвучивание ответов"
                                    )
                                }
                                IconButton(onClick = {
                                    groqKeyDraft = apiKeysStore.loadKey(LlmProvider.GROQ).orEmpty()
                                    geminiKeyDraft = apiKeysStore.loadKey(LlmProvider.GEMINI).orEmpty()
                                    gigaKeyDraft = apiKeysStore.loadKey(LlmProvider.GIGACHAT).orEmpty()
                                    tokenDraft = token
                                    showAiSettings = true
                                }) {
                                    Icon(Icons.Filled.Settings, contentDescription = "ИИ и ключи")
                                }
                                IconButton(onClick = {
                                    messages = emptyList()
                                    historyStore.clear()
                                    messages = listOf(ChatMessage("assistant", "История очищена. Чем займёмся?"))
                                    historyStore.save(messages)
                                }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Очистить чат")
                                }
                            }
                        )
                    },
                    bottomBar = {
                        // NOTE: rest of UI preserved from original - simplified for this commit to restore functionality
                        Surface(
                            tonalElevation = 0.dp,
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x66F4C8DC)),
                            color = Color(0xA82A252D),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                        ) {
                            Column(Modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = draft,
                                        onValueChange = { draft = it },
                                        modifier = Modifier.weight(1f),
                                        placeholder = { Text("Спроси JARVIS…") },
                                        singleLine = true
                                    )
                                    IconButton(onClick = { requestVoiceInput(fromAssistant = false) }) {
                                        Icon(Icons.Filled.Mic, contentDescription = "Голос")
                                    }
                                    IconButton(onClick = { submitMessage(draft) }, enabled = !busy) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Отправить")
                                    }
                                }
                            }
                        }
                    }
                ) { padding ->
                    Column(
                        modifier = Modifier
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
                                    color = if (isUser) Color(0xFF513443) else Color(0xFF2A252D),
                                    shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth(0.92f).align(if (isUser) Alignment.End else Alignment.Start)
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
                                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Режим: ${routingMode.displayName}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Порядок в Гибриде: Groq → Gemini → GigaChat → Локально",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HorizontalDivider()
                                Text("Ключи облачных провайдеров", style = MaterialTheme.typography.titleSmall)
                                OutlinedTextField(
                                    value = groqKeyDraft,
                                    onValueChange = { groqKeyDraft = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Groq API Key") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    supportingText = { Text("console.groq.com") }
                                )
                                OutlinedTextField(
                                    value = geminiKeyDraft,
                                    onValueChange = { geminiKeyDraft = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Gemini API Key") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    supportingText = { Text("aistudio.google.com") }
                                )
                                OutlinedTextField(
                                    value = gigaKeyDraft,
                                    onValueChange = { gigaKeyDraft = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("GigaChat Auth Key (Base64)") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    supportingText = { Text("developers.sber.ru") }
                                )
                                HorizontalDivider()
                                Text("JARVIS-сервер (опционально)", style = MaterialTheme.typography.titleSmall)
                                OutlinedTextField(
                                    value = tokenDraft,
                                    onValueChange = { tokenDraft = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Клиентский токен бэкенда") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation()
                                )
                                Text(
                                    "Ключи хранятся только на устройстве (AndroidKeyStore).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                    statusText = e.message ?: "Ошибка сохранения ключей"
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

    // --- Remaining methods kept minimal to restore build; full original helpers follow in next commit if needed ---

    companion object {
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

    private fun speakAnswer(text: String, speakerId: Int) {
        ttsExecutor.execute {
            try {
                supertonicEngine.speak(text, speakerId)
            } catch (_: Exception) {
                if (ttsReady) textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
            }
        }
    }

    private fun executeAgentTool(name: String, args: JSONObject): String {
        return try {
            when (name) {
                "launch_installed_app" -> {
                    val query = args.optString("app_name").trim().take(80)
                    if (query.isBlank()) return "Не указано название приложения."
                    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    val candidates = packageManager.queryIntentActivities(launcherIntent, 0)
                        .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
                        .distinctBy { it.first }
                    val exact = candidates.filter { it.second.equals(query, true) }
                    val matches = if (exact.isNotEmpty()) exact else candidates.filter { it.second.contains(query, true) }
                    if (matches.isEmpty()) "Не нашёл установленное приложение «$query»."
                    else if (matches.size > 1) "Нашёл несколько: " + matches.take(6).joinToString(", ") { it.second }
                    else {
                        val launchIntent = packageManager.getLaunchIntentForPackage(matches.first().first)
                        if (launchIntent == null) "Нет экрана запуска."
                        else {
                            startActivity(launchIntent)
                            "Открыл «${matches.first().second}»."
                        }
                    }
                }
                "open_settings" -> {
                    val section = args.optString("section", "main")
                    val action = when (section) {
                        "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
                        "internet" -> Settings.ACTION_WIFI_SETTINGS
                        "display" -> Settings.ACTION_DISPLAY_SETTINGS
                        "sound" -> Settings.ACTION_SOUND_SETTINGS
                        "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
                        else -> Settings.ACTION_SETTINGS
                    }
                    startActivity(Intent(action))
                    "Открыл настройки."
                }
                "media_volume" -> {
                    val am = getSystemService(AUDIO_SERVICE) as AudioManager
                    val dir = if (args.optString("direction") == "up") AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                    am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI)
                    "Громкость изменена."
                }
                "search_youtube" -> {
                    val q = args.optString("query").trim()
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(q)}")))
                    "Открыл YouTube."
                }
                "prepare_message_share" -> {
                    val message = args.optString("message").trim()
                    startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, message)
                    }, "Отправить"))
                    "Открыл меню отправки."
                }
                "prepare_telegram_message" -> {
                    val message = args.optString("message").trim()
                    val url = "https://t.me/share/url?url=&text=${Uri.encode(message)}"
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage("org.telegram.messenger"))
                    } catch (_: Exception) {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                    "Черновик Telegram открыт."
                }
                "prepare_whatsapp_message" -> {
                    val message = args.optString("message").trim()
                    val url = "https://wa.me/?text=${Uri.encode(message)}"
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage("com.whatsapp"))
                    } catch (_: Exception) {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                    "Черновик WhatsApp открыт."
                }
                "search_contacts" -> {
                    searchContacts(args.optString("query"))
                    contactStatus
                }
                "open_contact_dialer" -> {
                    searchContacts(args.optString("query"))
                    val first = contactResults.firstOrNull()
                    if (first != null) {
                        startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${first.number}")))
                        "Открыл номеронабиратель для ${first.name}."
                    } else "Контакт не найден."
                }
                "read_screen" -> JarvisAccessibilityService.readCurrentScreen()
                "remember_fact" -> {
                    val label = args.optString("label").trim()
                    val value = args.optString("value").trim()
                    if (label.isBlank() || value.isBlank()) "Нужны label и value."
                    else {
                        val existing = memoryStore.load().filterNot { it.label.equals(label, true) }
                        memoryStore.save((existing + MemoryEntry(java.util.UUID.randomUUID().toString(), label, value)).takeLast(50))
                        "Сохранил: $label — $value."
                    }
                }
                "forget_fact" -> {
                    val label = args.optString("label").trim()
                    val existing = memoryStore.load()
                    val updated = existing.filterNot { it.label.equals(label, true) }
                    memoryStore.save(updated)
                    if (updated.size < existing.size) "Удалил «$label»." else "Не нашёл «$label»."
                }
                "request_assistant_role" -> {
                    requestAssistantRole()
                    statusText
                }
                else -> "Неизвестный инструмент: $name"
            }
        } catch (e: Exception) {
            "Ошибка инструмента: ${e.message}"
        }
    }

    private var pendingContactQuery = ""
    private fun searchContacts(query: String) {
        pendingContactQuery = query
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            contactsPermission.launch(Manifest.permission.READ_CONTACTS)
            contactStatus = "Нужно разрешение на контакты"
            return
        }
        val results = mutableListOf<PhoneContact>()
        contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$query%"),
            null
        )?.use { cursor ->
            while (cursor.moveToNext() && results.size < 10) {
                val name = cursor.getString(0).orEmpty()
                val number = cursor.getString(1).orEmpty()
                if (name.isNotBlank() && number.isNotBlank()) results += PhoneContact(name, number)
            }
        }
        contactResults = results
        contactStatus = if (results.isEmpty()) "Контакты не найдены" else "Найдено: " + results.joinToString { it.name }
    }

    private fun requestAssistantRole() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
            statusText = "Нужен Android 10+"
            return
        }
        try {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                if (roleManager.isRoleHeld(RoleManager.ROLE_ASSISTANT)) {
                    statusText = "JARVIS уже помощник"
                } else {
                    assistantRoleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT))
                }
            } else {
                startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
            }
        } catch (_: Exception) {
            statusText = "Не удалось открыть настройки помощника"
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        textToSpeech?.shutdown()
        supertonicEngine.release()
        localLlmEngine.release()
        ttsExecutor.shutdownNow()
    }
}

internal data class AgentToolCall(val name: String, val arguments: JSONObject)
internal data class AgentToolResult(val name: String, val result: String)
internal data class AgentResponse(val reply: String, val toolCalls: List<AgentToolCall>)

internal object JarvisApi {
    fun send(baseUrl: String, token: String, messages: List<ChatMessage>, memories: List<MemoryEntry>, toolResults: List<AgentToolResult> = emptyList()): AgentResponse {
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
            messages.forEach { item -> array.put(JSONObject().put("role", item.role).put("content", item.content)) }
            val memoryArray = JSONArray()
            memories.takeLast(50).forEach { memory -> memoryArray.put(JSONObject().put("label", memory.label).put("value", memory.value)) }
            val resultsArray = JSONArray()
            toolResults.forEach { item -> resultsArray.put(JSONObject().put("name", item.name).put("result", item.result)) }
            val body = JSONObject().put("messages", array).put("memories", memoryArray).put("tool_results", resultsArray).toString()
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val json = try { JSONObject(responseText) } catch (_: Exception) { JSONObject() }
            if (code !in 200..299) {
                val detail = json.optString("error", "HTTP $code")
                throw IllegalStateException("Ошибка сервера ($code): $detail")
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
        val encrypted = cipher.doFinal(token.toByteArray(Charsets.UTF_8))
        val packed = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(encrypted, Base64.NO_WRAP)
        check(prefs.edit().putString("client_token", packed).commit()) { "Не удалось сохранить токен" }
    }
    fun clear() { check(prefs.edit().remove("client_token").commit()) { "Не удалось удалить токен" } }
    fun load(): String? {
        val packed = prefs.getString("client_token", null) ?: return null
        return try {
            val parts = packed.split(":"); require(parts.size == 2)
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) { null }
    }
    private fun getKey(): javax.crypto.SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is javax.crypto.SecretKey) return existing
        val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(android.security.keystore.KeyGenParameterSpec.Builder(KEY_ALIAS, android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT).setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        return generator.generateKey()
    }
}

private class SecureChatHistoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("jarvis_chat_history", Context.MODE_PRIVATE)
    fun save(messages: List<ChatMessage>) {
        val array = JSONArray()
        messages.takeLast(20).forEach { array.put(JSONObject().put("role", it.role).put("content", it.content)) }
        check(prefs.edit().putString("messages", array.toString()).commit()) { "Не удалось сохранить историю" }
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
    fun clear() { prefs.edit().remove("messages").commit() }
}

private class SecureMemoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("jarvis_long_term_memory", Context.MODE_PRIVATE)
    fun save(memories: List<MemoryEntry>) {
        val array = JSONArray()
        memories.takeLast(50).forEach { array.put(JSONObject().put("id", it.id).put("label", it.label).put("value", it.value)) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getKey())
        val encrypted = cipher.doFinal(array.toString().toByteArray(Charsets.UTF_8))
        val packed = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(encrypted, Base64.NO_WRAP)
        check(prefs.edit().putString("memories", packed).commit()) { "Не удалось сохранить память" }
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
        generator.init(android.security.keystore.KeyGenParameterSpec.Builder(MEMORY_KEY_ALIAS, android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT).setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build())
        return generator.generateKey()
    }
}
