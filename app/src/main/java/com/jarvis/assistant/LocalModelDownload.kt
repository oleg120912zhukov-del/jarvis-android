package com.jarvis.assistant

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import java.io.File

internal object LocalModelDownload {
    const val FILE_NAME = "qwen2.5-0.5b-instruct-q4_k_m.gguf"
    const val MODEL_URL = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/df5bf01389a39c743ab467d734bf501681e041c5/qwen2.5-0.5b-instruct-q4_k_m.gguf"
    const val MIN_MODEL_BYTES = 450_000_000L

    private const val PREFS = "jarvis_local_model_download"
    private const val DOWNLOAD_ID_KEY = "download_id"

    fun modelFile(context: Context): File =
        File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir, FILE_NAME)

    fun isReady(context: Context): Boolean {
        val file = modelFile(context)
        return file.isFile && file.length() >= MIN_MODEL_BYTES
    }

    fun isDownloading(context: Context): Boolean {
        val id = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong(DOWNLOAD_ID_KEY, -1L)
        if (id < 0L) return false

        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val cursor = manager.query(DownloadManager.Query().setFilterById(id)) ?: return false
        cursor.use {
            if (!it.moveToFirst()) return false
            return when (it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))) {
                DownloadManager.STATUS_PENDING,
                DownloadManager.STATUS_RUNNING,
                DownloadManager.STATUS_PAUSED -> true
                else -> false
            }
        }
    }

    fun start(context: Context): Long {
        check(!isReady(context)) { "Локальная модель уже загружена." }
        if (isDownloading(context)) {
            return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getLong(DOWNLOAD_ID_KEY, -1L)
        }

        val request = DownloadManager.Request(Uri.parse(MODEL_URL))
            .setTitle("JARVIS — локальная модель Qwen 0.5B")
            .setDescription("Загрузка модели около 491 МБ. Не удаляй приложение до завершения загрузки.")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, FILE_NAME)
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val id = manager.enqueue(request)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(DOWNLOAD_ID_KEY, id)
            .apply()
        return id
    }
}
