package com.handoff.app.spectrum

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.handoff.app.core.data.ContentFilter
import com.handoff.app.core.data.ContentTag
import com.handoff.app.core.data.SpectrumPair
import com.handoff.app.core.theme.HandoffColors
import com.handoff.app.core.theme.HandoffMonoStyles
import com.handoff.app.core.theme.HandoffShapes
import com.handoff.app.core.theme.HandoffTheme
import com.handoff.app.core.ui.HairlineCard
import com.handoff.app.core.ui.HandoffAccentButton
import com.handoff.app.core.ui.HandoffChip
import com.handoff.app.core.ui.HandoffIconButton
import com.handoff.app.core.ui.HandoffIcons
import com.handoff.app.core.ui.HandoffTopBar
import com.handoff.app.core.ui.KeepScreenOnEffect

@Composable
fun SpectrumScreen(
    viewModel: SpectrumViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    KeepScreenOnEffect(enabled = true)

    SpectrumContent(
        uiState = uiState,
        needleAngleProvider = { viewModel.needleAngleDeg.floatValue },
        onBack = onBack,
        onSelectFilter = viewModel::selectFilter,
        onSelectActiveTeam = viewModel::selectActiveTeam,
        onResetScores = viewModel::resetScores,
        onHideAndPass = viewModel::hideAndPass,
        onNeedleDragAngle = viewModel::onNeedleDragAngle,
        onRevealTarget = viewModel::revealTarget,
        onNextCard = viewModel::nextCard,
        modifier = modifier,
    )
}

