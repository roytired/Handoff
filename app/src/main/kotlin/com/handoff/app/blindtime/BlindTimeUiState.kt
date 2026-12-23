package com.handoff.app.blindtime

import com.handoff.app.core.data.ContentTag
import com.handoff.app.core.data.RapidFireCategory

enum class BlindStopPhase {
    SETUP,
    READY,
    RUNNING,
    TURN_RESULT,
}

enum class BombPhase {
    SETUP,
    LIVE,
    BOOM,
}

enum class BombCategoryFilter {
    ALL,
    UNIQUE_ONLY,
}

data class BlindTimeUiState(
    val mode: BlindTimeMode = BlindTimeMode.BLIND_STOP,
    // Blind Stop state
    val blindStopPhase: BlindStopPhase = BlindStopPhase.SETUP,
    val targetSeconds: Int = 10,
    val playerCount: Int = 3,
    val currentPlayerNumber: Int = 1,
    val lastAttempt: BlindStopAttempt? = null,
    val attempts: List<BlindStopAttempt> = emptyList(),
    // Bomb state
    val bombPhase: BombPhase = BombPhase.SETUP,
    val bombFilter: BombCategoryFilter = BombCategoryFilter.ALL,
    val allCategories: List<RapidFireCategory> = emptyList(),
    val selectedBombCategoryIds: Set<String> = emptySet(),
    val activeBombCategory: String = "",
    val bombPassCount: Int = 0,
) {
    val rankedAttempts: List<BlindStopAttempt>
        get() = BlindTimeEngine.rankAttempts(attempts)

    val isRoundComplete: Boolean
        get() = attempts.size >= playerCount

    val visibleBombCategories: List<RapidFireCategory>
        get() = when (bombFilter) {
            BombCategoryFilter.ALL -> allCategories
            BombCategoryFilter.UNIQUE_ONLY -> allCategories.filter {
                it.tag == ContentTag.UNIQUE || it.tag == ContentTag.CUSTOM
            }
        }

    val canStartBomb: Boolean
        get() = selectedBombCategoryIds.isNotEmpty()

    val isActiveGameplay: Boolean
        get() = (mode == BlindTimeMode.BLIND_STOP && blindStopPhase == BlindStopPhase.RUNNING) ||
            (mode == BlindTimeMode.BOMB && bombPhase == BombPhase.LIVE)
}
