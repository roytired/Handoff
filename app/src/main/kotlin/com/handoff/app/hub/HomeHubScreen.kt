package com.handoff.app.hub

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.handoff.app.core.theme.HandoffColors
import com.handoff.app.core.theme.HandoffMonoStyles
import com.handoff.app.core.theme.HandoffShapes
import com.handoff.app.core.theme.HandoffTheme
import com.handoff.app.core.ui.HandoffIconButton
import com.handoff.app.core.ui.HandoffIcons
import com.handoff.app.navigation.HandoffRoute

private data class GameTileSpec(
    val title: String,
    val tag: String,
    val accent: Color,
    val route: HandoffRoute,
)

private val HubGames = listOf(
    GameTileSpec("Say a Thing", "1V1 CLOCK", HandoffColors.SayAThing, HandoffRoute.SayAThing),
    GameTileSpec("Contact", "WORD LOCK", HandoffColors.Contact, HandoffRoute.Contact),
    GameTileSpec("Impostor", "3–12 BLUFF", HandoffColors.Impostor, HandoffRoute.Impostor),
    GameTileSpec("Blind Time", "REFLEX", HandoffColors.BlindTime, HandoffRoute.BlindTime),
    GameTileSpec("Forehead", "TILT PLAY", HandoffColors.Forehead, HandoffRoute.Forehead),
    GameTileSpec("Spectrum", "DIAL GUESS", HandoffColors.Spectrum, HandoffRoute.Spectrum),
)

@Composable
fun HomeHubScreen(
    viewModel: HomeHubViewModel,
    onSelectGame: (HandoffRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HomeHubContent(
        uiState = uiState,
        onToggleMute = viewModel::toggleMute,
        onSelectGame = { route ->
            viewModel.onTileTapped()
            onSelectGame(route)
        },
        modifier = modifier,
    )
}

@Composable
fun HomeHubContent(
    uiState: HomeHubUiState,
    onToggleMute: () -> Unit,
    onSelectGame: (HandoffRoute) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HandoffColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = HandoffShapes.ScreenPadding, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "HANDOFF",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.08.em,
                        fontSize = 24.sp,
                    ),
                    color = HandoffColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "PASS & PLAY",
                    style = HandoffMonoStyles.Badge,
                    color = HandoffColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HandoffIconButton(
                icon = if (uiState.isMuted) HandoffIcons.VolumeOff else HandoffIcons.VolumeOn,
                contentDescription = if (uiState.isMuted) "Unmute sound and haptics" else "Mute sound and haptics",
                tint = if (uiState.isMuted) HandoffColors.TextMuted else HandoffColors.TextPrimary,
                borderColor = if (uiState.isMuted) HandoffColors.Border else HandoffColors.Border,
                onClick = onToggleMute,
            )
        }

        Spacer(Modifier.height(20.dp))

        // 2-column x 3-row hardware tile grid filling available height cleanly
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            for (rowIndex in 0 until 3) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val left = HubGames[rowIndex * 2]
                    val right = HubGames[rowIndex * 2 + 1]
                    HubGameTile(
                        spec = left,
                        onClick = { onSelectGame(left.route) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    HubGameTile(
                        spec = right,
                        onClick = { onSelectGame(right.route) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun HubGameTile(
    spec: GameTileSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "hubTileScale",
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(HandoffShapes.HubTile)
            .background(HandoffColors.Surface)
            .border(
                width = 1.dp,
                color = spec.accent.copy(alpha = 0.34f),
                shape = HandoffShapes.HubTile,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(spec.accent),
            )
            Text(
                text = spec.tag,
                style = HandoffMonoStyles.Badge.copy(fontSize = 11.sp),
                color = HandoffColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Column {
            Text(
                text = spec.title,
                style = MaterialTheme.typography.headlineSmall,
                color = HandoffColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun HomeHubPreview() {
    HandoffTheme {
        HomeHubContent(
            uiState = HomeHubUiState(isMuted = false),
            onToggleMute = {},
            onSelectGame = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF111113, widthDp = 390, heightDp = 844)
@Composable
private fun HomeHubMutedPreview() {
    HandoffTheme {
        HomeHubContent(
            uiState = HomeHubUiState(isMuted = true),
            onToggleMute = {},
            onSelectGame = {},
        )
    }
}
