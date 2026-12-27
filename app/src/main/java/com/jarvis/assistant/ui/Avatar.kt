package com.jarvis.assistant.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Temporary lightweight avatar for Stage 1.
 * Full kumo mascot will be restored later when the full package is present.
 */
@Composable
fun PlumAvatar(
    modifier: Modifier = Modifier,
    amplitude: Float = 0f,
    speaking: Boolean = false,
    listening: Boolean = false,
    mood: String = "idle"
) {
    GlowingOrb(modifier = modifier.size(280.dp))
}

@Composable
fun VoiceModeScreen(
    wall: Int,
    amplitude: Float,
    speaking: Boolean,
    partial: String,
    continuous: Boolean = true,
    statusLine: String = "",
    onInterrupt: () -> Unit = {},
    onExit: () -> Unit
) {
    // Redirected to Dialog-style for Stage 1
    DialogScreen()
}
