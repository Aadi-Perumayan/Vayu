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
import com.example.vayu.core.model.CoverGradientStrength
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.Oklab
import com.example.vayu.core.palette.OklabMath

/**
 * Three-color cover gradient stops (`primary` at top, `secondary` around 18%,
 * `accent` around 30%, fading to transparent by 45% of screen height).
 */
@Immutable
data class CoverGradientStops(
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val isNeutralHaze: Boolean = false,
    val brightestXFraction: Float = 0.5f,
    val heightFraction: Float = CoverGradientSpec.GRADIENT_HEIGHT_FRACTION,
) {
    fun withAlpha(alpha: Float): CoverGradientStops {
        val a = alpha.coerceIn(0f, 1f)
        return CoverGradientStops(
            primary = primary.copy(alpha = a),
            secondary = secondary.copy(alpha = a),
            accent = accent.copy(alpha = a),
            isNeutralHaze = isNeutralHaze,
            brightestXFraction = brightestXFraction,
            heightFraction = heightFraction,
        )
    }

    companion object {
        val Transparent: CoverGradientStops = CoverGradientStops(
            primary = Color.Transparent,
            secondary = Color.Transparent,
            accent = Color.Transparent,
        )
    }
}

/**
 * Centralized stop positions, eased alpha curve, and mode top-alpha caps for the
 * top cover-gradient wash behind screens.
 */
@Immutable
object CoverGradientSpec {
    /** Total vertical span of the gradient relative to window height (45%). */
    const val GRADIENT_HEIGHT_FRACTION: Float = 0.45f

    /** Extended vertical span on Home so the fade flows past the hero into content below. */
    const val HOME_GRADIENT_HEIGHT_FRACTION: Float = 0.68f

    /** Downsampled bitmap dimension used for lazy CoverPalette extraction (~64px). */
    const val BITMAP_SAMPLE_DIM_PX: Int = 64

    /** Root visibility crossfade duration matching navigation fade transitions. */
    const val ROUTE_CROSSFADE_DURATION_MS: Int = 250

    /** Contrast-capped top alpha for Default Light mode (warm accent #A77C61). */
    const val DEFAULT_LIGHT_TOP_ALPHA: Float = 0.08f

    /** Contrast-capped top alpha for Default Dark mode (warm accent #C69A7D). */
    const val DEFAULT_DARK_TOP_ALPHA: Float = 0.16f

    /** Contrast-capped top alpha for Default Dark AMOLED mode over #000000. */
    const val DEFAULT_AMOLED_DARK_TOP_ALPHA: Float = 0.26f

    /** Contrast-capped top alpha for Dynamic Light mode (luminous cover gradient stops). */
    const val DYNAMIC_LIGHT_TOP_ALPHA: Float = 0.28f

    /** Contrast-capped top alpha for Dynamic Dark mode (luminous cover gradient stops). */
    const val DYNAMIC_DARK_TOP_ALPHA: Float = 0.28f

    /** Contrast-capped top alpha for Dynamic Dark AMOLED mode over #000000. */
    const val DYNAMIC_AMOLED_DARK_TOP_ALPHA: Float = 0.40f

    /** Contrast-safe top alpha for neutral frosted haze in Dynamic Dark mode. */
    const val NEUTRAL_HAZE_DARK_TOP_ALPHA: Float = 0.14f

    /** Contrast-safe top alpha for neutral frosted haze in Dynamic Dark AMOLED mode over #000000. */
    const val NEUTRAL_HAZE_AMOLED_DARK_TOP_ALPHA: Float = 0.22f

    /** Contrast-safe top alpha for neutral frosted haze in Dynamic Light mode. */
    const val NEUTRAL_HAZE_LIGHT_TOP_ALPHA: Float = 0.30f

    /** Appearance-safe OKLab lightness windows for luminous gradient stops. */
    const val DARK_MIN_OKLAB_L: Float = 0.30f
    const val DARK_MAX_OKLAB_L: Float = 0.46f
    const val LIGHT_MIN_OKLAB_L: Float = 0.87f
    const val LIGHT_MAX_OKLAB_L: Float = 0.94f

