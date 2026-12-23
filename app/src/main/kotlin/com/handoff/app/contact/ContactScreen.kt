package com.handoff.app.contact

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.handoff.app.core.theme.HandoffColors
import com.handoff.app.core.theme.HandoffMonoStyles
import com.handoff.app.core.theme.HandoffShapes
import com.handoff.app.core.theme.HandoffTheme
import com.handoff.app.core.timer.FrameTickerEffect
import com.handoff.app.core.timer.MonotonicClock
import com.handoff.app.core.ui.HairlineCard
import com.handoff.app.core.ui.HandoffAccentButton
import com.handoff.app.core.ui.HandoffIconButton
import com.handoff.app.core.ui.HandoffIcons
import com.handoff.app.core.ui.HandoffSecondaryPill
import com.handoff.app.core.ui.HandoffTopBar
import com.handoff.app.core.ui.KeepScreenOnEffect
import com.handoff.app.core.ui.onHoldGesture

@Composable
fun ContactScreen(
    viewModel: ContactViewModel,
    clock: MonotonicClock,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler(enabled = uiState.isContactCountdownOpen) {
        viewModel.onContactBlocked()
    }

    KeepScreenOnEffect(enabled = uiState.phase == ContactPhase.REVEAL)

    val hasCountdownRemaining by remember(viewModel) {
        computedStateOf { viewModel.contactRemainingMs.longValue > 0L }
    }

    FrameTickerEffect(
        running = uiState.isContactCountdownOpen && hasCountdownRemaining,
        clock = clock,
        onFrame = { deltaMs, _ -> viewModel.onContactCountdownTick(deltaMs) },
    )

    ContactContent(
        uiState = uiState,
        contactRemainingMsProvider = { viewModel.contactRemainingMs.longValue },
        onBack = onBack,
        onDraftChanged = viewModel::onDraftChanged,
        onDraftPeekChange = viewModel::setDraftPeeking,
        onLockWord = viewModel::lockWord,
        onFullWordPeekChange = viewModel::setFullWordPeeking,
        onRevealNext = viewModel::revealNextLetter,
        onStartContactCountdown = viewModel::startContactCountdown,
        onContactBlocked = viewModel::onContactBlocked,
        onContactMatched = viewModel::onContactMatched,
        onRequestReset = viewModel::requestReset,
        onDismissReset = viewModel::dismissResetDialog,
        onConfirmNewWord = viewModel::startNewWord,
        modifier = modifier,
    )
}

