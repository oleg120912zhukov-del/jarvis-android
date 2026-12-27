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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
fun AppearanceScreen(onBack: () -> Unit = {}) {
    var selectedStyle by remember { mutableIntStateOf(0) }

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
                Text("Оформление", color = JarvisTheme.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(8.dp))
            Text("ИНТЕРФЕЙС", color = JarvisTheme.TextMuted, fontSize = 12.sp)
            Text(
                "Как будет выглядеть Джарвис?",
                color = JarvisTheme.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                "Выберите вид. Поменять его можно в любой момент в настройках оформления.",
                color = JarvisTheme.TextMuted,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )

            // Premium card
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(JarvisTheme.GlassFill)
                    .border(
                        1.dp,
                        if (selectedStyle == 0) JarvisTheme.Cyan.copy(alpha = 0.6f) else JarvisTheme.GlassBorder,
                        RoundedCornerShape(20.dp)
                    )
                    .clickable { selectedStyle = 0 }
                    .padding(16.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0x3340C0E0), Color(0xFF0A1520))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        GlowingOrb(Modifier.size(120.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Премиум", color = JarvisTheme.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Дымчатый фон, ядро из частиц, матовое стекло и живые данные. Шесть цветов Джарвиса.",
                                color = JarvisTheme.TextMuted,
                                fontSize = 12.sp
                            )
                        }
                        Text("НОВЫЙ", color = JarvisTheme.Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { selectedStyle = 0 },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedStyle == 0) JarvisTheme.Cyan.copy(alpha = 0.25f) else JarvisTheme.GlassFillStrong,
                            contentColor = if (selectedStyle == 0) JarvisTheme.Cyan else JarvisTheme.TextPrimary
                        )
                    ) {
                        Text(if (selectedStyle == 0) "Выбрано" else "Выбрать")
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Classic placeholder
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(JarvisTheme.GlassFill)
                    .border(
                        1.dp,
                        if (selectedStyle == 1) JarvisTheme.Cyan.copy(alpha = 0.6f) else JarvisTheme.GlassBorder,
                        RoundedCornerShape(20.dp)
                    )
                    .clickable { selectedStyle = 1 }
                    .padding(16.dp)
            ) {
                Column {
                    Text("Классика", color = JarvisTheme.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Минималистичный интерфейс без анимированного ядра.",
                        color = JarvisTheme.TextMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                    )
                    Button(
                        onClick = { selectedStyle = 1 },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedStyle == 1) JarvisTheme.Cyan.copy(alpha = 0.25f) else JarvisTheme.GlassFillStrong,
                            contentColor = if (selectedStyle == 1) JarvisTheme.Cyan else JarvisTheme.TextPrimary
                        )
                    ) {
                        Text(if (selectedStyle == 1) "Выбрано" else "Выбрать")
                    }
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }
}
