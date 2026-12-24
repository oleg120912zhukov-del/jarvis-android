package com.jarvis.assistant

import android.content.Context

/**
 * Simple preferences for routing mode and toggles.
 * Keys themselves live in AiKeyStore (encrypted).
 */
class AiSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("nova_ai_settings", Context.MODE_PRIVATE)

    var routingMode: RoutingMode
        get() = when (prefs.getString("routing_mode", "HYBRID")) {
            "CLOUD" -> RoutingMode.CLOUD
            "LOCAL" -> RoutingMode.LOCAL
            else -> RoutingMode.HYBRID
        }
        set(value) = prefs.edit().putString("routing_mode", value.name).apply()

    var preferCloud: Boolean
        get() = prefs.getBoolean("prefer_cloud", true)
        set(value) = prefs.edit().putBoolean("prefer_cloud", value).apply()

    var useAiModel: Boolean
        get() = prefs.getBoolean("use_ai_model", true)
        set(value) = prefs.edit().putBoolean("use_ai_model", value).apply()
}
