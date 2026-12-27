package com.jarvis.assistant.ui

import android.content.Context
import android.content.SharedPreferences

object JarvisPrefs {
    private const val NAME = "jarvis_prefs"

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    // Voice
    const val KEY_SENSITIVITY = "voice_sensitivity" // 0 low, 1 mid, 2 high
    const val KEY_ACTIVATION_BEEP = "activation_beep"
    const val KEY_VOICE_VOLUME = "voice_volume"
    const val KEY_SELECTED_VOICE = "selected_voice"
    const val KEY_ASR_MODE = "asr_mode"
    const val KEY_TTS_MODE = "tts_mode"

    // Character
    const val KEY_ASSISTANT_NAME = "assistant_name"
    const val KEY_PERSONALITY = "personality"
    const val KEY_SPEED_QUALITY = "speed_quality"
    const val KEY_CONFIDENCE = "confidence"

    // Presence
    const val KEY_QUIET_HOURS = "quiet_hours"
    const val KEY_ANNOUNCE_CALLS = "announce_calls"
    const val KEY_ANNOUNCE_MESSAGES = "announce_messages"

    // AI routing (not keys)
    const val KEY_AI_ROUTE = "ai_route"
    const val KEY_USE_AI = "use_ai"
    const val KEY_PREFER_CLOUD = "prefer_cloud"

    // Appearance
    const val KEY_UI_STYLE = "ui_style" // 0 premium, 1 classic

    fun getInt(context: Context, key: String, default: Int) =
        prefs(context).getInt(key, default)

    fun putInt(context: Context, key: String, value: Int) =
        prefs(context).edit().putInt(key, value).apply()

    fun getBool(context: Context, key: String, default: Boolean) =
        prefs(context).getBoolean(key, default)

    fun putBool(context: Context, key: String, value: Boolean) =
        prefs(context).edit().putBoolean(key, value).apply()

    fun getFloat(context: Context, key: String, default: Float) =
        prefs(context).getFloat(key, default)

    fun putFloat(context: Context, key: String, value: Float) =
        prefs(context).edit().putFloat(key, value).apply()

    fun getString(context: Context, key: String, default: String) =
        prefs(context).getString(key, default) ?: default

    fun putString(context: Context, key: String, value: String) =
        prefs(context).edit().putString(key, value).apply()
}
