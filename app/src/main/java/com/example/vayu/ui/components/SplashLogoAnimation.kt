package com.example.vayu.ui.components

import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf

internal data class SplashRectPx(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val isEmpty: Boolean get() = width <= 0f || height <= 0f
}

internal sealed interface SplashExitPlan {
    data object None : SplashExitPlan

    data class Fade(
        val durationMs: Long,
    ) : SplashExitPlan

    data class Fly(
        val translationX: Float,
        val translationY: Float,
        val targetScale: Float,
        val flyDurationMs: Long,
        val backgroundFadeDurationMs: Long,
        val crossfadeStartFraction: Float,
    ) : SplashExitPlan
}

internal const val SPLASH_FLY_DURATION_MS = 450L
internal const val SPLASH_BG_FADE_DURATION_MS = 300L
internal const val SPLASH_CROSSFADE_START_FRACTION = 0.70f
internal const val SPLASH_FALLBACK_FADE_DURATION_MS = 150L
internal const val SPLASH_MAX_DURATION_MS = 500L

/**
 * Pure planner for the cold-start platform splash exit animation.
 */
internal fun computeSplashExitPlan(
    logoBounds: SplashRectPx?,
    iconViewBounds: SplashRectPx?,
    reducedMotion: Boolean,
    isActivityFinishing: Boolean = false,
    logoGlyphWidthFraction: Float = VayuLogoGeometry.logoGlyphWidthFraction,
    logoGlyphCenterFractionX: Float = VayuLogoGeometry.logoGlyphCenterFractionX,
    logoGlyphCenterFractionY: Float = VayuLogoGeometry.logoGlyphCenterFractionY,
    iconGlyphWidthFraction: Float = VayuLogoGeometry.iconGlyphWidthFraction,
    iconGlyphCenterFractionX: Float = VayuLogoGeometry.iconGlyphCenterFractionX,
    iconGlyphCenterFractionY: Float = VayuLogoGeometry.iconGlyphCenterFractionY,
): SplashExitPlan {
    if (isActivityFinishing || reducedMotion) {
        return SplashExitPlan.None
    }
    if (logoBounds == null || logoBounds.isEmpty || iconViewBounds == null || iconViewBounds.isEmpty) {
        return SplashExitPlan.Fade(
            durationMs = SPLASH_FALLBACK_FADE_DURATION_MS.coerceAtMost(SPLASH_MAX_DURATION_MS),
        )
    }

    val logoGlyphWidthPx = logoBounds.width * logoGlyphWidthFraction
    val iconGlyphWidthPx = iconViewBounds.width * iconGlyphWidthFraction
    if (logoGlyphWidthPx <= 0f || iconGlyphWidthPx <= 0f) {
        return SplashExitPlan.Fade(
            durationMs = SPLASH_FALLBACK_FADE_DURATION_MS.coerceAtMost(SPLASH_MAX_DURATION_MS),
        )
    }

    val targetScale = (logoGlyphWidthPx / iconGlyphWidthPx).coerceAtLeast(0.01f)
    val logoGlyphCenterX = logoBounds.left + logoBounds.width * logoGlyphCenterFractionX
    val logoGlyphCenterY = logoBounds.top + logoBounds.height * logoGlyphCenterFractionY
    val iconGlyphCenterX = iconViewBounds.left + iconViewBounds.width * iconGlyphCenterFractionX
    val iconGlyphCenterY = iconViewBounds.top + iconViewBounds.height * iconGlyphCenterFractionY

    return SplashExitPlan.Fly(
        translationX = logoGlyphCenterX - iconGlyphCenterX,
        translationY = logoGlyphCenterY - iconGlyphCenterY,
        targetScale = targetScale,
        flyDurationMs = SPLASH_FLY_DURATION_MS.coerceAtMost(SPLASH_MAX_DURATION_MS),
        backgroundFadeDurationMs = SPLASH_BG_FADE_DURATION_MS.coerceAtMost(SPLASH_MAX_DURATION_MS),
        crossfadeStartFraction = SPLASH_CROSSFADE_START_FRACTION,
    )
}

/**
 * Plain non-composition holder for the Home hero logo's window bounds and a single
 * graphicsLayer-read alpha state for the cold-start splash handover.
 */
internal object SplashLogoHandoverCoordinator {
    @Volatile
    var heroLogoWindowBoundsPx: SplashRectPx? = null

    @Volatile
    var hasColdStartSplashExited: Boolean = true

    private val logoAlphaState: MutableFloatState = mutableFloatStateOf(1f)

    fun beginColdStart() {
        hasColdStartSplashExited = false
        logoAlphaState.floatValue = 0f
    }

    fun updateCrossfadeProgress(progress: Float) {
        logoAlphaState.floatValue = progress.coerceIn(0f, 1f)
    }

    fun markHandoverComplete() {
        hasColdStartSplashExited = true
        logoAlphaState.floatValue = 1f
    }

    fun currentLogoAlpha(): Float = logoAlphaState.floatValue

    fun publishHeroBounds(bounds: SplashRectPx) {
        heroLogoWindowBoundsPx = bounds
    }

    fun clearHeroBounds() {
        heroLogoWindowBoundsPx = null
    }
}
