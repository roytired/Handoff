package com.handoff.app.spectrum

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.handoff.app.core.theme.HandoffColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom 60-120fps semicircular intuition dial.
 * Reads [needleAngleProvider] ONLY inside the [Canvas] draw lambda so dragging never triggers
 * outer recompositions.
 */
@Composable
fun SpectrumDialCanvas(
    phase: SpectrumPhase,
    targetAngleDeg: Float,
    needleAngleProvider: () -> Float,
    onDragAngle: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = HandoffColors.Spectrum
    val latestOnDrag by rememberUpdatedState(onDragAngle)
    val isDraggable = phase == SpectrumPhase.GROUP_GUESS

    // Shutter covers the target bands in GROUP_GUESS and animates open in REVEAL
    val shutterAlpha by animateFloatAsState(
        targetValue = if (phase == SpectrumPhase.GROUP_GUESS) 1f else 0f,
        animationSpec = tween(durationMillis = if (phase == SpectrumPhase.REVEAL) 520 else 180),
        label = "shutterRevealAlpha",
    )

    Canvas(
        modifier = modifier
            .widthIn(max = 440.dp)
            .fillMaxWidth()
            .aspectRatio(1.78f)
            .pointerInput(isDraggable) {
                if (!isDraggable) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val pivotX = size.width / 2f
                    val pivotY = size.height - 20.dp.toPx()

                    fun dispatch(pos: Offset) {
                        val deg = SpectrumEngine.pointerToAngleDeg(
                            dx = pos.x - pivotX,
                            dy = pos.y - pivotY,
                        )
                        latestOnDrag(deg)
                    }

                    dispatch(down.position)
                    do {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.pressed) {
                            dispatch(change.position)
                            change.consume()
                        }
                    } while (change.pressed)
                }
            },
    ) {
        val pivotY = size.height - 20.dp.toPx()
        val pivot = Offset(size.width / 2f, pivotY)
        val radius = minOf(size.width / 2f - 14.dp.toPx(), pivotY - 12.dp.toPx())
            .coerceAtLeast(40f)
        val arcTopLeft = Offset(pivot.x - radius, pivot.y - radius)
        val arcSize = Size(radius * 2f, radius * 2f)

        // Base semicircular dark dish
        drawArc(
            color = HandoffColors.Surface,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = arcTopLeft,
            size = arcSize,
        )

        // Concentric target scoring bands (visible under shutter; revealed smoothly)
        drawTargetBand(
            centerAngleDeg = targetAngleDeg,
            halfWidthDeg = SpectrumEngine.BAND_2_PTS_HALF_DEG,
            color = accent.copy(alpha = 0.35f),
            topLeft = arcTopLeft,
            size = arcSize,
        )
        drawTargetBand(
            centerAngleDeg = targetAngleDeg,
            halfWidthDeg = SpectrumEngine.BAND_3_PTS_HALF_DEG,
            color = accent.copy(alpha = 0.70f),
            topLeft = arcTopLeft,
            size = arcSize,
        )
        drawTargetBand(
            centerAngleDeg = targetAngleDeg,
            halfWidthDeg = SpectrumEngine.BAND_4_PTS_HALF_DEG,
            color = HandoffColors.TextPrimary,
            topLeft = arcTopLeft,
            size = arcSize,
        )

        // Shutter covering target bands during Group Guess & fading away on Reveal
        if (shutterAlpha > 0.005f) {
            drawArc(
                color = HandoffColors.Surface.copy(alpha = shutterAlpha),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = arcTopLeft,
                size = arcSize,
            )
        }

        // Precision degree tick marks along the outer perimeter
        for (deg in 0..180 step 10) {
            val isMajor = deg % 30 == 0
            val tickLen = if (isMajor) 10.dp.toPx() else 5.dp.toPx()
            val rad = (180.0 + deg) * PI / 180.0
            val outer = Offset(
                x = pivot.x + radius * cos(rad).toFloat(),
                y = pivot.y + radius * sin(rad).toFloat(),
            )
            val inner = Offset(
                x = pivot.x + (radius - tickLen) * cos(rad).toFloat(),
                y = pivot.y + (radius - tickLen) * sin(rad).toFloat(),
            )
            drawLine(
                color = HandoffColors.Border.copy(alpha = if (isMajor) 0.95f else 0.55f),
                start = inner,
                end = outer,
                strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Crisp 1.dp outer arc hairline + baseline
        drawArc(
            color = HandoffColors.Border,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 1.5.dp.toPx()),
        )
        drawLine(
            color = HandoffColors.Border,
            start = Offset(pivot.x - radius, pivot.y),
            end = Offset(pivot.x + radius, pivot.y),
            strokeWidth = 1.5.dp.toPx(),
        )

        // Draggable Cyan needle (shown in GROUP_GUESS and REVEAL)
        if (phase != SpectrumPhase.CLUE_PEEK) {
            val angleDeg = needleAngleProvider().coerceIn(0f, 180f)
            val rad = (180.0 + angleDeg) * PI / 180.0
            val tipRadius = radius - 6.dp.toPx()
            val tip = Offset(
                x = pivot.x + tipRadius * cos(rad).toFloat(),
                y = pivot.y + tipRadius * sin(rad).toFloat(),
            )
            drawLine(
                color = accent,
                start = pivot,
                end = tip,
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = accent,
                radius = 7.dp.toPx(),
                center = tip,
            )
            drawCircle(
                color = HandoffColors.OnAccent,
                radius = 3.dp.toPx(),
                center = tip,
            )
        }

        // Center hardware pivot hub
        drawCircle(
            color = HandoffColors.Background,
            radius = 12.dp.toPx(),
            center = pivot,
        )
        drawCircle(
            color = if (phase == SpectrumPhase.CLUE_PEEK) HandoffColors.Border else accent,
            radius = 12.dp.toPx(),
            center = pivot,
            style = Stroke(width = 2.dp.toPx()),
        )
        drawCircle(
            color = HandoffColors.TextPrimary,
            radius = 4.dp.toPx(),
            center = pivot,
        )
    }
}

private fun DrawScope.drawTargetBand(
    centerAngleDeg: Float,
    halfWidthDeg: Float,
    color: Color,
    topLeft: Offset,
    size: Size,
) {
    val start = (centerAngleDeg - halfWidthDeg).coerceIn(0f, 180f)
    val end = (centerAngleDeg + halfWidthDeg).coerceIn(0f, 180f)
    val sweep = (end - start).coerceAtLeast(0f)
    if (sweep <= 0f) return
    drawArc(
        color = color,
        startAngle = 180f + start,
        sweepAngle = sweep,
        useCenter = true,
        topLeft = topLeft,
        size = size,
    )
}
