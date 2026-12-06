package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom Vayu icon set built on a 24x24 grid per UI_SPEC Section 4.
 *
 * - Outline icons use a 1.5px stroke with round caps and joins.
 * - Filled glyphs use solid black paths so callers tint purely via content color / ColorFilter.
 * - Every [ImageVector] is lazily built once and reused across compositions.
 */
object VayuIcons {

    private val BlackFill = SolidColor(Color.Black)

    val Home: ImageVector by lazy {
        vayuIcon(name = "Home") {
            // Pitched roof
            outlinePath {
                moveTo(3.5f, 10.5f)
                lineTo(11.35f, 4.15f)
                arcTo(1.05f, 1.05f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12.65f, 4.15f)
                lineTo(20.5f, 10.5f)
            }
            // Walls with rounded base
            outlinePath {
                moveTo(5.5f, 9.2f)
                lineTo(5.5f, 18.2f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 7.5f, 20.2f)
                lineTo(16.5f, 20.2f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 18.5f, 18.2f)
                lineTo(18.5f, 9.2f)
            }
            // Arched doorway
            outlinePath {
                moveTo(10f, 20.2f)
                lineTo(10f, 15.2f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 14f, 15.2f)
                lineTo(14f, 20.2f)
            }
        }
    }

    val Tracks: ImageVector by lazy {
        vayuIcon(name = "Tracks") {
            // Note head circle
            outlinePath {
                moveTo(12.25f, 17.25f)
                arcTo(3.25f, 3.25f, 0f, isMoreThanHalf = true, isPositiveArc = true, 5.75f, 17.25f)
                arcTo(3.25f, 3.25f, 0f, isMoreThanHalf = true, isPositiveArc = true, 12.25f, 17.25f)
                close()
            }
            // Stem + curved flag
            outlinePath {
                moveTo(12.25f, 17.25f)
                lineTo(12.25f, 4.25f)
                curveTo(12.25f, 6.2f, 17.75f, 7.1f, 17.75f, 10.5f)
            }
        }
    }

    val Albums: ImageVector by lazy {
        vayuIcon(name = "Albums") {
            // Outer disc circle
            outlinePath {
                moveTo(20.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 3.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 20.5f, 12f)
                close()
            }
            // Center spindle dot
            filledPath {
                moveTo(13.6f, 12f)
                arcTo(1.6f, 1.6f, 0f, isMoreThanHalf = true, isPositiveArc = true, 10.4f, 12f)
                arcTo(1.6f, 1.6f, 0f, isMoreThanHalf = true, isPositiveArc = true, 13.6f, 12f)
                close()
            }
        }
    }

    val Folders: ImageVector by lazy {
        vayuIcon(name = "Folders") {
            outlinePath {
                moveTo(3.5f, 7.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5.5f, 5.5f)
                lineTo(9.1f, 5.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 10.3f, 6.1f)
                lineTo(11.7f, 7.9f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 12.9f, 8.5f)
                lineTo(18.5f, 8.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 20.5f, 10.5f)
                lineTo(20.5f, 17f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 18.5f, 19f)
                lineTo(5.5f, 19f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 3.5f, 17f)
                close()
            }
        }
    }

    /**
     * Deviation from spec (requested in 7b-5): three left-aligned lines of decreasing length,
     * with a small play-triangle cue at the lower right so the Playlists nav tab reads distinctly
     * from [Queue] and [Sort].
     */
    val Playlists: ImageVector by lazy {
        vayuIcon(name = "Playlists") {
            outlinePath {
                moveTo(4f, 6.5f)
                lineTo(20f, 6.5f)
                moveTo(4f, 11.5f)
                lineTo(14.5f, 11.5f)
                moveTo(4f, 16.5f)
                lineTo(10.5f, 16.5f)
            }
            outlinePath {
                moveTo(15f, 14f)
                lineTo(19.75f, 16.75f)
                lineTo(15f, 19.5f)
                close()
            }
        }
    }

