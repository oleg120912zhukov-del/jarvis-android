package com.jarvis.assistant.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.jarvis.assistant.LiveSession
import com.jarvis.assistant.actions.CommandEngine

@Composable
fun LiveScreen() {
    val context = LocalContext.current
    val engine = remember { CommandEngine(context) }

    var active by remember { mutableStateOf(false) }
    var partial by remember { mutableStateOf("") }
    var lastFinal by remember { mutableStateOf("") }
    var lastReply by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Разговор выключен") }
    var rms by remember { mutableFloatStateOf(0f) }

    val session = remember {
        LiveSession(
            context = context,
            onPartial = { partial = it },
            onFinal = { text ->
                lastFinal = text
                partial = ""
                val result = engine.process(text)
                lastReply = result.reply
                status = if (result.handled) "Выполнено" else "Слушаю…"
            },
            onRms = { rms = it },
            onStatus = { status = it }
        )
    }

    DisposableEffect(Unit) {
        onDispose { session.destroy() }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            session.start()
            active = true
            status = "Слушаю…"
        } else {
            status = "Нужен доступ к микрофону"
        }
    }

    fun toggle() {
        if (active) {
            session.stop()
            active = false
            status = "Разговор выключен"
            partial = ""
            rms = 0f
        } else {
            val ok = ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (ok) {
                session.start()
                active = true
                status = "Слушаю…"
            } else {
                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF061018), Color(0xFF0A1520), Color(0xFF050A10))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            GlowingOrb(Modifier.size(if (active) 200.dp else 180.dp))

            Spacer(Modifier.height(20.dp))
            Text(
                status,
                color = JarvisTheme.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )

            if (partial.isNotBlank() || lastFinal.isNotBlank() || lastReply.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(JarvisTheme.GlassFill)
                        .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp)
                ) {
                    Column {
                        if (partial.isNotBlank()) {
                            Text(partial, color = JarvisTheme.Cyan, fontSize = 15.sp)
                        }
                        if (lastFinal.isNotBlank()) {
                            Text(
                                "Вы: $lastFinal",
                                color = JarvisTheme.TextSecondary,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(top = if (partial.isNotBlank()) 6.dp else 0.dp)
                            )
                        }
                        if (lastReply.isNotBlank()) {
                            Text(
                                lastReply,
                                color = JarvisTheme.Cyan,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.height(8.dp))
                Text(
                    if (active)
                        "Говорите без слова «Джарвис». Например: «включи фонарик»."
                    else
                        "Нажмите «Начать разговор», чтобы говорить без слова активации.",
                    color = JarvisTheme.TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            Spacer(Modifier.height(28.dp))
            Button(
                onClick = { toggle() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (active) Color(0x44FF6B6B) else JarvisTheme.Cyan.copy(alpha = 0.25f),
                    contentColor = if (active) Color(0xFFFF8A8A) else JarvisTheme.Cyan
                )
            ) {
                Text(
                    if (active) "Остановить" else "Начать разговор",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
            }
        }
    }
}
