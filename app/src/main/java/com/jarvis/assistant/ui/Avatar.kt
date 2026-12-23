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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.sin

/**
 * Plum-style glass cloud: soft 3-lobe cloud, blue-violet iridescent body,
 * two vertical white eye slots, circular glass ring — matched to reference video.
 */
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
            phase += 0.04f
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
        val breath = 1f + sin(phase * 1.2f) * 0.018f + amp * 0.04f
        val bob = sin(phase * 0.8f) * scale * 0.008f

        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0x55A8B8FF), Color(0x228090F0), Color.Transparent),
                center = Offset(cx, cy + bob),
                radius = scale * 0.48f
            ),
            radius = scale * 0.48f,
            center = Offset(cx, cy + bob)
        )

        val ringR = scale * 0.42f
        drawCircle(
            color = Color(0x33FFFFFF),
            radius = ringR,
            center = Offset(cx, cy + bob),
            style = Stroke(width = scale * 0.012f)
        )
        drawCircle(
            brush = Brush.linearGradient(
                listOf(Color(0x66FFFFFF), Color(0x11FFFFFF), Color(0x44FFFFFF)),
                start = Offset(cx - ringR, cy - ringR),
                end = Offset(cx + ringR, cy + ringR)
            ),
            radius = ringR,
            center = Offset(cx, cy + bob),
            style = Stroke(width = scale * 0.008f)
        )

        val cloudScale = scale * 0.28f * breath
        val cloudCy = cy + bob + scale * 0.02f
        val path = Path()
        path.addOval(
            androidx.compose.ui.geometry.Rect(
                cx - cloudScale * 1.15f,
                cloudCy - cloudScale * 0.35f,
                cx + cloudScale * 1.15f,
                cloudCy + cloudScale * 0.85f
            )
        )
        path.addOval(
            androidx.compose.ui.geometry.Rect(
                cx - cloudScale * 1.25f,
                cloudCy - cloudScale * 0.55f,
                cx - cloudScale * 0.15f,
                cloudCy + cloudScale * 0.55f
            )
        )
        path.addOval(
            androidx.compose.ui.geometry.Rect(
                cx + cloudScale * 0.15f,
                cloudCy - cloudScale * 0.55f,
                cx + cloudScale * 1.25f,
                cloudCy + cloudScale * 0.55f
            )
        )
        path.addOval(
            androidx.compose.ui.geometry.Rect(
                cx - cloudScale * 0.65f,
                cloudCy - cloudScale * 1.05f,
                cx + cloudScale * 0.65f,
                cloudCy + cloudScale * 0.15f
            )
        )

        drawPath(
            path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFD4C8FF),
                    Color(0xFF8B9AF5),
                    Color(0xFF6B5CE6),
                    Color(0xFF9B7EF5)
                ),
                startY = cloudCy - cloudScale * 1.1f,
                endY = cloudCy + cloudScale * 0.9f
            )
        )
        drawPath(
            path,
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0x66FFFFFF),
                    Color(0x33B8A0FF),
                    Color(0x2280C0FF),
                    Color(0x00FFFFFF)
                ),
                center = Offset(cx - cloudScale * 0.2f, cloudCy - cloudScale * 0.3f),
                radius = cloudScale * 1.4f
            )
        )
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color(0xAAFFFFFF), Color(0x00FFFFFF)),
                center = Offset(cx - cloudScale * 0.35f, cloudCy - cloudScale * 0.5f),
                radius = cloudScale * 0.45f
            ),
            topLeft = Offset(cx - cloudScale * 0.7f, cloudCy - cloudScale * 0.85f),
            size = Size(cloudScale * 0.7f, cloudScale * 0.5f)
        )

        val eyeY = cloudCy - cloudScale * 0.15f
        val eyeH = cloudScale * (if (speaking) 0.22f else 0.28f)
        val eyeW = cloudScale * 0.07f
        val eyeGap = cloudScale * 0.22f
        val eyeColor = Color(0xFFF5F8FF)
        drawRoundRect(
            color = eyeColor,
            topLeft = Offset(cx - eyeGap - eyeW / 2f, eyeY - eyeH / 2f),
            size = Size(eyeW, eyeH),
            cornerRadius = CornerRadius(eyeW, eyeW)
        )
        drawRoundRect(
            color = eyeColor,
            topLeft = Offset(cx + eyeGap - eyeW / 2f, eyeY - eyeH / 2f),
            size = Size(eyeW, eyeH),
            cornerRadius = CornerRadius(eyeW, eyeW)
        )
        drawRoundRect(
            color = Color(0x66FFFFFF),
            topLeft = Offset(cx - eyeGap - eyeW, eyeY - eyeH / 2f - eyeW * 0.3f),
            size = Size(eyeW * 2f, eyeH + eyeW * 0.6f),
            cornerRadius = CornerRadius(eyeW, eyeW)
        )
        drawRoundRect(
            color = Color(0x66FFFFFF),
            topLeft = Offset(cx + eyeGap - eyeW, eyeY - eyeH / 2f - eyeW * 0.3f),
            size = Size(eyeW * 2f, eyeH + eyeW * 0.6f),
            cornerRadius = CornerRadius(eyeW, eyeW)
        )

        if (speaking) {
            val mw = cloudScale * (0.12f + (sin(phase * 9f) + 1f) * 0.06f)
            val mh = cloudScale * (0.06f + (sin(phase * 9f) + 1f) * 0.04f)
            drawOval(
                color = Color(0x88FFFFFF),
                topLeft = Offset(cx - mw, cloudCy + cloudScale * 0.25f - mh),
                size = Size(mw * 2f, mh * 2f)
            )
        }

        if (listening && !speaking) {
            val pulse = (sin(phase * 3f) + 1f) * 0.5f
            drawCircle(
                color = Color(0x33A0B0FF).copy(alpha = 0.15f + pulse * 0.2f),
                radius = ringR * (0.92f + pulse * 0.08f),
                center = Offset(cx, cy + bob),
                style = Stroke(width = scale * 0.01f)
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
    Box(Modifier.fillMaxSize().background(Color(0xF00A0A14))) {
        Wallpaper(wall, Modifier.alpha(0.45f))
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    listOf(Color(0x22081440), Color(0xCC000010)),
                    radius = 1100f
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
                    .size(320.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0x33B8C8FF), Color.Transparent)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                PlumAvatar(
                    modifier = Modifier.size(280.dp),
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
            Spacer(Modifier.height(24.dp))
            Text(
                text = when {
                    statusLine.isNotBlank() -> statusLine
                    partial.isNotBlank() -> partial
                    speaking -> "Говорю…"
                    continuous -> "Live · просто говори"
                    else -> "Слушаю…"
                },
                color = Color(0xFFE8ECFF),
                fontSize = 16.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(18.dp))
            TextButton(onClick = onExit) {
                Text("Выйти из Live", color = Color(0xFFB8C0FF), fontSize = 15.sp)
            }
        }
    }
}
