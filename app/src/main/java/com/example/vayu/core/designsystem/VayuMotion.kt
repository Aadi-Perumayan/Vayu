package com.example.vayu.core.designsystem

import android.animation.ValueAnimator
import android.content.Context
import android.provider.Settings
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
}

@Composable
@ReadOnlyComposable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return isReducedMotionEnabled(context)
}

fun isReducedMotionEnabled(context: Context): Boolean {
    if (!ValueAnimator.areAnimatorsEnabled()) return true
    val scale = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }.getOrDefault(1f)
    return scale == 0f
}

val LocalVayuMotion = staticCompositionLocalOf { VayuMotion() }
