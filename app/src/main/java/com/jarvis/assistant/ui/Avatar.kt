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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun PlumAvatar(
    modifier: Modifier = Modifier,
    amplitude: Float = 0f,
    speaking: Boolean = false,
    listening: Boolean = false,
    mood: String = "idle"
) {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            phase += 0.032f
            delay(16)
        }
    }
    val amp = amplitude.coerceIn(0f, 1f)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val scale = minOf(w, h)
        val breath = 1f + sin(phase * 1.15f) * 0.02f + amp * 0.035f
        val bob = sin(phase * 0.7f) * scale * 0.01f

        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0x44A8C0FF), Color(0x188090F8), Color.Transparent),
                center = Offset(cx, cy + bob),
                radius = scale * 0.5f
            ),
            radius = scale * 0.5f,
            center = Offset(cx, cy + bob)
        )

        val ringR = scale * 0.40f
        drawCircle(
            color = Color.White.copy(alpha = 0.28f),
            radius = ringR,
            center = Offset(cx, cy + bob),
            style = Stroke(width = scale * 0.007f)
        )

        val cs = scale * 0.30f * breath
        val ccy = cy + bob + scale * 0.03f
        val path = Path()
        path.addOval(Rect(cx - cs * 1.22f, ccy - cs * 0.28f, cx + cs * 1.22f, ccy + cs * 0.95f))
        path.addOval(Rect(cx - cs * 1.32f, ccy - cs * 0.5f, cx - cs * 0.2f, ccy + cs * 0.65f))
        path.addOval(Rect(cx + cs * 0.2f, ccy - cs * 0.5f, cx + cs * 1.32f, ccy + cs * 0.65f))
        path.addOval(Rect(cx - cs * 0.62f, ccy - cs * 1.12f, cx + cs * 0.62f, ccy + cs * 0.2f))
        path.addOval(Rect(cx - cs * 0.95f, ccy - cs * 0.85f, cx - cs * 0.15f, ccy - cs * 0.05f))

        drawPath(
            path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFE4DCFF),
                    Color(0xFFB0B8F8),
                    Color(0xFF7B7AE8),
                    Color(0xFF9B8CF0)
                ),
                startY = ccy - cs * 1.2f,
                endY = ccy + cs * 1.0f
            )
        )
        drawPath(
            path,
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x77FFFFFF),
                    Color(0x33C8B8FF),
                    Color(0x2288D0FF),
                    Color(0x00FFFFFF)
                ),
                center = Offset(cx - cs * 0.25f, ccy - cs * 0.35f),
                radius = cs * 1.5f
            )
        )
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color(0xCCFFFFFF), Color(0x44FFFFFF), Color(0x00FFFFFF)),
                center = Offset(cx - cs * 0.4f, ccy - cs * 0.55f),
                radius = cs * 0.4f
            ),
            topLeft = Offset(cx - cs * 0.75f, ccy - cs * 0.9f),
            size = Size(cs * 0.65f, cs * 0.45f)
        )

        val eyeY = ccy - cs * 0.08f
        val eyeH = cs * (if (speaking) 0.18f else 0.26f)
        val eyeW = cs * 0.065f
        val gap = cs * 0.20f
        val eyeColor = Color(0xFFF8FAFF)
        listOf(-1f, 1f).forEach { side ->
            val ex = cx + side * gap
            drawRoundRect(
                color = eyeColor,
                topLeft = Offset(ex - eyeW / 2f, eyeY - eyeH / 2f),
                size = Size(eyeW, eyeH),
                cornerRadius = CornerRadius(eyeW, eyeW)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.35f),
                topLeft = Offset(ex - eyeW, eyeY - eyeH / 2f - eyeW * 0.2f),
                size = Size(eyeW * 2f, eyeH + eyeW * 0.4f),
                cornerRadius = CornerRadius(eyeW, eyeW)
            )
        }

        if (speaking) {
            val mw = cs * (0.10f + (sin(phase * 10f) + 1f) * 0.05f)
            val mh = cs * (0.05f + (sin(phase * 10f) + 1f) * 0.035f)
            drawOval(
                color = Color.White.copy(alpha = 0.75f),
                topLeft = Offset(cx - mw, ccy + cs * 0.28f - mh),
                size = Size(mw * 2f, mh * 2f)
            )
        }

        if (listening && !speaking) {
            val pulse = (sin(phase * 2.8f) + 1f) * 0.5f
            drawCircle(
                color = Color.White.copy(alpha = 0.08f + pulse * 0.12f),
                radius = ringR * (0.94f + pulse * 0.06f),
                center = Offset(cx, cy + bob),
                style = Stroke(width = scale * 0.008f)
            )
        }
    }
}

@Composable
fun VoiceModeScreen(
    wall: Int,
    amplitude: Float,
    speaking: Boolean,
    partial: String,
    continuous: Boolean = true,
    statusLine: String = "",
    onExit: () -> Unit
) {
    Box(Modifier.fillMaxSize().background(Color(0xF2080814))) {
        Wallpaper(wall, Modifier.alpha(0.35f))
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    listOf(Color(0x18081440), Color(0xDD000010)),
                    radius = 1200f
                )
            )
        )
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(300.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0x28A8C0FF), Color.Transparent))),
                contentAlignment = Alignment.Center
            ) {
                PlumAvatar(
                    modifier = Modifier.size(260.dp),
                    amplitude = amplitude,
                    speaking = speaking,
                    listening = !speaking && continuous,
                    mood = when {
                        speaking -> "speak"
                        continuous -> "listen"
                        else -> "idle"
                    }
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = when {
                    statusLine.isNotBlank() -> statusLine
                    partial.isNotBlank() -> partial
                    speaking -> "Говорю…"
                    continuous -> "Live · слушаю"
                    else -> "Слушаю…"
                },
                color = Color(0xFFE8ECFF),
                fontSize = 16.sp
            )
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onExit) {
                Text("Выйти из Live", color = Color(0xFFB8C0FF), fontSize = 15.sp)
            }
        }
    }
}