    /**
     * Named eased stop positions (fraction of window height) ending at [GRADIENT_HEIGHT_FRACTION]:
     * primary at 0%, OKLab intermediates at 6% and 12%, secondary at 18%, OKLab intermediate at 24%,
     * accent at 30%, eased fade-out through 38% to transparent at 45%.
     */
    const val STOP_0_POSITION: Float = 0.00f
    const val STOP_1_POSITION: Float = 0.06f
    const val STOP_2_POSITION: Float = 0.12f
    const val STOP_3_POSITION: Float = 0.18f
    const val STOP_4_POSITION: Float = 0.24f
    const val STOP_5_POSITION: Float = 0.30f
    const val STOP_6_POSITION: Float = 0.38f
    const val STOP_7_POSITION: Float = GRADIENT_HEIGHT_FRACTION

    /** Named eased alpha weights (monotonic smoothstep falloff to 0 at [STOP_7_POSITION]). */
    const val STOP_0_ALPHA_WEIGHT: Float = 1.00f
    const val STOP_1_ALPHA_WEIGHT: Float = 0.94f
    const val STOP_2_ALPHA_WEIGHT: Float = 0.80f
    const val STOP_3_ALPHA_WEIGHT: Float = 0.64f
    const val STOP_4_ALPHA_WEIGHT: Float = 0.47f
    const val STOP_5_ALPHA_WEIGHT: Float = 0.31f
    const val STOP_6_ALPHA_WEIGHT: Float = 0.12f
    const val STOP_7_ALPHA_WEIGHT: Float = 0.00f

    val STOP_POSITIONS: FloatArray = floatArrayOf(
        STOP_0_POSITION,
        STOP_1_POSITION,
        STOP_2_POSITION,
        STOP_3_POSITION,
        STOP_4_POSITION,
        STOP_5_POSITION,
        STOP_6_POSITION,
        STOP_7_POSITION,
    )

    val STOP_ALPHA_WEIGHTS: FloatArray = floatArrayOf(
        STOP_0_ALPHA_WEIGHT,
        STOP_1_ALPHA_WEIGHT,
        STOP_2_ALPHA_WEIGHT,
        STOP_3_ALPHA_WEIGHT,
        STOP_4_ALPHA_WEIGHT,
        STOP_5_ALPHA_WEIGHT,
        STOP_6_ALPHA_WEIGHT,
        STOP_7_ALPHA_WEIGHT,
    )
}

/**
 * Applies [strength] by multiplying OKLab chroma and clamping back into the sRGB gamut
 * by reducing chroma (never channel-clipping), so hues do not shift.
 */
fun applyCoverGradientStrength(
    color: Color,
    strength: CoverGradientStrength,
): Color {
    if (strength.chromaMultiplier == 1.0f) return color
    val lab = OklabMath.rgbFloatToOklab(color.red, color.green, color.blue)
    val boosted = OklabMath.boostChromaInGamut(lab, strength.chromaMultiplier)
    return OklabColor(l = boosted.l, a = boosted.a, b = boosted.b, alpha = color.alpha).toComposeColor()
}

private fun adaptRawStopForAppearance(
    rawArgb: Int,
    strength: CoverGradientStrength,
    isDarkAppearance: Boolean,
    topAlpha: Float,
): Color {
    val rawLab = OklabMath.rgbFloatToOklab(
        r = ((rawArgb ushr 16) and 0xFF) / 255f,
        g = ((rawArgb ushr 8) and 0xFF) / 255f,
        b = (rawArgb and 0xFF) / 255f,
    )
    val boosted = OklabMath.boostChromaInGamut(rawLab, strength.chromaMultiplier)
    val adaptedL = if (isDarkAppearance) {
        boosted.l.coerceIn(CoverGradientSpec.DARK_MIN_OKLAB_L, CoverGradientSpec.DARK_MAX_OKLAB_L)
    } else {
        boosted.l.coerceIn(CoverGradientSpec.LIGHT_MIN_OKLAB_L, CoverGradientSpec.LIGHT_MAX_OKLAB_L)
    }
    val inGamut = OklabMath.clampToSrgbGamutByChroma(adaptedL, boosted.a, boosted.b)
    return OklabColor(
        l = inGamut.l,
        a = inGamut.a,
        b = inGamut.b,
        alpha = topAlpha,
    ).toComposeColor()
}

