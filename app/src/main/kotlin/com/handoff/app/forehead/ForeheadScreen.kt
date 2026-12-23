package com.handoff.app.forehead

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.handoff.app.core.data.ContentTag
import com.handoff.app.core.data.WordPack
import com.handoff.app.core.data.banks.ForeheadBank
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
import com.handoff.app.core.ui.LandscapeOrientationEffect
import com.handoff.app.core.ui.SectionLabel
import java.util.Locale

@Composable
fun ForeheadScreen(
    viewModel: ForeheadViewModel,
    clock: MonotonicClock,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = uiState.phase != ForeheadPhase.SETUP) {
        viewModel.abortToPacks()
    }

    // Lock sensor-landscape ONLY during countdown/active play; automatically restores portrait on exit/recap
    LandscapeOrientationEffect(activeLandscape = uiState.isLandscapeGameplay)
    KeepScreenOnEffect(enabled = uiState.isLandscapeGameplay)

    FrameTickerEffect(
        running = uiState.isLandscapeGameplay,
        clock = clock,
        onFrame = { deltaMs, _ -> viewModel.onFrameTick(deltaMs) },
    )

    GravityTiltSensorEffect(
        enabled = uiState.phase == ForeheadPhase.ACTIVE,
        onGravityZSample = viewModel::onGravityZSample,
    )

    ForeheadContent(
        uiState = uiState,
        roundRemainingMsProvider = { viewModel.roundRemainingMs.longValue },
        onBack = onBack,
        onSelectPack = viewModel::selectPack,
        onSelectDuration = viewModel::selectDuration,
        onStartRound = viewModel::startRound,
        onTriggerAction = viewModel::triggerAction,
        onAbortToPacks = viewModel::abortToPacks,
        modifier = modifier,
    )
}

