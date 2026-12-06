package com.example.vayu.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuColors
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.lerpOklab
import com.example.vayu.core.palette.PaletteColorMath
import kotlin.math.max
import kotlin.math.min

val VayuBrandNavy = Color(0xFF0C1834)
val VayuBrandCream = Color(0xFFF5EAD7)
val VayuBrandGold = Color(0xFFE2BD78)

internal const val VAYU_LOGO_MIN_BAR_CONTRAST = 3.0f
internal const val VAYU_LOGO_DYNAMIC_BORDER_ALPHA = 0.20f
internal const val VAYU_LOGO_TRANSITION_MS = 300

/**
 * Canonical SVG geometry and adaptive-icon transform constants matching
 * `docs/branding/vayu-icon.svg` and the XML vector drawables
 * (`ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`, `ic_splash_logo.xml`).
 */
internal object VayuLogoGeometry {
    const val SVG_VIEWBOX_SIZE = 64f
    const val CORNER_RADIUS_FRACTION = 0.25f

    const val V_PATH_DATA = "M17,20 L30,48 Q32,52 34,48 L48,17"
    const val WAVE_PATH_DATA = "M17,20 C22,15 26,15 31,20 S41,23 48,17"
    const val BARS_PATH_DATA = "M23,18 v14 m4,-14 v23 m5,-20 v27 m5,-26 v19 m5,-20 v10"

    const val V_STROKE_WIDTH = 4f
    const val WAVE_STROKE_WIDTH = 3.4f
    const val BARS_STROKE_WIDTH = 1.35f

    const val ADAPTIVE_VIEWPORT_SIZE = 108f
    const val ADAPTIVE_CENTER = 54f
    const val ADAPTIVE_SAFE_ZONE_DIAMETER = 66f
    const val ADAPTIVE_SAFE_ZONE_RADIUS = ADAPTIVE_SAFE_ZONE_DIAMETER / 2f
    const val ADAPTIVE_SCALE = 1.2f
    const val ADAPTIVE_PIVOT_X = 32.5f
    const val ADAPTIVE_PIVOT_Y = 33.275f
    const val ADAPTIVE_TRANSLATE_X = 21.5f
    const val ADAPTIVE_TRANSLATE_Y = 20.725f

    data class GlyphBounds(
        val minX: Float,
        val minY: Float,
        val maxX: Float,
        val maxY: Float,
    ) {
        val width: Float get() = maxX - minX
        val height: Float get() = maxY - minY
        val centerX: Float get() = (minX + maxX) * 0.5f
        val centerY: Float get() = (minY + maxY) * 0.5f
    }

    data class ComposePaths(
        val vPath: Path,
        val wavePath: Path,
        val barsPath: Path,
    )

    fun buildComposePaths(): ComposePaths = ComposePaths(
        vPath = PathParser().parsePathString(V_PATH_DATA).toPath(),
        wavePath = PathParser().parsePathString(WAVE_PATH_DATA).toPath(),
        barsPath = PathParser().parsePathString(BARS_PATH_DATA).toPath(),
    )

    val svgGlyphBounds: GlyphBounds by lazy(LazyThreadSafetyMode.NONE) {
        computeSvgGlyphBounds()
    }
    val adaptiveGlyphBounds: GlyphBounds by lazy(LazyThreadSafetyMode.NONE) {
        transformToAdaptiveIcon(svgGlyphBounds)
    }
    val logoGlyphWidthFraction: Float get() = svgGlyphBounds.width / SVG_VIEWBOX_SIZE
    val logoGlyphCenterFractionX: Float get() = svgGlyphBounds.centerX / SVG_VIEWBOX_SIZE
    val logoGlyphCenterFractionY: Float get() = svgGlyphBounds.centerY / SVG_VIEWBOX_SIZE
    val iconGlyphWidthFraction: Float get() = adaptiveGlyphBounds.width / ADAPTIVE_VIEWPORT_SIZE
    val iconGlyphCenterFractionX: Float get() = adaptiveGlyphBounds.centerX / ADAPTIVE_VIEWPORT_SIZE
    val iconGlyphCenterFractionY: Float get() = adaptiveGlyphBounds.centerY / ADAPTIVE_VIEWPORT_SIZE

