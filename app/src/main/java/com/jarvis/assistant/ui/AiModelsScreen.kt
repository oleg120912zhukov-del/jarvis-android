package com.jarvis.assistant.ui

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
import androidx.compose.runtime.mutableIntStateOf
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

/**
 * Stage 3: AI routing UI only.
 * Keys system is intentionally left untouched — we only show status placeholders.
 */
@Composable
fun AiModelsScreen(onBack: () -> Unit = {}) {
    var route by remember { mutableIntStateOf(0) } // 0 Hybrid, 1 Local, 2 Cloud
    var useAi by remember { mutableStateOf(true) }
    var preferCloud by remember { mutableStateOf(true) }
    var preload by remember { mutableStateOf(true) }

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
                Text("ИИ и модели", color = JarvisTheme.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("ГДЕ ДУМАТЬ")

            Text("Маршрут", color = JarvisTheme.TextPrimary, fontSize = 14.sp, modifier = Modifier.padding(bottom = 6.dp))
            Segmented(listOf("Гибрид", "Локально", "Облако"), route) { route = it }

            Spacer(Modifier.height(12.dp))
            ToggleRow("Использовать ИИ-модель", "Иначе только правила и команды", useAi) { useAi = it }
            Spacer(Modifier.height(8.dp))
            ToggleRow("Предпочитать облако", "Есть сеть и ключ: облако, иначе локально", preferCloud) { preferCloud = it }
            Spacer(Modifier.height(8.dp))
            ToggleRow("Предзагрузка в память", "Модель готова до первой фразы", preload) { preload = it }

            Spacer(Modifier.height(24.dp))
            SectionLabel("ОБЛАЧНЫЕ КЛЮЧИ")
            Text(
                "Система ключей не изменялась. Статус отображается только для справки.",
                color = JarvisTheme.TextMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            KeyStatusRow("Groq", "Основная быстрая модель", "Не настроен")
            Spacer(Modifier.height(8.dp))
            KeyStatusRow("Gemini", "Запасная цепочка", "Не настроен")
            Spacer(Modifier.height(8.dp))
            KeyStatusRow("GigaChat", "Бесплатно и без VPN, ключ через Сбер ID", "Не настроен")

            Spacer(Modifier.height(24.dp))
            SectionLabel("ЛОКАЛЬНЫЕ МОДЕЛИ")

            DownloadModelRow(
                title = "Диалог · Qwen3 0.6B (быстрый, рекомендуется)",
                subtitle = "Новое поколение Qwen · ~4× быстрее 1.5B. Для голоса."
            )
            Spacer(Modifier.height(8.dp))
            DownloadModelRow("Команды · FunctionGemma", "Tool-calling LiteRT ~280–300 МБ")
            Spacer(Modifier.height(8.dp))
            DownloadModelRow("TTS · Piper Dmitri", "Русский офлайн-голос (~63 МБ)")
            Spacer(Modifier.height(8.dp))
            DownloadModelRow("TTS · Piper Denis", "Русский мужской голос (~21 МБ)")
            Spacer(Modifier.height(8.dp))
            DownloadModelRow("TTS · Piper Ruslan", "Русский мужской голос (~21 МБ)")
            Spacer(Modifier.height(8.dp))
            DownloadModelRow("ASR · Sherpa RU", "Распознавание речи RU (~45 МБ)")
            Spacer(Modifier.height(8.dp))
            DownloadModelRow("Узнавание голоса · CAM++", "Для режима «Только мой голос», 28 МБ")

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
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(JarvisTheme.GlassFill)
            .padding(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected == i) JarvisTheme.Cyan.copy(alpha = 0.25f) else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    color = if (selected == i) JarvisTheme.Cyan else JarvisTheme.TextMuted,
                    fontSize = 13.sp,
                    fontWeight = if (selected == i) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(JarvisTheme.GlassFill)
            .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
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
private fun KeyStatusRow(title: String, subtitle: String, status: String) {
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
        Text(status, color = JarvisTheme.TextMuted, fontSize = 13.sp)
    }
}

@Composable
private fun DownloadModelRow(title: String, subtitle: String) {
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
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = JarvisTheme.TextPrimary, fontSize = 13.sp)
            Text(subtitle, color = JarvisTheme.TextMuted, fontSize = 11.sp)
        }
        TextButton(onClick = {}) {
            Text("Скачать", color = JarvisTheme.Cyan, fontSize = 13.sp)
        }
    }
}
