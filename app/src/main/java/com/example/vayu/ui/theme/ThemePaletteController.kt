package com.example.vayu.ui.theme

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import kotlin.math.max
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.vayu.core.designsystem.LocalThemeTintSample
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverColorSample
import com.example.vayu.core.palette.CoverColorSampleCache
import com.example.vayu.core.palette.CoverColorSampleExtractor
import com.example.vayu.core.palette.CoverColorSampler
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPaletteCache
import com.example.vayu.core.palette.CoverPaletteCacheKey
import com.example.vayu.core.palette.CoverPaletteExtractor
import com.example.vayu.playback.EmbeddedArtworkLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Process-wide in-memory cache and background extractor for [CoverPalette].
 */
object ThemePaletteCache {
    private const val NO_ARTWORK_CACHE_LIMIT = 128

    private val paletteCache = CoverPaletteCache(maxEntries = CoverPaletteCache.DEFAULT_MAX_ENTRIES)
    private val extractor = CoverPaletteExtractor(
        cache = paletteCache,
        dispatcher = Dispatchers.Default,
    )
    private val colorSampleCache = CoverColorSampleCache(maxEntries = CoverColorSampleCache.DEFAULT_MAX_ENTRIES)
    private val colorSampleExtractor = CoverColorSampleExtractor(
        cache = colorSampleCache,
        dispatcher = Dispatchers.Default,
    )

    private val noArtworkLock = Any()
    private val noArtworkCoverIds = object : LinkedHashMap<String, Boolean>(
        NO_ARTWORK_CACHE_LIMIT,
        0.75f,
        true,
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Boolean>?): Boolean =
            size > NO_ARTWORK_CACHE_LIMIT
    }

    fun buildKey(track: Track, appearance: CoverAppearance): CoverPaletteCacheKey {
        val coverSource = "${track.mediaStoreId}:${track.albumArtUri ?: track.contentUri}"
        return CoverPaletteCacheKey.fromUri(
            coverUri = coverSource,
            lastModified = track.dateModifiedSec,
            appearance = appearance,
        )
    }

    fun buildCustomCoverKey(
        coverPath: String,
        updatedAtMs: Long,
        appearance: CoverAppearance,
    ): CoverPaletteCacheKey = CoverPaletteCacheKey.fromUri(
        coverUri = "playlist_cover:$coverPath",
        lastModified = updatedAtMs,
        appearance = appearance,
    )

    fun buildTrackIdentity(track: Track): String {
        val coverSource = "${track.mediaStoreId}:${track.albumArtUri ?: track.contentUri}"
        return "$coverSource#${track.dateModifiedSec}"
    }

    fun buildCustomCoverIdentity(coverPath: String, updatedAtMs: Long): String =
        "playlist_cover:$coverPath#$updatedAtMs"

    fun getCached(key: CoverPaletteCacheKey): CoverPalette? = paletteCache.get(key)

    fun getCachedColorSample(coverIdentity: String): CoverColorSample? =
        colorSampleCache.get(coverIdentity)

    fun hasKnownNoArtwork(coverIdentity: String): Boolean = synchronized(noArtworkLock) {
        noArtworkCoverIds[coverIdentity] == true
    }

    internal suspend fun resolveColorSampleForTrack(
        track: Track,
        embeddedArtworkLoader: EmbeddedArtworkLoader,
        maxDimensionPx: Int = CoverColorSampler.SAMPLE_DIMENSION_PX,
    ): CoverColorSample? {
        val identity = buildTrackIdentity(track)
        colorSampleCache.get(identity)?.let { return it }
        if (hasKnownNoArtwork(identity)) return null

        val bitmap = withContext(Dispatchers.IO) {
            embeddedArtworkLoader.loadBitmap(
                albumArtUri = track.albumArtUri?.let(Uri::parse),
                trackContentUri = Uri.parse(track.contentUri),
                format = track.format,
                maxDimensionPx = maxDimensionPx,
            )
        }

        if (bitmap == null) {
            synchronized(noArtworkLock) {
                noArtworkCoverIds[identity] = true
            }
            return null
        }

        return colorSampleExtractor.getOrSampleFromBitmap(identity) { bitmap }
    }

    internal suspend fun resolveColorSampleForCustomCover(
        coverPath: String,
        updatedAtMs: Long,
        maxDimensionPx: Int = CoverColorSampler.SAMPLE_DIMENSION_PX,
    ): CoverColorSample? {
        val identity = buildCustomCoverIdentity(coverPath, updatedAtMs)
        colorSampleCache.get(identity)?.let { return it }
        if (hasKnownNoArtwork(identity)) return null

        val bitmap = withContext(Dispatchers.IO) {
            decodeSampledFileBitmap(coverPath, maxDimensionPx)
        }

        if (bitmap == null) {
            synchronized(noArtworkLock) {
                noArtworkCoverIds[identity] = true
            }
            return null
        }

        return colorSampleExtractor.getOrSampleFromBitmap(identity) { bitmap }
    }

    internal suspend fun resolveForTrack(
        track: Track,
        appearance: CoverAppearance,
        embeddedArtworkLoader: EmbeddedArtworkLoader,
        maxDimensionPx: Int = 128,
    ): CoverPalette? {
        val key = buildKey(track, appearance)
        paletteCache.get(key)?.let { return it }
        if (hasKnownNoArtwork(key.coverIdentity)) return null

        val bitmap = withContext(Dispatchers.IO) {
            embeddedArtworkLoader.loadBitmap(
                albumArtUri = track.albumArtUri?.let(Uri::parse),
                trackContentUri = Uri.parse(track.contentUri),
                format = track.format,
                maxDimensionPx = maxDimensionPx,
            )
        }

        if (bitmap == null) {
            synchronized(noArtworkLock) {
                noArtworkCoverIds[key.coverIdentity] = true
            }
            return null
        }

        if (colorSampleCache.get(key.coverIdentity) == null) {
            colorSampleExtractor.getOrSampleFromBitmap(key.coverIdentity) { bitmap }
        }
        return extractor.getOrExtractFromBitmap(key) { bitmap }
    }

    internal suspend fun resolveForCustomCover(
        coverPath: String,
        updatedAtMs: Long,
        appearance: CoverAppearance,
        maxDimensionPx: Int = 64,
    ): CoverPalette? {
        val key = buildCustomCoverKey(coverPath, updatedAtMs, appearance)
        paletteCache.get(key)?.let { return it }
        if (hasKnownNoArtwork(key.coverIdentity)) return null

        val bitmap = withContext(Dispatchers.IO) {
            decodeSampledFileBitmap(coverPath, maxDimensionPx)
        }

        if (bitmap == null) {
            synchronized(noArtworkLock) {
                noArtworkCoverIds[key.coverIdentity] = true
            }
            return null
        }

        if (colorSampleCache.get(key.coverIdentity) == null) {
            colorSampleExtractor.getOrSampleFromBitmap(key.coverIdentity) { bitmap }
        }
        return extractor.getOrExtractFromBitmap(key) { bitmap }
    }

    private fun decodeSampledFileBitmap(filePath: String, maxDimensionPx: Int): Bitmap? =
        runCatching {
            val file = File(filePath)
            if (!file.exists()) return@runCatching null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var inSampleSize = 1
            val largest = max(bounds.outWidth, bounds.outHeight)
            while (largest / (inSampleSize * 2) >= maxDimensionPx) {
                inSampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        }.getOrNull()

    fun clear() {
        paletteCache.clear()
        colorSampleCache.clear()
        synchronized(noArtworkLock) {
            noArtworkCoverIds.clear()
        }
    }
}