    fun computeSvgGlyphBounds(samplesPerCurve: Int = 256): GlyphBounds {
        val vBounds = computeStrokedPathBounds(V_PATH_DATA, V_STROKE_WIDTH, samplesPerCurve)
        val waveBounds = computeStrokedPathBounds(WAVE_PATH_DATA, WAVE_STROKE_WIDTH, samplesPerCurve)
        val barsBounds = computeStrokedPathBounds(BARS_PATH_DATA, BARS_STROKE_WIDTH, samplesPerCurve)
        return GlyphBounds(
            minX = min(vBounds.minX, min(waveBounds.minX, barsBounds.minX)),
            minY = min(vBounds.minY, min(waveBounds.minY, barsBounds.minY)),
            maxX = max(vBounds.maxX, max(waveBounds.maxX, barsBounds.maxX)),
            maxY = max(vBounds.maxY, max(waveBounds.maxY, barsBounds.maxY)),
        )
    }

    fun transformToAdaptiveIcon(svgBounds: GlyphBounds): GlyphBounds = GlyphBounds(
        minX = ADAPTIVE_SCALE * (svgBounds.minX - ADAPTIVE_PIVOT_X) + ADAPTIVE_PIVOT_X + ADAPTIVE_TRANSLATE_X,
        minY = ADAPTIVE_SCALE * (svgBounds.minY - ADAPTIVE_PIVOT_Y) + ADAPTIVE_PIVOT_Y + ADAPTIVE_TRANSLATE_Y,
        maxX = ADAPTIVE_SCALE * (svgBounds.maxX - ADAPTIVE_PIVOT_X) + ADAPTIVE_PIVOT_X + ADAPTIVE_TRANSLATE_X,
        maxY = ADAPTIVE_SCALE * (svgBounds.maxY - ADAPTIVE_PIVOT_Y) + ADAPTIVE_PIVOT_Y + ADAPTIVE_TRANSLATE_Y,
    )

    private fun computeStrokedPathBounds(
        pathData: String,
        strokeWidth: Float,
        samplesPerCurve: Int,
    ): GlyphBounds {
        val nodes = PathParser().parsePathString(pathData).toNodes()
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY

        fun record(x: Float, y: Float) {
            if (x < minX) minX = x
            if (y < minY) minY = y
            if (x > maxX) maxX = x
            if (y > maxY) maxY = y
        }

        var cx = 0f
        var cy = 0f
        var prevCtrlX = 0f
        var prevCtrlY = 0f
        var hasCubicCtrl = false

        for (node in nodes) {
            when (node) {
                is PathNode.MoveTo -> {
                    cx = node.x
                    cy = node.y
                    record(cx, cy)
                    hasCubicCtrl = false
                }
                is PathNode.RelativeMoveTo -> {
                    cx += node.dx
                    cy += node.dy
                    record(cx, cy)
                    hasCubicCtrl = false
                }
                is PathNode.LineTo -> {
                    cx = node.x
                    cy = node.y
                    record(cx, cy)
                    hasCubicCtrl = false
                }
                is PathNode.RelativeVerticalTo -> {
                    cy += node.dy
                    record(cx, cy)
                    hasCubicCtrl = false
                }
                is PathNode.QuadTo -> {
                    val x0 = cx
                    val y0 = cy
                    for (i in 1..samplesPerCurve) {
                        val t = i / samplesPerCurve.toFloat()
                        val mt = 1f - t
                        val x = mt * mt * x0 + 2f * mt * t * node.x1 + t * t * node.x2
                        val y = mt * mt * y0 + 2f * mt * t * node.y1 + t * t * node.y2
                        record(x, y)
                    }
                    cx = node.x2
                    cy = node.y2
                    hasCubicCtrl = false
                }
                is PathNode.CurveTo -> {
                    val x0 = cx
                    val y0 = cy
                    for (i in 1..samplesPerCurve) {
                        val t = i / samplesPerCurve.toFloat()
                        val mt = 1f - t
                        val x = mt * mt * mt * x0 +
                            3f * mt * mt * t * node.x1 +
                            3f * mt * t * t * node.x2 +
                            t * t * t * node.x3
                        val y = mt * mt * mt * y0 +
                            3f * mt * mt * t * node.y1 +
                            3f * mt * t * t * node.y2 +
                            t * t * t * node.y3
                        record(x, y)
                    }
                    prevCtrlX = node.x2
                    prevCtrlY = node.y2
                    hasCubicCtrl = true
                    cx = node.x3
                    cy = node.y3
                }
                is PathNode.ReflectiveCurveTo -> {
                    val x0 = cx
                    val y0 = cy
                    val c1x = if (hasCubicCtrl) 2f * cx - prevCtrlX else cx
                    val c1y = if (hasCubicCtrl) 2f * cy - prevCtrlY else cy
                    for (i in 1..samplesPerCurve) {
                        val t = i / samplesPerCurve.toFloat()
                        val mt = 1f - t
                        val x = mt * mt * mt * x0 +
                            3f * mt * mt * t * c1x +
                            3f * mt * t * t * node.x1 +
                            t * t * t * node.x2
                        val y = mt * mt * mt * y0 +
                            3f * mt * mt * t * c1y +
                            3f * mt * t * t * node.y1 +
                            t * t * t * node.y2
                        record(x, y)
                    }
                    prevCtrlX = node.x1
                    prevCtrlY = node.y1
                    hasCubicCtrl = true
                    cx = node.x2
                    cy = node.y2
                }
                else -> error("Unsupported PathNode in VayuLogoGeometry: $node")
            }
        }

        val radius = strokeWidth * 0.5f
        return GlyphBounds(
            minX = minX - radius,
            minY = minY - radius,
            maxX = maxX + radius,
            maxY = maxY + radius,
        )
    }
}

