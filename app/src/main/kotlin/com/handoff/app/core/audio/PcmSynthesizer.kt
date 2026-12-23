package com.handoff.app.core.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh

enum class SoundEffect {
    CLICK,
    TICK,
    TICK_SHARP,
    CHIME,
    THUD,
    BUZZER,
}

/**
 * Pure Kotlin 16-bit mono PCM synthesizer used as an instant zero-asset fallback
 * whenever SoundPool clips are still preloading or unavailable.
 */
object PcmSynthesizer {
    const val SAMPLE_RATE = 44_100
    private const val TWO_PI = 2.0 * PI

    fun synthesize(effect: SoundEffect): ShortArray = when (effect) {
        SoundEffect.CLICK -> synthesizeClick()
        SoundEffect.TICK -> synthesizeTick()
        SoundEffect.TICK_SHARP -> synthesizeSharpTick()
        SoundEffect.CHIME -> synthesizeChime()
        SoundEffect.THUD -> synthesizeThud()
        SoundEffect.BUZZER -> synthesizeBuzzer()
    }

    private fun synthesizeClick(): ShortArray {
        val count = (SAMPLE_RATE * 0.028).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 165.0)
            val freq = 650.0 + 1450.0 * exp(-t * 280.0)
            val value = (sin(TWO_PI * freq * t) * 0.72 +
                sin(TWO_PI * 2600.0 * t) * 0.28 * exp(-t * 400.0)) * env
            clampPcm(value * 27_000.0)
        }
    }

    private fun synthesizeTick(): ShortArray {
        val count = (SAMPLE_RATE * 0.024).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = min(1.0, t / 0.0015) * exp(-t * 190.0)
            clampPcm(sin(TWO_PI * 1120.0 * t) * env * 18_500.0)
        }
    }

    private fun synthesizeSharpTick(): ShortArray {
        val count = (SAMPLE_RATE * 0.036).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = min(1.0, t / 0.001) * exp(-t * 120.0)
            val value = (0.7 * sin(TWO_PI * 1760.0 * t) + 0.3 * sin(TWO_PI * 3520.0 * t)) * env
            clampPcm(value * 25_000.0)
        }
    }

    private fun synthesizeChime(): ShortArray {
        val count = (SAMPLE_RATE * 0.23).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val v1 = if (t < 0.16) {
                val env = min(1.0, t / 0.004) * exp(-t * 22.0)
                (0.8 * sin(TWO_PI * 659.25 * t) + 0.2 * sin(TWO_PI * 1318.5 * t)) * env
            } else {
                0.0
            }
            val v2 = if (t >= 0.065) {
                val t2 = t - 0.065
                val env = min(1.0, t2 / 0.004) * exp(-t2 * 18.0)
                (0.8 * sin(TWO_PI * 987.77 * t2) + 0.2 * sin(TWO_PI * 1975.53 * t2)) * env
            } else {
                0.0
            }
            clampPcm((v1 * 0.55 + v2 * 0.65) * 24_000.0)
        }
    }

    private fun synthesizeThud(): ShortArray {
        val count = (SAMPLE_RATE * 0.10).toInt()
        var phase = 0.0
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val freq = 92.0 + 145.0 * exp(-t * 42.0)
            phase += TWO_PI * freq / SAMPLE_RATE
            val env = min(1.0, t / 0.003) * exp(-t * 34.0)
            clampPcm(sin(phase) * env * 25_000.0)
        }
    }

    private fun synthesizeBuzzer(): ShortArray {
        val count = (SAMPLE_RATE * 0.42).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val attack = min(1.0, t / 0.005)
            val release = if (t > 0.34) ((0.42 - t) / 0.08).coerceAtLeast(0.0) else 1.0
            val env = attack * release * exp(-t * 2.8)
            val w1 = sin(TWO_PI * 155.56 * t) +
                0.45 * sin(TWO_PI * 311.12 * t) +
                0.2 * sin(TWO_PI * 466.68 * t)
            val w2 = sin(TWO_PI * 220.0 * t) + 0.35 * sin(TWO_PI * 440.0 * t)
            clampPcm(tanh((w1 * 0.55 + w2 * 0.35) * 1.15) * env * 26_000.0)
        }
    }

    private fun clampPcm(value: Double): Short =
        value.toInt().coerceIn(Short.MIN_VALUE.toInt() + 1, Short.MAX_VALUE.toInt()).toShort()
}
