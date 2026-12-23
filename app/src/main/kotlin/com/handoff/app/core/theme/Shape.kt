package com.handoff.app.core.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object HandoffShapes {
    val ScreenPadding = 20.dp
    val HubTile = RoundedCornerShape(18.dp)
    val Card = RoundedCornerShape(18.dp)
    val TapZone = RoundedCornerShape(26.dp)
    val TapZoneLarge = RoundedCornerShape(28.dp)
    val Pill = CircleShape
    val Chip = RoundedCornerShape(12.dp)
}

val HandoffMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(28.dp),
)
