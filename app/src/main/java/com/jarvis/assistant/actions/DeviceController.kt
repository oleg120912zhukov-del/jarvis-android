package com.jarvis.assistant.actions

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat

/**
 * Low-level device & phone actions used by the command engine.
 * All methods are safe to call from any thread; they catch and return false on failure.
 */
class DeviceController(private val context: Context) {

    private val tag = "DeviceController"

    // ─── Flashlight ───────────────────────────────────────────────────

    private var torchOn = false

    fun setFlashlight(on: Boolean): Boolean {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            cm.setTorchMode(cameraId, on)
            torchOn = on
            true
        } catch (e: Exception) {
            Log.w(tag, "flashlight failed", e)
            false
        }
    }

    fun toggleFlashlight(): Boolean = setFlashlight(!torchOn)

    fun isFlashlightOn(): Boolean = torchOn

    // ─── Volume ───────────────────────────────────────────────────────

    private val audio: AudioManager
        get() = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun setVolume(stream: Int = AudioManager.STREAM_MUSIC, percent: Int): Boolean {
        return try {
            val max = audio.getStreamMaxVolume(stream)
            val target = (percent.coerceIn(0, 100) / 100f * max).toInt()
            audio.setStreamVolume(stream, target, 0)
            true
        } catch (e: Exception) {
            Log.w(tag, "setVolume failed", e)
            false
        }
    }

    fun adjustVolume(direction: Int, stream: Int = AudioManager.STREAM_MUSIC): Boolean {
        // direction: AudioManager.ADJUST_RAISE / ADJUST_LOWER / ADJUST_MUTE
        return try {
            audio.adjustStreamVolume(stream, direction, AudioManager.FLAG_SHOW_UI)
            true
        } catch (e: Exception) {
            Log.w(tag, "adjustVolume failed", e)
            false
        }
    }

    fun volumeUp(): Boolean = adjustVolume(AudioManager.ADJUST_RAISE)
    fun volumeDown(): Boolean = adjustVolume(AudioManager.ADJUST_LOWER)
    fun mute(): Boolean = adjustVolume(AudioManager.ADJUST_MUTE)
    fun unmute(): Boolean = adjustVolume(AudioManager.ADJUST_UNMUTE)

    fun getVolumePercent(stream: Int = AudioManager.STREAM_MUSIC): Int {
        val max = audio.getStreamMaxVolume(stream).coerceAtLeast(1)
        val cur = audio.getStreamVolume(stream)
        return (cur * 100 / max)
    }

    // ─── Wi-Fi ────────────────────────────────────────────────────────

    @Suppress("DEPRECATION")
    fun setWifi(enabled: Boolean): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // From Android 10+ apps cannot toggle Wi-Fi directly.
                // Open panel instead.
                val intent = Intent(Settings.Panel.ACTION_WIFI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } else {
                val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                wm.isWifiEnabled = enabled
                true
            }
        } catch (e: Exception) {
            Log.w(tag, "setWifi failed", e)
            false
        }
    }

    fun openWifiSettings(): Boolean {
        return try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_WIFI)
            } else {
                Intent(Settings.ACTION_WIFI_SETTINGS)
            }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    // ─── Bluetooth ────────────────────────────────────────────────────

    @Suppress("DEPRECATION")
    fun setBluetooth(enabled: Boolean): Boolean {
        return try {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val adapter = bm.adapter ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // BLUETOOTH_CONNECT required; open settings if we can't toggle
                val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } else {
                if (enabled) adapter.enable() else adapter.disable()
                true
            }
        } catch (e: Exception) {
            Log.w(tag, "setBluetooth failed", e)
            false
        }
    }

    fun openBluetoothSettings(): Boolean {
        return try {
            context.startActivity(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    // ─── Brightness ───────────────────────────────────────────────────

    fun setBrightness(percent: Int): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                !Settings.System.canWrite(context)
            ) {
                // Need WRITE_SETTINGS permission
                val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                return false
            }
            val value = (percent.coerceIn(0, 100) / 100f * 255).toInt()
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value
            )
            true
        } catch (e: Exception) {
            Log.w(tag, "setBrightness failed", e)
            false
        }
    }

    // ─── Apps ─────────────────────────────────────────────────────────

    fun openApp(packageName: String): Boolean {
        return try {
            val launch = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return false
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
            true
        } catch (e: Exception) {
            Log.w(tag, "openApp $packageName failed", e)
            false
        }
    }

    /** Fuzzy search installed apps by label. */
    fun findAppPackage(query: String): String? {
        val pm = context.packageManager
        val q = query.lowercase().trim()
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
        // Exact match first
        apps.firstOrNull {
            pm.getApplicationLabel(it).toString().lowercase() == q
        }?.let { return it.packageName }
        // Contains
        return apps.firstOrNull {
            pm.getApplicationLabel(it).toString().lowercase().contains(q)
        }?.packageName
    }

    fun openAppByName(name: String): Boolean {
        val pkg = findAppPackage(name) ?: return false
        return openApp(pkg)
    }

    // ─── Common intents ───────────────────────────────────────────────

    fun openUrl(url: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun openSettings(): Boolean {
        return try {
            context.startActivity(
                Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        } catch (e: Exception) {
            false
        }
    }
}
