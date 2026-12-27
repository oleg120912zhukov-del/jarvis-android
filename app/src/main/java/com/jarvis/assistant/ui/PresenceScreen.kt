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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
fun PresenceScreen(onBack: () -> Unit = {}) {
    var quietHours by remember { mutableStateOf(false) }
    var announceCalls by remember { mutableStateOf(true) }
    var announceMessages by remember { mutableStateOf(true) }
    var announceMeetings by remember { mutableStateOf(true) }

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
                Text("Присутствие", color = JarvisTheme.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(20.dp))

            ToggleCard(
                title = "Тихие часы",
                subtitle = "С 23:00 до 07:00",
                checked = quietHours,
                onChange = { quietHours = it }
            )

            Spacer(Modifier.height(20.dp))
            SectionLabel("ОБЪЯВЛЕНИЯ ВСЛУХ")

            ToggleCard("Звонки", "Кто звонит", announceCalls) { announceCalls = it }
            Spacer(Modifier.height(8.dp))
            ToggleCard("Сообщения", "Кроме групп и ночи", announceMessages) { announceMessages = it }
            Spacer(Modifier.height(8.dp))
            ToggleCard("Встречи и сводка дня", "За 15 минут и после будильника", announceMeetings) { announceMeetings = it }

            Spacer(Modifier.height(20.dp))
            SectionLabel("ДОСТУПЫ")

            LinkRow("Цифровой помощник", "Выбрать Jarvis")
            Spacer(Modifier.height(8.dp))
            LinkRow("Чтение уведомлений", "Системная настройка")
            Spacer(Modifier.height(8.dp))
            LinkRow("Статистика приложений", "Системная настройка")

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
private fun ToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(JarvisTheme.GlassFill)
            .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = JarvisTheme.TextPrimary, fontSize = 14.sp)
            Text(subtitle, color = JarvisTheme.TextMuted, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = JarvisTheme.Cyan,
                uncheckedThumbColor = JarvisTheme.TextMuted,
                uncheckedTrackColor = JarvisTheme.GlassBorder
            )
        )
    }
}

@Composable
private fun LinkRow(title: String, subtitle: String) {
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
        Column(Modifier.weight(1f)) {
            Text(title, color = JarvisTheme.TextPrimary, fontSize = 14.sp)
            Text(subtitle, color = JarvisTheme.TextMuted, fontSize = 12.sp)
        }
        Text(">", color = JarvisTheme.TextMuted, fontSize = 16.sp)
    }
}