@Immutable
data class VayuLogoColors(
    val background: Color,
    val glyph: Color,
    val bar: Color,
    val border: Color,
)

val DefaultVayuLogoColors = VayuLogoColors(
    background = VayuBrandNavy,
    glyph = VayuBrandCream,
    bar = VayuBrandGold,
    border = VayuBrandCream.copy(alpha = 0f),
)

/**
 * Pure color selector for [VayuLogoMark].
 *
 * Uses brand navy/cream/gold when Dynamic artwork is off or no palette is available.
 * When Dynamic artwork is active with a palette, uses the dark-mode [VayuColors.background],
 * keeps cream `#F5EAD7` for the V and wave, uses the dark-mode [VayuColors.accent] for the bars
 * when its WCAG contrast against [VayuColors.background] is at least 3:1 (falling back to gold
 * `#E2BD78`), and adds a 20% cream border.
 */
fun resolveVayuLogoColors(
    dynamicArtworkEnabled: Boolean,
    darkPaletteTokens: VayuColors?,
): VayuLogoColors {
    if (!dynamicArtworkEnabled || darkPaletteTokens == null || !darkPaletteTokens.isDynamicPalette) {
        return DefaultVayuLogoColors
    }
    val bg = darkPaletteTokens.background
    val candidateAccent = darkPaletteTokens.accent
    val contrast = PaletteColorMath.contrastRatio(candidateAccent.toArgb(), bg.toArgb())
    val barColor = if (contrast >= VAYU_LOGO_MIN_BAR_CONTRAST) {
        candidateAccent
    } else {
        VayuBrandGold
    }
    return VayuLogoColors(
        background = bg,
        glyph = VayuBrandCream,
        bar = barColor,
        border = VayuBrandCream.copy(alpha = VAYU_LOGO_DYNAMIC_BORDER_ALPHA),
    )
}

@Stable
private class VayuLogoColorState(initial: VayuLogoColors) {
    var background: Color by mutableStateOf(initial.background)
    var glyph: Color by mutableStateOf(initial.glyph)
    var bar: Color by mutableStateOf(initial.bar)
    var border: Color by mutableStateOf(initial.border)

    fun matches(target: VayuLogoColors): Boolean =
        background == target.background &&
            glyph == target.glyph &&
            bar == target.bar &&
            border == target.border