@Composable
fun ForeheadContent(
    uiState: ForeheadUiState,
    roundRemainingMsProvider: () -> Long,
    onBack: () -> Unit,
    onSelectPack: (String) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onStartRound: () -> Unit,
    onTriggerAction: (TiltAction) -> Unit,
    onAbortToPacks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = HandoffColors.Forehead

    when (uiState.phase) {
        ForeheadPhase.SETUP -> ForeheadSetupView(
            uiState = uiState,
            accent = accent,
            onBack = onBack,
            onSelectPack = onSelectPack,
            onSelectDuration = onSelectDuration,
            onStartRound = onStartRound,
            modifier = modifier,
        )

        ForeheadPhase.COUNTDOWN -> ForeheadCountdownLandscapeView(
            packTitle = uiState.selectedPack?.title.orEmpty(),
            digit = uiState.countdownDigit,
            accent = accent,
            onAbort = onAbortToPacks,
            modifier = modifier,
        )

        ForeheadPhase.ACTIVE -> ForeheadActiveLandscapeView(
            uiState = uiState,
            accent = accent,
            roundRemainingMsProvider = roundRemainingMsProvider,
            onTriggerAction = onTriggerAction,
            onAbort = onAbortToPacks,
            modifier = modifier,
        )

        ForeheadPhase.RECAP -> ForeheadRecapView(
            uiState = uiState,
            accent = accent,
            onBackToPacks = onAbortToPacks,
            onPlayAgain = onStartRound,
            modifier = modifier,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ForeheadSetupView(
    uiState: ForeheadUiState,
    accent: Color,
    onBack: () -> Unit,
    onSelectPack: (String) -> Unit,
    onSelectDuration: (Int) -> Unit,
    onStartRound: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val classicPacks = remember(uiState.allPacks) {
        uiState.allPacks.filter { it.tag == ContentTag.CLASSIC }
    }
    val uniquePacks = remember(uiState.allPacks) {
        uiState.allPacks.filter { it.tag == ContentTag.UNIQUE }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HandoffColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        HandoffTopBar(
            title = "Forehead",
            accent = accent,
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HandoffShapes.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Round Duration
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Round Duration")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ForeheadEngine.DURATION_OPTIONS_SEC.forEach { sec ->
                        HandoffChip(
                            label = "${sec}s",
                            selected = uiState.durationSeconds == sec,
                            accent = accent,
                            mono = true,
                            onClick = { onSelectDuration(sec) },
                        )
                    }
                }
            }

            // Classic packs (6)
            SectionLabel("Classic Packs")
            PackGrid(
                packs = classicPacks,
                selectedPackId = uiState.selectedPackId,
                accent = accent,
                onSelectPack = onSelectPack,
            )

            // Unique packs (6)
            SectionLabel("Unique Packs")
            PackGrid(
                packs = uniquePacks,
                selectedPackId = uiState.selectedPackId,
                accent = accent,
                onSelectPack = onSelectPack,
            )

            Spacer(Modifier.height(10.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 14.dp),
        ) {
            HandoffAccentButton(
                text = uiState.selectedPack?.let { "PLAY · ${it.title.uppercase(Locale.ROOT)}" } ?: "SELECT PACK",
                accent = accent,
                enabled = uiState.selectedPack != null,
                onClick = onStartRound,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PackGrid(
    packs: List<WordPack>,
    selectedPackId: String,
    accent: Color,
    onSelectPack: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        packs.chunked(2).forEach { rowPacks ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowPacks.forEach { pack ->
                    val selected = pack.id == selectedPackId
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(HandoffShapes.Card)
                            .background(if (selected) accent.copy(alpha = 0.14f) else HandoffColors.Surface)
                            .border(
                                width = 1.dp,
                                color = if (selected) accent else HandoffColors.Border,
                                shape = HandoffShapes.Card,
                            )
                            .clickable(role = Role.RadioButton) { onSelectPack(pack.id) }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = pack.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = HandoffColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${pack.items.size} CARDS",
                            style = HandoffMonoStyles.Badge,
                            color = if (selected) accent else HandoffColors.TextMuted,
                        )
                    }
                }
                if (rowPacks.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ForeheadCountdownLandscapeView(
    packTitle: String,
    digit: Int,
    accent: Color,
    onAbort: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HandoffColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(24.dp),
    ) {
        HandoffIconButton(
            icon = HandoffIcons.Close,
            contentDescription = "Cancel round",
            onClick = onAbort,
            modifier = Modifier.align(Alignment.TopStart),
        )

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "PLACE ON FOREHEAD · ${packTitle.uppercase(Locale.ROOT)}",
                style = HandoffMonoStyles.Badge,
                color = HandoffColors.TextMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = digit.toString(),
                style = HandoffMonoStyles.TimerHero.copy(fontSize = 96.sp, lineHeight = 100.sp),
                color = accent,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Tilt Down = Got It   ·   Tilt Up = Pass",
                style = MaterialTheme.typography.titleMedium,
                color = HandoffColors.TextMuted,
            )
        }
    }
}

@Composable
private fun ForeheadActiveLandscapeView(
    uiState: ForeheadUiState,
    accent: Color,
    roundRemainingMsProvider: () -> Long,
    onTriggerAction: (TiltAction) -> Unit,
    onAbort: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLowTime by remember(roundRemainingMsProvider) {
        computedStateOf { roundRemainingMsProvider() < 10_000L }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HandoffColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding(),
    ) {
        // Invisible tap fallback zones: left half = Pass, right half = Got It
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = { onTriggerAction(TiltAction.PASS) },
                    ),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = { onTriggerAction(TiltAction.GOT_IT) },
                    ),
            )
        }

        // Top HUD: timer top-left, score pill top-right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ForeheadTimerLeaf(
                remainingMsProvider = roundRemainingMsProvider,
                isLowTime = isLowTime,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(HandoffShapes.Pill)
                        .background(HandoffColors.Surface)
                        .border(1.dp, HandoffColors.Border, HandoffShapes.Pill)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "SCORE ${uiState.score}",
                        style = HandoffMonoStyles.Stat,
                        color = accent,
                    )
                }
                HandoffIconButton(
                    icon = HandoffIcons.Close,
                    contentDescription = "End round early",
                    onClick = onAbort,
                )
            }
        }

        // Center huge prompt
        Text(
            text = uiState.currentPrompt,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = if (uiState.currentPrompt.length > 22) 38.sp else 54.sp,
                lineHeight = if (uiState.currentPrompt.length > 22) 44.sp else 58.sp,
            ),
            color = accent,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 40.dp),
        )

        // Subtle bottom gesture/tap guide
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 28.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "TAP LEFT / TILT UP · PASS",
                style = HandoffMonoStyles.Badge,
                color = HandoffColors.TextMuted.copy(alpha = 0.55f),
            )
            Text(
                text = "GOT IT · TILT DOWN / TAP RIGHT",
                style = HandoffMonoStyles.Badge,
                color = HandoffColors.TextMuted.copy(alpha = 0.55f),
            )
        }

        // Got It (#34D399) / Pass (#F59E0B) full-screen flash feedback
        AnimatedVisibility(
            visible = uiState.activeFlash != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            val flash = uiState.activeFlash
            val flashBg = when (flash) {
                TiltAction.GOT_IT -> HandoffColors.ForeheadGotIt
                TiltAction.PASS -> HandoffColors.ForeheadPass
                null -> Color.Transparent
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(flashBg),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (flash == TiltAction.GOT_IT) "GOT IT  +1" else "PASS",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 56.sp),
                    color = HandoffColors.OnAccent,
                )
            }
        }
    }
}

@Composable
private fun ForeheadTimerLeaf(
    remainingMsProvider: () -> Long,
    isLowTime: Boolean,
) {
    Text(
        text = ForeheadEngine.formatRoundClock(remainingMsProvider()),
        style = HandoffMonoStyles.TimerMedium,
        color = if (isLowTime) HandoffColors.Alert else HandoffColors.TextPrimary,
    )
}

