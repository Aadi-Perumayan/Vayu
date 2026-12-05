package com.example.vayu.ui.adaptive

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class VayuAdaptiveLayoutInfo(
    val widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    val heightSizeClass: WindowHeightSizeClass = WindowHeightSizeClass.Medium,
) {
    val useNavigationRail: Boolean
        get() = widthSizeClass != WindowWidthSizeClass.Compact

    val isLandscapeCompactHeight: Boolean
        get() = heightSizeClass == WindowHeightSizeClass.Compact

    val useTwoPaneMasterDetail: Boolean
        get() = widthSizeClass == WindowWidthSizeClass.Expanded &&
            heightSizeClass != WindowHeightSizeClass.Compact

    val isWideScreen: Boolean
        get() = widthSizeClass != WindowWidthSizeClass.Compact
}

fun WindowSizeClass.toVayuAdaptiveLayoutInfo(): VayuAdaptiveLayoutInfo =
    VayuAdaptiveLayoutInfo(
        widthSizeClass = widthSizeClass,
        heightSizeClass = heightSizeClass,
    )

internal fun computeAdaptiveGridColumns(
    availableWidthDp: Int,
    horizontalPaddingDp: Int = 40,
    minCellWidthDp: Int = 156,
    minColumns: Int = 2,
): Int {
    val usableWidth = (availableWidthDp - horizontalPaddingDp).coerceAtLeast(minCellWidthDp)
    return (usableWidth / minCellWidthDp).coerceAtLeast(minColumns)
}

val LocalVayuAdaptiveLayout = staticCompositionLocalOf { VayuAdaptiveLayoutInfo() }

@Composable
fun CenteredMaxWidthContainer(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 840.dp,
    backgroundColor: Color = Color.Transparent,
    applyEndCutoutInset: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val insetModifier = if (applyEndCutoutInset) {
        Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End))
    } else {
        Modifier
    }
    val backgroundModifier = if (backgroundColor != Color.Transparent) {
        Modifier.background(backgroundColor)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(backgroundModifier)
            .then(insetModifier),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = maxWidth),
            content = content,
        )
    }
}
