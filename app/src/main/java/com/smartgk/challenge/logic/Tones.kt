package com.smartgk.challenge.logic

import kotlin.math.PI
import kotlin.math.sin

/**
 * Sound effects made from maths, as 16-bit mono samples. No sound files are needed.
 * The audio layer plays these samples; this file has no Android code so it can be unit tested.
 */
object Tones {
    const val RATE = 22050

    /** Rising three-note chime for a correct answer. */
    fun win(): ShortArray = notes(listOf(523.25 to 110, 659.25 to 110, 783.99 to 260))

    /** Falling two-note buzz for a wrong answer. Clearly different from [win]. */
    fun lose(): ShortArray = notes(listOf(330.0 to 180, 220.0 to 380))

    /** Short click for a button tap. */
    fun tap(): ShortArray = notes(listOf(1040.0 to 40))

    /** Length of the sound in milliseconds. */
    fun durationMillis(samples: ShortArray): Long = samples.size * 1000L / RATE

    fun notes(parts: List<Pair<Double, Int>>): ShortArray {
        val total = parts.sumOf { it.second } * RATE / 1000
        val out = ShortArray(total)
        var pos = 0
        for ((freq, ms) in parts) {
            val n = ms * RATE / 1000
            for (i in 0 until n) {
                if (pos >= total) break
                val t = i.toDouble() / RATE
                val v = sin(2 * PI * freq * t) * envelope(i, n) * 0.6
                out[pos++] = (v * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return out
    }

    /** Fades in for 5 ms and out for 20 ms so the notes do not click. */
    private fun envelope(i: Int, n: Int): Double {
        val attack = RATE / 200
        val release = RATE / 50
        return when {
            i < attack -> i.toDouble() / attack
            i > n - release -> ((n - i).toDouble() / release).coerceAtLeast(0.0)
            else -> 1.0
        }
    }
}
