package com.example.vayu.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class VayuSpacing(
    val iconGap: Dp = 4.dp,
    val compact: Dp = 8.dp,
    val standard: Dp = 12.dp,
    val component: Dp = 16.dp,
    val screenHorizontal: Dp = 20.dp,
    val section: Dp = 24.dp,
    val largeSection: Dp = 32.dp,
    val minTouchTarget: Dp = 48.dp,
)

val LocalVayuSpacing = staticCompositionLocalOf { VayuSpacing() }
