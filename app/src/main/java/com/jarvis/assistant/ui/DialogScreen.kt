package com.jarvis.assistant.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class ChatMessage(val text: String, val fromUser: Boolean)

@Composable
fun DialogScreen() {
    var input by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun replyTo(userText: String): String {
        val t = userText.lowercase().trim()
        return when {
            t.contains("погод") -> "Сейчас я работаю в локальном режиме. Подключите облачный ключ в «ИИ и модели», чтобы узнать погоду."
            t.contains("время") || t.contains("который час") -> {
                val cal = java.util.Calendar.getInstance()
                "Сейчас %02d:%02d, сэр.".format(cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
            }
            t.contains("привет") || t.contains("здравств") -> "Здравствуйте. Чем могу помочь?"
            t.contains("как дела") -> "Всё в порядке. Готов к командам."
            t.contains("фонарик") -> "Команда фонарика будет подключена в следующем этапе."
            t.contains("спасибо") -> "Всегда пожалуйста."
            t.contains("стоп") || t.contains("отмен") -> "Отменено."
            t.isBlank() -> "Скажите или напишите команду."
            else -> "Принял: «$userText». Полноценный ИИ и команды телефона подключаются поверх этого интерфейса — ключи не затронуты."
        }
    }

    fun send(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        messages.add(ChatMessage(trimmed, fromUser = true))
        input = ""
        messages.add(ChatMessage(replyTo(trimmed), fromUser = false))
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF061018), Color(0xFF0A1520), Color(0xFF050A10))
                )
            )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x2240A0C0), Color.Transparent),
                    center = Offset(size.width * 0.3f, size.height * 0.35f),
                    radius = size.minDimension * 0.7f
                ),
                radius = size.minDimension * 0.7f,
                center = Offset(size.width * 0.3f, size.height * 0.35f)
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(bottom = 8.dp)
        ) {
            Spacer(Modifier.height(40.dp))
            Text(
                "Диалог",
                color = JarvisTheme.TextPrimary,
                fontSize = 22.sp,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
            Text(
                "СЕССИЯ · ${messages.size} РЕПЛИК · ОНЛАЙН",
                color = JarvisTheme.TextMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )

            if (messages.isEmpty()) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        GlowingOrb(Modifier.size(180.dp))
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Напишите или скажите команду.\nНапример: «который час»",
                            color = JarvisTheme.TextSecondary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 40.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages) { msg ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                        ) {
                            Box(
                                Modifier
                                    .widthIn(max = 300.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (msg.fromUser) JarvisTheme.Cyan.copy(alpha = 0.2f)
                                        else JarvisTheme.GlassFill
                                    )
                                    .border(
                                        0.5.dp,
                                        if (msg.fromUser) JarvisTheme.Cyan.copy(alpha = 0.4f)
                                        else JarvisTheme.GlassBorder,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text(msg.text, color = JarvisTheme.TextPrimary, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Который час", "Привет", "Погода").forEach { label ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(JarvisTheme.GlassFill)
                            .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(20.dp))
                            .clickable { send(label) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(label, color = JarvisTheme.TextSecondary, fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(JarvisTheme.GlassFillStrong)
                    .border(0.8.dp, JarvisTheme.GlassBorder, RoundedCornerShape(28.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    textStyle = TextStyle(color = JarvisTheme.TextPrimary, fontSize = 15.sp),
                    cursorBrush = SolidColor(JarvisTheme.Cyan),
                    singleLine = true,
                    decorationBox = { inner ->
                        if (input.isEmpty()) {
                            Text("Написать: Джарвис…", color = JarvisTheme.TextMuted, fontSize = 15.sp)
                        }
                        inner()
                    }
                )
                IconButton(onClick = { send(input) }) {
                    Icon(Icons.Default.Send, contentDescription = "Отправить", tint = JarvisTheme.Cyan)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun GlowingOrb(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "orb")
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rot"
    )

    val particles = remember {
        List(48) {
            Triple(
                Random.nextFloat() * 360f,
                0.35f + Random.nextFloat() * 0.55f,
                0.4f + Random.nextFloat() * 0.6f
            )
        }
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseR = size.minDimension / 2f * 0.38f * pulse

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x5540D0E8), Color(0x1840A0C0), Color.Transparent),
                center = Offset(cx, cy),
                radius = baseR * 2.8f
            ),
            radius = baseR * 2.8f,
            center = Offset(cx, cy)
        )

        particles.forEach { (angle0, dist, alpha) ->
            val a = Math.toRadians((angle0 + rotation * 0.4f).toDouble())
            val r = baseR * dist * 1.6f
            val x = cx + (cos(a) * r).toFloat()
            val y = cy + (sin(a) * r).toFloat()
            drawCircle(
                color = Color(0xFF7AD7FF).copy(alpha = alpha * 0.7f),
                radius = 2.2f + alpha * 2.5f,
                center = Offset(x, y)
            )
        }

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFB8F0FF),
                    Color(0xFF40C8E0),
                    Color(0xFF2080A0),
                    Color(0x00204060)
                ),
                center = Offset(cx, cy),
                radius = baseR * 1.15f
            ),
            radius = baseR * 1.15f,
            center = Offset(cx, cy)
        )

        drawCircle(
            color = Color(0xFFE0F8FF),
            radius = baseR * 0.22f,
            center = Offset(cx, cy)
        )
    }
}
