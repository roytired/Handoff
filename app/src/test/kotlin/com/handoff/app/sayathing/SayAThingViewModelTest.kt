package com.handoff.app.sayathing

import com.handoff.app.core.FakePreferencesRepository
import com.handoff.app.core.audio.HapticPattern
import com.handoff.app.core.audio.HapticPlayer
import com.handoff.app.core.audio.SoundEffect
import com.handoff.app.core.audio.SoundPlayer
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
        override fun play(effect: SoundEffect, volume: Float) {
            playCount++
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
}
