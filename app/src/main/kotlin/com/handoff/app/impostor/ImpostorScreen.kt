package com.handoff.app.impostor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.handoff.app.core.data.ContentTag
import com.handoff.app.core.data.banks.ImpostorBank
import com.handoff.app.core.theme.HandoffColors
import com.handoff.app.core.theme.HandoffMonoStyles
import com.handoff.app.core.theme.HandoffShapes
import com.handoff.app.core.theme.HandoffTheme
import com.handoff.app.core.timer.FrameTickerEffect
import com.handoff.app.core.timer.MonotonicClock
import com.handoff.app.core.ui.HairlineCard
import com.handoff.app.core.ui.HandoffAccentButton
import com.handoff.app.core.ui.HandoffChip
import com.handoff.app.core.ui.HandoffSecondaryPill
import com.handoff.app.core.ui.HandoffStepperRow
import com.handoff.app.core.ui.HandoffTopBar
import com.handoff.app.core.ui.KeepScreenOnEffect
import com.handoff.app.core.ui.SectionLabel
import com.handoff.app.core.ui.onHoldGesture
import java.util.Locale

@Composable
fun ImpostorScreen(
    viewModel: ImpostorViewModel,
    clock: MonotonicClock,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = uiState.phase != ImpostorPhase.SETUP) {
        viewModel.returnToSetup()
    }

    KeepScreenOnEffect(
        enabled = uiState.phase == ImpostorPhase.PASS_AND_PEEK ||
            (uiState.phase == ImpostorPhase.DISCUSS && uiState.isDiscussionRunning),
    )

    FrameTickerEffect(
        running = uiState.phase == ImpostorPhase.DISCUSS && uiState.isDiscussionRunning,
        clock = clock,
        onFrame = { deltaMs, _ -> viewModel.onDiscussionFrameTick(deltaMs) },
    )

    ImpostorContent(
        uiState = uiState,
        discussionRemainingMsProvider = { viewModel.discussionRemainingMs.longValue },
        onBack = onBack,
        onAdjustPlayers = viewModel::adjustPlayerCount,
        onAdjustImpostors = viewModel::adjustImpostorCount,
        onSelectAllRandom = viewModel::selectAllRandomPacks,
        onTogglePack = viewModel::togglePack,
        onToggleCategoryHint = viewModel::toggleCategoryHint,
        onStartRound = viewModel::startRound,
        onPeekStart = viewModel::onPeekStart,
        onPeekEnd = viewModel::onPeekEnd,
        onAdvancePlayer = viewModel::advanceToNextPlayer,
        onToggleDiscussionTimer = viewModel::toggleDiscussionTimer,
        onResetDiscussionTimer = viewModel::resetDiscussionTimer,
        onRevealImpostor = viewModel::revealImpostor,
        onPlayAgain = viewModel::playAgain,
        onReturnToSetup = viewModel::returnToSetup,
        modifier = modifier,
    )
}

