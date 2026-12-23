package com.handoff.app.sayathing

import kotlin.random.Random

enum class DuelPlayer {
    PLAYER_1,
    PLAYER_2,
    ;

    fun opponent(): DuelPlayer = when (this) {
        PLAYER_1 -> PLAYER_2
        PLAYER_2 -> PLAYER_1
    }
}

enum class CategorySwitchMode {
    TURN,
    THREE_TURNS,
    TIMED,
}

/**
 * Pure Kotlin no-repeat shuffled category queue.
 * Guarantees all selected categories appear once before reshuffling, and avoids
 * immediate back-to-back duplicates across cycle boundaries when size > 1.
 */
class CategoryQueue(
    categories: List<String>,
    private val random: Random = Random.Default,
) {
    private val source: List<String> = categories.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    private val queue: ArrayDeque<String> = ArrayDeque()
    private var lastDelivered: String? = null

    init {
        require(source.isNotEmpty()) { "CategoryQueue requires at least one category." }
        refill()
    }

    val canSwitch: Boolean
        get() = source.size > 1

    fun next(): String {
        if (queue.isEmpty()) {
            refill()
        }
        val item = queue.removeFirst()
        lastDelivered = item
        return item
    }

    private fun refill() {
        val shuffled = source.shuffled(random).toMutableList()
        if (shuffled.size > 1 && shuffled.first() == lastDelivered) {
            val swapIdx = shuffled.indexOfFirst { it != lastDelivered }
            if (swapIdx > 0) {
                val first = shuffled[0]
                shuffled[0] = shuffled[swapIdx]
                shuffled[swapIdx] = first
            }
        }
        queue.addAll(shuffled)
    }
}

data class ClockTickResult(
    val newRemainingMs: Long,
    val timedOut: Boolean,
    val crossedLowTimeSecond: Boolean,
)

data class TimedSwitchResult(
    val elapsedInCycleMs: Long,
    val progress: Float,
    val shouldSwapCategory: Boolean,
)

/**
 * Pure Kotlin rules engine for Say a Thing (zero Android imports).
 */
object SayAThingEngine {
    const val LOW_TIME_THRESHOLD_MS: Long = 10_000L
    const val TIMED_SWITCH_INTERVAL_MS: Long = 12_000L
    val TIME_OPTIONS_SEC: List<Int> = listOf(15, 30, 45, 60)

    fun advancePlayerClock(
        currentRemainingMs: Long,
        deltaMs: Long,
    ): ClockTickResult {
        if (deltaMs <= 0L) {
            return ClockTickResult(
                newRemainingMs = currentRemainingMs.coerceAtLeast(0L),
                timedOut = currentRemainingMs <= 0L,
                crossedLowTimeSecond = false,
            )
        }
        val next = (currentRemainingMs - deltaMs).coerceAtLeast(0L)
        val prevSec = (currentRemainingMs - 1L).coerceAtLeast(0L) / 1000L
        val nextSec = (next - 1L).coerceAtLeast(0L) / 1000L
        val crossedLowTimeSecond = next > 0L &&
            next < LOW_TIME_THRESHOLD_MS &&
            (currentRemainingMs >= LOW_TIME_THRESHOLD_MS || nextSec < prevSec)
        return ClockTickResult(
            newRemainingMs = next,
            timedOut = next == 0L,
            crossedLowTimeSecond = crossedLowTimeSecond,
        )
    }

    fun shouldSwapOnPass(
        switchEnabled: Boolean,
        switchMode: CategorySwitchMode,
        completedPassesAfterTap: Int,
    ): Boolean {
        if (!switchEnabled || completedPassesAfterTap <= 0) return false
        return when (switchMode) {
            CategorySwitchMode.TURN -> true
            CategorySwitchMode.THREE_TURNS -> completedPassesAfterTap % 3 == 0
            CategorySwitchMode.TIMED -> false
        }
    }

    fun advanceTimedSwitch(
        currentElapsedMs: Long,
        deltaMs: Long,
        intervalMs: Long = TIMED_SWITCH_INTERVAL_MS,
    ): TimedSwitchResult {
        val safeInterval = intervalMs.coerceAtLeast(1_000L)
        val nextTotal = (currentElapsedMs + deltaMs.coerceAtLeast(0L))
        return if (nextTotal >= safeInterval) {
            val remainder = nextTotal % safeInterval
            TimedSwitchResult(
                elapsedInCycleMs = remainder,
                progress = remainder.toFloat() / safeInterval.toFloat(),
                shouldSwapCategory = true,
            )
        } else {
            TimedSwitchResult(
                elapsedInCycleMs = nextTotal,
                progress = (nextTotal.toFloat() / safeInterval.toFloat()).coerceIn(0f, 1f),
                shouldSwapCategory = false,
            )
        }
    }

    /**
     * Locale-independent formatting:
     * - >= 10.0s -> "M:SS" (rounded up to whole seconds like chess clocks)
     * - < 10.0s -> "0:SS.t" with tenths
     */
    fun formatClock(remainingMs: Long): String {
        val clamped = remainingMs.coerceAtLeast(0L)
        return if (clamped < LOW_TIME_THRESHOLD_MS) {
            val totalTenths = clamped / 100L
            val seconds = totalTenths / 10L
            val tenths = totalTenths % 10L
            val secStr = if (seconds < 10L) "0$seconds" else "$seconds"
            "0:$secStr.$tenths"
        } else {
            val totalSeconds = (clamped + 999L) / 1000L
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            val secStr = if (seconds < 10L) "0$seconds" else "$seconds"
            "$minutes:$secStr"
        }
    }
}
