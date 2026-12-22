package com.example.vayu.ui.player

import android.graphics.Bitmap
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Environment
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverColorSample
import com.example.vayu.core.palette.CoverCorner
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverZonePosition
import com.example.vayu.core.palette.Oklab
import com.example.vayu.core.palette.OklabMath
import com.example.vayu.core.palette.PaletteColorMath
import com.example.vayu.playback.TrackArtworkKeyer
import com.example.vayu.playback.TrackArtworkRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

internal const val BLUR_SOURCE_MAX_DIM_PX = 144
internal const val BLUR_RADIUS_PX = 5
internal const val BLUR_BOX_PASSES = 2
internal const val BLURRED_COVER_CACHE_MAX_ENTRIES = 6
internal const val BLUR_CROSSFADE_DURATION_MS = 180
internal const val COVER_FILL_BASE_SCRIM_ALPHA = 0.20f
internal const val MESH_BASE_SCRIM_ALPHA = 0.14f
internal const val MIN_BACKGROUND_CONTRAST_RATIO = 4.6f
internal val NOW_PLAYING_FALLBACK_BG = Color(0xFF0A0A0C)
private val SCRIM_COLOR = Color(0xFF0A0A0C)

internal class BlurredCoverLruCache<V>(
    val maxEntries: Int = BLURRED_COVER_CACHE_MAX_ENTRIES,
) {
    init {
        require(maxEntries > 0) { "maxEntries must be positive, got $maxEntries" }
    }

    private val lock = Any()
    private val map = object : LinkedHashMap<String, V>(
        maxEntries,
        0.75f,
        true,
    ) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, V>?,
        ): Boolean = size > maxEntries
    }

    fun get(key: String): V? = synchronized(lock) { map[key] }

    fun put(key: String, value: V) {
        synchronized(lock) {
            map[key] = value
        }
    }

    fun containsKey(key: String): Boolean = synchronized(lock) { map.containsKey(key) }

    fun size(): Int = synchronized(lock) { map.size }

    fun clear() {
        synchronized(lock) {
            map.clear()
        }
    }
}

internal data class BlurredCoverEntry(
    val bitmap: Bitmap,
    val p90Luminance: Float,
)

internal object BlurredCoverBitmapCache {
    private val cache = BlurredCoverLruCache<BlurredCoverEntry>(BLURRED_COVER_CACHE_MAX_ENTRIES)

    fun get(key: String): BlurredCoverEntry? = cache.get(key)

    fun put(key: String, entry: BlurredCoverEntry) {
        cache.put(key, entry)
    }

    fun clear() {
        cache.clear()
    }
}

internal enum class BlurredCoverStrength(
    val maxDimPx: Int,
    val radiusPx: Int,
    val passes: Int,
) {
    BACKDROP(
        maxDimPx = BLUR_SOURCE_MAX_DIM_PX,
        radiusPx = BLUR_RADIUS_PX,
        passes = BLUR_BOX_PASSES,
    ),
    MEDIUM(
        maxDimPx = 192,
        radiusPx = 4,
        passes = 2,
    ),
}

internal fun buildBlurredCoverCacheKey(
    track: Track,
    allFilesGranted: Boolean = false,
    strength: BlurredCoverStrength = BlurredCoverStrength.BACKDROP,
): String {
    val base = TrackArtworkKeyer.buildKey(
        mediaStoreId = track.mediaStoreId,
        dateModifiedSec = track.dateModifiedSec,
        albumArtUri = track.albumArtUri,
        maxDimensionPx = strength.maxDimPx,
        allFilesGranted = allFilesGranted,
    )
    return if (strength == BlurredCoverStrength.BACKDROP) base else "$base|${strength.name}"
}

/**
 * Pure-Kotlin multi-pass sliding-window box blur on ARGB pixels with edge clamping.
 * Operates in-place on [pixels] in O(passes * width * height) time with zero dependencies.
 */
