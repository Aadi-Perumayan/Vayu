package com.example.vayu.core.designsystem

import android.graphics.Matrix
import android.graphics.RadialGradient
import android.graphics.RenderEffect
import android.graphics.Shader
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.vayu.core.model.SurfaceStyle
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Reusable liquid-glass surface styles per UI_SPEC.md Sections 4, 7, 9.7, 9.13, 9.14, and 17.1.
 */
enum class GlassStyle(
    val defaultShape: Shape,
    val defaultImmersiveDark: Boolean,
) {
    /** Mini player and bottom navigation dock (28dp rounded or pill passed explicitly). */
    Floating(
        defaultShape = RoundedCornerShape(28.dp),
        defaultImmersiveDark = false,
    ),

    /** Modal bottom sheets with 32dp top corners. */
    Sheet(
        defaultShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        defaultImmersiveDark = false,
    ),

    /** Lyrics dock capsule on Now Playing (32dp rounded). */
    Capsule(
        defaultShape = RoundedCornerShape(32.dp),
        defaultImmersiveDark = true,
    ),

    /** Circular player-header icon buttons. */
    Button(
        defaultShape = CircleShape,
        defaultImmersiveDark = true,
    ),
}

internal enum class GlassRimMode {
    DARK_GRADIENT,
    DARK_FLAT_15,
    LIGHT_FLAT_15,
}

enum class SurfaceRole {
    DEFAULT,
    PILL,
    BAR,
}

@Immutable
internal object VayuGlassSpec {
    const val DYNAMIC_LIGHT_VEIL_ALPHA: Float = 0.55f
    const val SHEET_DIALOG_VEIL_ALPHA: Float = 0.90f
    const val DARK_PILL_GLASS_ALPHA: Float = 0.94f
    const val LIGHT_PILL_GLASS_ALPHA: Float = 0.88f
    const val AMOLED_PILL_GLASS_ALPHA: Float = 0.82f
    const val TOP_PILL_REST_DARK_GLASS_ALPHA: Float = 0.95f
    const val TOP_PILL_REST_LIGHT_GLASS_ALPHA: Float = 0.95f
    const val TOP_PILL_REST_AMOLED_GLASS_ALPHA: Float = 0.95f
    val PILL_BLUR_RADIUS: Dp = 12.dp
    val TOP_PILL_SCROLL_THRESHOLD_DP: Dp = 48.dp
    const val MIN_TEXT_CONTRAST_RATIO: Float = 4.5f
    const val MIN_SECONDARY_CONTRAST_RATIO: Float = 3.0f

    val OverlayScrimColor: Color = Color(0xA0000000)

    val SheenTopLeftColor: Color = Color(0x22FFFFFF)
    val SheenMiddleColor: Color = Color(0x08FFFFFF)
    val SheenBottomRightColor: Color = Color(0x16FFFFFF)

    val RimTopLeftColor: Color = Color(0x66FFFFFF)
    val RimMiddleColor: Color = Color(0x10FFFFFF)
    val RimBottomRightColor: Color = Color(0x30FFFFFF)

    val DarkImmersiveRimColor: Color = Color.White.copy(alpha = 0.15f)
    val LightRimColor: Color = Color(0xFF111111).copy(alpha = 0.15f)
    val InnerTopHighlightColor: Color = Color(0x28FFFFFF)

    val SheenGradientStops: Array<Pair<Float, Color>> = arrayOf(
        0.0f to SheenTopLeftColor,
        0.5f to SheenMiddleColor,
        1.0f to SheenBottomRightColor,
    )

    val DarkRimGradientStops: Array<Pair<Float, Color>> = arrayOf(
        0.0f to RimTopLeftColor,
        0.5f to RimMiddleColor,
        1.0f to RimBottomRightColor,
    )

    val GlowOffsetY: Dp = 12.dp
    val GlowSpread: Dp = (-16).dp
    val GlowBlurExtent: Dp = 38.dp
}

internal fun resolveFlatSurfaceFill(
    colors: VayuColors,
    isFloatingOrControl: Boolean,
    immersiveDark: Boolean,
): Color = when {
    colors.isAmoledBlack && !colors.isLight -> {
        if (isFloatingOrControl) AmoledSurfaceColors.SecondarySurface else AmoledSurfaceColors.PrimarySurface
    }
    immersiveDark && colors.isLight -> {
        NowPlayingDefaultDarkVayuColors.secondarySurface
    }
    isFloatingOrControl -> colors.secondarySurface.copy(alpha = 1f)
    else -> colors.primarySurface.copy(alpha = 1f)
}

internal fun resolveChipUnselectedFill(
    colors: VayuColors,
    surfaceStyle: SurfaceStyle,
): Color = if (surfaceStyle == SurfaceStyle.FLAT) {
    resolveFlatSurfaceFill(
        colors = colors,
        isFloatingOrControl = true,
        immersiveDark = false,
    )
} else if (colors.isLight) {
    colors.primaryText.copy(alpha = 0.04f)
} else {
    Color.White.copy(alpha = 0.06f)
}

internal fun resolveControlSurfaceFill(
    colors: VayuColors,
    surfaceStyle: SurfaceStyle,
    glassFill: Color,
    immersiveDark: Boolean = false,
): Color = if (surfaceStyle == SurfaceStyle.FLAT) {
    resolveFlatSurfaceFill(
        colors = colors,
        isFloatingOrControl = true,
        immersiveDark = immersiveDark,
    )
} else {
    glassFill
}

