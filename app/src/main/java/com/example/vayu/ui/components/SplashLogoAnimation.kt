package com.example.vayu.ui.components

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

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

internal const val OPENING_HOLD_DURATION_MS = 150L
internal const val OPENING_FLY_DURATION_MS = 650L
internal const val OPENING_BG_FADE_DURATION_MS = 280L
internal const val OPENING_MEASURE_TIMEOUT_MS = 500L
internal const val OPENING_FALLBACK_FADE_MS = 150
internal val OPENING_DEFAULT_SPLASH_ICON_DP = 288.dp
internal val OPENING_TARGET_LOGO_DP = 44.dp

/**
 * Pure decision for whether the opening logo transition overlay should play.
 * Plays at most once per process start on a genuine cold launch from the launcher,
 * when Reduce motion is off.
 */
internal fun shouldPlayOpeningLogoTransition(
    hasPlayedInProcess: Boolean,
    hasSavedInstanceState: Boolean,
    isLauncherIntent: Boolean,
    reducedMotion: Boolean,
): Boolean = !hasPlayedInProcess && !hasSavedInstanceState && isLauncherIntent && !reducedMotion

internal fun isLauncherIntent(
    action: String?,
    hasLauncherCategory: Boolean,
): Boolean = action == Intent.ACTION_MAIN && hasLauncherCategory

internal data class OpeningOverlayFlyPlan(
    val startTranslationX: Float,
    val startTranslationY: Float,
    val startScale: Float,
    val endTranslationX: Float,
    val endTranslationY: Float,
    val endScale: Float,
)

internal fun computeOpeningOverlayFlyPlan(
    overlayBounds: SplashRectPx,
    targetLogoBounds: SplashRectPx,
    splashIconBounds: SplashRectPx?,
    defaultSplashIconSizePx: Float,
): OpeningOverlayFlyPlan? {
    if (overlayBounds.isEmpty || targetLogoBounds.isEmpty || targetLogoBounds.width <= 0f) {
        return null
    }
    val overlayCenterX = overlayBounds.left + overlayBounds.width * 0.5f
    val overlayCenterY = overlayBounds.top + overlayBounds.height * 0.5f

    val hasSplashIconBounds = splashIconBounds != null && !splashIconBounds.isEmpty
    val splashWidthPx = if (hasSplashIconBounds) {
        splashIconBounds!!.width
    } else {
        defaultSplashIconSizePx
    }
    val splashGlyphWidthPx = splashWidthPx * VayuLogoGeometry.iconGlyphWidthFraction
    val startBoxSizePx = splashGlyphWidthPx / VayuLogoGeometry.logoGlyphWidthFraction
    val startScale = (startBoxSizePx / targetLogoBounds.width).coerceAtLeast(1f)

    val splashGlyphCenterX = if (hasSplashIconBounds) {
        splashIconBounds!!.left + splashIconBounds.width * VayuLogoGeometry.iconGlyphCenterFractionX
    } else {
        overlayCenterX
    }
    val splashGlyphCenterY = if (hasSplashIconBounds) {
        splashIconBounds!!.top + splashIconBounds.height * VayuLogoGeometry.iconGlyphCenterFractionY
    } else {
        overlayCenterY
    }
    val startBoxCenterX =
        splashGlyphCenterX - (VayuLogoGeometry.logoGlyphCenterFractionX - 0.5f) * startBoxSizePx
    val startBoxCenterY =
        splashGlyphCenterY - (VayuLogoGeometry.logoGlyphCenterFractionY - 0.5f) * startBoxSizePx

    val targetCenterX = targetLogoBounds.left + targetLogoBounds.width * 0.5f
    val targetCenterY = targetLogoBounds.top + targetLogoBounds.height * 0.5f

    return OpeningOverlayFlyPlan(
        startTranslationX = startBoxCenterX - overlayCenterX,
        startTranslationY = startBoxCenterY - overlayCenterY,
        startScale = startScale,
        endTranslationX = targetCenterX - overlayCenterX,
        endTranslationY = targetCenterY - overlayCenterY,
        endScale = 1f,
    )
}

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
    var hasPlayedOpeningTransitionInProcess: Boolean = false

    @Volatile
    var splashIconWindowBoundsPx: SplashRectPx? = null

    @Volatile
    var heroLogoWindowBoundsPx: SplashRectPx? = null

    @Volatile
    var hasColdStartSplashExited: Boolean = true

    internal val heroLogoBoundsState: MutableState<SplashRectPx?> = mutableStateOf(null)

    private val logoAlphaState: MutableFloatState = mutableFloatStateOf(1f)

    fun beginColdStart() {
        hasPlayedOpeningTransitionInProcess = true
        hasColdStartSplashExited = false
        logoAlphaState.floatValue = 0f
    }

    fun updateCrossfadeProgress(progress: Float) {
        logoAlphaState.floatValue = progress.coerceIn(0f, 1f)
    }

    fun markHandoverComplete() {
        hasColdStartSplashExited = true
        logoAlphaState.floatValue = 1f
        splashIconWindowBoundsPx = null
    }

    fun currentLogoAlpha(): Float = logoAlphaState.floatValue

    fun publishHeroBounds(bounds: SplashRectPx) {
        heroLogoWindowBoundsPx = bounds
        heroLogoBoundsState.value = bounds
    }

    fun clearHeroBounds() {
        heroLogoWindowBoundsPx = null
        heroLogoBoundsState.value = null
    }
}

