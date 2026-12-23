package com.handoff.app.sayathing

import com.handoff.app.core.data.ContentFilter
import com.handoff.app.core.data.RapidFireCategory

enum class SayAThingPhase {
    SETUP,
    ACTIVE,
    FINISHED,
}

data class SayAThingUiState(
    val phase: SayAThingPhase = SayAThingPhase.SETUP,
    val selectedTimeSeconds: Int = 30,
    val filter: ContentFilter = ContentFilter.ALL,
    val allCategories: List<RapidFireCategory> = emptyList(),
    val selectedCategoryIds: Set<String> = emptySet(),
    val switchModeEnabled: Boolean = false,
    val switchMode: CategorySwitchMode = CategorySwitchMode.THREE_TURNS,
    val activePlayer: DuelPlayer? = null,
    val isPaused: Boolean = false,
    val currentCategory: String = "",
    val completedPasses: Int = 0,
    val categorySwapPulseToken: Int = 0,
    val winner: DuelPlayer? = null,
    val showAddCustomDialog: Boolean = false,
) {
    val visibleCategories: List<RapidFireCategory>
        get() = when (filter) {
            ContentFilter.ALL -> allCategories
            ContentFilter.CLASSIC -> allCategories.filter {
                it.tag == com.handoff.app.core.data.ContentTag.CLASSIC ||
                    it.tag == com.handoff.app.core.data.ContentTag.CUSTOM
            }
            ContentFilter.UNIQUE -> allCategories.filter {
                it.tag == com.handoff.app.core.data.ContentTag.UNIQUE ||
                    it.tag == com.handoff.app.core.data.ContentTag.CUSTOM
            }
        }

    val canStart: Boolean
        get() = selectedCategoryIds.isNotEmpty()
}
