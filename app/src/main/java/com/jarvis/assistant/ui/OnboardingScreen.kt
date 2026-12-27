package com.jarvis.assistant.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class PermissionItem(
    val id: String,
    val title: String,
    val required: Boolean = false
)

@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val items = remember {
        listOf(
            PermissionItem("mic", "1. Микрофон — слышать «Джарвис»", required = true),
            PermissionItem("notif", "2. Уведомления — значок работы в фоне", required = true),
            PermissionItem("overlay", "3. Поверх других приложений"),
            PermissionItem("battery", "4. Работа в фоне без ограничений батареи"),
            PermissionItem("autostart", "5. Автозапуск (Xiaomi)"),
            PermissionItem("background", "6. Окна в фоне — чтобы открывать приложения"),
            PermissionItem("accessibility", "7. Спец. возможности — нажимать в приложениях"),
            PermissionItem("notif_access", "8. Чтение уведомлений и управление музыкой")
        )
    }

    var micGranted by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> micGranted = granted }

    fun openSettings(action: String? = null, packageOnly: Boolean = false) {
        val intent = when {
            action != null -> Intent(action).apply {
                if (packageOnly) data = Uri.parse("package:${context.packageName}")
            }
            else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun handleConfigure(id: String) {
        when (id) {
            "mic" -> micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            "notif" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    // Will be handled by system if needed
                }
                openSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS, packageOnly = true)
            }
            "overlay" -> openSettings(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageOnly = true)
            "battery" -> openSettings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            "autostart", "background", "accessibility", "notif_access" ->
                openSettings()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(JarvisTheme.BgDeep)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "JARVIS",
                color = JarvisTheme.Gold,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Голосовой ассистент. Обязательны первые два пункта, остальное — по желанию.",
                color = JarvisTheme.TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            Spacer(Modifier.height(28.dp))

            items.forEach { item ->
                PermissionRow(
                    title = item.title,
                    onConfigure = { handleConfigure(item.id) }
                )
                Spacer(Modifier.height(12.dp))
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = onFinished,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = JarvisTheme.Gold,
                    contentColor = JarvisTheme.BgDeep
                )
            ) {
                Text("Запустить Джарвиса", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }

            Spacer(Modifier.height(12.dp))
            TextButton(onClick = onFinished) {
                Text("Пропустить настройку", color = JarvisTheme.TextMuted, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun PermissionRow(title: String, onConfigure: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(JarvisTheme.BgCard)
            .border(1.dp, JarvisTheme.Gold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = JarvisTheme.TextPrimary,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        TextButton(
            onClick = onConfigure,
            colors = ButtonDefaults.textButtonColors(contentColor = JarvisTheme.Gold)
        ) {
            Text("Настроить", fontWeight = FontWeight.Medium)
        }
    }
}