@Composable
fun ContactContent(
    uiState: ContactUiState,
    contactRemainingMsProvider: () -> Long,
    onBack: () -> Unit,
    onDraftChanged: (String) -> Unit,
    onDraftPeekChange: (Boolean) -> Unit,
    onLockWord: () -> Unit,
    onFullWordPeekChange: (Boolean) -> Unit,
    onRevealNext: () -> Unit,
    onStartContactCountdown: () -> Unit,
    onContactBlocked: () -> Unit,
    onContactMatched: () -> Unit,
    onRequestReset: () -> Unit,
    onDismissReset: () -> Unit,
    onConfirmNewWord: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = HandoffColors.Contact

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(HandoffColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HandoffTopBar(
                title = "Contact",
                accent = accent,
                onBack = onBack,
                trailing = if (uiState.phase == ContactPhase.REVEAL) {
                    {
                        HandoffIconButton(
                            icon = HandoffIcons.Refresh,
                            contentDescription = "Reset secret word",
                            onClick = onRequestReset,
                        )
                    }
                } else {
                    null
                },
            )

            when (uiState.phase) {
                ContactPhase.LOCK -> ContactLockView(
                    uiState = uiState,
                    accent = accent,
                    onDraftChanged = onDraftChanged,
                    onDraftPeekChange = onDraftPeekChange,
                    onLockWord = onLockWord,
                    modifier = Modifier.weight(1f),
                )

                ContactPhase.REVEAL -> ContactRevealView(
                    uiState = uiState,
                    accent = accent,
                    onFullWordPeekChange = onFullWordPeekChange,
                    onRevealNext = onRevealNext,
                    onStartContactCountdown = onStartContactCountdown,
                    onNewWord = onConfirmNewWord,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Quick 5-second Contact countdown overlay
        AnimatedVisibility(
            visible = uiState.isContactCountdownOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            ContactCountdownOverlay(
                accent = accent,
                remainingMsProvider = contactRemainingMsProvider,
                onBlocked = onContactBlocked,
                onMatched = onContactMatched,
            )
        }
    }

    if (uiState.showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = onDismissReset,
            containerColor = HandoffColors.Surface,
            title = {
                Text(
                    text = "New Secret Word?",
                    style = MaterialTheme.typography.titleLarge,
                    color = HandoffColors.TextPrimary,
                )
            },
            text = {
                Text(
                    text = "Clear the current word and return to lock entry.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = HandoffColors.TextMuted,
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmNewWord) {
                    Text("RESET", color = accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissReset) {
                    Text("CANCEL", color = HandoffColors.TextMuted)
                }
            },
        )
    }
}

@Composable
private fun ContactLockView(
    uiState: ContactUiState,
    accent: androidx.compose.ui.graphics.Color,
    onDraftChanged: (String) -> Unit,
    onDraftPeekChange: (Boolean) -> Unit,
    onLockWord: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "DEFENDER LOCK",
                style = HandoffMonoStyles.Badge,
                color = accent,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Enter your secret word",
                style = MaterialTheme.typography.headlineLarge,
                color = HandoffColors.TextPrimary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Letters only. Hold the eye icon to peek while typing.",
                style = MaterialTheme.typography.bodyMedium,
                color = HandoffColors.TextMuted,
            )
            Spacer(Modifier.height(22.dp))

            val textFieldState = rememberTextFieldState(initialText = uiState.draftInput)
            LaunchedEffect(textFieldState.text) {
                val raw = textFieldState.text.toString()
                val sanitized = ContactEngine.sanitizeInput(raw)
                if (sanitized != raw) {
                    textFieldState.edit { replace(0, length, sanitized) }
                }
                if (sanitized != uiState.draftInput) {
                    onDraftChanged(sanitized)
                }
            }

            OutlinedSecureTextField(
                state = textFieldState,
                textObfuscationMode = if (uiState.isPeekingDraft) {
                    TextObfuscationMode.Visible
                } else {
                    TextObfuscationMode.Hidden
                },
                inputTransformation = InputTransformation {
                    val sanitized = ContactEngine.sanitizeInput(asCharSequence().toString())
                    if (sanitized != asCharSequence().toString()) {
                        replace(0, length, sanitized)
                    }
                },
                textStyle = HandoffMonoStyles.TimerMedium.copy(
                    color = HandoffColors.TextPrimary,
                    fontSize = 26.sp,
                    letterSpacing = 2.sp,
                ),
                placeholder = {
                    Text(
                        text = "SECRET WORD",
                        style = HandoffMonoStyles.Stat,
                        color = HandoffColors.TextMuted.copy(alpha = 0.55f),
                    )
                },
                trailingIcon = {
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (uiState.isPeekingDraft) accent.copy(alpha = 0.2f)
                                else HandoffColors.Background,
                            )
                            .border(
                                1.dp,
                                if (uiState.isPeekingDraft) accent else HandoffColors.Border,
                                CircleShape,
                            )
                            .onHoldGesture(
                                enabled = uiState.draftInput.isNotEmpty(),
                                onPressStart = { onDraftPeekChange(true) },
                                onPressEnd = { onDraftPeekChange(false) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (uiState.isPeekingDraft) HandoffIcons.Eye else HandoffIcons.EyeOff,
                            contentDescription = "Hold to peek at secret word",
                            tint = if (uiState.isPeekingDraft) accent else HandoffColors.TextMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Done,
                ),
                onKeyboardAction = {
                    if (uiState.canLockWord) onLockWord()
                },
                shape = HandoffShapes.Card,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = HandoffColors.Surface,
                    unfocusedContainerColor = HandoffColors.Surface,
                    focusedBorderColor = accent,
                    unfocusedBorderColor = HandoffColors.Border,
                    cursorColor = accent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(16.dp))

        HandoffAccentButton(
            text = "LOCK WORD",
            accent = accent,
            enabled = uiState.canLockWord,
            onClick = onLockWord,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ContactRevealView(
    uiState: ContactUiState,
    accent: androidx.compose.ui.graphics.Color,
    onFullWordPeekChange: (Boolean) -> Unit,
    onRevealNext: () -> Unit,
    onStartContactCountdown: () -> Unit,
    onNewWord: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val completed = uiState.isWordCompleted
    val showingFull = uiState.isPeekingFullWord || completed

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Huge revealed prefix zone — hold directly on letters to peek full word
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(HandoffShapes.TapZone)
                .background(
                    if (completed) accent.copy(alpha = 0.12f) else HandoffColors.Surface,
                )
                .border(
                    width = 1.dp,
                    color = when {
                        completed -> accent
                        uiState.isPeekingFullWord -> accent.copy(alpha = 0.7f)
                        else -> HandoffColors.Border
                    },
                    shape = HandoffShapes.TapZone,
                )
                .onHoldGesture(
                    enabled = !completed,
                    onPressStart = { onFullWordPeekChange(true) },
                    onPressEnd = { onFullWordPeekChange(false) },
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = when {
                        completed -> "WORD COMPLETE"
                        uiState.isPeekingFullWord -> "DEFENDER PEEK · FULL WORD"
                        else -> "REVEALED PREFIX"
                    },
                    style = HandoffMonoStyles.Badge,
                    color = if (completed || uiState.isPeekingFullWord) accent else HandoffColors.TextMuted,
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = if (showingFull) uiState.spacedFullWord else uiState.displayedPrefix,
                    style = HandoffMonoStyles.ContactPrefix,
                    color = if (uiState.isPeekingFullWord && !completed) {
                        HandoffColors.TextPrimary
                    } else {
                        accent
                    },
                    textAlign = TextAlign.Center,
                )
                if (!completed) {
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "Hold letters to privately peek full word",
                        style = MaterialTheme.typography.bodyMedium,
                        color = HandoffColors.TextMuted,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // Subtle CONTACT · 5s pill above primary button
        if (!completed) {
            HandoffSecondaryPill(
                text = "CONTACT · 5s",
                borderColor = accent.copy(alpha = 0.45f),
                textColor = accent,
                onClick = onStartContactCountdown,
            )
            Spacer(Modifier.height(12.dp))
        }

        // Giant primary action
        HandoffAccentButton(
            text = if (completed) "NEW WORD" else "REVEAL NEXT",
            accent = accent,
            minHeight = 68.dp,
            shape = HandoffShapes.TapZoneLarge,
            onClick = if (completed) onNewWord else onRevealNext,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ContactCountdownOverlay(
    accent: androidx.compose.ui.graphics.Color,
    remainingMsProvider: () -> Long,
    onBlocked: () -> Unit,
    onMatched: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HandoffColors.Background.copy(alpha = 0.92f))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { change ->
                            if (!change.isConsumed) change.consume()
                        }
                    }
                }
            }
            .padding(HandoffShapes.ScreenPadding),
        contentAlignment = Alignment.Center,
    ) {
        HairlineCard(
            borderColor = accent.copy(alpha = 0.55f),
            contentPadding = 24.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "CONTACT COUNTDOWN",
                style = HandoffMonoStyles.Badge,
                color = accent,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(16.dp))
            ContactCountdownLeafText(
                remainingMsProvider = remainingMsProvider,
                accent = accent,
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(HandoffColors.Border)
                    .drawBehind {
                        val frac = (remainingMsProvider().toFloat() / ContactEngine.CONTACT_COUNTDOWN_MS.toFloat())
                            .coerceIn(0f, 1f)
                        drawRect(
                            color = if (frac <= 0.25f) HandoffColors.Alert else accent,
                            topLeft = Offset.Zero,
                            size = Size(size.width * frac, size.height),
                        )
                    },
            )
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HandoffSecondaryPill(
                    text = "Blocked",
                    onClick = onBlocked,
                    modifier = Modifier.weight(1f),
                )
                HandoffAccentButton(
                    text = "MATCHED",
                    accent = accent,
                    shape = HandoffShapes.Pill,
                    minHeight = 46.dp,
                    onClick = onMatched,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ContactCountdownLeafText(
    remainingMsProvider: () -> Long,
    accent: androidx.compose.ui.graphics.Color,
) {
    val ms = remainingMsProvider()
    Text(
        text = ContactEngine.formatCountdownSeconds(ms),
        style = HandoffMonoStyles.TimerHero,
        color = if (ms == 0L) HandoffColors.Alert else accent,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun ContactLockPreview() {
    HandoffTheme(accent = HandoffColors.Contact) {
        ContactContent(
            uiState = ContactUiState(
                phase = ContactPhase.LOCK,
                draftInput = "PARADOX",
                isPeekingDraft = false,
            ),
            contactRemainingMsProvider = { 5_000L },
            onBack = {},
            onDraftChanged = {},
            onDraftPeekChange = {},
            onLockWord = {},
            onFullWordPeekChange = {},
            onRevealNext = {},
            onStartContactCountdown = {},
            onContactBlocked = {},
            onContactMatched = {},
            onRequestReset = {},
            onDismissReset = {},
            onConfirmNewWord = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun ContactRevealPreview() {
    HandoffTheme(accent = HandoffColors.Contact) {
        ContactContent(
            uiState = ContactUiState(
                phase = ContactPhase.REVEAL,
                secretWord = "PARADOX",
                revealedCount = 3,
            ),
            contactRemainingMsProvider = { 3_400L },
            onBack = {},
            onDraftChanged = {},
            onDraftPeekChange = {},
            onLockWord = {},
            onFullWordPeekChange = {},
            onRevealNext = {},
            onStartContactCountdown = {},
            onContactBlocked = {},
            onContactMatched = {},
            onRequestReset = {},
            onDismissReset = {},
            onConfirmNewWord = {},
        )
    }
}
