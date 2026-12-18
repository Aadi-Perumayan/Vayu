package com.example.vayu.core.designsystem

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.vayu.core.model.CardRoundness
import com.example.vayu.core.model.CoverShape
import com.example.vayu.core.model.DockLabelsMode
import com.example.vayu.core.model.LyricsTextSize
import com.example.vayu.core.model.ProgressBarStyle

@Immutable
data class VayuShapes(
    val smallButton: CornerBasedShape = RoundedCornerShape(16.dp),
    val card: CornerBasedShape = RoundedCornerShape(24.dp),
    val smallCard: CornerBasedShape = RoundedCornerShape(14.dp),
    val dialog: CornerBasedShape = RoundedCornerShape(28.dp),
    val artwork: CornerBasedShape = RoundedCornerShape(28.dp),
    val thumbnail: CornerBasedShape = RoundedCornerShape(12.dp),
    val bottomSheet: CornerBasedShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    val topSheet: CornerBasedShape = RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp),
    val navigationDock: CornerBasedShape = RoundedCornerShape(28.dp),
    val cardRadiusDp: Dp = 24.dp,
    val smallCardRadiusDp: Dp = 14.dp,
    val dialogRadiusDp: Dp = 28.dp,
    val bottomSheetRadiusDp: Dp = 32.dp,
    val playButton: Shape = CircleShape,
    val pill: Shape = CircleShape,
)

private val NormalVayuShapes = VayuShapes()

private val SharpVayuShapes = VayuShapes(
    smallButton = RoundedCornerShape(4.dp),
    card = RoundedCornerShape(4.dp),
    smallCard = RoundedCornerShape(4.dp),
    dialog = RoundedCornerShape(4.dp),
    bottomSheet = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
    topSheet = RoundedCornerShape(bottomStart = 4.dp, bottomEnd = 4.dp),
    cardRadiusDp = 4.dp,
    smallCardRadiusDp = 4.dp,
    dialogRadiusDp = 4.dp,
    bottomSheetRadiusDp = 4.dp,
)

private val RoundVayuShapes = VayuShapes(
    smallButton = RoundedCornerShape(24.dp),
    card = RoundedCornerShape(36.dp),
    smallCard = RoundedCornerShape(21.dp),
    dialog = RoundedCornerShape(42.dp),
    bottomSheet = RoundedCornerShape(topStart = 48.dp, topEnd = 48.dp),
    topSheet = RoundedCornerShape(bottomStart = 48.dp, bottomEnd = 48.dp),
    cardRadiusDp = 36.dp,
    smallCardRadiusDp = 21.dp,
    dialogRadiusDp = 42.dp,
    bottomSheetRadiusDp = 48.dp,
)

fun vayuShapesForRoundness(roundness: CardRoundness): VayuShapes = when (roundness) {
    CardRoundness.NORMAL -> NormalVayuShapes
    CardRoundness.SHARP -> SharpVayuShapes
    CardRoundness.ROUND -> RoundVayuShapes
}

fun resolveCoverShape(
    coverShape: CoverShape,
    roundedDefault: Shape,
): Shape = when (coverShape) {
    CoverShape.ROUNDED -> roundedDefault
    CoverShape.SQUARE -> RectangleShape
    CoverShape.CIRCLE -> CircleShape
}

internal fun VayuShapes.toMaterialShapes(): Shapes = Shapes(
    extraSmall = thumbnail,
    small = smallButton,
    medium = card,
    large = artwork,
    extraLarge = navigationDock,
)

val LocalVayuShapes = staticCompositionLocalOf { NormalVayuShapes }
val LocalCardRoundness = staticCompositionLocalOf { CardRoundness.DEFAULT }
val LocalCoverShape = staticCompositionLocalOf { CoverShape.DEFAULT }
val LocalDockLabelsMode = staticCompositionLocalOf { DockLabelsMode.DEFAULT }
val LocalProgressBarStyle = staticCompositionLocalOf { ProgressBarStyle.DEFAULT }
val LocalLyricsTextSize = staticCompositionLocalOf { LyricsTextSize.DEFAULT }
val LocalShowFormatBadge = staticCompositionLocalOf { true }
