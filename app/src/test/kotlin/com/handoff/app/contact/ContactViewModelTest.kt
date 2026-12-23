package com.handoff.app.contact

import com.handoff.app.core.audio.HapticPattern
import com.handoff.app.core.audio.HapticPlayer
import com.handoff.app.core.audio.SoundEffect
import com.handoff.app.core.audio.SoundPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ContactViewModelTest {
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

    @Test
    fun doubleTappingContactMatchedOnlyRevealsOneLetter() {
        val vm = ContactViewModel(
            soundPlayer = CountingSoundPlayer(),
            hapticPlayer = CountingHapticPlayer(),
        )

        vm.onDraftChanged("PARADOX")
        vm.lockWord()
        assertEquals(1, vm.uiState.value.revealedCount)

        vm.startContactCountdown()
        vm.onContactMatched()
        vm.onContactMatched()

        assertFalse(vm.uiState.value.isContactCountdownOpen)
        assertEquals(2, vm.uiState.value.revealedCount)
    }

    @Test
    fun onContactBlockedIsNoOpWhenClosed() {
        val sound = CountingSoundPlayer()
        val haptic = CountingHapticPlayer()
        val vm = ContactViewModel(soundPlayer = sound, hapticPlayer = haptic)

        vm.onDraftChanged("PARADOX")
        vm.lockWord()
        val playsAfterLock = sound.playCount
        val hapticsAfterLock = haptic.performCount

        vm.onContactBlocked()

        assertEquals(playsAfterLock, sound.playCount)
        assertEquals(hapticsAfterLock, haptic.performCount)
        assertFalse(vm.uiState.value.isContactCountdownOpen)
    }
}
