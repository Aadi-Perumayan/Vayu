package com.example.vayu.ui.theme

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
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

    fun getCached(key: CoverPaletteCacheKey): CoverPalette? = paletteCache.get(key)

    fun hasKnownNoArtwork(coverIdentity: String): Boolean = synchronized(noArtworkLock) {
        noArtworkCoverIds[coverIdentity] == true
    }

    internal suspend fun resolveForTrack(
        track: Track,
        appearance: CoverAppearance,
        embeddedArtworkLoader: EmbeddedArtworkLoader,
    ): CoverPalette? {
        val key = buildKey(track, appearance)
        paletteCache.get(key)?.let { return it }
        if (hasKnownNoArtwork(key.coverIdentity)) return null

        val bitmap = withContext(Dispatchers.IO) {
            embeddedArtworkLoader.loadBitmap(
                albumArtUri = track.albumArtUri?.let(Uri::parse),
                trackContentUri = Uri.parse(track.contentUri),
                format = track.format,
                maxDimensionPx = 128,
            )
        }

        if (bitmap == null) {
            synchronized(noArtworkLock) {
                noArtworkCoverIds[key.coverIdentity] = true
            }
            return null
        }

        return extractor.getOrExtractFromBitmap(key) { bitmap }
    }

    fun clear() {
        paletteCache.clear()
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

    LaunchedEffect(cacheKey) {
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
