package com.handoff.app.blindtime

import kotlin.math.abs
import kotlin.random.Random

enum class BlindTimeMode {
    BLIND_STOP,
    BOMB,
}

data class BlindStopAttempt(
    val playerNumber: Int,
    val stoppedMs: Long,
    val targetMs: Long,
) {
    val signedDeltaMs: Long
        get() = stoppedMs - targetMs

    val absDeltaMs: Long
        get() = abs(signedDeltaMs)
}

/**
 * Pure Kotlin rules engine for Blind Time (Blind Stop + Bomb, zero Android imports).
 */
object BlindTimeEngine {
    val TARGET_OPTIONS_SEC: List<Int> = listOf(5, 10, 15)
    const val MIN_PLAYERS = 1
    const val MAX_PLAYERS = 8

    const val VISIBLE_FULL_MS = 1_400L
    const val HIDE_CLOCK_MS = 2_000L

    const val BOMB_MIN_DURATION_MS = 15_000L
    const val BOMB_MAX_DURATION_MS = 45_000L

    /**
     * Opacity of the live Blind Stop clock:
     * - 0..1.4s -> 1.0f
     * - 1.4..2.0s -> smooth fade 1.0f -> 0.0f
     * - >= 2.0s -> 0.0f (hidden, replaced by "--.--")
     */
    fun clockOpacity(elapsedMs: Long): Float {
        if (elapsedMs <= VISIBLE_FULL_MS) return 1f
        if (elapsedMs >= HIDE_CLOCK_MS) return 0f
        val span = (HIDE_CLOCK_MS - VISIBLE_FULL_MS).toFloat()
        return (1f - (elapsedMs - VISIBLE_FULL_MS).toFloat() / span).coerceIn(0f, 1f)
    }

    fun rankAttempts(attempts: List<BlindStopAttempt>): List<BlindStopAttempt> =
        attempts.sortedWith(
            compareBy<BlindStopAttempt> { it.absDeltaMs }
                .thenBy { it.playerNumber },
        )

    fun generateBombDurationMs(random: Random = Random.Default): Long =
        random.nextLong(BOMB_MIN_DURATION_MS, BOMB_MAX_DURATION_MS + 1L)

    /**
     * Computes escalating tick interval (ms) from remaining progress ratio (1.0 -> 0.0).
     * Never exposes numeric remaining time while building dramatic tension near 0.
     */
    fun bombTickIntervalMs(remainingMs: Long, totalDurationMs: Long): Long {
        if (totalDurationMs <= 0L) return 300L
        val ratio = (remainingMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
        return when {
            ratio > 0.60f -> 900L
            ratio > 0.35f -> 560L
            ratio > 0.16f -> 310L
            else -> 165L
        }
    }

    fun isBombUrgentTick(remainingMs: Long, totalDurationMs: Long): Boolean {
        if (totalDurationMs <= 0L) return false
        return remainingMs.toFloat() / totalDurationMs.toFloat() <= 0.35f
    }

    /**
     * Locale-safe formatting to hundredths (e.g. "10.14s").
     */
    fun formatSecondsHundredths(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val totalHundredths = (clamped + 5L) / 10L
        val whole = totalHundredths / 100L
        val frac = totalHundredths % 100L
        val fracStr = if (frac < 10L) "0$frac" else "$frac"
        return "$whole.${fracStr}s"
    }

    /**
     * Locale-safe signed delta formatting (e.g. "+0.14s OFF", "-0.08s OFF", "0.00s EXACT").
     */
    fun formatSignedDelta(deltaMs: Long): String {
        val totalHundredths = (abs(deltaMs) + 5L) / 10L
        if (totalHundredths == 0L) return "0.00s EXACT"
        val whole = totalHundredths / 100L
        val frac = totalHundredths % 100L
        val fracStr = if (frac < 10L) "0$frac" else "$frac"
        val sign = if (deltaMs > 0L) "+" else "-"
        return "$sign$whole.${fracStr}s OFF"
    }
}
