package com.lizongying.mytv

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

data class UpdateManifest(
    val version_code: Long = 0,
    val version_name: String? = null,
    val download_url: String? = null,
    val apk_name: String? = null,
    val message: String? = null,
    val source_catalog_url: String? = null,
)

object UpdateManager {
    private const val PREFS = "gqtv_updates"
    private const val MANIFEST_KEY = "manifest"
    private const val UPDATE_CHANNEL = "gqtv_updates"
    private const val UPDATE_NOTIFICATION = 3201
    private const val MAX_BYTES = 128 * 1024
    private val gson = Gson()

    const val MANIFEST_URL = "https://raw.githubusercontent.com/ZhengYitong2333/GQTV/main/update.json"
    private const val FALLBACK_APK_URL = "https://github.com/ZhengYitong2333/GQTV/releases/latest/download/GQTV.apk"

    fun scheduleChecks(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "gqtv-update-and-source-check",
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }

    suspend fun fetchManifest(context: Context? = null): UpdateManifest? = withContext(Dispatchers.IO) {
        val manifest = runCatching {
            val connection = (URL(MANIFEST_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
            }
            try {
                if (connection.responseCode !in 200..299) return@runCatching null
                val text = connection.inputStream.bufferedReader().use { reader ->
                    val builder = StringBuilder()
                    val buffer = CharArray(4096)
                    var total = 0
                    while (true) {
                        val count = reader.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_BYTES) error("update manifest too large")
                        builder.append(buffer, 0, count)
                    }
                    builder.toString()
                }
                gson.fromJson(text, UpdateManifest::class.java)
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
        if (manifest != null && context != null) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(MANIFEST_KEY, gson.toJson(manifest))
                .apply()
        }
        manifest
    }

    fun cachedManifest(context: Context): UpdateManifest? = context
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .getString(MANIFEST_KEY, null)
        ?.let { runCatching { gson.fromJson(it, UpdateManifest::class.java) }.getOrNull() }

    fun notifyAvailable(context: Context, manifest: UpdateManifest) {
        if (manifest.version_code <= context.appVersionCode) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(
                UPDATE_CHANNEL, "GQTV 更新", NotificationManager.IMPORTANCE_DEFAULT
            ))
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pending = PendingIntent.getActivity(
            context, UPDATE_NOTIFICATION, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0
        )
        val title = "GQTV 有新版本 ${manifest.version_name ?: manifest.version_code}"
        val message = manifest.message?.takeIf { it.isNotBlank() } ?: "打开设置检查更新"
        manager.notify(UPDATE_NOTIFICATION, NotificationCompat.Builder(context, UPDATE_CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle(title)
            .setContentText(message)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build())
    }

    fun startDownload(context: Context, version: String) {
        val manifest = cachedManifest(context)
        val apkName = manifest?.apk_name?.takeIf { it.isNotBlank() } ?: "GQTV-$version.apk"
        val downloadUrl = manifest?.download_url?.takeIf { it.startsWith("http") } ?: FALLBACK_APK_URL
        val download = OneTimeWorkRequestBuilder<UpdateWorker>().setInputData(workDataOf(
            "VERSION_NAME" to version,
            "APK_FILENAME" to apkName,
            "DOWNLOAD_URL" to downloadUrl,
        )).build()
        WorkManager.getInstance(context).enqueue(download)
    }
}
