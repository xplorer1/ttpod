package org.ttpod.recreation

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.BitmapFactory
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.ttpod.recreation.playback.PlaybackService
import java.net.URL

class OnlineMusicActivity : AppCompatActivity() {
    companion object { const val EXTRA_SHOW_RECOMMEND = "org.ttpod.recreation.SHOW_RECOMMEND" }
    private val source = OnlineMusicSource()
    private var searchJob: Job? = null
    private lateinit var status: TextView
    private lateinit var results: LinearLayout
    private lateinit var miniTitle: TextView
    private lateinit var miniPlay: ImageButton
    private var controller: MediaController? = null
    private val blue = 0xff1d9cfa.toInt()
    private val ink = 0xff454c50.toInt()
    private var pendingDownload: OnlineSong? = null
    private val recommendationHome get() = intent.getBooleanExtra(EXTRA_SHOW_RECOMMEND, false)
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
        header.addView(icon(R.drawable.ic_classic_back, "Back", Color.WHITE) { finish() }, LinearLayout.LayoutParams(dp(48), dp(48)))
        header.addView(label(if (recommendationHome) "Recommend" else "Online music", 20f, Color.WHITE), LinearLayout.LayoutParams(0, -1, 1f))
        root.addView(header, LinearLayout.LayoutParams(-1, dp(48)))

