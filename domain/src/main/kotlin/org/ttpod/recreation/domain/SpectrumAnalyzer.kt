package org.ttpod.recreation.domain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Ten frequency bins from a bounded player-owned PCM snapshot; no microphone input. */
object SpectrumAnalyzer {
    val frequencies = intArrayOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
    @Volatile private var cachedWindow = FloatArray(0)

    fun levels(samples: FloatArray, sampleRate: Int): FloatArray {
        if (sampleRate <= 0 || samples.size < 128) return FloatArray(frequencies.size)
        val n = samples.size
        val window = cachedWindow.takeIf { it.size == n } ?: FloatArray(n) { index ->
            (0.5 - 0.5 * cos(2.0 * PI * index / (n - 1))).toFloat()
        }.also { cachedWindow = it }
        return FloatArray(frequencies.size) { band ->
            if (frequencies[band] >= sampleRate / 2) 0f else {
                val bin = (frequencies[band].toDouble() * n / sampleRate).roundToInt().coerceAtLeast(1)
                val coefficient = 2.0 * cos(2.0 * PI * bin / n)
                var previous = 0.0
                var older = 0.0
                for (index in samples.indices) {
                    val next = samples[index] * window[index] + coefficient * previous - older
                    older = previous; previous = next
                }
                val power = (previous * previous + older * older - coefficient * previous * older).coerceAtLeast(0.0)
                (sqrt(power) * 4.0 / n).toFloat().coerceIn(0f, 1f)
            }
        }
    }
}
