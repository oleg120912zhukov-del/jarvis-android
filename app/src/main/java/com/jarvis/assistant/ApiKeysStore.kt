package com.jarvis.assistant

import android.content.Context
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

enum class LlmProvider(val id: String, val displayName: String) {
    GROQ("groq", "Groq"),
    GEMINI("gemini", "Gemini"),
    GIGACHAT("gigachat", "GigaChat"),
    LOCAL("local", "Локально")
}

enum class RoutingMode(val id: String, val displayName: String) {
    HYBRID("hybrid", "Гибрид"),
    CLOUD("cloud", "Облако"),
    LOCAL("local", "Локально")
}

/**
 * Secure on-device storage for user-provided cloud API keys.
 * Keys never leave the device; encryption uses AndroidKeyStore AES-GCM.
 */
class ApiKeysStore(context: Context) {
    private val prefs = context.getSharedPreferences("jarvis_api_keys", Context.MODE_PRIVATE)
    private val modePrefs = context.getSharedPreferences("jarvis_routing", Context.MODE_PRIVATE)

    fun saveKey(provider: LlmProvider, key: String) {
        require(provider != LlmProvider.LOCAL) { "Локальный режим не требует ключа" }
        if (key.isBlank()) {
            clearKey(provider)
            return
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getKey())
        val encrypted = cipher.doFinal(key.toByteArray(Charsets.UTF_8))
        val packed = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(encrypted, Base64.NO_WRAP)
        check(prefs.edit().putString(provider.id, packed).commit()) {
            "Не удалось сохранить ключ ${provider.displayName}"
        }
    }

    fun loadKey(provider: LlmProvider): String? {
        if (provider == LlmProvider.LOCAL) return null
        val packed = prefs.getString(provider.id, null) ?: return null
        return try {
            val parts = packed.split(":")
            require(parts.size == 2)
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun hasKey(provider: LlmProvider): Boolean =
        !loadKey(provider).isNullOrBlank()

    fun clearKey(provider: LlmProvider) {
        prefs.edit().remove(provider.id).commit()
    }

    fun clearAll() {
        prefs.edit().clear().commit()
    }

    fun getRoutingMode(): RoutingMode {
        val id = modePrefs.getString("mode", RoutingMode.HYBRID.id) ?: RoutingMode.HYBRID.id
        return RoutingMode.entries.find { it.id == id } ?: RoutingMode.HYBRID
    }

    fun setRoutingMode(mode: RoutingMode) {
        modePrefs.edit().putString("mode", mode.id).apply()
    }

    /** Ordered list of providers to try for Hybrid / Cloud modes. */
    fun getProviderOrder(): List<LlmProvider> = listOf(
        LlmProvider.GROQ,
        LlmProvider.GEMINI,
        LlmProvider.GIGACHAT
    )

    private fun getKey(): javax.crypto.SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is javax.crypto.SecretKey) return existing
        val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(
            android.security.keystore.KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
                    android.security.keystore.KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    companion object {
        private const val KEY_ALIAS = "jarvis-api-keys-master"
    }
}
