package com.jarvis.assistant.actions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Communication actions: contacts, calls, SMS, Telegram.
 * Requires corresponding runtime permissions (requested in onboarding / later).
 */
class PhoneActions(private val context: Context) {

    private val tag = "PhoneActions"

    data class Contact(
        val id: String,
        val name: String,
        val phone: String?
    )

    private fun hasPermission(perm: String): Boolean =
        ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

    // ─── Contacts ─────────────────────────────────────────────────────

    fun findContact(query: String): Contact? {
        if (!hasPermission(Manifest.permission.READ_CONTACTS)) return null
        val q = query.trim()
        if (q.isEmpty()) return null

        return try {
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
            val args = arrayOf("%$q%")

            context.contentResolver.query(uri, projection, selection, args, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    Contact(
                        id = cursor.getString(0),
                        name = cursor.getString(1) ?: q,
                        phone = cursor.getString(2)
                    )
                } else null
            }
        } catch (e: Exception) {
            Log.w(tag, "findContact failed", e)
            null
        }
    }

    fun listContacts(limit: Int = 20): List<Contact> {
        if (!hasPermission(Manifest.permission.READ_CONTACTS)) return emptyList()
        val result = mutableListOf<Contact>()
        try {
            val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            context.contentResolver.query(
                uri, projection, null, null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                var count = 0
                while (cursor.moveToNext() && count < limit) {
                    result += Contact(
                        id = cursor.getString(0),
                        name = cursor.getString(1) ?: "",
                        phone = cursor.getString(2)
                    )
                    count++
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "listContacts failed", e)
        }
        return result
    }

    // ─── Calls ────────────────────────────────────────────────────────

    /** Opens dialer with number (safe, no CALL_PHONE needed). */
    fun dial(number: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(number)}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(tag, "dial failed", e)
            false
        }
    }

    /** Direct call — requires CALL_PHONE permission. */
    fun call(number: String): Boolean {
        if (!hasPermission(Manifest.permission.CALL_PHONE)) {
            return dial(number) // fallback to dialer
        }
        return try {
            val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:${Uri.encode(number)}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(tag, "call failed", e)
            dial(number)
        }
    }

    fun callContact(name: String): Boolean {
        val contact = findContact(name) ?: return false
        val phone = contact.phone ?: return false
        return call(phone)
    }

    // ─── SMS ──────────────────────────────────────────────────────────

    fun sendSms(number: String, body: String = ""): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number)}")).apply {
                putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.w(tag, "sendSms failed", e)
            false
        }
    }

    fun smsContact(name: String, body: String = ""): Boolean {
        val contact = findContact(name) ?: return false
        val phone = contact.phone ?: return false
        return sendSms(phone, body)
    }

    // ─── Telegram ─────────────────────────────────────────────────────

    private val telegramPackages = listOf(
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "org.thunderdog.challegram"
    )

    fun openTelegram(): Boolean {
        for (pkg in telegramPackages) {
            try {
                val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launch)
                    return true
                }
            } catch (_: Exception) {}
        }
        // fallback: open t.me in browser
        return try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Best-effort: open Telegram share sheet with text.
     * Full "write to contact X" requires Telegram deep links or Accessibility.
     */
    fun shareToTelegram(text: String): Boolean {
        return try {
            // Prefer Telegram if installed
            for (pkg in telegramPackages) {
                try {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                        setPackage(pkg)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(intent)
                    return true
                } catch (_: Exception) {
                    // try next package
                }
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(
                Intent.createChooser(intent, "Отправить").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (e: Exception) {
            Log.w(tag, "shareToTelegram failed", e)
            false
        }
    }
}
