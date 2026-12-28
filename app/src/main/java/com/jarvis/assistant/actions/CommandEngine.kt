package com.jarvis.assistant.actions

import android.content.Context
import android.media.AudioManager
import android.util.Log
import com.jarvis.assistant.service.JarvisAccessibilityService
import com.jarvis.assistant.service.JarvisNotificationListener
import java.util.Calendar
import java.util.Locale

/**
 * Lightweight local command engine.
 * Matches Russian phrases → DeviceController / PhoneActions / services.
 * Returns a spoken reply string for the UI / TTS.
 */
class CommandEngine(context: Context) {

    private val tag = "CommandEngine"
    private val device = DeviceController(context)
    private val phone = PhoneActions(context)
    private val appContext = context.applicationContext

    data class Result(
        val handled: Boolean,
        val reply: String
    )

    fun process(raw: String): Result {
        val text = normalize(raw)
        if (text.isBlank()) return Result(false, "Скажите или напишите команду.")

        Log.d(tag, "process: $text")

        // Order matters: more specific patterns first
        matchFlashlight(text)?.let { return it }
        matchVolume(text)?.let { return it }
        matchWifi(text)?.let { return it }
        matchBluetooth(text)?.let { return it }
        matchBrightness(text)?.let { return it }
        matchApp(text)?.let { return it }
        matchCall(text)?.let { return it }
        matchSms(text)?.let { return it }
        matchTelegram(text)?.let { return it }
        matchNotifications(text)?.let { return it }
        matchMedia(text)?.let { return it }
        matchNavigation(text)?.let { return it }
        matchTime(text)?.let { return it }
        matchGreetings(text)?.let { return it }

        return Result(false, "Принял: «$raw». Команда пока не распознана. Попробуйте «включи фонарик», «открой YouTube», «позвони маме».")
    }

    // ─── Normalizer ───────────────────────────────────────────────────