@Composable
fun ImpostorContent(
    uiState: ImpostorUiState,
    discussionRemainingMsProvider: () -> Long,
    onBack: () -> Unit,
    onAdjustPlayers: (Int) -> Unit,
    onAdjustImpostors: (Int) -> Unit,
    onSelectAllRandom: () -> Unit,
    onTogglePack: (String) -> Unit,
    onToggleCategoryHint: (Boolean) -> Unit,
    onStartRound: () -> Unit,
    onPeekStart: () -> Unit,
    onPeekEnd: () -> Unit,
    onAdvancePlayer: () -> Unit,
    onToggleDiscussionTimer: () -> Unit,
    onResetDiscussionTimer: () -> Unit,
    onRevealImpostor: () -> Unit,
    onPlayAgain: () -> Unit,
    onReturnToSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = HandoffColors.Impostor

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HandoffColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        HandoffTopBar(
            title = "Impostor",
            accent = accent,
            onBack = {
                if (uiState.phase == ImpostorPhase.SETUP) onBack() else onReturnToSetup()
            },
        )

        when (uiState.phase) {
            ImpostorPhase.SETUP -> ImpostorSetupView(
                uiState = uiState,
                accent = accent,
                onAdjustPlayers = onAdjustPlayers,
                onAdjustImpostors = onAdjustImpostors,
                onSelectAllRandom = onSelectAllRandom,
                onTogglePack = onTogglePack,
                onToggleCategoryHint = onToggleCategoryHint,
                onStartRound = onStartRound,
                modifier = Modifier.weight(1f),
            )

            ImpostorPhase.PASS_AND_PEEK -> ImpostorPassAndPeekView(
                uiState = uiState,
                accent = accent,
                onPeekStart = onPeekStart,
                onPeekEnd = onPeekEnd,
                onAdvancePlayer = onAdvancePlayer,
                modifier = Modifier.weight(1f),
            )

            ImpostorPhase.DISCUSS -> ImpostorDiscussView(
                uiState = uiState,
                accent = accent,
                remainingMsProvider = discussionRemainingMsProvider,
                onToggleTimer = onToggleDiscussionTimer,
                onResetTimer = onResetDiscussionTimer,
                onRevealImpostor = onRevealImpostor,
                modifier = Modifier.weight(1f),
            )

            ImpostorPhase.REVEAL -> ImpostorRevealView(
                uiState = uiState,
                accent = accent,
                onPlayAgain = onPlayAgain,
                onReturnToSetup = onReturnToSetup,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImpostorSetupView(
    uiState: ImpostorUiState,
    accent: Color,
    onAdjustPlayers: (Int) -> Unit,
    onAdjustImpostors: (Int) -> Unit,
    onSelectAllRandom: () -> Unit,
    onTogglePack: (String) -> Unit,
    onToggleCategoryHint: (Boolean) -> Unit,
    onStartRound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val classicPacks = remember(uiState.allPacks) {
        uiState.allPacks.filter { it.tag == ContentTag.CLASSIC }
    }
    val uniquePacks = remember(uiState.allPacks) {
        uiState.allPacks.filter { it.tag == ContentTag.UNIQUE }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HandoffShapes.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HairlineCard {
                HandoffStepperRow(
                    label = "Players",
                    subtitle = "3 to 12 pass-and-play",
                    valueText = uiState.playerCount.toString(),
                    accent = accent,
                    canDecrement = uiState.playerCount > ImpostorEngine.MIN_PLAYERS,
                    canIncrement = uiState.playerCount < ImpostorEngine.MAX_PLAYERS,
                    onDecrement = { onAdjustPlayers(-1) },
                    onIncrement = { onAdjustPlayers(1) },
                )
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(HandoffColors.Border),
                )
                Spacer(Modifier.height(16.dp))
                HandoffStepperRow(
                    label = "Impostors",
                    subtitle = "Hidden bluffers",
                    valueText = uiState.impostorCount.toString(),
                    accent = accent,
                    canDecrement = uiState.impostorCount > ImpostorEngine.MIN_IMPOSTORS,
                    canIncrement = uiState.impostorCount < ImpostorEngine.maxImpostorsFor(uiState.playerCount),
                    onDecrement = { onAdjustImpostors(-1) },
                    onIncrement = { onAdjustImpostors(1) },
                )
            }

            HairlineCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Impostor gets category hint",
                            style = MaterialTheme.typography.titleMedium,
                            color = HandoffColors.TextPrimary,
                        )
                        Text(
                            text = "Shows pack name on the Impostor card",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HandoffColors.TextMuted,
                        )
                    }
                    Switch(
                        checked = uiState.categoryHintEnabled,
                        onCheckedChange = onToggleCategoryHint,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = HandoffColors.OnAccent,
                            checkedTrackColor = accent,
                            uncheckedThumbColor = HandoffColors.TextMuted,
                            uncheckedTrackColor = HandoffColors.Background,
                            uncheckedBorderColor = HandoffColors.Border,
                        ),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Word Packs")
                HandoffChip(
                    label = "All Random (${uiState.allPacks.size} Packs)",
                    selected = uiState.useAllRandomPacks,
                    accent = accent,
                    onClick = onSelectAllRandom,
                )

                Spacer(Modifier.height(4.dp))
                SectionLabel("Classic")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    classicPacks.forEach { pack ->
                        HandoffChip(
                            label = pack.title,
                            selected = !uiState.useAllRandomPacks && pack.id in uiState.selectedPackIds,
                            accent = accent,
                            onClick = { onTogglePack(pack.id) },
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                SectionLabel("Unique")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uniquePacks.forEach { pack ->
                        HandoffChip(
                            label = pack.title,
                            selected = !uiState.useAllRandomPacks && pack.id in uiState.selectedPackIds,
                            accent = accent,
                            onClick = { onTogglePack(pack.id) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 14.dp),
        ) {
            HandoffAccentButton(
                text = "START ROUND",
                accent = accent,
                enabled = uiState.canStartRound,
                onClick = onStartRound,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ImpostorPassAndPeekView(
    uiState: ImpostorUiState,
    accent: Color,
    onPeekStart: () -> Unit,
    onPeekEnd: () -> Unit,
    onAdvancePlayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val round = uiState.round ?: return
    val role = uiState.currentRole ?: return
    val totalPlayers = round.roles.size

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "PLAYER ${role.playerNumber} / $totalPlayers",
                style = HandoffMonoStyles.Stat,
                color = accent,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (uiState.hasCurrentPlayerPeeked && !uiState.isPeeking) {
                    "Role hidden. Pass to the next player."
                } else {
                    "Make sure only Player ${role.playerNumber} can see the screen."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = HandoffColors.TextMuted,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(Modifier.height(18.dp))

        // Large dashed #9D7BFF Hold-to-Peek card
        val cardBg = when {
            !uiState.isPeeking -> HandoffColors.Surface
            role.isImpostor -> HandoffColors.Alert
            else -> HandoffColors.SurfaceElevated
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(HandoffShapes.TapZoneLarge)
                .background(cardBg)
                .drawBehind {
                    val radius = 28.dp.toPx()
                    if (!uiState.isPeeking) {
                        val strokePx = 2.dp.toPx()
                        drawRoundRect(
                            color = accent,
                            cornerRadius = CornerRadius(radius, radius),
                            style = Stroke(
                                width = strokePx,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f),
                            ),
                        )
                    } else if (!role.isImpostor) {
                        drawRoundRect(
                            color = accent,
                            cornerRadius = CornerRadius(radius, radius),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }
                .onHoldGesture(
                    enabled = true,
                    key = role.playerNumber,
                    onPressStart = onPeekStart,
                    onPressEnd = onPeekEnd,
                )
                .padding(28.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (!uiState.isPeeking) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "HOLD TO PEEK",
                        style = MaterialTheme.typography.headlineMedium,
                        color = accent,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Release immediately to hide",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HandoffColors.TextMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            } else if (role.isImpostor) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "YOU ARE THE",
                        style = HandoffMonoStyles.Badge,
                        color = HandoffColors.OnAccent.copy(alpha = 0.8f),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "IMPOSTOR",
                        style = MaterialTheme.typography.displayLarge,
                        color = HandoffColors.OnAccent,
                        textAlign = TextAlign.Center,
                    )
                    if (round.categoryHintEnabled) {
                        Spacer(Modifier.height(20.dp))
                        Box(
                            modifier = Modifier
                                .clip(HandoffShapes.Pill)
                                .background(HandoffColors.OnAccent.copy(alpha = 0.14f))
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = "HINT · ${round.packTitle.uppercase(Locale.ROOT)}",
                                style = HandoffMonoStyles.Badge,
                                color = HandoffColors.OnAccent,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = round.packTitle.uppercase(Locale.ROOT),
                        style = HandoffMonoStyles.Badge,
                        color = accent,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = round.secretWord,
                        style = MaterialTheme.typography.displayMedium,
                        color = HandoffColors.TextPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Blend in. Spot the bluff.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HandoffColors.TextMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        HandoffAccentButton(
            text = if (uiState.isLastPlayer) "START DISCUSSION" else "NEXT PLAYER",
            accent = accent,
            enabled = uiState.hasCurrentPlayerPeeked && !uiState.isPeeking,
            onClick = onAdvancePlayer,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(14.dp))

        // Subtle player progress dots at the bottom
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (idx in 0 until totalPlayers) {
                val isDone = idx < uiState.currentPlayerIndex ||
                    (idx == uiState.currentPlayerIndex && uiState.hasCurrentPlayerPeeked)
                val isCurrent = idx == uiState.currentPlayerIndex
                Box(
                    modifier = Modifier
                        .size(if (isCurrent) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isDone -> accent
                                isCurrent -> accent.copy(alpha = 0.4f)
                                else -> HandoffColors.Border
                            },
                        ),
                )
            }
        }
    }
}

@Composable
private fun ImpostorDiscussView(
    uiState: ImpostorUiState,
    accent: Color,
    remainingMsProvider: () -> Long,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onRevealImpostor: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val round = uiState.round ?: return
    val isLowTime by remember(remainingMsProvider) {
        computedStateOf { remainingMsProvider() < 10_000L }
    }
    val isExpired by remember(remainingMsProvider) {
        computedStateOf { remainingMsProvider() <= 0L }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        HairlineCard(
            borderColor = accent.copy(alpha = 0.45f),
            contentPadding = 16.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "STARTING SPEAKER",
                style = HandoffMonoStyles.Badge,
                color = HandoffColors.TextMuted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Player ${round.startingPlayerNumber} goes first",
                style = MaterialTheme.typography.headlineSmall,
                color = HandoffColors.TextPrimary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }

        // Clean circular discussion timer (read in draw phase + leaf text)
        Box(
            modifier = Modifier.size(236.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 8.dp.toPx()
                val pad = strokePx / 2f
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                drawArc(
                    color = HandoffColors.Border,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
                val progress = (remainingMsProvider().toFloat() /
                    ImpostorEngine.DEFAULT_DISCUSSION_MS.toFloat()).coerceIn(0f, 1f)
                drawArc(
                    color = if (isLowTime) HandoffColors.Alert else accent,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = Offset(pad, pad),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                DiscussionTimerLeafText(
                    remainingMsProvider = remainingMsProvider,
                    isLowTime = isLowTime,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = when {
                        isExpired -> "TIME'S UP"
                        uiState.isDiscussionRunning -> "DISCUSS"
                        else -> "PAUSED"
                    },
                    style = HandoffMonoStyles.Badge,
                    color = if (isExpired) HandoffColors.Alert else HandoffColors.TextMuted,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                HandoffSecondaryPill(
                    text = if (uiState.isDiscussionRunning) "Pause" else "Resume",
                    onClick = onToggleTimer,
                    modifier = Modifier.weight(1f),
                )
                HandoffSecondaryPill(
                    text = "Reset 3:00",
                    onClick = onResetTimer,
                    modifier = Modifier.weight(1f),
                )
            }
            HandoffAccentButton(
                text = "REVEAL IMPOSTOR",
                accent = accent,
                onClick = onRevealImpostor,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DiscussionTimerLeafText(
    remainingMsProvider: () -> Long,
    isLowTime: Boolean,
) {
    Text(
        text = ImpostorEngine.formatDiscussionTimer(remainingMsProvider()),
        style = HandoffMonoStyles.TimerLarge,
        color = if (isLowTime) HandoffColors.Alert else HandoffColors.TextPrimary,
        maxLines = 1,
    )
}

@Composable
private fun ImpostorRevealView(
    uiState: ImpostorUiState,
    accent: Color,
    onPlayAgain: () -> Unit,
    onReturnToSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val round = uiState.round ?: return
    val impostors = round.impostorNumbers

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            HairlineCard(
                borderColor = HandoffColors.Alert,
                containerColor = HandoffColors.Alert.copy(alpha = 0.12f),
                contentPadding = 24.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (impostors.size == 1) "THE IMPOSTOR WAS" else "THE IMPOSTORS WERE",
                    style = HandoffMonoStyles.Badge,
                    color = HandoffColors.Alert,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = impostors.joinToString(separator = "  ·  ") { "Player $it" },
                    style = MaterialTheme.typography.displayMedium,
                    color = HandoffColors.TextPrimary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }

            HairlineCard(
                borderColor = accent.copy(alpha = 0.45f),
                contentPadding = 24.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "SECRET WORD · ${round.packTitle.uppercase(Locale.ROOT)}",
                    style = HandoffMonoStyles.Badge,
                    color = accent,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = round.secretWord,
                    style = MaterialTheme.typography.displayMedium,
                    color = HandoffColors.TextPrimary,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HandoffAccentButton(
                text = "PLAY AGAIN",
                accent = accent,
                onClick = onPlayAgain,
                modifier = Modifier.fillMaxWidth(),
            )
            HandoffSecondaryPill(
                text = "Setup",
                onClick = onReturnToSetup,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun ImpostorSetupPreview() {
    HandoffTheme(accent = HandoffColors.Impostor) {
        ImpostorContent(
            uiState = ImpostorUiState(
                phase = ImpostorPhase.SETUP,
                allPacks = ImpostorBank.allPacks,
                playerCount = 6,
                impostorCount = 2,
            ),
            discussionRemainingMsProvider = { 180_000L },
            onBack = {},
            onAdjustPlayers = {},
            onAdjustImpostors = {},
            onSelectAllRandom = {},
            onTogglePack = {},
            onToggleCategoryHint = {},
            onStartRound = {},
            onPeekStart = {},
            onPeekEnd = {},
            onAdvancePlayer = {},
            onToggleDiscussionTimer = {},
            onResetDiscussionTimer = {},
            onRevealImpostor = {},
            onPlayAgain = {},
            onReturnToSetup = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun ImpostorPeekPreview() {
    val round = ImpostorRound(
        secretWord = "Glass Elevator",
        packTitle = "Awkward Places to Be Stuck",
        categoryHintEnabled = true,
        roles = listOf(
            ImpostorPlayerRole(1, false),
            ImpostorPlayerRole(2, true),
            ImpostorPlayerRole(3, false),
            ImpostorPlayerRole(4, false),
            ImpostorPlayerRole(5, false),
        ),
        startingPlayerNumber = 3,
    )
    HandoffTheme(accent = HandoffColors.Impostor) {
        ImpostorContent(
            uiState = ImpostorUiState(
                phase = ImpostorPhase.PASS_AND_PEEK,
                round = round,
                currentPlayerIndex = 1,
                isPeeking = false,
                hasCurrentPlayerPeeked = false,
            ),
            discussionRemainingMsProvider = { 180_000L },
            onBack = {},
            onAdjustPlayers = {},
            onAdjustImpostors = {},
            onSelectAllRandom = {},
            onTogglePack = {},
            onToggleCategoryHint = {},
            onStartRound = {},
            onPeekStart = {},
            onPeekEnd = {},
            onAdvancePlayer = {},
            onToggleDiscussionTimer = {},
            onResetDiscussionTimer = {},
            onRevealImpostor = {},
            onPlayAgain = {},
            onReturnToSetup = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun ImpostorDiscussPreview() {
    val round = ImpostorRound(
        secretWord = "Glass Elevator",
        packTitle = "Awkward Places to Be Stuck",
        categoryHintEnabled = true,
        roles = listOf(
            ImpostorPlayerRole(1, false),
            ImpostorPlayerRole(2, true),
            ImpostorPlayerRole(3, false),
        ),
        startingPlayerNumber = 3,
    )
    HandoffTheme(accent = HandoffColors.Impostor) {
        ImpostorContent(
            uiState = ImpostorUiState(
                phase = ImpostorPhase.DISCUSS,
                round = round,
                isDiscussionRunning = true,
            ),
            discussionRemainingMsProvider = { 132_000L },
            onBack = {},
            onAdjustPlayers = {},
            onAdjustImpostors = {},
            onSelectAllRandom = {},
            onTogglePack = {},
            onToggleCategoryHint = {},
            onStartRound = {},
            onPeekStart = {},
            onPeekEnd = {},
            onAdvancePlayer = {},
            onToggleDiscussionTimer = {},
            onResetDiscussionTimer = {},
            onRevealImpostor = {},
            onPlayAgain = {},
            onReturnToSetup = {},
        )
    }
}
