package com.jarvis.assistant.ui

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.assistant.ui.kumo.AiCharacterStyle
import com.jarvis.assistant.ui.kumo.MascotActivity
import com.jarvis.assistant.ui.kumo.MascotCharacter
import com.jarvis.assistant.ui.kumo.MascotEmotion
import com.jarvis.assistant.ui.kumo.MascotExpression
import com.jarvis.assistant.ui.kumo.MascotGaze
import com.jarvis.assistant.ui.kumo.MascotGesture

/** Live avatar: exact Kumo mascot from Expressive Launcher (MIT). */
@Composable
fun PlumAvatar(
    modifier: Modifier = Modifier,
    amplitude: Float = 0f,
    speaking: Boolean = false,
    listening: Boolean = false,
    mood: String = "idle"
) {
    val activity = when {
        speaking -> MascotActivity.SPEAKING
        listening -> MascotActivity.LISTENING
        else -> MascotActivity.IDLE
    }
    val emotion = when (mood) {
        "happy" -> MascotEmotion.HAPPY
        "speak" -> MascotEmotion.FOCUSED
        "listen" -> MascotEmotion.CURIOUS
        else -> MascotEmotion.NEUTRAL
    }
    val expression = MascotExpression(
        emotion = emotion,
        intensity = (0.55f + amplitude * 0.4f).coerceIn(0.3f, 1f),
        gaze = if (listening) MascotGaze.USER else MascotGaze.CENTER,
        gesture = when {
            speaking -> MascotGesture.BOUNCE
            else -> MascotGesture.NONE
        }
    )
    MascotCharacter(
        expression = expression,
        activity = activity,
        modifier = modifier,
        size = 280.dp,
        style = AiCharacterStyle.CLASSIC_BLUE,
        compact = false,
        voiceLevel = if (listening || speaking) amplitude.coerceIn(0.1f, 1f) else 0f
    )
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