/**
 * Resolves the active [CoverPalette] for [track] off the main thread without blocking first frame.
 *
 * Returns `null` when [enabled] is false, [track] is null (nothing loaded), or the track
 * has no artwork at all — instructing [com.example.vayu.core.designsystem.VayuTheme] to use
 * the Default theme rather than the gray fallback palette.
 */
@Composable
fun rememberActiveCoverPalette(
    track: Track?,
    appearance: CoverAppearance,
    enabled: Boolean,
    embeddedArtworkLoader: EmbeddedArtworkLoader,
    maxDimensionPx: Int = 128,
): CoverPalette? {
    val cacheKey = remember(
        track?.mediaStoreId,
        track?.albumArtUri,
        track?.contentUri,
        track?.dateModifiedSec,
        appearance,
        enabled,
    ) {
        if (enabled && track != null) {
            ThemePaletteCache.buildKey(track, appearance)
        } else {
            null
        }
    }

    val immediateCached = remember(cacheKey) {
        if (cacheKey != null) ThemePaletteCache.getCached(cacheKey) else null
    }
    var asyncPalette by remember { mutableStateOf(immediateCached) }

    LaunchedEffect(cacheKey, maxDimensionPx) {
        if (cacheKey == null || track == null) {
            asyncPalette = null
            return@LaunchedEffect
        }
        val cached = ThemePaletteCache.getCached(cacheKey)
        if (cached != null) {
            asyncPalette = cached
            return@LaunchedEffect
        }
        if (ThemePaletteCache.hasKnownNoArtwork(cacheKey.coverIdentity)) {
            asyncPalette = null
            return@LaunchedEffect
        }
        asyncPalette = ThemePaletteCache.resolveForTrack(
            track = track,
            appearance = appearance,
            embeddedArtworkLoader = embeddedArtworkLoader,
            maxDimensionPx = maxDimensionPx,
        )
    }

    return when {
        cacheKey == null -> null
        immediateCached != null -> immediateCached
        ThemePaletteCache.hasKnownNoArtwork(cacheKey.coverIdentity) -> null
        asyncPalette?.appearance == appearance -> asyncPalette
        else -> null
    }
}

/**
 * Thin accessor returning the dark-mode [CoverPalette] tokens for always-dark surfaces
 * such as Now Playing, regardless of the app's Light/Dark setting.
 */
