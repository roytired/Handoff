package com.handoff.app.sayathing

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.handoff.app.core.data.ContentFilter
import com.handoff.app.core.data.ContentTag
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
import com.handoff.app.core.ui.HandoffIconButton
import com.handoff.app.core.ui.HandoffIcons
import com.handoff.app.core.ui.HandoffSecondaryPill
import com.handoff.app.core.ui.HandoffTopBar
import com.handoff.app.core.ui.KeepScreenOnEffect
import com.handoff.app.core.ui.PulsingUrgencyBox
import com.handoff.app.core.ui.SectionLabel
import com.handoff.app.core.ui.onPointerDown

@Composable
fun SayAThingScreen(
    viewModel: SayAThingViewModel,
    clock: MonotonicClock,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = uiState.phase != SayAThingPhase.SETUP) {
        when {
            uiState.phase == SayAThingPhase.ACTIVE && !uiState.isPaused -> viewModel.pauseDuel()
            uiState.phase == SayAThingPhase.ACTIVE && uiState.isPaused -> viewModel.resumeDuel()
            else -> viewModel.returnToSetup()
        }
    }

    KeepScreenOnEffect(enabled = uiState.phase == SayAThingPhase.ACTIVE && !uiState.isPaused)

    FrameTickerEffect(
        running = uiState.phase == SayAThingPhase.ACTIVE &&
            !uiState.isPaused &&
            uiState.activePlayer != null,
        clock = clock,
        onFrame = { deltaMs, _ -> viewModel.onFrameTick(deltaMs) },
    )

    SayAThingContent(
        uiState = uiState,
        p1RemainingMsProvider = { viewModel.p1RemainingMs.longValue },
        p2RemainingMsProvider = { viewModel.p2RemainingMs.longValue },
        timedSwitchProgressProvider = { viewModel.timedSwitchProgress.floatValue },
        onBack = onBack,
        onSelectTime = viewModel::selectTime,
        onQuickFilter = viewModel::applyQuickFilter,
        onToggleCategory = viewModel::toggleCategory,
        onRemoveCustomCategory = viewModel::removeCustomCategory,
        onOpenCustomDialog = viewModel::openAddCustomDialog,
        onDismissCustomDialog = viewModel::dismissAddCustomDialog,
        onAddCustomCategory = viewModel::addCustomCategory,
        onToggleSwitchMode = viewModel::toggleSwitchModeEnabled,
        onSelectSwitchMode = viewModel::selectSwitchMode,
        onStartDuel = viewModel::startDuel,
        onHalfPointerDown = viewModel::onHalfPointerDown,
        onPause = viewModel::pauseDuel,
        onResume = viewModel::resumeDuel,
        onRematch = viewModel::rematch,
        onReturnToSetup = viewModel::returnToSetup,
        modifier = modifier,
    )
}

