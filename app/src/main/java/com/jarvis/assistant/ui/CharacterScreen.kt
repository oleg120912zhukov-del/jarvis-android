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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
fun CharacterScreen(onBack: () -> Unit = {}) {
    var name by remember { mutableStateOf("Джарвис") }
    var personality by remember { mutableIntStateOf(0) } // 0 Джарвис, 1 Друг, 2 Кратко, 3 Инженер
    var speedQuality by remember { mutableIntStateOf(1) } // 0 Быстро, 1 Баланс, 2 Качество
    var confidence by remember { mutableFloatStateOf(0.60f) }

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
                Text("Характер и ответы", color = JarvisTheme.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(20.dp))
            SectionLabel("ИМЯ АССИСТЕНТА")

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = JarvisTheme.TextPrimary,
                    unfocusedTextColor = JarvisTheme.TextPrimary,
                    focusedBorderColor = JarvisTheme.Cyan,
                    unfocusedBorderColor = JarvisTheme.GlassBorder,
                    cursorColor = JarvisTheme.Cyan,
                    focusedContainerColor = JarvisTheme.GlassFill,
                    unfocusedContainerColor = JarvisTheme.GlassFill
                ),
                shape = RoundedCornerShape(14.dp)
            )
            Text(
                "Под этим именем ассистент представляется в диалоге. Слово активации записывается отдельно.",
                color = JarvisTheme.TextMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp)
            )

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { /* save */ },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = JarvisTheme.GlassFillStrong,
                    contentColor = JarvisTheme.TextPrimary
                )
            ) {
                Text("Сохранить имя")
            }

            Spacer(Modifier.height(24.dp))
            SectionLabel("ЛИЧНОСТЬ")
            Segmented(
                options = listOf("Джарвис", "Друг", "Кратко", "Инженер"),
                selected = personality,
                onSelect = { personality = it }
            )
            Text(
                when (personality) {
                    0 -> "Джарвис: дворецкий, обращение «сэр»"
                    1 -> "Друг: неформальный, тёплый тон"
                    2 -> "Кратко: только суть, без лишних слов"
                    else -> "Инженер: техничный, точный стиль"
                },
                color = JarvisTheme.TextMuted,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(Modifier.height(24.dp))
            SectionLabel("ОТВЕТ · Скорость и качество")
            Segmented(
                options = listOf("Быстро", "Баланс", "Качество"),
                selected = speedQuality,
                onSelect = { speedQuality = it }
            )

            Spacer(Modifier.height(24.dp))
            SectionLabel("ПОНИМАНИЕ")
            Text("Порог уверенности", color = JarvisTheme.TextPrimary, fontSize = 14.sp)
            Slider(
                value = confidence,
                onValueChange = { confidence = it },
                valueRange = 0.3f..0.95f,
                colors = SliderDefaults.colors(
                    thumbColor = JarvisTheme.Cyan,
                    activeTrackColor = JarvisTheme.Cyan,
                    inactiveTrackColor = JarvisTheme.GlassBorder
                )
            )
            Text(
                String.format("%.2f", confidence),
                color = JarvisTheme.TextMuted,
                fontSize = 13.sp
            )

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
                    fontSize = 12.sp,
                    fontWeight = if (selected == i) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}
