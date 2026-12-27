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
fun MemoryTabScreen() {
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
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            Text("Память", color = JarvisTheme.TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Факты, которые Джарвис запомнил о вас. Всё хранится только на устройстве.",
                color = JarvisTheme.TextMuted,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 6.dp, bottom = 20.dp)
            )

            EmptyStateCard(
                title = "Пока пусто",
                subtitle = "Скажите: «запомни, мой день рождения 15 марта» — и факт появится здесь."
            )

            Spacer(Modifier.height(16.dp))
            Text("ПРИМЕРЫ", color = JarvisTheme.TextMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
            ExampleChip("«Запомни: я живу в Москве»")
            Spacer(Modifier.height(8.dp))
            ExampleChip("«Запомни: моя жена — Анна»")
            Spacer(Modifier.height(8.dp))
            ExampleChip("«Забудь всё про работу»")
        }
    }
}

@Composable
fun MemorySecurityScreen(onBack: () -> Unit = {}) {
    var confirmSensitive by remember { mutableStateOf(true) }
    var localOnly by remember { mutableStateOf(true) }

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
                Text("Память и безопасность", color = JarvisTheme.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(20.dp))

            ToggleCard(
                title = "Подтверждать чувствительные действия",
                subtitle = "Звонки, SMS, удаление — спросить перед выполнением",
                checked = confirmSensitive,
                onChange = { confirmSensitive = it }
            )
            Spacer(Modifier.height(8.dp))
            ToggleCard(
                title = "Только на устройстве",
                subtitle = "Факты и история не отправляются в облако",
                checked = localOnly,
                onChange = { localOnly = it }
            )

            Spacer(Modifier.height(20.dp))
            Text("ДАННЫЕ", color = JarvisTheme.TextMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))

            ActionCard("Очистить память фактов", "Удалить все запомненные факты")
            Spacer(Modifier.height(8.dp))
            ActionCard("Очистить историю диалогов", "Локальные сообщения")

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(JarvisTheme.GlassFill)
            .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(16.dp))
            .padding(20.dp)
    ) {
        Column {
            Text(title, color = JarvisTheme.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = JarvisTheme.TextMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun ExampleChip(text: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(JarvisTheme.GlassFill)
            .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Text(text, color = JarvisTheme.TextSecondary, fontSize = 13.sp)
    }
}

@Composable
private fun ToggleCard(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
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
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = JarvisTheme.Cyan,
                uncheckedThumbColor = JarvisTheme.TextMuted,
                uncheckedTrackColor = JarvisTheme.GlassBorder
            )
        )
    }
}

@Composable
private fun ActionCard(title: String, subtitle: String) {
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
        TextButton(onClick = {}) {
            Text("Очистить", color = Color(0xFFFF8AA1))
        }
    }
}
