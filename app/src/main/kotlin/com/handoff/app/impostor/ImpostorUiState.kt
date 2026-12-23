package com.handoff.app.impostor

import com.handoff.app.core.data.WordPack

enum class ImpostorPhase {
    SETUP,
    PASS_AND_PEEK,
    DISCUSS,
    REVEAL,
}

data class ImpostorUiState(
    val phase: ImpostorPhase = ImpostorPhase.SETUP,
    val playerCount: Int = 5,
    val impostorCount: Int = 1,
    val allPacks: List<WordPack> = emptyList(),
    val useAllRandomPacks: Boolean = true,
    val selectedPackIds: Set<String> = emptySet(),
    val categoryHintEnabled: Boolean = true,
    val round: ImpostorRound? = null,
    val currentPlayerIndex: Int = 0,
    val isPeeking: Boolean = false,
    val hasCurrentPlayerPeeked: Boolean = false,
    val isDiscussionRunning: Boolean = false,
) {
    val currentRole: ImpostorPlayerRole?
        get() = round?.roles?.getOrNull(currentPlayerIndex)

    val isLastPlayer: Boolean
        get() = round != null && currentPlayerIndex >= round.roles.lastIndex

    val canStartRound: Boolean
        get() = useAllRandomPacks || selectedPackIds.isNotEmpty()
}
