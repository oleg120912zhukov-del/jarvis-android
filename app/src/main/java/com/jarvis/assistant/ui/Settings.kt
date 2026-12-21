package com.jarvis.assistant.ui

import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.jarvis.assistant.R
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var speed by remember { mutableFloatStateOf(UiPrefs.ttsSpeed(context)) }
    var color by remember { mutableLongStateOf(UiPrefs.textColor(context)) }
    var wallpaper by remember { mutableIntStateOf(UiPrefs.wall(context)) }
    val palette = listOf(0xFFFFEAF2, 0xFF1A1A2E, 0xFF7B61FF, 0xFF2E9BFF, 0xFFFF5C8A, 0xFF19C37D)
    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TextButton(onClick = onBack) { Text("← Назад", color = Color(color)) }
        GlassSurface(Modifier.fillMaxWidth(), alpha = 0.2f) {
            Column(Modifier.padding(16.dp)) {
                Text("Скорость озвучки: %.1f×".format(speed), color = Color(color), fontSize = 15.sp)
                Slider(value = speed, onValueChange = { speed = it; UiPrefs.setTtsSpeed(context, it) }, valueRange = 0.5f..2f)
            }
        }
        GlassSurface(Modifier.fillMaxWidth(), alpha = 0.2f) {
            Column(Modifier.padding(16.dp)) {
                Text("Цвет текста", color = Color(color), fontSize = 15.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 12.dp)) {
                    palette.forEach { item ->
                        androidx.compose.foundation.layout.Box(
                            Modifier.size(36.dp).clip(CircleShape).background(Color(item))
                                .border(3.dp, if (color == item) Color.White else Color.Transparent, CircleShape)
                                .clickable { color = item; UiPrefs.setTextColor(context, item) }
                        )
                    }
                }
            }
        }
        GlassSurface(Modifier.fillMaxWidth(), alpha = 0.2f) {
            Column(Modifier.padding(16.dp)) {
                Text("Обои", color = Color(color), fontSize = 15.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 12.dp)) {
                    (0..4).forEach { index ->
                        androidx.compose.foundation.layout.Box(
                            Modifier.size(48.dp, 72.dp).clip(RoundedCornerShape(12.dp))
                                .border(3.dp, if (wallpaper == index) Color.White else Color.Transparent, RoundedCornerShape(12.dp))
                                .clickable { wallpaper = index; UiPrefs.setWall(context, index) }
                        ) {
                            Image(
                                painter = painterResource(listOf(R.drawable.wallpaper_1, R.drawable.wallpaper_2, R.drawable.wallpaper_3, R.drawable.wallpaper_4, R.drawable.wallpaper_5)[index]),
                                contentDescription = "Обои ${index + 1}",
                                modifier = Modifier.fillMaxWidth().height(72.dp),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text("Выбери один из пяти вариантов обоев.", color = Color(color).copy(alpha = 0.7f), fontSize = 11.sp)
            }
        }
    }
}
