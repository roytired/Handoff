package com.handoff.app.spectrum

import com.handoff.app.core.audio.NoOpHapticPlayer
import com.handoff.app.core.audio.NoOpSoundPlayer
import com.handoff.app.core.data.WordRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SpectrumViewModelTest {

    @Test
    fun doubleTappingNextCardOnlyAdvancesOnceAndFlipsTeamOnce() {
        val vm = SpectrumViewModel(
            wordRepository = WordRepository(),
            soundPlayer = NoOpSoundPlayer,
            hapticPlayer = NoOpHapticPlayer,
        )

        val card1 = vm.uiState.value.currentPair
        assertEquals(SpectrumTeam.TEAM_A, vm.uiState.value.activeTeam)

        vm.hideAndPass()
        vm.revealTarget()
        assertEquals(SpectrumPhase.REVEAL, vm.uiState.value.phase)

        vm.nextCard()
        val cardAfterFirstTap = vm.uiState.value.currentPair
        vm.nextCard()

        assertEquals(SpectrumPhase.CLUE_PEEK, vm.uiState.value.phase)
        assertEquals(SpectrumTeam.TEAM_B, vm.uiState.value.activeTeam)
        assertNotEquals(card1?.id, vm.uiState.value.currentPair?.id)
        assertEquals(cardAfterFirstTap?.id, vm.uiState.value.currentPair?.id)
    }
}
