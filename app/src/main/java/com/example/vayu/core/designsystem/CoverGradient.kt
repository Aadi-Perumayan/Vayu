package com.example.vayu.core.designsystem

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import com.example.vayu.core.palette.CoverPalette

/**
 * Centralized stop positions, eased alpha curve, and mode top-alpha caps for the
 * top cover-gradient wash behind screens.
 */
@Immutable
object CoverGradientSpec {
    /** Total vertical span of the gradient relative to window height (45%). */
    const val GRADIENT_HEIGHT_FRACTION: Float = 0.45f

    /** Downsampled bitmap dimension used for lazy CoverPalette extraction (~64px). */
    const val BITMAP_SAMPLE_DIM_PX: Int = 64

    /** Root visibility crossfade duration matching navigation fade transitions. */
    const val ROUTE_CROSSFADE_DURATION_MS: Int = 250

    /** Contrast-capped top alpha for Default Light mode (warm accent #A77C61). */
    const val DEFAULT_LIGHT_TOP_ALPHA: Float = 0.08f

    /** Contrast-capped top alpha for Default Dark mode (warm accent #C69A7D). */
    const val DEFAULT_DARK_TOP_ALPHA: Float = 0.16f

    /** Contrast-capped top alpha for Dynamic Light mode (pastel cover mesh mean). */
    const val DYNAMIC_LIGHT_TOP_ALPHA: Float = 0.24f

    /** Contrast-capped top alpha for Dynamic Dark mode (deep dark cover mesh mean). */
    const val DYNAMIC_DARK_TOP_ALPHA: Float = 0.22f

    /** Named eased stop positions (fraction of window height) ending at [GRADIENT_HEIGHT_FRACTION]. */
    const val STOP_0_POSITION: Float = 0.00f
    const val STOP_1_POSITION: Float = 0.06f
    const val STOP_2_POSITION: Float = 0.13f
    const val STOP_3_POSITION: Float = 0.21f
    const val STOP_4_POSITION: Float = 0.30f
    const val STOP_5_POSITION: Float = 0.38f
    const val STOP_6_POSITION: Float = GRADIENT_HEIGHT_FRACTION

    /** Named eased alpha weights (monotonic smoothstep falloff to 0 at [STOP_6_POSITION]). */
    const val STOP_0_ALPHA_WEIGHT: Float = 1.00f
    const val STOP_1_ALPHA_WEIGHT: Float = 0.94f
    const val STOP_2_ALPHA_WEIGHT: Float = 0.78f
    const val STOP_3_ALPHA_WEIGHT: Float = 0.55f
    const val STOP_4_ALPHA_WEIGHT: Float = 0.31f
    const val STOP_5_ALPHA_WEIGHT: Float = 0.12f
    const val STOP_6_ALPHA_WEIGHT: Float = 0.00f

    val STOP_POSITIONS: FloatArray = floatArrayOf(
        STOP_0_POSITION,
        STOP_1_POSITION,
        STOP_2_POSITION,
        STOP_3_POSITION,
        STOP_4_POSITION,
        STOP_5_POSITION,
        STOP_6_POSITION,
    )

    val STOP_ALPHA_WEIGHTS: FloatArray = floatArrayOf(
        STOP_0_ALPHA_WEIGHT,
        STOP_1_ALPHA_WEIGHT,
        STOP_2_ALPHA_WEIGHT,
        STOP_3_ALPHA_WEIGHT,
        STOP_4_ALPHA_WEIGHT,
        STOP_5_ALPHA_WEIGHT,
        STOP_6_ALPHA_WEIGHT,
    )
}

/**
 * Computes the average of the four mesh corner tokens from [CoverPalette] without
 * modifying the palette extraction algorithm.
 */
internal fun computeCoverMeshMeanColor(palette: CoverPalette): Color {
    val tl = Color(palette.meshTopLeft)
    val tr = Color(palette.meshTopRight)
    val bl = Color(palette.meshBottomLeft)
    val br = Color(palette.meshBottomRight)
    return Color(
        red = (tl.red + tr.red + bl.red + br.red) * 0.25f,
        green = (tl.green + tr.green + bl.green + br.green) * 0.25f,
        blue = (tl.blue + tr.blue + bl.blue + br.blue) * 0.25f,
        alpha = 1f,
    )
}

/**
 * Selects the top gradient color (including its contrast-capped alpha) for the current
 * theme mode, artwork setting, and resolved [CoverPalette].
 *
 * Returns `null` when the gradient is disabled or when Dynamic artwork mode is active
 * without a usable cover palette (missing artwork or neutral fallback).
 */
