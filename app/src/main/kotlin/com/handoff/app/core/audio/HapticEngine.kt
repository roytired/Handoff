package com.handoff.app.core.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

enum class HapticPattern {
    CLICK,
    TICK,
    DIAL_DETENT,
    CHIME,
    THUD,
    BOOM_DOUBLE,
}

interface HapticPlayer {
    fun perform(pattern: HapticPattern)
    fun setMuted(muted: Boolean)
}

object NoOpHapticPlayer : HapticPlayer {
    override fun perform(pattern: HapticPattern) = Unit
    override fun setMuted(muted: Boolean) = Unit
}

class HapticEngine(context: Context) : HapticPlayer {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    @Volatile
    private var muted: Boolean = false

    override fun setMuted(muted: Boolean) {
        this.muted = muted
    }

    override fun perform(pattern: HapticPattern) {
        if (muted) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        val supportsAmp = vib.hasAmplitudeControl()
        runCatching {
            val effect = when (pattern) {
                HapticPattern.CLICK -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                } else {
                    oneShot(18L, 190, supportsAmp)
                }

                HapticPattern.TICK -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                } else {
                    oneShot(10L, 110, supportsAmp)
                }

                HapticPattern.DIAL_DETENT -> oneShot(8L, 85, supportsAmp)

                HapticPattern.CHIME -> if (supportsAmp) {
                    VibrationEffect.createWaveform(
                        longArrayOf(0L, 28L, 38L, 42L),
                        intArrayOf(0, 140, 0, 220),
                        -1,
                    )
                } else {
                    VibrationEffect.createWaveform(longArrayOf(0L, 28L, 38L, 42L), -1)
                }

                HapticPattern.THUD -> oneShot(45L, 175, supportsAmp)

                HapticPattern.BOOM_DOUBLE -> if (supportsAmp) {
                    VibrationEffect.createWaveform(
                        longArrayOf(0L, 145L, 85L, 230L),
                        intArrayOf(0, 255, 0, 255),
                        -1,
                    )
                } else {
                    VibrationEffect.createWaveform(longArrayOf(0L, 145L, 85L, 230L), -1)
                }
            }
            vib.vibrate(effect)
        }
    }

    private fun oneShot(durationMs: Long, amplitude: Int, supportsAmplitude: Boolean): VibrationEffect =
        VibrationEffect.createOneShot(
            durationMs,
            if (supportsAmplitude) amplitude else VibrationEffect.DEFAULT_AMPLITUDE,
        )
}
