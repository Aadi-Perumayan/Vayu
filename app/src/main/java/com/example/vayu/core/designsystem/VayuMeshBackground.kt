package com.example.vayu.core.designsystem

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.palette.CoverPalette

internal data class MeshSpotSpec(
    val centerXFraction: Float,
    val centerYFraction: Float,
    val radiusFraction: Float,
)

internal enum class MeshRenderMode {
    BEDSIDE_OLED,
    SOLID_DEFAULT,
    DYNAMIC_MESH,
    CROSS_FADE,
}

internal object VayuMeshSpec {
    val TL_SPOT = MeshSpotSpec(centerXFraction = 0.08f, centerYFraction = 0.08f, radiusFraction = 0.68f)
    val TR_SPOT = MeshSpotSpec(centerXFraction = 0.92f, centerYFraction = 0.10f, radiusFraction = 0.70f)
    val BL_SPOT = MeshSpotSpec(centerXFraction = 0.03f, centerYFraction = 0.92f, radiusFraction = 0.72f)
    val BR_SPOT = MeshSpotSpec(centerXFraction = 0.96f, centerYFraction = 0.95f, radiusFraction = 0.72f)

    const val GRAIN_SIZE_PX: Int = 128
    const val GRAIN_ALPHA: Float = 0.03f
    const val SCRIM_ALPHA: Float = CoverPalette.SCRIM_OPACITY

    val DARK_SCRIM_COLOR: Color = Color(CoverPalette.DARK_SCRIM_COLOR)
    val LIGHT_SCRIM_COLOR: Color = Color(CoverPalette.LIGHT_SCRIM_COLOR)
}

internal fun computeMeshBaseFill(meshTopRight: Color, meshBottomLeft: Color): Color =
    lerp(meshTopRight, meshBottomLeft, 0.5f)

internal fun resolveMeshScrimColor(
    isLight: Boolean,
    isAmoledBlack: Boolean = false,
): Color = when {
    isLight -> VayuMeshSpec.LIGHT_SCRIM_COLOR.copy(alpha = VayuMeshSpec.SCRIM_ALPHA)
    isAmoledBlack -> Color.Black.copy(alpha = VayuMeshSpec.SCRIM_ALPHA)
    else -> VayuMeshSpec.DARK_SCRIM_COLOR.copy(alpha = VayuMeshSpec.SCRIM_ALPHA)
}

internal fun shouldRenderDynamicMesh(
    isDynamicMeshActive: Boolean,
    surfaceStyle: SurfaceStyle,
): Boolean = isDynamicMeshActive && surfaceStyle != SurfaceStyle.FLAT

internal fun resolveMeshRenderMode(
    isBedsideVisible: Boolean,
    meshWeight: Float,
): MeshRenderMode = when {
    isBedsideVisible -> MeshRenderMode.BEDSIDE_OLED
    meshWeight <= 0.001f -> MeshRenderMode.SOLID_DEFAULT
    meshWeight >= 0.999f -> MeshRenderMode.DYNAMIC_MESH
    else -> MeshRenderMode.CROSS_FADE
}

internal fun generateGrainNoisePixels(
    width: Int = VayuMeshSpec.GRAIN_SIZE_PX,
    height: Int = VayuMeshSpec.GRAIN_SIZE_PX,
    seed: Int = 0x56415955,
): IntArray {
    val pixels = IntArray(width * height)
    var state = if (seed == 0) 0x56415955 else seed
    for (i in pixels.indices) {
        state = state xor (state shl 13)
        state = state xor (state ushr 17)
        state = state xor (state shl 5)
        val luma = state and 0xFF
        pixels[i] = (0xFF shl 24) or (luma shl 16) or (luma shl 8) or luma
    }
    return pixels
}

private class FixedShaderBrush(
    private val shader: Shader,
) : ShaderBrush() {
    override fun createShader(size: Size): Shader = shader
}

