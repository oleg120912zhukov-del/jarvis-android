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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import kotlinx.coroutines.delay

/**
 * Exact Kumo call pattern from Expressive Launcher AssistantOverlay + AssistantController:
 * - stable expression (not amplitude-driven)
 * - voiceLevelProvider for mic reaction
 * - onPoke cycles the same 5 reactions
 * - scheduleEmotionDecay(3800) returns to NEUTRAL (was missing → SPIN/EXCITED stuck)
 */
@Composable
fun PlumAvatar(
    modifier: Modifier = Modifier,
    amplitude: Float = 0f,
    speaking: Boolean = false,
    listening: Boolean = false,
    mood: String = "idle"
) {
    val ampState = remember { mutableStateOf(0f) }
    ampState.value = amplitude.coerceIn(0f, 1f)

    val activity = when {
        speaking -> MascotActivity.SPEAKING
        listening -> MascotActivity.LISTENING
        else -> MascotActivity.IDLE
    }

    // expressionSeq mirrors AssistantController.expressionSeq
    var expressionSeq by remember { mutableIntStateOf(0) }
    var expression by remember {
        mutableStateOf(
            MascotExpression(
                emotion = MascotEmotion.NEUTRAL,
                intensity = 0.55f,
                gaze = MascotGaze.USER,
                gesture = MascotGesture.NONE,
                seq = 0
            )
        )
    }

    // Keep base activity expression when not in a poke/decay window
    LaunchedEffect(activity) {
        if (expression.gesture != MascotGesture.NONE && expression.emotion != MascotEmotion.NEUTRAL) {
            return@LaunchedEffect
        }
        expressionSeq++
        expression = when (activity) {
            MascotActivity.SPEAKING -> MascotExpression(
                emotion = MascotEmotion.HAPPY,
                intensity = 0.70f,
                gaze = MascotGaze.USER,
                gesture = MascotGesture.NONE,
                seq = expressionSeq
            )
            MascotActivity.LISTENING -> MascotExpression(
                emotion = MascotEmotion.NEUTRAL,
                intensity = 0.55f,
                gaze = MascotGaze.USER,
                gesture = MascotGesture.NONE,
                seq = expressionSeq
            )
            else -> MascotExpression(
                emotion = MascotEmotion.NEUTRAL,
                intensity = 0.55f,
                gaze = MascotGaze.CENTER,
                gesture = MascotGesture.NONE,
                seq = expressionSeq
            )
        }
    }

    // Exact poke cycle from AssistantController.pokeMascot()
    val pokeCycle = remember {
        listOf(
            Triple(MascotEmotion.HAPPY, MascotGesture.BOUNCE, 0.85f),
            Triple(MascotEmotion.SURPRISED, MascotGesture.WINK, 0.80f),
            Triple(MascotEmotion.EMBARRASSED, MascotGesture.TILT, 0.82f),
            Triple(MascotEmotion.EXCITED, MascotGesture.SPIN, 0.90f),
            Triple(MascotEmotion.IRONIC, MascotGesture.WINK, 0.75f),
        )
    }
    var pokeIndex by remember { mutableIntStateOf(0) }

    // scheduleEmotionDecay(3800) — exact behaviour from AssistantController
    LaunchedEffect(expressionSeq) {
        val emo = expression.emotion
        val gest = expression.gesture
        if (emo == MascotEmotion.NEUTRAL && gest == MascotGesture.NONE) return@LaunchedEffect
        delay(3800L)
        while (activity == MascotActivity.SPEAKING) {
            delay(600L)
        }
        if (expression.seq == expressionSeq &&
            (expression.emotion != MascotEmotion.NEUTRAL || expression.gesture != MascotGesture.NONE)
        ) {
            expressionSeq++
            expression = MascotExpression(
                emotion = MascotEmotion.NEUTRAL,
                intensity = 0.55f,
                gaze = MascotGaze.USER,
                gesture = MascotGesture.NONE,
                seq = expressionSeq
            )
        }
    }

    MascotCharacter(
        expression = expression,
        activity = activity,
        modifier = modifier,
        size = 280.dp,
        style = AiCharacterStyle.CLASSIC_BLUE,
        compact = false,
        animateIdle = true,
        voiceLevelProvider = {
            val v = ampState.value
            if (v < 0.08f) 0f else v
        },
        onPoke = {
            val (emo, gest, intens) = pokeCycle[pokeIndex % pokeCycle.size]
            pokeIndex++
            expressionSeq++
            expression = MascotExpression(
                emotion = emo,
                intensity = intens,
                gaze = MascotGaze.USER,
                gesture = gest,
                seq = expressionSeq
            )
        }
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
                        continuous -> "Live · слушаю"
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
