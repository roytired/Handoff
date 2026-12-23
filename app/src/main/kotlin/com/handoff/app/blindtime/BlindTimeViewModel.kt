package com.handoff.app.blindtime

import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableLongState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.handoff.app.core.audio.HapticPattern
import com.handoff.app.core.audio.HapticPlayer
import com.handoff.app.core.audio.SoundEffect
import com.handoff.app.core.audio.SoundPlayer
import com.handoff.app.core.data.ContentTag
import com.handoff.app.core.data.PreferencesRepository
import com.handoff.app.core.data.WordRepository
import com.handoff.app.sayathing.CategoryQueue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

class BlindTimeViewModel(
    private val wordRepository: WordRepository,
    preferencesRepository: PreferencesRepository,
    private val soundPlayer: SoundPlayer,
    private val hapticPlayer: HapticPlayer,
) : ViewModel() {

    private val initialCategories = wordRepository.currentRapidFireCategories()

    private val _uiState = MutableStateFlow(
        BlindTimeUiState(
            allCategories = initialCategories,
            selectedBombCategoryIds = initialCategories.map { it.id }.toSet(),
        ),
    )
    val uiState: StateFlow<BlindTimeUiState> = _uiState.asStateFlow()

    // High-frequency split-state primitives (never placed in StateFlow)
    val blindStopElapsedMs: MutableLongState = mutableLongStateOf(0L)
    val blindStopClockAlpha: MutableFloatState = mutableFloatStateOf(1f)
    val bombRadarPulse: MutableFloatState = mutableFloatStateOf(0f)

    // Hidden Bomb timing state (never exposed to UI)
    private var bombTotalDurationMs: Long = 25_000L
    private var bombRemainingMs: Long = 25_000L
    private var bombSinceLastTickMs: Long = 0L
    private var bombCategoryQueue: CategoryQueue? = null
    private var bombCategoryPoolKey: List<String> = emptyList()

    init {
        preferencesRepository.preferences
            .onEach { prefs ->
                val updated = wordRepository.rapidFireCategoriesWithCustom(prefs.customCategories)
                _uiState.update { state ->
                    val oldCustomIds = state.allCategories
                        .filter { it.tag == ContentTag.CUSTOM }
                        .map { it.id }
                        .toSet()
                    val newCustomIds = updated
                        .filter { it.tag == ContentTag.CUSTOM }
                        .map { it.id }
                        .toSet()
                    val validIds = updated.map { it.id }.toSet()
                    val addedCustomIds = newCustomIds - oldCustomIds
                    val merged = ((state.selectedBombCategoryIds intersect validIds) + addedCustomIds)
                        .ifEmpty { validIds }
                    state.copy(
                        allCategories = updated,
                        selectedBombCategoryIds = merged,
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun selectMode(mode: BlindTimeMode) {
        if (_uiState.value.mode == mode) return
        soundPlayer.play(SoundEffect.CLICK, 0.75f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update {
            it.copy(
                mode = mode,
                blindStopPhase = BlindStopPhase.SETUP,
                bombPhase = BombPhase.SETUP,
            )
        }
    }

    // --- Blind Stop ---

    fun selectTargetSeconds(seconds: Int) {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { it.copy(targetSeconds = seconds) }
    }

    fun adjustPlayerCount(delta: Int) {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update {
            it.copy(
                playerCount = (it.playerCount + delta)
                    .coerceIn(BlindTimeEngine.MIN_PLAYERS, BlindTimeEngine.MAX_PLAYERS),
            )
        }
    }

    fun startBlindStopRound() {
        blindStopElapsedMs.longValue = 0L
        blindStopClockAlpha.floatValue = 1f
        soundPlayer.play(SoundEffect.CLICK)
        hapticPlayer.perform(HapticPattern.CLICK)
        _uiState.update {
            it.copy(
                blindStopPhase = BlindStopPhase.READY,
                currentPlayerNumber = 1,
                lastAttempt = null,
                attempts = emptyList(),
            )
        }
    }

    fun startBlindStopClock() {
        val state = _uiState.value
        if (state.mode != BlindTimeMode.BLIND_STOP || state.blindStopPhase != BlindStopPhase.READY) return
        blindStopElapsedMs.longValue = 0L
        blindStopClockAlpha.floatValue = 1f
        soundPlayer.play(SoundEffect.CLICK)
        hapticPlayer.perform(HapticPattern.CLICK)
        _uiState.update { it.copy(blindStopPhase = BlindStopPhase.RUNNING) }
    }

    fun onBlindStopFrameTick(deltaMs: Long) {
        if (_uiState.value.mode != BlindTimeMode.BLIND_STOP ||
            _uiState.value.blindStopPhase != BlindStopPhase.RUNNING
        ) {
            return
        }
        val safeDelta = deltaMs.coerceAtLeast(0L)
        val next = blindStopElapsedMs.longValue + safeDelta
        blindStopElapsedMs.longValue = next
        blindStopClockAlpha.floatValue = BlindTimeEngine.clockOpacity(next)
    }

    /**
     * Invoked instantaneously on pointer-down (awaitFirstDown) for zero-latency reflex stops.
     */
    fun onBlindStopPointerDown() {
        val state = _uiState.value
        if (state.mode != BlindTimeMode.BLIND_STOP || state.blindStopPhase != BlindStopPhase.RUNNING) return

        val stoppedMs = blindStopElapsedMs.longValue
        val targetMs = state.targetSeconds * 1000L
        val attempt = BlindStopAttempt(
            playerNumber = state.currentPlayerNumber,
            stoppedMs = stoppedMs,
            targetMs = targetMs,
        )
        soundPlayer.play(if (attempt.absDeltaMs <= 150L) SoundEffect.CHIME else SoundEffect.CLICK)
        hapticPlayer.perform(if (attempt.absDeltaMs <= 150L) HapticPattern.CHIME else HapticPattern.CLICK)

        _uiState.update {
            it.copy(
                blindStopPhase = BlindStopPhase.TURN_RESULT,
                lastAttempt = attempt,
                attempts = it.attempts + attempt,
            )
        }
    }

    fun nextBlindStopPlayer() {
        val state = _uiState.value
        if (state.mode != BlindTimeMode.BLIND_STOP || state.blindStopPhase != BlindStopPhase.TURN_RESULT) return
        if (state.isRoundComplete) {
            startBlindStopRound()
            return
        }
        blindStopElapsedMs.longValue = 0L
        blindStopClockAlpha.floatValue = 1f
        soundPlayer.play(SoundEffect.CLICK, 0.8f)
        hapticPlayer.perform(HapticPattern.CLICK)
        _uiState.update {
            it.copy(
                blindStopPhase = BlindStopPhase.READY,
                currentPlayerNumber = it.currentPlayerNumber + 1,
                lastAttempt = null,
            )
        }
    }

    fun returnToBlindStopSetup() {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { it.copy(blindStopPhase = BlindStopPhase.SETUP) }
    }

    // --- Bomb ---

    fun selectBombFilter(filter: BombCategoryFilter) {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { state ->
            val matching = when (filter) {
                BombCategoryFilter.ALL -> state.allCategories
                BombCategoryFilter.UNIQUE_ONLY -> state.allCategories.filter {
                    it.tag == ContentTag.UNIQUE || it.tag == ContentTag.CUSTOM
                }
            }
            state.copy(
                bombFilter = filter,
                selectedBombCategoryIds = matching.map { it.id }.toSet(),
            )
        }
    }

    fun toggleBombCategory(categoryId: String) {
        soundPlayer.play(SoundEffect.CLICK, 0.65f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { state ->
            val next = if (categoryId in state.selectedBombCategoryIds) {
                state.selectedBombCategoryIds - categoryId
            } else {
                state.selectedBombCategoryIds + categoryId
            }
            state.copy(selectedBombCategoryIds = next)
        }
    }

    fun startBombRound() {
        val state = _uiState.value
        val titles = state.allCategories
            .filter { it.id in state.selectedBombCategoryIds }
            .map { it.title }
        if (titles.isEmpty()) return

        val existing = bombCategoryQueue
        val queue = if (existing != null && bombCategoryPoolKey == titles) {
            existing
        } else {
            CategoryQueue(titles).also {
                bombCategoryQueue = it
                bombCategoryPoolKey = titles
            }
        }
        val activeCategory = queue.next()

        val duration = BlindTimeEngine.generateBombDurationMs()
        bombTotalDurationMs = duration
        bombRemainingMs = duration
        bombSinceLastTickMs = 0L
        bombRadarPulse.floatValue = 0f

        soundPlayer.play(SoundEffect.TICK)
        hapticPlayer.perform(HapticPattern.CLICK)
        _uiState.update {
            it.copy(
                bombPhase = BombPhase.LIVE,
                activeBombCategory = activeCategory,
                bombPassCount = 0,
            )
        }
    }

    fun onBombPassPointerDown() {
        if (_uiState.value.mode != BlindTimeMode.BOMB || _uiState.value.bombPhase != BombPhase.LIVE) return
        soundPlayer.play(SoundEffect.CLICK)
        hapticPlayer.perform(HapticPattern.CLICK)
        _uiState.update { it.copy(bombPassCount = it.bombPassCount + 1) }
    }

    fun onBombFrameTick(deltaMs: Long) {
        if (_uiState.value.mode != BlindTimeMode.BOMB || _uiState.value.bombPhase != BombPhase.LIVE) return
        val safeDelta = deltaMs.coerceAtLeast(0L)
        bombRemainingMs = (bombRemainingMs - safeDelta).coerceAtLeast(0L)
        if (bombRemainingMs == 0L) {
            soundPlayer.play(SoundEffect.BUZZER)
            hapticPlayer.perform(HapticPattern.BOOM_DOUBLE)
            _uiState.update { it.copy(bombPhase = BombPhase.BOOM) }
            return
        }

        val intervalMs = BlindTimeEngine.bombTickIntervalMs(bombRemainingMs, bombTotalDurationMs)
        bombSinceLastTickMs += safeDelta
        if (bombSinceLastTickMs >= intervalMs) {
            bombSinceLastTickMs %= intervalMs
            val urgent = BlindTimeEngine.isBombUrgentTick(bombRemainingMs, bombTotalDurationMs)
            soundPlayer.play(
                effect = if (urgent) SoundEffect.TICK_SHARP else SoundEffect.TICK,
                volume = if (urgent) 0.9f else 0.65f,
            )
            hapticPlayer.perform(HapticPattern.TICK)
        }
        bombRadarPulse.floatValue = (bombSinceLastTickMs.toFloat() / intervalMs.toFloat()).coerceIn(0f, 1f)
    }

    fun returnToBombSetup() {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { it.copy(bombPhase = BombPhase.SETUP) }
    }
}