internal fun isAmoledGlassPillOrBar(
    isAmoledBlack: Boolean,
    isLight: Boolean,
    surfaceRole: SurfaceRole,
): Boolean = isAmoledBlack && !isLight && (surfaceRole == SurfaceRole.PILL || surfaceRole == SurfaceRole.BAR)

internal fun shouldDrawGlassLightLayers(
    isAmoledBlack: Boolean,
    isLight: Boolean,
    surfaceRole: SurfaceRole,
): Boolean = !isAmoledGlassPillOrBar(
    isAmoledBlack = isAmoledBlack,
    isLight = isLight,
    surfaceRole = surfaceRole,
)

internal fun resolveBottomPillGlassAlpha(
    isLight: Boolean,
    isAmoledBlack: Boolean,
): Float = when {
    isAmoledBlack && !isLight -> VayuGlassSpec.AMOLED_PILL_GLASS_ALPHA
    isLight -> VayuGlassSpec.LIGHT_PILL_GLASS_ALPHA
    else -> VayuGlassSpec.DARK_PILL_GLASS_ALPHA
}

internal fun resolveTopPillRestGlassAlpha(
    isLight: Boolean,
    isAmoledBlack: Boolean,
): Float = when {
    isAmoledBlack && !isLight -> VayuGlassSpec.TOP_PILL_REST_AMOLED_GLASS_ALPHA
    isLight -> VayuGlassSpec.TOP_PILL_REST_LIGHT_GLASS_ALPHA
    else -> VayuGlassSpec.TOP_PILL_REST_DARK_GLASS_ALPHA
}

/**
 * Pure scroll-driven glass tint alpha for floating top pills.
 *
 * At rest (`scrollOffsetPx <= 0`), returns [restAlpha].
 * Under [reducedMotion], snaps to [scrolledAlpha] as soon as `scrollOffsetPx > 0`.
 * Otherwise linearly interpolates from [restAlpha] down to [scrolledAlpha] over [thresholdPx],
 * clamped to the range between the two alphas.
 */
internal fun computeTopPillGlassAlpha(
    scrollOffsetPx: Float,
    thresholdPx: Float,
    restAlpha: Float,
    scrolledAlpha: Float,
    reducedMotion: Boolean,
): Float {
    val safeRest = restAlpha.coerceIn(0f, 1f)
    val safeScrolled = scrolledAlpha.coerceIn(0f, 1f)
    if (!scrollOffsetPx.isFinite() || scrollOffsetPx <= 0f) return safeRest
    if (reducedMotion || !thresholdPx.isFinite() || thresholdPx <= 0f) return safeScrolled
    val t = (scrollOffsetPx / thresholdPx).coerceIn(0f, 1f)
    val interpolated = safeRest + (safeScrolled - safeRest) * t
    val lo = min(safeRest, safeScrolled)
    val hi = max(safeRest, safeScrolled)
    return interpolated.coerceIn(lo, hi)
}

/**
 * Holds a recorded [GraphicsLayer] of content strictly behind floating Glass pills so each pill
 * can draw a softly blurred copy of its own small region with zero full-screen blur and zero
 * recomposition.
 */
class VayuBackdropSource internal constructor(
    internal val layer: GraphicsLayer,
) {
    internal var sourceCoordinates: LayoutCoordinates? = null
    internal var hasRecordedContent: Boolean = false
    private val consumers = ArrayList<() -> Unit>(4)

    val hasActiveConsumers: Boolean
        get() = consumers.isNotEmpty()

    internal fun registerConsumer(invalidate: () -> Unit) {
        if (!consumers.contains(invalidate)) {
            consumers.add(invalidate)
        }
    }

    internal fun unregisterConsumer(invalidate: () -> Unit) {
        consumers.remove(invalidate)
    }

    /**
     * Requests draw-phase invalidation on all registered blurred Glass pill consumers.
     */
    fun invalidateConsumers() {
        for (i in consumers.indices) {
            consumers[i]()
        }
    }
}

val LocalVayuBackdropSource = staticCompositionLocalOf<VayuBackdropSource?> { null }

@Composable
fun rememberVayuBackdropSource(): VayuBackdropSource {
    val layer = rememberGraphicsLayer()
    return remember(layer) { VayuBackdropSource(layer) }
}

/**
 * Records this container's drawn content into [backdrop] when at least one blurred Glass pill
 * consumer is active and [SurfaceStyle.GLASS] is enabled. Otherwise draws directly with zero
 * recording overhead.
 */
fun Modifier.vayuBackdropSource(
    backdrop: VayuBackdropSource,
): Modifier = composed {
    val surfaceStyle = LocalSurfaceStyle.current
    this
        .onGloballyPositioned { coords ->
            backdrop.sourceCoordinates = coords
        }
        .drawWithContent {
            if (surfaceStyle == SurfaceStyle.GLASS && backdrop.hasActiveConsumers &&
                size.width > 0f && size.height > 0f
            ) {
                backdrop.layer.record {
                    this@drawWithContent.drawContent()
                }
                backdrop.hasRecordedContent = true
                drawLayer(backdrop.layer)
                backdrop.invalidateConsumers()
            } else {
                backdrop.hasRecordedContent = false
                drawContent()
            }
        }
}

