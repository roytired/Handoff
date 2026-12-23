package com.handoff.app.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

fun handoffColorScheme(accent: Color = HandoffColors.SayAThing) = darkColorScheme(
    primary = accent,
    onPrimary = HandoffColors.OnAccent,
    primaryContainer = HandoffColors.Surface,
    onPrimaryContainer = HandoffColors.TextPrimary,
    secondary = HandoffColors.TextMuted,
    onSecondary = HandoffColors.Background,
    secondaryContainer = HandoffColors.Surface,
    onSecondaryContainer = HandoffColors.TextPrimary,
    background = HandoffColors.Background,
    onBackground = HandoffColors.TextPrimary,
    surface = HandoffColors.Surface,
    onSurface = HandoffColors.TextPrimary,
    surfaceVariant = HandoffColors.SurfaceElevated,
    onSurfaceVariant = HandoffColors.TextMuted,
    surfaceContainerLowest = HandoffColors.Background,
    surfaceContainerLow = HandoffColors.Surface,
    surfaceContainer = HandoffColors.Surface,
    surfaceContainerHigh = HandoffColors.SurfaceElevated,
    surfaceContainerHighest = HandoffColors.SurfaceElevated,
    outline = HandoffColors.Border,
    outlineVariant = HandoffColors.Border,
    error = HandoffColors.Alert,
    onError = HandoffColors.OnAccent,
)

@Composable
fun HandoffTheme(
    accent: Color = HandoffColors.SayAThing,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = handoffColorScheme(accent),
        typography = HandoffTypography,
        shapes = HandoffMaterialShapes,
        content = content,
    )
}
