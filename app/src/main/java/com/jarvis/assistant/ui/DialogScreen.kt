package com.jarvis.assistant.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun DialogScreen() {
    var input by remember { mutableStateOf("") }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF061018),
                        Color(0xFF0A1520),
                        Color(0xFF050A10)
                    )
                )
            )
    ) {
        // Soft smoke / nebula
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x2240A0C0), Color.Transparent),
                    center = Offset(size.width * 0.3f, size.height * 0.35f),
                    radius = size.minDimension * 0.7f
                ),
                radius = size.minDimension * 0.7f,
                center = Offset(size.width * 0.3f, size.height * 0.35f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x183060A0), Color.Transparent),
                    center = Offset(size.width * 0.75f, size.height * 0.55f),
                    radius = size.minDimension * 0.55f
                ),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.75f, size.height * 0.55f)
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(48.dp))
            Text(
                text = "Диалог",
                color = JarvisTheme.TextPrimary,
                fontSize = 22.sp,
                modifier = Modifier.padding(horizontal = 24.dp).fillMaxWidth()
            )
            Text(
                text = "СЕССИЯ · 0 РЕПЛИК · ОНЛАЙН",
                color = JarvisTheme.TextMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp).fillMaxWidth()
            )

            Spacer(Modifier.weight(0.35f))

            // Glowing particle orb
            GlowingOrb(modifier = Modifier.size(220.dp))

            Spacer(Modifier.height(20.dp))
            Text(
                text = "Здесь будет ваш разговор с Джарвисом, голосом и текстом.",
                color = JarvisTheme.TextSecondary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 40.dp)
            )

            Spacer(Modifier.weight(0.45f))

            // Quick suggestions
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Что ещё на сегодня?", "Повтори", "Отмени").forEach { label ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(JarvisTheme.GlassFill)
                            .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(20.dp))
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(label, color = JarvisTheme.TextSecondary, fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Input bar
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(JarvisTheme.GlassFillStrong)
                    .border(0.8.dp, JarvisTheme.GlassBorder, RoundedCornerShape(28.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    textStyle = TextStyle(color = JarvisTheme.TextPrimary, fontSize = 15.sp),
                    cursorBrush = SolidColor(JarvisTheme.Cyan),
                    decorationBox = { inner ->
                        if (input.isEmpty()) {
                            Text("Написать: Джарвис…", color = JarvisTheme.TextMuted, fontSize = 15.sp)
                        }
                        inner()
                    }
                )
                IconButton(onClick = { /* send later */ }) {
                    Icon(Icons.Default.Send, contentDescription = "Отправить", tint = JarvisTheme.Cyan)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun GlowingOrb(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "orb")
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rot"
    )

    // Precomputed particles
    val particles = remember {
        List(48) {
            Triple(
                Random.nextFloat() * 360f,
                0.35f + Random.nextFloat() * 0.55f,
                0.4f + Random.nextFloat() * 0.6f
            )
        }
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseR = size.minDimension / 2f * 0.38f * pulse

        // Outer glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x5540D0E8), Color(0x1840A0C0), Color.Transparent),
                center = Offset(cx, cy),
                radius = baseR * 2.8f
            ),
            radius = baseR * 2.8f,
            center = Offset(cx, cy)
        )

        // Particle ring
        particles.forEach { (angle0, dist, alpha) ->
            val a = Math.toRadians((angle0 + rotation * 0.4f).toDouble())
            val r = baseR * dist * 1.6f
            val x = cx + (cos(a) * r).toFloat()
            val y = cy + (sin(a) * r).toFloat()
            drawCircle(
                color = Color(0xFF7AD7FF).copy(alpha = alpha * 0.7f),
                radius = 2.2f + alpha * 2.5f,
                center = Offset(x, y)
            )
        }

        // Core
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFB8F0FF),
                    Color(0xFF40C8E0),
                    Color(0xFF2080A0),
                    Color(0x00204060)
                ),
                center = Offset(cx, cy),
                radius = baseR * 1.15f
            ),
            radius = baseR * 1.15f,
            center = Offset(cx, cy)
        )

        // Bright center
        drawCircle(
            color = Color(0xFFE0F8FF),
            radius = baseR * 0.22f,
            center = Offset(cx, cy)
        )
    }
}
