package com.handoff.app.spectrum

import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.lifecycle.ViewModel
import com.handoff.app.core.audio.HapticPattern
import com.handoff.app.core.audio.HapticPlayer
import com.handoff.app.core.audio.SoundEffect
import com.handoff.app.core.audio.SoundPlayer
import com.handoff.app.core.data.ContentFilter
import com.handoff.app.core.data.WordRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SpectrumViewModel(
    private val wordRepository: WordRepository,
    private val soundPlayer: SoundPlayer,
    private val hapticPlayer: HapticPlayer,
) : ViewModel() {

    private var pairQueue = SpectrumPairQueue(wordRepository.filterSpectrumPairs(ContentFilter.ALL))

    private val _uiState = MutableStateFlow(
        SpectrumUiState(
            phase = SpectrumPhase.CLUE_PEEK,
            filter = ContentFilter.ALL,
            currentPair = pairQueue.next(),
            targetAngleDeg = SpectrumEngine.generateTargetAngleDeg(),
        ),
    )
    val uiState: StateFlow<SpectrumUiState> = _uiState.asStateFlow()

    // High-frequency draggable needle angle (read ONLY inside SpectrumDialCanvas)
    val needleAngleDeg: MutableFloatState = mutableFloatStateOf(90f)
    private var lastDetentStep: Int = SpectrumEngine.detentStep(90f)

    fun selectFilter(filter: ContentFilter) {
        if (_uiState.value.filter == filter) return
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        pairQueue = SpectrumPairQueue(wordRepository.filterSpectrumPairs(filter))
        needleAngleDeg.floatValue = 90f
        lastDetentStep = SpectrumEngine.detentStep(90f)
        _uiState.update {
            it.copy(
                filter = filter,
                phase = SpectrumPhase.CLUE_PEEK,
                currentPair = pairQueue.next(),
                targetAngleDeg = SpectrumEngine.generateTargetAngleDeg(),
                lastAwardedPoints = 0,
            )
        }
    }

    fun selectActiveTeam(team: SpectrumTeam) {
        soundPlayer.play(SoundEffect.CLICK, 0.65f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { it.copy(activeTeam = team) }
    }

    fun resetScores() {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { it.copy(teamAScore = 0, teamBScore = 0) }
    }

    fun hideAndPass() {
        if (_uiState.value.phase != SpectrumPhase.CLUE_PEEK) return
        needleAngleDeg.floatValue = 90f
        lastDetentStep = SpectrumEngine.detentStep(90f)
        soundPlayer.play(SoundEffect.CLICK)
        hapticPlayer.perform(HapticPattern.CLICK)
        _uiState.update { it.copy(phase = SpectrumPhase.GROUP_GUESS) }
    }

    fun onNeedleDragAngle(angleDeg: Float) {
        if (_uiState.value.phase != SpectrumPhase.GROUP_GUESS) return
        val clamped = angleDeg.coerceIn(SpectrumEngine.MIN_ANGLE_DEG, SpectrumEngine.MAX_ANGLE_DEG)
        needleAngleDeg.floatValue = clamped
        val detent = SpectrumEngine.detentStep(clamped)
        if (detent != lastDetentStep) {
            lastDetentStep = detent
            hapticPlayer.perform(HapticPattern.DIAL_DETENT)
            soundPlayer.play(SoundEffect.TICK, volume = 0.28f)
        }
    }

    fun revealTarget() {
        val state = _uiState.value
        if (state.phase != SpectrumPhase.GROUP_GUESS) return
        val pts = SpectrumEngine.scoreGuess(
            targetAngleDeg = state.targetAngleDeg,
            guessAngleDeg = needleAngleDeg.floatValue,
        )
        if (pts >= 3) {
            soundPlayer.play(SoundEffect.CHIME)
            hapticPlayer.perform(HapticPattern.CHIME)
        } else if (pts == 2) {
            soundPlayer.play(SoundEffect.CLICK)
            hapticPlayer.perform(HapticPattern.CLICK)
        } else {
            soundPlayer.play(SoundEffect.THUD)
            hapticPlayer.perform(HapticPattern.THUD)
        }

        _uiState.update {
            it.copy(
                phase = SpectrumPhase.REVEAL,
                lastAwardedPoints = pts,
                teamAScore = if (it.activeTeam == SpectrumTeam.TEAM_A) it.teamAScore + pts else it.teamAScore,
                teamBScore = if (it.activeTeam == SpectrumTeam.TEAM_B) it.teamBScore + pts else it.teamBScore,
            )
        }
    }

    fun nextCard() {
        if (_uiState.value.phase != SpectrumPhase.REVEAL) return
        soundPlayer.play(SoundEffect.CLICK)
        hapticPlayer.perform(HapticPattern.CLICK)
        needleAngleDeg.floatValue = 90f
        lastDetentStep = SpectrumEngine.detentStep(90f)
        _uiState.update {
            it.copy(
                phase = SpectrumPhase.CLUE_PEEK,
                currentPair = pairQueue.next(),
                targetAngleDeg = SpectrumEngine.generateTargetAngleDeg(),
                lastAwardedPoints = 0,
                activeTeam = it.activeTeam.other(),
            )
        }
    }
}