internal fun blurArgbPixels(
    pixels: IntArray,
    width: Int,
    height: Int,
    radius: Int = BLUR_RADIUS_PX,
    passes: Int = BLUR_BOX_PASSES,
) {
    if (width <= 0 || height <= 0 || radius <= 0 || passes <= 0) return
    if (pixels.size < width * height) return

    val temp = IntArray(width * height)
    val windowSize = radius * 2 + 1

    repeat(passes) {
        for (y in 0 until height) {
            val rowOffset = y * width
            var sumR = 0
            var sumG = 0
            var sumB = 0

            for (dx in -radius..radius) {
                val sampleX = dx.coerceIn(0, width - 1)
                val argb = pixels[rowOffset + sampleX]
                sumR += (argb ushr 16) and 0xFF
                sumG += (argb ushr 8) and 0xFF
                sumB += argb and 0xFF
            }

            for (x in 0 until width) {
                val r = (sumR / windowSize).coerceIn(0, 255)
                val g = (sumG / windowSize).coerceIn(0, 255)
                val b = (sumB / windowSize).coerceIn(0, 255)
                temp[rowOffset + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

                val outX = (x - radius).coerceIn(0, width - 1)
                val inX = (x + radius + 1).coerceIn(0, width - 1)
                val outArgb = pixels[rowOffset + outX]
                val inArgb = pixels[rowOffset + inX]

                sumR += ((inArgb ushr 16) and 0xFF) - ((outArgb ushr 16) and 0xFF)
                sumG += ((inArgb ushr 8) and 0xFF) - ((outArgb ushr 8) and 0xFF)
                sumB += (inArgb and 0xFF) - (outArgb and 0xFF)
            }
        }

        for (x in 0 until width) {
            var sumR = 0
            var sumG = 0
            var sumB = 0

            for (dy in -radius..radius) {
                val sampleY = dy.coerceIn(0, height - 1)
                val argb = temp[sampleY * width + x]
                sumR += (argb ushr 16) and 0xFF
                sumG += (argb ushr 8) and 0xFF
                sumB += argb and 0xFF
            }

            for (y in 0 until height) {
                val r = (sumR / windowSize).coerceIn(0, 255)
                val g = (sumG / windowSize).coerceIn(0, 255)
                val b = (sumB / windowSize).coerceIn(0, 255)
                pixels[y * width + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

                val outY = (y - radius).coerceIn(0, height - 1)
                val inY = (y + radius + 1).coerceIn(0, height - 1)
                val outArgb = temp[outY * width + x]
                val inArgb = temp[inY * width + x]

                sumR += ((inArgb ushr 16) and 0xFF) - ((outArgb ushr 16) and 0xFF)
                sumG += ((inArgb ushr 8) and 0xFF) - ((outArgb ushr 8) and 0xFF)
                sumB += (inArgb and 0xFF) - (outArgb and 0xFF)
            }
        }
    }
}

internal fun computeP90Luminance(pixels: IntArray): Float {
    if (pixels.isEmpty()) return 0f
    val luminances = FloatArray(pixels.size)
    for (i in pixels.indices) {
        luminances[i] = PaletteColorMath.relativeLuminance(pixels[i])
    }
    luminances.sort()
    val idx = ((luminances.size - 1) * 0.90f).roundToInt().coerceIn(0, luminances.lastIndex)
    return luminances[idx]
}

/**
 * Computes the minimum dark scrim alpha in [[baseScrimAlpha], [maxScrimAlpha]] over a
 * background of relative luminance [backgroundLuminance] so white text reaches at least
 * [minContrastRatio] (default >= 4.5:1 with a small safety margin).
 */
internal fun computeRequiredDarkScrimAlpha(
    backgroundLuminance: Float,
    scrimColorArgb: Int = CoverPalette.DARK_SCRIM_COLOR,
    textColorArgb: Int = CoverPalette.COLOR_WHITE,
    minContrastRatio: Float = MIN_BACKGROUND_CONTRAST_RATIO,
    baseScrimAlpha: Float = COVER_FILL_BASE_SCRIM_ALPHA,
    maxScrimAlpha: Float = 0.85f,
): Float {
    val bgByte = (srgbFromLinear(backgroundLuminance.coerceIn(0f, 1f)) * 255f)
        .roundToInt()
        .coerceIn(0, 255)
    val bgArgb = (0xFF shl 24) or (bgByte shl 16) or (bgByte shl 8) or bgByte

    var alpha = baseScrimAlpha.coerceIn(0f, maxScrimAlpha)
    while (alpha < maxScrimAlpha) {
        val composited = PaletteColorMath.blendRgb(bgArgb, scrimColorArgb, alpha)
        if (PaletteColorMath.contrastRatio(textColorArgb, composited) >= minContrastRatio) {
            return alpha
        }
        alpha += 0.02f
    }
    return maxScrimAlpha
}

private fun srgbFromLinear(linear: Float): Float =
    if (linear <= 0.0031308f) {
        linear * 12.92f
    } else {
        (1.055f * Math.pow(linear.toDouble(), 1.0 / 2.4).toFloat() - 0.055f).coerceIn(0f, 1f)
    }

internal fun blurCoverBitmapWithLuminance(
    source: Bitmap,
    maxLongEdgePx: Int = BLUR_SOURCE_MAX_DIM_PX,
    radius: Int = BLUR_RADIUS_PX,
    passes: Int = BLUR_BOX_PASSES,
): BlurredCoverEntry {
    val srcW = source.width.coerceAtLeast(1)
    val srcH = source.height.coerceAtLeast(1)
    val largest = max(srcW, srcH)
    val scaled = if (largest > maxLongEdgePx) {
        val ratio = maxLongEdgePx.toFloat() / largest.toFloat()
        val dstW = (srcW * ratio).roundToInt().coerceAtLeast(1)
        val dstH = (srcH * ratio).roundToInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(source, dstW, dstH, true)
    } else if (source.config != Bitmap.Config.ARGB_8888) {
        source.copy(Bitmap.Config.ARGB_8888, false)
    } else {
        source
    }

    val w = scaled.width
    val h = scaled.height
    val pixels = IntArray(w * h)
    scaled.getPixels(pixels, 0, w, 0, 0, w, h)
    if (scaled !== source) {
        scaled.recycle()
    }

    blurArgbPixels(pixels = pixels, width = w, height = h, radius = radius, passes = passes)
    val p90Luminance = computeP90Luminance(pixels)
    val bitmap = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).apply {
        prepareToDraw()
    }
    return BlurredCoverEntry(bitmap = bitmap, p90Luminance = p90Luminance)
}

internal fun blurCoverBitmap(
    source: Bitmap,
    maxLongEdgePx: Int = BLUR_SOURCE_MAX_DIM_PX,
    radius: Int = BLUR_RADIUS_PX,
): Bitmap = blurCoverBitmapWithLuminance(
    source = source,
    maxLongEdgePx = maxLongEdgePx,
    radius = radius,
).bitmap

@Immutable
internal data class GlowSpot(
    val colorArgb: Int,
    val centerXFraction: Float,
    val centerYFraction: Float,
    val radiusFraction: Float,
    val centerAlpha: Float,
    val midAlpha: Float,
)

@Immutable
internal data class NowPlayingMeshGlowSpec(
    val baseFillArgb: Int,
    val spots: List<GlowSpot>,
    val scrimAlpha: Float,
    val isNeutralHaze: Boolean,
)

/**
 * Adapts a vivid sampled zone colour for a soft, luminous, lighter dark-mode glow without
 * muddying or shifting hue.
 */
internal fun adaptMeshGlowColor(argb: Int): Int {
    val hsl = PaletteColorMath.rgbToHsl(
        ((argb ushr 16) and 0xFF) / 255f,
        ((argb ushr 8) and 0xFF) / 255f,
        (argb and 0xFF) / 255f,
    )
    if (hsl.s < 0.08f) return argb
    val luminousL = hsl.l.coerceIn(0.36f, 0.56f)
    val richS = hsl.s.coerceIn(0.45f, 0.92f)
    return PaletteColorMath.hslToArgb(hsl.h, richS, luminousL)
}

internal fun buildNowPlayingMeshGlowSpec(
    colorSample: CoverColorSample?,
    dynamicArtworkEnabled: Boolean,
): NowPlayingMeshGlowSpec {
    if (!dynamicArtworkEnabled) {
        val base = 0xFF221A15.toInt()
        val spots = listOf(
            GlowSpot(0xFF6B4B39.toInt(), 0.16f, 0.18f, 0.85f, 0.78f, 0.36f),
            GlowSpot(0xFF4D3529.toInt(), 0.84f, 0.35f, 0.85f, 0.72f, 0.32f),
            GlowSpot(0xFF5A3F30.toInt(), 0.35f, 0.85f, 0.88f, 0.74f, 0.34f),
        )
        return NowPlayingMeshGlowSpec(
            baseFillArgb = base,
            spots = spots,
            scrimAlpha = 0.18f,
            isNeutralHaze = false,
        )
    }

    if (colorSample == null || colorSample.isNeutral) {
        val corner = colorSample?.brightestCorner ?: CoverCorner.TOP_LEFT
        val base = 0xFF282828.toInt()
        val adjacentHorizontal = when (corner) {
            CoverCorner.TOP_LEFT -> CoverCorner.TOP_RIGHT
            CoverCorner.TOP_RIGHT -> CoverCorner.TOP_LEFT
            CoverCorner.BOTTOM_LEFT -> CoverCorner.BOTTOM_RIGHT
            CoverCorner.BOTTOM_RIGHT -> CoverCorner.BOTTOM_LEFT
        }
        val adjacentVertical = when (corner) {
            CoverCorner.TOP_LEFT -> CoverCorner.BOTTOM_LEFT
            CoverCorner.TOP_RIGHT -> CoverCorner.BOTTOM_RIGHT
            CoverCorner.BOTTOM_LEFT -> CoverCorner.TOP_LEFT
            CoverCorner.BOTTOM_RIGHT -> CoverCorner.TOP_RIGHT
        }
        val spots = listOf(
            GlowSpot(
                colorArgb = 0xFFFAFAFA.toInt(),
                centerXFraction = corner.xFraction,
                centerYFraction = corner.yFraction,
                radiusFraction = 0.98f,
                centerAlpha = 0.42f,
                midAlpha = 0.20f,
            ),
            GlowSpot(
                colorArgb = 0xFFE2E2E2.toInt(),
                centerXFraction = adjacentHorizontal.xFraction,
                centerYFraction = adjacentHorizontal.yFraction,
                radiusFraction = 0.82f,
                centerAlpha = 0.20f,
                midAlpha = 0.08f,
            ),
            GlowSpot(
                colorArgb = 0xFFD4D4D4.toInt(),
                centerXFraction = adjacentVertical.xFraction,
                centerYFraction = adjacentVertical.yFraction,
                radiusFraction = 0.82f,
                centerAlpha = 0.16f,
                midAlpha = 0.06f,
            ),
        )
        val peakComposited = PaletteColorMath.blendRgb(base, spots[0].colorArgb, spots[0].centerAlpha)
        val scrimAlpha = computeRequiredDarkScrimAlpha(
            backgroundLuminance = PaletteColorMath.relativeLuminance(peakComposited),
            baseScrimAlpha = MESH_BASE_SCRIM_ALPHA,
        )
        return NowPlayingMeshGlowSpec(
            baseFillArgb = base,
            spots = spots,
            scrimAlpha = scrimAlpha,
            isNeutralHaze = true,
        )
    }

    val adaptedZones = colorSample.zoneColors.map { zone ->
        zone.position to adaptMeshGlowColor(zone.argb)
    }
    var sumL = 0f
    var sumA = 0f
    var sumB = 0f
    for ((_, argb) in adaptedZones) {
        val lab = OklabMath.argbToOklab(argb)
        sumL += lab.l
        sumA += lab.a
        sumB += lab.b
    }
    val count = adaptedZones.size.coerceAtLeast(1)
    val baseFillArgb = OklabMath.oklabToArgb(
        Oklab(
            l = (sumL / count * 0.72f).coerceIn(0.20f, 0.38f),
            a = (sumA / count) * 0.85f,
            b = (sumB / count) * 0.85f,
        ),
    )

    val spots = adaptedZones.map { (pos, glowArgb) ->
        GlowSpot(
            colorArgb = glowArgb,
            centerXFraction = pos.xFraction,
            centerYFraction = pos.yFraction,
            radiusFraction = 1.05f,
            centerAlpha = 0.68f,
            midAlpha = 0.34f,
        )
    }

    var peakLuminance = PaletteColorMath.relativeLuminance(baseFillArgb)
    for (spot in spots) {
        val composited = PaletteColorMath.blendRgb(baseFillArgb, spot.colorArgb, spot.centerAlpha)
        peakLuminance = max(peakLuminance, PaletteColorMath.relativeLuminance(composited))
    }
    val scrimAlpha = computeRequiredDarkScrimAlpha(
        backgroundLuminance = peakLuminance,
        baseScrimAlpha = MESH_BASE_SCRIM_ALPHA,
    )

    return NowPlayingMeshGlowSpec(
        baseFillArgb = baseFillArgb,
        spots = spots,
        scrimAlpha = scrimAlpha,
        isNeutralHaze = false,
    )
}

internal data class BlurredBackdropState(
    val coverKey: String?,
    val entry: BlurredCoverEntry?,
)

private class FixedRadialShaderBrush(
    private val shader: Shader,
) : ShaderBrush() {
    override fun createShader(size: Size): Shader = shader
}

/**
 * Single shared background layer used by both Now Playing and Lyrics screens.
 * Supports [NowPlayingBackground.COVER_FILL], [NowPlayingBackground.GRADIENT_MESH],
 * and [NowPlayingBackground.PLAIN_BLACK] with 420ms track crossfades and zero live blur.
 */
@Composable
internal fun NowPlayingBackgroundLayer(
    track: Track?,
    nowPlayingBackground: NowPlayingBackground,
    dynamicArtworkEnabled: Boolean,
    colorSample: CoverColorSample?,
    modifier: Modifier = Modifier,
) {
    when (nowPlayingBackground) {
        NowPlayingBackground.PLAIN_BLACK -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .drawWithCache {
                        onDrawBehind { drawRect(Color.Black) }
                    },
            )
        }
        NowPlayingBackground.COVER_FILL -> {
            BlurredCoverBackdrop(
                track = track,
                colorSample = colorSample,
                dynamicArtworkEnabled = dynamicArtworkEnabled,
                modifier = modifier,
            )
        }
        NowPlayingBackground.GRADIENT_MESH -> {
            LuminousZoneMeshBackdrop(
                trackId = track?.mediaStoreId,
                colorSample = colorSample,
                dynamicArtworkEnabled = dynamicArtworkEnabled,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun LuminousZoneMeshBackdrop(
    trackId: Long?,
    colorSample: CoverColorSample?,
    dynamicArtworkEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion
    val isAmoledBlack = VayuThemeTokens.colors.let { it.isAmoledBlack && !it.isLight }
    val spec = remember(colorSample, dynamicArtworkEnabled, isAmoledBlack) {
        buildNowPlayingMeshGlowSpec(
            colorSample = colorSample,
            dynamicArtworkEnabled = dynamicArtworkEnabled,
        ).let { built ->
            if (isAmoledBlack) {
                built.copy(baseFillArgb = android.graphics.Color.BLACK)
            } else {
                built
            }
        }
    }

    AnimatedContent(
        targetState = Triple(trackId, dynamicArtworkEnabled, spec),
        contentKey = { "${it.first}_${it.second}_${it.third.baseFillArgb}_${it.third.isNeutralHaze}" },
        transitionSpec = {
            if (motion.reducedMotion) {
                fadeIn(snap()) togetherWith fadeOut(snap())
            } else {
                val tweenSpec = tween<Float>(
                    durationMillis = BLUR_CROSSFADE_DURATION_MS,
                    easing = FastOutSlowInEasing,
                )
                fadeIn(tweenSpec) togetherWith fadeOut(tweenSpec)
            }
        },
        label = "nowPlayingMeshCrossfade",
        modifier = modifier.fillMaxSize(),
    ) { (_, _, activeSpec) ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) {
                        return@drawWithCache onDrawBehind { }
                    }
                    val maxDim = max(w, h)
                    val baseColor = Color(activeSpec.baseFillArgb)
                    val brushes = activeSpec.spots.map { spot ->
                        val cx = spot.centerXFraction * w
                        val cy = spot.centerYFraction * h
                        val r = (spot.radiusFraction * maxDim).coerceAtLeast(1f)
                        val baseSpotColor = Color(spot.colorArgb)
                        val c0 = baseSpotColor.copy(alpha = spot.centerAlpha).toArgb()
                        val c1 = baseSpotColor.copy(alpha = spot.centerAlpha * 0.72f).toArgb()
                        val cMid = baseSpotColor.copy(alpha = spot.midAlpha).toArgb()
                        val c3 = baseSpotColor.copy(alpha = spot.midAlpha * 0.28f).toArgb()
                        val cEnd = baseSpotColor.copy(alpha = 0f).toArgb()
                        FixedRadialShaderBrush(
                            RadialGradient(
                                cx,
                                cy,
                                r,
                                intArrayOf(c0, c1, cMid, c3, cEnd),
                                floatArrayOf(0f, 0.25f, 0.55f, 0.80f, 1f),
                                Shader.TileMode.CLAMP,
                            ),
                        )
                    }
                    val scrim = if (isAmoledBlack) {
                        Color.Black.copy(alpha = activeSpec.scrimAlpha)
                    } else {
                        SCRIM_COLOR.copy(alpha = activeSpec.scrimAlpha)
                    }
                    onDrawBehind {
                        drawRect(baseColor)
                        for (brush in brushes) {
                            drawRect(brush)
                        }
                        drawRect(scrim)
                    }
                },
        )
    }
}