private val OpeningFlyEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Non-blocking, touch-through overlay that hands off from the system splash icon,
 * holds briefly (~150 ms), and floats + scales the Vayu logo to the measured Home header logo.
 * If target bounds are not measured within 500 ms, fades out over 150 ms instead.
 */
@Composable
internal fun OpeningLogoTransitionOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val defaultSplashIconSizePx = remember(density) {
        with(density) { OPENING_DEFAULT_SPLASH_ICON_DP.toPx() }
    }
    var overlayBounds by remember { mutableStateOf<SplashRectPx?>(null) }
    var activeFlyPlan by remember { mutableStateOf<OpeningOverlayFlyPlan?>(null) }

    val flyProgress = remember { Animatable(0f) }
    val backdropAlpha = remember { Animatable(1f) }
    val fallbackOverlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        val startNanos = System.nanoTime()

        // Wait for both overlay bounds and Home header logo bounds (up to 500 ms).
        val measuredPair = withTimeoutOrNull(OPENING_MEASURE_TIMEOUT_MS) {
            snapshotFlow {
                val overlay = overlayBounds
                val target = SplashLogoHandoverCoordinator.heroLogoBoundsState.value
                if (overlay != null && !overlay.isEmpty && target != null && !target.isEmpty) {
                    overlay to target
                } else {
                    null
                }
            }
                .filterNotNull()
                .first()
        }

        val plan = measuredPair?.let { (overlay, target) ->
            computeOpeningOverlayFlyPlan(
                overlayBounds = overlay,
                targetLogoBounds = target,
                splashIconBounds = SplashLogoHandoverCoordinator.splashIconWindowBoundsPx,
                defaultSplashIconSizePx = defaultSplashIconSizePx,
            )
        }

        if (plan == null) {
            // Target was not measured within 500 ms: plain 150 ms fade-out.
            SplashLogoHandoverCoordinator.markHandoverComplete()
            fallbackOverlayAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = OPENING_FALLBACK_FADE_MS, easing = EaseOut),
            )
            onFinished()
            return@LaunchedEffect
        }

        activeFlyPlan = plan
        val elapsedMs = (System.nanoTime() - startNanos) / 1_000_000L
        val remainingHoldMs = (OPENING_HOLD_DURATION_MS - elapsedMs).coerceAtLeast(0L)
        if (remainingHoldMs > 0L) {
            delay(remainingHoldMs)
        }

        // Re-check latest target bounds in case layout shifted during the hold.
        val latestOverlay = overlayBounds
        val latestTarget = SplashLogoHandoverCoordinator.heroLogoBoundsState.value
        if (latestOverlay != null && !latestOverlay.isEmpty && latestTarget != null && !latestTarget.isEmpty) {
            computeOpeningOverlayFlyPlan(
                overlayBounds = latestOverlay,
                targetLogoBounds = latestTarget,
                splashIconBounds = SplashLogoHandoverCoordinator.splashIconWindowBoundsPx,
                defaultSplashIconSizePx = defaultSplashIconSizePx,
            )?.let { activeFlyPlan = it }
        }

        val bgFadeJob = launch {
            backdropAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = OPENING_BG_FADE_DURATION_MS.toInt(), easing = EaseOut),
            )
        }
        flyProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = OPENING_FLY_DURATION_MS.toInt(),
                easing = OpeningFlyEasing,
            ),
        )
        bgFadeJob.join()

        SplashLogoHandoverCoordinator.markHandoverComplete()
        onFinished()
    }

    val initialDefaultPlan = remember(overlayBounds, defaultSplashIconSizePx) {
        val overlay = overlayBounds ?: return@remember null
        val splashGlyphWidthPx = defaultSplashIconSizePx * VayuLogoGeometry.iconGlyphWidthFraction
        val startBoxSizePx = splashGlyphWidthPx / VayuLogoGeometry.logoGlyphWidthFraction
        val targetSizePx = with(density) { OPENING_TARGET_LOGO_DP.toPx() }
        val startScale = (startBoxSizePx / targetSizePx).coerceAtLeast(1f)
        OpeningOverlayFlyPlan(
            startTranslationX = -(VayuLogoGeometry.logoGlyphCenterFractionX - 0.5f) * startBoxSizePx,
            startTranslationY = -(VayuLogoGeometry.logoGlyphCenterFractionY - 0.5f) * startBoxSizePx,
            startScale = startScale,
            endTranslationX = 0f,
            endTranslationY = 0f,
            endScale = 1f,
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                if (coordinates.isAttached) {
                    val rect = coordinates.boundsInWindow()
                    overlayBounds = SplashRectPx(
                        left = rect.left,
                        top = rect.top,
                        right = rect.right,
                        bottom = rect.bottom,
                    )
                }
            }
            .graphicsLayer {
                alpha = fallbackOverlayAlpha.value
            },
        contentAlignment = Alignment.Center,
    ) {
        // Matching splash background that fades out as the logo flies into the header.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backdropAlpha.value }
                .background(VayuBrandNavy),
        )

        val plan = activeFlyPlan ?: initialDefaultPlan
        if (plan != null) {
            VayuLogoMark(
                colors = DefaultVayuLogoColors,
                size = OPENING_TARGET_LOGO_DP,
                contentDescription = null,
                modifier = Modifier.graphicsLayer {
                    val t = flyProgress.value
                    translationX = plan.startTranslationX + (plan.endTranslationX - plan.startTranslationX) * t
                    translationY = plan.startTranslationY + (plan.endTranslationY - plan.startTranslationY) * t
                    val s = plan.startScale + (plan.endScale - plan.startScale) * t
                    scaleX = s
                    scaleY = s
                },
            )
        }
    }
}
