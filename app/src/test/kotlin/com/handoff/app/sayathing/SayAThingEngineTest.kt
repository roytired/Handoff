package com.handoff.app.sayathing

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SayAThingEngineTest {

    @Test
    fun categoryQueueNeverRepeatsWithinCycleOrAcrossCycleBoundary() {
        val source = listOf("Foods", "Movies", "Animals", "Cities")
        val queue = CategoryQueue(source, random = Random(42))

        val firstCycle = List(source.size) { queue.next() }
        assertEquals(source.toSet(), firstCycle.toSet())

        val secondCycle = List(source.size) { queue.next() }
        assertEquals(source.toSet(), secondCycle.toSet())
        assertNotEquals(firstCycle.last(), secondCycle.first())
    }

    @Test
    fun switchOnPassHonorsTurnThreeTurnsAndTimedModes() {
        assertFalse(SayAThingEngine.shouldSwapOnPass(false, CategorySwitchMode.TURN, 1))
        assertTrue(SayAThingEngine.shouldSwapOnPass(true, CategorySwitchMode.TURN, 1))
        assertTrue(SayAThingEngine.shouldSwapOnPass(true, CategorySwitchMode.TURN, 2))

        assertFalse(SayAThingEngine.shouldSwapOnPass(true, CategorySwitchMode.THREE_TURNS, 1))
        assertFalse(SayAThingEngine.shouldSwapOnPass(true, CategorySwitchMode.THREE_TURNS, 2))
        assertTrue(SayAThingEngine.shouldSwapOnPass(true, CategorySwitchMode.THREE_TURNS, 3))
        assertTrue(SayAThingEngine.shouldSwapOnPass(true, CategorySwitchMode.THREE_TURNS, 6))

        assertFalse(SayAThingEngine.shouldSwapOnPass(true, CategorySwitchMode.TIMED, 3))
    }

    @Test
    fun timedSwitchProgressWrapsAndSignalsCategorySwapAt12Seconds() {
        val mid = SayAThingEngine.advanceTimedSwitch(currentElapsedMs = 3_000L, deltaMs = 3_000L)
        assertFalse(mid.shouldSwapCategory)
        assertEquals(0.5f, mid.progress, 0.001f)

        val wrapped = SayAThingEngine.advanceTimedSwitch(currentElapsedMs = 11_500L, deltaMs = 1_100L)
        assertTrue(wrapped.shouldSwapCategory)
        assertEquals(600L, wrapped.elapsedInCycleMs)
        assertEquals(0.05f, wrapped.progress, 0.001f)
    }

    @Test
    fun clockTickDetectsLowTimeSecondCrossingsAndTimeout() {
        val above = SayAThingEngine.advancePlayerClock(15_000L, 500L)
        assertEquals(14_500L, above.newRemainingMs)
        assertFalse(above.timedOut)
        assertFalse(above.crossedLowTimeSecond)

        val enterLow = SayAThingEngine.advancePlayerClock(10_050L, 100L)
        assertEquals(9_950L, enterLow.newRemainingMs)
        assertTrue(enterLow.crossedLowTimeSecond)

        val stepLow = SayAThingEngine.advancePlayerClock(8_050L, 100L)
        assertEquals(7_950L, stepLow.newRemainingMs)
        assertTrue(stepLow.crossedLowTimeSecond)

        val timeout = SayAThingEngine.advancePlayerClock(120L, 250L)
        assertEquals(0L, timeout.newRemainingMs)
        assertTrue(timeout.timedOut)
    }

    @Test
    fun clockFormattingShowsWholeSecondsAbove10sAndTenthsBelow10s() {
        assertEquals("1:00", SayAThingEngine.formatClock(60_000L))
        assertEquals("0:30", SayAThingEngine.formatClock(30_000L))
        assertEquals("0:10", SayAThingEngine.formatClock(10_000L))
        assertEquals("0:09.9", SayAThingEngine.formatClock(9_999L))
        assertEquals("0:08.4", SayAThingEngine.formatClock(8_420L))
        assertEquals("0:00.0", SayAThingEngine.formatClock(0L))
    }
}
