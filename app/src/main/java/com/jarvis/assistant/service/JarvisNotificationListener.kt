package com.jarvis.assistant.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Notification Listener used for:
 * - Reading recent notifications (voice: «какие уведомления»)
 * - Media session control (play / pause / next / previous)
 * - Presence announcements (incoming messages / calls)
 */
class JarvisNotificationListener : NotificationListenerService() {

    companion object {
        @Volatile
        var instance: JarvisNotificationListener? = null
            private set

        fun isEnabled(context: Context): Boolean {
            val cn = ComponentName(context, JarvisNotificationListener::class.java)
            val flat = android.provider.Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            return flat.split(":").any {
                ComponentName.unflattenFromString(it)?.equals(cn) == true
            }
        }
    }

    data class SimpleNotification(
        val packageName: String,
        val title: String,
        val text: String,
        val postTime: Long
    )

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
    }

    override fun onListenerDisconnected() {
        instance = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // Stage 1: collect; later stages will push to Presence / TTS
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // no-op for now
    }

    // ─── Public API ───────────────────────────────────────────────────

    fun getRecentNotifications(limit: Int = 10): List<SimpleNotification> {
        val active = try {
            activeNotifications?.toList().orEmpty()
        } catch (_: SecurityException) {
            emptyList()
        }
        return active
            .sortedByDescending { it.postTime }
            .take(limit)
            .map { sbn ->
                val extras = sbn.notification.extras
                SimpleNotification(
                    packageName = sbn.packageName,
                    title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
                    text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty(),
                    postTime = sbn.postTime
                )
            }
    }

    // ─── Media control ────────────────────────────────────────────────

    private fun activeMediaController(): MediaController? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP) return null
        val msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            ?: return null
        val cn = ComponentName(this, JarvisNotificationListener::class.java)
        return try {
            msm.getActiveSessions(cn).firstOrNull()
        } catch (_: SecurityException) {
            null
        }
    }

    fun mediaPlay(): Boolean {
        val c = activeMediaController() ?: return false
        c.transportControls.play()
        return true
    }

    fun mediaPause(): Boolean {
        val c = activeMediaController() ?: return false
        c.transportControls.pause()
        return true
    }

    fun mediaNext(): Boolean {
        val c = activeMediaController() ?: return false
        c.transportControls.skipToNext()
        return true
    }

    fun mediaPrevious(): Boolean {
        val c = activeMediaController() ?: return false
        c.transportControls.skipToPrevious()
        return true
    }

    fun mediaPlayPause(): Boolean {
        val c = activeMediaController() ?: return false
        val state = c.playbackState?.state
        return if (state == android.media.session.PlaybackState.STATE_PLAYING) {
            mediaPause()
        } else {
            mediaPlay()
        }
    }
}
