package org.ttpod.recreation.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class QueueRulesTest {
    @Test fun removesRemoteItemsAndRemapsCurrentAndShuffle() {
        val snapshot = QueueSnapshot(
            tracks = listOf(
                QueueTrack("a", "content://music/a", "A", ""),
                QueueTrack("remote", "https://r.googlevideo.com/x", "R", ""),
                QueueTrack("b", "content://music/b", "B", "")
            ), index = 1, positionMs = 42_000, shuffle = true, shuffleOrder = listOf(2, 1, 0)
        )
        val restored = QueueRules.localOnly(snapshot)
        assertEquals(listOf("a", "b"), restored.tracks.map { it.entryId })
        assertEquals(1, restored.index)
        assertEquals(0, restored.positionMs)
        assertEquals(listOf(1, 0), restored.shuffleOrder)
    }
}
