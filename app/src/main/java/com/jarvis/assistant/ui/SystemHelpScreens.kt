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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SystemScreen(onBack: () -> Unit = {}) {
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
                Text("Система", color = JarvisTheme.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(16.dp))
            StatusRow("Служба ассистента", "Включена")
            Spacer(Modifier.height(8.dp))
            StatusRow("Прослушивание", "Ожидание слова активации")
            Spacer(Modifier.height(8.dp))
            StatusRow("Версия UI", "Stage 4 · video shell")
            Spacer(Modifier.height(8.dp))
            StatusRow("Сборка", "work-from-run-51306971142")

            Spacer(Modifier.height(20.dp))
            Text("НАГРУЗКА", color = JarvisTheme.TextMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
            StatusRow("Микрофон", "По запросу")
            Spacer(Modifier.height(8.dp))
            StatusRow("Локальные модели", "Не загружены")
            Spacer(Modifier.height(8.dp))
            StatusRow("Сеть", "Доступна")

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun HelpScreen(onBack: () -> Unit = {}, onOpenGuide: () -> Unit = {}) {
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
                Text("Помощь и диагностика", color = JarvisTheme.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(16.dp))

            ActionRow("Открыть гид", "Как пользоваться Джарвисом") { onOpenGuide() }
            Spacer(Modifier.height(8.dp))
            ActionRow("Онбординг разрешений", "Показать снова при следующем запуске") {
                // caller can clear flag via callback if needed
            }
            Spacer(Modifier.height(8.dp))
            ActionRow("Диагностика микрофона", "Скоро") {}
            Spacer(Modifier.height(8.dp))
            ActionRow("Логи", "Скоро") {}

            Spacer(Modifier.height(20.dp))
            Text(
                "Если ассистент не слышит: проверьте разрешения, автозапуск, ограничения батареи и чувствительность в «Голос и слух».",
                color = JarvisTheme.TextMuted,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun StatusRow(title: String, value: String) {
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
        Text(title, color = JarvisTheme.TextPrimary, fontSize = 14.sp)
        Text(value, color = JarvisTheme.Cyan, fontSize = 13.sp)
    }
}

@Composable
private fun ActionRow(title: String, subtitle: String, onClick: () -> Unit) {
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
        TextButton(onClick = onClick) {
            Text("Открыть", color = JarvisTheme.Cyan)
        }
    }
}
