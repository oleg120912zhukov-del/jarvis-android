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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.WbSunny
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ScenarioItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val actionLabel: String? = "Запустить"
)

@Composable
fun ScenariosScreen(onBack: () -> Unit = {}) {
    var tab by remember { mutableIntStateOf(0) } // 0 Мои, 1 Рекомендации, 2 Дела

    val mine = listOf(
        ScenarioItem("Одна фраза — несколько действий", "Скажите: «Джарвис, я собираюсь учиться. Давай на 40 минут». При первом запуске я спрошу, что открыть.", Icons.Default.Bolt, null),
        ScenarioItem("Учёба", "Таймер на 40 минут + приложение для учёбы", Icons.Default.School),
        ScenarioItem("Что открыть для учёбы?", "Выбрать или изменить", Icons.Default.Info, null),
        ScenarioItem("В дорогу", "Выбранный навигатор · адрес дома, если сохранён", Icons.Default.Bolt),
        ScenarioItem("Какой навигатор открыть?", "Выбрать или изменить", Icons.Default.Info, null),
        ScenarioItem("Дайте сценарию своё имя", "Сразу после успешного запуска скажите: «Назови это сессия». Потом достаточно: «Джарвис, сессия».", Icons.Default.Mic, null)
    )

    val recommended = listOf(
        ScenarioItem("Режим сна", "Музыка, фонарик, яркость, тишина", Icons.Default.Nightlight),
        ScenarioItem("Режим кино", "Яркость 30%, тишина", Icons.Default.Nightlight),
        ScenarioItem("Режим работы", "Тишина и никакой музыки", Icons.Default.Bolt),
        ScenarioItem("Я ухожу", "Музыка и фонарик выключаются", Icons.Default.Bolt),
        ScenarioItem("Я проснулся", "Сводка и обычный режим", Icons.Default.WbSunny),
        ScenarioItem("Создать рутину", "Скажите: «когда я говорю поехали, включи блютуз и музыку»", Icons.Default.Info, null)
    )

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
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад", tint = JarvisTheme.TextPrimary)
                }
                Text("Сценарии", color = JarvisTheme.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(12.dp))

            // Tabs
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(JarvisTheme.GlassFill)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                listOf("Мои", "Рекомендации", "Дела").forEachIndexed { i, label ->
                    val selected = tab == i
                    Box(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) JarvisTheme.Cyan.copy(alpha = 0.25f) else Color.Transparent)
                            .clickable { tab = i }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (selected) JarvisTheme.Cyan else JarvisTheme.TextMuted,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            val list = when (tab) {
                0 -> mine
                1 -> recommended
                else -> emptyList()
            }

            if (tab == 2) {
                Text("Дела пока пусты. Сценарии появятся после первого использования.", color = JarvisTheme.TextMuted, fontSize = 14.sp)
            } else {
                list.forEach { item ->
                    ScenarioRow(item)
                    Spacer(Modifier.height(10.dp))
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ScenarioRow(item: ScenarioItem) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(JarvisTheme.GlassFill)
            .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(item.icon, contentDescription = null, tint = JarvisTheme.Cyan, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(item.title, color = JarvisTheme.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(item.subtitle, color = JarvisTheme.TextMuted, fontSize = 12.sp)
        }
        if (item.actionLabel != null) {
            Button(
                onClick = { /* run later */ },
                colors = ButtonDefaults.buttonColors(
                    containerColor = JarvisTheme.Cyan.copy(alpha = 0.2f),
                    contentColor = JarvisTheme.Cyan
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(item.actionLabel, fontSize = 12.sp)
            }
        }
    }
}
