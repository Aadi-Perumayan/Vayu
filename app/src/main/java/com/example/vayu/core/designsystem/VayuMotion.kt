package com.example.vayu.core.designsystem

import android.animation.ValueAnimator
import android.content.Context
import android.provider.Settings
import android.util.Log
import com.example.vayu.BuildConfig
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

@Immutable
data class VayuMotion(
    val reducedMotion: Boolean = false,
) {
    fun <T> shortTween(
        durationMs: Int = 180,
        easing: Easing = FastOutSlowInEasing,
    ): FiniteAnimationSpec<T> =
        if (reducedMotion) snap() else tween(durationMillis = durationMs, easing = easing)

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
        const val PALETTE_TRANSITION_DURATION_MS: Int = 420
        const val MODE_TRANSITION_DURATION_MS: Int = 240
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
