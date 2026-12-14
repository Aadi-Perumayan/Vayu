package com.example.vayu.core.palette

import android.graphics.Bitmap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Spatial zone within the 3x3 cover grid, paired with normalized anchor coordinates
 * for placing radial glows or gradient blobs toward that zone's corner/edge.
 */
enum class CoverZonePosition(
    val xFraction: Float,
    val yFraction: Float,
) {
    TOP_LEFT(0.14f, 0.14f),
    TOP(0.50f, 0.12f),
    TOP_RIGHT(0.86f, 0.14f),
    LEFT(0.12f, 0.50f),
    CENTER(0.50f, 0.50f),
    RIGHT(0.88f, 0.50f),
    BOTTOM_LEFT(0.14f, 0.86f),
    BOTTOM(0.50f, 0.88f),
    BOTTOM_RIGHT(0.86f, 0.86f),
}

/**
 * Brightest corner hint extracted from quadrant luminance.
 */
enum class CoverCorner(
    val xFraction: Float,
    val yFraction: Float,
) {
    TOP_LEFT(0.14f, 0.14f),
    TOP_RIGHT(0.86f, 0.14f),
    BOTTOM_LEFT(0.14f, 0.86f),
    BOTTOM_RIGHT(0.86f, 0.86f),
}

/**
 * A single sampled vivid zone colour (packed `0xAARRGGBB`) and its spatial [position] hint.
 */
data class ZoneColorSample(
    val argb: Int,
    val position: CoverZonePosition,
)

/**
 * Shared cover colour output used by Now Playing, Lyrics, Home/tab fades, and Home hero backdrop.
 *
 * When [isNeutral] is `true`, [zoneColors] contains only pure neutral white/light-grey haze
 * colours (R == G == B) oriented to be lightest toward [brightestCorner].
 */
data class CoverColorSample(
    val zoneColors: List<ZoneColorSample>,
    val brightestCorner: CoverCorner,
    val isNeutral: Boolean,
) {
    companion object {
        val NEUTRAL_DEFAULT: CoverColorSample = CoverColorSample(
            zoneColors = CoverColorSampler.buildNeutralHazeZones(CoverCorner.TOP_LEFT),
            brightestCorner = CoverCorner.TOP_LEFT,
            isNeutral = true,
        )
    }
}

/**
 * Shared pure-Kotlin cover colour sampler.
 *
 * Splits a ~64x64 downscaled cover into a 3x3 grid, runs a hue-bucket histogram per zone weighted
 * by saturation and sensible lightness (ignoring near-black/near-white pixels unless a zone has
 * nothing else), picks 3 to 4 distinct vivid zone colours with position hints, detects the
 * brightest corner, and flags [CoverColorSample.isNeutral] with a pure white/light-grey haze
 * fallback when covers are greyscale, desaturated, or uniform.
 */
object CoverColorSampler {

    const val SAMPLE_DIMENSION_PX: Int = 64
    const val GRID_COLUMNS: Int = 3
    const val GRID_ROWS: Int = 3
    const val HUE_BUCKET_COUNT: Int = 24
    const val MAX_OUTPUT_ZONES: Int = 4
    const val MIN_OUTPUT_ZONES: Int = 3

    /** Minimum HSL lightness; darker pixels are treated as near-black and ignored in vivid pass. */
    const val MIN_VALID_LIGHTNESS: Float = 0.08f

    /** Maximum HSL lightness; brighter pixels are treated as near-white and ignored in vivid pass. */
    const val MAX_VALID_LIGHTNESS: Float = 0.92f

    /** Minimum HSL saturation for a pixel to contribute to a zone's vivid hue-bucket histogram. */
    const val MIN_PIXEL_SATURATION: Float = 0.14f

    /**
     * Maximum zone HSL saturation below which the cover is treated as neutral/greyscale
     * (`IS_NEUTRAL = true`).
     */
    const val NEUTRAL_SATURATION_THRESHOLD: Float = 0.16f

    /**
     * Minimum perceptual OKLab distance between the two most-separated sampled zone colours;
     * below this threshold all zones are nearly the same colour, so `IS_NEUTRAL = true`.
     */
    const val NEUTRAL_MIN_COLOR_SPREAD_OKLAB: Float = 0.06f

    /** Minimum perceptual OKLab distance preferred between picked distinct zone colours. */
    const val MIN_DISTINCT_ZONE_OKLAB_DISTANCE: Float = 0.08f