/**
 * Selects the three gradient stop colors (including their contrast-capped alpha and
 * [strength] chroma boost) for the current theme mode, artwork setting, and [CoverPalette].
 *
 * Returns `null` when the gradient is disabled or when Dynamic artwork mode is active
 * without a usable cover palette (missing artwork or neutral fallback).
 */
fun resolveCoverGradientColors(
    enabled: Boolean,
    dynamicArtworkEnabled: Boolean,
    isDarkAppearance: Boolean,
    palette: CoverPalette?,
    strength: CoverGradientStrength = CoverGradientStrength.NORMAL,
    nonDynamicAccent: Color = if (isDarkAppearance) DarkVayuColors.accent else LightVayuColors.accent,
    isAmoledBlack: Boolean = false,
): CoverGradientStops? {
    if (!enabled) return null
    val amoledDark = isAmoledBlack && isDarkAppearance
    if (!dynamicArtworkEnabled) {
        val topAlpha = when {
            amoledDark -> CoverGradientSpec.DEFAULT_AMOLED_DARK_TOP_ALPHA
            isDarkAppearance -> CoverGradientSpec.DEFAULT_DARK_TOP_ALPHA
            else -> CoverGradientSpec.DEFAULT_LIGHT_TOP_ALPHA
        }
        val defaultColor = nonDynamicAccent.copy(alpha = topAlpha)
        return CoverGradientStops(
            primary = defaultColor,
            secondary = defaultColor,
            accent = defaultColor,
        )
    }
    if (palette == null || palette.isFallback) return null

    val topAlpha = when {
        amoledDark -> CoverGradientSpec.DYNAMIC_AMOLED_DARK_TOP_ALPHA
        isDarkAppearance -> CoverGradientSpec.DYNAMIC_DARK_TOP_ALPHA
        else -> CoverGradientSpec.DYNAMIC_LIGHT_TOP_ALPHA
    }

    return CoverGradientStops(
        primary = adaptRawStopForAppearance(palette.gradientPrimary, strength, isDarkAppearance, topAlpha),
        secondary = adaptRawStopForAppearance(palette.gradientSecondary, strength, isDarkAppearance, topAlpha),
        accent = adaptRawStopForAppearance(palette.gradientAccent, strength, isDarkAppearance, topAlpha),
    )
}

/**
 * Resolves [CoverGradientStops] from the shared [com.example.vayu.core.palette.CoverColorSample].
 *
 * - Default (non-Dynamic) mode keeps the warm cream and brown theme intact.
 * - Dynamic mode with colourful covers uses the sampler's real vivid zone colours in a lighter,
 *   more luminous glow family while preserving contrast.
 * - Dynamic mode with `IS_NEUTRAL` covers uses neutral frosted white and light-grey haze
 *   lighter toward the cover's brightest corner, with zero invented hues.
 */
