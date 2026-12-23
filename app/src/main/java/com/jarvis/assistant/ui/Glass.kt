package com.jarvis.assistant.ui

import com.jarvis.assistant.R

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LocalTextColor = compositionLocalOf { Color(0xFFFFEAF2) }

object UiPrefs {
    private fun prefs(context: Context) = context.getSharedPreferences("jarvis_ui", Context.MODE_PRIVATE)
    fun ttsSpeed(context: Context) = prefs(context).getFloat("speed", 1f)
    fun setTtsSpeed(context: Context, value: Float) = prefs(context).edit().putFloat("speed", value).apply()
    fun textColor(context: Context) = prefs(context).getLong("tcol", 0xFFFFEAF2)
    fun setTextColor(context: Context, value: Long) = prefs(context).edit().putLong("tcol", value).apply()
    fun wall(context: Context) = prefs(context).getInt("wall", 0).coerceIn(0, 4)
    fun setWall(context: Context, value: Int) = prefs(context).edit().putInt("wall", value.coerceIn(0, 4)).apply()
}

/**
 * iOS-like liquid glass: very translucent frosted panel so wallpaper
 * shows through, soft dual-tone rim, no hard drop-shadow rectangles.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    corner: Dp = 24.dp,
    alpha: Float = 0.18f,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = (alpha + 0.14f).coerceAtMost(0.42f)),
                        Color.White.copy(alpha = alpha * 0.7f),
                        Color(0xFFD0D8F0).copy(alpha = alpha * 0.45f)
                    )
                ),
                shape
            )
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.22f)
                    )
                ),
                shape = shape
            )
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                        endY = size.height * 0.4f
                    )
                )
            },
        content = content
    )
}

@Composable
fun Wallpaper(index: Int, modifier: Modifier = Modifier) {
    val wallpapers = listOf(
        R.drawable.wallpaper_1,
        R.drawable.wallpaper_2,
        R.drawable.wallpaper_3,
        R.drawable.wallpaper_4,
        R.drawable.wallpaper_5
    )
    Image(
        painter = painterResource(wallpapers[index.coerceIn(0, wallpapers.lastIndex)]),
        contentDescription = "Обои JARVIS",
        modifier = modifier.fillMaxSize(),
        contentScale = ContentScale.Crop
    )
}