    fun updateFrom(target: VayuLogoColors) {
        background = target.background
        glyph = target.glyph
        bar = target.bar
        border = target.border
    }
}

@Composable
fun VayuLogoMark(
    modifier: Modifier = Modifier,
    colors: VayuLogoColors = DefaultVayuLogoColors,
    size: Dp = 44.dp,
    contentDescription: String? = stringResource(R.string.app_name),
    isSplashTarget: Boolean = false,
) {
    val motion = VayuThemeTokens.motion
    val colorState = remember { VayuLogoColorState(colors) }
    val transitionProgress = remember { Animatable(1f) }

    LaunchedEffect(colors, motion.reducedMotion) {
        if (colorState.matches(colors)) {
            transitionProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (motion.reducedMotion) {
            transitionProgress.snapTo(1f)
            colorState.updateFrom(colors)
            return@LaunchedEffect
        }

        val fromBg = colorState.background
        val fromGlyph = colorState.glyph
        val fromBar = colorState.bar
        val fromBorder = colorState.border

        transitionProgress.snapTo(0f)
        transitionProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = VAYU_LOGO_TRANSITION_MS, easing = EaseOut),
        ) {
            colorState.background = lerpOklab(fromBg, colors.background, value)
            colorState.glyph = lerpOklab(fromGlyph, colors.glyph, value)
            colorState.bar = lerpOklab(fromBar, colors.bar, value)
            colorState.border = lerpOklab(fromBorder, colors.border, value)
        }
        colorState.updateFrom(colors)
    }

    val paths = remember { VayuLogoGeometry.buildComposePaths() }
    val semanticsModifier = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    if (isSplashTarget) {
        DisposableEffect(Unit) {
            onDispose {
                SplashLogoHandoverCoordinator.clearHeroBounds()
            }
        }
    }
    val splashModifier = if (isSplashTarget) {
        Modifier
            .onGloballyPositioned { coordinates ->
                if (coordinates.isAttached) {
                    val rect = coordinates.boundsInWindow()
                    SplashLogoHandoverCoordinator.publishHeroBounds(
                        SplashRectPx(
                            left = rect.left,
                            top = rect.top,
                            right = rect.right,
                            bottom = rect.bottom,
                        ),
                    )
                }
            }
            .graphicsLayer {
                alpha = SplashLogoHandoverCoordinator.currentLogoAlpha()
            }
    } else {
        Modifier
    }

    Canvas(
        modifier = modifier
            .size(size)
            .then(splashModifier)
            .then(semanticsModifier),
    ) {
        val boxSide = this.size.minDimension
        val cornerRadiusPx = boxSide * VayuLogoGeometry.CORNER_RADIUS_FRACTION
        drawRoundRect(
            color = colorState.background,
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
        )

        val svgScale = boxSide / VayuLogoGeometry.SVG_VIEWBOX_SIZE
        val glyphColor = colorState.glyph
        val barColor = colorState.bar
        withTransform({
            scale(scaleX = svgScale, scaleY = svgScale, pivot = Offset.Zero)
        }) {
            drawPath(
                path = paths.vPath,
                color = glyphColor,
                style = Stroke(
                    width = VayuLogoGeometry.V_STROKE_WIDTH,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
            drawPath(
                path = paths.wavePath,
                color = glyphColor,
                style = Stroke(
                    width = VayuLogoGeometry.WAVE_STROKE_WIDTH,
                    cap = StrokeCap.Round,
                ),
            )
            drawPath(
                path = paths.barsPath,
                color = barColor,
                style = Stroke(
                    width = VayuLogoGeometry.BARS_STROKE_WIDTH,
                    cap = StrokeCap.Round,
                ),
            )
        }

        val borderColor = colorState.border
        if (borderColor.alpha > 0f) {
            val strokePx = 1.dp.toPx()
            val halfStroke = strokePx * 0.5f
            val innerCorner = (cornerRadiusPx - halfStroke).coerceAtLeast(0f)
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(halfStroke, halfStroke),
                size = Size(this.size.width - strokePx, this.size.height - strokePx),
                cornerRadius = CornerRadius(innerCorner, innerCorner),
                style = Stroke(width = strokePx),
            )
        }
    }
}