    private fun normalize(s: String): String {
        return s.lowercase(Locale("ru"))
            .replace(Regex("[«»\"']"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            // strip wake word if present
            .removePrefix("джарвис,")
            .removePrefix("джарвис ")
            .removePrefix("джарвис")
            .trim()
    }

    // ─── Flashlight ───────────────────────────────────────────────────

    private fun matchFlashlight(t: String): Result? {
        val on = t.contains("включи") || t.contains("включить") || t.contains("зажги") || t.contains("свет")
        val off = t.contains("выключи") || t.contains("выключить") || t.contains("потуши")
        if (!t.contains("фонарик") && !t.contains("фонарь") && !(t.contains("вспышк"))) return null

        return when {
            on && !off -> {
                val ok = device.setFlashlight(true)
                Result(true, if (ok) "Фонарик включён." else "Не удалось включить фонарик.")
            }
            off -> {
                val ok = device.setFlashlight(false)
                Result(true, if (ok) "Фонарик выключен." else "Не удалось выключить фонарик.")
            }
            t.contains("переключ") || t.contains("toggle") -> {
                val ok = device.toggleFlashlight()
                val state = if (device.isFlashlightOn()) "включён" else "выключен"
                Result(true, if (ok) "Фонарик $state." else "Не удалось переключить фонарик.")
            }
            else -> {
                val ok = device.toggleFlashlight()
                val state = if (device.isFlashlightOn()) "включён" else "выключен"
                Result(true, if (ok) "Фонарик $state." else "Не удалось управлять фонариком.")
            }
        }
    }

    // ─── Volume ───────────────────────────────────────────────────────

    private fun matchVolume(t: String): Result? {
        if (!(t.contains("громкост") || t.contains("звук") || t.contains("тише") || t.contains("громче") || t.contains("mute") || t.contains("без звука"))) {
            return null
        }

        // «громкость на 50» / «звук 70 процентов»
        val percentMatch = Regex("(?:громкост[ьи]?|звук)\\s*(?:на)?\\s*(\\d{1,3})").find(t)
            ?: Regex("(\\d{1,3})\\s*%?\\s*(?:процент)?").find(t)
        if (percentMatch != null && (t.contains("громкост") || t.contains("звук"))) {
            val p = percentMatch.groupValues[1].toIntOrNull()?.coerceIn(0, 100) ?: return null
            val ok = device.setVolume(percent = p)
            return Result(true, if (ok) "Громкость $p%." else "Не удалось изменить громкость.")
        }

        when {
            t.contains("максимум") || t.contains("на максимум") || t.contains("на полную") -> {
                val ok = device.setVolume(percent = 100)
                return Result(true, if (ok) "Громкость на максимум." else "Не удалось.")
            }
            t.contains("тише") || t.contains("убавь") || t.contains("тише") -> {
                val ok = device.volumeDown()
                return Result(true, if (ok) "Тише." else "Не удалось.")
            }
            t.contains("громче") || t.contains("прибавь") -> {
                val ok = device.volumeUp()
                return Result(true, if (ok) "Громче." else "Не удалось.")
            }
            t.contains("без звука") || t.contains("выключи звук") || t.contains("mute") || t.contains("мут") -> {
                val ok = device.mute()
                return Result(true, if (ok) "Звук выключен." else "Не удалось.")
            }
            t.contains("включи звук") || t.contains("unmute") -> {
                val ok = device.unmute()
                return Result(true, if (ok) "Звук включён." else "Не удалось.")
            }
        }
        return null
    }

    // ─── Wi-Fi ────────────────────────────────────────────────────────

    private fun matchWifi(t: String): Result? {
        if (!(t.contains("wi-fi") || t.contains("wifi") || t.contains("вайфай") || t.contains("вай-фай") || t.contains("wi fi"))) {
            return null
        }
        return when {
            t.contains("выключи") || t.contains("отключи") -> {
                device.setWifi(false)
                Result(true, "Открываю настройки Wi-Fi.")
            }
            t.contains("включи") || t.contains("подключи") -> {
                device.setWifi(true)
                Result(true, "Открываю настройки Wi-Fi.")
            }
            else -> {
                device.openWifiSettings()
                Result(true, "Открываю Wi-Fi.")
            }
        }
    }

    // ─── Bluetooth ────────────────────────────────────────────────────

    private fun matchBluetooth(t: String): Result? {
        if (!(t.contains("bluetooth") || t.contains("блютуз") || t.contains("синезуб"))) return null
        return when {
            t.contains("выключи") || t.contains("отключи") -> {
                device.setBluetooth(false)
                Result(true, "Открываю настройки Bluetooth.")
            }
            t.contains("включи") || t.contains("подключи") -> {
                device.setBluetooth(true)
                Result(true, "Открываю настройки Bluetooth.")
            }
            else -> {
                device.openBluetoothSettings()
                Result(true, "Открываю Bluetooth.")
            }
        }
    }

    // ─── Brightness ───────────────────────────────────────────────────

    private fun matchBrightness(t: String): Result? {
        if (!(t.contains("яркост") || t.contains("ярче") || t.contains("темнее"))) return null
        val percent = Regex("(\\d{1,3})").find(t)?.groupValues?.get(1)?.toIntOrNull()
        return when {
            percent != null -> {
                val ok = device.setBrightness(percent.coerceIn(0, 100))
                Result(true, if (ok) "Яркость $percent%." else "Нужно разрешение на изменение системных настроек.")
            }
            t.contains("максимум") || t.contains("ярче") -> {
                val ok = device.setBrightness(100)
                Result(true, if (ok) "Яркость на максимум." else "Нужно разрешение WRITE_SETTINGS.")
            }
            t.contains("минимум") || t.contains("темнее") -> {
                val ok = device.setBrightness(10)
                Result(true, if (ok) "Яркость уменьшена." else "Нужно разрешение WRITE_SETTINGS.")
            }
            else -> null
        }
    }

    // ─── Apps ─────────────────────────────────────────────────────────

    private fun matchApp(t: String): Result? {
        val openPatterns = listOf("открой", "открыть", "запусти", "запустить", "включи приложение")
        if (openPatterns.none { t.contains(it) }) return null

        // strip verbs
        var name = t
        openPatterns.forEach { name = name.replace(it, "") }
        name = name.replace("приложение", "").replace("апп", "").trim()
        if (name.isBlank() || name.length < 2) return null

        // common aliases
        val aliases = mapOf(
            "ютуб" to "youtube",
            "youtube" to "youtube",
            "телеграм" to "telegram",
            "telegram" to "telegram",
            "ватсап" to "whatsapp",
            "whatsapp" to "whatsapp",
            "хром" to "chrome",
            "chrome" to "chrome",
            "карты" to "maps",
            "навигатор" to "maps",
            "настройки" to "settings",
            "камеру" to "camera",
            "камера" to "camera",
            "галерею" to "gallery",
            "галерея" to "gallery",
            "музыку" to "music",
            "spotify" to "spotify",
            "яндекс музык" to "яндекс музыка"
        )
        val query = aliases.entries.firstOrNull { name.contains(it.key) }?.value ?: name

        if (query == "settings" || name.contains("настройки")) {
            device.openSettings()
            return Result(true, "Открываю настройки.")
        }

        val ok = device.openAppByName(query)
        return Result(
            true,
            if (ok) "Открываю $query." else "Не нашёл приложение «$name»."
        )
    }

    // ─── Calls ────────────────────────────────────────────────────────

    private fun matchCall(t: String): Result? {
        if (!(t.contains("позвони") || t.contains("набери") || t.contains("звонок") || t.contains("вызови"))) {
            return null
        }
        // «позвони маме» / «позвони +7900...»
        val after = t
            .replace("позвони", "")
            .replace("набери", "")
            .replace("вызови", "")
            .replace("звонок", "")
            .replace("номер", "")
            .trim()

        if (after.isBlank()) return Result(true, "Кому позвонить?")

        // phone number?
        val digits = after.replace(Regex("[^0-9+]"), "")
        if (digits.length >= 5) {
            val ok = phone.call(digits)
            return Result(true, if (ok) "Звоню $digits." else "Не удалось позвонить.")
        }

        val ok = phone.callContact(after)
        return Result(
            true,
            if (ok) "Звоню контакту $after." else "Контакт «$after» не найден. Проверьте разрешение на контакты."
        )
    }

    // ─── SMS ──────────────────────────────────────────────────────────

    private fun matchSms(t: String): Result? {
        if (!(t.contains("смс") || t.contains("sms") || t.contains("напиши смс") || t.contains("отправь смс") || t.contains("прочитай смс"))) {
            return null
        }
        if (t.contains("прочитай") || t.contains("какие смс")) {
            return Result(true, "Чтение SMS требует разрешения READ_SMS. Откройте последние сообщения вручную или выдайте разрешение.")
        }
        // «напиши смс маме привет» — simple split
        val bodyMatch = Regex("(?:смс|sms)\\s+(?:для\\s+)?([\\w\\s]+?)\\s*[:\\-]\\s*(.+)").find(t)
        if (bodyMatch != null) {
            val who = bodyMatch.groupValues[1].trim()
            val body = bodyMatch.groupValues[2].trim()
            val ok = phone.sendSmsToContact(who, body)
            return Result(true, if (ok) "Открываю SMS для $who." else "Не нашёл контакт $who.")
        }
        return Result(true, "Скажите: «напиши смс Маше: текст».")
    }

    // ─── Telegram ─────────────────────────────────────────────────────

    private fun matchTelegram(t: String): Result? {
        if (!(t.contains("телеграм") || t.contains("telegram") || t.contains("тг"))) return null
        if (t.contains("напиши") || t.contains("отправь") || t.contains("сообщение")) {
            val text = t.substringAfter(":").substringAfter("что ").trim()
                .ifBlank { t.replace(Regex(".*(телеграм|telegram|тг)"), "").trim() }
            val ok = if (text.isNotBlank() && text.length > 2) phone.shareToTelegram(text) else phone.openTelegram()
            return Result(true, if (ok) "Открываю Telegram." else "Telegram не найден.")
        }
        val ok = phone.openTelegram()
        return Result(true, if (ok) "Открываю Telegram." else "Telegram не установлен.")
    }

    // ─── Notifications ────────────────────────────────────────────────

    private fun matchNotifications(t: String): Result? {
        if (!(t.contains("уведомлен") || t.contains("нотификац") || t.contains("какие сообщения"))) return null
        val listener = JarvisNotificationListener.instance
        if (listener == null) {
            return Result(
                true,
                "Нужен доступ к уведомлениям. Включите «Чтение уведомлений» в настройках JARVIS (пункт 8 онбординга)."
            )
        }
        val list = listener.getRecentNotifications(5)
        if (list.isEmpty()) return Result(true, "Новых уведомлений нет.")
        val summary = list.take(3).joinToString("; ") { n ->
            val title = n.title.ifBlank { n.packageName }
            val text = n.text.take(40)
            "$title: $text"
        }
        return Result(true, "Последние: $summary.")
    }

    // ─── Media ────────────────────────────────────────────────────────

    private fun matchMedia(t: String): Result? {
        val listener = JarvisNotificationListener.instance
        when {
            t.contains("пауза") || t.contains("паузу") || (t.contains("останови") && t.contains("музык")) -> {
                val ok = listener?.mediaPause() == true
                return Result(true, if (ok) "Пауза." else "Нет активного медиа или нет доступа к уведомлениям.")
            }
            (t.contains("продолжи") || t.contains("play") || t.contains("играй")) && (t.contains("музык") || t.contains("трек")) -> {
                val ok = listener?.mediaPlay() == true
                return Result(true, if (ok) "Играю." else "Нет активного медиа.")
            }
            t.contains("следующ") || t.contains("дальше") || t.contains("next") -> {
                val ok = listener?.mediaNext() == true
                return Result(true, if (ok) "Следующий трек." else "Нет активного медиа.")
            }
            t.contains("предыдущ") || t.contains("назад") && t.contains("трек") -> {
                val ok = listener?.mediaPrevious() == true
                return Result(true, if (ok) "Предыдущий трек." else "Нет активного медиа.")
            }
            t.contains("включи музык") || t.contains("музыку") && t.contains("включи") -> {
                // try open music app + play
                device.openAppByName("music") || device.openAppByName("spotify") || device.openAppByName("яндекс")
                listener?.mediaPlay()
                return Result(true, "Включаю музыку.")
            }
        }
        return null
    }

    // ─── Navigation / Accessibility ───────────────────────────────────

    private fun matchNavigation(t: String): Result? {
        val a11y = JarvisAccessibilityService.instance
        when {
            t.contains("нажми назад") || t == "назад" || t.contains("кнопка назад") -> {
                val ok = a11y?.performBack() == true
                return Result(
                    true,
                    if (ok) "Назад." else "Нужна служба спец. возможностей (пункт 7 онбординга)."
                )
            }
            t.contains("на главную") || t.contains("домой") || t.contains("home") -> {
                val ok = a11y?.performHome() == true
                return Result(true, if (ok) "На главный экран." else "Нужна служба спец. возможностей.")
            }
            t.contains("недавние") || t.contains("недавние приложения") || t.contains("список приложений") -> {
                val ok = a11y?.performRecents() == true
                return Result(true, if (ok) "Недавние приложения." else "Нужна служба спец. возможностей.")
            }
            t.contains("шторк") || t.contains("уведомления вниз") -> {
                val ok = a11y?.performNotifications() == true
                return Result(true, if (ok) "Шторка уведомлений." else "Нужна служба спец. возможностей.")
            }
        }
        return null
    }

    // ─── Time ─────────────────────────────────────────────────────────

    private fun matchTime(t: String): Result? {
        if (!(t.contains("время") || t.contains("который час") || t.contains("сколько время"))) return null
        val cal = Calendar.getInstance()
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        return Result(true, "Сейчас %02d:%02d, сэр.".format(h, m))
    }

    // ─── Greetings ────────────────────────────────────────────────────

    private fun matchGreetings(t: String): Result? {
        return when {
            t.contains("привет") || t.contains("здравств") || t.contains("добрый") ->
                Result(true, "Здравствуйте. Чем могу помочь?")
            t.contains("как дела") || t.contains("как ты") ->
                Result(true, "Всё в порядке. Готов к командам.")
            t.contains("спасибо") ->
                Result(true, "Всегда пожалуйста.")
            t.contains("стоп") || t.contains("отмен") || t.contains("хватит") ->
                Result(true, "Отменено.")
            else -> null
        }
    }
}
