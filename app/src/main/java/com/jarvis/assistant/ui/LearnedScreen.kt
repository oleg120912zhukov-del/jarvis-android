package com.jarvis.assistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LearnedScreen(onBack: () -> Unit = {}) {
    var speakSuggestions by remember { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF061018), Color(0xFF0A1520), Color(0xFF050A10))
                )
            )
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = JarvisTheme.TextPrimary)
                }
                Text("Чему я научился", color = JarvisTheme.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(16.dp))

            // Stats
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(JarvisTheme.GlassFill)
                    .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                StatCell("0", "навыков")
                StatCell("0", "предложений")
                StatCell("0", "наблюдений")
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "Jarvis запоминает ваши названия, привычки и повторяющиеся действия. Всё хранится только на этом телефоне.",
                color = JarvisTheme.TextMuted,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(24.dp))
            SectionLabel("НАУЧИТЬ НОВОМУ ДЕЙСТВИЮ")

            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(JarvisTheme.GlassFill)
                    .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text("Покажите действия — Jarvis запомнит их", color = JarvisTheme.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "Откройте нужные приложения и нажмите кнопки в нужном порядке. Потом запускайте сценарий своей фразой.",
                        color = JarvisTheme.TextMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 6.dp, bottom = 12.dp)
                    )
                    Button(
                        onClick = {},
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JarvisTheme.Cyan.copy(alpha = 0.25f),
                            contentColor = JarvisTheme.Cyan
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Включить службу Jarvis")
                    }
                    TextButton(onClick = {}, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        Text("Инструкция с примером", color = JarvisTheme.TextMuted, fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("РЕЖИМ ОБУЧЕНИЯ")

            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(JarvisTheme.GlassFill)
                    .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Озвучивать подходящие предложения", color = JarvisTheme.TextPrimary, fontSize = 14.sp)
                    Text("Выключено", color = JarvisTheme.TextMuted, fontSize = 12.sp)
                }
                Switch(
                    checked = speakSuggestions,
                    onCheckedChange = { speakSuggestions = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = JarvisTheme.Cyan,
                        uncheckedThumbColor = JarvisTheme.TextMuted,
                        uncheckedTrackColor = JarvisTheme.GlassBorder
                    )
                )
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("МОИ НАВЫКИ · 0")

            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(JarvisTheme.GlassFill)
                    .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(14.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text("Личных навыков пока нет", color = JarvisTheme.TextPrimary, fontSize = 14.sp)
                    Text(
                        "Скажите Jarvis незнакомое название приложения, выберите нужное приложение и попросите его запомнить.",
                        color = JarvisTheme.TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    TextButton(onClick = {}) {
                        Text("Как это работает", color = JarvisTheme.Cyan)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("ИСТОРИЯ И ПОЯСНЕНИЯ")

            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(JarvisTheme.GlassFill)
                    .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(14.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text("Локальная история", color = JarvisTheme.TextPrimary, fontSize = 14.sp)
                    Text(
                        "0 наблюдений · автоматически хранятся не дольше 30 дней и не более 2000 записей.",
                        color = JarvisTheme.TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                    )
                    TextButton(onClick = {}) {
                        Text("Очистить историю наблюдений", color = JarvisTheme.Cyan)
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(JarvisTheme.GlassFill)
                    .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(14.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Text("Примеры обучения", color = JarvisTheme.TextPrimary, fontSize = 14.sp)
                    Text(
                        "Личные названия, время таймера, предложения навыков и показ действий.",
                        color = JarvisTheme.TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                    )
                    TextButton(onClick = {}) {
                        Text("Показать примеры", color = JarvisTheme.Cyan)
                    }
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = JarvisTheme.TextMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun StatCell(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = JarvisTheme.Cyan, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = JarvisTheme.TextMuted, fontSize = 12.sp)
    }
}
