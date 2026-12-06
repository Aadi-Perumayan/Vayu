package com.example.vayu.ui.player

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.ui.adaptive.VayuAdaptiveLayoutInfo

internal val NowPlayingPrimaryWhite = Color(0xFFFFFFFF)
internal val NowPlayingSecondaryWhite = Color(0xFFFFFFFF).copy(alpha = 0.75f)
internal val NowPlayingTimesWhite = Color(0xFFFFFFFF).copy(alpha = 0.80f)
internal val NowPlayingSeekTrackWhite = Color(0xFFFFFFFF).copy(alpha = 0.25f)
internal val NowPlayingTopBarCircleBlack = Color.Black.copy(alpha = 0.30f)
internal val NowPlayingTopScrimBlack = Color.Black.copy(alpha = 0.40f)
internal val NowPlayingCoverFallbackBlack = Color(0xFF0A0A0C)

internal const val READABILITY_ALPHA_AT_FADE_START = 0.0f
internal const val READABILITY_ALPHA_AT_TITLE = 0.72f
internal const val READABILITY_ALPHA_AT_BOTTOM = 0.84f

internal const val COVER_FILL_MIN_HEIGHT_FRACTION = 0.42f
internal const val COVER_FILL_MAX_HEIGHT_FRACTION = 0.52f
internal const val COVER_FILL_SHARP_FADE_START_FRACTION = 0.70f
internal const val COVER_SWIPE_COMMIT_WIDTH_FRACTION = 0.25f

internal val COVER_FILL_CONTROLS_RESERVE_DP = 390.dp
internal val COVER_FILL_TITLE_OVERLAP_DP = 24.dp
internal val COVER_FILL_TOP_SCRIM_HEIGHT_DP = 140.dp
internal val COVER_SWIPE_MAX_NUDGE_DP = 32.dp
internal val COVER_SWIPE_FLING_VELOCITY_DP_PER_SEC = 500.dp

internal enum class NowPlayingLayoutVariant {
    COVER_FILL_PORTRAIT,
    COVER_FILL_TWO_PANE_LANDSCAPE,
    COVER_FILL_TWO_PANE_EXPANDED,
    CLASSIC_PORTRAIT,
    CLASSIC_TWO_PANE_LANDSCAPE,
    CLASSIC_TWO_PANE_EXPANDED,
}

internal fun selectNowPlayingLayoutVariant(
    adaptiveInfo: VayuAdaptiveLayoutInfo,
    background: NowPlayingBackground,
): NowPlayingLayoutVariant {
    val base = selectNowPlayingLayoutMode(adaptiveInfo)
    return when (background) {
        NowPlayingBackground.COVER_FILL -> when (base) {
            NowPlayingLayoutMode.PORTRAIT -> NowPlayingLayoutVariant.COVER_FILL_PORTRAIT
            NowPlayingLayoutMode.TWO_PANE_LANDSCAPE -> NowPlayingLayoutVariant.COVER_FILL_TWO_PANE_LANDSCAPE
            NowPlayingLayoutMode.TWO_PANE_EXPANDED -> NowPlayingLayoutVariant.COVER_FILL_TWO_PANE_EXPANDED
        }
        NowPlayingBackground.GRADIENT_MESH,
        NowPlayingBackground.PLAIN_BLACK -> when (base) {
            NowPlayingLayoutMode.PORTRAIT -> NowPlayingLayoutVariant.CLASSIC_PORTRAIT
            NowPlayingLayoutMode.TWO_PANE_LANDSCAPE -> NowPlayingLayoutVariant.CLASSIC_TWO_PANE_LANDSCAPE
            NowPlayingLayoutMode.TWO_PANE_EXPANDED -> NowPlayingLayoutVariant.CLASSIC_TWO_PANE_EXPANDED
        }
    }
}

internal fun computeCoverFillPortraitHeightDp(
    windowHeightDp: Dp,
    reservedControlsDp: Dp = COVER_FILL_CONTROLS_RESERVE_DP,
): Dp {
    if (windowHeightDp <= 0.dp) return 0.dp
    val minHeight = windowHeightDp * COVER_FILL_MIN_HEIGHT_FRACTION
    val maxHeight = windowHeightDp * COVER_FILL_MAX_HEIGHT_FRACTION
    return (windowHeightDp - reservedControlsDp).coerceIn(minHeight, maxHeight)
}

internal fun resolveReadabilityOverlayColor(
    dynamicArtworkEnabled: Boolean,
    darkBackgroundToken: Color,
): Color = if (dynamicArtworkEnabled) {
    darkBackgroundToken.copy(alpha = 1f)
} else {
    NowPlayingCoverFallbackBlack
}

internal fun compositeReadabilityBackground(
    backdropColor: Color,
    overlayColor: Color,
    overlayAlpha: Float,
): Color {
    val opaqueBackdrop = backdropColor.copy(alpha = 1f)
    return overlayColor.copy(alpha = overlayAlpha.coerceIn(0f, 1f)).compositeOver(opaqueBackdrop)
}

internal enum class CoverDoubleTapSide {
    REWIND,
    FORWARD,
}

internal fun resolveCoverDoubleTapSide(
    tapX: Float,
    width: Float,
): CoverDoubleTapSide? {
    if (width <= 0f || tapX < 0f || tapX > width) return null
    return if (tapX < width * 0.5f) {
        CoverDoubleTapSide.REWIND
    } else {
        CoverDoubleTapSide.FORWARD
    }
}

internal enum class CoverHorizontalSwipeAction {
    PREVIOUS,
    NEXT,
    NONE,
}

internal fun resolveCoverHorizontalSwipeAction(
    dragDistancePx: Float,
    coverWidthPx: Float,
    velocityXPxPerSec: Float,
    flingVelocityThresholdPxPerSec: Float,
): CoverHorizontalSwipeAction {
    if (coverWidthPx <= 0f) return CoverHorizontalSwipeAction.NONE
    val distanceThresholdPx = coverWidthPx * COVER_SWIPE_COMMIT_WIDTH_FRACTION
    return when {
        dragDistancePx <= -distanceThresholdPx || velocityXPxPerSec <= -flingVelocityThresholdPxPerSec ->
            CoverHorizontalSwipeAction.NEXT
        dragDistancePx >= distanceThresholdPx || velocityXPxPerSec >= flingVelocityThresholdPxPerSec ->
            CoverHorizontalSwipeAction.PREVIOUS
        else -> CoverHorizontalSwipeAction.NONE
    }
}

internal fun isWithinHorizontalEdgeInset(
    startXInWindowPx: Float,
    windowWidthPx: Float,
    leftInsetPx: Float,
    rightInsetPx: Float,
): Boolean {
    if (startXInWindowPx < leftInsetPx) return true
    if (windowWidthPx > 0f && startXInWindowPx > windowWidthPx - rightInsetPx) return true
    return false
}

internal fun clampCoverHorizontalNudgePx(
    rawDx: Float,
    maxNudgePx: Float,
): Float {
    val bound = maxNudgePx.coerceAtLeast(0f)
    return rawDx.coerceIn(-bound, bound)
}
