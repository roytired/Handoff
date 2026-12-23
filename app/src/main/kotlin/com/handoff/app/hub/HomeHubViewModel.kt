package com.handoff.app.hub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.handoff.app.core.audio.HapticPattern
import com.handoff.app.core.audio.HapticPlayer
import com.handoff.app.core.audio.SoundEffect
import com.handoff.app.core.audio.SoundPlayer
import com.handoff.app.core.data.PreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class HomeHubUiState(
    val isMuted: Boolean = false,
)

class HomeHubViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val soundPlayer: SoundPlayer,
    private val hapticPlayer: HapticPlayer,
) : ViewModel() {
    val uiState: StateFlow<HomeHubUiState> = preferencesRepository.preferences
        .map { HomeHubUiState(isMuted = it.isMuted) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HomeHubUiState(isMuted = preferencesRepository.preferences.value.isMuted),
        )

    fun toggleMute() {
        val nextMuted = !preferencesRepository.preferences.value.isMuted
        preferencesRepository.setMuted(nextMuted)
        soundPlayer.setMuted(nextMuted)
        hapticPlayer.setMuted(nextMuted)
        if (!nextMuted) {
            soundPlayer.play(SoundEffect.CLICK)
            hapticPlayer.perform(HapticPattern.CLICK)
        }
    }

    fun onTileTapped() {
        soundPlayer.play(SoundEffect.CLICK, volume = 0.85f)
        hapticPlayer.perform(HapticPattern.CLICK)
    }
}
