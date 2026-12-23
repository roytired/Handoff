package com.handoff.app.blindtime

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.handoff.app.core.data.banks.RapidFireBank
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
import com.handoff.app.core.ui.onPointerDown
import java.util.Locale

@Composable
fun BlindTimeScreen(
    viewModel: BlindTimeViewModel,
    clock: MonotonicClock,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val isInSubPhase = (uiState.mode == BlindTimeMode.BLIND_STOP && uiState.blindStopPhase != BlindStopPhase.SETUP) ||
        (uiState.mode == BlindTimeMode.BOMB && uiState.bombPhase != BombPhase.SETUP)
    BackHandler(enabled = isInSubPhase) {
        when (uiState.mode) {
            BlindTimeMode.BLIND_STOP -> viewModel.returnToBlindStopSetup()
            BlindTimeMode.BOMB -> viewModel.returnToBombSetup()
        }
    }

    KeepScreenOnEffect(enabled = uiState.isActiveGameplay)

    FrameTickerEffect(
        running = uiState.isActiveGameplay,
        clock = clock,
        onFrame = { deltaMs, _ ->
            when (uiState.mode) {
                BlindTimeMode.BLIND_STOP -> viewModel.onBlindStopFrameTick(deltaMs)
                BlindTimeMode.BOMB -> viewModel.onBombFrameTick(deltaMs)
            }
        },
    )

    BlindTimeContent(
        uiState = uiState,
        blindStopElapsedMsProvider = { viewModel.blindStopElapsedMs.longValue },
        blindStopAlphaProvider = { viewModel.blindStopClockAlpha.floatValue },
        bombRadarPulseProvider = { viewModel.bombRadarPulse.floatValue },
        onBack = onBack,
        onSelectMode = viewModel::selectMode,
        onSelectTargetSeconds = viewModel::selectTargetSeconds,
        onAdjustPlayers = viewModel::adjustPlayerCount,
        onStartBlindStopRound = viewModel::startBlindStopRound,
        onStartBlindStopClock = viewModel::startBlindStopClock,
        onBlindStopPointerDown = viewModel::onBlindStopPointerDown,
        onNextBlindStopPlayer = viewModel::nextBlindStopPlayer,
        onReturnToBlindStopSetup = viewModel::returnToBlindStopSetup,
        onSelectBombFilter = viewModel::selectBombFilter,
        onToggleBombCategory = viewModel::toggleBombCategory,
        onStartBombRound = viewModel::startBombRound,
        onBombPassPointerDown = viewModel::onBombPassPointerDown,
        onReturnToBombSetup = viewModel::returnToBombSetup,
        modifier = modifier,
    )
}

