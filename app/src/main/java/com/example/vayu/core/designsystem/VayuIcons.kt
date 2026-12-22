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

    val Stats: ImageVector by lazy {
        vayuIcon(name = "Stats") {
            // Baseline + three bar columns matching 24x24 1.5px stroke style
            outlinePath {
                moveTo(4f, 19.5f)
                lineTo(20f, 19.5f)
                // Left bar (medium)
                moveTo(6f, 16.5f)
                lineTo(6f, 11.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 7f, 10.5f)
                lineTo(8f, 10.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 9f, 11.5f)
                lineTo(9f, 16.5f)
                // Center bar (tall)
                moveTo(10.5f, 16.5f)
                lineTo(10.5f, 5.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 11.5f, 4.5f)
                lineTo(12.5f, 4.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 13.5f, 5.5f)
                lineTo(13.5f, 16.5f)
                // Right bar (short)
                moveTo(15f, 16.5f)
                lineTo(15f, 13.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 16f, 12.5f)
                lineTo(17f, 12.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 18f, 13.5f)
                lineTo(18f, 16.5f)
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

    val Menu: ImageVector by lazy {
        vayuIcon(name = "Menu") {
            outlinePath {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                moveTo(4f, 12f)
                lineTo(20f, 12f)
                moveTo(4f, 17f)
                lineTo(20f, 17f)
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

    val Stopwatch: ImageVector by lazy {
        vayuIcon(name = "Stopwatch") {
            outlinePath {
                // Top crown
                moveTo(10f, 3f)
                lineTo(14f, 3f)
                moveTo(12f, 3f)
                lineTo(12f, 6f)
                // Side button
                moveTo(17.8f, 7.2f)
                lineTo(19.4f, 5.6f)
                // Circular body centered at (12, 13.5), r = 7.5
                moveTo(12f, 6f)
                arcTo(7.5f, 7.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 12f, 21f)
                arcTo(7.5f, 7.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 12f, 6f)
                close()
                // Dial hand
                moveTo(12f, 13.5f)
                lineTo(15.2f, 10.3f)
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

    val ChevronRight: ImageVector by lazy {
        vayuIcon(name = "ChevronRight") {
            outlinePath {
                moveTo(9.5f, 6.5f)
                lineTo(15f, 12f)
                lineTo(9.5f, 17.5f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        vayuIcon(name = "ChevronLeft") {
            outlinePath {
                moveTo(14.5f, 6.5f)
                lineTo(9f, 12f)
                lineTo(14.5f, 17.5f)
            }
        }
    }

    val Add: ImageVector by lazy {
        vayuIcon(name = "Add") {
            outlinePath {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val Shuffle: ImageVector by lazy {
        vayuIcon(name = "Shuffle") {
            outlinePath {
                moveTo(4f, 16.5f)
                lineTo(8.5f, 16.5f)
                lineTo(15.5f, 7.5f)
                lineTo(19.5f, 7.5f)
                moveTo(17f, 5f)
                lineTo(19.5f, 7.5f)
                lineTo(17f, 10f)
                moveTo(4f, 7.5f)
                lineTo(8.5f, 7.5f)
                lineTo(10.5f, 10.1f)
                moveTo(13.5f, 13.9f)
                lineTo(15.5f, 16.5f)
                lineTo(19.5f, 16.5f)
                moveTo(17f, 14f)
                lineTo(19.5f, 16.5f)
                lineTo(17f, 19f)
            }
        }
    }

    val Repeat: ImageVector by lazy {
        vayuIcon(name = "Repeat") {
            outlinePath {
                moveTo(17.5f, 4.5f)
                lineTo(20f, 7f)
                lineTo(17.5f, 9.5f)
                moveTo(4.5f, 11.5f)
                lineTo(4.5f, 9.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 7f, 7f)
                lineTo(20f, 7f)
                moveTo(6.5f, 19.5f)
                lineTo(4f, 17f)
                lineTo(6.5f, 14.5f)
                moveTo(19.5f, 12.5f)
                lineTo(19.5f, 14.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17f, 17f)
                lineTo(4f, 17f)
            }
        }
    }

    val RepeatOne: ImageVector by lazy {
        vayuIcon(name = "RepeatOne") {
            outlinePath {
                moveTo(17.5f, 4.5f)
                lineTo(20f, 7f)
                lineTo(17.5f, 9.5f)
                moveTo(4.5f, 11.5f)
                lineTo(4.5f, 9.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 7f, 7f)
                lineTo(20f, 7f)
                moveTo(6.5f, 19.5f)
                lineTo(4f, 17f)
                lineTo(6.5f, 14.5f)
                moveTo(19.5f, 12.5f)
                lineTo(19.5f, 14.5f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17f, 17f)
                lineTo(4f, 17f)
                moveTo(11.3f, 10.7f)
                lineTo(12.4f, 9.8f)
                lineTo(12.4f, 14.2f)
            }
        }
    }

    val PlayNext: ImageVector by lazy {
        vayuIcon(name = "PlayNext") {
            outlinePath {
                moveTo(4f, 7f)
                lineTo(19f, 7f)
                moveTo(4f, 12f)
                lineTo(14f, 12f)
                moveTo(4f, 17f)
                lineTo(12f, 17f)
            }
            outlinePath {
                moveTo(15.5f, 14f)
                lineTo(20f, 16.75f)
                lineTo(15.5f, 19.5f)
                close()
            }
        }
    }

    val PlaylistAdd: ImageVector by lazy {
        vayuIcon(name = "PlaylistAdd") {
            outlinePath {
                moveTo(4f, 7f)
                lineTo(19f, 7f)
                moveTo(4f, 12f)
                lineTo(15f, 12f)
                moveTo(4f, 17f)
                lineTo(11.5f, 17f)
                moveTo(17f, 13.5f)
                lineTo(17f, 19.5f)
                moveTo(14f, 16.5f)
                lineTo(20f, 16.5f)
            }
        }
    }

    val Person: ImageVector by lazy {
        vayuIcon(name = "Person") {
            outlinePath {
                moveTo(15.5f, 8.2f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 8.5f, 8.2f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 15.5f, 8.2f)
                close()
            }
            outlinePath {
                moveTo(5.5f, 19.5f)
                curveTo(5.5f, 15.8f, 8.4f, 14f, 12f, 14f)
                curveTo(15.6f, 14f, 18.5f, 15.8f, 18.5f, 19.5f)
            }
        }
    }

    val Artists: ImageVector get() = Person

    val Info: ImageVector by lazy {
        vayuIcon(name = "Info") {
            outlinePath {
                moveTo(20.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 3.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 20.5f, 12f)
                close()
                moveTo(12f, 11.2f)
                lineTo(12f, 16.2f)
            }
            filledPath {
                dotAt(12f, 8.1f, radius = 1f)
            }
        }
    }

    val Share: ImageVector by lazy {
        vayuIcon(name = "Share") {
            outlinePath {
                moveTo(19f, 6f)
                arcTo(2.2f, 2.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 14.6f, 6f)
                arcTo(2.2f, 2.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 19f, 6f)
                close()
                moveTo(9.4f, 12f)
                arcTo(2.2f, 2.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 5f, 12f)
                arcTo(2.2f, 2.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 9.4f, 12f)
                close()
                moveTo(19f, 18f)
                arcTo(2.2f, 2.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 14.6f, 18f)
                arcTo(2.2f, 2.2f, 0f, isMoreThanHalf = true, isPositiveArc = true, 19f, 18f)
                close()
                moveTo(9.1f, 10.9f)
                lineTo(14.9f, 7.1f)
                moveTo(9.1f, 13.1f)
                lineTo(14.9f, 16.9f)
            }
        }
    }

    val Delete: ImageVector by lazy {
        vayuIcon(name = "Delete") {
            outlinePath {
                moveTo(4.5f, 7f)
                lineTo(19.5f, 7f)
                moveTo(9.5f, 7f)
                lineTo(9.5f, 5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 10.5f, 4f)
                lineTo(13.5f, 4f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 14.5f, 5f)
                lineTo(14.5f, 7f)
                moveTo(6.5f, 7f)
                lineTo(7.4f, 18.2f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 9.4f, 20f)
                lineTo(14.6f, 20f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 16.6f, 18.2f)
                lineTo(17.5f, 7f)
                moveTo(10.2f, 10.8f)
                lineTo(10.4f, 16.2f)
                moveTo(13.8f, 10.8f)
                lineTo(13.6f, 16.2f)
            }
        }
    }

    val Equalizer: ImageVector by lazy {
        vayuIcon(name = "Equalizer") {
            outlinePath {
                moveTo(6.5f, 5f)
                lineTo(6.5f, 19f)
                moveTo(4.5f, 9.5f)
                lineTo(8.5f, 9.5f)
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(10f, 15f)
                lineTo(14f, 15f)
                moveTo(17.5f, 5f)
                lineTo(17.5f, 19f)
                moveTo(15.5f, 11f)
                lineTo(19.5f, 11f)
            }
        }
    }

    val Visualizer: ImageVector by lazy {
        vayuIcon(name = "Visualizer") {
            outlinePath {
                moveTo(4.5f, 10f)
                lineTo(4.5f, 14f)
                moveTo(8.25f, 7f)
                lineTo(8.25f, 17f)
                moveTo(12f, 4.5f)
                lineTo(12f, 19.5f)
                moveTo(15.75f, 7f)
                lineTo(15.75f, 17f)
                moveTo(19.5f, 10f)
                lineTo(19.5f, 14f)
            }
        }
    }

    val Focus: ImageVector by lazy {
        vayuIcon(name = "Focus") {
            outlinePath {
                moveTo(4.5f, 9f)
                lineTo(4.5f, 6f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 6f, 4.5f)
                lineTo(9f, 4.5f)
                moveTo(15f, 4.5f)
                lineTo(18f, 4.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19.5f, 6f)
                lineTo(19.5f, 9f)
                moveTo(19.5f, 15f)
                lineTo(19.5f, 18f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 18f, 19.5f)
                lineTo(15f, 19.5f)
                moveTo(9f, 19.5f)
                lineTo(6f, 19.5f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 4.5f, 18f)
                lineTo(4.5f, 15f)
                moveTo(15f, 12f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = true, 9f, 12f)
                arcTo(3f, 3f, 0f, isMoreThanHalf = true, isPositiveArc = true, 15f, 12f)
                close()
            }
        }
    }

    val Bedside: ImageVector by lazy {
        vayuIcon(name = "Bedside") {
            outlinePath {
                moveTo(19f, 12.5f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = true, isPositiveArc = true, 5f, 12.5f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = true, isPositiveArc = true, 19f, 12.5f)
                close()
                moveTo(12f, 8.8f)
                lineTo(12f, 12.5f)
                lineTo(14.8f, 14.3f)
                moveTo(7.2f, 18.2f)
                lineTo(5.8f, 20f)
                moveTo(16.8f, 18.2f)
                lineTo(18.2f, 20f)
            }
        }
    }

    val Edit: ImageVector by lazy {
        vayuIcon(name = "Edit") {
            outlinePath {
                moveTo(4.5f, 19.5f)
                lineTo(8.2f, 18.6f)
                lineTo(18.4f, 8.4f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 18.4f, 6.3f)
                lineTo(17.7f, 5.6f)
                arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 15.6f, 5.6f)
                lineTo(5.4f, 15.8f)
                close()
                moveTo(13.8f, 7.4f)
                lineTo(16.6f, 10.2f)
            }
        }
    }

    val Image: ImageVector by lazy {
        vayuIcon(name = "Image") {
            outlinePath {
                moveTo(6f, 4.5f)
                lineTo(18f, 4.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 20f, 6.5f)
                lineTo(20f, 17.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 18f, 19.5f)
                lineTo(6f, 19.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 4f, 17.5f)
                lineTo(4f, 6.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 6f, 4.5f)
                close()
                moveTo(4.5f, 16.2f)
                lineTo(9.2f, 11.8f)
                lineTo(13.2f, 15.5f)
                lineTo(15.6f, 13.2f)
                lineTo(19.5f, 16.8f)
            }
            filledPath {
                dotAt(15.5f, 8.8f, radius = 1.1f)
            }
        }
    }

    val DragHandle: ImageVector by lazy {
        vayuIcon(name = "DragHandle") {
            outlinePath {
                moveTo(5f, 9.5f)
                lineTo(19f, 9.5f)
                moveTo(5f, 14.5f)
                lineTo(19f, 14.5f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        vayuIcon(name = "Refresh") {
            outlinePath {
                moveTo(19.2f, 10f)
                arcTo(7.5f, 7.5f, 0f, isMoreThanHalf = true, isPositiveArc = false, 18.8f, 15.6f)
                moveTo(16f, 10f)
                lineTo(19.5f, 10f)
                lineTo(19.5f, 6.5f)
            }
        }
    }

    val ImportFile: ImageVector by lazy {
        vayuIcon(name = "ImportFile") {
            outlinePath {
                moveTo(7.5f, 4f)
                lineTo(14f, 4f)
                lineTo(18f, 8f)
                lineTo(18f, 18f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 16f, 20f)
                lineTo(7.5f, 20f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5.5f, 18f)
                lineTo(5.5f, 6f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 7.5f, 4f)
                close()
                moveTo(12f, 10.5f)
                lineTo(12f, 16.5f)
                moveTo(9.5f, 14f)
                lineTo(12f, 16.5f)
                lineTo(14.5f, 14f)
            }
        }
    }

    val Paste: ImageVector by lazy {
        vayuIcon(name = "Paste") {
            outlinePath {
                moveTo(9.5f, 4f)
                lineTo(14.5f, 4f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15.5f, 5f)
                lineTo(15.5f, 6.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 14.5f, 7.5f)
                lineTo(9.5f, 7.5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 8.5f, 6.5f)
                lineTo(8.5f, 5f)
                arcTo(1f, 1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 9.5f, 4f)
                close()
                moveTo(8.5f, 5.8f)
                lineTo(7f, 5.8f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 5f, 7.8f)
                lineTo(5f, 18f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 7f, 20f)
                lineTo(17f, 20f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 19f, 18f)
                lineTo(19f, 7.8f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 17f, 5.8f)
                lineTo(15.5f, 5.8f)
                moveTo(8.5f, 11.5f)
                lineTo(15.5f, 11.5f)
                moveTo(8.5f, 15f)
                lineTo(13.5f, 15f)
            }
        }
    }

    val Reorder: ImageVector by lazy {
        vayuIcon(name = "Reorder") {
            outlinePath {
                moveTo(8f, 6f)
                lineTo(8f, 18f)
                moveTo(5.5f, 8.5f)
                lineTo(8f, 6f)
                lineTo(10.5f, 8.5f)
                moveTo(16f, 18f)
                lineTo(16f, 6f)
                moveTo(13.5f, 15.5f)
                lineTo(16f, 18f)
                lineTo(18.5f, 15.5f)
            }
        }
    }

    val Contrast: ImageVector by lazy {
        vayuIcon(name = "Contrast") {
            outlinePath {
                moveTo(20.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 3.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 20.5f, 12f)
                close()
                moveTo(12f, 3.5f)
                lineTo(12f, 20.5f)
            }
            filledPath {
                moveTo(12f, 3.5f)
                arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 12f, 20.5f)
                close()
            }
        }
    }

    val Palette: ImageVector by lazy {
        vayuIcon(name = "Palette") {
            outlinePath {
                moveTo(12f, 4f)
                arcTo(8f, 8f, 0f, isMoreThanHalf = true, isPositiveArc = false, 20f, 12f)
                curveTo(20f, 10.6f, 18.9f, 9.8f, 17.6f, 9.8f)
                lineTo(15.2f, 9.8f)
                arcTo(1.8f, 1.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, 13.4f, 8f)
                curveTo(13.4f, 6.2f, 14.3f, 4f, 12f, 4f)
                close()
            }
            filledPath {
                dotAt(8.5f, 10.5f, radius = 1.0f)
                dotAt(10.5f, 7.8f, radius = 1.0f)
                dotAt(7.8f, 14f, radius = 1.0f)
            }
        }
    }

    val PlayCircle: ImageVector by lazy {
        vayuIcon(name = "PlayCircle") {
            outlinePath {
                moveTo(20.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 3.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 20.5f, 12f)
                close()
            }
            outlinePath {
                moveTo(10f, 8.8f)
                lineTo(15.6f, 12f)
                lineTo(10f, 15.2f)
                close()
            }
        }
    }

    val Volume: ImageVector by lazy {
        vayuIcon(name = "Volume") {
            outlinePath {
                moveTo(4.5f, 10f)
                lineTo(8.2f, 10f)
                lineTo(13f, 6f)
                lineTo(13f, 18f)
                lineTo(8.2f, 14f)
                lineTo(4.5f, 14f)
                close()
                moveTo(16.2f, 9.2f)
                arcTo(4.2f, 4.2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 16.2f, 14.8f)
                moveTo(18.6f, 7.2f)
                arcTo(7f, 7f, 0f, isMoreThanHalf = false, isPositiveArc = true, 18.6f, 16.8f)
            }
        }
    }

    val Bell: ImageVector by lazy {
        vayuIcon(name = "Bell") {
            outlinePath {
                moveTo(18f, 15.5f)
                lineTo(18f, 10.5f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = true, isPositiveArc = false, 6f, 10.5f)
                lineTo(6f, 15.5f)
                lineTo(4.5f, 17f)
                lineTo(19.5f, 17f)
                close()
                moveTo(10f, 17.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = false, 14f, 17.5f)
            }
        }
    }

    val Battery: ImageVector by lazy {
        vayuIcon(name = "Battery") {
            outlinePath {
                moveTo(5.5f, 7.5f)
                lineTo(17.5f, 7.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19.5f, 9.5f)
                lineTo(19.5f, 14.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17.5f, 16.5f)
                lineTo(5.5f, 16.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 3.5f, 14.5f)
                lineTo(3.5f, 9.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5.5f, 7.5f)
                close()
                moveTo(21f, 10.5f)
                lineTo(21f, 13.5f)
                moveTo(12f, 9.5f)
                lineTo(10f, 12.2f)
                lineTo(12.8f, 12.2f)
                lineTo(11f, 14.5f)
            }
        }
    }

    val BatteryEmpty: ImageVector by lazy {
        vayuIcon(name = "BatteryEmpty") {
            batteryOutlinePaths()
        }
    }

    val BatteryLow: ImageVector by lazy {
        vayuIcon(name = "BatteryLow") {
            batteryOutlinePaths()
            filledPath {
                moveTo(5.2f, 9.2f)
                lineTo(8.8f, 9.2f)
                lineTo(8.8f, 14.8f)
                lineTo(5.2f, 14.8f)
                close()
            }
        }
    }

    val BatteryMedium: ImageVector by lazy {
        vayuIcon(name = "BatteryMedium") {
            batteryOutlinePaths()
            filledPath {
                moveTo(5.2f, 9.2f)
                lineTo(12.8f, 9.2f)
                lineTo(12.8f, 14.8f)
                lineTo(5.2f, 14.8f)
                close()
            }
        }
    }

    val BatteryFull: ImageVector by lazy {
        vayuIcon(name = "BatteryFull") {
            batteryOutlinePaths()
            filledPath {
                moveTo(5.2f, 9.2f)
                lineTo(17.8f, 9.2f)
                lineTo(17.8f, 14.8f)
                lineTo(5.2f, 14.8f)
                close()
            }
        }
    }

    private fun ImageVector.Builder.batteryOutlinePaths() {
        outlinePath {
            moveTo(5.5f, 7.5f)
            lineTo(17.5f, 7.5f)
            arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 19.5f, 9.5f)
            lineTo(19.5f, 14.5f)
            arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 17.5f, 16.5f)
            lineTo(5.5f, 16.5f)
            arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 3.5f, 14.5f)
            lineTo(3.5f, 9.5f)
            arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5.5f, 7.5f)
            close()
            moveTo(21f, 10.5f)
            lineTo(21f, 13.5f)
        }
    }

    val Shield: ImageVector by lazy {
        vayuIcon(name = "Shield") {
            outlinePath {
                moveTo(12f, 4f)
                lineTo(18.5f, 6.8f)
                lineTo(18.5f, 11.8f)
                curveTo(18.5f, 15.8f, 15.6f, 18.8f, 12f, 20f)
                curveTo(8.4f, 18.8f, 5.5f, 15.8f, 5.5f, 11.8f)
                lineTo(5.5f, 6.8f)
                close()
            }
        }
    }

    val ExternalLink: ImageVector by lazy {
        vayuIcon(name = "ExternalLink") {
            outlinePath {
                moveTo(14.5f, 5f)
                lineTo(19f, 5f)
                lineTo(19f, 9.5f)
                moveTo(11.5f, 12.5f)
                lineTo(19f, 5f)
                moveTo(18f, 13.5f)
                lineTo(18f, 17.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 16f, 19.5f)
                lineTo(6.5f, 19.5f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 4.5f, 17.5f)
                lineTo(4.5f, 8f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 6.5f, 6f)
                lineTo(10.5f, 6f)
            }
        }
    }

    val Document: ImageVector by lazy {
        vayuIcon(name = "Document") {
            outlinePath {
                moveTo(7.5f, 4f)
                lineTo(14f, 4f)
                lineTo(18f, 8f)
                lineTo(18f, 18f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 16f, 20f)
                lineTo(7.5f, 20f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5.5f, 18f)
                lineTo(5.5f, 6f)
                arcTo(2f, 2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 7.5f, 4f)
                close()
                moveTo(8.5f, 11.5f)
                lineTo(15f, 11.5f)
                moveTo(8.5f, 15f)
                lineTo(13.5f, 15f)
            }
        }
    }

    val Restore: ImageVector by lazy {
        vayuIcon(name = "Restore") {
            outlinePath {
                moveTo(4.8f, 10f)
                arcTo(7.5f, 7.5f, 0f, isMoreThanHalf = true, isPositiveArc = true, 5.4f, 15.8f)
                moveTo(4.5f, 6.5f)
                lineTo(4.5f, 10f)
                lineTo(8f, 10f)
                moveTo(12f, 8.5f)
                lineTo(12f, 12.2f)
                lineTo(14.5f, 13.8f)
            }
        }
    }

    val Rebuild: ImageVector by lazy {
        vayuIcon(name = "Rebuild") {
            outlinePath {
                moveTo(14.6f, 6.2f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 10.1f, 10.7f)
                lineTo(5.2f, 15.6f)
                arcTo(1.7f, 1.7f, 0f, isMoreThanHalf = false, isPositiveArc = false, 7.6f, 18f)
                lineTo(12.5f, 13.1f)
                arcTo(3.5f, 3.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 17f, 8.6f)
                lineTo(14.8f, 10.8f)
                lineTo(12.4f, 8.4f)
                close()
            }
        }
    }

    val LocateTrack: ImageVector by lazy {
        vayuIcon(name = "LocateTrack") {
            outlinePath {
                moveTo(18f, 12f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = true, isPositiveArc = true, 6f, 12f)
                arcTo(6f, 6f, 0f, isMoreThanHalf = true, isPositiveArc = true, 18f, 12f)
                close()
                moveTo(12f, 3.5f)
                lineTo(12f, 6f)
                moveTo(12f, 18f)
                lineTo(12f, 20.5f)
                moveTo(3.5f, 12f)
                lineTo(6f, 12f)
                moveTo(18f, 12f)
                lineTo(20.5f, 12f)
            }
            filledPath {
                dotAt(12f, 12f, radius = 2f)
            }
        }
    }

    val Pin: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        vayuIcon("Pin") {
            outlinePath {
                moveTo(9f, 4f)
                lineTo(15f, 4f)
                moveTo(10f, 4f)
                lineTo(9.5f, 10f)
                lineTo(6.5f, 13.5f)
                lineTo(17.5f, 13.5f)
                lineTo(14.5f, 10f)
                lineTo(14f, 4f)
                moveTo(12f, 13.5f)
                lineTo(12f, 20.5f)
            }
        }
    }

    val Bolt: ImageVector by lazy {
        vayuIcon(name = "Bolt") {
            filledPath {
                moveTo(13.2f, 2.5f)
                lineTo(5.8f, 13.2f)
                lineTo(11.3f, 13.2f)
                lineTo(10.5f, 21.5f)
                lineTo(18.2f, 10.6f)
                lineTo(12.6f, 10.6f)
                close()
            }
        }
    }

    val Postcard: ImageVector by lazy {
        vayuIcon(name = "Postcard") {
            outlinePath {
                moveTo(4.0f, 5.5f)
                lineTo(20.0f, 5.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 21.5f, 7.0f)
                lineTo(21.5f, 17.0f)
                arcTo(1.5f, 1.5f, 0f, false, true, 20.0f, 18.5f)
                lineTo(4.0f, 18.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 2.5f, 17.0f)
                lineTo(2.5f, 7.0f)
                arcTo(1.5f, 1.5f, 0f, false, true, 4.0f, 5.5f)
                close()
            }
            outlinePath {
                moveTo(11.5f, 7.5f)
                lineTo(11.5f, 16.5f)
                moveTo(5.5f, 10.0f)
                lineTo(9.0f, 10.0f)
                moveTo(5.5f, 13.0f)
                lineTo(8.5f, 13.0f)
            }
            outlinePath {
                moveTo(15.0f, 8.5f)
                lineTo(18.5f, 8.5f)
                lineTo(18.5f, 12.0f)
                lineTo(15.0f, 12.0f)
                close()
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