private class BackdropBlurNode(
    var backdrop: VayuBackdropSource,
    var blurLayer: GraphicsLayer,
    var shape: Shape,
    var blurRadius: Dp,
    var enabled: Boolean,
) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {

    private var ownCoordinates: LayoutCoordinates? = null
    private var lastBlurPx: Float = -1f
    private var cachedBlurEffect: androidx.compose.ui.graphics.RenderEffect? = null
    private val clipPath = Path()
    private var registered = false

    private val invalidator: () -> Unit = {
        if (isAttached) {
            invalidateDraw()
        }
    }

    override fun onAttach() {
        syncRegistration()
    }

    override fun onDetach() {
        if (registered) {
            backdrop.unregisterConsumer(invalidator)
            registered = false
        }
        ownCoordinates = null
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        ownCoordinates = coordinates
    }

    fun update(
        newBackdrop: VayuBackdropSource,
        newBlurLayer: GraphicsLayer,
        newShape: Shape,
        newBlurRadius: Dp,
        newEnabled: Boolean,
    ) {
        if (backdrop !== newBackdrop && registered) {
            backdrop.unregisterConsumer(invalidator)
            registered = false
        }
        backdrop = newBackdrop
        blurLayer = newBlurLayer
        shape = newShape
        blurRadius = newBlurRadius
        enabled = newEnabled
        syncRegistration()
        invalidateDraw()
    }

    private fun syncRegistration() {
        val shouldRegister = isAttached && enabled && blurRadius > 0.dp
        if (shouldRegister && !registered) {
            backdrop.registerConsumer(invalidator)
            registered = true
        } else if (!shouldRegister && registered) {
            backdrop.unregisterConsumer(invalidator)
            registered = false
        }
    }

    override fun ContentDrawScope.draw() {
        val srcCoords = backdrop.sourceCoordinates
        val pillCoords = ownCoordinates
        if (
            enabled &&
            blurRadius > 0.dp &&
            backdrop.hasRecordedContent &&
            srcCoords != null &&
            srcCoords.isAttached &&
            pillCoords != null &&
            pillCoords.isAttached &&
            size.width > 0f &&
            size.height > 0f
        ) {
            val blurPx = blurRadius.toPx()
            if (blurPx > 0.5f) {
                val padPx = ceil(blurPx).toInt().coerceAtLeast(1)
                val layerWidth = size.width.roundToInt() + padPx * 2
                val layerHeight = size.height.roundToInt() + padPx * 2
                if (layerWidth > 0 && layerHeight > 0) {
                    val offsetInSource = srcCoords.localPositionOf(pillCoords, Offset.Zero)
                    if (offsetInSource.x.isFinite() && offsetInSource.y.isFinite()) {
                        if (lastBlurPx != blurPx || cachedBlurEffect == null) {
                            cachedBlurEffect = RenderEffect.createBlurEffect(
                                blurPx,
                                blurPx,
                                Shader.TileMode.CLAMP,
                            ).asComposeRenderEffect()
                            lastBlurPx = blurPx
                        }
                        blurLayer.clip = true
                        blurLayer.renderEffect = cachedBlurEffect
                        blurLayer.record(size = IntSize(layerWidth, layerHeight)) {
                            translate(
                                left = padPx - offsetInSource.x,
                                top = padPx - offsetInSource.y,
                            ) {
                                drawLayer(backdrop.layer)
                            }
                        }
                        val clipOutline = shape.createOutline(size, layoutDirection, this)
                        with(drawContext.canvas) {
                            save()
                            when (clipOutline) {
                                is Outline.Rectangle -> clipRect(clipOutline.rect)
                                is Outline.Rounded -> {
                                    clipPath.rewind()
                                    clipPath.addRoundRect(clipOutline.roundRect)
                                    clipPath(clipPath)
                                }
                                is Outline.Generic -> clipPath(clipOutline.path)
                            }
                            translate(left = -padPx.toFloat(), top = -padPx.toFloat()) {
                                drawLayer(blurLayer)
                            }
                            restore()
                        }
                    }
                }
            }
        }
        drawContent()
    }
}

private data class BackdropBlurElement(
    val backdrop: VayuBackdropSource,
    val blurLayer: GraphicsLayer,
    val shape: Shape,
    val blurRadius: Dp,
    val enabled: Boolean,
) : ModifierNodeElement<BackdropBlurNode>() {
    override fun create(): BackdropBlurNode = BackdropBlurNode(
        backdrop = backdrop,
        blurLayer = blurLayer,
        shape = shape,
        blurRadius = blurRadius,
        enabled = enabled,
    )

    override fun update(node: BackdropBlurNode) {
        node.update(backdrop, blurLayer, shape, blurRadius, enabled)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "vayuBackdropBlur"
        properties["blurRadius"] = blurRadius
        properties["enabled"] = enabled
    }
}

private fun Modifier.vayuBackdropBlur(
    backdrop: VayuBackdropSource?,
    shape: Shape,
    blurRadius: Dp,
    enabled: Boolean,
): Modifier = if (backdrop == null || blurRadius <= 0.dp || !enabled) {
    this
} else {
    composed {
        val blurLayer = rememberGraphicsLayer()
        DisposableEffect(backdrop, blurLayer) {
            onDispose {
                blurLayer.renderEffect = null
            }
        }
        this.then(
            BackdropBlurElement(
                backdrop = backdrop,
                blurLayer = blurLayer,
                shape = shape,
                blurRadius = blurRadius,
                enabled = enabled,
            ),
        )
    }
}

