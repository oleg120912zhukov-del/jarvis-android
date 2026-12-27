package com.jarvis.assistant.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GuideScreen(onBack: () -> Unit = {}, onFinish: () -> Unit = onBack) {
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF061018), Color(0xFF0A1520), Color(0xFF050A10))
                )
            )
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = JarvisTheme.TextPrimary)
                }
                Column {
                    Text("ГИД", color = JarvisTheme.TextMuted, fontSize = 11.sp)
                    Text("Как пользоваться Джарвисом", color = JarvisTheme.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Text(
                "Шесть коротких пунктов. Гид можно открыть снова в настройках.",
                color = JarvisTheme.TextMuted,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
            )

            GuideBlock(
                "01", "Как говорить",
                "Скажите «Джарвис», дождитесь сигнала и говорите команду. Можно одной фразой: «Джарвис, какая погода».\n\n" +
                    "1. «Позвони маме», «Напиши Саше в Телеграм, что опоздаю»\n" +
                    "2. «Разбуди в семь утра», «Поставь таймер на 10 минут»\n" +
                    "3. «Включи фонарик», «Громкость на максимум», «Включи Bluetooth»\n" +
                    "4. «Какая погода завтра», «Курс доллара», «Что нового»\n\n" +
                    "Можно несколько дел сразу. Звонки, отправку сообщений и удаление Джарвис переспросит."
            )
            GuideBlock(
                "02", "Облачный ИИ: Groq, Gemini, GigaChat",
                "Без ключей работают команды телефона и локальная модель. С ключами Джарвис отвечает умнее и быстрее. Ключи бесплатные, нужен только аккаунт.\n\n" +
                    "Ключи вставляются в: Ещё → ИИ и модели. Система ключей не менялась в этом обновлении."
            )
            GuideBlock(
                "03", "Ваш голос",
                "Джарвис может слушаться только вас: чужие голоса и звук из видео не будут его будить.\n" +
                    "Ещё → Голос и слух → Записать образец голоса. Несколько раз скажите «Джарвис», затем прочитайте фразы."
            )
            GuideBlock(
                "04", "Live и «сделай сам»",
                "Вкладка Live включает живой разговор без слова «Джарвис». Перебивайте, когда хотите.\n" +
                    "Начните команду со слов «сделай сам» — Джарвис выполнит её в приложении. «Стоп» прерывает."
            )
            GuideBlock(
                "05", "Музыка и сценарии",
                "«Включи Queen», «включи мою музыку», «пауза», «дальше». Без интернета — скачанное.\n" +
                    "Сценарии: «я собираюсь учиться», «я собираюсь в дорогу», «режим сна»."
            )
            GuideBlock(
                "06", "Если не слышит",
                "Проверьте, что ассистент включён. Батарея для Джарвиса: без ограничений, автозапуск разрешён.\n" +
                    "Android 13+: Настройки → Приложения → Jarvis → Разрешить ограничения. Поднимите чувствительность или перезапишите голос."
            )

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onFinish,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = JarvisTheme.Cyan.copy(alpha = 0.25f),
                    contentColor = JarvisTheme.Cyan
                )
            ) {
                Text("Начать", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun GuideBlock(num: String, title: String, body: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(JarvisTheme.GlassFill)
            .border(0.5.dp, JarvisTheme.GlassBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Column {
            Text("$num  $title", color = JarvisTheme.Cyan, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(body, color = JarvisTheme.TextSecondary, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        }
    }
}