@Composable
fun BlindTimeContent(
    uiState: BlindTimeUiState,
    blindStopElapsedMsProvider: () -> Long,
    blindStopAlphaProvider: () -> Float,
    bombRadarPulseProvider: () -> Float,
    onBack: () -> Unit,
    onSelectMode: (BlindTimeMode) -> Unit,
    onSelectTargetSeconds: (Int) -> Unit,
    onAdjustPlayers: (Int) -> Unit,
    onStartBlindStopRound: () -> Unit,
    onStartBlindStopClock: () -> Unit,
    onBlindStopPointerDown: () -> Unit,
    onNextBlindStopPlayer: () -> Unit,
    onReturnToBlindStopSetup: () -> Unit,
    onSelectBombFilter: (BombCategoryFilter) -> Unit,
    onToggleBombCategory: (String) -> Unit,
    onStartBombRound: () -> Unit,
    onBombPassPointerDown: () -> Unit,
    onReturnToBombSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = HandoffColors.BlindTime
    val isBombBoom = uiState.mode == BlindTimeMode.BOMB && uiState.bombPhase == BombPhase.BOOM
    val showModeToggle = (uiState.mode == BlindTimeMode.BLIND_STOP && uiState.blindStopPhase == BlindStopPhase.SETUP) ||
        (uiState.mode == BlindTimeMode.BOMB && uiState.bombPhase == BombPhase.SETUP)

    if (isBombBoom) {
        BombBoomView(
            category = uiState.activeBombCategory,
            passCount = uiState.bombPassCount,
            onPlayAgain = onStartBombRound,
            onSetup = onReturnToBombSetup,
            modifier = modifier,
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HandoffColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        HandoffTopBar(
            title = "Blind Time",
            accent = accent,
            onBack = {
                when {
                    uiState.mode == BlindTimeMode.BLIND_STOP && uiState.blindStopPhase != BlindStopPhase.SETUP ->
                        onReturnToBlindStopSetup()
                    uiState.mode == BlindTimeMode.BOMB && uiState.bombPhase != BombPhase.SETUP ->
                        onReturnToBombSetup()
                    else -> onBack()
                }
            },
        )

        if (showModeToggle) {
            BlindTimeModeToggle(
                selectedMode = uiState.mode,
                accent = accent,
                onSelectMode = onSelectMode,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HandoffShapes.ScreenPadding),
            )
            Spacer(Modifier.height(16.dp))
        }

        when (uiState.mode) {
            BlindTimeMode.BLIND_STOP -> when (uiState.blindStopPhase) {
                BlindStopPhase.SETUP -> BlindStopSetupView(
                    uiState = uiState,
                    accent = accent,
                    onSelectTargetSeconds = onSelectTargetSeconds,
                    onAdjustPlayers = onAdjustPlayers,
                    onStartRound = onStartBlindStopRound,
                    modifier = Modifier.weight(1f),
                )

                BlindStopPhase.READY,
                BlindStopPhase.RUNNING,
                -> BlindStopPlayView(
                    uiState = uiState,
                    accent = accent,
                    elapsedMsProvider = blindStopElapsedMsProvider,
                    alphaProvider = blindStopAlphaProvider,
                    onStartClock = onStartBlindStopClock,
                    onStopPointerDown = onBlindStopPointerDown,
                    modifier = Modifier.weight(1f),
                )

                BlindStopPhase.TURN_RESULT -> BlindStopResultView(
                    uiState = uiState,
                    accent = accent,
                    onNextOrPlayAgain = onNextBlindStopPlayer,
                    onSetup = onReturnToBlindStopSetup,
                    modifier = Modifier.weight(1f),
                )
            }

            BlindTimeMode.BOMB -> when (uiState.bombPhase) {
                BombPhase.SETUP -> BombSetupView(
                    uiState = uiState,
                    accent = accent,
                    onSelectFilter = onSelectBombFilter,
                    onToggleCategory = onToggleBombCategory,
                    onStartBomb = onStartBombRound,
                    modifier = Modifier.weight(1f),
                )

                BombPhase.LIVE -> BombLiveView(
                    uiState = uiState,
                    accent = accent,
                    radarPulseProvider = bombRadarPulseProvider,
                    onPassBombPointerDown = onBombPassPointerDown,
                    modifier = Modifier.weight(1f),
                )

                BombPhase.BOOM -> Unit
            }
        }
    }
}

