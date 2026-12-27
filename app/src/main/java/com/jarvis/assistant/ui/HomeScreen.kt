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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

@Composable
fun HomeScreen(
    onOpenDialog: () -> Unit = {},
    onOpenLive: () -> Unit = {},
    onOpenScenarios: () -> Unit = {}
) {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 6 -> "Доброй ночи"
        hour < 12 -> "Доброе утро"
        hour < 18 -> "Добрый день"
        else -> "Добрый вечер"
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
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            Text("JARVIS", color = JarvisTheme.Cyan, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(
                "$greeting, сэр",
                color = JarvisTheme.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                "Ассистент активен · готов к командам",
                color = JarvisTheme.TextMuted,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
            )

            // Status card with orb
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(JarvisTheme.GlassFill)
                    .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GlowingOrb(Modifier.size(100.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Онлайн", color = JarvisTheme.Cyan, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Text("Скажите «Джарвис» или откройте Диалог", color = JarvisTheme.TextMuted, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(20.dp))
            Text("БЫСТРЫЕ ДЕЙСТВИЯ", color = JarvisTheme.TextMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 10.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard("Диалог", "Текст и голос", Icons.Default.Mic, Modifier.weight(1f), onOpenDialog)
                QuickCard("Live", "Без слова активации", Icons.Default.Bolt, Modifier.weight(1f), onOpenLive)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickCard("Сценарии", "Учёба, дорога, сон", Icons.Default.Schedule, Modifier.weight(1f), onOpenScenarios)
                QuickCard("Сводка", "Скоро", Icons.Default.WbSunny, Modifier.weight(1f)) {}
            }

            Spacer(Modifier.height(24.dp))
            Text("ПОДСКАЗКА", color = JarvisTheme.TextMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(JarvisTheme.GlassFill)
                    .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text(
                    "«Джарвис, какая погода» · «включи фонарик» · «я собираюсь учиться»",
                    color = JarvisTheme.TextSecondary,
                    fontSize = 13.sp
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun QuickCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(JarvisTheme.GlassFill)
            .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Icon(icon, null, tint = JarvisTheme.Cyan, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(10.dp))
        Text(title, color = JarvisTheme.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Text(subtitle, color = JarvisTheme.TextMuted, fontSize = 11.sp)
    }
}