fun resolveCoverGradientColorsFromSample(
    enabled: Boolean,
    dynamicArtworkEnabled: Boolean,
    isDarkAppearance: Boolean,
    colorSample: com.example.vayu.core.palette.CoverColorSample?,
    strength: CoverGradientStrength = CoverGradientStrength.NORMAL,
    heightFraction: Float = CoverGradientSpec.GRADIENT_HEIGHT_FRACTION,
    nonDynamicAccent: Color = if (isDarkAppearance) DarkVayuColors.accent else LightVayuColors.accent,
    isAmoledBlack: Boolean = false,
): CoverGradientStops? {
    if (!enabled) return null
    val amoledDark = isAmoledBlack && isDarkAppearance
    if (!dynamicArtworkEnabled) {
        val topAlpha = when {
            amoledDark -> CoverGradientSpec.DEFAULT_AMOLED_DARK_TOP_ALPHA
            isDarkAppearance -> CoverGradientSpec.DEFAULT_DARK_TOP_ALPHA
            else -> CoverGradientSpec.DEFAULT_LIGHT_TOP_ALPHA
        }
        val defaultColor = nonDynamicAccent.copy(alpha = topAlpha)
        return CoverGradientStops(
            primary = defaultColor,
            secondary = defaultColor,
            accent = defaultColor,
            heightFraction = heightFraction,
        )
    }
    if (colorSample == null) return null

    if (colorSample.isNeutral) {
        val strengthScale = when (strength) {
            CoverGradientStrength.SOFT -> 0.80f
            CoverGradientStrength.NORMAL -> 1.00f
            CoverGradientStrength.VIVID -> 1.12f
        }
        val baseAlpha = when {
            amoledDark -> CoverGradientSpec.NEUTRAL_HAZE_AMOLED_DARK_TOP_ALPHA * strengthScale
            isDarkAppearance -> CoverGradientSpec.NEUTRAL_HAZE_DARK_TOP_ALPHA * strengthScale
            else -> CoverGradientSpec.NEUTRAL_HAZE_LIGHT_TOP_ALPHA * strengthScale
        }.coerceIn(0f, 0.45f)

        val neutralStops = if (isDarkAppearance) {
            Triple(
                Color(0xFFEAEAEA).copy(alpha = baseAlpha),
                Color(0xFFD0D0D0).copy(alpha = baseAlpha * 0.88f),
                Color(0xFFB4B4B4).copy(alpha = baseAlpha * 0.72f),
            )
        } else {
            Triple(
                Color(0xFFFFFFFF).copy(alpha = baseAlpha),
                Color(0xFFE6E6E6).copy(alpha = baseAlpha * 0.90f),
                Color(0xFFD0D0D0).copy(alpha = baseAlpha * 0.76f),
            )
        }
        return CoverGradientStops(
            primary = neutralStops.first,
            secondary = neutralStops.second,
            accent = neutralStops.third,
            isNeutralHaze = true,
            brightestXFraction = colorSample.brightestCorner.xFraction,
            heightFraction = heightFraction,
        )
    }

    val topAlpha = when {
        amoledDark -> CoverGradientSpec.DYNAMIC_AMOLED_DARK_TOP_ALPHA
        isDarkAppearance -> CoverGradientSpec.DYNAMIC_DARK_TOP_ALPHA
        else -> CoverGradientSpec.DYNAMIC_LIGHT_TOP_ALPHA
    }
    val zones = colorSample.zoneColors
    val primaryArgb = zones.firstOrNull()?.argb ?: com.example.vayu.core.palette.CoverColorSampler.HAZE_LIGHT_GREY_1_ARGB
    val secondaryArgb = zones.getOrNull(1)?.argb ?: primaryArgb
    val accentArgb = zones.getOrNull(2)?.argb ?: zones.lastOrNull()?.argb ?: secondaryArgb

    return CoverGradientStops(
        primary = adaptRawStopForAppearance(primaryArgb, strength, isDarkAppearance, topAlpha),
        secondary = adaptRawStopForAppearance(secondaryArgb, strength, isDarkAppearance, topAlpha),
        accent = adaptRawStopForAppearance(accentArgb, strength, isDarkAppearance, topAlpha),
        isNeutralHaze = false,
        brightestXFraction = colorSample.brightestCorner.xFraction,
        heightFraction = heightFraction,
    )
}

/**
 * Convenience accessor returning the top gradient color for the current theme mode,
 * artwork setting, and [CoverPalette].
 */
fun resolveCoverGradientColor(
    enabled: Boolean,
    dynamicArtworkEnabled: Boolean,
    isDarkAppearance: Boolean,
    palette: CoverPalette?,
    strength: CoverGradientStrength = CoverGradientStrength.NORMAL,
): Color? = resolveCoverGradientColors(
    enabled = enabled,
    dynamicArtworkEnabled = dynamicArtworkEnabled,
    isDarkAppearance = isDarkAppearance,
    palette = palette,
    strength = strength,
)?.primary

/**
 * Builds the 8-stop eased vertical gradient color stops from [stops], interpolating
 * between primary -> secondary -> accent in OKLab so hues never go muddy.
 */