internal fun resolveGlassVeilColor(
    veilToken: Color,
    isLight: Boolean,
    isDynamicPalette: Boolean,
    veilAlphaOverride: Float? = null,
    isAmoledBlack: Boolean = false,
    surfaceRole: SurfaceRole = SurfaceRole.DEFAULT,
    amoledAlphaOverride: Float? = null,
): Color {
    if (isAmoledGlassPillOrBar(isAmoledBlack = isAmoledBlack, isLight = isLight, surfaceRole = surfaceRole)) {
        val alpha = (amoledAlphaOverride ?: VayuGlassSpec.AMOLED_PILL_GLASS_ALPHA).coerceIn(0f, 1f)
        return Color.Black.copy(alpha = alpha)
    }
    val base = if (isLight && isDynamicPalette) {
        Color.White.copy(alpha = VayuGlassSpec.DYNAMIC_LIGHT_VEIL_ALPHA)
    } else {
        veilToken
    }
    return if (veilAlphaOverride != null) {
        base.copy(alpha = veilAlphaOverride.coerceIn(0f, 1f))
    } else {
        base
    }
}

internal fun resolveGlassRimMode(
    isLight: Boolean,
    immersiveDark: Boolean,
): GlassRimMode = when {
    isLight -> GlassRimMode.LIGHT_FLAT_15
    immersiveDark -> GlassRimMode.DARK_FLAT_15
    else -> GlassRimMode.DARK_GRADIENT
}

/**
 * Pure-Kotlin WCAG luminance and contrast helpers for verifying glass text legibility.
 */
internal object VayuGlassContrast {

    fun relativeLuminance(color: Color): Float {
        val r = linearize(color.red.coerceIn(0f, 1f))
        val g = linearize(color.green.coerceIn(0f, 1f))
        val b = linearize(color.blue.coerceIn(0f, 1f))
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }

