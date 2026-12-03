package org.ttpod.recreation

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import java.net.HttpURLConnection
import java.net.URL

class OnlineDownloadService : Service() {
    companion object { const val STATUS_ACTION = "org.ttpod.recreation.ONLINE_DOWNLOAD_STATUS" }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var download: Job? = null
    private val notificationId = 7301
    private val channelId = "online-download"

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(channelId, "Music downloads", NotificationManager.IMPORTANCE_LOW))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "cancel") { download?.cancel(); return START_NOT_STICKY }
        val sourceUrl = intent?.getStringExtra("sourceUrl") ?: return START_NOT_STICKY
        if (download?.isActive == true) return START_NOT_STICKY
        val title = intent.getStringExtra("title").orEmpty()
        val artist = intent.getStringExtra("artist").orEmpty()
        startForeground(notificationId, notification("Preparing $title", true))
        report("Preparing $title")
        download = scope.launch {
            var entry: Uri? = null
            var copied = 0L
            try {
                val audio = OnlineMusicSource().audio(sourceUrl)
                Log.i("BoomtrackDownload", "Resolved audio format=${audio.mimeType} host=${URL(audio.url).host}")
                val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                val safeName = title.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_").take(100).ifBlank { "Online audio" }
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, "$safeName.${audio.extension}")
                    put(MediaStore.Audio.Media.MIME_TYPE, audio.mimeType)
                    put(MediaStore.Audio.Media.TITLE, title)
                    put(MediaStore.Audio.Media.ARTIST, artist)
                    if (Build.VERSION.SDK_INT >= 29) {
                        put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/boomtrack")
                        put(MediaStore.Audio.Media.IS_PENDING, 1)
                    }
                }
                entry = contentResolver.insert(collection, values) ?: error("Cannot create music file")
                getSharedPreferences("online-download", MODE_PRIVATE).edit().putString("pendingUri", entry.toString()).apply()
                Log.i("BoomtrackDownload", "Created pending MediaStore entry=$entry")
                val host = URL(audio.url).host.lowercase()
                require(host == "googlevideo.com" || host.endsWith(".googlevideo.com")) { "Unexpected audio host" }
                val connection = (URL(audio.url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000; readTimeout = 30_000; instanceFollowRedirects = true
                }
                try {
                    check(connection.responseCode in 200..299) { "Audio server returned ${connection.responseCode}" }
                    val total = connection.contentLengthLong
                    contentResolver.openOutputStream(entry!!, "w")!!.use { output ->
                        connection.inputStream.use { input ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                                output.write(buffer, 0, count); copied += count
                                if (copied % (1024 * 1024) < buffer.size)
                                    getSystemService(NotificationManager::class.java).notify(notificationId,
                                        notification(if (total > 0) "Downloading $title: ${copied * 100 / total}%" else "Downloading $title", true))
                            }
                        }
                    }
                    check(copied > 0) { "Empty audio file" }
                } finally { connection.disconnect() }
                if (Build.VERSION.SDK_INT >= 29) contentResolver.update(entry!!, ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }, null, null)
                entry = null
                getSharedPreferences("online-download", MODE_PRIVATE).edit().remove("pendingUri").apply()
                runCatching { (application as PlayerApplication).library.scan() }
                Log.i("BoomtrackDownload", "Completed download bytes=$copied")
                report("Downloaded $title. Find it in local music.")
                getSystemService(NotificationManager::class.java).notify(notificationId, notification("Downloaded $title", false))
            } catch (error: Exception) {
                Log.e("BoomtrackDownload", "Download failed", error)
                report("Download failed: ${error.message ?: "try again"}")
                entry?.let { contentResolver.delete(it, null, null) }
                getSharedPreferences("online-download", MODE_PRIVATE).edit().remove("pendingUri").apply()
                getSystemService(NotificationManager::class.java).notify(notificationId,
                    notification("Download failed: ${error.message ?: "try again"}", false))
            } finally { stopForeground(STOP_FOREGROUND_DETACH); stopSelf(startId) }
        }
        return START_NOT_STICKY
    }

    private fun report(message: String) {
        getSharedPreferences("online-download", MODE_PRIVATE).edit().putString("status", message).apply()
        sendBroadcast(Intent(STATUS_ACTION).setPackage(packageName).putExtra("status", message))
    }

    private fun notification(text: String, cancellable: Boolean): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, channelId) else Notification.Builder(this)
        builder.setSmallIcon(R.drawable.ic_classic_download).setContentTitle("boomtrack")
            .setContentText(text).setOngoing(cancellable)
        if (cancellable) {
            val cancel = PendingIntent.getService(this, 1, Intent(this, OnlineDownloadService::class.java).setAction("cancel"),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Cancel", cancel)
        }
        return builder.build()
    }

    override fun onDestroy() { download?.cancel(); scope.cancel(); super.onDestroy() }
}