    // Pure neutral white and light-grey haze ramp (R == G == B, zero chroma).
    const val HAZE_BRIGHTEST_WHITE_ARGB: Int = 0xFFFAFAFA.toInt()
    const val HAZE_LIGHT_GREY_1_ARGB: Int = 0xFFE8E8E8.toInt()
    const val HAZE_LIGHT_GREY_2_ARGB: Int = 0xFFDCDCDC.toInt()
    const val HAZE_MID_GREY_ARGB: Int = 0xFFC6C6C6.toInt()

    private const val SENSIBLE_LIGHTNESS_CENTER: Float = 0.50f
    private const val SENSIBLE_LIGHTNESS_MIN_WEIGHT: Float = 0.15f
    private const val VIVID_SAT_PRESERVATION_FLOOR: Float = 0.90f

    internal data class ZoneCandidate(
        val position: CoverZonePosition,
        val argb: Int,
        val oklab: Oklab,
        val hue: Float,
        val saturation: Float,
        val lightness: Float,
        val vividScore: Float,
    )

    fun sample(bitmap: Bitmap): CoverColorSample {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return CoverColorSample.NEUTRAL_DEFAULT
        }
        val srcW = bitmap.width
        val srcH = bitmap.height
        val largest = max(srcW, srcH)
        val scaled = if (largest > SAMPLE_DIMENSION_PX) {
            val scale = SAMPLE_DIMENSION_PX.toFloat() / largest.toFloat()
            val dstW = (srcW * scale).roundToInt().coerceAtLeast(1)
            val dstH = (srcH * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, dstW, dstH, true)
        } else if (bitmap.config != Bitmap.Config.ARGB_8888) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            bitmap
        }

        val w = scaled.width
        val h = scaled.height
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        if (scaled !== bitmap) {
            scaled.recycle()
        }
        return sample(pixels, w, h)
    }

    fun sample(pixels: CoverPixels): CoverColorSample =
        sample(pixels.argb, pixels.width, pixels.height)

    fun sample(
        argb: IntArray,
        width: Int,
        height: Int,
    ): CoverColorSample {
        if (width <= 0 || height <= 0 || argb.size < width * height) {
            return CoverColorSample.NEUTRAL_DEFAULT
        }

        val (sampledPixels, sampleW, sampleH) = if (max(width, height) > SAMPLE_DIMENSION_PX) {
            downscaleBilinear(argb, width, height, SAMPLE_DIMENSION_PX)
        } else {
            Triple(argb, width, height)
        }

        val brightestCorner = computeBrightestCorner(sampledPixels, sampleW, sampleH)
        val zoneCandidates = sampleAllZones(sampledPixels, sampleW, sampleH)

        if (isNeutralSample(zoneCandidates)) {
            return CoverColorSample(
                zoneColors = buildNeutralHazeZones(brightestCorner),
                brightestCorner = brightestCorner,
                isNeutral = true,
            )
        }

        val picked = selectDistinctZones(zoneCandidates)
        return CoverColorSample(
            zoneColors = picked.map { ZoneColorSample(argb = it.argb, position = it.position) },
            brightestCorner = brightestCorner,
            isNeutral = false,
        )
    }

    internal fun computeBrightestCorner(
        argb: IntArray,
        width: Int,
        height: Int,
    ): CoverCorner {
        val midX = (width / 2).coerceAtLeast(1)
        val midY = (height / 2).coerceAtLeast(1)

        val lumaSums = DoubleArray(4)
        val counts = IntArray(4)

        for (y in 0 until height) {
            val isBottom = y >= midY && height > 1
            val rowOffset = y * width
            for (x in 0 until width) {
                val isRight = x >= midX && width > 1
                val quadrant = (if (isBottom) 2 else 0) + (if (isRight) 1 else 0)
                lumaSums[quadrant] += PaletteColorMath.relativeLuminance(argb[rowOffset + x])
                counts[quadrant]++
            }
        }

        val corners = arrayOf(
            CoverCorner.TOP_LEFT,
            CoverCorner.TOP_RIGHT,
            CoverCorner.BOTTOM_LEFT,
            CoverCorner.BOTTOM_RIGHT,
        )
        var bestIdx = 0
        var bestAvg = -1.0
        for (i in 0 until 4) {
            if (counts[i] > 0) {
                val avg = lumaSums[i] / counts[i]
                if (avg > bestAvg) {
                    bestAvg = avg
                    bestIdx = i
                }
            }
        }
        return corners[bestIdx]
    }

    internal fun sampleAllZones(
        argb: IntArray,
        width: Int,
        height: Int,
    ): List<ZoneCandidate> {
        val positions = CoverZonePosition.entries
        val results = ArrayList<ZoneCandidate>(positions.size)

        for (row in 0 until GRID_ROWS) {
            val yStart = (row * height) / GRID_ROWS
            val yEnd = ((row + 1) * height) / GRID_ROWS
            if (yEnd <= yStart) continue

            for (col in 0 until GRID_COLUMNS) {
                val xStart = (col * width) / GRID_COLUMNS
                val xEnd = ((col + 1) * width) / GRID_COLUMNS
                if (xEnd <= xStart) continue

                val position = positions[row * GRID_COLUMNS + col]
                val candidate = sampleSingleZone(
                    argb = argb,
                    width = width,
                    xStart = xStart,
                    xEnd = xEnd,
                    yStart = yStart,
                    yEnd = yEnd,
                    position = position,
                )
                if (candidate != null) {
                    results.add(candidate)
                }
            }
        }
        return results
    }

    private fun sampleSingleZone(
        argb: IntArray,
        width: Int,
        xStart: Int,
        xEnd: Int,
        yStart: Int,
        yEnd: Int,
        position: CoverZonePosition,
    ): ZoneCandidate? {
        val bucketWeight = DoubleArray(HUE_BUCKET_COUNT)
        val bucketCos = DoubleArray(HUE_BUCKET_COUNT)
        val bucketSin = DoubleArray(HUE_BUCKET_COUNT)
        val bucketSat = DoubleArray(HUE_BUCKET_COUNT)
        val bucketLight = DoubleArray(HUE_BUCKET_COUNT)
        val bucketMaxSat = FloatArray(HUE_BUCKET_COUNT)
        val bucketTopScore = FloatArray(HUE_BUCKET_COUNT)
        val bucketTopArgb = IntArray(HUE_BUCKET_COUNT)
        var validVividCount = 0

        // Fallback accumulators when a zone contains nothing except near-black / near-white / grey.
        var fallbackRSum = 0L
        var fallbackGSum = 0L
        var fallbackBSum = 0L
        var fallbackCount = 0

        for (y in yStart until yEnd) {
            val rowOffset = y * width
            for (x in xStart until xEnd) {
                val pixel = argb[rowOffset + x]
                val rByte = (pixel ushr 16) and 0xFF
                val gByte = (pixel ushr 8) and 0xFF
                val bByte = pixel and 0xFF
                fallbackRSum += rByte
                fallbackGSum += gByte
                fallbackBSum += bByte
                fallbackCount++

                val hsl = PaletteColorMath.rgbToHsl(
                    rByte / 255f,
                    gByte / 255f,
                    bByte / 255f,
                )
                if (hsl.l < MIN_VALID_LIGHTNESS ||
                    hsl.l > MAX_VALID_LIGHTNESS ||
                    hsl.s < MIN_PIXEL_SATURATION
                ) {
                    continue
                }

                validVividCount++
                val bucket = ((hsl.h / 360f) * HUE_BUCKET_COUNT).toInt().coerceIn(0, HUE_BUCKET_COUNT - 1)
                val lightnessFactor = (
                    1f - abs(hsl.l - SENSIBLE_LIGHTNESS_CENTER) / SENSIBLE_LIGHTNESS_CENTER
                    ).coerceIn(SENSIBLE_LIGHTNESS_MIN_WEIGHT, 1f)
                val pixelScore = hsl.s * lightnessFactor
                val weight = (hsl.s * hsl.s * lightnessFactor).toDouble()

                val rad = hsl.h.toDouble() * PI / 180.0
                bucketWeight[bucket] += weight
                bucketCos[bucket] += cos(rad) * weight
                bucketSin[bucket] += sin(rad) * weight
                bucketSat[bucket] += hsl.s * weight
                bucketLight[bucket] += hsl.l * weight
                if (hsl.s > bucketMaxSat[bucket]) {
                    bucketMaxSat[bucket] = hsl.s
                }
                if (pixelScore > bucketTopScore[bucket]) {
                    bucketTopScore[bucket] = pixelScore
                    bucketTopArgb[bucket] = (0xFF shl 24) or (pixel and 0x00FFFFFF)
                }
            }
        }

        if (validVividCount > 0) {
            var bestBucket = 0
            var bestWeight = -1.0
            for (b in 0 until HUE_BUCKET_COUNT) {
                if (bucketWeight[b] > bestWeight) {
                    bestWeight = bucketWeight[b]
                    bestBucket = b
                }
            }
            if (bestWeight > 0.0) {
                val hueRad = atan2(bucketSin[bestBucket] / bestWeight, bucketCos[bestBucket] / bestWeight)
                val repHue = (((hueRad * 180.0 / PI).toFloat() % 360f) + 360f) % 360f
                val meanSat = (bucketSat[bestBucket] / bestWeight).toFloat().coerceIn(0f, 1f)
                val repSat = max(meanSat, bucketMaxSat[bestBucket] * VIVID_SAT_PRESERVATION_FLOOR)
                    .coerceIn(0f, 1f)
                val repLight = (bucketLight[bestBucket] / bestWeight).toFloat()
                    .coerceIn(MIN_VALID_LIGHTNESS, MAX_VALID_LIGHTNESS)
                val repArgb = PaletteColorMath.hslToArgb(repHue, repSat, repLight)
                val repLab = OklabMath.argbToOklab(repArgb)
                val lightnessFactor = (
                    1f - abs(repLight - SENSIBLE_LIGHTNESS_CENTER) / SENSIBLE_LIGHTNESS_CENTER
                    ).coerceIn(SENSIBLE_LIGHTNESS_MIN_WEIGHT, 1f)
                return ZoneCandidate(
                    position = position,
                    argb = repArgb,
                    oklab = repLab,
                    hue = repHue,
                    saturation = repSat,
                    lightness = repLight,
                    vividScore = repSat * lightnessFactor,
                )
            }
        }

        // Zone had only near-black, near-white, or greyscale pixels: use its actual mean.
        if (fallbackCount <= 0) return null
        val rAvg = (fallbackRSum / fallbackCount).toInt().coerceIn(0, 255)
        val gAvg = (fallbackGSum / fallbackCount).toInt().coerceIn(0, 255)
        val bAvg = (fallbackBSum / fallbackCount).toInt().coerceIn(0, 255)
        val fallbackArgb = (0xFF shl 24) or (rAvg shl 16) or (gAvg shl 8) or bAvg
        val hsl = PaletteColorMath.rgbToHsl(rAvg / 255f, gAvg / 255f, bAvg / 255f)
        return ZoneCandidate(
            position = position,
            argb = fallbackArgb,
            oklab = OklabMath.argbToOklab(fallbackArgb),
            hue = hsl.h,
            saturation = hsl.s,
            lightness = hsl.l,
            vividScore = 0f,
        )
    }

    internal fun isNeutralSample(zones: List<ZoneCandidate>): Boolean {
        val vividZones = zones.filter { it.saturation >= NEUTRAL_SATURATION_THRESHOLD }
        if (vividZones.size < 2) return true

        var maxSpread = 0f
        for (i in 0 until vividZones.size) {
            for (j in i + 1 until vividZones.size) {
                val d = OklabMath.distance(vividZones[i].oklab, vividZones[j].oklab)
                if (d > maxSpread) {
                    maxSpread = d
                }
            }
        }
        return maxSpread < NEUTRAL_MIN_COLOR_SPREAD_OKLAB
    }

    private fun selectDistinctZones(zones: List<ZoneCandidate>): List<ZoneCandidate> {
        val vividPool = zones.filter { it.saturation >= MIN_PIXEL_SATURATION }
            .ifEmpty { zones }
        if (vividPool.isEmpty()) return emptyList()

        val selected = mutableListOf<ZoneCandidate>()
        val first = vividPool.maxBy { it.vividScore }
        selected.add(first)

        // First pass: pick up to 4 chromatically distinct vivid zones (>= MIN_DISTINCT_ZONE_OKLAB_DISTANCE)
        while (selected.size < MAX_OUTPUT_ZONES) {
            var bestCandidate: ZoneCandidate? = null
            var bestScore = -1f
            for (candidate in vividPool) {
                if (selected.any { it.position == candidate.position }) continue
                val minColorDist = selected.minOf { OklabMath.distance(candidate.oklab, it.oklab) }
                if (minColorDist < MIN_DISTINCT_ZONE_OKLAB_DISTANCE) continue
                val minSpatialDist = selected.minOf { spatialDistance(candidate.position, it.position) }
                val score = minColorDist * 0.65f + minSpatialDist * 0.20f + candidate.vividScore * 0.15f
                if (score > bestScore) {
                    bestScore = score
                    bestCandidate = candidate
                }
            }
            if (bestCandidate == null) break
            selected.add(bestCandidate)
        }

        // Second pass (e.g. a 2-colour cover): fill up to 3-4 spatially distinct real zones without
        // inventing or rotating hues.
        if (selected.size < MIN_OUTPUT_ZONES && vividPool.size > selected.size) {
            while (selected.size < MIN_OUTPUT_ZONES && selected.size < vividPool.size) {
                var bestCandidate: ZoneCandidate? = null
                var bestScore = -1f
                for (candidate in vividPool) {
                    if (selected.any { it.position == candidate.position }) continue
                    val minColorDist = selected.minOf { OklabMath.distance(candidate.oklab, it.oklab) }
                    val minSpatialDist = selected.minOf { spatialDistance(candidate.position, it.position) }
                    val score = minSpatialDist * 0.60f + minColorDist * 0.25f + candidate.vividScore * 0.15f
                    if (score > bestScore) {
                        bestScore = score
                        bestCandidate = candidate
                    }
                }
                if (bestCandidate == null) break
                selected.add(bestCandidate)
            }
        }

        return selected
    }

    private fun spatialDistance(a: CoverZonePosition, b: CoverZonePosition): Float {
        val dx = a.xFraction - b.xFraction
        val dy = a.yFraction - b.yFraction
        return kotlin.math.sqrt(dx * dx + dy * dy)
    }

    internal fun buildNeutralHazeZones(brightestCorner: CoverCorner): List<ZoneColorSample> =
        when (brightestCorner) {
            CoverCorner.TOP_LEFT -> listOf(
                ZoneColorSample(HAZE_BRIGHTEST_WHITE_ARGB, CoverZonePosition.TOP_LEFT),
                ZoneColorSample(HAZE_LIGHT_GREY_1_ARGB, CoverZonePosition.TOP_RIGHT),
                ZoneColorSample(HAZE_LIGHT_GREY_2_ARGB, CoverZonePosition.BOTTOM_LEFT),
                ZoneColorSample(HAZE_MID_GREY_ARGB, CoverZonePosition.BOTTOM_RIGHT),
            )
            CoverCorner.TOP_RIGHT -> listOf(
                ZoneColorSample(HAZE_BRIGHTEST_WHITE_ARGB, CoverZonePosition.TOP_RIGHT),
                ZoneColorSample(HAZE_LIGHT_GREY_1_ARGB, CoverZonePosition.TOP_LEFT),
                ZoneColorSample(HAZE_LIGHT_GREY_2_ARGB, CoverZonePosition.BOTTOM_RIGHT),
                ZoneColorSample(HAZE_MID_GREY_ARGB, CoverZonePosition.BOTTOM_LEFT),
            )
            CoverCorner.BOTTOM_LEFT -> listOf(
                ZoneColorSample(HAZE_BRIGHTEST_WHITE_ARGB, CoverZonePosition.BOTTOM_LEFT),
                ZoneColorSample(HAZE_LIGHT_GREY_1_ARGB, CoverZonePosition.BOTTOM_RIGHT),
                ZoneColorSample(HAZE_LIGHT_GREY_2_ARGB, CoverZonePosition.TOP_LEFT),
                ZoneColorSample(HAZE_MID_GREY_ARGB, CoverZonePosition.TOP_RIGHT),
            )
            CoverCorner.BOTTOM_RIGHT -> listOf(
                ZoneColorSample(HAZE_BRIGHTEST_WHITE_ARGB, CoverZonePosition.BOTTOM_RIGHT),
                ZoneColorSample(HAZE_LIGHT_GREY_1_ARGB, CoverZonePosition.BOTTOM_LEFT),
                ZoneColorSample(HAZE_LIGHT_GREY_2_ARGB, CoverZonePosition.TOP_RIGHT),
                ZoneColorSample(HAZE_MID_GREY_ARGB, CoverZonePosition.TOP_LEFT),
            )
        }

    private fun downscaleBilinear(
        argb: IntArray,
        srcW: Int,
        srcH: Int,
        maxDim: Int,
    ): Triple<IntArray, Int, Int> {
        val largest = max(srcW, srcH)
        val scale = maxDim.toFloat() / largest.toFloat()
        val dstW = (srcW * scale).roundToInt().coerceAtLeast(1)
        val dstH = (srcH * scale).roundToInt().coerceAtLeast(1)
        val out = IntArray(dstW * dstH)

        for (dy in 0 until dstH) {
            val sy = ((dy + 0.5f) * srcH / dstH - 0.5f).coerceIn(0f, (srcH - 1).toFloat())
            val y0 = sy.toInt()
            val y1 = min(y0 + 1, srcH - 1)
            val wy = sy - y0

            for (dx in 0 until dstW) {
                val sx = ((dx + 0.5f) * srcW / dstW - 0.5f).coerceIn(0f, (srcW - 1).toFloat())
                val x0 = sx.toInt()
                val x1 = min(x0 + 1, srcW - 1)
                val wx = sx - x0

                val p00 = argb[y0 * srcW + x0]
                val p10 = argb[y0 * srcW + x1]
                val p01 = argb[y1 * srcW + x0]
                val p11 = argb[y1 * srcW + x1]

                val w00 = (1f - wx) * (1f - wy)
                val w10 = wx * (1f - wy)
                val w01 = (1f - wx) * wy
                val w11 = wx * wy

                val r = (((p00 ushr 16) and 0xFF) * w00 +
                    ((p10 ushr 16) and 0xFF) * w10 +
                    ((p01 ushr 16) and 0xFF) * w01 +
                    ((p11 ushr 16) and 0xFF) * w11).roundToInt().coerceIn(0, 255)
                val g = (((p00 ushr 8) and 0xFF) * w00 +
                    ((p10 ushr 8) and 0xFF) * w10 +
                    ((p01 ushr 8) and 0xFF) * w01 +
                    ((p11 ushr 8) and 0xFF) * w11).roundToInt().coerceIn(0, 255)
                val b = ((p00 and 0xFF) * w00 +
                    (p10 and 0xFF) * w10 +
                    (p01 and 0xFF) * w01 +
                    (p11 and 0xFF) * w11).roundToInt().coerceIn(0, 255)

                out[dy * dstW + dx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        return Triple(out, dstW, dstH)
    }
}

/**
 * Thread-safe in-memory LRU cache for [CoverColorSample] keyed by artwork identity.
 */
class CoverColorSampleCache(
    val maxEntries: Int = DEFAULT_MAX_ENTRIES,
) {
    init {
        require(maxEntries > 0) { "maxEntries must be positive, got $maxEntries" }
    }

    private val lock = Any()
    private val map = object : LinkedHashMap<String, CoverColorSample>(
        maxEntries,
        0.75f,
        true,
    ) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, CoverColorSample>?,
        ): Boolean = size > maxEntries
    }

    fun get(coverIdentity: String): CoverColorSample? = synchronized(lock) { map[coverIdentity] }

    fun put(coverIdentity: String, sample: CoverColorSample) {
        synchronized(lock) {
            map[coverIdentity] = sample
        }
    }

    fun size(): Int = synchronized(lock) { map.size }

    fun clear() {
        synchronized(lock) {
            map.clear()
        }
    }

    companion object {
        const val DEFAULT_MAX_ENTRIES: Int = 64
    }
}

/**
 * Coordinates cached, off-main-thread [CoverColorSample] extraction on [dispatcher].
 */
class CoverColorSampleExtractor(
    val cache: CoverColorSampleCache = CoverColorSampleCache(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    suspend fun getOrSample(
        coverIdentity: String,
        pixelsProvider: () -> CoverPixels?,
    ): CoverColorSample? {
        cache.get(coverIdentity)?.let { return it }

        return withContext(dispatcher) {
            cache.get(coverIdentity)?.let { return@withContext it }
            val pixels = pixelsProvider() ?: return@withContext null
            val sampled = CoverColorSampler.sample(pixels)
            cache.put(coverIdentity, sampled)
            sampled
        }
    }

    suspend fun getOrSampleFromBitmap(
        coverIdentity: String,
        bitmapProvider: () -> Bitmap?,
    ): CoverColorSample? {
        cache.get(coverIdentity)?.let { return it }

        return withContext(dispatcher) {
            cache.get(coverIdentity)?.let { return@withContext it }
            val bitmap = bitmapProvider() ?: return@withContext null
            val sampled = CoverColorSampler.sample(bitmap)
            cache.put(coverIdentity, sampled)
            sampled
        }
    }
}