private object MeshGrainShaderCache {
    val brush: ShaderBrush by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        val size = VayuMeshSpec.GRAIN_SIZE_PX
        val pixels = generateGrainNoisePixels(width = size, height = size)
        val bitmap = Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
        bitmap.prepareToDraw()
        val shader = BitmapShader(bitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        FixedShaderBrush(shader)
    }
}

private class CachedCornerBrushHolder(
    private val spot: MeshSpotSpec,
) {
    private var lastWidth: Float = -1f
    private var lastHeight: Float = -1f
    private var lastColorArgb: Int = 0
    private var cachedBrush: ShaderBrush? = null

    fun getOrCreate(color: Color, width: Float, height: Float): ShaderBrush {
        val argb = color.toArgb()
        val existing = cachedBrush
        if (existing != null && lastWidth == width && lastHeight == height && lastColorArgb == argb) {
            return existing
        }
        val c1 = color.copy(alpha = color.alpha * 0.72f).toArgb()
        val c2 = color.copy(alpha = color.alpha * 0.36f).toArgb()
        val c3 = color.copy(alpha = color.alpha * 0.10f).toArgb()
        val endArgb = color.copy(alpha = 0f).toArgb()
        val shader = RadialGradient(
            0f,
            0f,
            1f,
            intArrayOf(argb, c1, c2, c3, endArgb),
            floatArrayOf(0f, 0.30f, 0.60f, 0.85f, 1f),
            Shader.TileMode.CLAMP,
        )
        val matrix = Matrix().apply {
            setScale(spot.radiusFraction * width, spot.radiusFraction * height)
            postTranslate(spot.centerXFraction * width, spot.centerYFraction * height)
        }
        shader.setLocalMatrix(matrix)
        return FixedShaderBrush(shader).also {
            cachedBrush = it
            lastWidth = width
            lastHeight = height
            lastColorArgb = argb
        }
    }
}

private class MeshTransitionTracker(
    var lastDarkAppearance: Boolean,
    var lastDynamicArtworkEnabled: Boolean,
)

/**
 * Single root atmospheric background layer rendered behind all app screens.
 *
 * Reads animated [VayuColors] and cross-fade progress strictly in the draw phase inside an
 * isolated [graphicsLayer] so scrolling and playback position ticks do not trigger mesh redraws.
 */
