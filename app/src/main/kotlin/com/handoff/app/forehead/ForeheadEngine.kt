package com.handoff.app.forehead

import kotlin.math.abs
import kotlin.random.Random

enum class TiltAction {
    GOT_IT,
    PASS,
}

enum class ForeheadOutcome {
    GOT_IT,
    PASSED,
}

data class ForeheadRecapItem(
    val prompt: String,
    val outcome: ForeheadOutcome,
)

/**
 * Pure Kotlin tilt state machine with neutral-zone hysteresis and cooldown.
 *
 * Uses Android's screen-normal gravity component `z`:
 * - Phone held vertically upright against forehead: `|z| <= NEUTRAL_THRESHOLD` (~3.2 m/s²)
 * - Tilt DOWN (nod forward, screen faces floor): `z <= -TRIGGER_THRESHOLD` (-6.8 m/s²) -> GOT_IT
 * - Tilt UP (tilt head back, screen faces ceiling): `z >= +TRIGGER_THRESHOLD` (+6.8 m/s²) -> PASS
 *
 * Because `z` is perpendicular to the display, it is invariant across Landscape and Reverse-Landscape!
 */
class TiltDetector(
    private val triggerThreshold: Float = 6.8f,
    private val neutralThreshold: Float = 3.2f,
    private val cooldownMs: Long = 450L,
) {
    private var armed: Boolean = false
    private var lastTriggerMs: Long = Long.MIN_VALUE

    fun reset() {
        armed = false
        lastTriggerMs = Long.MIN_VALUE
    }

    fun onGravityZ(z: Float, nowMs: Long): TiltAction? {
        if (!armed) {
            if (abs(z) <= neutralThreshold) {
                armed = true
            }
            return null
        }

        if (lastTriggerMs != Long.MIN_VALUE && (nowMs - lastTriggerMs) < cooldownMs) {
            return null
        }

        return when {
            z <= -triggerThreshold -> {
                armed = false
                lastTriggerMs = nowMs
                TiltAction.GOT_IT
            }
            z >= triggerThreshold -> {
                armed = false
                lastTriggerMs = nowMs
                TiltAction.PASS
            }
            else -> null
        }
    }
}

/**
 * Pure Kotlin zero-repeat prompt deck and formatting helpers for Forehead.
 */
class ForeheadDeck(
    prompts: List<String>,
    private val random: Random = Random.Default,
) {
    private val source = prompts.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    private val queue = ArrayDeque<String>()
    private var lastDelivered: String? = null

    init {
        require(source.isNotEmpty()) { "ForeheadDeck requires at least one prompt." }
        refill()
    }

    fun next(): String {
        if (queue.isEmpty()) refill()
        val item = queue.removeFirst()
        lastDelivered = item
        return item
    }

    private fun refill() {
        val shuffled = source.shuffled(random).toMutableList()
        if (shuffled.size > 1 && shuffled.first() == lastDelivered) {
            val idx = shuffled.indexOfFirst { it != lastDelivered }
            if (idx > 0) {
                val tmp = shuffled[0]
                shuffled[0] = shuffled[idx]
                shuffled[idx] = tmp
            }
        }
        queue.addAll(shuffled)
    }
}

object ForeheadEngine {
    val DURATION_OPTIONS_SEC: List<Int> = listOf(60, 90)
    const val COUNTDOWN_MS = 3_000L
    const val FLASH_DURATION_MS = 450L

    fun countdownDigit(remainingMs: Long): Int =
        ((remainingMs.coerceAtLeast(1L) + 999L) / 1000L).toInt().coerceIn(1, 3)

    fun formatRoundClock(remainingMs: Long): String {
        val clamped = remainingMs.coerceAtLeast(0L)
        val totalSeconds = (clamped + 999L) / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val secStr = if (seconds < 10L) "0$seconds" else "$seconds"
        return "$minutes:$secStr"
    }
}