    private fun linearize(channel: Float): Float =
        if (channel > 0.04045f) {
            ((channel + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()
        } else {
            channel / 12.92f
        }

    fun contrastRatio(foreground: Color, background: Color): Float {
        val effectiveFg = if (foreground.alpha < 1f) {
            foreground.compositeOver(background)
        } else {
            foreground
        }
        val effectiveBg = if (background.alpha < 1f) {
            background.copy(alpha = 1f)
        } else {
            background
        }
        val l1 = relativeLuminance(effectiveFg)
        val l2 = relativeLuminance(effectiveBg)
        val hi = max(l1, l2)
        val lo = min(l1, l2)
        return (hi + 0.05f) / (lo + 0.05f)
    }

    fun compositeGlassSurface(
        backdrop: Color,
        veil: Color,
        sheenSample: Color = VayuGlassSpec.SheenTopLeftColor,
    ): Color {
        val opaqueBackdrop = backdrop.copy(alpha = 1f)
        val afterVeil = veil.compositeOver(opaqueBackdrop)
        return sheenSample.compositeOver(afterVeil)
    }
}

/**
 * Renders the Vayu liquid-glass material (veil, diagonal sheen, 1px rim, and 1px inner top
 * highlight) purely in the Draw phase using [VayuThemeTokens.colors].
 *
 * Static [Outline]s, [Path]s, and [Brush]es are cached in [drawWithCache]; animated color tokens
 * are read only inside `onDrawWithContent`, so track changes animate without recomposition or
 * per-frame allocations.
 */
fun Modifier.glass(
    style: GlassStyle,
    shape: Shape = style.defaultShape,
    immersiveDark: Boolean = style.defaultImmersiveDark,
    veilAlphaOverride: Float? = null,
    veilAlphaProvider: (() -> Float)? = null,
    surfaceRole: SurfaceRole = SurfaceRole.DEFAULT,
    isSelected: Boolean = false,
    borderColorOverride: (() -> Color)? = null,
    backdrop: VayuBackdropSource? = null,
    blurRadius: Dp = 0.dp,
): Modifier = composed {
    val colors = VayuThemeTokens.colors
    val surfaceStyle = LocalSurfaceStyle.current
    val blurEnabled = surfaceStyle == SurfaceStyle.GLASS && backdrop != null && blurRadius > 0.dp
    this
        .vayuBackdropBlur(
            backdrop = backdrop,
            shape = shape,
            blurRadius = blurRadius,
            enabled = blurEnabled,
        )
        .drawWithCache {
            if (size.width <= 0f || size.height <= 0f) {
                return@drawWithCache onDrawWithContent { drawContent() }
            }

            val rimStrokePx = max(1f, 1.dp.toPx())
            val highlightStrokePx = max(1f, 1.dp.toPx())
            val fillOutline = shape.createOutline(size, layoutDirection, this)
            val rimOutline = createInsetOutline(fillOutline, size, rimStrokePx * 0.5f)
            val topHighlightPath = createInnerTopHighlightPath(
                outline = fillOutline,
                size = size,
                insetPx = rimStrokePx + highlightStrokePx * 0.5f,
            )

            val endOffset = Offset(size.width, size.height)
            val sheenBrush = Brush.linearGradient(
                colorStops = VayuGlassSpec.SheenGradientStops,
                start = Offset.Zero,
                end = endOffset,
            )
            val rimGradientBrush = Brush.linearGradient(
                colorStops = VayuGlassSpec.DarkRimGradientStops,
                start = Offset.Zero,
                end = endOffset,
            )
            val rimStroke = Stroke(width = rimStrokePx)
            val highlightStroke = Stroke(width = highlightStrokePx, cap = StrokeCap.Round)

            onDrawWithContent {
                if (surfaceStyle == SurfaceStyle.FLAT) {
                    val flatFill = resolveFlatSurfaceFill(
                        colors = colors,
                        isFloatingOrControl = style == GlassStyle.Floating ||
                            style == GlassStyle.Capsule ||
                            style == GlassStyle.Button,
                        immersiveDark = immersiveDark,
                    )
                    drawOutline(outline = fillOutline, color = flatFill)
                    if (isSelected) {
                        val selectedOverlay = if (colors.selectedFill.alpha < 0.99f) {
                            colors.selectedFill.compositeOver(flatFill)
                        } else {
                            colors.selectedFill
                        }
                        drawOutline(outline = fillOutline, color = selectedOverlay)
                    }
                    drawContent()
                    drawOutline(
                        outline = rimOutline,
                        color = borderColorOverride?.invoke() ?: colors.border,
                        style = rimStroke,
                    )
                } else {
                    val drawLightLayers = shouldDrawGlassLightLayers(
                        isAmoledBlack = colors.isAmoledBlack,
                        isLight = colors.isLight,
                        surfaceRole = surfaceRole,
                    )
                    val dynamicAlpha = veilAlphaProvider?.invoke()
                    val veilColor = resolveGlassVeilColor(
                        veilToken = colors.veil,
                        isLight = colors.isLight,
                        isDynamicPalette = colors.isDynamicPalette,
                        veilAlphaOverride = dynamicAlpha ?: veilAlphaOverride,
                        isAmoledBlack = colors.isAmoledBlack,
                        surfaceRole = surfaceRole,
                        amoledAlphaOverride = dynamicAlpha,
                    )
                    drawOutline(outline = fillOutline, color = veilColor)
                    if (isSelected) {
                        drawOutline(outline = fillOutline, color = colors.selectedFill)
                    }
                    if (drawLightLayers) {
                        drawOutline(outline = fillOutline, brush = sheenBrush)
                    }

                    drawContent()

                    val customBorder = borderColorOverride?.invoke()
                    if (customBorder != null) {
                        drawOutline(
                            outline = rimOutline,
                            color = customBorder,
                            style = rimStroke,
                        )
                    } else {
                        when (resolveGlassRimMode(isLight = colors.isLight, immersiveDark = immersiveDark)) {
                            GlassRimMode.LIGHT_FLAT_15 -> drawOutline(
                                outline = rimOutline,
                                color = VayuGlassSpec.LightRimColor,
                                style = rimStroke,
                            )

                            GlassRimMode.DARK_FLAT_15 -> drawOutline(
                                outline = rimOutline,
                                color = VayuGlassSpec.DarkImmersiveRimColor,
                                style = rimStroke,
                            )

                            GlassRimMode.DARK_GRADIENT -> drawOutline(
                                outline = rimOutline,
                                brush = rimGradientBrush,
                                style = rimStroke,
                            )
                        }
                    }

                    if (drawLightLayers && topHighlightPath != null) {
                        drawPath(
                            path = topHighlightPath,
                            color = VayuGlassSpec.InnerTopHighlightColor,
                            style = highlightStroke,
                        )
                    }
                }
            }
        }
}

/**
 * Draws a 7b Floating glass surface that reveals upward from its bottom edge in the draw phase
 * (without scaling or distorting child text/layout) as [revealProgress] animates from 0f to 1f.
 */
fun Modifier.glassClipReveal(
    cornerRadius: Dp = 28.dp,
    revealProgress: () -> Float,
    immersiveDark: Boolean = true,
    veilAlphaOverride: Float = VayuGlassSpec.SHEET_DIALOG_VEIL_ALPHA,
    surfaceRole: SurfaceRole = SurfaceRole.DEFAULT,
): Modifier = composed {
    val colors = VayuThemeTokens.colors
    val surfaceStyle = LocalSurfaceStyle.current
    drawWithCache {
        if (size.width <= 0f || size.height <= 0f) {
            return@drawWithCache onDrawWithContent { drawContent() }
        }

        val cornerRadiusPx = cornerRadius.toPx()
        val rimStrokePx = max(1f, 1.dp.toPx())
        val halfStroke = rimStrokePx * 0.5f
        val rimStroke = Stroke(width = rimStrokePx)
        val endOffset = Offset(size.width, size.height)
        val sheenBrush = Brush.linearGradient(
            colorStops = VayuGlassSpec.SheenGradientStops,
            start = Offset.Zero,
            end = endOffset,
        )
        val rimGradientBrush = Brush.linearGradient(
            colorStops = VayuGlassSpec.DarkRimGradientStops,
            start = Offset.Zero,
            end = endOffset,
        )
        val clipPath = Path()

        onDrawWithContent {
            val p = revealProgress().coerceIn(0f, 1f)
            if (p <= 0.001f) return@onDrawWithContent

            val visibleHeight = (size.height * p).coerceAtLeast(1f)
            val topY = size.height - visibleHeight
            val effectiveRadius = min(cornerRadiusPx, visibleHeight * 0.5f)
            val fillRoundRect = RoundRect(
                left = 0f,
                top = topY,
                right = size.width,
                bottom = size.height,
                cornerRadius = CornerRadius(effectiveRadius, effectiveRadius),
            )
            clipPath.rewind()
            clipPath.addRoundRect(fillRoundRect)

            if (surfaceStyle == SurfaceStyle.FLAT) {
                val flatFill = resolveFlatSurfaceFill(
                    colors = colors,
                    isFloatingOrControl = true,
                    immersiveDark = immersiveDark,
                )
                drawPath(path = clipPath, color = flatFill)
            } else {
                val drawLightLayers = shouldDrawGlassLightLayers(
                    isAmoledBlack = colors.isAmoledBlack,
                    isLight = colors.isLight,
                    surfaceRole = surfaceRole,
                )
                val veilColor = resolveGlassVeilColor(
                    veilToken = colors.veil,
                    isLight = colors.isLight,
                    isDynamicPalette = colors.isDynamicPalette,
                    veilAlphaOverride = veilAlphaOverride,
                    isAmoledBlack = colors.isAmoledBlack,
                    surfaceRole = surfaceRole,
                )
                drawPath(path = clipPath, color = veilColor)
                if (drawLightLayers) {
                    drawPath(path = clipPath, brush = sheenBrush)
                }
            }

            with(drawContext.canvas) {
                save()
                clipPath(clipPath)
                drawContent()
                restore()
            }

            val rimRadius = (effectiveRadius - halfStroke).coerceAtLeast(0f)
            val rimTopLeft = Offset(halfStroke, topY + halfStroke)
            val rimSize = Size(
                width = (size.width - rimStrokePx).coerceAtLeast(0f),
                height = (visibleHeight - rimStrokePx).coerceAtLeast(0f),
            )
            if (surfaceStyle == SurfaceStyle.FLAT) {
                drawRoundRect(
                    color = colors.border,
                    topLeft = rimTopLeft,
                    size = rimSize,
                    cornerRadius = CornerRadius(rimRadius, rimRadius),
                    style = rimStroke,
                )
            } else {
                when (resolveGlassRimMode(isLight = colors.isLight, immersiveDark = immersiveDark)) {
                    GlassRimMode.LIGHT_FLAT_15 -> drawRoundRect(
                        color = VayuGlassSpec.LightRimColor,
                        topLeft = rimTopLeft,
                        size = rimSize,
                        cornerRadius = CornerRadius(rimRadius, rimRadius),
                        style = rimStroke,
                    )

                    GlassRimMode.DARK_FLAT_15 -> drawRoundRect(
                        color = VayuGlassSpec.DarkImmersiveRimColor,
                        topLeft = rimTopLeft,
                        size = rimSize,
                        cornerRadius = CornerRadius(rimRadius, rimRadius),
                        style = rimStroke,
                    )

                    GlassRimMode.DARK_GRADIENT -> drawRoundRect(
                        brush = rimGradientBrush,
                        topLeft = rimTopLeft,
                        size = rimSize,
                        cornerRadius = CornerRadius(rimRadius, rimRadius),
                        style = rimStroke,
                    )
                }
            }
        }
    }
}

/**
 * Convenience container that clips content to [shape], applies [Modifier.glass], and optionally
 * renders [Modifier.ambientGlow] outside the clipped surface bounds.
 */
@Composable
fun GlassSurface(
    style: GlassStyle,
    modifier: Modifier = Modifier,
    shape: Shape = style.defaultShape,
    immersiveDark: Boolean = style.defaultImmersiveDark,
    veilAlphaOverride: Float? = null,
    veilAlphaProvider: (() -> Float)? = null,
    surfaceRole: SurfaceRole = SurfaceRole.DEFAULT,
    isSelected: Boolean = false,
    borderColorOverride: (() -> Color)? = null,
    backdrop: VayuBackdropSource? = null,
    blurRadius: Dp = 0.dp,
    ambientGlow: Boolean = false,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val surfaceModifier = modifier
        .then(if (ambientGlow) Modifier.ambientGlow() else Modifier)
        .clip(shape)
        .glass(
            style = style,
            shape = shape,
            immersiveDark = immersiveDark,
            veilAlphaOverride = veilAlphaOverride,
            veilAlphaProvider = veilAlphaProvider,
            surfaceRole = surfaceRole,
            isSelected = isSelected,
            borderColorOverride = borderColorOverride,
            backdrop = backdrop,
            blurRadius = blurRadius,
        )

    CompositionLocalProvider(LocalContentColor provides colors.primaryText) {
        Box(
            modifier = surfaceModifier,
            contentAlignment = contentAlignment,
            content = content,
        )
    }
}

/**
 * Soft colored ambient glow behind cards/hero/artwork (UI_SPEC.md Section 17.2:
 * `0 12px 50px -16px` at ~42% opacity).
 *
 * Uses a single analytic [RadialGradient] ellipse with a cached [Matrix] instead of an offscreen
 * `BlurMaskFilter` / `saveLayer` pass, keeping draw cost negligible with zero per-frame
 * allocations. Apply *before* [Modifier.clip] so the glow extends beyond the card bounds.
 */
/**
 * Shared draw-phase surface modifier for cards, rows, pills, search inputs, and controls.
 *
 * In [SurfaceStyle.GLASS] it renders [fillProvider] (default `colors.glassSurface`) and optional
 * border; in [SurfaceStyle.FLAT] it renders an opaque solid surface fill from the active theme's
 * surface container roles (or AMOLED grey) with a hairline outline and zero sheen or glow.
 */
fun Modifier.vayuSurface(
    shape: Shape,
    isSelected: Boolean = false,
    selectedBorder: Boolean = isSelected,
    immersiveDark: Boolean = false,
    isFloatingOrControl: Boolean = false,
    showBorder: Boolean = true,
    fillProvider: (() -> Color)? = null,
): Modifier = composed {
    val colors = VayuThemeTokens.colors
    val surfaceStyle = LocalSurfaceStyle.current
    drawWithCache {
        if (size.width <= 0f || size.height <= 0f) {
            return@drawWithCache onDrawBehind { }
        }
        val strokePx = max(1f, 1.dp.toPx())
        val fillOutline = shape.createOutline(size, layoutDirection, this)
        val borderOutline = createInsetOutline(fillOutline, size, strokePx * 0.5f)
        val stroke = Stroke(width = strokePx)
        onDrawBehind {
            val baseFill = if (surfaceStyle == SurfaceStyle.FLAT) {
                resolveFlatSurfaceFill(
                    colors = colors,
                    isFloatingOrControl = isFloatingOrControl,
                    immersiveDark = immersiveDark,
                )
            } else {
                fillProvider?.invoke() ?: colors.glassSurface
            }
            drawOutline(outline = fillOutline, color = baseFill)
            if (isSelected) {
                val selectedOverlay = if (surfaceStyle == SurfaceStyle.FLAT && colors.selectedFill.alpha < 0.99f) {
                    colors.selectedFill.compositeOver(baseFill)
                } else {
                    colors.selectedFill
                }
                drawOutline(outline = fillOutline, color = selectedOverlay)
            }
            if (showBorder || surfaceStyle == SurfaceStyle.FLAT) {
                val borderColor = if (selectedBorder) colors.accent else colors.border
                drawOutline(outline = borderOutline, color = borderColor, style = stroke)
            }
        }
    }
}

fun Modifier.ambientGlow(
    offsetY: Dp = VayuGlassSpec.GlowOffsetY,
    spread: Dp = VayuGlassSpec.GlowSpread,
    blurExtent: Dp = VayuGlassSpec.GlowBlurExtent,
): Modifier = composed {
    if (LocalSurfaceStyle.current == SurfaceStyle.FLAT) {
        return@composed this
    }
    val colors = VayuThemeTokens.colors
    val holder = remember { CachedAmbientGlowBrushHolder() }

    drawWithCache {
        if (size.width <= 0f || size.height <= 0f) {
            return@drawWithCache onDrawBehind { }
        }
        val offsetYPx = offsetY.toPx()
        val spreadPx = spread.toPx()
        val blurPx = blurExtent.toPx().coerceAtLeast(1f)
        val rxCore = max(1f, size.width * 0.5f + spreadPx)
        val ryCore = max(1f, size.height * 0.5f + spreadPx)
        val rxOuter = rxCore + blurPx
        val ryOuter = ryCore + blurPx
        val centerX = size.width * 0.5f
        val centerY = size.height * 0.5f + offsetYPx
        val topLeft = Offset(centerX - rxOuter, centerY - ryOuter)
        val rectSize = Size(rxOuter * 2f, ryOuter * 2f)
        val coreStop = ((min(rxCore / rxOuter, ryCore / ryOuter)) * 0.65f).coerceIn(0.05f, 0.70f)

        onDrawBehind {
            val glowColor = colors.glow
            if (glowColor.alpha <= 0.001f) return@onDrawBehind
            val brush = holder.getOrCreate(
                color = glowColor,
                centerX = centerX,
                centerY = centerY,
                rxOuter = rxOuter,
                ryOuter = ryOuter,
                coreStop = coreStop,
            )
            drawRect(
                brush = brush,
                topLeft = topLeft,
                size = rectSize,
            )
        }
    }
}

private class FixedGlowShaderBrush(
    private val shader: Shader,
) : ShaderBrush() {
    override fun createShader(size: Size): Shader = shader
}

private class CachedAmbientGlowBrushHolder {
    private var lastArgb: Int = 0
    private var lastCenterX: Float = -1f
    private var lastCenterY: Float = -1f
    private var lastRx: Float = -1f
    private var lastRy: Float = -1f
    private var lastCoreStop: Float = -1f
    private var cachedBrush: ShaderBrush? = null

    fun getOrCreate(
        color: Color,
        centerX: Float,
        centerY: Float,
        rxOuter: Float,
        ryOuter: Float,
        coreStop: Float,
    ): ShaderBrush {
        val argb = color.toArgb()
        val existing = cachedBrush
        if (
            existing != null &&
            lastArgb == argb &&
            lastCenterX == centerX &&
            lastCenterY == centerY &&
            lastRx == rxOuter &&
            lastRy == ryOuter &&
            lastCoreStop == coreStop
        ) {
            return existing
        }

        val midArgb = color.copy(alpha = color.alpha * 0.62f).toArgb()
        val outerFadeArgb = color.copy(alpha = color.alpha * 0.16f).toArgb()
        val transparentArgb = color.copy(alpha = 0f).toArgb()
        val midStop = (coreStop + (1f - coreStop) * 0.45f).coerceIn(coreStop + 0.01f, 0.90f)
        val outerStop = (coreStop + (1f - coreStop) * 0.78f).coerceIn(midStop + 0.01f, 0.98f)

        val shader = RadialGradient(
            0f,
            0f,
            1f,
            intArrayOf(argb, midArgb, outerFadeArgb, transparentArgb),
            floatArrayOf(0f, midStop, outerStop, 1f),
            Shader.TileMode.CLAMP,
        )
        val matrix = Matrix().apply {
            setScale(rxOuter, ryOuter)
            postTranslate(centerX, centerY)
        }
        shader.setLocalMatrix(matrix)

        return FixedGlowShaderBrush(shader).also {
            cachedBrush = it
            lastArgb = argb
            lastCenterX = centerX
            lastCenterY = centerY
            lastRx = rxOuter
            lastRy = ryOuter
            lastCoreStop = coreStop
        }
    }
}

private fun createInsetOutline(
    outline: Outline,
    size: Size,
    insetPx: Float,
): Outline {
    if (insetPx <= 0f || size.width <= insetPx * 2f || size.height <= insetPx * 2f) {
        return outline
    }
    return when (outline) {
        is Outline.Rectangle -> Outline.Rectangle(
            Rect(
                left = outline.rect.left + insetPx,
                top = outline.rect.top + insetPx,
                right = outline.rect.right - insetPx,
                bottom = outline.rect.bottom - insetPx,
            ),
        )

        is Outline.Rounded -> {
            val rr = outline.roundRect
            val insetWidth = (rr.right - rr.left) - insetPx * 2f
            val insetHeight = (rr.bottom - rr.top) - insetPx * 2f
            val maxR = min(insetWidth, insetHeight) * 0.5f
            Outline.Rounded(
                RoundRect(
                    left = rr.left + insetPx,
                    top = rr.top + insetPx,
                    right = rr.right - insetPx,
                    bottom = rr.bottom - insetPx,
                    topLeftCornerRadius = androidx.compose.ui.geometry.CornerRadius(
                        x = (rr.topLeftCornerRadius.x - insetPx).coerceIn(0f, maxR),
                        y = (rr.topLeftCornerRadius.y - insetPx).coerceIn(0f, maxR),
                    ),
                    topRightCornerRadius = androidx.compose.ui.geometry.CornerRadius(
                        x = (rr.topRightCornerRadius.x - insetPx).coerceIn(0f, maxR),
                        y = (rr.topRightCornerRadius.y - insetPx).coerceIn(0f, maxR),
                    ),
                    bottomRightCornerRadius = androidx.compose.ui.geometry.CornerRadius(
                        x = (rr.bottomRightCornerRadius.x - insetPx).coerceIn(0f, maxR),
                        y = (rr.bottomRightCornerRadius.y - insetPx).coerceIn(0f, maxR),
                    ),
                    bottomLeftCornerRadius = androidx.compose.ui.geometry.CornerRadius(
                        x = (rr.bottomLeftCornerRadius.x - insetPx).coerceIn(0f, maxR),
                        y = (rr.bottomLeftCornerRadius.y - insetPx).coerceIn(0f, maxR),
                    ),
                ),
            )
        }

        is Outline.Generic -> outline
    }
}

private fun createInnerTopHighlightPath(
    outline: Outline,
    size: Size,
    insetPx: Float,
): Path? {
    if (size.width <= insetPx * 2f || size.height <= insetPx * 2f) return null
    return when (outline) {
        is Outline.Rectangle -> Path().apply {
            val y = outline.rect.top + insetPx
            moveTo(outline.rect.left + insetPx, y)
            lineTo(outline.rect.right - insetPx, y)
        }

        is Outline.Rounded -> {
            val rr = outline.roundRect
            val left = rr.left + insetPx
            val top = rr.top + insetPx
            val right = rr.right - insetPx
            val bottom = rr.bottom - insetPx
            val maxRx = (right - left) * 0.5f
            val maxRy = (bottom - top) * 0.5f
            val tlX = (rr.topLeftCornerRadius.x - insetPx).coerceIn(0f, maxRx)
            val tlY = (rr.topLeftCornerRadius.y - insetPx).coerceIn(0f, maxRy)
            val trX = (rr.topRightCornerRadius.x - insetPx).coerceIn(0f, maxRx)
            val trY = (rr.topRightCornerRadius.y - insetPx).coerceIn(0f, maxRy)

            Path().apply {
                if (tlX > 0.5f && tlY > 0.5f) {
                    moveTo(left, top + tlY)
                    arcTo(
                        rect = Rect(left, top, left + tlX * 2f, top + tlY * 2f),
                        startAngleDegrees = 180f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                } else {
                    moveTo(left, top)
                }

                lineTo(right - trX, top)

                if (trX > 0.5f && trY > 0.5f) {
                    arcTo(
                        rect = Rect(right - trX * 2f, top, right, top + trY * 2f),
                        startAngleDegrees = 270f,
                        sweepAngleDegrees = 90f,
                        forceMoveTo = false,
                    )
                }
            }
        }

        is Outline.Generic -> Path().apply {
            moveTo(insetPx, insetPx)
            lineTo(size.width - insetPx, insetPx)
        }
    }
}
