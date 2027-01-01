package com.egobecau.lifeassistant.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Minimal geometric stroke icons built purely on Compose graphics primitives
 * so the UI has zero dependency on material-icons-extended.
 */
object RhineIcons {
    private val ink = SolidColor(Color.Black)

    private fun strokeIcon(name: String, build: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(build).build()

    val Exchange: ImageVector by lazy {
        strokeIcon("Exchange") {
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // Top arrow right
                moveTo(4f, 8.5f)
                lineTo(19f, 8.5f)
                moveTo(15f, 4.5f)
                lineTo(19.5f, 8.5f)
                lineTo(15f, 12.5f)
                // Bottom arrow left
                moveTo(20f, 15.5f)
                lineTo(5f, 15.5f)
                moveTo(9f, 11.5f)
                lineTo(4.5f, 15.5f)
                lineTo(9f, 19.5f)
            }
        }
    }

    val Toolbox: ImageVector by lazy {
        strokeIcon("Toolbox") {
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                // 2x2 architectural module grid
                moveTo(4f, 4f)
                horizontalLineTo(10.5f)
                verticalLineTo(10.5f)
                horizontalLineTo(4f)
                close()
                moveTo(13.5f, 4f)
                horizontalLineTo(20f)
                verticalLineTo(10.5f)
                horizontalLineTo(13.5f)
                close()
                moveTo(4f, 13.5f)
                horizontalLineTo(10.5f)
                verticalLineTo(20f)
                horizontalLineTo(4f)
                close()
                moveTo(13.5f, 13.5f)
                horizontalLineTo(20f)
                verticalLineTo(20f)
                horizontalLineTo(13.5f)
                close()
            }
        }
    }

    val Refresh: ImageVector by lazy {
        strokeIcon("Refresh") {
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(19.5f, 12f)
                arcTo(7.5f, 7.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 17.3f, 6.7f)
                moveTo(19.5f, 4.5f)
                lineTo(19.5f, 8.8f)
                lineTo(15.2f, 8.8f)
            }
        }
    }

    val Add: ImageVector by lazy {
        strokeIcon("Add") {
            path(
                stroke = ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val EditList: ImageVector by lazy {
        strokeIcon("EditList") {
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4f, 7f)
                lineTo(15f, 7f)
                moveTo(4f, 12f)
                lineTo(12f, 12f)
                moveTo(4f, 17f)
                lineTo(10f, 17f)
                moveTo(16.5f, 10.5f)
                lineTo(16.5f, 19f)
                moveTo(14f, 13f)
                lineTo(16.5f, 10.5f)
                lineTo(19f, 13f)
                moveTo(14f, 16.5f)
                lineTo(16.5f, 19f)
                lineTo(19f, 16.5f)
            }
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check") {
            path(
                stroke = ink,
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 12.5f)
                lineTo(9.5f, 17f)
                lineTo(19f, 7.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("Close") {
            path(
                stroke = ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(11f, 4.5f)
                arcTo(6.5f, 6.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 11f, 17.5f)
                arcTo(6.5f, 6.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 11f, 4.5f)
                moveTo(16f, 16f)
                lineTo(20f, 20f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        strokeIcon("ChevronUp") {
            path(
                stroke = ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 15f)
                lineTo(12f, 9.5f)
                lineTo(17.5f, 15f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        strokeIcon("ChevronDown") {
            path(
                stroke = ink,
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(6.5f, 9.5f)
                lineTo(12f, 15f)
                lineTo(17.5f, 9.5f)
            }
        }
    }

    val Delete: ImageVector by lazy {
        strokeIcon("Delete") {
            path(
                stroke = ink,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(4.5f, 7f)
                lineTo(19.5f, 7f)
                moveTo(9f, 7f)
                lineTo(9.8f, 4.5f)
                lineTo(14.2f, 4.5f)
                lineTo(15f, 7f)
                moveTo(6.5f, 7f)
                lineTo(7.4f, 19.5f)
                lineTo(16.6f, 19.5f)
                lineTo(17.5f, 7f)
                moveTo(10f, 11f)
                lineTo(10f, 16f)
                moveTo(14f, 11f)
                lineTo(14f, 16f)
            }
        }
    }

    val Backspace: ImageVector by lazy {
        strokeIcon("Backspace") {
            path(
                stroke = ink,
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 6f)
                lineTo(20f, 6f)
                lineTo(20f, 18f)
                lineTo(9f, 18f)
                lineTo(3.5f, 12f)
                close()
                moveTo(12f, 9.5f)
                lineTo(17f, 14.5f)
                moveTo(17f, 9.5f)
                lineTo(12f, 14.5f)
            }
        }
    }

    val Keyboard: ImageVector by lazy {
        strokeIcon("Keyboard") {
            path(
                stroke = ink,
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3.5f, 6f)
                horizontalLineTo(20.5f)
                verticalLineTo(18f)
                horizontalLineTo(3.5f)
                close()
                moveTo(7f, 9.5f)
                lineTo(8.5f, 9.5f)
                moveTo(11.25f, 9.5f)
                lineTo(12.75f, 9.5f)
                moveTo(15.5f, 9.5f)
                lineTo(17f, 9.5f)
                moveTo(7f, 12.5f)
                lineTo(8.5f, 12.5f)
                moveTo(11.25f, 12.5f)
                lineTo(12.75f, 12.5f)
                moveTo(15.5f, 12.5f)
                lineTo(17f, 12.5f)
                moveTo(8f, 15.3f)
                lineTo(16f, 15.3f)
            }
        }
    }

    val ExternalLink: ImageVector by lazy {
        strokeIcon("ExternalLink") {
            path(
                stroke = ink,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(14f, 5f)
                lineTo(19f, 5f)
                lineTo(19f, 10f)
                moveTo(19f, 5f)
                lineTo(11f, 13f)
                moveTo(16.5f, 13.5f)
                lineTo(16.5f, 19f)
                lineTo(5f, 19f)
                lineTo(5f, 7.5f)
                lineTo(10.5f, 7.5f)
            }
        }
    }

    val Copy: ImageVector by lazy {
        strokeIcon("Copy") {
            path(
                stroke = ink,
                strokeLineWidth = 1.75f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(9f, 9f)
                horizontalLineTo(19f)
                verticalLineTo(19f)
                horizontalLineTo(9f)
                close()
                moveTo(15f, 9f)
                lineTo(15f, 5f)
                lineTo(5f, 5f)
                lineTo(5f, 15f)
                lineTo(9f, 15f)
            }
        }
    }

    /** Plus over minus, split by a slash: fees and refunds. */
    val Fee: ImageVector by lazy {
        strokeIcon("Fee") {
            path(stroke = ink, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Square) {
                moveTo(6f, 18f)
                lineTo(18f, 6f)
                moveTo(5f, 8f)
                horizontalLineTo(11f)
                moveTo(8f, 5f)
                verticalLineTo(11f)
                moveTo(13f, 17f)
                horizontalLineTo(19f)
            }
        }
    }

    val Receipt: ImageVector by lazy {
        strokeIcon("Receipt") {
            path(stroke = ink, strokeLineWidth = 1.8f, strokeLineJoin = StrokeJoin.Miter) {
                moveTo(6f, 3f)
                horizontalLineTo(18f)
                verticalLineTo(21f)
                lineTo(15f, 19f)
                lineTo(12f, 21f)
                lineTo(9f, 19f)
                lineTo(6f, 21f)
                close()
                moveTo(9f, 8f)
                horizontalLineTo(15f)
                moveTo(9f, 12f)
                horizontalLineTo(15f)
            }
        }
    }

    val More: ImageVector by lazy {
        strokeIcon("More") {
            path(stroke = ink, strokeLineWidth = 3f, strokeLineCap = StrokeCap.Square) {
                for (x in listOf(5f, 12f, 19f)) {
                    moveTo(x, 12f)
                    horizontalLineTo(x + 0.01f)
                }
            }
        }
    }
}
