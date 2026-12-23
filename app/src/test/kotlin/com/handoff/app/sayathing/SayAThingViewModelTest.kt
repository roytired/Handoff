package com.handoff.app.sayathing

import com.handoff.app.core.FakePreferencesRepository
import com.handoff.app.core.audio.HapticPattern
import com.handoff.app.core.audio.HapticPlayer
import com.handoff.app.core.audio.SoundEffect
import com.handoff.app.core.audio.SoundPlayer
import com.handoff.app.core.data.ContentFilter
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SayAThingViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()

    private class CountingSoundPlayer : SoundPlayer {
        var playCount = 0
        val playedEffects = mutableListOf<SoundEffect>()
        override fun play(effect: SoundEffect, volume: Float) {
            playCount++
            playedEffects.add(effect)
        }
        override fun setMuted(muted: Boolean) = Unit
    }

    private class CountingHapticPlayer : HapticPlayer {
        var performCount = 0
        override fun perform(pattern: HapticPattern) {
            performCount++
        }
        override fun setMuted(muted: Boolean) = Unit
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun deletingCustomCategoryDoesNotForceSelectUncheckedCustomCategories() {
        val prefs = FakePreferencesRepository()
        val repo = WordRepository(prefs)
        val vm = SayAThingViewModel(
            wordRepository = repo,
            preferencesRepository = prefs,
            soundPlayer = CountingSoundPlayer(),
            hapticPlayer = CountingHapticPlayer(),
        )

        vm.addCustomCategory("Custom A")
        vm.addCustomCategory("Custom B")
        vm.addCustomCategory("Custom C")

        val customs = vm.uiState.value.allCategories.filter { it.tag == ContentTag.CUSTOM }
        val customB = customs.first { it.title == "Custom B" }
        val customC = customs.first { it.title == "Custom C" }

        vm.toggleCategory(customB.id)
        assertFalse(customB.id in vm.uiState.value.selectedCategoryIds)
        assertTrue(customC.id in vm.uiState.value.selectedCategoryIds)

        vm.removeCustomCategory("Custom A")

        assertFalse(customB.id in vm.uiState.value.selectedCategoryIds)
        assertTrue(customC.id in vm.uiState.value.selectedCategoryIds)
    }

    @Test
    fun startDuelResetsCategorySwapPulseToken() {
        val prefs = FakePreferencesRepository()
        val repo = WordRepository(prefs)
        val vm = SayAThingViewModel(
            wordRepository = repo,
            preferencesRepository = prefs,
            soundPlayer = CountingSoundPlayer(),
            hapticPlayer = CountingHapticPlayer(),
        )

        vm.selectSwitchMode(CategorySwitchMode.TURN)
        vm.startDuel()
        vm.onHalfPointerDown(DuelPlayer.PLAYER_1) // starts P2
        vm.onHalfPointerDown(DuelPlayer.PLAYER_2) // triggers swap pulse
        assertTrue(vm.uiState.value.categorySwapPulseToken > 0)

        vm.returnToSetup()
        vm.startDuel()
        assertEquals(0, vm.uiState.value.categorySwapPulseToken)
    }

    @Test
    fun pauseAndResumeAreIdempotent() {
        val prefs = FakePreferencesRepository()
        val sound = CountingSoundPlayer()
        val haptic = CountingHapticPlayer()
        val vm = SayAThingViewModel(
            wordRepository = WordRepository(prefs),
            preferencesRepository = prefs,
            soundPlayer = sound,
            hapticPlayer = haptic,
        )

        // Outside ACTIVE, pause and resume are no-ops
        val initialPlays = sound.playCount
        val initialHaptics = haptic.performCount
        vm.pauseDuel()
        vm.resumeDuel()
        assertEquals(initialPlays, sound.playCount)
        assertEquals(initialHaptics, haptic.performCount)

        vm.startDuel()
        vm.pauseDuel()
        val playsAfterPause = sound.playCount
        val hapticsAfterPause = haptic.performCount
        vm.pauseDuel()
        assertEquals(playsAfterPause, sound.playCount)
        assertEquals(hapticsAfterPause, haptic.performCount)

        vm.resumeDuel()
        val playsAfterResume = sound.playCount
        val hapticsAfterResume = haptic.performCount
        vm.resumeDuel()
        assertEquals(playsAfterResume, sound.playCount)
        assertEquals(hapticsAfterResume, haptic.performCount)
    }

    @Test
    fun quickFiltersPreserveCustomCategorySelections() {
        val prefs = FakePreferencesRepository()
        val vm = SayAThingViewModel(
            wordRepository = WordRepository(prefs),
            preferencesRepository = prefs,
            soundPlayer = CountingSoundPlayer(),
            hapticPlayer = CountingHapticPlayer(),
        )

        vm.addCustomCategory("Custom Alpha")
        vm.addCustomCategory("Custom Beta")
        val customs = vm.uiState.value.allCategories.filter { it.tag == ContentTag.CUSTOM }
        val alphaId = customs.first { it.title == "Custom Alpha" }.id
        val betaId = customs.first { it.title == "Custom Beta" }.id
        vm.toggleCategory(betaId) // leave Alpha selected, Beta unselected

        val classicIds = vm.uiState.value.allCategories
            .filter { it.tag == ContentTag.CLASSIC }
            .map { it.id }
        val uniqueIds = vm.uiState.value.allCategories
            .filter { it.tag == ContentTag.UNIQUE }
            .map { it.id }

        vm.applyQuickFilter(ContentFilter.CLASSIC)
        assertTrue(classicIds.all { it in vm.uiState.value.selectedCategoryIds })
        assertTrue(uniqueIds.none { it in vm.uiState.value.selectedCategoryIds })
        assertTrue(alphaId in vm.uiState.value.selectedCategoryIds)
        assertFalse(betaId in vm.uiState.value.selectedCategoryIds)

        vm.applyQuickFilter(ContentFilter.UNIQUE)
        assertTrue(uniqueIds.all { it in vm.uiState.value.selectedCategoryIds })
        assertTrue(classicIds.none { it in vm.uiState.value.selectedCategoryIds })
        assertTrue(alphaId in vm.uiState.value.selectedCategoryIds)
        assertFalse(betaId in vm.uiState.value.selectedCategoryIds)

        vm.applyQuickFilter(ContentFilter.ALL)
        assertEquals(vm.uiState.value.allCategories.size, vm.uiState.value.selectedCategoryIds.size)
    }

    @Test
    fun switchModeSuppressesSwapPulseWhenOnlyOneCategorySelected() {
        val prefs = FakePreferencesRepository()
        val sound = CountingSoundPlayer()
        val vm = SayAThingViewModel(
            wordRepository = WordRepository(prefs),
            preferencesRepository = prefs,
            soundPlayer = sound,
            hapticPlayer = CountingHapticPlayer(),
        )

        val singleId = vm.uiState.value.allCategories.first().id
        vm.uiState.value.allCategories.forEach { cat ->
            if (cat.id != singleId) vm.toggleCategory(cat.id)
        }
        assertEquals(setOf(singleId), vm.uiState.value.selectedCategoryIds)

        // TURN mode with 1 category must not emit swap pulse or chime
        vm.selectSwitchMode(CategorySwitchMode.TURN)
        vm.startDuel()
        sound.playedEffects.clear()
        vm.onHalfPointerDown(DuelPlayer.PLAYER_1) // starts P2
        vm.onHalfPointerDown(DuelPlayer.PLAYER_2) // pass turn
        assertEquals(0, vm.uiState.value.categorySwapPulseToken)
        assertFalse(SoundEffect.CHIME in sound.playedEffects)

        // TIMED mode with 1 category must not emit swap pulse, chime, or progress
        vm.returnToSetup()
        vm.selectSwitchMode(CategorySwitchMode.TIMED)
        vm.startDuel()
        sound.playedEffects.clear()
        vm.onHalfPointerDown(DuelPlayer.PLAYER_1) // starts P2
        vm.onFrameTick(12_500L)
        assertEquals(0, vm.uiState.value.categorySwapPulseToken)
        assertEquals(0f, vm.timedSwitchProgress.floatValue, 0.0001f)
        assertFalse(SoundEffect.CHIME in sound.playedEffects)
    }
}
