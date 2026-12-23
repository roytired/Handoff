package com.handoff.app.spectrum

import com.handoff.app.core.data.ContentFilter
import com.handoff.app.core.data.SpectrumPair

enum class SpectrumPhase {
    CLUE_PEEK,
    GROUP_GUESS,
    REVEAL,
}

enum class SpectrumTeam {
    TEAM_A,
    TEAM_B,
    ;

    fun other(): SpectrumTeam = if (this == TEAM_A) TEAM_B else TEAM_A
}

data class SpectrumUiState(
    val phase: SpectrumPhase = SpectrumPhase.CLUE_PEEK,
    val filter: ContentFilter = ContentFilter.ALL,
    val currentPair: SpectrumPair? = null,
    val targetAngleDeg: Float = 90f,
    val lastAwardedPoints: Int = 0,
    val activeTeam: SpectrumTeam = SpectrumTeam.TEAM_A,
    val teamAScore: Int = 0,
    val teamBScore: Int = 0,
)
