package com.handoff.app.forehead

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class ForeheadEngineTest {

    @Test
    fun tiltDetectorRequiresNeutralBeforeFirstTriggerAndAfterReset() {
        val detector = TiltDetector(triggerThreshold = 6.8f, neutralThreshold = 3.2f, cooldownMs = 400L)

        // Fresh detector ignores tilted samples until neutral is observed
        assertNull(detector.onGravityZ(-8.0f, 1_000L))
        assertNull(detector.onGravityZ(8.0f, 1_200L))

        // Neutral arms detector without firing
        assertNull(detector.onGravityZ(0.5f, 1_300L))

        // Tilt down now fires GOT_IT
        assertEquals(TiltAction.GOT_IT, detector.onGravityZ(-7.5f, 1_500L))

        // Reset requires returning to neutral again before triggering
        detector.reset()
        assertNull(detector.onGravityZ(7.8f, 2_500L))
        assertNull(detector.onGravityZ(0.0f, 2_600L))
        assertEquals(TiltAction.PASS, detector.onGravityZ(7.8f, 2_700L))
    }

    @Test
    fun tiltDetectorRequiresReturnToNeutralBeforeRearming() {
        val detector = TiltDetector(triggerThreshold = 6.8f, neutralThreshold = 3.2f, cooldownMs = 400L)

        // Upright neutral -> nothing (arms detector)
        assertNull(detector.onGravityZ(0.4f, 1_000L))

        // Tilt down -> GOT_IT
        assertEquals(TiltAction.GOT_IT, detector.onGravityZ(-7.4f, 1_200L))

        // Staying tilted down -> must NOT re-trigger even after cooldown
        assertNull(detector.onGravityZ(-8.1f, 2_000L))

        // Partial lift (still outside neutral band) -> still disarmed
        assertNull(detector.onGravityZ(-4.0f, 2_300L))

        // Return to neutral upright -> re-arms without firing
        assertNull(detector.onGravityZ(0.5f, 2_500L))

        // Tilt up -> PASS
        assertEquals(TiltAction.PASS, detector.onGravityZ(7.6f, 2_800L))
    }

    @Test
    fun tiltDetectorEnforcesCooldownAfterRapidNeutralBounce() {
        val detector = TiltDetector(triggerThreshold = 6.8f, neutralThreshold = 3.2f, cooldownMs = 450L)
        assertNull(detector.onGravityZ(0.0f, 900L)) // Initial neutral arm
        assertEquals(TiltAction.GOT_IT, detector.onGravityZ(-7.5f, 1_000L))
        assertNull(detector.onGravityZ(0.0f, 1_100L)) // Re-arms
        // Immediate overshoot to +7.5 within 450ms cooldown must be ignored
        assertNull(detector.onGravityZ(7.5f, 1_250L))
        // After cooldown elapses -> fires cleanly
        assertEquals(TiltAction.PASS, detector.onGravityZ(7.5f, 1_500L))
    }

    @Test
    fun foreheadDeckNeverRepeatsWithinCycleOrAcrossBoundary() {
        val prompts = listOf("Stepping on a Lego", "Parallel Parking", "Forgetting a Name")
        val deck = ForeheadDeck(prompts, random = Random(7))
        val c1 = List(prompts.size) { deck.next() }
        val c2 = List(prompts.size) { deck.next() }

        assertEquals(prompts.toSet(), c1.toSet())
        assertEquals(prompts.toSet(), c2.toSet())
        assertNotEquals(c1.last(), c2.first())
    }

    @Test
    fun countdownAndRoundClockFormatCorrectly() {
        assertEquals(3, ForeheadEngine.countdownDigit(3_000L))
        assertEquals(2, ForeheadEngine.countdownDigit(1_950L))
        assertEquals(1, ForeheadEngine.countdownDigit(400L))
        assertEquals("1:30", ForeheadEngine.formatRoundClock(90_000L))
        assertEquals("0:09", ForeheadEngine.formatRoundClock(8_200L))
        assertEquals("0:00", ForeheadEngine.formatRoundClock(0L))
    }
}