@Composable
fun VayuMeshBackground(
    isDynamicMeshActive: Boolean,
    isDarkAppearance: Boolean,
    dynamicArtworkEnabled: Boolean,
    isBedsideVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val motion = VayuThemeTokens.motion
    val surfaceStyle = LocalSurfaceStyle.current
    val isAmoledActive = LocalIsAmoledActive.current || (colors.isAmoledBlack && !colors.isLight)
    val effectiveDynamicMeshActive = shouldRenderDynamicMesh(
        isDynamicMeshActive = isDynamicMeshActive,
        surfaceStyle = surfaceStyle,
    )
    val meshWeight = remember { Animatable(if (effectiveDynamicMeshActive) 1f else 0f) }
    val transitionTracker = remember {
        MeshTransitionTracker(
            lastDarkAppearance = isDarkAppearance,
            lastDynamicArtworkEnabled = dynamicArtworkEnabled,
        )
    }

    LaunchedEffect(effectiveDynamicMeshActive, isDarkAppearance, dynamicArtworkEnabled, motion.reducedMotion) {
        val target = if (effectiveDynamicMeshActive) 1f else 0f
        val modeChanged = transitionTracker.lastDarkAppearance != isDarkAppearance ||
            transitionTracker.lastDynamicArtworkEnabled != dynamicArtworkEnabled
        transitionTracker.lastDarkAppearance = isDarkAppearance
        transitionTracker.lastDynamicArtworkEnabled = dynamicArtworkEnabled

        if (meshWeight.value == target) return@LaunchedEffect
        if (motion.reducedMotion) {
            meshWeight.snapTo(target)
            return@LaunchedEffect
        }
        val durationMs = if (modeChanged) {
            VayuMotion.MODE_TRANSITION_DURATION_MS
        } else {
            VayuMotion.PALETTE_TRANSITION_DURATION_MS
        }
        meshWeight.animateTo(
            targetValue = target,
            animationSpec = tween(durationMillis = durationMs, easing = EaseOut),
        )
    }

    val bedsideState = rememberUpdatedState(isBedsideVisible)
    val tlHolder = remember { CachedCornerBrushHolder(VayuMeshSpec.TL_SPOT) }
    val trHolder = remember { CachedCornerBrushHolder(VayuMeshSpec.TR_SPOT) }
    val blHolder = remember { CachedCornerBrushHolder(VayuMeshSpec.BL_SPOT) }
    val brHolder = remember { CachedCornerBrushHolder(VayuMeshSpec.BR_SPOT) }
    val layerPaint = remember { Paint() }
    val grainBrush = remember { MeshGrainShaderCache.brush }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer()
            .drawWithCache {
                if (size.width <= 0f || size.height <= 0f || bedsideState.value) {
                    return@drawWithCache onDrawBehind {
                        if (bedsideState.value) {
                            drawRect(Color.Black)
                        }
                    }
                }

                val baseMix = if (isAmoledActive) {
                    Color.Black
                } else {
                    computeMeshBaseFill(colors.meshTopRight, colors.meshBottomLeft)
                }
                val tlBrush = tlHolder.getOrCreate(colors.meshTopLeft, size.width, size.height)
                val trBrush = trHolder.getOrCreate(colors.meshTopRight, size.width, size.height)
                val blBrush = blHolder.getOrCreate(colors.meshBottomLeft, size.width, size.height)
                val brBrush = brHolder.getOrCreate(colors.meshBottomRight, size.width, size.height)
                val scrimColor = resolveMeshScrimColor(
                    isLight = colors.isLight,
                    isAmoledBlack = isAmoledActive,
                )

                onDrawBehind {
                    val mix = meshWeight.value.coerceIn(0f, 1f)
                    when (resolveMeshRenderMode(bedsideState.value, mix)) {
                        MeshRenderMode.BEDSIDE_OLED -> drawRect(Color.Black)
                        MeshRenderMode.SOLID_DEFAULT -> drawRect(colors.background)
                        MeshRenderMode.DYNAMIC_MESH -> drawMeshStack(
                            baseMix = baseMix,
                            tlBrush = tlBrush,
                            trBrush = trBrush,
                            blBrush = blBrush,
                            brBrush = brBrush,
                            scrimColor = scrimColor,
                            grainBrush = grainBrush,
                        )
                        MeshRenderMode.CROSS_FADE -> {
                            drawRect(colors.background)
                            layerPaint.alpha = mix
                            val bounds = Rect(Offset.Zero, size)
                            drawContext.canvas.saveLayer(bounds, layerPaint)
                            try {
                                drawMeshStack(
                                    baseMix = baseMix,
                                    tlBrush = tlBrush,
                                    trBrush = trBrush,
                                    blBrush = blBrush,
                                    brBrush = brBrush,
                                    scrimColor = scrimColor,
                                    grainBrush = grainBrush,
                                )
                            } finally {
                                drawContext.canvas.restore()
                            }
                        }
                    }
                }
            },
    )
}

private fun DrawScope.drawMeshStack(
    baseMix: Color,
    tlBrush: Brush,
    trBrush: Brush,
    blBrush: Brush,
    brBrush: Brush,
    scrimColor: Color,
    grainBrush: Brush,
) {
    drawRect(baseMix)
    drawRect(tlBrush)
    drawRect(trBrush)
    drawRect(blBrush)
    drawRect(brBrush)
    drawRect(scrimColor)
    drawRect(brush = grainBrush, alpha = VayuMeshSpec.GRAIN_ALPHA)
}
