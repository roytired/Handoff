package com.handoff.app.core.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Minimalist geometric 24dp stroke icons tailored to Handoff's dark hardware aesthetic.
 * Avoids pulling in the heavy material-icons-extended library.
 */
object HandoffIcons {
    private val stroke = SolidColor(Color.White)

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    val ArrowBack: ImageVector by lazy {
        icon("ArrowBack") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 12f)
                lineTo(5f, 12f)
                moveTo(11f, 6f)
                lineTo(5f, 12f)
                lineTo(11f, 18f)
            }
        }
    }

    val VolumeOn: ImageVector by lazy {
        icon("VolumeOn") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 9.5f)
                lineTo(8.5f, 9.5f)
                lineTo(13.5f, 5.5f)
                lineTo(13.5f, 18.5f)
                lineTo(8.5f, 14.5f)
                lineTo(4f, 14.5f)
                close()
            }
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(16.8f, 9.2f)
                curveTo(17.9f, 10.6f, 17.9f, 13.4f, 16.8f, 14.8f)
                moveTo(19.3f, 6.8f)
                curveTo(21.4f, 9.6f, 21.4f, 14.4f, 19.3f, 17.2f)
            }
        }
    }

    val VolumeOff: ImageVector by lazy {
        icon("VolumeOff") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 9.5f)
                lineTo(8.5f, 9.5f)
                lineTo(13.5f, 5.5f)
                lineTo(13.5f, 18.5f)
                lineTo(8.5f, 14.5f)
                lineTo(4f, 14.5f)
                close()
            }
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(16.5f, 9.5f)
                lineTo(21f, 14.5f)
                moveTo(21f, 9.5f)
                lineTo(16.5f, 14.5f)
            }
        }
    }

    val Pause: ImageVector by lazy {
        icon("Pause") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
                moveTo(8.5f, 6f)
                lineTo(8.5f, 18f)
                moveTo(15.5f, 6f)
                lineTo(15.5f, 18f)
            }
        }
    }

    val Play: ImageVector by lazy {
        icon("Play") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(7.5f, 5.5f)
                lineTo(18.5f, 12f)
                lineTo(7.5f, 18.5f)
                close()
            }
        }
    }

    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(20f, 12f)
                arcTo(8f, 8f, 0f, true, true, 17.5f, 6.2f)
                moveTo(20f, 4.5f)
                lineTo(20f, 8.8f)
                lineTo(15.7f, 8.8f)
            }
        }
    }

    val SwapHoriz: ImageVector by lazy {
        icon("SwapHoriz") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 8.5f)
                lineTo(19f, 8.5f)
                moveTo(15.5f, 5f)
                lineTo(19f, 8.5f)
                lineTo(15.5f, 12f)
                moveTo(19f, 15.5f)
                lineTo(5f, 15.5f)
                moveTo(8.5f, 12f)
                lineTo(5f, 15.5f)
                lineTo(8.5f, 19f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        icon("Eye") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(2.5f, 12f)
                curveTo(5.2f, 7.2f, 8.5f, 5.5f, 12f, 5.5f)
                curveTo(15.5f, 5.5f, 18.8f, 7.2f, 21.5f, 12f)
                curveTo(18.8f, 16.8f, 15.5f, 18.5f, 12f, 18.5f)
                curveTo(8.5f, 18.5f, 5.2f, 16.8f, 2.5f, 12f)
                close()
            }
            path(stroke = stroke, strokeLineWidth = 1.9f) {
                moveTo(12f, 9.2f)
                arcTo(2.8f, 2.8f, 0f, true, true, 11.99f, 9.2f)
            }
        }
    }

    val EyeOff: ImageVector by lazy {
        icon("EyeOff") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3f, 3f)
                lineTo(21f, 21f)
                moveTo(9.8f, 6f)
                curveTo(10.5f, 5.7f, 11.2f, 5.5f, 12f, 5.5f)
                curveTo(15.5f, 5.5f, 18.8f, 7.2f, 21.5f, 12f)
                curveTo(20.6f, 13.6f, 19.6f, 14.9f, 18.4f, 15.9f)
                moveTo(14.5f, 18f)
                curveTo(13.7f, 18.3f, 12.9f, 18.5f, 12f, 18.5f)
                curveTo(8.5f, 18.5f, 5.2f, 16.8f, 2.5f, 12f)
                curveTo(3.6f, 10.1f, 4.9f, 8.6f, 6.4f, 7.5f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        icon("Plus") {
            path(stroke = stroke, strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        icon("Minus") {
            path(stroke = stroke, strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round) {
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            path(stroke = stroke, strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            path(stroke = stroke, strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 12.5f)
                lineTo(10f, 17.5f)
                lineTo(19.5f, 7f)
            }
        }
    }
}
