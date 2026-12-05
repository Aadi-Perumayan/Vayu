package com.example.vayu.core.palette

import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

class CoverPaletteCacheTest {

    @Test
    fun secondRequestForSameCoverDoesNotRecompute() {
        val bgExecutor = Executors.newSingleThreadExecutor { r ->
            Thread(r, "palette-worker-test")
        }
        val bgDispatcher = bgExecutor.asCoroutineDispatcher()
        try {
            val cache = CoverPaletteCache(maxEntries = 16)
            val extractor = CoverPaletteExtractor(cache = cache, dispatcher = bgDispatcher)
            val invocations = AtomicInteger(0)
            val key = CoverPaletteCacheKey.fromUri(
                coverUri = "content://media/external/audio/albumart/42",
                lastModified = 1700000000L,
                appearance = CoverAppearance.DARK,
            )
            val pixels = solidYellow()

            runBlocking {
                val first = extractor.getOrExtract(key) {
                    invocations.incrementAndGet()
                    assertTrue(Thread.currentThread().name.startsWith("palette-worker-test"))
                    pixels
                }
                val second = extractor.getOrExtract(key) {
                    invocations.incrementAndGet()
                    pixels
                }

                assertEquals(1, invocations.get())
                assertEquals(first, second)
                assertEquals(1, cache.missCount())
                assertEquals(1, cache.hitCount())
                assertEquals(1, cache.size())
            }
        } finally {
            bgExecutor.shutdownNow()
        }
    }

    @Test
    fun differentAppearanceOrLastModified_triggersSeparateExtraction() {
        val bgExecutor = Executors.newSingleThreadExecutor { r ->
            Thread(r, "palette-worker-test-2")
        }
        val bgDispatcher = bgExecutor.asCoroutineDispatcher()
        try {
            val extractor = CoverPaletteExtractor(dispatcher = bgDispatcher)
            val invocations = AtomicInteger(0)
            val pixels = solidLilac()

            val darkKey = CoverPaletteCacheKey.fromUri("cover://1", 100L, CoverAppearance.DARK)
            val lightKey = CoverPaletteCacheKey.fromUri("cover://1", 100L, CoverAppearance.LIGHT)
            val updatedKey = CoverPaletteCacheKey.fromUri("cover://1", 200L, CoverAppearance.DARK)

            runBlocking {
                val dark = extractor.getOrExtract(darkKey) { invocations.incrementAndGet(); pixels }
                val light = extractor.getOrExtract(lightKey) { invocations.incrementAndGet(); pixels }
                val updated = extractor.getOrExtract(updatedKey) { invocations.incrementAndGet(); pixels }

                assertEquals(3, invocations.get())
                assertNotEquals(dark.foreground, light.foreground)
                assertEquals(dark, updated)
            }
        } finally {
            bgExecutor.shutdownNow()
        }
    }

    @Test
    fun lruCache_evictsLeastRecentlyUsedEntry() {
        val cache = CoverPaletteCache(maxEntries = 2)
        val k1 = CoverPaletteCacheKey("c1", CoverAppearance.DARK)
        val k2 = CoverPaletteCacheKey("c2", CoverAppearance.DARK)
        val k3 = CoverPaletteCacheKey("c3", CoverAppearance.DARK)

        val p1 = CoverPalette.extract(solidYellow(), CoverAppearance.DARK)
        val p2 = CoverPalette.extract(solidLilac(), CoverAppearance.DARK)
        val p3 = CoverPalette.extract(solidLilac(), CoverAppearance.LIGHT)

        cache.put(k1, p1)
        cache.put(k2, p2)
        // Touch k1 so k2 becomes the least recently used
        assertEquals(p1, cache.get(k1))

        cache.put(k3, p3)
        assertEquals(2, cache.size())
        assertEquals(p1, cache.get(k1))
        assertEquals(null, cache.get(k2))
        assertEquals(p3, cache.get(k3))
    }

    @Test
    fun extractionRunsOnBackgroundDispatcher_notCallerThread() {
        val bgExecutor = Executors.newSingleThreadExecutor { r ->
            Thread(r, "palette-bg-thread")
        }
        val bgDispatcher = bgExecutor.asCoroutineDispatcher()
        try {
            val callerThread = Thread.currentThread()
            var extractionThread: Thread? = null
            var extractionThreadName: String? = null
            val extractor = CoverPaletteExtractor(dispatcher = bgDispatcher)
            val key = CoverPaletteCacheKey("cover://thread-check", CoverAppearance.DARK)

            runBlocking {
                extractor.getOrExtract(key) {
                    extractionThread = Thread.currentThread()
                    extractionThreadName = extractionThread?.name
                    solidYellow()
                }
            }

            assertTrue(extractionThreadName?.startsWith("palette-bg-thread") == true)
            assertTrue(extractionThread !== callerThread)
        } finally {
            bgExecutor.shutdownNow()
        }
    }

    private fun solidYellow(): CoverPixels =
        CoverPixels(16, 16, IntArray(256) { 0xFFFFE600.toInt() })

    private fun solidLilac(): CoverPixels =
        CoverPixels(16, 16, IntArray(256) { 0xFFE6D9F2.toInt() })
}