@Composable
private fun BlindTimeModeToggle(
    selectedMode: BlindTimeMode,
    accent: Color,
    onSelectMode: (BlindTimeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(HandoffShapes.Pill)
            .background(HandoffColors.Surface)
            .border(1.dp, HandoffColors.Border, HandoffShapes.Pill)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ModeSegmentItem(
            label = "Blind Stop",
            selected = selectedMode == BlindTimeMode.BLIND_STOP,
            accent = accent,
            onClick = { onSelectMode(BlindTimeMode.BLIND_STOP) },
            modifier = Modifier.weight(1f),
        )
        ModeSegmentItem(
            label = "Bomb",
            selected = selectedMode == BlindTimeMode.BOMB,
            accent = accent,
            onClick = { onSelectMode(BlindTimeMode.BOMB) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ModeSegmentItem(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(HandoffShapes.Pill)
            .background(if (selected) accent else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) HandoffColors.OnAccent else HandoffColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlindStopSetupView(
    uiState: BlindTimeUiState,
    accent: Color,
    onSelectTargetSeconds: (Int) -> Unit,
    onAdjustPlayers: (Int) -> Unit,
    onStartRound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            HairlineCard {
                SectionLabel("Target Time")
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BlindTimeEngine.TARGET_OPTIONS_SEC.forEach { sec ->
                        HandoffChip(
                            label = "${sec}s",
                            selected = uiState.targetSeconds == sec,
                            accent = accent,
                            mono = true,
                            onClick = { onSelectTargetSeconds(sec) },
                        )
                    }
                }
            }

            HairlineCard {
                HandoffStepperRow(
                    label = "Players",
                    subtitle = "Closest to ${uiState.targetSeconds}.00s wins",
                    valueText = uiState.playerCount.toString(),
                    accent = accent,
                    canDecrement = uiState.playerCount > BlindTimeEngine.MIN_PLAYERS,
                    canIncrement = uiState.playerCount < BlindTimeEngine.MAX_PLAYERS,
                    onDecrement = { onAdjustPlayers(-1) },
                    onIncrement = { onAdjustPlayers(1) },
                )
            }

            HairlineCard(borderColor = accent.copy(alpha = 0.35f)) {
                Text(
                    text = "HOW IT WORKS",
                    style = HandoffMonoStyles.Badge,
                    color = accent,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "The clock stays visible for 2.0 seconds, then fades completely into --.--. Tap STOP when you feel ${uiState.targetSeconds} seconds hit.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HandoffColors.TextMuted,
                )
            }
        }

        Box(modifier = Modifier.padding(vertical = 12.dp)) {
            HandoffAccentButton(
                text = "START BLIND STOP",
                accent = accent,
                onClick = onStartRound,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun BlindStopPlayView(
    uiState: BlindTimeUiState,
    accent: Color,
    elapsedMsProvider: () -> Long,
    alphaProvider: () -> Float,
    onStartClock: () -> Unit,
    onStopPointerDown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRunning = uiState.blindStopPhase == BlindStopPhase.RUNNING

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "PLAYER ${uiState.currentPlayerNumber} / ${uiState.playerCount}",
                style = HandoffMonoStyles.Stat,
                color = accent,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "TARGET ${uiState.targetSeconds}.00s",
                style = HandoffMonoStyles.Badge,
                color = HandoffColors.TextMuted,
            )
        }

        // Center clock area with 2.0s fade into "--.--" using computedStateOf + graphicsLayer alpha
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            if (!isRunning) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "0.00s",
                        style = HandoffMonoStyles.TimerHero,
                        color = HandoffColors.TextPrimary,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Clock vanishes after 2.0 seconds",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HandoffColors.TextMuted,
                    )
                }
            } else {
                BlindStopRunningClockLeaf(
                    elapsedMsProvider = elapsedMsProvider,
                    alphaProvider = alphaProvider,
                )
            }
        }

        if (!isRunning) {
            HandoffAccentButton(
                text = "START CLOCK",
                accent = accent,
                minHeight = 84.dp,
                shape = HandoffShapes.TapZoneLarge,
                onClick = onStartClock,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            // Giant pointer-down reflex STOP zone (awaitFirstDown)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .clip(HandoffShapes.TapZoneLarge)
                    .background(accent)
                    .onPointerDown(
                        enabled = true,
                        key = uiState.currentPlayerNumber,
                        onDown = onStopPointerDown,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "STOP",
                        style = MaterialTheme.typography.displayMedium,
                        color = HandoffColors.OnAccent,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "INSTANT TOUCH TRIGGER",
                        style = HandoffMonoStyles.Badge,
                        color = HandoffColors.OnAccent.copy(alpha = 0.78f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BlindStopRunningClockLeaf(
    elapsedMsProvider: () -> Long,
    alphaProvider: () -> Float,
) {
    val isHidden by remember(elapsedMsProvider) {
        computedStateOf { elapsedMsProvider() >= BlindTimeEngine.HIDE_CLOCK_MS }
    }

    Box(contentAlignment = Alignment.Center) {
        if (isHidden) {
            Text(
                text = "--.--",
                style = HandoffMonoStyles.TimerHero,
                color = HandoffColors.TextMuted,
            )
        } else {
            Text(
                text = BlindTimeEngine.formatSecondsHundredths(elapsedMsProvider()),
                style = HandoffMonoStyles.TimerHero,
                color = HandoffColors.TextPrimary,
                modifier = Modifier.graphicsLayer { alpha = alphaProvider() },
            )
        }
    }
}

@Composable
private fun BlindStopResultView(
    uiState: BlindTimeUiState,
    accent: Color,
    onNextOrPlayAgain: () -> Unit,
    onSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val attempt = uiState.lastAttempt
    val ranked = uiState.rankedAttempts

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (attempt != null) {
                HairlineCard(
                    borderColor = accent.copy(alpha = 0.55f),
                    contentPadding = 22.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "PLAYER ${attempt.playerNumber} · TARGET ${uiState.targetSeconds}.00s",
                        style = HandoffMonoStyles.Badge,
                        color = HandoffColors.TextMuted,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = BlindTimeEngine.formatSecondsHundredths(attempt.stoppedMs),
                        style = HandoffMonoStyles.TimerHero,
                        color = HandoffColors.TextPrimary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = BlindTimeEngine.formatSignedDelta(attempt.signedDeltaMs),
                        style = HandoffMonoStyles.Stat,
                        color = if (attempt.absDeltaMs <= 150L) HandoffColors.ForeheadGotIt else accent,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            HairlineCard(modifier = Modifier.fillMaxWidth()) {
                SectionLabel("Leaderboard (Closest First)")
                Spacer(Modifier.height(10.dp))
                ranked.forEachIndexed { index, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "#${index + 1}",
                            style = HandoffMonoStyles.Badge,
                            color = if (index == 0) accent else HandoffColors.TextMuted,
                            maxLines = 1,
                            modifier = Modifier.padding(end = 12.dp),
                        )
                        Text(
                            text = "Player ${entry.playerNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            color = HandoffColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = BlindTimeEngine.formatSignedDelta(entry.signedDeltaMs),
                                style = HandoffMonoStyles.Badge,
                                color = if (index == 0) accent else HandoffColors.TextPrimary,
                                maxLines = 1,
                            )
                            Text(
                                text = BlindTimeEngine.formatSecondsHundredths(entry.stoppedMs),
                                style = HandoffMonoStyles.Badge,
                                color = HandoffColors.TextMuted,
                                maxLines = 1,
                            )
                        }
                    }
                    if (index < ranked.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(HandoffColors.Border),
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HandoffAccentButton(
                text = if (uiState.isRoundComplete) "PLAY AGAIN" else "NEXT PLAYER",
                accent = accent,
                onClick = onNextOrPlayAgain,
                modifier = Modifier.fillMaxWidth(),
            )
            if (uiState.isRoundComplete) {
                HandoffSecondaryPill(
                    text = "Setup",
                    onClick = onSetup,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BombSetupView(
    uiState: BlindTimeUiState,
    accent: Color,
    onSelectFilter: (BombCategoryFilter) -> Unit,
    onToggleCategory: (String) -> Unit,
    onStartBomb: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HandoffShapes.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            HairlineCard(borderColor = accent.copy(alpha = 0.35f)) {
                Text(
                    text = "HIDDEN FUSE · 15–45s",
                    style = HandoffMonoStyles.Badge,
                    color = accent,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Name an item in the category and pass the phone before the invisible fuse blows.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HandoffColors.TextMuted,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SectionLabel("Topic Pool")
                Text(
                    text = "${uiState.selectedBombCategoryIds.size} SELECTED",
                    style = HandoffMonoStyles.Badge,
                    color = accent,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HandoffChip(
                    label = "All",
                    selected = uiState.bombFilter == BombCategoryFilter.ALL,
                    accent = accent,
                    onClick = { onSelectFilter(BombCategoryFilter.ALL) },
                )
                HandoffChip(
                    label = "Unique Only",
                    selected = uiState.bombFilter == BombCategoryFilter.UNIQUE_ONLY,
                    accent = accent,
                    onClick = { onSelectFilter(BombCategoryFilter.UNIQUE_ONLY) },
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                uiState.visibleBombCategories.forEach { cat ->
                    HandoffChip(
                        label = cat.title,
                        selected = cat.id in uiState.selectedBombCategoryIds,
                        accent = accent,
                        onClick = { onToggleCategory(cat.id) },
                    )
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
                text = "ARM BOMB",
                accent = accent,
                enabled = uiState.canStartBomb,
                onClick = onStartBomb,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun BombLiveView(
    uiState: BlindTimeUiState,
    accent: Color,
    radarPulseProvider: () -> Float,
    onPassBombPointerDown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        HairlineCard(
            borderColor = accent.copy(alpha = 0.45f),
            contentPadding = 16.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "CATEGORY",
                style = HandoffMonoStyles.Badge,
                color = HandoffColors.TextMuted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = uiState.activeBombCategory,
                style = MaterialTheme.typography.headlineSmall,
                color = HandoffColors.TextPrimary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }

        // Pulsing radar ring (draw-phase only, zero numeric timer leak)
        Box(
            modifier = Modifier.size(230.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.minDimension / 2f - 6.dp.toPx()
                val baseRadius = maxRadius * 0.56f
                val pulse = radarPulseProvider().coerceIn(0f, 1f)

                // Expanding sonar wave
                val rippleRadius = baseRadius + (maxRadius - baseRadius) * pulse
                val rippleAlpha = (1f - pulse) * 0.72f
                drawCircle(
                    color = accent.copy(alpha = rippleAlpha),
                    radius = rippleRadius,
                    center = center,
                    style = Stroke(width = 3.dp.toPx()),
                )

                // Outer static hairline
                drawCircle(
                    color = HandoffColors.Border,
                    radius = maxRadius,
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )

                // Inner glowing core circle
                drawCircle(
                    color = HandoffColors.Surface,
                    radius = baseRadius,
                    center = center,
                )
                drawCircle(
                    color = accent,
                    radius = baseRadius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "LIVE",
                    style = HandoffMonoStyles.Badge,
                    color = accent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "??:??",
                    style = HandoffMonoStyles.TimerMedium,
                    color = HandoffColors.TextPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${uiState.bombPassCount} PASSES",
                    style = HandoffMonoStyles.Badge,
                    color = HandoffColors.TextMuted,
                )
            }
        }

        // Giant pointer-down PASS BOMB trigger
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .clip(HandoffShapes.TapZoneLarge)
                .background(accent)
                .onPointerDown(
                    enabled = true,
                    key = uiState.activeBombCategory,
                    onDown = onPassBombPointerDown,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "PASS BOMB",
                    style = MaterialTheme.typography.headlineLarge,
                    color = HandoffColors.OnAccent,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "TAP & HAND OVER",
                    style = HandoffMonoStyles.Badge,
                    color = HandoffColors.OnAccent.copy(alpha = 0.78f),
                )
            }
        }
    }
}

@Composable
private fun BombBoomView(
    category: String,
    passCount: Int,
    onPlayAgain: () -> Unit,
    onSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HandoffColors.Alert)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(HandoffShapes.ScreenPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = category.uppercase(Locale.ROOT),
            style = HandoffMonoStyles.Badge,
            color = HandoffColors.OnAccent.copy(alpha = 0.8f),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "BOOM",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.Bold,
                ),
                color = HandoffColors.OnAccent,
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(HandoffColors.OnAccent.copy(alpha = 0.14f))
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "$passCount PASSES SURVIVED",
                    style = HandoffMonoStyles.Stat,
                    color = HandoffColors.OnAccent,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HandoffAccentButton(
                text = "PLAY AGAIN",
                accent = HandoffColors.TextPrimary,
                onClick = onPlayAgain,
                modifier = Modifier.fillMaxWidth(),
            )
            HandoffSecondaryPill(
                text = "Setup",
                containerColor = HandoffColors.OnAccent.copy(alpha = 0.14f),
                borderColor = HandoffColors.OnAccent.copy(alpha = 0.35f),
                textColor = HandoffColors.OnAccent,
                onClick = onSetup,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun BlindStopRunningPreview() {
    HandoffTheme(accent = HandoffColors.BlindTime) {
        BlindTimeContent(
            uiState = BlindTimeUiState(
                mode = BlindTimeMode.BLIND_STOP,
                blindStopPhase = BlindStopPhase.RUNNING,
                targetSeconds = 10,
                playerCount = 4,
                currentPlayerNumber = 2,
            ),
            blindStopElapsedMsProvider = { 3_420L },
            blindStopAlphaProvider = { 0f },
            bombRadarPulseProvider = { 0.4f },
            onBack = {},
            onSelectMode = {},
            onSelectTargetSeconds = {},
            onAdjustPlayers = {},
            onStartBlindStopRound = {},
            onStartBlindStopClock = {},
            onBlindStopPointerDown = {},
            onNextBlindStopPlayer = {},
            onReturnToBlindStopSetup = {},
            onSelectBombFilter = {},
            onToggleBombCategory = {},
            onStartBombRound = {},
            onBombPassPointerDown = {},
            onReturnToBombSetup = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun BlindStopLeaderboardPreview() {
    val attempts = listOf(
        BlindStopAttempt(1, 10_140L, 10_000L),
        BlindStopAttempt(2, 9_920L, 10_000L),
        BlindStopAttempt(3, 10_480L, 10_000L),
    )
    HandoffTheme(accent = HandoffColors.BlindTime) {
        BlindTimeContent(
            uiState = BlindTimeUiState(
                mode = BlindTimeMode.BLIND_STOP,
                blindStopPhase = BlindStopPhase.TURN_RESULT,
                targetSeconds = 10,
                playerCount = 3,
                currentPlayerNumber = 3,
                lastAttempt = attempts.last(),
                attempts = attempts,
            ),
            blindStopElapsedMsProvider = { 10_480L },
            blindStopAlphaProvider = { 0f },
            bombRadarPulseProvider = { 0f },
            onBack = {},
            onSelectMode = {},
            onSelectTargetSeconds = {},
            onAdjustPlayers = {},
            onStartBlindStopRound = {},
            onStartBlindStopClock = {},
            onBlindStopPointerDown = {},
            onNextBlindStopPlayer = {},
            onReturnToBlindStopSetup = {},
            onSelectBombFilter = {},
            onToggleBombCategory = {},
            onStartBombRound = {},
            onBombPassPointerDown = {},
            onReturnToBombSetup = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun BombLivePreview() {
    HandoffTheme(accent = HandoffColors.BlindTime) {
        BlindTimeContent(
            uiState = BlindTimeUiState(
                mode = BlindTimeMode.BOMB,
                bombPhase = BombPhase.LIVE,
                allCategories = RapidFireBank.allBuiltIn,
                activeBombCategory = "Things Found at an Airport",
                bombPassCount = 7,
            ),
            blindStopElapsedMsProvider = { 0L },
            blindStopAlphaProvider = { 1f },
            bombRadarPulseProvider = { 0.45f },
            onBack = {},
            onSelectMode = {},
            onSelectTargetSeconds = {},
            onAdjustPlayers = {},
            onStartBlindStopRound = {},
            onStartBlindStopClock = {},
            onBlindStopPointerDown = {},
            onNextBlindStopPlayer = {},
            onReturnToBlindStopSetup = {},
            onSelectBombFilter = {},
            onToggleBombCategory = {},
            onStartBombRound = {},
            onBombPassPointerDown = {},
            onReturnToBombSetup = {},
        )
    }
}
