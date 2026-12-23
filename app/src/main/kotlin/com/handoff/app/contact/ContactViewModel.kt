package com.handoff.app.contact

import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.mutableLongStateOf
import androidx.lifecycle.ViewModel
import com.handoff.app.core.audio.HapticPattern
import com.handoff.app.core.audio.HapticPlayer
import com.handoff.app.core.audio.SoundEffect
import com.handoff.app.core.audio.SoundPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ContactViewModel(
    private val soundPlayer: SoundPlayer,
    private val hapticPlayer: HapticPlayer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ContactUiState())
    val uiState: StateFlow<ContactUiState> = _uiState.asStateFlow()

    // High-frequency 5-second Contact countdown state
    val contactRemainingMs: MutableLongState = mutableLongStateOf(ContactEngine.CONTACT_COUNTDOWN_MS)

    fun onDraftChanged(raw: String) {
        val sanitized = ContactEngine.sanitizeInput(raw)
        _uiState.update { it.copy(draftInput = sanitized) }
    }

    fun setDraftPeeking(peeking: Boolean) {
        _uiState.update { it.copy(isPeekingDraft = peeking) }
    }

    fun lockWord() {
        val word = ContactEngine.sanitizeInput(_uiState.value.draftInput)
        if (!ContactEngine.canLock(word)) return
        soundPlayer.play(SoundEffect.CHIME, 0.85f)
        hapticPlayer.perform(HapticPattern.CHIME)
        _uiState.update {
            it.copy(
                phase = ContactPhase.REVEAL,
                draftInput = "",
                isPeekingDraft = false,
                secretWord = word,
                revealedCount = 1,
                isPeekingFullWord = false,
                isContactCountdownOpen = false,
                showResetConfirmDialog = false,
            )
        }
    }

    fun setFullWordPeeking(peeking: Boolean) {
        if (_uiState.value.phase != ContactPhase.REVEAL) return
        if (peeking) {
            hapticPlayer.perform(HapticPattern.TICK)
        }
        _uiState.update { it.copy(isPeekingFullWord = peeking) }
    }

    fun revealNextLetter() {
        val state = _uiState.value
        if (state.phase != ContactPhase.REVEAL || state.isWordCompleted) return
        val nextCount = ContactEngine.revealNextCount(state.secretWord, state.revealedCount)
        val completed = ContactEngine.isWordCompleted(state.secretWord, nextCount)
        if (completed) {
            soundPlayer.play(SoundEffect.CHIME)
            hapticPlayer.perform(HapticPattern.CHIME)
        } else {
            soundPlayer.play(SoundEffect.CLICK)
            hapticPlayer.perform(HapticPattern.CLICK)
        }
        _uiState.update { it.copy(revealedCount = nextCount) }
    }

    fun startContactCountdown() {
        val state = _uiState.value
        if (state.phase != ContactPhase.REVEAL || state.isWordCompleted) return
        contactRemainingMs.longValue = ContactEngine.CONTACT_COUNTDOWN_MS
        soundPlayer.play(SoundEffect.TICK)
        hapticPlayer.perform(HapticPattern.CLICK)
        _uiState.update { it.copy(isContactCountdownOpen = true) }
    }

    fun onContactCountdownTick(deltaMs: Long) {
        if (!_uiState.value.isContactCountdownOpen) return
        val prev = contactRemainingMs.longValue
        if (prev <= 0L) return
        val next = (prev - deltaMs.coerceAtLeast(0L)).coerceAtLeast(0L)
        contactRemainingMs.longValue = next

        val prevSec = (prev - 1L).coerceAtLeast(0L) / 1000L
        val nextSec = (next - 1L).coerceAtLeast(0L) / 1000L
        if (next == 0L) {
            soundPlayer.play(SoundEffect.TICK_SHARP)
            hapticPlayer.perform(HapticPattern.THUD)
        } else if (nextSec < prevSec) {
            soundPlayer.play(SoundEffect.TICK, 0.85f)
            hapticPlayer.perform(HapticPattern.TICK)
        }
    }

    fun onContactBlocked() {
        if (!_uiState.value.isContactCountdownOpen) return
        soundPlayer.play(SoundEffect.THUD, 0.9f)
        hapticPlayer.perform(HapticPattern.THUD)
        _uiState.update { it.copy(isContactCountdownOpen = false) }
    }

    fun onContactMatched() {
        val state = _uiState.value
        if (state.phase != ContactPhase.REVEAL || !state.isContactCountdownOpen) return
        if (state.isWordCompleted) {
            _uiState.update { it.copy(isContactCountdownOpen = false) }
            return
        }
        val nextCount = ContactEngine.revealNextCount(state.secretWord, state.revealedCount)
        soundPlayer.play(SoundEffect.CHIME)
        hapticPlayer.perform(HapticPattern.CHIME)
        _uiState.update {
            it.copy(
                isContactCountdownOpen = false,
                revealedCount = nextCount,
            )
        }
    }

    fun requestReset() {
        if (_uiState.value.phase != ContactPhase.REVEAL) return
        _uiState.update { it.copy(showResetConfirmDialog = true) }
    }

    fun dismissResetDialog() {
        _uiState.update { it.copy(showResetConfirmDialog = false) }
    }

    fun startNewWord() {
        soundPlayer.play(SoundEffect.CLICK, 0.8f)
        hapticPlayer.perform(HapticPattern.CLICK)
        contactRemainingMs.longValue = ContactEngine.CONTACT_COUNTDOWN_MS
        _uiState.value = ContactUiState()
    }
}
