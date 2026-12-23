package com.handoff.app.forehead

import com.handoff.app.core.FakeMonotonicClock
import com.handoff.app.core.audio.NoOpHapticPlayer
import com.handoff.app.core.audio.NoOpSoundPlayer
import com.handoff.app.core.data.WordRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForeheadViewModelTest {

    @Test
    fun roundTransitionsPreserveScoreTimerAndRecapAcrossLandscapeGameplay() {
        val clock = FakeMonotonicClock(10_000L)
        val vm = ForeheadViewModel(
            wordRepository = WordRepository(),
            clock = clock,
            soundPlayer = NoOpSoundPlayer,
            hapticPlayer = NoOpHapticPlayer,
        )

        vm.selectDuration(60)
        vm.startRound()
        assertEquals(ForeheadPhase.COUNTDOWN, vm.uiState.value.phase)
        assertTrue(vm.uiState.value.isLandscapeGameplay)
        assertEquals(60_000L, vm.roundRemainingMs.longValue)

        // Advance through 3-2-1 countdown
        vm.onFrameTick(1_100L)
        assertEquals(2, vm.uiState.value.countdownDigit)
        vm.onFrameTick(1_000L)
        assertEquals(1, vm.uiState.value.countdownDigit)
        vm.onFrameTick(1_000L)

        assertEquals(ForeheadPhase.ACTIVE, vm.uiState.value.phase)
        assertTrue(vm.uiState.value.currentPrompt.isNotBlank())

        // Tilt down -> GOT_IT (+1)
        clock.advanceBy(1_000L)
        vm.onGravityZSample(-7.5f)
        assertEquals(1, vm.uiState.value.score)
        assertEquals(TiltAction.GOT_IT, vm.uiState.value.activeFlash)

        // Flash finishes -> next prompt
        vm.onFrameTick(500L)
        assertEquals(null, vm.uiState.value.activeFlash)
        assertEquals(59_500L, vm.roundRemainingMs.longValue)

        // Return to neutral then tilt up -> PASS
        clock.advanceBy(600L)
        vm.onGravityZSample(0.2f)
        clock.advanceBy(600L)
        vm.onGravityZSample(7.8f)
        assertEquals(1, vm.uiState.value.score)
        assertEquals(TiltAction.PASS, vm.uiState.value.activeFlash)
        assertEquals(2, vm.uiState.value.recapItems.size)

        // Expire remaining clock -> Recap restores portrait
        vm.onFrameTick(60_000L)
        assertEquals(ForeheadPhase.RECAP, vm.uiState.value.phase)
        assertFalse(vm.uiState.value.isLandscapeGameplay)
        assertEquals(1, vm.uiState.value.score)
        assertEquals(ForeheadOutcome.GOT_IT, vm.uiState.value.recapItems[0].outcome)
        assertEquals(ForeheadOutcome.PASSED, vm.uiState.value.recapItems[1].outcome)
    }
}