        val searchBar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(18), dp(8), dp(12), dp(8)) }
        val input = EditText(this).apply {
            hint = "Search songs and artists"; textSize = 17f; setSingleLine(); imeOptions = EditorInfo.IME_ACTION_SEARCH
            contentDescription = "Search online songs and artists"
        }
        searchBar.addView(input, LinearLayout.LayoutParams(0, dp(48), 1f))
        searchBar.addView(icon(R.drawable.ic_classic_search, "Search online music", blue) { runSearch(input.text.toString()) }, LinearLayout.LayoutParams(dp(48), dp(48)))
        root.addView(searchBar)
        if (recommendationHome) {
            val shortcuts = LinearLayout(this).apply { setPadding(dp(12), dp(4), dp(12), dp(12)) }
            listOf("Afrobeats", "Pop", "Indie", "Jazz").forEach { term ->
                val chip = label(term, 14f, blue).apply {
                    gravity = Gravity.CENTER; setPadding(dp(16), 0, dp(16), 0)
                    background = GradientDrawable().apply {
                        cornerRadius = dp(22).toFloat()
                        setColor(0xffeff8ff.toInt())
                        setStroke(dp(1), 0xffc9e9ff.toInt())
                    }
                    setOnClickListener { input.setText(term); runSearch(term) }
                }
                shortcuts.addView(chip, LinearLayout.LayoutParams(-2, dp(38)).apply { setMargins(dp(5), 0, dp(5), 0) })
            }
            root.addView(HorizontalScrollView(this).apply {
                isHorizontalScrollBarEnabled = false
                addView(shortcuts)
            })
        }
        root.addView(divider())
        status = label(if (recommendationHome) "Loading music to explore…" else "Search for a song to play or download.", 13f, 0xff888888.toInt()).apply {
            setPadding(dp(18), dp(12), dp(18), dp(12)); minHeight = dp(44)
        }
        root.addView(status)
        results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(results) }, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(divider())
        val mini = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setBackgroundColor(0xffeff8ff.toInt()) }
        miniTitle = label("Choose a song", 16f, 0xff315876.toInt()).apply {
            setPadding(dp(18), 0, 0, 0); maxLines = 1; ellipsize = TextUtils.TruncateAt.END
        }
        mini.addView(miniTitle, LinearLayout.LayoutParams(0, dp(64), 1f))
        miniTitle.setOnClickListener { if (controller?.currentMediaItem != null) openPlayer() }
        miniPlay = icon(R.drawable.ic_classic_play, "Play", blue) {
            controller?.let { if (it.isPlaying) it.pause() else it.play() }
            updateMini()
        }
        mini.addView(miniPlay, LinearLayout.LayoutParams(dp(60), dp(64)))
        root.addView(mini, LinearLayout.LayoutParams(-1, dp(64)))
        setContentView(root)
        input.setOnEditorActionListener { _, _, _ -> runSearch(input.text.toString()); true }
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        future.addListener({ runCatching { future.get() }.onSuccess { controller = it; updateMini() } }, mainExecutor)
        if (recommendationHome) loadHomeFeed()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun label(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color); gravity = Gravity.CENTER_VERTICAL
    }
    private fun divider() = View(this).apply { setBackgroundColor(0xffeeeeee.toInt()); layoutParams = LinearLayout.LayoutParams(-1, dp(1)) }
    private fun icon(resource: Int, description: String, tint: Int, action: () -> Unit) = ImageButton(this).apply {
        setImageResource(resource); setColorFilter(tint); setBackgroundResource(android.R.drawable.list_selector_background)
        setPadding(dp(15), dp(15), dp(15), dp(15)); contentDescription = description; setOnClickListener { action() }
    }
    private fun updateMini() {
        val player = controller ?: return
        miniTitle.text = player.mediaMetadata.title ?: "Choose a song"
        miniPlay.setImageResource(if (player.isPlaying) R.drawable.ic_classic_pause else R.drawable.ic_classic_play)
        miniPlay.contentDescription = if (player.isPlaying) "Pause" else "Play"
    }
    private fun openPlayer() {
        startActivity(Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_ONLINE_PLAYER, true))
    }

    private fun runSearch(query: String) {
        searchJob?.cancel(); results.removeAllViews()
        if (query.isBlank()) { status.text = "Enter a search term."; return }
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(results.windowToken, 0)
        status.text = "Searching…"
        searchJob = lifecycleScope.launch {
            val found = runCatching { withContext(Dispatchers.IO) { source.search(query) } }
            found.onSuccess { songs ->
                status.text = if (songs.isEmpty()) "No results. Try another search." else "${songs.size} results from YouTube"
                songs.forEach(::addResult)
            }.onFailure { if (it !is CancellationException) status.text = "Search failed: ${it.message ?: "network error"}. Tap Search to retry." }
        }
    }

    private fun loadHomeFeed() {
        searchJob?.cancel()
        results.removeAllViews()
        status.text = "Loading music to explore…"
        searchJob = lifecycleScope.launch {
            val found = runCatching { withContext(Dispatchers.IO) { source.exploreMusic() } }
            found.onSuccess { songs ->
                results.removeAllViews()
                if (songs.isEmpty()) {
                    status.text = "No music results are available right now."
                    showRetry()
                } else {
                    status.text = "YouTube search results · not personalized"
                    val heading = LinearLayout(this@OnlineMusicActivity).apply {
                        gravity = Gravity.CENTER_VERTICAL; setPadding(dp(18), dp(4), dp(8), dp(4))
                    }
                    heading.addView(label("Music to explore", 20f, ink), LinearLayout.LayoutParams(0, dp(52), 1f))
                    heading.addView(icon(R.drawable.ic_classic_repeat, "Refresh music results", blue) { loadHomeFeed() },
                        LinearLayout.LayoutParams(dp(48), dp(48)))
                    results.addView(heading)
                    songs.take(30).forEach(::addResult)
                }
            }.onFailure {
                if (it !is CancellationException) {
                    status.text = "Music results could not load. Check your connection and try again."
                    showRetry()
                }
            }
        }
    }

    private fun showRetry() {
        results.addView(label("Retry", 16f, blue).apply {
            gravity = Gravity.CENTER; minHeight = dp(56)
            setOnClickListener { loadHomeFeed() }
        })
    }

    private fun addResult(song: OnlineSong) {
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(18), 0, dp(8), 0) }
        val artwork = ImageView(this).apply {
            setImageResource(R.drawable.classic_disc)
            scaleType = ImageView.ScaleType.CENTER_CROP
            contentDescription = null
        }
        row.addView(artwork, LinearLayout.LayoutParams(dp(52), dp(52)).apply { rightMargin = dp(12) })
        song.thumbnailUrl?.takeIf { it.startsWith("https://") }?.let { url ->
            lifecycleScope.launch {
                val bitmap = withContext(Dispatchers.IO) {
                    runCatching {
                        val connection = URL(url).openConnection().apply { connectTimeout = 5_000; readTimeout = 5_000 }
                        connection.getInputStream().use { stream ->
                            val bytes = ByteArray(512 * 1024)
                            var size = 0
                            while (size < bytes.size) {
                                val read = stream.read(bytes, size, bytes.size - size)
                                if (read <= 0) break
                                size += read
                            }
                            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeByteArray(bytes, 0, size, bounds)
                            if (bounds.outWidth <= 0 || bounds.outHeight <= 0 ||
                                bounds.outWidth.toLong() * bounds.outHeight > 24_000_000) null
                            else BitmapFactory.decodeByteArray(bytes, 0, size, BitmapFactory.Options().apply {
                                inSampleSize = (maxOf(bounds.outWidth, bounds.outHeight) / 128).coerceAtLeast(1)
                            })
                        }
                    }.getOrNull()
                }
                if (bitmap != null && artwork.isAttachedToWindow) artwork.setImageBitmap(bitmap)
            }
        }
        val words = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL }
        words.addView(label(song.title, 16f, ink).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END })
        words.addView(label("${song.artist} · ${song.durationSeconds / 60}:${(song.durationSeconds % 60).toString().padStart(2, '0')}", 12f, 0xff888888.toInt()).apply {
            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
        })
        row.addView(words, LinearLayout.LayoutParams(0, -1, 1f))
        row.setBackgroundResource(android.R.drawable.list_selector_background)
        row.isFocusable = true; row.contentDescription = "Play ${song.title} by ${song.artist}"
        row.setOnClickListener { play(song) }
        val more = icon(R.drawable.ic_classic_down, "Options for ${song.title}", 0xffaaaaaa.toInt()) { }
        more.setOnClickListener {
            PopupMenu(this, more).apply {
                menu.add("Play").setOnMenuItemClickListener { play(song); true }
                menu.add("Download").setOnMenuItemClickListener { download(song); true }
                show()
            }
        }
        row.addView(more, LinearLayout.LayoutParams(dp(48), dp(48)))
        results.addView(row, LinearLayout.LayoutParams(-1, dp(64)))
        results.addView(divider())
    }

    private fun play(song: OnlineSong) {
        status.text = "Preparing ${song.title}…"
        lifecycleScope.launch {
            val resolved = runCatching { withContext(Dispatchers.IO) { source.audio(song.sourceUrl) } }
            resolved.onSuccess { audio ->
                val player = controller
                if (player == null) { status.text = "Player is connecting. Tap the song again."; return@onSuccess }
                val item = MediaItem.Builder().setUri(audio.url).setMediaId("online:${song.sourceUrl}")
                    .setMediaMetadata(MediaMetadata.Builder().setTitle(song.title).setArtist(song.artist)
                        .setExtras(Bundle().apply { putString("sourceUrl", song.sourceUrl) }).build()).build()
                player.setMediaItem(item); player.prepare(); player.play()
                status.text = "Playing ${song.title}"
                updateMini()
                openPlayer()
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
        ContextCompat.startForegroundService(this, intent)
        status.text = "Download started. Check the notification for progress."
    }

    override fun onStart() {
        super.onStart()
        if (::miniTitle.isInitialized) updateMini()
        ContextCompat.registerReceiver(this, downloadStatus, IntentFilter(OnlineDownloadService.STATUS_ACTION), ContextCompat.RECEIVER_NOT_EXPORTED)
        getSharedPreferences("online-download", MODE_PRIVATE).getString("status", null)?.let { if (::status.isInitialized) status.text = it }
    }

    override fun onStop() { unregisterReceiver(downloadStatus); super.onStop() }
    override fun onDestroy() { searchJob?.cancel(); controller?.release(); super.onDestroy() }
}