@Composable
fun SpectrumContent(
    uiState: SpectrumUiState,
    needleAngleProvider: () -> Float,
    onBack: () -> Unit,
    onSelectFilter: (ContentFilter) -> Unit,
    onSelectActiveTeam: (SpectrumTeam) -> Unit,
    onResetScores: () -> Unit,
    onHideAndPass: () -> Unit,
    onNeedleDragAngle: (Float) -> Unit,
    onRevealTarget: () -> Unit,
    onNextCard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = HandoffColors.Spectrum
    val pair = uiState.currentPair

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HandoffColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        HandoffTopBar(
            title = "Spectrum",
            accent = accent,
            onBack = onBack,
            trailing = {
                HandoffIconButton(
                    icon = HandoffIcons.Refresh,
                    contentDescription = "Reset team scores",
                    onClick = onResetScores,
                )
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top corners: compact two-team score pills + optional All/Classic/Unique filter
            Column(
                modifier = Modifier.padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TeamScorePill(
                        label = "TEAM A",
                        score = uiState.teamAScore,
                        active = uiState.activeTeam == SpectrumTeam.TEAM_A,
                        accent = accent,
                        onClick = { onSelectActiveTeam(SpectrumTeam.TEAM_A) },
                    )
                    TeamScorePill(
                        label = "TEAM B",
                        score = uiState.teamBScore,
                        active = uiState.activeTeam == SpectrumTeam.TEAM_B,
                        accent = accent,
                        onClick = { onSelectActiveTeam(SpectrumTeam.TEAM_B) },
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    HandoffChip(
                        label = "All",
                        selected = uiState.filter == ContentFilter.ALL,
                        accent = accent,
                        onClick = { onSelectFilter(ContentFilter.ALL) },
                    )
                    HandoffChip(
                        label = "Classic",
                        selected = uiState.filter == ContentFilter.CLASSIC,
                        accent = accent,
                        onClick = { onSelectFilter(ContentFilter.CLASSIC) },
                    )
                    HandoffChip(
                        label = "Unique",
                        selected = uiState.filter == ContentFilter.UNIQUE,
                        accent = accent,
                        onClick = { onSelectFilter(ContentFilter.UNIQUE) },
                    )
                }
            }

            // Center Dial + Opposing Prompt Labels + Phase Status
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = when (uiState.phase) {
                        SpectrumPhase.CLUE_PEEK -> "CLUE-GIVER PEEK · GIVE ONE CLUE"
                        SpectrumPhase.GROUP_GUESS -> "GROUP GUESS · DRAG THE NEEDLE"
                        SpectrumPhase.REVEAL -> if (uiState.lastAwardedPoints > 0) {
                            "+${uiState.lastAwardedPoints} PTS"
                        } else {
                            "0 PTS · MISSED"
                        }
                    },
                    style = if (uiState.phase == SpectrumPhase.REVEAL) {
                        HandoffMonoStyles.TimerMedium
                    } else {
                        HandoffMonoStyles.Badge
                    },
                    color = when {
                        uiState.phase != SpectrumPhase.REVEAL -> accent
                        uiState.lastAwardedPoints == 4 -> HandoffColors.TextPrimary
                        uiState.lastAwardedPoints > 0 -> accent
                        else -> HandoffColors.TextMuted
                    },
                    textAlign = TextAlign.Center,
                )

                SpectrumDialCanvas(
                    phase = uiState.phase,
                    targetAngleDeg = uiState.targetAngleDeg,
                    needleAngleProvider = needleAngleProvider,
                    onDragAngle = onNeedleDragAngle,
                )

                // Opposing endpoints card aligned cleanly below the dial
                if (pair != null) {
                    HairlineCard(
                        borderColor = accent.copy(alpha = 0.35f),
                        contentPadding = 16.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = pair.leftLabel,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = HandoffColors.TextPrimary,
                                textAlign = TextAlign.Start,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "↔",
                                style = HandoffMonoStyles.Stat,
                                color = accent,
                            )
                            Text(
                                text = pair.rightLabel,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = HandoffColors.TextPrimary,
                                textAlign = TextAlign.End,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

        }

        // Bottom Phase Primary Button (pinned below scrollable content)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 14.dp),
        ) {
            when (uiState.phase) {
                SpectrumPhase.CLUE_PEEK -> HandoffAccentButton(
                    text = "HIDE & PASS",
                    accent = accent,
                    onClick = onHideAndPass,
                    modifier = Modifier.fillMaxWidth(),
                )

                SpectrumPhase.GROUP_GUESS -> HandoffAccentButton(
                    text = "REVEAL",
                    accent = accent,
                    onClick = onRevealTarget,
                    modifier = Modifier.fillMaxWidth(),
                )

                SpectrumPhase.REVEAL -> HandoffAccentButton(
                    text = "NEXT CARD",
                    accent = accent,
                    onClick = onNextCard,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun TeamScorePill(
    label: String,
    score: Int,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(HandoffShapes.Pill)
            .background(if (active) accent.copy(alpha = 0.16f) else HandoffColors.Surface)
            .border(
                width = 1.dp,
                color = if (active) accent else HandoffColors.Border,
                shape = HandoffShapes.Pill,
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = HandoffMonoStyles.Badge,
            color = if (active) accent else HandoffColors.TextMuted,
        )
        Text(
            text = score.toString(),
            style = HandoffMonoStyles.Stat,
            color = HandoffColors.TextPrimary,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun SpectrumCluePeekPreview() {
    HandoffTheme(accent = HandoffColors.Spectrum) {
        SpectrumContent(
            uiState = SpectrumUiState(
                phase = SpectrumPhase.CLUE_PEEK,
                currentPair = SpectrumPair("p1", "Main Character Energy", "NPC Behavior", ContentTag.UNIQUE),
                targetAngleDeg = 128f,
                teamAScore = 7,
                teamBScore = 4,
            ),
            needleAngleProvider = { 90f },
            onBack = {},
            onSelectFilter = {},
            onSelectActiveTeam = {},
            onResetScores = {},
            onHideAndPass = {},
            onNeedleDragAngle = {},
            onRevealTarget = {},
            onNextCard = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun SpectrumGroupGuessPreview() {
    HandoffTheme(accent = HandoffColors.Spectrum) {
        SpectrumContent(
            uiState = SpectrumUiState(
                phase = SpectrumPhase.GROUP_GUESS,
                currentPair = SpectrumPair("p2", "Needs Ketchup", "Ruined by Ketchup", ContentTag.UNIQUE),
                targetAngleDeg = 52f,
                teamAScore = 7,
                teamBScore = 4,
            ),
            needleAngleProvider = { 62f },
            onBack = {},
            onSelectFilter = {},
            onSelectActiveTeam = {},
            onResetScores = {},
            onHideAndPass = {},
            onNeedleDragAngle = {},
            onRevealTarget = {},
            onNextCard = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun SpectrumRevealPreview() {
    HandoffTheme(accent = HandoffColors.Spectrum) {
        SpectrumContent(
            uiState = SpectrumUiState(
                phase = SpectrumPhase.REVEAL,
                currentPair = SpectrumPair("p3", "Harmless White Lie", "Instant Breakup", ContentTag.UNIQUE),
                targetAngleDeg = 136f,
                lastAwardedPoints = 4,
                teamAScore = 11,
                teamBScore = 4,
            ),
            needleAngleProvider = { 134f },
            onBack = {},
            onSelectFilter = {},
            onSelectActiveTeam = {},
            onResetScores = {},
            onHideAndPass = {},
            onNeedleDragAngle = {},
            onRevealTarget = {},
            onNextCard = {},
        )
    }
}
