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
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.Send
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
private const val MEMORY_KEY_ALIAS = "jarvis-long-term-memory-key"

private data class ChatMessage(val role: String, val content: String)
private data class MemoryEntry(val id: String, val label: String, val value: String)
private data class PhoneContact(val name: String, val number: String)

class MainActivity : ComponentActivity() {
    private var recognizedText by mutableStateOf("")
    private var statusText by mutableStateOf("Система готова")
    private var pendingVoiceStart = false
    private lateinit var tokenStore: SecureTokenStore
    private lateinit var historyStore: SecureChatHistoryStore
    private lateinit var memoryStore: SecureMemoryStore
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var contactResults by mutableStateOf<List<PhoneContact>>(emptyList())
    private var contactStatus by mutableStateOf("Поиск доступен после разрешения на чтение контактов")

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

    private val contactsPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) searchContacts(pendingContactQuery)
        else contactStatus = "Нет разрешения на чтение контактов"
    }
    private var pendingContactQuery = ""

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tokenStore = SecureTokenStore(this)
        historyStore = SecureChatHistoryStore(this)
        memoryStore = SecureMemoryStore(this)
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
            val scheme = if (android.os.Build.VERSION.SDK_INT >= 31) {
                dynamicDarkColorScheme(this@MainActivity)
            } else {
                darkColorScheme(
                    primary = Color(0xFFB8C7FA),
                    secondary = Color(0xFFBBC7E8),
                    background = Color(0xFF101318),
                    surface = Color(0xFF191D24)
                )
            }
            MaterialTheme(colorScheme = scheme) {
                var messages by remember { mutableStateOf(historyStore.load()) }
                var memories by remember { mutableStateOf(memoryStore.load()) }
                var draft by remember { mutableStateOf("") }
                var busy by remember { mutableStateOf(false) }
                var voiceReplies by remember { mutableStateOf(true) }
                var token by remember { mutableStateOf(tokenStore.load().orEmpty()) }
                val scope = rememberCoroutineScope()
                val listState = androidx.compose.foundation.lazy.rememberLazyListState()
                LaunchedEffect(recognizedText) {
                    if (recognizedText.isNotBlank()) {
                        draft = recognizedText
                        recognizedText = ""
                    }
                }

                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Scaffold(
                        topBar = {
                            CenterAlignedTopAppBar(
                                title = {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("JARVIS", style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            if (busy) "Выполняю запрос…" else "ИИ-агент",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                actions = {
                                    IconButton(onClick = { voiceReplies = !voiceReplies }) {
                                        Icon(
                                            imageVector = if (voiceReplies) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                            contentDescription = "Озвучивание ответов"
                                        )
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
                            Surface(
                                tonalElevation = 3.dp,
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconButton(
                                        onClick = { requestVoiceInput() },
                                        enabled = !busy
                                    ) {
                                        Icon(Icons.Filled.Mic, contentDescription = "Голосовой ввод")
                                    }
                                    OutlinedTextField(
                                        value = draft,
                                        onValueChange = { draft = it },
                                        modifier = Modifier.weight(1f),
                                        placeholder = { Text("Расскажи, что нужно…") },
                                        maxLines = 5,
                                        shape = MaterialTheme.shapes.extraLarge
                                    )
                                    FilledIconButton(
                                        onClick = {
                                            val text = draft.trim()
                                            if (text.isNotBlank() && !busy) {
                                                draft = ""
                                                val userMessage = ChatMessage("user", text)
                                                val updated = (messages + userMessage).takeLast(20)
                                                messages = updated
                                                historyStore.save(updated)
                                                if (token.isBlank()) {
                                                    val warning = "Подключение JARVIS не настроено. Нужен клиентский токен сервера; он хранится только в защищённом хранилище телефона."
                                                    messages = (updated + ChatMessage("assistant", warning)).takeLast(20)
                                                    historyStore.save(messages)
                                                } else {
                                                    busy = true
                                                    scope.launch {
                                                        try {
                                                            val first = withContext(Dispatchers.IO) {
                                                                JarvisApi.send(BACKEND_URL, token, updated, memoryStore.load())
                                                            }
                                                            val answer = if (first.toolCalls.isNotEmpty()) {
                                                                val results = first.toolCalls.map { call ->
                                                                    AgentToolResult(call.name, executeAgentTool(call.name, call.arguments))
                                                                }
                                                                withContext(Dispatchers.IO) {
                                                                    JarvisApi.send(BACKEND_URL, token, updated, memoryStore.load(), results).reply
                                                                }
                                                            } else first.reply
                                                            messages = (updated + ChatMessage("assistant", answer)).takeLast(20)
                                                            historyStore.save(messages)
                                                            if (voiceReplies) speakAnswer(answer)
                                                        } catch (e: Exception) {
                                                            val error = e.message ?: "Не удалось связаться с сервером"
                                                            messages = (updated + ChatMessage("assistant", "Ошибка: $error")).takeLast(20)
                                                            historyStore.save(messages)
                                                        } finally {
                                                            busy = false
                                                        }
                                                    }
                                                }
                                            }
                                        },
                                        enabled = draft.isNotBlank() && !busy
                                    ) {
                                        if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                        else Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Отправить")
                                    }
                                }
                            }
                        }
                    ) { padding ->
                        androidx.compose.foundation.lazy.LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().padding(padding),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (messages.isEmpty()) {
                                item {
                                    Column(
                                        Modifier.fillMaxWidth().padding(top = 56.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Surface(
                                            shape = MaterialTheme.shapes.extraLarge,
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier.size(76.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Filled.AutoAwesome,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(38.dp),
                                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(18.dp))
                                        Text("Привет. Я JARVIS.", style = MaterialTheme.typography.headlineSmall)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            "Я слушаю. Просто расскажи, чем помочь.",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Spacer(Modifier.height(20.dp))
                                        Text(
                                            "Можно говорить со мной обычными словами — я сам разберусь.",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                            items(messages.size) { index ->
                                val message = messages[index]
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (message.role == "user") Arrangement.End else Arrangement.Start
                                ) {
                                    Surface(
                                        color = if (message.role == "user") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = if (message.role == "user") MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        shape = MaterialTheme.shapes.extraLarge,
                                        modifier = Modifier.widthIn(max = 340.dp)
                                    ) {
                                        Text(
                                            message.content,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                }
                            }
                            if (busy) {
                                item {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Text("JARVIS думает…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }


    private fun executeAgentTool(name: String, args: JSONObject): String {
        return try {
            when (name) {
                "launch_app" -> {
                    val app = args.optString("app")
                    val target = when (app) {
                        "telegram" -> Triple("org.telegram.messenger", "https://t.me/", "Telegram")
                        "whatsapp" -> Triple("com.whatsapp", "https://wa.me/", "WhatsApp")
                        "youtube" -> Triple("com.google.android.youtube", "https://www.youtube.com/", "YouTube")
                        else -> return "Отказ: приложение не входит в разрешённый список."
                    }
                    openExternalApp(target.first, target.second)
                    "Открыт запуск приложения ${target.third}; если приложения нет, откроется веб-версия."
                }
                "media_volume" -> {
                    val direction = args.optString("direction")
                    if (direction !in listOf("up", "down")) return "Отказ: неизвестное направление громкости."
                    adjustMediaVolume(direction == "up")
                    if (direction == "up") "Громкость мультимедиа увеличена." else "Громкость мультимедиа уменьшена."
                }
                "open_settings" -> {
                    val section = args.optString("section")
                    val action = when (section) {
                        "main" -> Settings.ACTION_SETTINGS
                        "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
                        "internet" -> Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                        "display" -> Settings.ACTION_DISPLAY_SETTINGS
                        "sound" -> Settings.ACTION_SOUND_SETTINGS
                        "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
                        else -> return "Отказ: неизвестный раздел настроек."
                    }
                    openSystemSettings(action)
                    "Открыл раздел настроек: $section."
                }
                "search_contacts" -> {
                    val query = args.optString("query").trim().take(80)
                    if (query.isBlank()) return "Не указано имя контакта."
                    if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                        pendingContactQuery = query
                        contactsPermission.launch(Manifest.permission.READ_CONTACTS)
                        "Android запросил разрешение на чтение контактов. Разреши доступ и затем попроси меня найти контакт ещё раз."
                    } else {
                        searchContacts(query)
                        if (contactResults.isEmpty()) "Контакт «$query» не найден."
                        else "Найдено:\n" + contactResults.joinToString("\n") { "${it.name}: ${it.number}" }
                    }
                }
                "prepare_whatsapp_message" -> {
                    val message = args.optString("message").trim().take(2000)
                    if (message.isBlank()) return "Текст сообщения пуст."
                    openWhatsAppDraft(message)
                    "Открыл черновик WhatsApp. Выбери получателя, проверь текст и нажми «Отправить» самостоятельно. Автоматическая отправка не выполнялась."
                }
                "search_youtube" -> {
                    val query = args.optString("query").trim().take(200)
                    if (query.isBlank()) return "Не указан запрос для YouTube."
                    openYouTubeSearch(query)
                    "Открыл поиск YouTube по запросу: $query."
                }
                "remember_fact" -> {
                    val label = args.optString("label").trim().take(80)
                    val value = args.optString("value").trim().take(300)
                    if (label.isBlank() || value.isBlank()) return "Не хватает названия или значения факта."
                    val existing = memoryStore.load().filterNot { it.label.equals(label, true) }
                    memoryStore.save((existing + MemoryEntry(java.util.UUID.randomUUID().toString(), label, value)).takeLast(50))
                    "Сохранил в долговременную память: $label — $value."
                }
                "forget_fact" -> {
                    val label = args.optString("label").trim().take(80)
                    if (label.isBlank()) return "Не указано название записи."
                    val existing = memoryStore.load()
                    val updated = existing.filterNot { it.label.equals(label, true) }
                    memoryStore.save(updated)
                    if (updated.size == existing.size) "Не нашёл запись «$label» в памяти."
                    else "Удалил запись «$label» из долговременной памяти."
                }
                else -> "Действие отклонено: неизвестный инструмент."
            }
        } catch (e: SecurityException) {
            "Android не разрешил действие: ${e.message ?: "нужно разрешение"}."
        } catch (e: Exception) {
            "Не удалось выполнить действие: ${e.message ?: "ошибка телефона"}."
        }
    }

    private fun executeChatCommand(raw: String, currentMemories: List<MemoryEntry>): String? {
        val command = raw.trim()
        val lower = command.lowercase(Locale.ROOT)

        if (lower.startsWith("/token ")) {
            val value = command.substringAfter(' ').trim()
            return try {
                tokenStore.save(value)
                "Подключение сохранено в защищённом хранилище. Теперь можешь писать обычные запросы."
            } catch (_: Exception) {
                "Не удалось сохранить токен. Проверь команду и попробуй снова."
            }
        }

        if (lower == "/память" || lower == "покажи память" || lower == "что ты помнишь") {
            return if (currentMemories.isEmpty()) "Долговременная память пока пуста. Добавить факт: /запомни Мама = Лена"
            else "Сохранённые факты:\n" + currentMemories.joinToString("\n") { "• ${it.label}: ${it.value}" }
        }

        if (lower.startsWith("/запомни ")) {
            val pair = command.removePrefix("/запомни ").split("=", limit = 2)
            if (pair.size != 2 || pair[0].isBlank() || pair[1].isBlank()) {
                return "Формат: /запомни Мама = Лена"
            }
            val label = pair[0].trim()
            val value = pair[1].trim()
            if (label.length > 80 || value.length > 300) return "Слишком длинная запись (максимум 80 и 300 символов)."
            return try {
                val updated = (currentMemories.filterNot { it.label.equals(label, true) } +
                    MemoryEntry(java.util.UUID.randomUUID().toString(), label, value)).takeLast(50)
                memoryStore.save(updated)
                "Запомнил: $label = $value"
            } catch (_: Exception) {
                "Не удалось сохранить запись в память."
            }
        }

        if (lower.startsWith("/забудь ")) {
            val label = command.substringAfter(' ').trim()
            if (label.isBlank()) return "Укажи название записи: /забудь Мама"
            return try {
                val updated = currentMemories.filterNot { it.label.equals(label, true) }
                memoryStore.save(updated)
                "Удалил запись «$label» из долговременной памяти."
            } catch (_: Exception) {
                "Не удалось удалить запись."
            }
        }

        if (lower.startsWith("/контакт ") || lower.startsWith("найди контакт ")) {
            val query = command.substringAfter(' ').trim()
            if (query.isBlank()) return "Укажи имя: /контакт мама"
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                pendingContactQuery = query
                contactsPermission.launch(Manifest.permission.READ_CONTACTS)
                return "Android запросит разрешение на чтение контактов. После разрешения повтори команду /контакт $query"
            }
            searchContacts(query)
            return if (contactResults.isEmpty()) "Контакт «$query» не найден."
            else "Нашёл контакты:\n" + contactResults.joinToString("\n") { "• ${it.name}: ${it.number}" } +
                "\nДля звонка пока используй команду /позвонить и выбери номер в приложении телефона."
        }

        if (lower.startsWith("/позвонить ")) {
            val query = command.substringAfter(' ').trim()
            if (query.isBlank()) return "Укажи имя контакта: /позвонить мама"
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                pendingContactQuery = query
                contactsPermission.launch(Manifest.permission.READ_CONTACTS)
                return "Нужно разрешение на чтение контактов. После разрешения повтори команду."
            }
            searchContacts(query)
            return if (contactResults.isEmpty()) "Не нашёл контакт «$query»."
            else {
                val contact = contactResults.first()
                startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(contact.number)}")))
                "Открыл номер ${contact.name} в приложении телефона. Проверь номер и сам нажми вызов."
            }
        }

        if (lower.contains("открой telegram") || lower.contains("открой телеграм")) {
            openExternalApp("org.telegram.messenger", "https://t.me/")
            return "Открываю Telegram."
        }
        if (lower.contains("открой whatsapp") || lower.contains("открой ватсап")) {
            openExternalApp("com.whatsapp", "https://wa.me/")
            return "Открываю WhatsApp."
        }
        if (lower.contains("открой youtube") || lower.contains("открой ютуб")) {
            openExternalApp("com.google.android.youtube", "https://www.youtube.com/")
            return "Открываю YouTube."
        }
        if (lower.startsWith("/youtube ") || lower.startsWith("найди на youtube ") || lower.startsWith("найди на ютубе ")) {
            val query = command.substringAfter(' ').trim()
            if (query.isBlank()) return "Напиши поисковый запрос: /youtube космос"
            openYouTubeSearch(query)
            return "Открываю поиск YouTube: $query"
        }
        if (lower == "громче" || lower == "сделай громче" || lower == "/громче") {
            adjustMediaVolume(true)
            return "Увеличиваю громкость мультимедиа на одно деление."
        }
        if (lower == "тише" || lower == "сделай тише" || lower == "/тише") {
            adjustMediaVolume(false)
            return "Уменьшаю громкость мультимедиа на одно деление."
        }
        if (lower == "открой настройки" || lower == "/настройки") {
            openSystemSettings(Settings.ACTION_SETTINGS)
            return "Открываю системные настройки Android."
        }
        if (lower == "открой bluetooth" || lower == "открой блютуз") {
            openSystemSettings(Settings.ACTION_BLUETOOTH_SETTINGS)
            return "Открываю настройки Bluetooth."
        }
        if (lower == "открой интернет" || lower == "открой wi-fi" || lower == "открой wifi") {
            openSystemSettings(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
            return "Открываю панель подключения к интернету."
        }
        if (lower.startsWith("/whatsapp ")) {
            val message = command.substringAfter(' ').trim()
            if (message.isBlank()) return "Напиши текст: /whatsapp Привет!"
            openWhatsAppDraft(message)
            return "Подготовил черновик WhatsApp. Выбери получателя и проверь сообщение; отправку нужно подтвердить в самом приложении."
        }
        return null
    }

    private fun openExternalApp(packageName: String, fallbackUrl: String) {
        try {
            val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply { setPackage(packageName) }
            try { startActivity(appIntent) }
            catch (_: Exception) { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl))) }
            statusText = "Открываю приложение"
        } catch (_: Exception) { statusText = "Не удалось открыть приложение или ссылку" }
    }

    private fun openYouTubeSearch(query: String) {
        if (query.isBlank()) return
        val url = "https://www.youtube.com/results?search_query=${Uri.encode(query)}"
        try {
            val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply { setPackage("com.google.android.youtube") }
            try { startActivity(appIntent) }
            catch (_: Exception) { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            statusText = "Открываю результаты поиска YouTube"
        } catch (_: Exception) { statusText = "Не удалось открыть поиск YouTube" }
    }

    private fun openWhatsAppDraft(message: String) {
        if (message.isBlank()) return
        val url = "https://wa.me/?text=${Uri.encode(message)}"
        try {
            val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply { setPackage("com.whatsapp") }
            try { startActivity(appIntent) }
            catch (_: Exception) { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            statusText = "Черновик открыт. Выбери получателя и отправь сообщение вручную."
        } catch (_: Exception) { statusText = "Не удалось открыть WhatsApp" }
    }

    private fun requestAssistantRole() {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
            statusText = "Роль системного помощника требует Android 10 или новее"
            return
        }
        try {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                startActivity(roleManager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT))
            } else {
                startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
                statusText = "Открой раздел «Цифровой помощник» и проверь доступные варианты"
            }
        } catch (_: Exception) {
            statusText = "Не удалось открыть выбор системного помощника"
        }
    }

    private fun openSystemSettings(action: String, data: String? = null) {
        try {
            val intent = Intent(action).apply {
                if (data != null) this.data = Uri.parse(data)
            }
            startActivity(intent)
            statusText = "Открыты системные настройки"
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
                statusText = "Открыты общие настройки Android"
            } catch (_: Exception) {
                statusText = "Не удалось открыть настройки"
            }
        }
    }

    private fun adjustMediaVolume(louder: Boolean) {
        try {
            val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            audio.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                if (louder) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
                AudioManager.FLAG_SHOW_UI
            )
            statusText = if (louder) "Громкость увеличена" else "Громкость уменьшена"
        } catch (_: Exception) {
            statusText = "Не удалось изменить громкость"
        }
    }

    private fun searchContacts(query: String) {
        try {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            val found = mutableListOf<PhoneContact>()
            contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$query%"),
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
            )?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                while (cursor.moveToNext() && found.size < 10) {
                    val name = cursor.getString(nameIndex).orEmpty()
                    val number = cursor.getString(numberIndex).orEmpty()
                    if (name.isNotBlank() && number.isNotBlank()) found.add(PhoneContact(name, number))
                }
            }
            contactResults = found.distinctBy { it.number }
            contactStatus = if (contactResults.isEmpty()) "Контакты не найдены" else "Найдено: ${contactResults.size}. Выбери нужного человека."
        } catch (_: SecurityException) {
            contactStatus = "Нет доступа к контактам. Разреши его в настройках Android."
        } catch (_: Exception) {
            contactStatus = "Не удалось прочитать контакты"
        }
    }

    private fun openDialer(number: String) {
        try {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(number)}")))
        } catch (_: Exception) {
            contactStatus = "Не удалось открыть приложение телефона"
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

private data class AgentToolCall(val name: String, val arguments: JSONObject)
private data class AgentToolResult(val name: String, val result: String)
private data class AgentResponse(val reply: String, val toolCalls: List<AgentToolCall>)

private object JarvisApi {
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
            messages.forEach { item ->
                array.put(JSONObject().put("role", item.role).put("content", item.content))
            }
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