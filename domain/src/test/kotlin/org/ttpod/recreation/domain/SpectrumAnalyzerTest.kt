package org.ttpod.recreation.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class SpectrumAnalyzerTest {
    @Test fun silenceIsZeroAndOneKilohertzLightsTheExpectedBand() {
        val silence = SpectrumAnalyzer.levels(FloatArray(2048), 48_000)
        assertTrue(silence.all { it == 0f })
        val tone = FloatArray(2048) { (sin(2.0 * PI * 1000.0 * it / 48_000.0) * .5).toFloat() }
        val levels = SpectrumAnalyzer.levels(tone, 48_000)
        assertEquals(5, levels.indices.maxBy { levels[it] })
        assertTrue(levels[5] > .3f)
    }
}
