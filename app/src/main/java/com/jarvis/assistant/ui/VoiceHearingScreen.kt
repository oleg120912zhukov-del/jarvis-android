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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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

@Composable
fun VoiceHearingScreen(onBack: () -> Unit = {}) {
    var sensitivity by remember { mutableIntStateOf(1) } // 0 low, 1 mid, 2 high
    var activationBeep by remember { mutableStateOf(true) }
    var volumeAsMusic by remember { mutableStateOf(true) }
    var voiceVolume by remember { mutableFloatStateOf(1f) }
    var adaptHearing by remember { mutableStateOf(true) }
    var saveBattery by remember { mutableStateOf(false) }
    var asrMode by remember { mutableIntStateOf(0) } // 0 auto
    var ttsMode by remember { mutableIntStateOf(0) }
    var selectedVoice by remember { mutableStateOf("jarvis") }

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
                Text("Голос и слух", color = JarvisTheme.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(16.dp))

            SectionTitle("Чувствительность")
            SegmentedThree(
                options = listOf("Низкая", "Средняя", "Высокая"),
                selected = sensitivity,
                onSelect = { sensitivity = it }
            )

            Spacer(Modifier.height(20.dp))

            SettingRow(
                title = "Записать образец голоса",
                subtitle = "Нажмите и 5 раз скажите «Джарвис». Потом чужой голос не разбудит ассистента.",
                trailing = {
                    TextButton(onClick = {}) {
                        Text("Записать", color = JarvisTheme.Cyan)
                    }
                }
            )

            Spacer(Modifier.height(16.dp))
            SectionTitle("ГОЛОС АССИСТЕНТА")

            VoiceOption("Джарвис", "Фирменный голос, вшит в приложение", selectedVoice == "jarvis") {
                selectedVoice = "jarvis"
            }
            VoiceOption("Джарвис из фильма", "Фразы из фильма, остальное фирменным голосом", selectedVoice == "movie") {
                selectedVoice = "movie"
            }
            VoiceOption("Апрель", "Женский голос · на телефоне, без интернета", selectedVoice == "april") {
                selectedVoice = "april"
            }
            VoiceOption("Сова", "Женский голос · на телефоне, без интернета", selectedVoice == "owl") {
                selectedVoice = "owl"
            }

            Spacer(Modifier.height(8.dp))
            Text("Дополнительные голоса", color = JarvisTheme.TextMuted, fontSize = 12.sp)
            DownloadVoice("Дмитрий", "Спокойный мужской голос, ~63 МБ")
            DownloadVoice("Денис", "Мягкий мужской голос, ~21 МБ")
            DownloadVoice("Руслан", "Низкий мужской голос, ~21 МБ")

            Spacer(Modifier.height(16.dp))
            SectionTitle("ЗВУК")

            ToggleRow("Сигнал активации", "Короткий «бип», когда Джарвис услышал своё имя", activationBeep) {
                activationBeep = it
            }
            ToggleRow("Громкость как у музыки", "Голос регулируется кнопками громкости, как видео и музыка", volumeAsMusic) {
                volumeAsMusic = it
            }

            Text("Громкость голоса", color = JarvisTheme.TextPrimary, fontSize = 14.sp, modifier = Modifier.padding(top = 12.dp))
            Slider(
                value = voiceVolume,
                onValueChange = { voiceVolume = it },
                colors = SliderDefaults.colors(
                    thumbColor = JarvisTheme.Cyan,
                    activeTrackColor = JarvisTheme.Cyan,
                    inactiveTrackColor = JarvisTheme.GlassBorder
                )
            )
            Text("${(voiceVolume * 100).toInt()}%", color = JarvisTheme.TextMuted, fontSize = 12.sp)

            Spacer(Modifier.height(16.dp))
            SectionTitle("РАЗГОВОР")
            ToggleRow("Подстраивать слух", "Адаптивное прослушивание", adaptHearing) { adaptHearing = it }
            ToggleRow("Беречь батарею ниже 20%", "Экономный режим прослушивания", saveBattery) { saveBattery = it }

            Spacer(Modifier.height(16.dp))
            SectionTitle("РАСПОЗНАВАНИЕ РЕЧИ")
            SegmentedThree(listOf("Авто", "Облако", "Локально"), asrMode) { asrMode = it }

            Spacer(Modifier.height(16.dp))
            SectionTitle("СИНТЕЗ РЕЧИ")
            SegmentedThree(listOf("Авто", "Облако", "Локально"), ttsMode) { ttsMode = it }

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        color = JarvisTheme.TextMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SegmentedThree(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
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
private fun SettingRow(title: String, subtitle: String, trailing: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(JarvisTheme.GlassFill)
            .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = JarvisTheme.TextPrimary, fontSize = 14.sp)
            Text(subtitle, color = JarvisTheme.TextMuted, fontSize = 12.sp)
        }
        trailing()
    }
}

@Composable
private fun VoiceOption(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0x2230C0D0) else JarvisTheme.GlassFill)
            .border(0.5.dp, if (selected) JarvisTheme.Cyan.copy(alpha = 0.5f) else JarvisTheme.GlassBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = JarvisTheme.TextPrimary, fontSize = 14.sp)
            Text(subtitle, color = JarvisTheme.TextMuted, fontSize = 12.sp)
        }
        Text(
            if (selected) "Выбран" else "Выбрать",
            color = if (selected) JarvisTheme.Cyan else JarvisTheme.TextMuted,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun DownloadVoice(title: String, subtitle: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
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
            Text("Скачать", color = JarvisTheme.Cyan)
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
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
