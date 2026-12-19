package com.jarvis.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private var recognizedText by mutableStateOf("")
    private var statusText by mutableStateOf("Система готова")
    private var pendingVoiceStart = false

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
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFF00D9FF),
                background = Color(0xFF07111B),
                surface = Color(0xFF101F2D)
            )) {
                Surface(Modifier.fillMaxSize(), color = Color(0xFF07111B)) {
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("J.A.R.V.I.S.", color = Color(0xFF00D9FF), fontSize = 32.sp)
                        Spacer(Modifier.height(8.dp))
                        Text("Личный голосовой ассистент", color = Color.LightGray)
                        Spacer(Modifier.height(28.dp))
                        Text(statusText, color = Color(0xFF8FEAFF))
                        Spacer(Modifier.height(18.dp))
                        OutlinedTextField(
                            value = recognizedText,
                            onValueChange = { recognizedText = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Команда для JARVIS") },
                            placeholder = { Text("Например: открой YouTube") }
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(onClick = { requestVoiceInput() }) { Text("Говорить") }
                            Button(onClick = {
                                statusText = if (recognizedText.isBlank()) {
                                    "Введите команду или нажмите «Говорить»"
                                } else {
                                    "Команда принята: " + recognizedText.trim()
                                }
                            }) { Text("Отправить") }
                        }
                        Spacer(Modifier.height(20.dp))
                        Text("Версия 0.1 • Локальный интерфейс", color = Color.Gray,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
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