internal fun buildCoverGradientStops(
    stops: CoverGradientStops,
    alphaMultiplier: Float = 1f,
    destination: Array<Pair<Float, Color>>? = null,
): Array<Pair<Float, Color>> {
    val clampedMultiplier = alphaMultiplier.coerceIn(0f, 1f)
    val positions = CoverGradientSpec.STOP_POSITIONS
    val weights = CoverGradientSpec.STOP_ALPHA_WEIGHTS
    val out = if (destination != null && destination.size == positions.size) {
        destination
    } else {
        Array(positions.size) { 0f to Color.Transparent }
    }

    val pLab = stops.primary.toOklab()
    val sLab = stops.secondary.toOklab()
    val aLab = stops.accent.toOklab()
    val heightScale = if (CoverGradientSpec.GRADIENT_HEIGHT_FRACTION > 0f) {
        (stops.heightFraction / CoverGradientSpec.GRADIENT_HEIGHT_FRACTION).coerceIn(0.5f, 2f)
    } else {
        1f
    }

    val stop0Color = stops.primary
    val stop1Color = lerpOklab(pLab, sLab, 1f / 3f)
    val stop2Color = lerpOklab(pLab, sLab, 2f / 3f)
    val stop3Color = stops.secondary
    val stop4Color = lerpOklab(sLab, aLab, 0.5f)
    val stop5Color = stops.accent
    val stop6Color = stops.accent
    val stop7Color = stops.accent

    val rawColors = arrayOf(
        stop0Color,
        stop1Color,
        stop2Color,
        stop3Color,
        stop4Color,
        stop5Color,
        stop6Color,
        stop7Color,
    )

    for (index in positions.indices) {
        val base = rawColors[index]
        val stopAlpha = (base.alpha * clampedMultiplier * weights[index]).coerceIn(0f, 1f)
        val scaledPos = (positions[index] * heightScale).coerceIn(0f, 1f)
        out[index] = scaledPos to base.copy(alpha = stopAlpha)
    }
    return out
}

internal fun buildCoverGradientStops(
    topColor: Color,
    alphaMultiplier: Float = 1f,
): Array<Pair<Float, Color>> = buildCoverGradientStops(
    stops = CoverGradientStops(topColor, topColor, topColor),
    alphaMultiplier = alphaMultiplier,
)

private class GradientBrushCache {
    var lastStops: CoverGradientStops? = null
    var lastVisibility: Float = -1f
    var lastHeight: Float = -1f
    var cachedBrush: Brush? = null
    val stopBuffer: Array<Pair<Float, Color>> = Array(CoverGradientSpec.STOP_POSITIONS.size) {
        0f to Color.Transparent
    }

    fun getOrBuild(
        stops: CoverGradientStops,
        visibility: Float,
        height: Float,
    ): Brush {
        val currentBrush = cachedBrush
        if (currentBrush != null &&
            lastStops == stops &&
            lastVisibility == visibility &&
            lastHeight == height
        ) {
            return currentBrush
        }
        val builtStops = buildCoverGradientStops(
            stops = stops,
            alphaMultiplier = visibility,
            destination = stopBuffer,
        )
        val brush = Brush.verticalGradient(
            colorStops = builtStops,
            startY = 0f,
            endY = height,
        )
        lastStops = stops
        lastVisibility = visibility
        lastHeight = height
        cachedBrush = brush
        return brush
    }
}

/**
 * Single shared check deciding whether cover-derived decorative gradients or haze
 * are enabled on Home, tabs, and detail pages.
 */
fun decorativeGradientsEnabled(
    coverGradientEnabled: Boolean,
    surfaceStyle: SurfaceStyle = SurfaceStyle.GLASS,
): Boolean = coverGradientEnabled && surfaceStyle != SurfaceStyle.FLAT

/**
 * Draws a fixed, edge-to-edge vertical cover-gradient wash in the top 45% of the screen.
 *
 * Crossfades all three stops and on/off visibility over [VayuMotion.PALETTE_TRANSITION_DURATION_MS]
 * using a single progress value and OKLab shortest-hue interpolation read strictly in the Draw phase.
 * Rebuilds the underlying [Brush] only when colors, visibility, or height change.
 */
