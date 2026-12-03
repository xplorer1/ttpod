package org.ttpod.recreation.domain

data class QueueTrack(val entryId: String, val uri: String, val title: String, val artist: String)
data class QueueSnapshot(
    val tracks: List<QueueTrack> = emptyList(), val index: Int = 0, val positionMs: Long = 0,
    val repeatMode: Int = 0, val shuffle: Boolean = false, val shuffleSeed: Long = 42L,
    val shuffleOrder: List<Int> = emptyList()
)
interface QueueStore {
    suspend fun load(): QueueSnapshot?
    suspend fun save(snapshot: QueueSnapshot)
}

object QueueRules {
    fun localOnly(snapshot: QueueSnapshot): QueueSnapshot {
        val kept = snapshot.tracks.withIndex().filter { it.value.uri.startsWith("content://") }
        if (kept.isEmpty()) return snapshot.copy(tracks = emptyList(), index = 0, positionMs = 0, shuffleOrder = emptyList())
        val indexMap = kept.mapIndexed { newIndex, indexed -> indexed.index to newIndex }.toMap()
        val chosen = indexMap[snapshot.index] ?: kept.firstOrNull { it.index > snapshot.index }?.let { indexMap[it.index] } ?: kept.lastIndex
        val order = snapshot.shuffleOrder.mapNotNull(indexMap::get).takeIf { it.sorted() == kept.indices.toList() } ?: kept.indices.toList()
        return snapshot.copy(tracks = kept.map { it.value }, index = chosen,
            positionMs = if (snapshot.index in indexMap) snapshot.positionMs else 0, shuffleOrder = order)
    }
    fun previous(index: Int, positionMs: Long): Pair<Int, Long> =
        (if (positionMs > 3000) index else (index - 1).coerceAtLeast(0)) to 0L
    fun seek(positionMs: Long, durationMs: Long): Long = positionMs.coerceIn(0, durationMs.coerceAtLeast(0))
}
