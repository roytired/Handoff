package com.handoff.app.blindtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BlindTimeEngineTest {

    @Test
    fun clockOpacityStaysFullThenFadesToZeroAtTwoSeconds() {
        assertEquals(1f, BlindTimeEngine.clockOpacity(0L), 0.001f)
        assertEquals(1f, BlindTimeEngine.clockOpacity(1_400L), 0.001f)
        assertEquals(0.5f, BlindTimeEngine.clockOpacity(1_700L), 0.01f)
        assertEquals(0f, BlindTimeEngine.clockOpacity(2_000L), 0.001f)
        assertEquals(0f, BlindTimeEngine.clockOpacity(9_900L), 0.001f)
    }

    @Test
    fun rankAttemptsSortsByAbsoluteDeltaAscending() {
        val attempts = listOf(
            BlindStopAttempt(playerNumber = 1, stoppedMs = 10_350L, targetMs = 10_000L),
            BlindStopAttempt(playerNumber = 2, stoppedMs = 9_920L, targetMs = 10_000L),
            BlindStopAttempt(playerNumber = 3, stoppedMs = 10_080L, targetMs = 10_000L),
            BlindStopAttempt(playerNumber = 4, stoppedMs = 10_000L, targetMs = 10_000L),
        )
        val ranked = BlindTimeEngine.rankAttempts(attempts)
        assertEquals(listOf(4, 2, 3, 1), ranked.map { it.playerNumber })
    }

    @Test
    fun bombDurationStaysStrictlyWithin15To45Seconds() {
        val random = Random(99)
        repeat(100) {
            val duration = BlindTimeEngine.generateBombDurationMs(random)
            assertTrue(duration in 15_000L..45_000L)
        }
    }

    @Test
    fun bombTickCadenceEscalatesAsRemainingTimeDrops() {
        val total = 30_000L
        val early = BlindTimeEngine.bombTickIntervalMs(25_000L, total)
        val mid = BlindTimeEngine.bombTickIntervalMs(13_000L, total)
        val late = BlindTimeEngine.bombTickIntervalMs(7_000L, total)
        val critical = BlindTimeEngine.bombTickIntervalMs(2_000L, total)

        assertTrue(early > mid && mid > late && late > critical)
        assertFalse(BlindTimeEngine.isBombUrgentTick(25_000L, total))
        assertTrue(BlindTimeEngine.isBombUrgentTick(7_000L, total))
    }

    @Test
    fun formattingProducesExactSignedDeltasAcrossLocales() {
        assertEquals("10.14s", BlindTimeEngine.formatSecondsHundredths(10_140L))
        assertEquals("+0.14s OFF", BlindTimeEngine.formatSignedDelta(140L))
        assertEquals("-0.08s OFF", BlindTimeEngine.formatSignedDelta(-80L))
        assertEquals("0.00s EXACT", BlindTimeEngine.formatSignedDelta(0L))
    }
}