@Composable
internal fun rememberBlurredCoverState(
    track: Track?,
    strength: BlurredCoverStrength = BlurredCoverStrength.BACKDROP,
): BlurredBackdropState {
    val context = LocalContext.current
    val allFilesGranted = remember(track?.mediaStoreId) { Environment.isExternalStorageManager() }
    val coverKey = remember(
        track?.mediaStoreId,
        track?.dateModifiedSec,
        track?.albumArtUri,
        track?.contentUri,
        allFilesGranted,
        strength,
    ) {
        track?.let { buildBlurredCoverCacheKey(it, allFilesGranted = allFilesGranted, strength = strength) }
    }

    val cachedEntry = remember(coverKey) {
        coverKey?.let { BlurredCoverBitmapCache.get(it) }
    }
    var loadedState by remember {
        mutableStateOf(BlurredBackdropState(coverKey = coverKey, entry = cachedEntry))
    }

    LaunchedEffect(coverKey, track) {
        if (coverKey == null || track == null) {
            loadedState = BlurredBackdropState(coverKey = null, entry = null)
            return@LaunchedEffect
        }
        val hit = BlurredCoverBitmapCache.get(coverKey)
        if (hit != null) {
            loadedState = BlurredBackdropState(coverKey = coverKey, entry = hit)
            return@LaunchedEffect
        }

        val request = ImageRequest.Builder(context)
            .data(
                TrackArtworkRequest(
                    mediaStoreId = track.mediaStoreId,
                    dateModifiedSec = track.dateModifiedSec,
                    albumArtUri = track.albumArtUri,
                    contentUri = track.contentUri,
                    format = track.format,
                    relativePath = track.relativePath,
                    displayName = track.displayName,
                    maxDimensionPx = strength.maxDimPx,
                ),
            )
            .size(strength.maxDimPx)
            .allowHardware(false)
            .build()

        val result = SingletonImageLoader.get(context).execute(request)
        val sourceBitmap = (result as? SuccessResult)?.image?.toBitmap()
        if (sourceBitmap == null) {
            loadedState = BlurredBackdropState(coverKey = coverKey, entry = null)
            return@LaunchedEffect
        }

        val entry = withContext(Dispatchers.Default) {
            blurCoverBitmapWithLuminance(
                source = sourceBitmap,
                maxLongEdgePx = strength.maxDimPx,
                radius = strength.radiusPx,
                passes = strength.passes,
            )
        }
        BlurredCoverBitmapCache.put(coverKey, entry)
        loadedState = BlurredBackdropState(coverKey = coverKey, entry = entry)
    }

    return if (loadedState.coverKey == coverKey) {
        loadedState
    } else if (cachedEntry != null) {
        BlurredBackdropState(coverKey = coverKey, entry = cachedEntry)
    } else {
        loadedState
    }
}

