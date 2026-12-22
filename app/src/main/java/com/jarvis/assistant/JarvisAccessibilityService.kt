package com.jarvis.assistant

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Read-only, opt-in screen context for the user's own accessibility workflow.
 * Does not click, type, submit forms, or store screen contents.
 */
class JarvisAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Screen content is read only when the user explicitly asks JARVIS.
    }

    override fun onInterrupt() = Unit

    fun readVisibleScreen(): String {
        val root = rootInActiveWindow ?: return "Нет доступного активного окна. Проверь, включена ли служба специальных возможностей."
        val lines = mutableListOf<String>()
        fun visit(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 12 || lines.size >= 80) return
            // Never read password fields or editable text fields.
            if (node.isPassword || node.className?.toString()?.contains("EditText", true) == true) return
            val text = node.text?.toString()?.trim().orEmpty()
            val description = node.contentDescription?.toString()?.trim().orEmpty()
            val value = when {
                text.isNotBlank() -> text
                description.isNotBlank() -> description
                else -> ""
            }
            if (value.isNotBlank() && value.length <= 500 && lines.lastOrNull() != value) {
                lines += value
            }
            for (i in 0 until node.childCount) visit(node.getChild(i), depth + 1)
        }
        try {
            visit(root, 0)
            val packageName = root.packageName?.toString().orEmpty()
            if (lines.isEmpty()) return "На экране не найден доступный для чтения текст."
            return ("Приложение: " + packageName + "\n" + lines.joinToString("\n")).take(8000)
        } finally {
            root.recycle()
        }
    }

    companion object {
        @Volatile private var instance: JarvisAccessibilityService? = null
        fun readCurrentScreen(): String =
            instance?.readVisibleScreen()
                ?: "Служба чтения экрана выключена. Включи JARVIS в настройках специальных возможностей Android."
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }
}