@Composable
fun SayAThingContent(
    uiState: SayAThingUiState,
    p1RemainingMsProvider: () -> Long,
    p2RemainingMsProvider: () -> Long,
    timedSwitchProgressProvider: () -> Float,
    onBack: () -> Unit,
    onSelectTime: (Int) -> Unit,
    onQuickFilter: (ContentFilter) -> Unit,
    onToggleCategory: (String) -> Unit,
    onRemoveCustomCategory: (String) -> Unit,
    onOpenCustomDialog: () -> Unit,
    onDismissCustomDialog: () -> Unit,
    onAddCustomCategory: (String) -> Boolean,
    onToggleSwitchMode: (Boolean) -> Unit,
    onSelectSwitchMode: (CategorySwitchMode) -> Unit,
    onStartDuel: () -> Unit,
    onHalfPointerDown: (DuelPlayer) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRematch: () -> Unit,
    onReturnToSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState.phase) {
        SayAThingPhase.SETUP -> SayAThingSetupView(
            uiState = uiState,
            onBack = onBack,
            onSelectTime = onSelectTime,
            onQuickFilter = onQuickFilter,
            onToggleCategory = onToggleCategory,
            onRemoveCustomCategory = onRemoveCustomCategory,
            onOpenCustomDialog = onOpenCustomDialog,
            onDismissCustomDialog = onDismissCustomDialog,
            onAddCustomCategory = onAddCustomCategory,
            onToggleSwitchMode = onToggleSwitchMode,
            onSelectSwitchMode = onSelectSwitchMode,
            onStartDuel = onStartDuel,
            modifier = modifier,
        )

        SayAThingPhase.ACTIVE,
        SayAThingPhase.FINISHED,
        -> SayAThingDuelView(
            uiState = uiState,
            p1RemainingMsProvider = p1RemainingMsProvider,
            p2RemainingMsProvider = p2RemainingMsProvider,
            timedSwitchProgressProvider = timedSwitchProgressProvider,
            onHalfPointerDown = onHalfPointerDown,
            onPause = onPause,
            onResume = onResume,
            onRematch = onRematch,
            onReturnToSetup = onReturnToSetup,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SayAThingSetupView(
    uiState: SayAThingUiState,
    onBack: () -> Unit,
    onSelectTime: (Int) -> Unit,
    onQuickFilter: (ContentFilter) -> Unit,
    onToggleCategory: (String) -> Unit,
    onRemoveCustomCategory: (String) -> Unit,
    onOpenCustomDialog: () -> Unit,
    onDismissCustomDialog: () -> Unit,
    onAddCustomCategory: (String) -> Boolean,
    onToggleSwitchMode: (Boolean) -> Unit,
    onSelectSwitchMode: (CategorySwitchMode) -> Unit,
    onStartDuel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = HandoffColors.SayAThing

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HandoffColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        HandoffTopBar(
            title = "Say a Thing",
            accent = accent,
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HandoffShapes.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Per-player time chips
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Per-Player Clock")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SayAThingEngine.TIME_OPTIONS_SEC.forEach { sec ->
                        HandoffChip(
                            label = "${sec}s",
                            selected = uiState.selectedTimeSeconds == sec,
                            accent = accent,
                            mono = true,
                            onClick = { onSelectTime(sec) },
                        )
                    }
                }
            }

            // Switch Mode card
            HairlineCard(
                borderColor = if (uiState.switchModeEnabled) accent.copy(alpha = 0.5f) else HandoffColors.Border,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Switch Mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = HandoffColors.TextPrimary,
                        )
                        Text(
                            text = "Auto-swap category mid-duel",
                            style = MaterialTheme.typography.bodyMedium,
                            color = HandoffColors.TextMuted,
                        )
                    }
                    Switch(
                        checked = uiState.switchModeEnabled,
                        onCheckedChange = onToggleSwitchMode,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = HandoffColors.OnAccent,
                            checkedTrackColor = accent,
                            uncheckedThumbColor = HandoffColors.TextMuted,
                            uncheckedTrackColor = HandoffColors.Background,
                            uncheckedBorderColor = HandoffColors.Border,
                        ),
                    )
                }

                AnimatedVisibility(visible = uiState.switchModeEnabled) {
                    Column {
                        Spacer(Modifier.height(14.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HandoffChip(
                                label = "Turn",
                                selected = uiState.switchMode == CategorySwitchMode.TURN,
                                accent = accent,
                                onClick = { onSelectSwitchMode(CategorySwitchMode.TURN) },
                            )
                            HandoffChip(
                                label = "3 Turns",
                                selected = uiState.switchMode == CategorySwitchMode.THREE_TURNS,
                                accent = accent,
                                onClick = { onSelectSwitchMode(CategorySwitchMode.THREE_TURNS) },
                            )
                            HandoffChip(
                                label = "Timed · 12s",
                                selected = uiState.switchMode == CategorySwitchMode.TIMED,
                                accent = accent,
                                mono = true,
                                onClick = { onSelectSwitchMode(CategorySwitchMode.TIMED) },
                            )
                        }
                    }
                }
            }

            // Filterable categories + Custom
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SectionLabel("Categories")
                    Text(
                        text = "${uiState.selectedCategoryIds.size} SELECTED",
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
                        selected = uiState.filter == ContentFilter.ALL,
                        accent = accent,
                        onClick = { onQuickFilter(ContentFilter.ALL) },
                    )
                    HandoffChip(
                        label = "Classic",
                        selected = uiState.filter == ContentFilter.CLASSIC,
                        accent = accent,
                        onClick = { onQuickFilter(ContentFilter.CLASSIC) },
                    )
                    HandoffChip(
                        label = "Unique",
                        selected = uiState.filter == ContentFilter.UNIQUE,
                        accent = accent,
                        onClick = { onQuickFilter(ContentFilter.UNIQUE) },
                    )
                    HandoffChip(
                        label = "+ Custom",
                        selected = false,
                        accent = accent,
                        onClick = onOpenCustomDialog,
                    )
                }

                Spacer(Modifier.height(2.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.visibleCategories.forEach { category ->
                        val isSelected = category.id in uiState.selectedCategoryIds
                        if (category.tag == ContentTag.CUSTOM) {
                            CustomCategoryChip(
                                title = category.title,
                                selected = isSelected,
                                accent = accent,
                                onToggle = { onToggleCategory(category.id) },
                                onRemove = { onRemoveCustomCategory(category.title) },
                            )
                        } else {
                            HandoffChip(
                                label = category.title,
                                selected = isSelected,
                                accent = accent,
                                onClick = { onToggleCategory(category.id) },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(HandoffColors.Background)
                .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 14.dp),
        ) {
            HandoffAccentButton(
                text = "START DUEL",
                accent = accent,
                enabled = uiState.canStart,
                onClick = onStartDuel,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (uiState.showAddCustomDialog) {
        AddCustomCategoryDialog(
            accent = accent,
            onDismiss = onDismissCustomDialog,
            onConfirm = onAddCustomCategory,
        )
    }
}

@Composable
private fun CustomCategoryChip(
    title: String,
    selected: Boolean,
    accent: Color,
    onToggle: () -> Unit,
    onRemove: () -> Unit,
) {
    val bg = if (selected) accent else HandoffColors.Surface
    val fg = if (selected) HandoffColors.OnAccent else HandoffColors.TextPrimary
    Row(
        modifier = Modifier
            .clip(HandoffShapes.Pill)
            .background(bg)
            .border(1.dp, if (selected) accent else accent.copy(alpha = 0.5f), HandoffShapes.Pill)
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = HandoffIcons.Close,
                contentDescription = "Remove $title",
                tint = fg.copy(alpha = 0.8f),
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun AddCustomCategoryDialog(
    accent: Color,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Boolean,
) {
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HandoffColors.Surface,
        title = {
            Text(
                text = "Custom Category",
                style = MaterialTheme.typography.titleLarge,
                color = HandoffColors.TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it.take(48)
                        error = null
                    },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "e.g., 90s Cartoons",
                            color = HandoffColors.TextMuted,
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = HandoffColors.Border,
                        focusedTextColor = HandoffColors.TextPrimary,
                        unfocusedTextColor = HandoffColors.TextPrimary,
                        cursorColor = accent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = HandoffColors.Alert,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = text.trim()
                    if (trimmed.length < 2) {
                        error = "Enter at least 2 characters."
                    } else if (!onConfirm(trimmed)) {
                        error = "That custom category already exists."
                    }
                },
            ) {
                Text("SAVE", color = accent, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = HandoffColors.TextMuted)
            }
        },
    )
}

@Composable
private fun SayAThingDuelView(
    uiState: SayAThingUiState,
    p1RemainingMsProvider: () -> Long,
    p2RemainingMsProvider: () -> Long,
    timedSwitchProgressProvider: () -> Float,
    onHalfPointerDown: (DuelPlayer) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRematch: () -> Unit,
    onReturnToSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = HandoffColors.SayAThing
    val isFinished = uiState.phase == SayAThingPhase.FINISHED

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HandoffColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top Half: Player 2 rotated 180 degrees
            DuelPlayerHalf(
                player = DuelPlayer.PLAYER_2,
                label = "PLAYER 2",
                activePlayer = uiState.activePlayer,
                winner = uiState.winner,
                isFinished = isFinished,
                isPaused = uiState.isPaused,
                accent = accent,
                remainingMsProvider = p2RemainingMsProvider,
                onPointerDown = { onHalfPointerDown(DuelPlayer.PLAYER_2) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .graphicsLayer { rotationZ = 180f },
            )

            // Center dual-facing category strip (or End State action strip)
            CenterDuelStrip(
                category = uiState.currentCategory,
                switchEnabled = uiState.switchModeEnabled,
                isTimedSwitch = uiState.switchModeEnabled && uiState.switchMode == CategorySwitchMode.TIMED,
                swapPulseToken = uiState.categorySwapPulseToken,
                isFinished = isFinished,
                accent = accent,
                timedSwitchProgressProvider = timedSwitchProgressProvider,
                onPause = onPause,
                onRematch = onRematch,
                onSetup = onReturnToSetup,
            )

            // Bottom Half: Player 1 upright
            DuelPlayerHalf(
                player = DuelPlayer.PLAYER_1,
                label = "PLAYER 1",
                activePlayer = uiState.activePlayer,
                winner = uiState.winner,
                isFinished = isFinished,
                isPaused = uiState.isPaused,
                accent = accent,
                remainingMsProvider = p1RemainingMsProvider,
                onPointerDown = { onHalfPointerDown(DuelPlayer.PLAYER_1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }

        // Minimal Pause overlay
        AnimatedVisibility(
            visible = uiState.isPaused && !isFinished,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(HandoffColors.Background.copy(alpha = 0.88f))
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                event.changes.forEach { change ->
                                    if (!change.isConsumed) change.consume()
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                HairlineCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    borderColor = accent.copy(alpha = 0.45f),
                    contentPadding = 22.dp,
                ) {
                    Text(
                        text = "PAUSED",
                        style = MaterialTheme.typography.headlineMedium,
                        color = HandoffColors.TextPrimary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = uiState.currentCategory,
                        style = MaterialTheme.typography.bodyLarge,
                        color = HandoffColors.TextMuted,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    HandoffAccentButton(
                        text = "RESUME",
                        accent = accent,
                        onClick = onResume,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HandoffSecondaryPill(
                            text = "Rematch",
                            onClick = onRematch,
                            modifier = Modifier.weight(1f),
                        )
                        HandoffSecondaryPill(
                            text = "Setup",
                            onClick = onReturnToSetup,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DuelPlayerHalf(
    player: DuelPlayer,
    label: String,
    activePlayer: DuelPlayer?,
    winner: DuelPlayer?,
    isFinished: Boolean,
    isPaused: Boolean,
    accent: Color,
    remainingMsProvider: () -> Long,
    onPointerDown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isActive = !isFinished && activePlayer == player
    val isWaitingToStart = !isFinished && activePlayer == null
    val isWinner = isFinished && winner == player
    val isLoser = isFinished && winner != null && winner != player

    val canTap = !isFinished && !isPaused && (isActive || isWaitingToStart)

    val isLowTime by remember(remainingMsProvider) {
        computedStateOf { remainingMsProvider() < SayAThingEngine.LOW_TIME_THRESHOLD_MS }
    }

    val containerColor = when {
        isLoser -> HandoffColors.Alert
        isWinner -> HandoffColors.TextPrimary
        isActive -> accent
        else -> HandoffColors.Surface
    }
    val textColor = when {
        isLoser || isWinner || isActive -> HandoffColors.OnAccent
        else -> HandoffColors.TextMuted
    }
    val borderColor = when {
        isActive || isLoser || isWinner -> Color.Transparent
        isWaitingToStart -> accent.copy(alpha = 0.45f)
        else -> HandoffColors.Border
    }

    PulsingUrgencyBox(
        pulsing = isActive && isLowTime && !isPaused,
        pulseColor = HandoffColors.TextPrimary,
        cornerRadius = 26.dp,
        modifier = modifier
            .clip(HandoffShapes.TapZone)
            .background(containerColor)
            .border(1.dp, borderColor, HandoffShapes.TapZone)
            .onPointerDown(enabled = canTap, key = player, onDown = onPointerDown),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = when {
                    isWinner -> "WIN"
                    isLoser -> "TIME"
                    else -> label
                },
                style = MaterialTheme.typography.labelLarge.copy(
                    letterSpacing = 0.14.sp.value.let { MaterialTheme.typography.labelLarge.letterSpacing },
                ),
                color = textColor.copy(alpha = if (isWinner || isLoser || isActive) 0.85f else 0.7f),
            )
            Spacer(Modifier.height(6.dp))
            ClockLeafText(
                remainingMsProvider = remainingMsProvider,
                color = textColor,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = when {
                    isWinner -> "REMAINING"
                    isLoser -> "OUT OF TIME"
                    isWaitingToStart -> "TAP TO START OPPONENT"
                    isActive -> "TAP AFTER YOU ANSWER"
                    else -> "WAIT"
                },
                style = HandoffMonoStyles.Badge,
                color = textColor.copy(alpha = 0.72f),
            )
        }
    }
}

/**
 * Tiny leaf composable so 60-120fps clock changes recompose ONLY this text node.
 */
@Composable
private fun ClockLeafText(
    remainingMsProvider: () -> Long,
    color: Color,
) {
    Text(
        text = SayAThingEngine.formatClock(remainingMsProvider()),
        style = HandoffMonoStyles.TimerHero,
        color = color,
        maxLines = 1,
    )
}

@Composable
private fun CenterDuelStrip(
    category: String,
    switchEnabled: Boolean,
    isTimedSwitch: Boolean,
    swapPulseToken: Int,
    isFinished: Boolean,
    accent: Color,
    timedSwitchProgressProvider: () -> Float,
    onPause: () -> Unit,
    onRematch: () -> Unit,
    onSetup: () -> Unit,
) {
    val flashAlpha = remember { Animatable(0f) }
    LaunchedEffect(swapPulseToken) {
        if (swapPulseToken > 0) {
            flashAlpha.snapTo(0.45f)
            flashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 360))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HandoffShapes.Card)
            .background(HandoffColors.Surface)
            .drawBehind {
                val alpha = flashAlpha.value
                if (alpha > 0f) {
                    drawRect(color = accent.copy(alpha = alpha))
                }
            }
            .border(1.dp, HandoffColors.Border, HandoffShapes.Card)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        if (isFinished) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HandoffAccentButton(
                    text = "REMATCH",
                    accent = accent,
                    onClick = onRematch,
                    shape = HandoffShapes.Pill,
                    minHeight = 46.dp,
                    modifier = Modifier.weight(1f),
                )
                HandoffSecondaryPill(
                    text = "Setup",
                    onClick = onSetup,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HandoffIconButton(
                    icon = HandoffIcons.Pause,
                    contentDescription = "Pause duel",
                    onClick = onPause,
                    containerColor = HandoffColors.Background,
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Inverted label for Player 2
                    Text(
                        text = category,
                        style = MaterialTheme.typography.titleMedium,
                        color = HandoffColors.TextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { rotationZ = 180f },
                    )

                    Spacer(Modifier.height(6.dp))

                    // Midline hairline + draw-phase Timed Switch progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(HandoffColors.Border)
                            .drawBehind {
                                if (isTimedSwitch) {
                                    val progress = timedSwitchProgressProvider().coerceIn(0f, 1f)
                                    drawRect(
                                        color = accent,
                                        topLeft = Offset.Zero,
                                        size = Size(size.width * progress, size.height),
                                    )
                                }
                            },
                    )

                    Spacer(Modifier.height(6.dp))

                    // Upright label for Player 1
                    Text(
                        text = category,
                        style = MaterialTheme.typography.titleMedium,
                        color = HandoffColors.TextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (switchEnabled) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.14f))
                            .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = HandoffIcons.SwapHoriz,
                            contentDescription = "Switch mode enabled",
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    Spacer(Modifier.width(44.dp))
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun SayAThingSetupPreview() {
    val cats = RapidFireBank.allBuiltIn
    HandoffTheme(accent = HandoffColors.SayAThing) {
        SayAThingContent(
            uiState = SayAThingUiState(
                phase = SayAThingPhase.SETUP,
                allCategories = cats,
                selectedCategoryIds = cats.take(10).map { it.id }.toSet(),
                switchModeEnabled = true,
                switchMode = CategorySwitchMode.TIMED,
            ),
            p1RemainingMsProvider = { 30_000L },
            p2RemainingMsProvider = { 30_000L },
            timedSwitchProgressProvider = { 0f },
            onBack = {},
            onSelectTime = {},
            onQuickFilter = {},
            onToggleCategory = {},
            onRemoveCustomCategory = {},
            onOpenCustomDialog = {},
            onDismissCustomDialog = {},
            onAddCustomCategory = { true },
            onToggleSwitchMode = {},
            onSelectSwitchMode = {},
            onStartDuel = {},
            onHalfPointerDown = {},
            onPause = {},
            onResume = {},
            onRematch = {},
            onReturnToSetup = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun SayAThingActivePreview() {
    HandoffTheme(accent = HandoffColors.SayAThing) {
        SayAThingContent(
            uiState = SayAThingUiState(
                phase = SayAThingPhase.ACTIVE,
                activePlayer = DuelPlayer.PLAYER_1,
                currentCategory = "Things in a Junk Drawer",
                switchModeEnabled = true,
                switchMode = CategorySwitchMode.TIMED,
            ),
            p1RemainingMsProvider = { 8_420L },
            p2RemainingMsProvider = { 21_300L },
            timedSwitchProgressProvider = { 0.65f },
            onBack = {},
            onSelectTime = {},
            onQuickFilter = {},
            onToggleCategory = {},
            onRemoveCustomCategory = {},
            onOpenCustomDialog = {},
            onDismissCustomDialog = {},
            onAddCustomCategory = { true },
            onToggleSwitchMode = {},
            onSelectSwitchMode = {},
            onStartDuel = {},
            onHalfPointerDown = {},
            onPause = {},
            onResume = {},
            onRematch = {},
            onReturnToSetup = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun SayAThingFinishedPreview() {
    HandoffTheme(accent = HandoffColors.SayAThing) {
        SayAThingContent(
            uiState = SayAThingUiState(
                phase = SayAThingPhase.FINISHED,
                winner = DuelPlayer.PLAYER_2,
                currentCategory = "Karaoke Classics",
            ),
            p1RemainingMsProvider = { 0L },
            p2RemainingMsProvider = { 14_200L },
            timedSwitchProgressProvider = { 0f },
            onBack = {},
            onSelectTime = {},
            onQuickFilter = {},
            onToggleCategory = {},
            onRemoveCustomCategory = {},
            onOpenCustomDialog = {},
            onDismissCustomDialog = {},
            onAddCustomCategory = { true },
            onToggleSwitchMode = {},
            onSelectSwitchMode = {},
            onStartDuel = {},
            onHalfPointerDown = {},
            onPause = {},
            onResume = {},
            onRematch = {},
            onReturnToSetup = {},
        )
    }
}
