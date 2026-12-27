package com.jarvis.assistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class SkillCategory(
    val id: String,
    val title: String,
    val example: String,
    val count: Int,
    val icon: ImageVector
)

@Composable
fun SkillsScreen(onOpenScenarios: () -> Unit = {}) {
    var selected by remember { mutableStateOf<SkillCategory?>(null) }

    val categories = remember {
        listOf(
            SkillCategory("apps", "Приложения", "джарвис, «открой YouTube»", 2, Icons.Default.Apps),
            SkillCategory("info", "Информация", "джарвис, «какая погода в Москве»", 2, Icons.Default.Info),
            SkillCategory("org", "Органайзер", "джарвис, «что у меня сегодня в календаре»", 1, Icons.Default.CalendarMonth),
            SkillCategory("comm", "Связь", "джарвис, «найди контакт Маша»", 4, Icons.Default.Phone),
            SkillCategory("system", "Система", "джарвис, «какие уведомления»", 6, Icons.Default.Settings),
            SkillCategory("auto", "Автоматизация", "джарвис, «нажми назад»", 1, Icons.Default.Bolt),
            SkillCategory("memory", "Память", "джарвис, «запомни: мой день рождения 15 марта»", 1, Icons.Default.Memory),
            SkillCategory("modes", "Режимы", "джарвис, «Открой LIVE → Активировать»", 1, Icons.Default.Tune),
            SkillCategory("scenarios", "Сценарии", "джарвис, «я собираюсь учиться на сорок минут»", 3, Icons.Default.AutoAwesome),
            SkillCategory("device", "Устройство", "джарвис, «включи фонарик»", 4, Icons.Default.Bolt)
        )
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
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Text(
                "25 КОМАНД · 10 МОДУЛЕЙ",
                color = JarvisTheme.TextMuted,
                fontSize = 11.sp
            )
            Text(
                "Навыки",
                color = JarvisTheme.TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )

            // 2-column grid
            categories.chunked(2).forEach { row ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    row.forEach { cat ->
                        SkillCard(
                            category = cat,
                            selected = selected?.id == cat.id,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                selected = if (selected?.id == cat.id) null else cat
                                if (cat.id == "scenarios") onOpenScenarios()
                            }
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
            }

            // Expanded detail
            selected?.let { cat ->
                Spacer(Modifier.height(8.dp))
                Text(
                    "${cat.title.uppercase()} · НАЖМИТЕ, ЧТОБЫ ПОПРОБОВАТЬ",
                    color = JarvisTheme.CyanDim,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                DetailList(cat)
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SkillCard(
    category: SkillCategory,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) Color(0x2230C0D0) else JarvisTheme.GlassFill)
            .border(
                1.dp,
                if (selected) JarvisTheme.Cyan.copy(alpha = 0.6f) else JarvisTheme.GlassBorder,
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    category.icon,
                    contentDescription = null,
                    tint = JarvisTheme.Cyan,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    "${category.count} ком.",
                    color = JarvisTheme.TextMuted,
                    fontSize = 11.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                category.title,
                color = JarvisTheme.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                category.example,
                color = JarvisTheme.TextMuted,
                fontSize = 11.sp,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun DetailList(cat: SkillCategory) {
    val examples = when (cat.id) {
        "apps" -> listOf("Запуск приложений" to "«открой YouTube»", "Музыка" to "«включи музыку»")
        "comm" -> listOf(
            "Контакты" to "«найди контакт Маша»",
            "Звонки" to "«позвони маме»",
            "SMS" to "«прочитай SMS»",
            "Telegram" to "«напиши в телеграм Ивану: привет»"
        )
        "scenarios" -> listOf(
            "Я собираюсь учиться" to "«я собираюсь учиться на сорок минут»",
            "Я собираюсь в дорогу" to "«я собираюсь в дорогу»",
            "Назови это…" to "«назови это сессия»"
        )
        "memory" -> listOf("Память" to "«запомни: мой день рождения 15 марта»")
        else -> listOf(cat.title to cat.example)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        examples.forEach { (title, phrase) ->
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
                Column(Modifier.weight(1f)) {
                    Text(title, color = JarvisTheme.TextPrimary, fontSize = 14.sp)
                    Text(phrase, color = JarvisTheme.TextMuted, fontSize = 12.sp)
                }
                Text("→", color = JarvisTheme.Cyan, fontSize = 16.sp)
            }
        }
    }
}
