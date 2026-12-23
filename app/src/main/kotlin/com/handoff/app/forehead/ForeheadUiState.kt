package com.handoff.app.forehead

import com.handoff.app.core.data.WordPack

enum class ForeheadPhase {
    SETUP,
    COUNTDOWN,
    ACTIVE,
    RECAP,
}

data class ForeheadUiState(
    val phase: ForeheadPhase = ForeheadPhase.SETUP,
    val allPacks: List<WordPack> = emptyList(),
    val selectedPackId: String = "",
    val durationSeconds: Int = 60,
    val countdownDigit: Int = 3,
    val currentPrompt: String = "",
    val score: Int = 0,
    val activeFlash: TiltAction? = null,
    val recapItems: List<ForeheadRecapItem> = emptyList(),
) {
    val selectedPack: WordPack?
        get() = allPacks.firstOrNull { it.id == selectedPackId }

    val isLandscapeGameplay: Boolean
        get() = phase == ForeheadPhase.COUNTDOWN || phase == ForeheadPhase.ACTIVE
}
