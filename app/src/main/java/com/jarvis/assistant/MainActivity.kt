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
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFF00D9FF),
                background = Color(0xFF07111B),
                surface = Color(0xFF101F2D)
            )) {
                var token by remember { mutableStateOf(tokenStore.load().orEmpty()) }
                var messages by remember { mutableStateOf(historyStore.load()) }
                var memories by remember { mutableStateOf(memoryStore.load()) }
                var memoryLabel by remember { mutableStateOf("") }
                var memoryValue by remember { mutableStateOf("") }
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
                        OutlinedButton(
                            onClick = { requestAssistantRole() },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Назначить JARVIS помощником Android") }
                        Text(
                            "После назначения системный вызов помощника сможет открыть JARVIS. Постоянное распознавание слова «Джарвис» зависит от поддержки Android и HyperOS.",
                            color = Color.LightGray,
                            style = MaterialTheme.typography.bodySmall
                        )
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
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF102536))) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text("ДОЛГОВРЕМЕННАЯ ПАМЯТЬ", color = Color(0xFF00D9FF))
                                Text("Сохраняй важные факты и связи. Они останутся даже после очистки истории чата.", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                OutlinedTextField(value = memoryLabel, onValueChange = { memoryLabel = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Что запомнить (например, Мама)") }, singleLine = true)
                                OutlinedTextField(value = memoryValue, onValueChange = { memoryValue = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Значение (например, Лена)") }, singleLine = true)
                                Button(onClick = {
                                    val label = memoryLabel.trim()
                                    val value = memoryValue.trim()
                                    if (label.isNotBlank() && value.isNotBlank() && label.length <= 80 && value.length <= 300) {
                                        val updatedMemories = (memories.filterNot { it.label.equals(label, ignoreCase = true) } + MemoryEntry(java.util.UUID.randomUUID().toString(), label, value)).takeLast(50)
                                        try { memoryStore.save(updatedMemories); memories = updatedMemories; memoryLabel = ""; memoryValue = ""; statusText = "Запись сохранена в защищённую память" }
                                        catch (_: Exception) { statusText = "Не удалось сохранить память" }
                                    } else statusText = "Заполни оба поля (до 80 и 300 символов)"
                                }, enabled = !busy && memoryLabel.isNotBlank() && memoryValue.isNotBlank()) { Text("Запомнить") }
                                memories.forEach { entry ->
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(Modifier.weight(1f)) { Text(entry.label, color = Color.White); Text(entry.value, color = Color.LightGray, style = MaterialTheme.typography.bodySmall) }
                                        TextButton(onClick = { val updated = memories.filterNot { it.id == entry.id }; try { memoryStore.save(updated); memories = updated; statusText = "Запись удалена из памяти" } catch (_: Exception) { statusText = "Не удалось удалить запись" } }, enabled = !busy) { Text("Удалить") }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        var contactQuery by remember { mutableStateOf("") }
                        var contactToDial by remember { mutableStateOf<PhoneContact?>(null) }
                        var youtubeQuery by remember { mutableStateOf("") }
                        var whatsappDraft by remember { mutableStateOf("") }
                        var confirmWhatsApp by remember { mutableStateOf(false) }
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF102536))) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text("КОНТАКТЫ И ЗВОНКИ", color = Color(0xFF00D9FF))
                                Text("Найди человека в телефонной книге. Перед вызовом JARVIS попросит подтверждение.", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                OutlinedTextField(
                                    value = contactQuery,
                                    onValueChange = { contactQuery = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Имя контакта") },
                                    placeholder = { Text("Например: мама или Лена") },
                                    singleLine = true
                                )
                                Button(
                                    onClick = {
                                        val query = contactQuery.trim()
                                        if (query.isBlank()) contactStatus = "Введи имя контакта"
                                        else if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) searchContacts(query)
                                        else { pendingContactQuery = query; contactsPermission.launch(Manifest.permission.READ_CONTACTS) }
                                    },
                                    enabled = !busy && contactQuery.isNotBlank()
                                ) { Text("Найти контакт") }
                                Text(contactStatus, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                contactResults.forEach { contact ->
                                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column(Modifier.weight(1f)) {
                                            Text(contact.name, color = Color.White)
                                            Text(contact.number, color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                        }
                                        TextButton(onClick = { contactToDial = contact }) { Text("Позвонить") }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF102536))) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text("ПРИЛОЖЕНИЯ И ИНТЕГРАЦИИ", color = Color(0xFF00D9FF))
                                Text("JARVIS открывает приложения и подготавливает действия. Отправка сообщений остаётся под твоим контролем.", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { openExternalApp("org.telegram.messenger", "https://t.me/") }, modifier = Modifier.weight(1f)) { Text("Telegram") }
                                    OutlinedButton(onClick = { openExternalApp("com.whatsapp", "https://wa.me/") }, modifier = Modifier.weight(1f)) { Text("WhatsApp") }
                                }
                                OutlinedButton(onClick = { openExternalApp("com.google.android.youtube", "https://www.youtube.com/") }, modifier = Modifier.fillMaxWidth()) { Text("Открыть YouTube") }
                                OutlinedTextField(value = youtubeQuery, onValueChange = { youtubeQuery = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Поиск видео на YouTube") }, singleLine = true)
                                OutlinedButton(onClick = { openYouTubeSearch(youtubeQuery.trim()) }, enabled = youtubeQuery.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Найти видео") }
                                OutlinedTextField(value = whatsappDraft, onValueChange = { whatsappDraft = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Текст сообщения WhatsApp") }, placeholder = { Text("Напиши сообщение…") })
                                Button(onClick = { confirmWhatsApp = true }, enabled = whatsappDraft.isNotBlank() && !busy, modifier = Modifier.fillMaxWidth()) { Text("Подготовить сообщение WhatsApp") }
                            }
                        }
                        if (confirmWhatsApp) {
                            AlertDialog(
                                onDismissRequest = { confirmWhatsApp = false },
                                title = { Text("Открыть WhatsApp?") },
                                text = { Text("JARVIS передаст подготовленный текст в WhatsApp. Выбери получателя и нажми «Отправить» самостоятельно.\n\n${whatsappDraft.take(500)}") },
                                confirmButton = {
                                    TextButton(onClick = {
                                        val draft = whatsappDraft.trim()
                                        confirmWhatsApp = false
                                        openWhatsAppDraft(draft)
                                    }) { Text("Продолжить") }
                                },
                                dismissButton = {
                                    TextButton(onClick = { confirmWhatsApp = false }) { Text("Отмена") }
                                }
                            )
                        }
                        if (contactToDial != null) {
                            AlertDialog(
                                onDismissRequest = { contactToDial = null },
                                title = { Text("Подтвердить звонок?") },
                                text = { Text("Открыть приложение телефона для звонка контакту «${contactToDial?.name}» по номеру ${contactToDial?.number}?") },
                                confirmButton = {
                                    TextButton(onClick = {
                                        val chosen = contactToDial
                                        contactToDial = null
                                        if (chosen != null) openDialer(chosen.number)
                                    }) { Text("Да, открыть звонок") }
                                },
                                dismissButton = {
                                    TextButton(onClick = { contactToDial = null }) { Text("Отмена") }
                                }
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF102536))) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text("УПРАВЛЕНИЕ ТЕЛЕФОНОМ", color = Color(0xFF00D9FF))
                                Text("JARVIS открывает системные панели Android. Изменения Wi-Fi, Bluetooth и других параметров подтверждай в настройках телефона.", color = Color.LightGray, style = MaterialTheme.typography.bodySmall)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { openSystemSettings(Settings.Panel.ACTION_INTERNET_CONNECTIVITY) }, modifier = Modifier.weight(1f)) { Text("Интернет") }
                                    OutlinedButton(onClick = { openSystemSettings(Settings.ACTION_BLUETOOTH_SETTINGS) }, modifier = Modifier.weight(1f)) { Text("Bluetooth") }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { openSystemSettings(Settings.ACTION_SOUND_SETTINGS) }, modifier = Modifier.weight(1f)) { Text("Звук") }
                                    OutlinedButton(onClick = { openSystemSettings(Settings.ACTION_DISPLAY_SETTINGS) }, modifier = Modifier.weight(1f)) { Text("Экран") }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { openSystemSettings(Settings.ACTION_BATTERY_SAVER_SETTINGS) }, modifier = Modifier.weight(1f)) { Text("Батарея") }
                                    OutlinedButton(onClick = { openSystemSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:" + packageName) }, modifier = Modifier.weight(1f)) { Text("Настройки JARVIS") }
                                }
                                Text("Громкость мультимедиа", color = Color.White, modifier = Modifier.padding(top = 8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { adjustMediaVolume(false) }, modifier = Modifier.weight(1f)) { Text("Тише −") }
                                    OutlinedButton(onClick = { adjustMediaVolume(true) }, modifier = Modifier.weight(1f)) { Text("Громче +") }
                                }
                                OutlinedButton(onClick = { openSystemSettings(Settings.ACTION_SETTINGS) }, modifier = Modifier.fillMaxWidth()) { Text("Все настройки телефона") }
                            }
                        }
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
                                                    JarvisApi.send(BACKEND_URL, activeToken, updated, memories)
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
                        Text("Версия 0.7.0", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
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

private object JarvisApi {
    fun send(baseUrl: String, token: String, messages: List<ChatMessage>, memories: List<MemoryEntry>): String {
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
            val body = JSONObject().put("messages", array).put("memories", memoryArray).toString()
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