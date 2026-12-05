package com.example.vayu.core.palette

import android.graphics.Bitmap
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Cache key for [CoverPaletteCache], binding a cover's identity (such as
 * cover URI + lastModified or existing cover ID) to the requested [CoverAppearance].
 */
data class CoverPaletteCacheKey(
    val coverIdentity: String,
    val appearance: CoverAppearance,
    val options: CoverPaletteOptions = CoverPaletteOptions(),
) {
    companion object {
        fun fromUri(
            coverUri: String,
            lastModified: Long,
            appearance: CoverAppearance,
            options: CoverPaletteOptions = CoverPaletteOptions(),
        ): CoverPaletteCacheKey = CoverPaletteCacheKey(
            coverIdentity = "$coverUri#$lastModified",
            appearance = appearance,
            options = options,
        )
    }
}

/**
 * Thread-safe, pure-Kotlin in-memory LRU cache for extracted [CoverPalette] instances.
 */
class CoverPaletteCache(
    val maxEntries: Int = DEFAULT_MAX_ENTRIES,
) {
    init {
        require(maxEntries > 0) { "maxEntries must be positive, got $maxEntries" }
    }

    private val lock = Any()
    private val map = object : LinkedHashMap<CoverPaletteCacheKey, CoverPalette>(
        maxEntries,
        0.75f,
        true,
    ) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<CoverPaletteCacheKey, CoverPalette>?,
        ): Boolean = size > maxEntries
    }

    private var hits = 0
    private var misses = 0

    fun get(key: CoverPaletteCacheKey): CoverPalette? = synchronized(lock) {
        val value = map[key]
        if (value != null) {
            hits++
        } else {
            misses++
        }
        value
    }

    internal fun peekWithoutStats(key: CoverPaletteCacheKey): CoverPalette? = synchronized(lock) {
        map[key]
    }

    fun put(key: CoverPaletteCacheKey, palette: CoverPalette) {
        synchronized(lock) {
            map[key] = palette
        }
    }

    fun remove(key: CoverPaletteCacheKey): CoverPalette? = synchronized(lock) {
        map.remove(key)
    }

    fun clear() {
        synchronized(lock) {
            map.clear()
            hits = 0
            misses = 0
        }
    }

    fun size(): Int = synchronized(lock) { map.size }

    fun hitCount(): Int = synchronized(lock) { hits }

    fun missCount(): Int = synchronized(lock) { misses }

    companion object {
        const val DEFAULT_MAX_ENTRIES: Int = 64
    }
}

/**
 * Coordinates cached, off-main-thread [CoverPalette] extraction.
 * All sampling and palette extraction runs exclusively on [dispatcher].
 */
class CoverPaletteExtractor(
    val cache: CoverPaletteCache = CoverPaletteCache(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    suspend fun getOrExtract(
        key: CoverPaletteCacheKey,
        pixelsProvider: () -> CoverPixels?,
    ): CoverPalette {
        cache.get(key)?.let { return it }

        return withContext(dispatcher) {
            cache.peekWithoutStats(key)?.let { return@withContext it }
            val pixels = pixelsProvider() ?: return@withContext CoverPalette.FALLBACK
            val extracted = CoverPalette.extract(pixels, key.appearance, key.options)
            cache.put(key, extracted)
            extracted
        }
    }

    suspend fun getOrExtractFromBitmap(
        key: CoverPaletteCacheKey,
        bitmapProvider: () -> Bitmap?,
    ): CoverPalette {
        cache.get(key)?.let { return it }

        return withContext(dispatcher) {
            cache.peekWithoutStats(key)?.let { return@withContext it }
            val bitmap = bitmapProvider() ?: return@withContext CoverPalette.FALLBACK
            val extracted = CoverPalette.extract(bitmap, key.appearance, key.options)
            cache.put(key, extracted)
            extracted
        }
    }
}
