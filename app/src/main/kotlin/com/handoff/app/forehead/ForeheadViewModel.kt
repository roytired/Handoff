package com.handoff.app.forehead

import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.mutableLongStateOf
import androidx.lifecycle.ViewModel
import com.handoff.app.core.audio.HapticPattern
import com.handoff.app.core.audio.HapticPlayer
import com.handoff.app.core.audio.SoundEffect
import com.handoff.app.core.audio.SoundPlayer
import com.handoff.app.core.data.WordRepository
import com.handoff.app.core.timer.MonotonicClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class ForeheadViewModel(
    wordRepository: WordRepository,
    private val clock: MonotonicClock,
    private val soundPlayer: SoundPlayer,
    private val hapticPlayer: HapticPlayer,
) : ViewModel() {

    private val packs = wordRepository.foreheadPacks

    private val _uiState = MutableStateFlow(
        ForeheadUiState(
            allPacks = packs,
            selectedPackId = packs.firstOrNull()?.id.orEmpty(),
        ),
    )
    val uiState: StateFlow<ForeheadUiState> = _uiState.asStateFlow()

    val roundRemainingMs: MutableLongState = mutableLongStateOf(60_000L)

    private var countdownRemainingMs: Long = ForeheadEngine.COUNTDOWN_MS
    private var flashRemainingMs: Long = 0L
    private var deck: ForeheadDeck? = null
    private var deckPackId: String? = null
    private val tiltDetector = TiltDetector()

    fun selectPack(packId: String) {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { it.copy(selectedPackId = packId) }
    }

    fun selectDuration(seconds: Int) {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { it.copy(durationSeconds = seconds) }
    }

    fun startRound() {
        val state = _uiState.value
        val pack = state.selectedPack ?: return
        if (deck == null || deckPackId != pack.id) {
            deck = ForeheadDeck(pack.items)
            deckPackId = pack.id
        }
        tiltDetector.reset()
        countdownRemainingMs = ForeheadEngine.COUNTDOWN_MS
        flashRemainingMs = 0L
        roundRemainingMs.longValue = state.durationSeconds * 1000L

        soundPlayer.play(SoundEffect.TICK)
        hapticPlayer.perform(HapticPattern.CLICK)
        _uiState.update {
            it.copy(
                phase = ForeheadPhase.COUNTDOWN,
                countdownDigit = 3,
                currentPrompt = "",
                score = 0,
                activeFlash = null,
                recapItems = emptyList(),
            )
        }
    }

    fun onFrameTick(deltaMs: Long) {
        val state = _uiState.value
        when (state.phase) {
            ForeheadPhase.COUNTDOWN -> tickCountdown(deltaMs)
            ForeheadPhase.ACTIVE -> tickActiveRound(deltaMs)
            ForeheadPhase.SETUP, ForeheadPhase.RECAP -> Unit
        }
    }

    private fun tickCountdown(deltaMs: Long) {
        val safeDelta = deltaMs.coerceAtLeast(0L)
        val prevDigit = ForeheadEngine.countdownDigit(countdownRemainingMs)
        countdownRemainingMs = (countdownRemainingMs - safeDelta).coerceAtLeast(0L)
        if (countdownRemainingMs == 0L) {
            tiltDetector.reset()
            val firstPrompt = deck?.next().orEmpty()
            soundPlayer.play(SoundEffect.CHIME)
            hapticPlayer.perform(HapticPattern.CHIME)
            _uiState.update {
                it.copy(
                    phase = ForeheadPhase.ACTIVE,
                    currentPrompt = firstPrompt,
                    activeFlash = null,
                )
            }
            return
        }
        val nextDigit = ForeheadEngine.countdownDigit(countdownRemainingMs)
        if (nextDigit != prevDigit) {
            soundPlayer.play(SoundEffect.TICK, 0.85f)
            hapticPlayer.perform(HapticPattern.TICK)
            _uiState.update { it.copy(countdownDigit = nextDigit) }
        }
    }

    private fun tickActiveRound(deltaMs: Long) {
        val safeDelta = deltaMs.coerceAtLeast(0L)
        if (flashRemainingMs > 0L) {
            flashRemainingMs = (flashRemainingMs - safeDelta).coerceAtLeast(0L)
            if (flashRemainingMs == 0L && _uiState.value.activeFlash != null) {
                val nextPrompt = deck?.next().orEmpty()
                _uiState.update {
                    it.copy(
                        activeFlash = null,
                        currentPrompt = nextPrompt,
                    )
                }
            }
        }

        val prev = roundRemainingMs.longValue
        val next = (prev - safeDelta).coerceAtLeast(0L)
        roundRemainingMs.longValue = next

        val prevSec = (prev - 1L).coerceAtLeast(0L) / 1000L
        val nextSec = (next - 1L).coerceAtLeast(0L) / 1000L
        if (next == 0L) {
            soundPlayer.play(SoundEffect.BUZZER)
            hapticPlayer.perform(HapticPattern.BOOM_DOUBLE)
            _uiState.update {
                it.copy(
                    phase = ForeheadPhase.RECAP,
                    activeFlash = null,
                )
            }
        } else if (next < 10_000L && nextSec < prevSec) {
            soundPlayer.play(SoundEffect.TICK_SHARP, 0.85f)
            hapticPlayer.perform(HapticPattern.TICK)
        }
    }

    fun onGravityZSample(z: Float) {
        val state = _uiState.value
        if (state.phase != ForeheadPhase.ACTIVE || state.activeFlash != null) return
        val action = tiltDetector.onGravityZ(z, clock.elapsedRealtimeMs()) ?: return
        triggerAction(action)
    }

    fun triggerAction(action: TiltAction) {
        val state = _uiState.value
        if (state.phase != ForeheadPhase.ACTIVE || state.activeFlash != null) return
        val prompt = state.currentPrompt
        val outcome = when (action) {
            TiltAction.GOT_IT -> {
                soundPlayer.play(SoundEffect.CHIME)
                hapticPlayer.perform(HapticPattern.CHIME)
                ForeheadOutcome.GOT_IT
            }
            TiltAction.PASS -> {
                soundPlayer.play(SoundEffect.THUD)
                hapticPlayer.perform(HapticPattern.THUD)
                ForeheadOutcome.PASSED
            }
        }
        flashRemainingMs = ForeheadEngine.FLASH_DURATION_MS
        _uiState.update {
            it.copy(
                score = if (action == TiltAction.GOT_IT) it.score + 1 else it.score,
                activeFlash = action,
                recapItems = it.recapItems + ForeheadRecapItem(prompt = prompt, outcome = outcome),
            )
        }
    }

    fun abortToPacks() {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update {
            it.copy(
                phase = ForeheadPhase.SETUP,
                activeFlash = null,
            )
        }
    }
}
