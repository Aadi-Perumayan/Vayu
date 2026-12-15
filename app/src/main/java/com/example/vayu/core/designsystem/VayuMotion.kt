package com.example.vayu.core.designsystem

import android.animation.ValueAnimator
import android.content.Context
import android.provider.Settings
import android.util.Log
import com.example.vayu.BuildConfig
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

@Immutable
data class VayuMotion(
    val reducedMotion: Boolean = false,
) {
    /**
     * Reusable shared spring (stiffness 280, damping 28, mass 1 -> dampingRatio ~0.84).
     * Collapses to [snap] when [reducedMotion] is enabled.
     */
    fun <T> defaultSpring(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = SPRING_DAMPING_RATIO,
                stiffness = SPRING_STIFFNESS,
                visibilityThreshold = visibilityThreshold,
            )
        }

    fun floatSpring(): FiniteAnimationSpec<Float> =
        if (reducedMotion) snap() else SpringFloat

    fun dpSpring(): FiniteAnimationSpec<Dp> =
        if (reducedMotion) snap() else SpringDp

    fun offsetSpring(): FiniteAnimationSpec<Offset> =
        if (reducedMotion) snap() else SpringOffset

    fun intOffsetSpring(): FiniteAnimationSpec<IntOffset> =
        if (reducedMotion) snap() else SpringIntOffset

    fun intSizeSpring(): FiniteAnimationSpec<IntSize> =
        if (reducedMotion) snap() else SpringIntSize

    fun pressInTween(): FiniteAnimationSpec<Float> =
        if (reducedMotion) snap() else PressInTween

    fun <T> shortTween(
        durationMs: Int = SHORT_FADE_MS,
        easing: Easing = FastOutSlowInEasing,
    ): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = durationMs, easing = easing)

    /** Snappy spring for quick tactile controls (switches, checkboxes, quick press). */
    fun <T> quickPressSpring(visibilityThreshold: T? = null): FiniteAnimationSpec<T> =
        if (reducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = QUICK_PRESS_DAMPING_RATIO,
                stiffness = QUICK_PRESS_STIFFNESS,
                visibilityThreshold = visibilityThreshold,
            )
        }

    /** Short fade (150 ms) for color/icon/state crossfades; collapses to snap on reduced motion. */
    fun <T> shortFade(): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = SHORT_FADE_MS, easing = FastOutSlowInEasing)

    /** Medium fade (250 ms) for sheet/dialog enter and content transitions; collapses to snap on reduced motion. */
    fun <T> mediumFade(): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = MEDIUM_FADE_MS, easing = FastOutSlowInEasing)

    /** Faster fade (160 ms) for sheet/dialog exit; collapses to snap on reduced motion. */
    fun <T> sheetExitFade(): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = SHEET_EXIT_MS, easing = EaseOut)

    /** Enter transition for sheets, dialogs, and popups (plain short fade when reduced motion is on). */
    fun sheetEnterTransition(): EnterTransition =
        if (reducedMotion) {
            fadeIn(animationSpec = tween(durationMillis = SHORT_FADE_MS, easing = EaseOut))
        } else {
            fadeIn(animationSpec = mediumFade()) + scaleIn(
                initialScale = SHEET_ENTER_SCALE,
                animationSpec = mediumFade(),
            )
        }

    /** Exit transition for sheets, dialogs, and popups (faster than enter; plain short fade on reduced motion). */
    fun sheetExitTransition(): ExitTransition =
        if (reducedMotion) {
            fadeOut(animationSpec = tween(durationMillis = SHORT_FADE_MS, easing = EaseOut))
        } else {
            fadeOut(animationSpec = sheetExitFade()) + scaleOut(
                targetScale = SHEET_ENTER_SCALE,
                animationSpec = sheetExitFade(),
            )
        }

    /** Scrim enter transition paired with [sheetEnterTransition]. */
    fun scrimEnterTransition(): EnterTransition =
        if (reducedMotion) {
            fadeIn(animationSpec = tween(durationMillis = SHORT_FADE_MS, easing = EaseOut))
        } else {
            fadeIn(animationSpec = mediumFade())
        }

    /** Scrim exit transition paired with [sheetExitTransition]. */
    fun scrimExitTransition(): ExitTransition =
        if (reducedMotion) {
            fadeOut(animationSpec = tween(durationMillis = SHORT_FADE_MS, easing = EaseOut))
        } else {
            fadeOut(animationSpec = sheetExitFade())
        }

    fun <T> gentleSpring(): SpringSpec<T> =
        if (reducedMotion) {
            spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioNoBouncy)
        } else {
            spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy)
        }

    fun <T> tactileSpring(): SpringSpec<T> =
        if (reducedMotion) {
            spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioNoBouncy)
        } else {
            spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.85f)
        }

    fun <T> overshootSpring(): SpringSpec<T> =
        if (reducedMotion) {
            spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioNoBouncy)
        } else {
            spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.48f)
        }

    fun <T> sharedArtworkSpring(): FiniteAnimationSpec<T> =
        if (reducedMotion) {
            snap()
        } else {
            spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.88f)
        }

    fun <T> paletteColorTween(
        durationMs: Int = PALETTE_TRANSITION_DURATION_MS,
    ): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = durationMs, easing = EaseOut)

    fun <T> tabCrossfadeTween(): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = 240, easing = FastOutSlowInEasing)

    companion object {
        /** Spec spring stiffness (UI_SPEC Sections 10 & 15). */
        const val SPRING_STIFFNESS: Float = 280f

        /** Spec spring damping ratio: damping 28 / (2 * sqrt(280 * 1)) ~= 0.84f. */
        const val SPRING_DAMPING_RATIO: Float = 0.84f

        /** Tactile press scale target (UI_SPEC Sections 10 & 15). */
        const val PRESS_SCALE: Float = 0.96f

        /** Quick press spring stiffness and damping ratio (snappy, no bounce). */
        const val QUICK_PRESS_STIFFNESS: Float = 900f
        const val QUICK_PRESS_DAMPING_RATIO: Float = 0.88f

        /** Short fade duration (120-180 ms). */
        const val SHORT_FADE_MS: Int = 150

        /** Medium fade duration (220-280 ms). */
        const val MEDIUM_FADE_MS: Int = 250

        /** Faster exit duration for sheets, dialogs, and popups. */
        const val SHEET_EXIT_MS: Int = 160

        /** Initial/target scale for sheet/dialog/popup enter & exit. */
        const val SHEET_ENTER_SCALE: Float = 0.96f

        /** Fixed press-in tween duration (~105 ms); release uses [SpringFloat]. */
        const val PRESS_IN_DURATION_MS: Int = 105

        /** Fixed OKLab palette cross-fade duration on track change (UI_SPEC Section 19.8). */
        const val PALETTE_TRANSITION_DURATION_MS: Int = 420

        /** Fixed OKLab color mode cross-fade duration (Light/Dark or Dynamic toggle). */
        const val MODE_TRANSITION_DURATION_MS: Int = 240

        /** Fixed bottom nav active pill indicator transition duration (UI_SPEC Section 9.14). */
        const val NAV_INDICATOR_TRANSITION_MS: Int = 200

        val SpringFloat: SpringSpec<Float> = spring(
            dampingRatio = SPRING_DAMPING_RATIO,
            stiffness = SPRING_STIFFNESS,
        )

        val SpringDp: SpringSpec<Dp> = spring(
            dampingRatio = SPRING_DAMPING_RATIO,
            stiffness = SPRING_STIFFNESS,
            visibilityThreshold = Dp.VisibilityThreshold,
        )

        val SpringOffset: SpringSpec<Offset> = spring(
            dampingRatio = SPRING_DAMPING_RATIO,
            stiffness = SPRING_STIFFNESS,
            visibilityThreshold = Offset.VisibilityThreshold,
        )

        val SpringIntOffset: SpringSpec<IntOffset> = spring(
            dampingRatio = SPRING_DAMPING_RATIO,
            stiffness = SPRING_STIFFNESS,
            visibilityThreshold = IntOffset.VisibilityThreshold,
        )

        val SpringIntSize: SpringSpec<IntSize> = spring(
            dampingRatio = SPRING_DAMPING_RATIO,
            stiffness = SPRING_STIFFNESS,
            visibilityThreshold = IntSize.VisibilityThreshold,
        )

        val PressInTween: FiniteAnimationSpec<Float> = tween(
            durationMillis = PRESS_IN_DURATION_MS,
            easing = EaseOut,
        )
    }
}

@Composable
@ReadOnlyComposable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return isReducedMotionEnabled(context)
}

fun isReducedMotionEnabled(context: Context): Boolean {
    val animatorsEnabled = ValueAnimator.areAnimatorsEnabled()
    val scale = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }.getOrDefault(1f)
    val reduced = isReducedMotionFromValues(animatorsEnabled, scale)
    if (BuildConfig.DEBUG) {
        Log.d(
            "VayuMotion",
            "reducedMotion=$reduced (areAnimatorsEnabled=$animatorsEnabled, animatorDurationScale=$scale)",
        )
    }
    return reduced
}

internal fun isReducedMotionFromValues(
    animatorsEnabled: Boolean,
    animatorScale: Float,
): Boolean = !animatorsEnabled || animatorScale == 0f

val LocalVayuMotion = staticCompositionLocalOf { VayuMotion() }