@Composable
private fun ForeheadRecapView(
    uiState: ForeheadUiState,
    accent: Color,
    onBackToPacks: () -> Unit,
    onPlayAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HandoffColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        HandoffTopBar(
            title = "Round Recap",
            accent = accent,
            onBack = onBackToPacks,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HandoffShapes.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HairlineCard(
                borderColor = accent.copy(alpha = 0.45f),
                contentPadding = 22.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = uiState.selectedPack?.title?.uppercase(Locale.ROOT).orEmpty(),
                    style = HandoffMonoStyles.Badge,
                    color = HandoffColors.TextMuted,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${uiState.score}",
                    style = HandoffMonoStyles.TimerHero,
                    color = accent,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "POINTS SCORED",
                    style = HandoffMonoStyles.Badge,
                    color = HandoffColors.ForeheadGotIt,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }

            if (uiState.recapItems.isEmpty()) {
                HairlineCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No cards completed this round.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = HandoffColors.TextMuted,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                HairlineCard(modifier = Modifier.fillMaxWidth()) {
                    SectionLabel("Cards (${uiState.recapItems.size})")
                    Spacer(Modifier.height(8.dp))
                    uiState.recapItems.forEachIndexed { idx, item ->
                        val gotIt = item.outcome == ForeheadOutcome.GOT_IT
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (gotIt) HandoffColors.ForeheadGotIt.copy(alpha = 0.18f)
                                        else HandoffColors.ForeheadPass.copy(alpha = 0.16f),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (gotIt) HandoffIcons.Check else HandoffIcons.Close,
                                    contentDescription = if (gotIt) "Got It" else "Passed",
                                    tint = if (gotIt) HandoffColors.ForeheadGotIt else HandoffColors.ForeheadPass,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Text(
                                text = item.prompt,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (gotIt) HandoffColors.TextPrimary else HandoffColors.TextMuted,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (gotIt) "+1" else "PASS",
                                style = HandoffMonoStyles.Badge,
                                color = if (gotIt) HandoffColors.ForeheadGotIt else HandoffColors.ForeheadPass,
                            )
                        }
                        if (idx < uiState.recapItems.lastIndex) {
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

            Spacer(Modifier.height(10.dp))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HandoffAccentButton(
                text = "PLAY AGAIN",
                accent = accent,
                onClick = onPlayAgain,
                modifier = Modifier.fillMaxWidth(),
            )
            HandoffSecondaryPill(
                text = "Packs",
                onClick = onBackToPacks,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun ForeheadSetupPreview() {
    HandoffTheme(accent = HandoffColors.Forehead) {
        ForeheadContent(
            uiState = ForeheadUiState(
                phase = ForeheadPhase.SETUP,
                allPacks = ForeheadBank.allPacks,
                selectedPackId = ForeheadBank.uniquePacks.first().id,
                durationSeconds = 60,
            ),
            roundRemainingMsProvider = { 60_000L },
            onBack = {},
            onSelectPack = {},
            onSelectDuration = {},
            onStartRound = {},
            onTriggerAction = {},
            onAbortToPacks = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 844, heightDp = 390)
@Composable
private fun ForeheadActiveLandscapePreview() {
    HandoffTheme(accent = HandoffColors.Forehead) {
        ForeheadContent(
            uiState = ForeheadUiState(
                phase = ForeheadPhase.ACTIVE,
                allPacks = ForeheadBank.allPacks,
                selectedPackId = ForeheadBank.uniquePacks.first().id,
                currentPrompt = "Stepping on a Lego",
                score = 6,
            ),
            roundRemainingMsProvider = { 42_000L },
            onBack = {},
            onSelectPack = {},
            onSelectDuration = {},
            onStartRound = {},
            onTriggerAction = {},
            onAbortToPacks = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun ForeheadRecapPreview() {
    HandoffTheme(accent = HandoffColors.Forehead) {
        ForeheadContent(
            uiState = ForeheadUiState(
                phase = ForeheadPhase.RECAP,
                allPacks = ForeheadBank.allPacks,
                selectedPackId = ForeheadBank.uniquePacks.first().id,
                score = 3,
                recapItems = listOf(
                    ForeheadRecapItem("Stepping on a Lego", ForeheadOutcome.GOT_IT),
                    ForeheadRecapItem("Parallel Parking", ForeheadOutcome.PASSED),
                    ForeheadRecapItem("Forgetting a Name", ForeheadOutcome.GOT_IT),
                    ForeheadRecapItem("Pulling a Push Door", ForeheadOutcome.GOT_IT),
                ),
            ),
            roundRemainingMsProvider = { 0L },
            onBack = {},
            onSelectPack = {},
            onSelectDuration = {},
            onStartRound = {},
            onTriggerAction = {},
            onAbortToPacks = {},
        )
    }
}
