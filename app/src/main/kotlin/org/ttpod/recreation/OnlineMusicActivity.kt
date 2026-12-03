package org.ttpod.recreation

import android.content.ComponentName
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.Manifest
import android.os.Build
import android.provider.MediaStore
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.ttpod.recreation.playback.PlaybackService

class OnlineMusicActivity : AppCompatActivity() {
    private val source = OnlineMusicSource()
    private var searchJob: Job? = null
    private lateinit var status: TextView
    private lateinit var results: LinearLayout
    private var controller: MediaController? = null
    private val blue = 0xff1d9cfa.toInt()
    private var pendingDownload: OnlineSong? = null
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        pendingDownload?.let(::startDownload); pendingDownload = null
    }
    private val downloadStatus = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) { status.text = intent?.getStringExtra("status").orEmpty() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE) }
        val header = LinearLayout(this).apply { setBackgroundColor(blue); gravity = Gravity.CENTER_VERTICAL }
        header.addView(Button(this).apply { text = "‹"; setOnClickListener { finish() } })
        header.addView(TextView(this).apply { text = "Online music"; textSize = 22f; setTextColor(Color.WHITE) })
        root.addView(header)
        val input = EditText(this).apply { hint = "Search YouTube"; setSingleLine(); imeOptions = EditorInfo.IME_ACTION_SEARCH }
        root.addView(input)
        val search = Button(this).apply { text = "Search" }
        root.addView(search)
        status = TextView(this).apply { text = "Search for a song to play or download."; setPadding(20, 20, 20, 20) }
        root.addView(status)
        results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(results) }, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        search.setOnClickListener { runSearch(input.text.toString()) }
        input.setOnEditorActionListener { _, _, _ -> runSearch(input.text.toString()); true }
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        future.addListener({ runCatching { future.get() }.onSuccess { controller = it } }, mainExecutor)
    }

    private fun runSearch(query: String) {
        searchJob?.cancel(); results.removeAllViews()
        if (query.isBlank()) { status.text = "Enter a search term."; return }
        status.text = "Searching…"
        searchJob = lifecycleScope.launch {
            val found = runCatching { withContext(Dispatchers.IO) { source.search(query) } }
            found.onSuccess { songs ->
                status.text = if (songs.isEmpty()) "No results. Try another search." else "${songs.size} results from YouTube"
                songs.forEach(::addResult)
            }.onFailure { if (it !is CancellationException) status.text = "Search failed: ${it.message ?: "network error"}. Tap Search to retry." }
        }
    }

    private fun addResult(song: OnlineSong) {
        val row = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 14, 20, 14) }
        row.addView(TextView(this).apply { text = song.title; textSize = 17f })
        row.addView(TextView(this).apply { text = "${song.artist} · ${song.durationSeconds / 60}:${(song.durationSeconds % 60).toString().padStart(2, '0')}"; textSize = 13f })
        val actions = LinearLayout(this)
        actions.addView(Button(this).apply { text = "Play"; setOnClickListener { play(song) } })
        actions.addView(Button(this).apply { text = "Download"; setOnClickListener { download(song) } })
        row.addView(actions)
        results.addView(row)
    }

    private fun play(song: OnlineSong) {
        status.text = "Preparing ${song.title}…"
        lifecycleScope.launch {
            val resolved = runCatching { withContext(Dispatchers.IO) { source.audio(song.sourceUrl) } }
            resolved.onSuccess { audio ->
                val player = controller
                if (player == null) { status.text = "Player is connecting. Tap Play again."; return@onSuccess }
                val item = MediaItem.Builder().setUri(audio.url).setMediaId("online:${song.sourceUrl}")
                    .setMediaMetadata(MediaMetadata.Builder().setTitle(song.title).setArtist(song.artist)
                        .setExtras(Bundle().apply { putString("sourceUrl", song.sourceUrl) }).build()).build()
                player.setMediaItem(item); player.prepare(); player.play()
                status.text = "Playing ${song.title}"
            }.onFailure { status.text = "Cannot play: ${it.message ?: "source unavailable"}" }
        }
    }

    private fun download(song: OnlineSong) {
        val existing = runCatching { contentResolver.query(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Audio.Media._ID), "${MediaStore.Audio.Media.TITLE} = ?",
            arrayOf(song.title), null)?.use { it.moveToFirst() } ?: false }.getOrDefault(false)
        if (existing) {
            AlertDialog.Builder(this).setTitle("Song already on this device")
                .setMessage("Download another copy of ${song.title}?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Download again") { _, _ -> requestDownload(song) }.show()
        } else requestDownload(song)
    }

    private fun requestDownload(song: OnlineSong) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            pendingDownload = song; notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS); return
        }
        startDownload(song)
    }

    private fun startDownload(song: OnlineSong) {
        val intent = Intent(this, OnlineDownloadService::class.java).apply {
            putExtra("sourceUrl", song.sourceUrl); putExtra("title", song.title); putExtra("artist", song.artist)
        }
        androidx.core.content.ContextCompat.startForegroundService(this, intent)
        status.text = "Download started. Check the notification for progress."
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(this, downloadStatus, IntentFilter(OnlineDownloadService.STATUS_ACTION), ContextCompat.RECEIVER_NOT_EXPORTED)
        getSharedPreferences("online-download", MODE_PRIVATE).getString("status", null)?.let { if (::status.isInitialized) status.text = it }
    }

    override fun onStop() { unregisterReceiver(downloadStatus); super.onStop() }

    override fun onDestroy() {
        searchJob?.cancel(); controller?.release(); super.onDestroy()
    }
}
