package com.handoff.app.impostor

import com.handoff.app.core.audio.NoOpHapticPlayer
import com.handoff.app.core.audio.NoOpSoundPlayer
import com.handoff.app.core.data.WordRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImpostorViewModelTest {

    @Test
    fun advanceToNextPlayerBlockedWhilePeekingAndAllowedAfterRelease() {
        val vm = ImpostorViewModel(
            wordRepository = WordRepository(),
            soundPlayer = NoOpSoundPlayer,
            hapticPlayer = NoOpHapticPlayer,
        )

        vm.startRound()
        assertEquals(0, vm.uiState.value.currentPlayerIndex)

        vm.onPeekStart()
        assertTrue(vm.uiState.value.isPeeking)
        vm.advanceToNextPlayer()
        assertEquals(0, vm.uiState.value.currentPlayerIndex)

        vm.onPeekEnd()
        assertFalse(vm.uiState.value.isPeeking)
        vm.advanceToNextPlayer()
        assertEquals(1, vm.uiState.value.currentPlayerIndex)
    }

    @Test
    fun resetDiscussionTimerIgnoredOutsideDiscussPhase() {
        val vm = ImpostorViewModel(
            wordRepository = WordRepository(),
            soundPlayer = NoOpSoundPlayer,
            hapticPlayer = NoOpHapticPlayer,
        )

        vm.discussionRemainingMs.longValue = 12_000L
        vm.resetDiscussionTimer()
        assertEquals(12_000L, vm.discussionRemainingMs.longValue)
        assertFalse(vm.uiState.value.isDiscussionRunning)

        vm.startRound()
        vm.discussionRemainingMs.longValue = 45_000L
        vm.resetDiscussionTimer()
        assertEquals(45_000L, vm.discussionRemainingMs.longValue)
        assertFalse(vm.uiState.value.isDiscussionRunning)
    }
}
