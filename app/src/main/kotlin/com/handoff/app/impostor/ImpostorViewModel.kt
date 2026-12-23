package com.handoff.app.impostor

import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.mutableLongStateOf
import androidx.lifecycle.ViewModel
import com.handoff.app.core.audio.HapticPattern
import com.handoff.app.core.audio.HapticPlayer
import com.handoff.app.core.audio.SoundEffect
import com.handoff.app.core.audio.SoundPlayer
import com.handoff.app.core.data.WordRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ImpostorViewModel(
    private val wordRepository: WordRepository,
    private val soundPlayer: SoundPlayer,
    private val hapticPlayer: HapticPlayer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ImpostorUiState(
            allPacks = wordRepository.impostorPacks,
            useAllRandomPacks = true,
            selectedPackIds = emptySet(),
        ),
    )
    val uiState: StateFlow<ImpostorUiState> = _uiState.asStateFlow()

    val discussionRemainingMs: MutableLongState =
        mutableLongStateOf(ImpostorEngine.DEFAULT_DISCUSSION_MS)

    private var lastSecretWord: String? = null

    fun adjustPlayerCount(delta: Int) {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { state ->
            val nextPlayers = (state.playerCount + delta)
                .coerceIn(ImpostorEngine.MIN_PLAYERS, ImpostorEngine.MAX_PLAYERS)
            val clampedImpostors = ImpostorEngine.clampImpostorCount(nextPlayers, state.impostorCount)
            state.copy(playerCount = nextPlayers, impostorCount = clampedImpostors)
        }
    }

    fun adjustImpostorCount(delta: Int) {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { state ->
            val nextImpostors = ImpostorEngine.clampImpostorCount(
                playerCount = state.playerCount,
                requestedImpostors = state.impostorCount + delta,
            )
            state.copy(impostorCount = nextImpostors)
        }
    }

    fun selectAllRandomPacks() {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { it.copy(useAllRandomPacks = true, selectedPackIds = emptySet()) }
    }

    fun togglePack(packId: String) {
        soundPlayer.play(SoundEffect.CLICK, 0.65f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { state ->
            val next = if (packId in state.selectedPackIds) {
                state.selectedPackIds - packId
            } else {
                state.selectedPackIds + packId
            }
            state.copy(
                useAllRandomPacks = next.isEmpty(),
                selectedPackIds = next,
            )
        }
    }

    fun toggleCategoryHint(enabled: Boolean) {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { it.copy(categoryHintEnabled = enabled) }
    }

    fun startRound() {
        val state = _uiState.value
        val candidatePacks = if (state.useAllRandomPacks || state.selectedPackIds.isEmpty()) {
            state.allPacks
        } else {
            state.allPacks.filter { it.id in state.selectedPackIds }
        }
        if (candidatePacks.isEmpty()) return

        val round = ImpostorEngine.createRound(
            playerCount = state.playerCount,
            impostorCount = state.impostorCount,
            candidatePacks = candidatePacks,
            categoryHintEnabled = state.categoryHintEnabled,
            previousWord = lastSecretWord,
        )
        lastSecretWord = round.secretWord
        discussionRemainingMs.longValue = ImpostorEngine.DEFAULT_DISCUSSION_MS

        soundPlayer.play(SoundEffect.CLICK)
        hapticPlayer.perform(HapticPattern.CLICK)
        _uiState.update {
            it.copy(
                phase = ImpostorPhase.PASS_AND_PEEK,
                round = round,
                currentPlayerIndex = 0,
                isPeeking = false,
                hasCurrentPlayerPeeked = false,
                isDiscussionRunning = false,
            )
        }
    }

    fun onPeekStart() {
        if (_uiState.value.phase != ImpostorPhase.PASS_AND_PEEK) return
        soundPlayer.play(SoundEffect.TICK, 0.75f)
        hapticPlayer.perform(HapticPattern.CLICK)
        _uiState.update {
            it.copy(
                isPeeking = true,
                hasCurrentPlayerPeeked = true,
            )
        }
    }

    fun onPeekEnd() {
        if (_uiState.value.isPeeking) {
            _uiState.update { it.copy(isPeeking = false) }
        }
    }

    fun advanceToNextPlayer() {
        val state = _uiState.value
        val round = state.round ?: return
        if (state.phase != ImpostorPhase.PASS_AND_PEEK || !state.hasCurrentPlayerPeeked || state.isPeeking) return

        soundPlayer.play(SoundEffect.CLICK)
        hapticPlayer.perform(HapticPattern.CLICK)
        if (state.currentPlayerIndex < round.roles.lastIndex) {
            _uiState.update {
                it.copy(
                    currentPlayerIndex = it.currentPlayerIndex + 1,
                    isPeeking = false,
                    hasCurrentPlayerPeeked = false,
                )
            }
        } else {
            discussionRemainingMs.longValue = ImpostorEngine.DEFAULT_DISCUSSION_MS
            _uiState.update {
                it.copy(
                    phase = ImpostorPhase.DISCUSS,
                    isPeeking = false,
                    isDiscussionRunning = true,
                )
            }
        }
    }

    fun toggleDiscussionTimer() {
        if (_uiState.value.phase != ImpostorPhase.DISCUSS) return
        if (discussionRemainingMs.longValue <= 0L) {
            discussionRemainingMs.longValue = ImpostorEngine.DEFAULT_DISCUSSION_MS
        }
        soundPlayer.play(SoundEffect.CLICK, 0.75f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { it.copy(isDiscussionRunning = !it.isDiscussionRunning) }
    }

    fun resetDiscussionTimer() {
        if (_uiState.value.phase != ImpostorPhase.DISCUSS) return
        soundPlayer.play(SoundEffect.CLICK, 0.75f)
        hapticPlayer.perform(HapticPattern.TICK)
        discussionRemainingMs.longValue = ImpostorEngine.DEFAULT_DISCUSSION_MS
        _uiState.update { it.copy(isDiscussionRunning = true) }
    }

    fun onDiscussionFrameTick(deltaMs: Long) {
        val state = _uiState.value
        if (state.phase != ImpostorPhase.DISCUSS || !state.isDiscussionRunning) return
        val prev = discussionRemainingMs.longValue
        if (prev <= 0L) return
        val next = (prev - deltaMs.coerceAtLeast(0L)).coerceAtLeast(0L)
        discussionRemainingMs.longValue = next

        val prevSec = (prev - 1L).coerceAtLeast(0L) / 1000L
        val nextSec = (next - 1L).coerceAtLeast(0L) / 1000L
        if (next == 0L) {
            soundPlayer.play(SoundEffect.BUZZER)
            hapticPlayer.perform(HapticPattern.BOOM_DOUBLE)
            _uiState.update { it.copy(isDiscussionRunning = false) }
        } else if (next < 10_000L && nextSec < prevSec) {
            soundPlayer.play(SoundEffect.TICK_SHARP, 0.85f)
            hapticPlayer.perform(HapticPattern.TICK)
        }
    }

    fun revealImpostor() {
        if (_uiState.value.phase != ImpostorPhase.DISCUSS) return
        soundPlayer.play(SoundEffect.CHIME)
        hapticPlayer.perform(HapticPattern.CHIME)
        _uiState.update {
            it.copy(
                phase = ImpostorPhase.REVEAL,
                isDiscussionRunning = false,
            )
        }
    }

    fun playAgain() {
        startRound()
    }

    fun returnToSetup() {
        soundPlayer.play(SoundEffect.CLICK, 0.75f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update {
            it.copy(
                phase = ImpostorPhase.SETUP,
                isDiscussionRunning = false,
                isPeeking = false,
            )
        }
    }
}
