package com.jarvis.assistant.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import kotlin.math.cos
import kotlin.math.sin

/**
 * Kumo-style mascot reconstructed from ExpressiveLauncher:
 * Classic Blue palette (top #4264F0, bottom #A7D4FF, eye #F2F5FA, blush #FF8AA1),
 * EmotionPose-driven lids/blush/sparkle/breath/tremor, soft cloud morph.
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
            phase += 0.028f
            delay(16)
        }
    }
    val amp = amplitude.coerceIn(0f, 1f)
    val isSpeak = speaking
    val isListen = listening && !speaking

    val breath = 1f + sin(phase * 1.1f) * 0.022f + amp * 0.04f
    val bob = sin(phase * 0.65f) * 6f
    val tremor = if (isListen) sin(phase * 14f) * 1.2f else 0f
    val eyeOpen = when {
        isSpeak -> 0.55f + sin(phase * 12f) * 0.08f
        mood == "happy" -> 0.72f
        else -> 0.88f
    }
    val blush = when {
        isSpeak -> 0.35f
        isListen -> 0.18f + amp * 0.15f
        else -> 0.08f
    }
    val sparkle = if (isSpeak || amp > 0.4f) 0.55f else if (isListen) 0.25f else 0.05f
    val mouthOpen = if (isSpeak) 0.35f + (sin(phase * 11f) + 1f) * 0.25f else 0f

    val topC = Color(0xFF4264F0)
    val bottomC = Color(0xFFA7D4FF)
    val echoTop = Color(0xFF3A5FF2)
    val echoBottom = Color(0xFF8CC7FF)
    val eyeC = Color(0xFFF2F5FA)
    val blushC = Color(0xFFFF8AA1)

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f + tremor
        val cy = h / 2f + bob
        val s = minOf(w, h) * 0.42f * breath

        drawCircle(
            brush = Brush.radialGradient(
                listOf(topC.copy(alpha = 0.28f + amp * 0.2f), Color.Transparent),
                center = Offset(cx, cy + s * 0.15f),
                radius = s * 1.55f
            ),
            radius = s * 1.55f,
            center = Offset(cx, cy + s * 0.15f)
        )

        val echo = Path().apply {
            addOval(Rect(cx - s * 1.15f, cy - s * 0.35f, cx + s * 1.15f, cy + s * 0.95f))
            addOval(Rect(cx - s * 0.55f, cy - s * 1.05f, cx + s * 0.55f, cy + s * 0.15f))
            addOval(Rect(cx - s * 1.25f, cy - s * 0.55f, cx - s * 0.15f, cy + s * 0.55f))
            addOval(Rect(cx + s * 0.15f, cy - s * 0.55f, cx + s * 1.25f, cy + s * 0.55f))
        }
        drawPath(
            echo,
            brush = Brush.verticalGradient(
                listOf(echoTop.copy(alpha = 0.35f), echoBottom.copy(alpha = 0.2f)),
                startY = cy - s, endY = cy + s
            )
        )

        val body = Path().apply {
            addOval(Rect(cx - s * 1.18f, cy - s * 0.22f, cx + s * 1.18f, cy + s * 0.98f))
            addOval(Rect(cx - s * 1.28f, cy - s * 0.55f, cx - s * 0.18f, cy + s * 0.62f))
            addOval(Rect(cx + s * 0.18f, cy - s * 0.55f, cx + s * 1.28f, cy + s * 0.62f))
            addOval(Rect(cx - s * 0.58f, cy - s * 1.12f, cx + s * 0.58f, cy + s * 0.18f))
            addOval(Rect(cx - s * 0.95f, cy - s * 0.88f, cx - s * 0.12f, cy - s * 0.02f))
        }
        drawPath(
            body,
            brush = Brush.verticalGradient(
                listOf(topC, Color(0xFF6B8FF5), bottomC),
                startY = cy - s * 1.15f,
                endY = cy + s * 1.05f
            )
        )
        drawPath(
            body,
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.08f), Color.Transparent),
                center = Offset(cx - s * 0.28f, cy - s * 0.4f),
                radius = s * 1.3f
            )
        )
        drawOval(
            brush = Brush.radialGradient(
                listOf(Color.White.copy(alpha = 0.7f), Color.Transparent),
                center = Offset(cx - s * 0.35f, cy - s * 0.55f),
                radius = s * 0.35f
            ),
            topLeft = Offset(cx - s * 0.7f, cy - s * 0.9f),
            size = Size(s * 0.55f, s * 0.38f)
        )

        val eyeY = cy - s * 0.06f
        val eyeH = s * 0.28f * eyeOpen
        val eyeW = s * 0.09f
        val gap = s * 0.22f
        listOf(-1f, 1f).forEach { side ->
            val ex = cx + side * gap
            drawRoundRect(
                color = Color.White.copy(alpha = 0.25f),
                topLeft = Offset(ex - eyeW * 1.1f, eyeY - eyeH * 0.55f),
                size = Size(eyeW * 2.2f, eyeH * 1.1f),
                cornerRadius = CornerRadius(eyeW, eyeW)
            )
            drawRoundRect(
                color = eyeC,
                topLeft = Offset(ex - eyeW / 2f, eyeY - eyeH / 2f),
                size = Size(eyeW, eyeH),
                cornerRadius = CornerRadius(eyeW * 0.45f, eyeW * 0.45f)
            )
        }

        if (blush > 0.02f) {
            listOf(-1f, 1f).forEach { side ->
                drawOval(
                    color = blushC.copy(alpha = blush),
                    topLeft = Offset(cx + side * s * 0.55f - s * 0.14f, cy + s * 0.18f),
                    size = Size(s * 0.28f, s * 0.14f)
                )
            }
        }

        if (mouthOpen > 0.05f) {
            val mw = s * 0.12f * mouthOpen
            val mh = s * 0.08f * mouthOpen
            drawOval(
                color = Color(0xFF2A3A8A).copy(alpha = 0.55f),
                topLeft = Offset(cx - mw, cy + s * 0.32f - mh),
                size = Size(mw * 2f, mh * 2f)
            )
        }

        if (sparkle > 0.05f) {
            val spark = Color.White.copy(alpha = sparkle * 0.85f)
            for (i in 0 until 6) {
                val a = phase * 1.7f + i * 1.05f
                val rr = s * (1.15f + 0.12f * sin(phase * 2f + i))
                val sx = cx + cos(a) * rr
                val sy = cy + sin(a) * rr * 0.85f
                val ss = s * 0.035f * (0.6f + 0.4f * sin(phase * 5f + i))
                drawCircle(spark, radius = ss, center = Offset(sx, sy))
            }
        }

        if (isListen) {
            val pulse = (sin(phase * 2.6f) + 1f) * 0.5f
            drawCircle(
                color = bottomC.copy(alpha = 0.18f + pulse * 0.22f),
                radius = s * (1.25f + pulse * 0.12f),
                center = Offset(cx, cy),
                style = Stroke(width = s * 0.035f)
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
    Box(Modifier.fillMaxSize().background(Color(0xE6080A14))) {
        Wallpaper(wall, Modifier.alpha(0.28f))
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(Color(0x334264F0), Color(0x18081440), Color(0xF0000008)),
                        radius = 1100f
                    )
                )
        )
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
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
            Spacer(Modifier.height(20.dp))
            Box(
                Modifier
                    .fillMaxWidth(0.88f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.18f),
                                Color.White.copy(alpha = 0.08f)
                            )
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        statusLine.isNotBlank() -> statusLine
                        partial.isNotBlank() -> partial
                        speaking -> "Говорю…"
                        continuous -> "Слушаю…"
                        else -> "Слушаю…"
                    },
                    color = Color(0xFFF2F5FA),
                    fontSize = 16.sp
                )
            }
            Spacer(Modifier.height(14.dp))
            TextButton(onClick = onExit) {
                Text("Закрыть", color = Color(0xFFA7D4FF), fontSize = 15.sp)
            }
        }
    }
}
