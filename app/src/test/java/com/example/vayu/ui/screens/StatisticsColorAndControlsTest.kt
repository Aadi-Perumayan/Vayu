package com.example.vayu.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.example.vayu.core.designsystem.DarkVayuColors
import com.example.vayu.core.designsystem.LightVayuColors
import com.example.vayu.core.designsystem.VayuColors
import com.example.vayu.core.designsystem.VayuGlassContrast
import com.example.vayu.core.designsystem.toVayuColors
import com.example.vayu.core.model.AudioQualityBucket
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class StatisticsColorAndControlsTest {

    @Test
    fun deriveDonutSegmentColorMap_achieves3to1ContrastInAllThemesAndModes() {
        val palettesToCheck = mutableListOf<Pair<String, VayuColors>>(
            "Default Light" to LightVayuColors,
            "Default Dark" to DarkVayuColors,
            "Dynamic Fallback" to CoverPalette.FALLBACK.toVayuColors(),
        )

        for (hueDeg in 0 until 360 step 30) {
            val argb = hsvToArgb(hueDeg.toFloat(), 0.85f, 0.75f)
            val pixels = CoverPixels(4, 4, IntArray(16) { argb })
            palettesToCheck += "Dynamic Dark $hueDeg" to CoverPalette.extract(pixels, CoverAppearance.DARK).toVayuColors()
            palettesToCheck += "Dynamic Light $hueDeg" to CoverPalette.extract(pixels, CoverAppearance.LIGHT).toVayuColors()
        }

        for ((label, colors) in palettesToCheck) {
            val map = deriveDonutSegmentColorMap(colors)
            assertEquals(4, map.size)
            assertEquals(4, map.values.toSet().size)

            val surface = colors.glassSurface.compositeOver(colors.background)
            for (bucket in AudioQualityBucket.entries) {
                val segColor = map.getValue(bucket)
                val ratioBg = VayuGlassContrast.contrastRatio(segColor, colors.background)
                val ratioSurface = VayuGlassContrast.contrastRatio(segColor, surface)
                val ratioPrimary = VayuGlassContrast.contrastRatio(segColor, colors.primarySurface)
                assertTrue("$label $bucket contrast vs bg $ratioBg < 3.0", ratioBg >= 3.0f)
                assertTrue("$label $bucket contrast vs surface $ratioSurface < 3.0", ratioSurface >= 3.0f)
                assertTrue("$label $bucket contrast vs primarySurface $ratioPrimary < 3.0", ratioPrimary >= 3.0f)
            }
        }
    }

    @Test
    fun deriveDiscoveryComfortColors_achieves3to1ContrastAndDistinctInAllThemesAndModes() {
        val palettesToCheck = mutableListOf<Pair<String, VayuColors>>(
            "Default Light" to LightVayuColors,
            "Default Dark" to DarkVayuColors,
            "Dynamic Fallback" to CoverPalette.FALLBACK.toVayuColors(),
        )

        for (hueDeg in 0 until 360 step 30) {
            val argb = hsvToArgb(hueDeg.toFloat(), 0.85f, 0.75f)
            val pixels = CoverPixels(4, 4, IntArray(16) { argb })
            palettesToCheck += "Dynamic Dark $hueDeg" to CoverPalette.extract(pixels, CoverAppearance.DARK).toVayuColors()
            palettesToCheck += "Dynamic Light $hueDeg" to CoverPalette.extract(pixels, CoverAppearance.LIGHT).toVayuColors()
        }

        for ((label, colors) in palettesToCheck) {
            val (discoveryColor, comfortColor) = deriveDiscoveryComfortColors(colors)
            assertNotEquals("$label discovery and comfort colors must differ", discoveryColor, comfortColor)

            val surface = colors.glassSurface.compositeOver(colors.background)
            listOf("discovery" to discoveryColor, "comfort" to comfortColor).forEach { (name, segColor) ->
                val ratioBg = VayuGlassContrast.contrastRatio(segColor, colors.background)
                val ratioSurface = VayuGlassContrast.contrastRatio(segColor, surface)
                val ratioPrimary = VayuGlassContrast.contrastRatio(segColor, colors.primarySurface)
                assertTrue("$label $name contrast vs bg $ratioBg < 3.0", ratioBg >= 3.0f)
                assertTrue("$label $name contrast vs surface $ratioSurface < 3.0", ratioSurface >= 3.0f)
                assertTrue("$label $name contrast vs primarySurface $ratioPrimary < 3.0", ratioPrimary >= 3.0f)
            }
        }
    }

    @Test
    fun resolveTracksControlsShrinkStage_followsShrinkOrderAt360dp() {
        // 360dp minus 40dp horizontal padding = 320dp
        val maxWidth = 320
        val iconBtn = 48
        val gap = 8
        val shufflePill = 106
        val sortPill = 84
        val minSearch = 136

        // 1.0x closed: 106 + 84 + 96 + 24 = 310 <= 320 -> FULL
        assertEquals(
            TracksControlsShrinkStage.FULL,
            resolveTracksControlsShrinkStage(
                maxWidthPx = maxWidth,
                shufflePillWidthPx = shufflePill,
                sortPillWidthPx = sortPill,
                iconButtonSizePx = iconBtn,
                gapPx = gap,
                isSearchExpanded = false,
                minSearchPillWidthPx = minSearch,
            ),
        )

        // 1.3x closed: shufflePill=124, sortPill=96 -> 124+96+96+24 = 340 > 320; 48+96+96+24 = 264 <= 320 -> COMPACT_SHUFFLE
        assertEquals(
            TracksControlsShrinkStage.COMPACT_SHUFFLE,
            resolveTracksControlsShrinkStage(
                maxWidthPx = maxWidth,
                shufflePillWidthPx = 124,
                sortPillWidthPx = 96,
                iconButtonSizePx = iconBtn,
                gapPx = gap,
                isSearchExpanded = false,
                minSearchPillWidthPx = minSearch,
            ),
        )

        // Expanded at 360dp -> COMPACT_ALL so search field gets 320 - (48*3 + 24) = 152dp
        assertEquals(
            TracksControlsShrinkStage.COMPACT_ALL,
            resolveTracksControlsShrinkStage(
                maxWidthPx = maxWidth,
                shufflePillWidthPx = shufflePill,
                sortPillWidthPx = sortPill,
                iconButtonSizePx = iconBtn,
                gapPx = gap,
                isSearchExpanded = true,
                minSearchPillWidthPx = minSearch,
            ),
        )

        // Expanded at 600dp -> COMPACT_SHUFFLE (Shuffle shrinks, Sort keeps label)
        assertEquals(
            TracksControlsShrinkStage.COMPACT_SHUFFLE,
            resolveTracksControlsShrinkStage(
                maxWidthPx = 560,
                shufflePillWidthPx = shufflePill,
                sortPillWidthPx = sortPill,
                iconButtonSizePx = iconBtn,
                gapPx = gap,
                isSearchExpanded = true,
                minSearchPillWidthPx = minSearch,
            ),
        )
    }

    private fun hsvToArgb(hue: Float, sat: Float, value: Float): Int {
        val c = value * sat
        val x = c * (1f - abs((hue / 60f) % 2f - 1f))
        val m = value - c
        val (r1, g1, b1) = when {
            hue < 60f -> Triple(c, x, 0f)
            hue < 120f -> Triple(x, c, 0f)
            hue < 180f -> Triple(0f, c, x)
            hue < 240f -> Triple(0f, x, c)
            hue < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((r1 + m) * 255f).toInt().coerceIn(0, 255)
        val g = ((g1 + m) * 255f).toInt().coerceIn(0, 255)
        val b = ((b1 + m) * 255f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
