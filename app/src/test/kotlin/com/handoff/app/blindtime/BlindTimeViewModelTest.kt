package com.handoff.app.blindtime

import com.handoff.app.core.FakePreferencesRepository
import com.handoff.app.core.audio.NoOpHapticPlayer
import com.handoff.app.core.audio.NoOpSoundPlayer
import com.handoff.app.core.data.ContentTag
import com.handoff.app.core.data.WordRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BlindTimeViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun bombRoundsUseNoRepeatQueueUntilPoolChanges() {
        val prefs = FakePreferencesRepository()
        val vm = BlindTimeViewModel(
            wordRepository = WordRepository(prefs),
            preferencesRepository = prefs,
            soundPlayer = NoOpSoundPlayer,
            hapticPlayer = NoOpHapticPlayer,
        )

        val chosen = vm.uiState.value.allCategories.take(3)
        vm.uiState.value.allCategories.forEach { cat ->
            if (cat.id !in chosen.map { it.id }) {
                vm.toggleBombCategory(cat.id)
            }
        }
        assertEquals(3, vm.uiState.value.selectedBombCategoryIds.size)

        vm.selectMode(BlindTimeMode.BOMB)
        val firstCycle = mutableListOf<String>()
        repeat(3) {
            vm.startBombRound()
            firstCycle.add(vm.uiState.value.activeBombCategory)
        }
        assertEquals(chosen.map { it.title }.toSet(), firstCycle.toSet())

        // Round 4 starts a new cycle and must not repeat round 3's category
        vm.startBombRound()
        val fourthCategory = vm.uiState.value.activeBombCategory
        assertNotEquals(firstCycle.last(), fourthCategory)

        // Changing the selected pool switches the queue cleanly to the new selection
        val replacement = vm.uiState.value.allCategories.first { it.id !in vm.uiState.value.selectedBombCategoryIds }
        chosen.forEach { vm.toggleBombCategory(it.id) }
        vm.toggleBombCategory(replacement.id)
        vm.startBombRound()
        assertEquals(replacement.title, vm.uiState.value.activeBombCategory)
    }

    @Test
    fun doubleTappingNextBlindStopPlayerDoesNotSkipPlayers() {
        val prefs = FakePreferencesRepository()
        val vm = BlindTimeViewModel(
            wordRepository = WordRepository(prefs),
            preferencesRepository = prefs,
            soundPlayer = NoOpSoundPlayer,
            hapticPlayer = NoOpHapticPlayer,
        )

        vm.selectTargetSeconds(5)
        vm.startBlindStopRound() // default 3 players
        assertEquals(3, vm.uiState.value.playerCount)

        // Complete Player 1
        vm.startBlindStopClock()
        vm.onBlindStopFrameTick(5_000L)
        vm.onBlindStopPointerDown()
        assertEquals(BlindStopPhase.TURN_RESULT, vm.uiState.value.blindStopPhase)

        // Rapid double-tap on NEXT PLAYER
        vm.nextBlindStopPlayer()
        vm.nextBlindStopPlayer()
        assertEquals(BlindStopPhase.READY, vm.uiState.value.blindStopPhase)
        assertEquals(2, vm.uiState.value.currentPlayerNumber)

        // Complete Player 2 and advance
        vm.startBlindStopClock()
        vm.onBlindStopFrameTick(4_900L)
        vm.onBlindStopPointerDown()
        vm.nextBlindStopPlayer()
        assertEquals(3, vm.uiState.value.currentPlayerNumber)

        // Complete Player 3
        vm.startBlindStopClock()
        vm.onBlindStopFrameTick(5_100L)
        vm.onBlindStopPointerDown()
        assertTrue(vm.uiState.value.isRoundComplete)
        assertEquals(3, vm.uiState.value.attempts.size)
        assertEquals(3, vm.uiState.value.currentPlayerNumber)
    }

    @Test
    fun deletingEarlierCustomCategoryPreservesRemainingBombCustomSelection() {
        val prefs = FakePreferencesRepository()
        val repo = WordRepository(prefs)
        val vm = BlindTimeViewModel(
            wordRepository = repo,
            preferencesRepository = prefs,
            soundPlayer = NoOpSoundPlayer,
            hapticPlayer = NoOpHapticPlayer,
        )

        repo.addCustomCategory("Custom Alpha")
        repo.addCustomCategory("Custom Beta")
        val betaId = vm.uiState.value.allCategories
            .first { it.tag == ContentTag.CUSTOM && it.title == "Custom Beta" }
            .id
        assertTrue(betaId in vm.uiState.value.selectedBombCategoryIds)

        repo.removeCustomCategory("Custom Alpha")
        assertTrue(betaId in vm.uiState.value.selectedBombCategoryIds)

        // Also ensure unchecking beta keeps it unchecked when alpha is added/removed
        vm.toggleBombCategory(betaId)
        assertFalse(betaId in vm.uiState.value.selectedBombCategoryIds)
        repo.addCustomCategory("Custom Gamma")
        assertFalse(betaId in vm.uiState.value.selectedBombCategoryIds)
        repo.removeCustomCategory("Custom Gamma")
        assertFalse(betaId in vm.uiState.value.selectedBombCategoryIds)
    }
}
