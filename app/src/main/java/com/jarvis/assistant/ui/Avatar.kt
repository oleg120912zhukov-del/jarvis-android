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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.sin

/**
 * Soft cloud / cotton-candy blob avatar inspired by Plum:
 * layered pastel blobs, glossy highlights, big eyes, reactive mouth.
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
            phase += 0.035f
            delay(16)
        }
    }
    val amp = amplitude.coerceIn(0f, 1f)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f + sin(phase * 0.7f) * h * 0.012f
        val base = minOf(w, h) * (0.34f + amp * 0.04f + sin(phase) * 0.012f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x66C9B6FF), Color(0x33A78BFA), Color.Transparent),
                center = Offset(cx, cy),
                radius = base * 2.1f
            ),
            radius = base * 2.1f,
            center = Offset(cx, cy)
        )

        fun blob(dx: Float, dy: Float, sx: Float, sy: Float, color: Color, rot: Float = 0f) {
            rotate(rot, Offset(cx + dx, cy + dy)) {
                drawOval(
                    color = color,
                    topLeft = Offset(cx + dx - sx, cy + dy - sy),
                    size = Size(sx * 2f, sy * 2f)
                )
            }
        }

        val breath = 1f + sin(phase * 1.1f) * 0.03f + amp * 0.05f
        val lean = sin(phase * 0.55f) * base * 0.04f

        blob(-base * 0.42f + lean, base * 0.08f, base * 0.52f * breath, base * 0.48f * breath, Color(0xFF8B7CF6))
        blob(base * 0.40f + lean, base * 0.10f, base * 0.50f * breath, base * 0.46f * breath, Color(0xFF7C6AE8))
        blob(lean * 0.5f, -base * 0.38f, base * 0.48f * breath, base * 0.42f * breath, Color(0xFFA594F9))
        blob(lean, base * 0.02f, base * 0.62f * breath, base * 0.58f * breath, Color(0xFFB8A9FF))
        blob(-base * 0.08f + lean, -base * 0.05f, base * 0.38f, base * 0.34f, Color(0xCCE8DFFF))

        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xAAFFFFFF), Color(0x22FFFFFF), Color.Transparent),
                center = Offset(cx - base * 0.18f, cy - base * 0.28f),
                radius = base * 0.35f
            ),
            topLeft = Offset(cx - base * 0.38f, cy - base * 0.48f),
            size = Size(base * 0.4f, base * 0.28f)
        )

        val cheekY = cy + base * 0.12f
        drawCircle(Color(0x55FF8FB8), base * 0.09f, Offset(cx - base * 0.28f, cheekY))
        drawCircle(Color(0x55FF8FB8), base * 0.09f, Offset(cx + base * 0.28f, cheekY))

        val eyeY = cy - base * 0.08f
        val eyeSpread = base * 0.22f
        val blink = if (sin(phase * 0.4f) > 0.97f) 0.15f else 1f
        val eyeH = base * 0.13f * blink
        val eyeW = base * 0.11f

        listOf(-1f, 1f).forEach { side ->
            val ex = cx + side * eyeSpread
            drawOval(
                Color.White,
                topLeft = Offset(ex - eyeW, eyeY - eyeH),
                size = Size(eyeW * 2f, eyeH * 2f)
            )
            val pupilShift = if (listening) sin(phase * 3f) * base * 0.02f else 0f
            val pupilR = eyeW * 0.55f
            drawCircle(Color(0xFF2A2150), pupilR, Offset(ex + pupilShift, eyeY))
            drawCircle(Color.White, pupilR * 0.28f, Offset(ex + pupilShift + pupilR * 0.25f, eyeY - pupilR * 0.25f))
        }

        val mouthY = cy + base * 0.28f
        when {
            speaking || mood == "speak" -> {
                val open = base * (0.06f + (sin(phase * 10f) + 1f) * 0.05f + amp * 0.04f)
                drawOval(
                    Color(0xFFFF7AA8),
                    topLeft = Offset(cx - open * 0.7f, mouthY - open * 0.55f),
                    size = Size(open * 1.4f, open * 1.1f)
                )
            }
            mood == "happy" || listening -> {
                val path = Path()
                val mw = base * 0.14f
                path.moveTo(cx - mw, mouthY)
                path.quadraticBezierTo(cx, mouthY + base * 0.08f, cx + mw, mouthY)
                drawPath(path, Color(0xFF5A4A8A), style = Stroke(width = base * 0.035f))
            }
            else -> {
                drawOval(
                    Color(0xFF9B8BC9),
                    topLeft = Offset(cx - base * 0.04f, mouthY - base * 0.015f),
                    size = Size(base * 0.08f, base * 0.03f)
                )
            }
        }

        if (listening || mood == "happy") {
            val sparkle = (sin(phase * 4f) + 1f) * 0.5f
            drawCircle(Color(0xAAFFFFFF), base * 0.04f * sparkle, Offset(cx + base * 0.55f, cy - base * 0.45f))
            drawCircle(Color(0x88FFFFFF), base * 0.025f * sparkle, Offset(cx - base * 0.58f, cy - base * 0.3f))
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
    onExit: () -> Unit
) {
    Box(Modifier.fillMaxSize().background(Color(0xE6080814))) {
        Wallpaper(wall, Modifier.alpha(0.55f))
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    listOf(Color.Transparent, Color(0x99000000)),
                    radius = 900f
                )
            )
        )
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlumAvatar(
                modifier = Modifier.size(300.dp),
                amplitude = amplitude,
                speaking = speaking,
                listening = !speaking && continuous,
                mood = when {
                    speaking -> "speak"
                    continuous -> "listen"
                    else -> "idle"
                }
            )
            Spacer(Modifier.height(28.dp))
            Text(
                text = partial.ifBlank {
                    when {
                        speaking -> "Говорю…"
                        continuous -> "Слушаю постоянно… просто говори"
                        else -> "Слушаю…"
                    }
                },
                color = Color.White,
                fontSize = 17.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(20.dp))
            TextButton(onClick = onExit) {
                Text(if (continuous) "Выйти из Live" else "✕", color = Color(0xFFD4C4FF), fontSize = 16.sp)
            }
        }
    }
}
