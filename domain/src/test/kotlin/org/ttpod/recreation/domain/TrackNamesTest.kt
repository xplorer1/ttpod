package org.ttpod.recreation.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackNamesTest {
    @Test fun infersArtistAndCleansVideoFilename() {
        assertEquals(TrackNames.Name("positions", "Ariana Grande"),
            TrackNames.resolve("Ariana_Grande_-_positions_(official_video)(256k)", "<unknown>",
                "Ariana_Grande_-_positions_(official_video)(256k).mp3"))
    }

    @Test fun doesNotInventAnArtistForWhatsAppAudio() {
        assertEquals(TrackNames.Name("AUD-20220914-WA0029", "Unknown artist"),
            TrackNames.resolve(null, null, "AUD-20220914-WA0029.mp3"))
    }

    @Test fun keepsRealTags() {
        assertEquals(TrackNames.Name("Shake It Out", "Florence + The Machine"),
            TrackNames.resolve("Shake It Out", "Florence + The Machine", "12 Shake It Out.mp3"))
    }

    @Test fun ignoresTrackNumberBeforeArtistAndTitle() {
        assertEquals(TrackNames.Name("Dog Days Are Over", "Florence + The Machine"),
            TrackNames.resolve(null, "Unknown artist", "01 - Florence + The Machine - Dog Days Are Over.mp3"))
    }
}