@Composable
internal fun BlurredCoverBackdrop(
    track: Track?,
    modifier: Modifier = Modifier,
    colorSample: CoverColorSample? = null,
    dynamicArtworkEnabled: Boolean = true,
) {
    val motion = VayuThemeTokens.motion
    val displayState = rememberBlurredCoverState(track = track)
    val isNeutralCover = dynamicArtworkEnabled && colorSample?.isNeutral == true
    val brightestCorner = colorSample?.brightestCorner ?: CoverCorner.TOP_LEFT

    val isAmoledBlack = VayuThemeTokens.colors.let { it.isAmoledBlack && !it.isLight }
    Box(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = Triple(displayState, isNeutralCover, brightestCorner),
            contentKey = { "${it.first.coverKey}_${it.first.entry != null}_${it.second}_${it.third}" },
            transitionSpec = {
                if (motion.reducedMotion) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else {
                    val spec = tween<Float>(
                        durationMillis = BLUR_CROSSFADE_DURATION_MS,
                        easing = FastOutSlowInEasing,
                    )
                    fadeIn(spec) togetherWith fadeOut(spec)
                }
            },
            label = "blurredCoverBackdropCrossfade",
            modifier = Modifier.fillMaxSize(),
        ) { (target, neutralCover, corner) ->
            val entry = target.entry
            if (entry == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val hazeBrush = if (neutralCover) {
                                Brush.radialGradient(
                                    0f to Color(0xFFFAFAFA).copy(alpha = 0.28f),
                                    0.6f to Color(0xFFDCDCDC).copy(alpha = 0.12f),
                                    1f to Color(0xFFDCDCDC).copy(alpha = 0f),
                                    center = androidx.compose.ui.geometry.Offset(
                                        corner.xFraction * size.width,
                                        corner.yFraction * size.height,
                                    ),
                                    radius = max(size.width, size.height).coerceAtLeast(1f),
                                )
                            } else {
                                null
                            }
                            onDrawBehind {
                                drawRect(
                                    when {
                                        isAmoledBlack -> Color.Black
                                        neutralCover -> Color(0xFF242424)
                                        else -> NOW_PLAYING_FALLBACK_BG
                                    },
                                )
                                if (hazeBrush != null) {
                                    drawRect(hazeBrush)
                                }
                            }
                        },
                )
            } else {
                val imageBitmap = remember(entry.bitmap) { entry.bitmap.asImageBitmap() }
                val effectiveLuminance = remember(entry.p90Luminance, neutralCover) {
                    if (neutralCover) {
                        max(entry.p90Luminance, 0.45f)
                    } else {
                        entry.p90Luminance
                    }
                }
                val scrimAlpha = remember(effectiveLuminance) {
                    computeRequiredDarkScrimAlpha(
                        backgroundLuminance = effectiveLuminance,
                        baseScrimAlpha = COVER_FILL_BASE_SCRIM_ALPHA,
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds(),
                ) {
                    val canvasW = size.width
                    val canvasH = size.height
                    if (canvasW <= 0f || canvasH <= 0f) return@Canvas
                    val srcW = imageBitmap.width.toFloat().coerceAtLeast(1f)
                    val srcH = imageBitmap.height.toFloat().coerceAtLeast(1f)
                    val scale = max(canvasW / srcW, canvasH / srcH)
                    val dstW = (srcW * scale).roundToInt().coerceAtLeast(1)
                    val dstH = (srcH * scale).roundToInt().coerceAtLeast(1)
                    val dstX = ((canvasW - dstW) * 0.5f).roundToInt()
                    val dstY = ((canvasH - dstH) * 0.5f).roundToInt()
                    drawImage(
                        image = imageBitmap,
                        dstOffset = IntOffset(dstX, dstY),
                        dstSize = IntSize(dstW, dstH),
                        filterQuality = FilterQuality.Medium,
                    )
                    if (neutralCover) {
                        // Frosted white/light-grey veil over neutral cover, lighter toward brightest corner
                        val maxDim = max(canvasW, canvasH).coerceAtLeast(1f)
                        drawRect(Color(0xFFDCDCDC).copy(alpha = 0.14f))
                        drawRect(
                            Brush.radialGradient(
                                0f to Color(0xFFFAFAFA).copy(alpha = 0.24f),
                                0.65f to Color(0xFFE0E0E0).copy(alpha = 0.08f),
                                1f to Color(0xFFE0E0E0).copy(alpha = 0f),
                                center = androidx.compose.ui.geometry.Offset(
                                    corner.xFraction * canvasW,
                                    corner.yFraction * canvasH,
                                ),
                                radius = maxDim * 0.90f,
                            ),
                        )
                    }
                    drawRect(SCRIM_COLOR.copy(alpha = scrimAlpha))
                }
            }
        }
    }
}
