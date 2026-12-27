package com.jarvis.assistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

enum class MainTab(val route: String, val label: String, val icon: ImageVector) {
    Home("home", "Главная", Icons.Default.Home),
    Dialog("dialog", "Диалог", Icons.Default.ChatBubbleOutline),
    Memory("memory", "Память", Icons.Default.Memory),
    Live("live", "Live", Icons.Default.RecordVoiceOver),
    Skills("skills", "Навыки", Icons.Default.Apps),
    More("more", "Ещё", Icons.Default.MoreHoriz)
}

private object Routes {
    const val SCENARIOS = "scenarios"
    const val VOICE = "voice"
    const val CHARACTER = "character"
    const val PRESENCE = "presence"
    const val LEARNED = "learned"
    const val AI = "ai"
    const val APPEARANCE = "appearance"
    const val MEMORY_SECURITY = "memory_security"
    const val GUIDE = "guide"
    const val SYSTEM = "system"
    const val HELP = "help"
}

@Composable
fun MainScaffold() {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: MainTab.Home.route

    val showBottomBar = currentRoute in MainTab.entries.map { it.route }

    Column(Modifier.fillMaxSize().background(JarvisTheme.BgDeep)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            NavHost(
                navController = navController,
                startDestination = MainTab.Home.route,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(MainTab.Home.route) {
                    HomeScreen(
                        onOpenDialog = {
                            navController.navigate(MainTab.Dialog.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenLive = {
                            navController.navigate(MainTab.Live.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenScenarios = { navController.navigate(Routes.SCENARIOS) }
                    )
                }
                composable(MainTab.Dialog.route) { DialogScreen() }
                composable(MainTab.Memory.route) { MemoryTabScreen() }
                composable(MainTab.Live.route) { LivePlaceholder() }
                composable(MainTab.Skills.route) {
                    SkillsScreen(onOpenScenarios = { navController.navigate(Routes.SCENARIOS) })
                }
                composable(MainTab.More.route) {
                    MoreScreen(
                        onOpenVoice = { navController.navigate(Routes.VOICE) },
                        onOpenCharacter = { navController.navigate(Routes.CHARACTER) },
                        onOpenScenarios = { navController.navigate(Routes.SCENARIOS) },
                        onOpenPresence = { navController.navigate(Routes.PRESENCE) },
                        onOpenLearned = { navController.navigate(Routes.LEARNED) },
                        onOpenAi = { navController.navigate(Routes.AI) },
                        onOpenAppearance = { navController.navigate(Routes.APPEARANCE) },
                        onOpenMemorySecurity = { navController.navigate(Routes.MEMORY_SECURITY) },
                        onOpenSystem = { navController.navigate(Routes.SYSTEM) },
                        onOpenHelp = { navController.navigate(Routes.HELP) }
                    )
                }

                composable(Routes.SCENARIOS) { ScenariosScreen(onBack = { navController.popBackStack() }) }
                composable(Routes.VOICE) { VoiceHearingScreen(onBack = { navController.popBackStack() }) }
                composable(Routes.CHARACTER) { CharacterScreen(onBack = { navController.popBackStack() }) }
                composable(Routes.PRESENCE) { PresenceScreen(onBack = { navController.popBackStack() }) }
                composable(Routes.LEARNED) { LearnedScreen(onBack = { navController.popBackStack() }) }
                composable(Routes.AI) { AiModelsScreen(onBack = { navController.popBackStack() }) }
                composable(Routes.APPEARANCE) { AppearanceScreen(onBack = { navController.popBackStack() }) }
                composable(Routes.MEMORY_SECURITY) { MemorySecurityScreen(onBack = { navController.popBackStack() }) }
                composable(Routes.GUIDE) {
                    GuideScreen(
                        onBack = { navController.popBackStack() },
                        onFinish = { navController.popBackStack() }
                    )
                }
                composable(Routes.SYSTEM) { SystemScreen(onBack = { navController.popBackStack() }) }
                composable(Routes.HELP) {
                    HelpScreen(
                        onBack = { navController.popBackStack() },
                        onOpenGuide = { navController.navigate(Routes.GUIDE) }
                    )
                }
            }
        }

        if (showBottomBar) {
            NavigationBar(
                containerColor = JarvisTheme.NavBg,
                contentColor = JarvisTheme.NavInactive,
                tonalElevation = 0.dp,
                modifier = Modifier.height(72.dp)
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            if (tab == MainTab.Live) {
                                Box(
                                    Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) Brush.radialGradient(
                                                listOf(JarvisTheme.Cyan, JarvisTheme.CyanDim)
                                            ) else Brush.radialGradient(
                                                listOf(Color(0xFF2A3A4A), Color(0xFF1A2530))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Mic,
                                        contentDescription = tab.label,
                                        tint = if (selected) Color.White else JarvisTheme.TextSecondary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            } else {
                                Icon(tab.icon, contentDescription = tab.label, modifier = Modifier.size(22.dp))
                            }
                        },
                        label = {
                            if (tab != MainTab.Live) Text(tab.label, fontSize = 10.sp)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = JarvisTheme.NavActive,
                            selectedTextColor = JarvisTheme.NavActive,
                            unselectedIconColor = JarvisTheme.NavInactive,
                            unselectedTextColor = JarvisTheme.NavInactive,
                            indicatorColor = Color.Transparent
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun LivePlaceholder() {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF061018), Color(0xFF0A1520), Color(0xFF050A10))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GlowingOrb(Modifier.size(180.dp))
            Text(
                "Разговор выключен",
                color = JarvisTheme.TextPrimary,
                fontSize = 18.sp,
                modifier = Modifier.padding(top = 24.dp)
            )
            Text(
                "Нажмите «Начать разговор», чтобы говорить без слова активации.",
                color = JarvisTheme.TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp, start = 40.dp, end = 40.dp)
            )
        }
    }
}