@Composable
fun CoverGradientBackground(
    targetStops: CoverGradientStops?,
    modifier: Modifier = Modifier,
    isVisible: Boolean = true,
) {
    val motion = VayuThemeTokens.motion
    val stopsState = remember { mutableStateOf(targetStops ?: CoverGradientStops.Transparent) }
    val colorProgress = remember { Animatable(1f) }
    val visibilityAlpha = remember { Animatable(if (isVisible) 1f else 0f) }
    val brushCache = remember { GradientBrushCache() }

    LaunchedEffect(targetStops, motion.reducedMotion) {
        val current = stopsState.value
        val resolvedTarget = targetStops
        val currentInvisible = current.primary.alpha <= 0.0001f &&
            current.secondary.alpha <= 0.0001f &&
            current.accent.alpha <= 0.0001f

        if (resolvedTarget == null && currentInvisible) {
            stopsState.value = CoverGradientStops.Transparent
            colorProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (resolvedTarget != null && current == resolvedTarget) {
            colorProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (motion.reducedMotion) {
            colorProgress.snapTo(1f)
            stopsState.value = resolvedTarget ?: CoverGradientStops.Transparent
            return@LaunchedEffect
        }

        val fromStops = if (currentInvisible && resolvedTarget != null) {
            resolvedTarget.withAlpha(0f)
        } else {
            current
        }
        val toStops = resolvedTarget ?: current.withAlpha(0f)

        val fromP = fromStops.primary.toOklab()
        val fromS = fromStops.secondary.toOklab()
        val fromA = fromStops.accent.toOklab()
        val toP = toStops.primary.toOklab()
        val toS = toStops.secondary.toOklab()
        val toA = toStops.accent.toOklab()

        colorProgress.snapTo(0f)
        colorProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = VayuMotion.PALETTE_TRANSITION_DURATION_MS,
                easing = EaseOut,
            ),
        ) {
            stopsState.value = CoverGradientStops(
                primary = lerpOklab(fromP, toP, value),
                secondary = lerpOklab(fromS, toS, value),
                accent = lerpOklab(fromA, toA, value),
                isNeutralHaze = toStops.isNeutralHaze,
                brightestXFraction = toStops.brightestXFraction,
                heightFraction = toStops.heightFraction,
            )
        }
        stopsState.value = resolvedTarget ?: CoverGradientStops.Transparent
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
                val drawStops = stopsState.value
                val vis = visibilityAlpha.value.coerceIn(0f, 1f)
                val maxAlpha = maxOf(
                    drawStops.primary.alpha,
                    maxOf(drawStops.secondary.alpha, drawStops.accent.alpha),
                )
                if (maxAlpha * vis <= 0.001f) return@drawBehind
                val brush = brushCache.getOrBuild(
                    stops = drawStops,
                    visibility = vis,
                    height = size.height,
                )
                drawRect(brush = brush)
                if (drawStops.isNeutralHaze && vis > 0.001f) {
                    val sideRight = drawStops.brightestXFraction >= 0.5f
                    val centerX = if (sideRight) size.width else 0f
                    val hazeRadius = (size.height * drawStops.heightFraction).coerceAtLeast(1f)
                    val sideBrush = Brush.radialGradient(
                        0f to Color.White.copy(alpha = 0.06f * vis),
                        0.55f to Color.White.copy(alpha = 0.025f * vis),
                        1f to Color.White.copy(alpha = 0f),
                        center = androidx.compose.ui.geometry.Offset(centerX, 0f),
                        radius = hazeRadius,
                    )
                    drawRect(brush = sideBrush)
                }
            },
    )
}

@Composable
fun CoverGradientBackground(
    targetColor: Color?,
    modifier: Modifier = Modifier,
    isVisible: Boolean = true,
) {
    val stops = remember(targetColor) {
        targetColor?.let { CoverGradientStops(primary = it, secondary = it, accent = it) }
    }
    CoverGradientBackground(
        targetStops = stops,
        modifier = modifier,
        isVisible = isVisible,
    )
}
