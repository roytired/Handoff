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

        // Already-tilted sample at round start must NOT insta-trigger before returning to neutral
        clock.advanceBy(1_000L)
        vm.onGravityZSample(-7.5f)
        assertEquals(0, vm.uiState.value.score)
        assertEquals(null, vm.uiState.value.activeFlash)

        // Return to neutral to arm, then tilt down -> GOT_IT (+1)
        clock.advanceBy(200L)
        vm.onGravityZSample(0.2f)
        clock.advanceBy(200L)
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

    @Test
    fun playAgainOnSamePackReusesDeckUntilExhaustedAndSwitchingPackResetsDeck() {
        val clock = FakeMonotonicClock(10_000L)
        val vm = ForeheadViewModel(
            wordRepository = WordRepository(),
            clock = clock,
            soundPlayer = NoOpSoundPlayer,
            hapticPlayer = NoOpHapticPlayer,
        )

        val pack1 = vm.uiState.value.selectedPack!!
        assertEquals(32, pack1.items.size)
        val seenPrompts = mutableListOf<String>()

        // Play 4 rounds of 8 prompts each = 32 prompts across Play Again on the same pack
        repeat(4) {
            vm.startRound()
            vm.onFrameTick(3_000L) // Finish 3s countdown -> enters ACTIVE with prompt 1
            assertEquals(ForeheadPhase.ACTIVE, vm.uiState.value.phase)
            repeat(8) { cardIdx ->
                seenPrompts.add(vm.uiState.value.currentPrompt)
                if (cardIdx < 7) {
                    vm.triggerAction(TiltAction.GOT_IT)
                    vm.onFrameTick(ForeheadEngine.FLASH_DURATION_MS)
                }
            }
            vm.onFrameTick(60_000L)
            assertEquals(ForeheadPhase.RECAP, vm.uiState.value.phase)
        }

        assertEquals(pack1.items.size, seenPrompts.size)
        assertEquals(pack1.items.toSet(), seenPrompts.toSet())

        // Switching packs resets the deck to the new pack's items
        val pack2 = vm.uiState.value.allPacks[1]
        vm.selectPack(pack2.id)
        vm.startRound()
        vm.onFrameTick(3_000L)
        assertEquals(ForeheadPhase.ACTIVE, vm.uiState.value.phase)
        assertTrue(vm.uiState.value.currentPrompt in pack2.items)
    }
}