fun resolveCoverGradientColor(
    enabled: Boolean,
    dynamicArtworkEnabled: Boolean,
    isDarkAppearance: Boolean,
    palette: CoverPalette?,
): Color? {
    if (!enabled) return null
    if (!dynamicArtworkEnabled) {
        return if (isDarkAppearance) {
            DarkVayuColors.accent.copy(alpha = CoverGradientSpec.DEFAULT_DARK_TOP_ALPHA)
        } else {
            LightVayuColors.accent.copy(alpha = CoverGradientSpec.DEFAULT_LIGHT_TOP_ALPHA)
        }
    }
    if (palette == null || palette.isFallback) return null
    val baseColor = computeCoverMeshMeanColor(palette)
    val topAlpha = if (isDarkAppearance) {
        CoverGradientSpec.DYNAMIC_DARK_TOP_ALPHA
    } else {
        CoverGradientSpec.DYNAMIC_LIGHT_TOP_ALPHA
    }
    return baseColor.copy(alpha = topAlpha)
}

/**
 * Builds the multi-stop eased vertical gradient color stops for [topColor].
 */
internal fun buildCoverGradientStops(
    topColor: Color,
    alphaMultiplier: Float = 1f,
): Array<Pair<Float, Color>> {
    val clampedMultiplier = alphaMultiplier.coerceIn(0f, 1f)
    val positions = CoverGradientSpec.STOP_POSITIONS
    val weights = CoverGradientSpec.STOP_ALPHA_WEIGHTS
    return Array(positions.size) { index ->
        val stopAlpha = (topColor.alpha * clampedMultiplier * weights[index]).coerceIn(0f, 1f)
        positions[index] to topColor.copy(alpha = stopAlpha)
    }
}

/**
 * Draws a fixed, edge-to-edge vertical cover-gradient wash in the top 45% of the screen.
 *
 * Crossfades color and on/off visibility over [VayuMotion.PALETTE_TRANSITION_DURATION_MS]
 * using OKLab shortest-hue interpolation read strictly in the Draw phase.
 */
@Composable
fun CoverGradientBackground(
    targetColor: Color?,
    modifier: Modifier = Modifier,
    isVisible: Boolean = true,
) {
    val motion = VayuThemeTokens.motion
    val colorState = remember { mutableStateOf(targetColor ?: Color.Transparent) }
    val colorProgress = remember { Animatable(1f) }
    val visibilityAlpha = remember { Animatable(if (isVisible) 1f else 0f) }

    LaunchedEffect(targetColor, motion.reducedMotion) {
        val current = colorState.value
        val resolvedTarget = targetColor
        if (resolvedTarget == null && current.alpha <= 0.0001f) {
            colorState.value = Color.Transparent
            colorProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (resolvedTarget != null && current == resolvedTarget) {
            colorProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (motion.reducedMotion) {
            colorProgress.snapTo(1f)
            colorState.value = resolvedTarget ?: Color.Transparent
            return@LaunchedEffect
        }

        val fromColor = if (current.alpha <= 0.0001f && resolvedTarget != null) {
            resolvedTarget.copy(alpha = 0f)
        } else {
            current
        }
        val toColor = resolvedTarget ?: current.copy(alpha = 0f)
        val fromOklab = fromColor.toOklab()
        val toOklab = toColor.toOklab()

        colorProgress.snapTo(0f)
        colorProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = VayuMotion.PALETTE_TRANSITION_DURATION_MS,
                easing = EaseOut,
            ),
        ) {
            colorState.value = lerpOklab(fromOklab, toOklab, value)
        }
        colorState.value = resolvedTarget ?: Color.Transparent
    }

    LaunchedEffect(isVisible, motion.reducedMotion) {
        val targetVis = if (isVisible) 1f else 0f
        if (visibilityAlpha.value == targetVis) return@LaunchedEffect
        if (motion.reducedMotion) {
            visibilityAlpha.snapTo(targetVis)
        } else {
            visibilityAlpha.animateTo(
                targetValue = targetVis,
                animationSpec = tween(
                    durationMillis = CoverGradientSpec.ROUTE_CROSSFADE_DURATION_MS,
                    easing = EaseOut,
                ),
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer()
            .drawBehind {
                if (size.width <= 0f || size.height <= 0f) return@drawBehind
                val drawColor = colorState.value
                val vis = visibilityAlpha.value.coerceIn(0f, 1f)
                if (drawColor.alpha * vis <= 0.001f) return@drawBehind
                val stops = buildCoverGradientStops(
                    topColor = drawColor,
                    alphaMultiplier = vis,
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colorStops = stops,
                        startY = 0f,
                        endY = size.height,
                    ),
                )
            },
    )
}
