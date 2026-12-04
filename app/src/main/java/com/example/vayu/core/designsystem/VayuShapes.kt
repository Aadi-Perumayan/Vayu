package com.example.vayu.core.designsystem

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

@Immutable
data class VayuShapes(
    val smallButton: CornerBasedShape = RoundedCornerShape(16.dp),
    val card: CornerBasedShape = RoundedCornerShape(24.dp),
    val artwork: CornerBasedShape = RoundedCornerShape(28.dp),
    val thumbnail: CornerBasedShape = RoundedCornerShape(12.dp),
    val bottomSheet: CornerBasedShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    val navigationDock: CornerBasedShape = RoundedCornerShape(28.dp),
    val playButton: Shape = CircleShape,
    val pill: Shape = CircleShape,
)

internal fun VayuShapes.toMaterialShapes(): Shapes = Shapes(
    extraSmall = thumbnail,
    small = smallButton,
    medium = card,
    large = artwork,
    extraLarge = navigationDock,
)

val LocalVayuShapes = staticCompositionLocalOf { VayuShapes() }
