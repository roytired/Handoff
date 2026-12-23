package com.handoff.app.spectrum

import com.handoff.app.core.data.banks.SpectrumBank
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SpectrumEngineTest {

    @Test
    fun pointerToAngleMapsSemicircleEndpointsTopAndClampsBelowBaseline() {
        // Far left (-100, 0) -> 0 deg
        assertEquals(0f, SpectrumEngine.pointerToAngleDeg(-100f, 0f), 0.1f)
        // Straight up (0, -100) -> 90 deg
        assertEquals(90f, SpectrumEngine.pointerToAngleDeg(0f, -100f), 0.1f)
        // Far right (+100, 0) -> 180 deg
        assertEquals(180f, SpectrumEngine.pointerToAngleDeg(100f, 0f), 0.1f)
        // 45 deg up-left (-100, -100) -> 45 deg
        assertEquals(45f, SpectrumEngine.pointerToAngleDeg(-100f, -100f), 0.1f)
        // 45 deg up-right (+100, -100) -> 135 deg
        assertEquals(135f, SpectrumEngine.pointerToAngleDeg(100f, -100f), 0.1f)
        // Below pivot clamps cleanly to 0 or 180
        assertEquals(0f, SpectrumEngine.pointerToAngleDeg(-50f, 30f), 0.1f)
        assertEquals(180f, SpectrumEngine.pointerToAngleDeg(50f, 30f), 0.1f)
    }

    @Test
    fun scoreGuessEvaluatesExactConcentricBands() {
        val target = 90f
        assertEquals(4, SpectrumEngine.scoreGuess(target, 90f))
        assertEquals(4, SpectrumEngine.scoreGuess(target, 96f))
        assertEquals(4, SpectrumEngine.scoreGuess(target, 84f))

        assertEquals(3, SpectrumEngine.scoreGuess(target, 96.1f))
        assertEquals(3, SpectrumEngine.scoreGuess(target, 106f))
        assertEquals(3, SpectrumEngine.scoreGuess(target, 74f))

        assertEquals(2, SpectrumEngine.scoreGuess(target, 106.1f))
        assertEquals(2, SpectrumEngine.scoreGuess(target, 116f))
        assertEquals(2, SpectrumEngine.scoreGuess(target, 64f))

        assertEquals(0, SpectrumEngine.scoreGuess(target, 116.1f))
        assertEquals(0, SpectrumEngine.scoreGuess(target, 0f))
        assertEquals(0, SpectrumEngine.scoreGuess(target, 180f))
    }

    @Test
    fun targetAnglesStayWithin18To162DegreesAndDetentsStepEvery5Degrees() {
        val random = Random(2026)
        repeat(200) {
            val angle = SpectrumEngine.generateTargetAngleDeg(random)
            assertTrue("Target angle out of range: $angle", angle in 18f..162f)
        }
        assertEquals(0, SpectrumEngine.detentStep(0f))
        assertEquals(0, SpectrumEngine.detentStep(4.9f))
        assertEquals(1, SpectrumEngine.detentStep(5.0f))
        assertEquals(18, SpectrumEngine.detentStep(90f))
        assertEquals(36, SpectrumEngine.detentStep(180f))
    }

    @Test
    fun pairQueueNeverRepeatsWithinCycleOrAcrossBoundary() {
        val sample = SpectrumBank.allPairs.take(5)
        val queue = SpectrumPairQueue(sample, random = Random(11))
        val c1 = List(sample.size) { queue.next().id }
        val c2 = List(sample.size) { queue.next().id }

        assertEquals(sample.map { it.id }.toSet(), c1.toSet())
        assertEquals(sample.map { it.id }.toSet(), c2.toSet())
        assertNotEquals(c1.last(), c2.first())
    }
}
