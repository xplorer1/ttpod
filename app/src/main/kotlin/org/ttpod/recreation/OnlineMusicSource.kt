package org.ttpod.recreation

import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.net.HttpURLConnection
import java.net.URL

data class OnlineSong(val sourceUrl: String, val title: String, val artist: String, val durationSeconds: Long, val thumbnailUrl: String? = null)
data class OnlineAudio(val url: String, val mimeType: String, val extension: String, val title: String, val artist: String)

/** All methods perform network I/O and must be called off the main thread. */
class OnlineMusicSource {
    init { synchronized(OnlineMusicSource::class.java) { NewPipe.init(AndroidExtractorDownloader()) } }

    fun search(query: String): List<OnlineSong> {
        val handler = ServiceList.YouTube.searchQHFactory.fromQuery(query.trim())
        return SearchInfo.getInfo(ServiceList.YouTube, handler).relatedItems
            .filterIsInstance<StreamInfoItem>()
            .map(::song)
    }

    /** A public search shelf; the extractor does not provide a working personalized feed. */
    fun exploreMusic(): List<OnlineSong> = search("official music video")

    private fun song(item: StreamInfoItem) = OnlineSong(
        item.url, item.name, item.uploaderName.orEmpty(), item.duration,
        item.thumbnails.firstOrNull { it.url.startsWith("https://") }?.url
    )

    fun audio(sourceUrl: String): OnlineAudio {
        require(sourceUrl.startsWith("https://www.youtube.com/watch?") || sourceUrl.startsWith("https://youtu.be/")) { "Unsupported source" }
        val info = StreamInfo.getInfo(ServiceList.YouTube, sourceUrl)
        val selected = info.audioStreams
            .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP &&
                it.format?.mimeType in setOf("audio/mp4", "audio/webm", "audio/ogg", "audio/mpeg") }
            .maxWithOrNull(compareBy<org.schabi.newpipe.extractor.stream.AudioStream> { if (it.format?.mimeType == "audio/mp4") 1 else 0 }
                .thenBy { it.averageBitrate })
            ?: error("No supported direct audio stream is available")
        val url = requireNotNull(selected.url)
        require(URL(url).protocol == "https") { "Audio stream is not HTTPS" }
        val format = requireNotNull(selected.format)
        return OnlineAudio(url, requireNotNull(format.mimeType), requireNotNull(format.suffix),
            info.name.orEmpty(), info.uploaderName.orEmpty())
    }
}

private class AndroidExtractorDownloader : Downloader() {
    override fun execute(request: Request): Response {
        val connection = (URL(request.url()).openConnection() as HttpURLConnection).apply {
            requestMethod = request.httpMethod()
            connectTimeout = 15_000
            readTimeout = 25_000
            instanceFollowRedirects = true
            request.headers().forEach { (name, values) -> values.forEach { addRequestProperty(name, it) } }
            request.dataToSend()?.let { bytes -> doOutput = true; outputStream.use { it.write(bytes) } }
        }
        try {
            val code = connection.responseCode
            val body = (if (code >= 400) connection.errorStream else connection.inputStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            return Response(code, connection.responseMessage.orEmpty(),
                connection.headerFields.filterKeys { it != null }, body, connection.url.toString())
        } finally { connection.disconnect() }
    }
}
