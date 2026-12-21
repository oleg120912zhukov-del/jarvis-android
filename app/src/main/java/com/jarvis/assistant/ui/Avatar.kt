package com.jarvis.assistant.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun PlumAvatar(modifier: Modifier = Modifier, amplitude: Float = 0f, speaking: Boolean = false) {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { while (true) { phase += 0.04f; delay(16) } }
    Canvas(modifier) {
        val radius = size.minDimension * (0.29f + amplitude.coerceIn(0f, 1f) * 0.035f + sin(phase) * 0.008f)
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFB7A1FF), Color(0xFF6549D8), Color(0x003B4FD8)), center, radius * 1.5f), radius * 1.5f, center)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFB69AFF), Color(0xFF4A43B8)), center, radius), radius, center)
        val eyeY = center.y - radius * 0.12f
        listOf(-0.2f, 0.2f).forEach { x ->
            drawCircle(Color.White, radius * 0.075f, Offset(center.x + radius * x, eyeY))
        }
        if (speaking) {
            val mouth = radius * (0.07f + (sin(phase * 8f) + 1f) * 0.045f)
            drawCircle(Color(0xFFFF91B3), mouth, Offset(center.x, center.y + radius * 0.24f))
        }
    }
}

@Composable
fun VoiceModeScreen(wall: Int, amplitude: Float, speaking: Boolean, partial: String, onExit: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xD9070710))) {
        Wallpaper(wall, Modifier.alpha(0.8f))
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(290.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Color(0x557B61FF), Color.Transparent))), contentAlignment = Alignment.Center) {
                PlumAvatar(Modifier.size(260.dp), amplitude, speaking)
            }
            Spacer(Modifier.height(26.dp))
            Text(partial.ifBlank { if (speaking) "Говорю…" else "Слушаю…" }, color = Color.White, fontSize = 17.sp, modifier = Modifier.padding(horizontal = 28.dp))
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onExit) { Text("✕", color = Color.White, fontSize = 22.sp) }
        }
    }
}
