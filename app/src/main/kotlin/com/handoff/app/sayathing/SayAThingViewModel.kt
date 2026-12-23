package com.handoff.app.sayathing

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
import com.handoff.app.core.data.ContentFilter
import com.handoff.app.core.data.ContentTag
import com.handoff.app.core.data.PreferencesRepository
import com.handoff.app.core.data.WordRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update

class SayAThingViewModel(
    private val wordRepository: WordRepository,
    private val preferencesRepository: PreferencesRepository,
    private val soundPlayer: SoundPlayer,
    private val hapticPlayer: HapticPlayer,
) : ViewModel() {

    private val initialCategories = wordRepository.currentRapidFireCategories()

    private val _uiState = MutableStateFlow(
        SayAThingUiState(
            allCategories = initialCategories,
            selectedCategoryIds = initialCategories.map { it.id }.toSet(),
        ),
    )
    val uiState: StateFlow<SayAThingUiState> = _uiState.asStateFlow()

    // High-frequency split-state primitives (read only in leaf timer text / draw-phase canvas)
    val p1RemainingMs: MutableLongState = mutableLongStateOf(30_000L)
    val p2RemainingMs: MutableLongState = mutableLongStateOf(30_000L)
    val timedSwitchProgress: MutableFloatState = mutableFloatStateOf(0f)

    private var categoryQueue: CategoryQueue? = null
    private var timedSwitchElapsedMs: Long = 0L

    init {
        preferencesRepository.preferences
            .onEach { prefs ->
                val updatedList = wordRepository.rapidFireCategoriesWithCustom(prefs.customCategories)
                _uiState.update { state ->
                    val oldCustomIds = state.allCategories
                        .filter { it.tag == ContentTag.CUSTOM }
                        .map { it.id }
                        .toSet()
                    val newCustomIds = updatedList
                        .filter { it.tag == ContentTag.CUSTOM }
                        .map { it.id }
                        .toSet()
                    val validIds = updatedList.map { it.id }.toSet()
                    val addedCustomIds = newCustomIds - oldCustomIds
                    val mergedSelection = (state.selectedCategoryIds intersect validIds) + addedCustomIds
                    state.copy(
                        allCategories = updatedList,
                        selectedCategoryIds = mergedSelection.ifEmpty { validIds },
                    )
                }
            }
            .launchIn(viewModelScope)
    }

    fun selectTime(seconds: Int) {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { it.copy(selectedTimeSeconds = seconds) }
    }

    fun applyQuickFilter(filter: ContentFilter) {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { state ->
            val selectedIds = when (filter) {
                ContentFilter.ALL -> state.allCategories.map { it.id }.toSet()
                ContentFilter.CLASSIC -> {
                    val classicIds = state.allCategories
                        .filter { it.tag == ContentTag.CLASSIC }
                        .map { it.id }
                    val preservedCustomIds = state.allCategories
                        .filter { it.tag == ContentTag.CUSTOM && it.id in state.selectedCategoryIds }
                        .map { it.id }
                    (classicIds + preservedCustomIds).toSet()
                }
                ContentFilter.UNIQUE -> {
                    val uniqueIds = state.allCategories
                        .filter { it.tag == ContentTag.UNIQUE }
                        .map { it.id }
                    val preservedCustomIds = state.allCategories
                        .filter { it.tag == ContentTag.CUSTOM && it.id in state.selectedCategoryIds }
                        .map { it.id }
                    (uniqueIds + preservedCustomIds).toSet()
                }
            }
            state.copy(
                filter = filter,
                selectedCategoryIds = selectedIds,
            )
        }
    }

    fun toggleCategory(categoryId: String) {
        soundPlayer.play(SoundEffect.CLICK, 0.65f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { state ->
            val next = if (categoryId in state.selectedCategoryIds) {
                state.selectedCategoryIds - categoryId
            } else {
                state.selectedCategoryIds + categoryId
            }
            state.copy(selectedCategoryIds = next)
        }
    }

    fun toggleSwitchModeEnabled(enabled: Boolean) {
        soundPlayer.play(SoundEffect.CLICK, 0.75f)
        hapticPlayer.perform(HapticPattern.CLICK)
        _uiState.update { it.copy(switchModeEnabled = enabled) }
    }

    fun selectSwitchMode(mode: CategorySwitchMode) {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { it.copy(switchMode = mode, switchModeEnabled = true) }
    }

    fun openAddCustomDialog() {
        _uiState.update { it.copy(showAddCustomDialog = true) }
    }

    fun dismissAddCustomDialog() {
        _uiState.update { it.copy(showAddCustomDialog = false) }
    }

    fun addCustomCategory(name: String): Boolean {
        val added = wordRepository.addCustomCategory(name)
        if (added) {
            soundPlayer.play(SoundEffect.CHIME, 0.8f)
            hapticPlayer.perform(HapticPattern.CLICK)
            _uiState.update { it.copy(showAddCustomDialog = false) }
        }
        return added
    }

    fun removeCustomCategory(title: String) {
        wordRepository.removeCustomCategory(title)
    }

    fun startDuel() {
        val state = _uiState.value
        val chosenTitles = state.allCategories
            .filter { it.id in state.selectedCategoryIds }
            .map { it.title }
        if (chosenTitles.isEmpty()) return

        val queue = CategoryQueue(chosenTitles)
        categoryQueue = queue
        val firstCategory = queue.next()
        val initialMs = state.selectedTimeSeconds * 1000L
        p1RemainingMs.longValue = initialMs
        p2RemainingMs.longValue = initialMs
        timedSwitchElapsedMs = 0L
        timedSwitchProgress.floatValue = 0f

        soundPlayer.play(SoundEffect.CLICK)
        hapticPlayer.perform(HapticPattern.CLICK)

        _uiState.update {
            it.copy(
                phase = SayAThingPhase.ACTIVE,
                activePlayer = null,
                isPaused = false,
                currentCategory = firstCategory,
                completedPasses = 0,
                categorySwapPulseToken = 0,
                winner = null,
            )
        }
    }

    /**
     * Pointer-down handler on either player's half.
     * - When both clocks are paused at duel start (activePlayer == null):
     *   tapping either half immediately starts the opponent's clock.
     * - During play: only the currently active player's half accepts taps.
     */
    fun onHalfPointerDown(tappedPlayer: DuelPlayer) {
        val state = _uiState.value
        if (state.phase != SayAThingPhase.ACTIVE || state.isPaused) return

        val currentActive = state.activePlayer
        if (currentActive == null) {
            soundPlayer.play(SoundEffect.CLICK)
            hapticPlayer.perform(HapticPattern.CLICK)
            _uiState.update {
                it.copy(activePlayer = tappedPlayer.opponent())
            }
            return
        }

        if (currentActive != tappedPlayer) return

        val nextPasses = state.completedPasses + 1
        val shouldSwap = categoryQueue?.canSwitch == true &&
            SayAThingEngine.shouldSwapOnPass(
                switchEnabled = state.switchModeEnabled,
                switchMode = state.switchMode,
                completedPassesAfterTap = nextPasses,
            )

        if (shouldSwap) {
            val nextCategory = categoryQueue?.next() ?: state.currentCategory
            soundPlayer.play(SoundEffect.CHIME, 0.9f)
            hapticPlayer.perform(HapticPattern.CHIME)
            _uiState.update {
                it.copy(
                    activePlayer = currentActive.opponent(),
                    completedPasses = nextPasses,
                    currentCategory = nextCategory,
                    categorySwapPulseToken = it.categorySwapPulseToken + 1,
                )
            }
        } else {
            soundPlayer.play(SoundEffect.CLICK)
            hapticPlayer.perform(HapticPattern.CLICK)
            _uiState.update {
                it.copy(
                    activePlayer = currentActive.opponent(),
                    completedPasses = nextPasses,
                )
            }
        }
    }

    fun onFrameTick(deltaMs: Long) {
        val state = _uiState.value
        if (state.phase != SayAThingPhase.ACTIVE || state.isPaused) return
        val active = state.activePlayer ?: return

        val activeClock = when (active) {
            DuelPlayer.PLAYER_1 -> p1RemainingMs
            DuelPlayer.PLAYER_2 -> p2RemainingMs
        }
        val clockResult = SayAThingEngine.advancePlayerClock(activeClock.longValue, deltaMs)
        activeClock.longValue = clockResult.newRemainingMs

        if (clockResult.timedOut) {
            soundPlayer.play(SoundEffect.BUZZER)
            hapticPlayer.perform(HapticPattern.BOOM_DOUBLE)
            _uiState.update {
                it.copy(
                    phase = SayAThingPhase.FINISHED,
                    winner = active.opponent(),
                    isPaused = false,
                )
            }
            return
        }

        if (clockResult.crossedLowTimeSecond) {
            soundPlayer.play(SoundEffect.TICK_SHARP, 0.85f)
            hapticPlayer.perform(HapticPattern.TICK)
        }

        if (state.switchModeEnabled &&
            state.switchMode == CategorySwitchMode.TIMED &&
            categoryQueue?.canSwitch == true
        ) {
            val timedResult = SayAThingEngine.advanceTimedSwitch(timedSwitchElapsedMs, deltaMs)
            timedSwitchElapsedMs = timedResult.elapsedInCycleMs
            timedSwitchProgress.floatValue = timedResult.progress
            if (timedResult.shouldSwapCategory) {
                val nextCategory = categoryQueue?.next() ?: state.currentCategory
                soundPlayer.play(SoundEffect.CHIME, 0.9f)
                hapticPlayer.perform(HapticPattern.CHIME)
                _uiState.update {
                    it.copy(
                        currentCategory = nextCategory,
                        categorySwapPulseToken = it.categorySwapPulseToken + 1,
                    )
                }
            }
        }
    }

    fun pauseDuel() {
        val state = _uiState.value
        if (state.phase != SayAThingPhase.ACTIVE || state.isPaused) return
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update { it.copy(isPaused = true) }
    }

    fun resumeDuel() {
        val state = _uiState.value
        if (state.phase != SayAThingPhase.ACTIVE || !state.isPaused) return
        soundPlayer.play(SoundEffect.CLICK, 0.8f)
        hapticPlayer.perform(HapticPattern.CLICK)
        _uiState.update { it.copy(isPaused = false) }
    }

    fun rematch() {
        startDuel()
    }

    fun returnToSetup() {
        soundPlayer.play(SoundEffect.CLICK, 0.7f)
        hapticPlayer.perform(HapticPattern.TICK)
        _uiState.update {
            it.copy(
                phase = SayAThingPhase.SETUP,
                activePlayer = null,
                isPaused = false,
                winner = null,
            )
        }
    }
}