    val Settings: ImageVector by lazy {
        vayuIcon(name = "Settings") {
            outlinePath {
                // Top horizontal line + vertical tick mark
                moveTo(4f, 8.5f)
                lineTo(20f, 8.5f)
                moveTo(9f, 5.5f)
                lineTo(9f, 11.5f)
                // Bottom horizontal line + vertical tick mark
                moveTo(4f, 15.5f)
                lineTo(20f, 15.5f)
                moveTo(15f, 12.5f)
                lineTo(15f, 18.5f)
            }
        }
    }

    val Lyrics: ImageVector by lazy {
        vayuIcon(name = "Lyrics") {
            // Rounded rectangle frame
            outlinePath {
                moveTo(7f, 4f)
                lineTo(17f, 4f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19.5f, 6.5f)
                lineTo(19.5f, 17.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17f, 20f)
                lineTo(7f, 20f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 4.5f, 17.5f)
                lineTo(4.5f, 6.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 7f, 4f)
                close()
            }
            // Two text lines
            outlinePath {
                moveTo(8f, 10f)
                lineTo(16f, 10f)
                moveTo(8f, 14.5f)
                lineTo(13.5f, 14.5f)
            }
        }
    }

    val Queue: ImageVector by lazy {
        vayuIcon(name = "Queue") {
            outlinePath {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(4f, 12f)
                lineTo(15f, 12f)
                moveTo(4f, 17f)
                lineTo(10f, 17f)
            }
        }
    }