@Composable
fun rememberDarkCoverPalette(
    track: Track?,
    enabled: Boolean,
    embeddedArtworkLoader: EmbeddedArtworkLoader,
    maxDimensionPx: Int = 128,
): CoverPalette? = rememberActiveCoverPalette(
    track = track,
    appearance = CoverAppearance.DARK,
    enabled = enabled,
    embeddedArtworkLoader = embeddedArtworkLoader,
    maxDimensionPx = maxDimensionPx,
)

/**
 * Resolves the shared [CoverColorSample] for [track] off the main thread, cached in an in-memory
 * LRU keyed by artwork identity so scrolling and recomposition never recompute.
 */
@Composable
fun rememberTrackCoverColorSample(
    track: Track?,
    enabled: Boolean,
    embeddedArtworkLoader: EmbeddedArtworkLoader?,
): CoverColorSample? {
    val themeTintSample = LocalThemeTintSample.current
    if (enabled && themeTintSample != null) {
        return themeTintSample
    }
    val coverIdentity = remember(
        track?.mediaStoreId,
        track?.albumArtUri,
        track?.contentUri,
        track?.dateModifiedSec,
        enabled,
        embeddedArtworkLoader != null,
    ) {
        if (enabled && track != null && embeddedArtworkLoader != null) {
            ThemePaletteCache.buildTrackIdentity(track)
        } else {
            null
        }
    }

    val immediateCached = remember(coverIdentity) {
        coverIdentity?.let(ThemePaletteCache::getCachedColorSample)
    }
    var asyncSample by remember(coverIdentity) { mutableStateOf(immediateCached) }

    LaunchedEffect(coverIdentity, embeddedArtworkLoader) {
        if (coverIdentity == null || track == null || embeddedArtworkLoader == null) {
            asyncSample = null
            return@LaunchedEffect
        }
        val cached = ThemePaletteCache.getCachedColorSample(coverIdentity)
        if (cached != null) {
            asyncSample = cached
            return@LaunchedEffect
        }
        if (ThemePaletteCache.hasKnownNoArtwork(coverIdentity)) {
            asyncSample = null
            return@LaunchedEffect
        }
        asyncSample = ThemePaletteCache.resolveColorSampleForTrack(
            track = track,
            embeddedArtworkLoader = embeddedArtworkLoader,
        )
    }

    return when {
        coverIdentity == null -> null
        immediateCached != null -> immediateCached
        ThemePaletteCache.hasKnownNoArtwork(coverIdentity) -> null
        else -> asyncSample
    }
}

/**
 * Resolves the shared [CoverColorSample] for a [CoverGradientSource] off the main thread,
 * cached in an in-memory LRU keyed by artwork identity.
 */
@Composable
fun rememberCoverGradientColorSample(
    source: CoverGradientSource,
    enabled: Boolean,
    dynamicArtworkEnabled: Boolean,
    embeddedArtworkLoader: EmbeddedArtworkLoader?,
): CoverColorSample? {
    if (!enabled || !dynamicArtworkEnabled) return null

    val coverIdentity = remember(source, embeddedArtworkLoader != null) {
        when (source) {
            CoverGradientSource.None -> null
            is CoverGradientSource.TrackCover -> {
                if (embeddedArtworkLoader != null) {
                    ThemePaletteCache.buildTrackIdentity(source.track)
                } else {
                    null
                }
            }
            is CoverGradientSource.CustomCover -> {
                ThemePaletteCache.buildCustomCoverIdentity(source.coverPath, source.updatedAtMs)
            }
        }
    }

    val immediateCached = remember(coverIdentity) {
        coverIdentity?.let(ThemePaletteCache::getCachedColorSample)
    }
    var asyncSample by remember(coverIdentity) { mutableStateOf(immediateCached) }

    LaunchedEffect(coverIdentity, source, embeddedArtworkLoader) {
        if (coverIdentity == null) {
            asyncSample = null
            return@LaunchedEffect
        }
        val cached = ThemePaletteCache.getCachedColorSample(coverIdentity)
        if (cached != null) {
            asyncSample = cached
            return@LaunchedEffect
        }
        if (ThemePaletteCache.hasKnownNoArtwork(coverIdentity)) {
            asyncSample = null
            return@LaunchedEffect
        }
        asyncSample = when (source) {
            CoverGradientSource.None -> null
            is CoverGradientSource.TrackCover -> {
                val loader = embeddedArtworkLoader ?: return@LaunchedEffect
                ThemePaletteCache.resolveColorSampleForTrack(
                    track = source.track,
                    embeddedArtworkLoader = loader,
                )
            }
            is CoverGradientSource.CustomCover -> {
                ThemePaletteCache.resolveColorSampleForCustomCover(
                    coverPath = source.coverPath,
                    updatedAtMs = source.updatedAtMs,
                )
            }
        }
    }

    return when {
        coverIdentity == null -> null
        immediateCached != null -> immediateCached
        ThemePaletteCache.hasKnownNoArtwork(coverIdentity) -> null
        else -> asyncSample
    }
}
