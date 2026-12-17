package org.ttpod.recreation

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnlineMusicProbeTest {
    @Test fun exploreMusicReturnsResultsOnPhone() {
        val results = OnlineMusicSource().exploreMusic()
        assertTrue("Explore music returned no results", results.isNotEmpty())
    }

    @Test fun searchAndResolveAudioOnPhone() {
        val source = OnlineMusicSource()
        val results = source.search("Florence and the Machine Shake It Out")
        assertTrue("Search returned no stream results", results.isNotEmpty())
        val audio = source.audio(results.first().sourceUrl)
        assertTrue(audio.url.startsWith("https://"))
        assertTrue(audio.mimeType.startsWith("audio/"))
    }
}
