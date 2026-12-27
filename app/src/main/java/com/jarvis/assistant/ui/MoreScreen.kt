package com.jarvis.assistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Timeline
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

data class MoreItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

@Composable
fun MoreScreen(
    onOpenVoice: () -> Unit = {},
    onOpenCharacter: () -> Unit = {},
    onOpenScenarios: () -> Unit = {},
    onOpenPresence: () -> Unit = {},
    onOpenLearned: () -> Unit = {},
    onOpenAi: () -> Unit = {},
    onOpenAppearance: () -> Unit = {},
    onOpenMemorySecurity: () -> Unit = {},
    onOpenSystem: () -> Unit = {},
    onOpenHelp: () -> Unit = {}
) {
    val items = listOf(
        MoreItem("status", "J.A.R.V.I.S.", "Ассистент включён", Icons.Default.SmartToy),
        MoreItem("routines", "Рутины", "Сценарии, рекомендации, дела", Icons.Default.Timeline),
        MoreItem("voice", "Голос и слух", "Слово активации, распознавание, синтез", Icons.Default.Mic),
        MoreItem("character", "Характер и ответы", "Личность, скорость, уверенность", Icons.Default.Psychology),
        MoreItem("ai", "ИИ и модели", "Облако, ключи, локальные модели", Icons.Default.Memory),
        MoreItem("theme", "Оформление", "Тема, звуки, плавающий орб", Icons.Default.Palette),
        MoreItem("presence", "Присутствие", "Подсказки, объявления, тихие часы", Icons.Default.Notifications),
        MoreItem("security", "Память и безопасность", "Факты, подтверждения, данные", Icons.Default.Security),
        MoreItem("system", "Система", "Службы, нагрузка, состояние", Icons.Default.Settings),
        MoreItem("chains", "Цепочки и сценарии", "Своя фраза — цепочка действий или задание агенту", Icons.Default.Bolt),
        MoreItem("learned", "Чему я научился", "Личные названия, привычки и показ действий", Icons.Default.Psychology),
        MoreItem("apps", "Приложения", "Синонимы для открытия голосом", Icons.Default.Apps),
        MoreItem("help", "Помощь и диагностика", "Гид, консоль, разработка", Icons.Default.HelpOutline)
    )

    androidx.compose.foundation.layout.Box(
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
            Text("Ещё", color = JarvisTheme.TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(16.dp))

            items.forEach { item ->
                MoreRow(item) {
                    when (item.id) {
                        "voice" -> onOpenVoice()
                        "character" -> onOpenCharacter()
                        "routines", "chains" -> onOpenScenarios()
                        "presence" -> onOpenPresence()
                        "learned" -> onOpenLearned()
                        "ai" -> onOpenAi()
                        "theme" -> onOpenAppearance()
                        "security" -> onOpenMemorySecurity()
                        "system" -> onOpenSystem()
                        "help" -> onOpenHelp()
                        else -> {}
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MoreRow(item: MoreItem, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(JarvisTheme.GlassFill)
            .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(item.icon, contentDescription = null, tint = JarvisTheme.Cyan, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(item.title, color = JarvisTheme.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Text(item.subtitle, color = JarvisTheme.TextMuted, fontSize = 12.sp)
        }
        Text(">", color = JarvisTheme.TextMuted, fontSize = 16.sp)
    }
}
