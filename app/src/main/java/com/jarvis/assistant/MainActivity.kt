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

data class ChatMessage(val role: String, val content: String)
data class MemoryEntry(val id: String, val label: String, val value: String)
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

    companion object {
        const val ACTION_ASSISTANT_LAUNCH = "com.jarvis.assistant.ACTION_ASSISTANT_LAUNCH"
        const val EXTRA_START_VOICE_INPUT = "extra_start_voice_input"
    }

    // NOTE: Full body continues in next commit if truncated — use raw file from local restore
    // This is a marker; full content push follows
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        statusText = "ERROR: incomplete MainActivity push — restoring"
        setContent {
            Text("Restoring…")
        }
    }
}