    val Modes: ImageVector by lazy {
        vayuIcon(name = "Modes") {
            outlinePath {
                moveTo(12f, 3.5f)
                quadTo(12f, 12f, 20.5f, 12f)
                quadTo(12f, 12f, 12f, 20.5f)
                quadTo(12f, 12f, 3.5f, 12f)
                quadTo(12f, 12f, 12f, 3.5f)
                close()
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        vayuIcon(name = "ChevronUp") {
            outlinePath {
                moveTo(6.5f, 14.5f)
                lineTo(12f, 9f)
                lineTo(17.5f, 14.5f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        vayuIcon(name = "ChevronDown") {
            outlinePath {
                moveTo(6.5f, 9.5f)
                lineTo(12f, 15f)
                lineTo(17.5f, 9.5f)
            }
        }
    }

    val Expand: ImageVector by lazy {
        vayuIcon(name = "Expand") {
            outlinePath {
                // Top-left bracket
                moveTo(4.5f, 9f)
                lineTo(4.5f, 5.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5.5f, 4.5f)
                lineTo(9f, 4.5f)
                // Top-right bracket
                moveTo(15f, 4.5f)
                lineTo(18.5f, 4.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19.5f, 5.5f)
                lineTo(19.5f, 9f)
                // Bottom-right bracket
                moveTo(19.5f, 15f)
                lineTo(19.5f, 18.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 18.5f, 19.5f)
                lineTo(15f, 19.5f)
                // Bottom-left bracket
                moveTo(9f, 19.5f)
                lineTo(5.5f, 19.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 4.5f, 18.5f)
                lineTo(4.5f, 15f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        vayuIcon(name = "Moon") {
            outlinePath {
                moveTo(19.5f, 14.2f)
                arcTo(8.2f, 8.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 9.8f, 4.5f)
                arcTo(7.2f, 7.2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 19.5f, 14.2f)
                close()
            }
        }
    }

    val Search: ImageVector by lazy {
        vayuIcon(name = "Search") {
            outlinePath {
                moveTo(17f, 10.75f)
                arcTo(6.25f, 6.25f, 0f, isMoreThanHalf = true, isPositiveArc = true, 4.5f, 10.75f)
                arcTo(6.25f, 6.25f, 0f, isMoreThanHalf = true, isPositiveArc = true, 17f, 10.75f)
                close()
            }
            outlinePath {
                moveTo(15.2f, 15.2f)
                lineTo(19.5f, 19.5f)
            }
        }
    }

    val Filters: ImageVector by lazy {
        vayuIcon(name = "Filters") {
            outlinePath {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(7f, 12f)
                lineTo(17f, 12f)
                moveTo(10f, 17f)
                lineTo(14f, 17f)
            }
        }
    }

    val Sort: ImageVector by lazy {
        vayuIcon(name = "Sort") {
            outlinePath {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(4f, 12f)
                lineTo(15f, 12f)
                moveTo(4f, 17f)
                lineTo(10f, 17f)
            }
        }
    }

    val Close: ImageVector by lazy {
        vayuIcon(name = "Close") {
            outlinePath {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }
    }

    val Back: ImageVector by lazy {
        vayuIcon(name = "Back") {
            outlinePath {
                moveTo(19f, 12f)
                lineTo(5f, 12f)
                moveTo(11f, 6f)
                lineTo(5f, 12f)
                lineTo(11f, 18f)
            }
        }
    }

    val Check: ImageVector by lazy {
        vayuIcon(name = "Check") {
            outlinePath {
                moveTo(5f, 12.5f)
                lineTo(9.5f, 17f)
                lineTo(19f, 7.5f)
            }
        }
    }

    val FavoriteOutline: ImageVector by lazy {
        vayuIcon(name = "FavoriteOutline") {
            outlinePath {
                moveTo(12f, 7.6f)
                curveTo(10.2f, 4.5f, 4.2f, 5.0f, 4.2f, 9.5f)
                curveTo(4.2f, 14.0f, 12f, 19.2f, 12f, 19.2f)
                curveTo(12f, 19.2f, 19.8f, 14.0f, 19.8f, 9.5f)
                curveTo(19.8f, 5.0f, 13.8f, 4.5f, 12f, 7.6f)
                close()
            }
        }
    }

    val Favorite: ImageVector by lazy {
        vayuIcon(name = "Favorite") {
            filledPath {
                moveTo(12f, 7.2f)
                curveTo(10.1f, 4.0f, 3.8f, 4.6f, 3.8f, 9.4f)
                curveTo(3.8f, 14.3f, 12f, 19.7f, 12f, 19.7f)
                curveTo(12f, 19.7f, 20.2f, 14.3f, 20.2f, 9.4f)
                curveTo(20.2f, 4.6f, 13.9f, 4.0f, 12f, 7.2f)
                close()
            }
        }
    }

    val Play: ImageVector by lazy {
        vayuIcon(name = "Play") {
            filledPath {
                moveTo(6.5f, 6.4f)
                curveTo(6.5f, 5.1f, 7.9f, 4.3f, 9.0f, 5.0f)
                lineTo(18.2f, 10.6f)
                curveTo(19.3f, 11.2f, 19.3f, 12.8f, 18.2f, 13.4f)
                lineTo(9.0f, 19.0f)
                curveTo(7.9f, 19.7f, 6.5f, 18.9f, 6.5f, 17.6f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        vayuIcon(name = "Pause") {
            path(
                stroke = BlackFill,
                strokeLineWidth = 4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(8.25f, 6f)
                lineTo(8.25f, 18f)
                moveTo(15.75f, 6f)
                lineTo(15.75f, 18f)
            }
        }
    }

    val Next: ImageVector by lazy {
        vayuIcon(name = "Next") {
            filledPath {
                moveTo(5.5f, 6.7f)
                curveTo(5.5f, 5.5f, 6.8f, 4.8f, 7.8f, 5.5f)
                lineTo(15.2f, 10.7f)
                curveTo(16.0f, 11.3f, 16.0f, 12.7f, 15.2f, 13.3f)
                lineTo(7.8f, 18.5f)
                curveTo(6.8f, 19.2f, 5.5f, 18.5f, 5.5f, 17.3f)
                close()
            }
            filledPath {
                moveTo(17f, 6.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19f, 6.5f)
                lineTo(19f, 17.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17f, 17.5f)
                close()
            }
        }
    }

    val Previous: ImageVector by lazy {
        vayuIcon(name = "Previous") {
            filledPath {
                moveTo(5f, 6.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 7f, 6.5f)
                lineTo(7f, 17.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5f, 17.5f)
                close()
            }
            filledPath {
                moveTo(18.5f, 6.7f)
                curveTo(18.5f, 5.5f, 17.2f, 4.8f, 16.2f, 5.5f)
                lineTo(8.8f, 10.7f)
                curveTo(8.0f, 11.3f, 8.0f, 12.7f, 8.8f, 13.3f)
                lineTo(16.2f, 18.5f)
                curveTo(17.2f, 19.2f, 18.5f, 18.5f, 18.5f, 17.3f)
                close()
            }
        }
    }

    val Rewind10: ImageVector by lazy {
        vayuIcon(name = "Rewind10") {
            // Open counter-clockwise circular track from top (12, 4.75) around right/bottom/left to (5.25, 9)
            outlinePath {
                moveTo(11.6f, 4.75f)
                arcTo(7.5f, 7.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 5.2f, 9f)
            }
            // Filled counter-clockwise arrowhead pointing left at top
            filledPath {
                moveTo(12.2f, 2.3f)
                lineTo(8.3f, 4.75f)
                lineTo(12.2f, 7.2f)
                close()
            }
            // "10" label inside the ring
            outlinePath {
                moveTo(8.6f, 11.3f)
                lineTo(9.8f, 10.4f)
                lineTo(9.8f, 15.6f)
            }
            outlinePath {
                moveTo(13.8f, 10.4f)
                arcTo(1.55f, 1.55f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15.35f, 11.95f)
                lineTo(15.35f, 14.05f)
                arcTo(1.55f, 1.55f, 0f, isMoreThanHalf = false, isPositiveArc = true, 13.8f, 15.6f)
                arcTo(1.55f, 1.55f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12.25f, 14.05f)
                lineTo(12.25f, 11.95f)
                arcTo(1.55f, 1.55f, 0f, isMoreThanHalf = false, isPositiveArc = true, 13.8f, 10.4f)
                close()
            }
        }
    }

    val Forward10: ImageVector by lazy {
        vayuIcon(name = "Forward10") {
            // Open clockwise circular track from top (12.4, 4.75) around left/bottom/right to (18.8, 9)
            outlinePath {
                moveTo(12.4f, 4.75f)
                arcTo(7.5f, 7.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 18.8f, 9f)
            }
            // Filled clockwise arrowhead pointing right at top
            filledPath {
                moveTo(11.8f, 2.3f)
                lineTo(15.7f, 4.75f)
                lineTo(11.8f, 7.2f)
                close()
            }
            // "10" label inside the ring
            outlinePath {
                moveTo(8.6f, 11.3f)
                lineTo(9.8f, 10.4f)
                lineTo(9.8f, 15.6f)
            }
            outlinePath {
                moveTo(13.8f, 10.4f)
                arcTo(1.55f, 1.55f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15.35f, 11.95f)
                lineTo(15.35f, 14.05f)
                arcTo(1.55f, 1.55f, 0f, isMoreThanHalf = false, isPositiveArc = true, 13.8f, 15.6f)
                arcTo(1.55f, 1.55f, 0f, isMoreThanHalf = false, isPositiveArc = true, 12.25f, 14.05f)
                lineTo(12.25f, 11.95f)
                arcTo(1.55f, 1.55f, 0f, isMoreThanHalf = false, isPositiveArc = true, 13.8f, 10.4f)
                close()
            }
        }
    }

    val More: ImageVector by lazy {
        vayuIcon(name = "More") {
            // Three vertical dots with 2.7px diameter (equivalent to 2.7px round-cap stroke)
            filledPath {
                dotAt(12f, 6f, radius = 1.35f)
                dotAt(12f, 12f, radius = 1.35f)
                dotAt(12f, 18f, radius = 1.35f)
            }
        }
    }

    private inline fun vayuIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector = ImageVector.Builder(
        name = "Vayu.$name",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply(block).build()

    private inline fun ImageVector.Builder.outlinePath(
        block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
    ) {
        path(
            fill = null,
            stroke = BlackFill,
            strokeLineWidth = 1.5f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }

    private inline fun ImageVector.Builder.filledPath(
        block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
    ) {
        path(
            fill = BlackFill,
            pathFillType = PathFillType.NonZero,
            pathBuilder = block,
        )
    }

    private fun androidx.compose.ui.graphics.vector.PathBuilder.dotAt(
        cx: Float,
        cy: Float,
        radius: Float,
    ) {
        moveTo(cx + radius, cy)
        arcTo(radius, radius, 0f, isMoreThanHalf = true, isPositiveArc = true, cx - radius, cy)
        arcTo(radius, radius, 0f, isMoreThanHalf = true, isPositiveArc = true, cx + radius, cy)
        close()
    }
}
