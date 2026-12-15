package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPaletteOptions
import com.example.vayu.core.palette.CoverPixels
import com.example.vayu.ui.components.resolveSegmentedSelectedTextColor
import com.example.vayu.ui.components.resolveVayuSwitchVisualState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max

class ThemeContrastAuditTest {

    private data class SyntheticCover(
        val name: String,
        val r: Int,
        val g: Int,
        val b: Int,
    )

    private val syntheticCovers = listOf(
        SyntheticCover("saturated_red", 230, 32, 32),
        SyntheticCover("saturated_green", 24, 190, 64),
        SyntheticCover("saturated_blue", 30, 80, 235),
        SyntheticCover("yellow", 255, 230, 0),
        SyntheticCover("near_white", 244, 242, 238),
        SyntheticCover("near_black", 18, 18, 22),
        SyntheticCover("grey", 128, 128, 132),
        SyntheticCover("warm_amber", 235, 145, 36),
    )

    @Test
    fun defaultThemes_andNowPlayingFallback_meetTextAndGlyphContrast() {
        val defaultThemes = listOf(
            "LightVayuColors" to LightVayuColors,
            "DarkVayuColors" to DarkVayuColors,
            "NowPlayingDefaultDarkVayuColors" to NowPlayingDefaultDarkVayuColors,
            "null.toNowPlayingDarkVayuColors(false)" to null.toNowPlayingDarkVayuColors(false),
            "null.toNowPlayingDarkVayuColors(true)" to null.toNowPlayingDarkVayuColors(true),
        )

        for ((label, colors) in defaultThemes) {
            assertTokenSetMeetsContrast(
                label = label,
                colors = colors,
                palette = null,
            )
        }
    }

    @Test
    fun dynamicThemes_andNowPlayingAccessor_acrossSyntheticCovers_meetTextAndGlyphContrast() {
        for (cover in syntheticCovers) {
            val pixels = solidPixels(cover.r, cover.g, cover.b)

            val lightPalette = CoverPalette.extract(
                pixels = pixels,
                appearance = CoverAppearance.LIGHT,
                options = CoverPaletteOptions(),
            )
            assertTokenSetMeetsContrast(
                label = "DynamicLight[${cover.name}]",
                colors = lightPalette.toVayuColors(),
                palette = lightPalette,
            )

            val darkPalette = CoverPalette.extract(
                pixels = pixels,
                appearance = CoverAppearance.DARK,
                options = CoverPaletteOptions(),
            )
            assertTokenSetMeetsContrast(
                label = "DynamicDark[${cover.name}]",
                colors = darkPalette.toVayuColors(),
                palette = darkPalette,
            )

            assertTokenSetMeetsContrast(
                label = "NowPlayingDarkAccessor[${cover.name}]",
                colors = darkPalette.toNowPlayingDarkVayuColors(dynamicArtworkEnabled = true),
                palette = darkPalette,
            )
        }
    }

    @Test
    fun nowPlayingDarkAccessor_fallsBackToForegroundWhenAccentTextLightnessCapIsHit() {
        // Synthetic bright-white-tile dark palette where an unreachable mid-grey accent
        // cannot hit 4.5:1 within the dark lightness cap against bright mesh tiles.
        val palette = CoverPalette(
            meshTopLeft = 0xFFCCCCCC.toInt(),
            meshTopRight = 0xFFCCCCCC.toInt(),
            meshBottomLeft = 0xFFCCCCCC.toInt(),
            meshBottomRight = 0xFFCCCCCC.toInt(),
            accent = 0xFF888888.toInt(),
            accentText = 0xFF888888.toInt(),
            accentTextMeetsContrast = false,
            accentTextContrastRatio = 1.0f,
            onAccent = CoverPalette.COLOR_DARK_INK,
            foreground = CoverPalette.COLOR_WHITE,
            secondaryForeground = 0xB8FFFFFF.toInt(),
            isFallback = false,
            appearance = CoverAppearance.DARK,
            validCellCount = 16,
            usedSoftFloor = false,
        )

        val resolved = palette.toNowPlayingDarkVayuColors(dynamicArtworkEnabled = true)
        assertEquals(resolved.primaryText, resolved.accentText)
    }

    @Test
    fun withAmoledBlack_usesPureBlackBackgroundAndNeutralSurfacesInDarkOnly() {
        val amoledDark = DarkVayuColors.withAmoledBlack()
        assertEquals(androidx.compose.ui.graphics.Color.Black, amoledDark.background)
        assertTrue(amoledDark.isAmoledBlack)
        assertEquals(DarkVayuColors.primaryText, amoledDark.primaryText)
        assertEquals(DarkVayuColors.accent, amoledDark.accent)
        assertTrue(VayuGlassContrast.contrastRatio(amoledDark.primaryText, amoledDark.background) >= 4.5f)
        assertTrue(VayuGlassContrast.contrastRatio(amoledDark.secondaryText, amoledDark.secondarySurface) >= 4.5f)

        val amoledLight = LightVayuColors.withAmoledBlack()
        assertEquals(LightVayuColors.background, amoledLight.background)
        assertEquals(false, amoledLight.isAmoledBlack)
    }

    @Test
    fun lightModePalette_fallsBackToForegroundWhenAccentTextCapIsHit() {
        // Near-black canvas in light appearance cannot hit 4.5:1 cleanly within min-L cap for mid-grey.
        val pixels = solidPixels(r = 128, g = 128, b = 132)
        val palette = CoverPalette.extract(
            pixels = pixels,
            appearance = CoverAppearance.LIGHT,
            options = CoverPaletteOptions(),
        )
        if (!palette.accentTextMeetsContrast) {
            assertEquals(palette.foreground, palette.accentText)
        }
        val colors = palette.toVayuColors()
        val worst = drawingTargetSurfaces(colors, palette, includeSelectedFill = false).minOf { (_, surface) ->
            VayuGlassContrast.contrastRatio(colors.accentText, surface)
        }
        assertTrue("Expected light fallback accentText >= 4.5 on all surfaces, got $worst", worst >= 4.5f)
    }

    private fun assertTokenSetMeetsContrast(
        label: String,
        colors: VayuColors,
        palette: CoverPalette?,
    ) {
        val coreSurfaces = drawingTargetSurfaces(colors, palette, includeSelectedFill = false)
        val allSurfaces = drawingTargetSurfaces(colors, palette, includeSelectedFill = true)

        // Core surfaces (background, primarySurface/Albums, secondarySurface/Settings, floating/nav/sheet glass)
        // MUST always meet >= 4.5:1 for accentText and primaryText
        val worstCoreAccent = coreSurfaces.minBy { (_, surface) ->
            VayuGlassContrast.contrastRatio(colors.accentText, surface)
        }
        val minCoreAccentContrast = VayuGlassContrast.contrastRatio(colors.accentText, worstCoreAccent.second)
        assertTrue(
            "$label accentText (${colors.accentText}) min contrast $minCoreAccentContrast < 4.5 on ${worstCoreAccent.first}",
            minCoreAccentContrast >= 4.5f,
        )

        val worstAllAccent = allSurfaces.minBy { (_, surface) ->
            VayuGlassContrast.contrastRatio(colors.accentText, surface)
        }
        val minAllAccentContrast = VayuGlassContrast.contrastRatio(colors.accentText, worstAllAccent.second)
        if (palette == null || palette.accentTextMeetsContrast) {
            assertTrue(
                "$label accentText (${colors.accentText}) min contrast $minAllAccentContrast < 4.5 on ${worstAllAccent.first}",
                minAllAccentContrast >= 4.5f,
            )
        } else {
            // When unreachable even at lightness cap, accentText must fall back to foreground
            assertEquals(colors.primaryText, colors.accentText)
        }

        val worstPrimary = coreSurfaces.minBy { (_, surface) ->
            VayuGlassContrast.contrastRatio(colors.primaryText, surface)
        }
        val minPrimaryText = VayuGlassContrast.contrastRatio(colors.primaryText, worstPrimary.second)
        assertTrue("$label primaryText min contrast $minPrimaryText < 4.5 on ${worstPrimary.first}", minPrimaryText >= 4.5f)

        val bestOnContainer = max(
            VayuGlassContrast.contrastRatio(Color.White, colors.accentContainer),
            VayuGlassContrast.contrastRatio(Color(0xFF111111), colors.accentContainer),
        )
        val minOnAccentContainer = VayuGlassContrast.contrastRatio(
            colors.onAccentContainer,
            colors.accentContainer,
        )
        if (bestOnContainer >= 4.5f) {
            assertTrue("$label onAccentContainer contrast $minOnAccentContainer < 4.5", minOnAccentContainer >= 4.5f)
        } else {
            assertTrue("$label onAccentContainer should pick best ink", minOnAccentContainer >= bestOnContainer - 0.1f)
        }

        val minErrorText = listOf(colors.background, colors.primarySurface, colors.secondarySurface).minOf {
            VayuGlassContrast.contrastRatio(colors.error, it)
        }
        assertTrue("$label error min contrast $minErrorText < 4.5", minErrorText >= 4.5f)

        val onErrorContrast = VayuGlassContrast.contrastRatio(colors.onError, colors.error)
        assertTrue("$label onError contrast $onErrorContrast < 4.5", onErrorContrast >= 4.5f)

        val minDestructiveText = listOf(colors.background, colors.primarySurface, colors.secondarySurface).minOf {
            VayuGlassContrast.contrastRatio(colors.destructive, it)
        }
        assertTrue("$label destructive min contrast $minDestructiveText < 4.5", minDestructiveText >= 4.5f)

        val onDestructiveContrast = VayuGlassContrast.contrastRatio(colors.onDestructive, colors.destructive)
        assertTrue("$label onDestructive contrast $onDestructiveContrast < 4.5", onDestructiveContrast >= 4.5f)

        // Segmented selector selected text against accent indicator pill
        val segmentedSelectedColor = resolveSegmentedSelectedTextColor(
            accentColor = colors.accent,
            preferredOnAccent = colors.onAccent,
        )
        val bestPossibleOnAccent = max(
            VayuGlassContrast.contrastRatio(Color.White, colors.accent),
            VayuGlassContrast.contrastRatio(Color(0xFF111111), colors.accent),
        )
        val segmentedContrast = VayuGlassContrast.contrastRatio(segmentedSelectedColor, colors.accent)
        if (bestPossibleOnAccent >= 4.5f || palette == null) {
            assertTrue("$label segmented selected text contrast $segmentedContrast < 4.5", segmentedContrast >= 4.5f)
        } else {
            assertEquals(bestPossibleOnAccent, segmentedContrast, 1e-3f)
        }

        // onAccent picks the best contrast ink and reaches 4.5:1 whenever achievable
        val actualOnAccent = VayuGlassContrast.contrastRatio(colors.onAccent, colors.accent)
        if (bestPossibleOnAccent >= 4.5f && palette != null) {
            assertTrue("$label onAccent contrast $actualOnAccent < 4.5", actualOnAccent >= 4.5f)
        } else if (palette == null) {
            assertTrue("$label default theme onAccent contrast $actualOnAccent < 4.5", actualOnAccent >= 4.5f)
        }

        // Documented secondary text & glyph / outline pairs >= 3.0:1
        val minSecondaryText = listOf(colors.background, colors.primarySurface, colors.secondarySurface).minOf {
            VayuGlassContrast.contrastRatio(colors.secondaryText, it)
        }
        assertTrue("$label secondaryText min contrast $minSecondaryText < 3.0", minSecondaryText >= 3.0f)

        val switchOnState = resolveVayuSwitchVisualState(
            checked = true,
            accentColor = colors.accent,
            onSurfaceColor = colors.primaryText,
        )
        val switchKnobContrast = VayuGlassContrast.contrastRatio(
            switchOnState.knobColor,
            switchOnState.trackColor,
        )
        assertTrue("$label switch checked knob contrast $switchKnobContrast < 3.0", switchKnobContrast >= 3.0f)

        assertFalse(colors.accentText.alpha < 0.99f)
    }

    private fun drawingTargetSurfaces(
        colors: VayuColors,
        palette: CoverPalette?,
        includeSelectedFill: Boolean,
    ): List<Pair<String, Color>> {
        val baseTiles = if (palette != null) {
            val scrimColor = if (colors.isLight) {
                Color(CoverPalette.LIGHT_SCRIM_COLOR)
            } else {
                Color(CoverPalette.DARK_SCRIM_COLOR)
            }.copy(alpha = CoverPalette.SCRIM_OPACITY)
            palette.meshColors.mapIndexed { idx, tile ->
                "scrimmedTile[$idx]" to scrimColor.compositeOver(Color(tile))
            } + ("background" to colors.background)
        } else {
            listOf("background" to colors.background)
        }

        val glassStops = listOf(
            "topLeft" to VayuGlassSpec.SheenTopLeftColor,
            "middle" to VayuGlassSpec.SheenMiddleColor,
            "bottomRight" to VayuGlassSpec.SheenBottomRightColor,
        )
        val navVeil = colors.veil.copy(alpha = if (colors.isLight) 0.75f else 0xEB / 255f)
        val sheetVeil = colors.veil.copy(alpha = VayuGlassSpec.SHEET_DIALOG_VEIL_ALPHA)

        return buildList {
            addAll(baseTiles)
            add("primarySurface" to colors.primarySurface)
            add("secondarySurface" to colors.secondarySurface)
            if (includeSelectedFill) {
                add("accentContainer" to colors.accentContainer)
            }
            for ((tileName, tile) in baseTiles) {
                val gTile = colors.glassSurface.compositeOver(tile)
                add("glassOver($tileName)" to gTile)
                add("secondaryOver($tileName)" to colors.secondarySurface.compositeOver(tile))
                if (includeSelectedFill) {
                    add("selectedOverGlass($tileName)" to colors.selectedFill.compositeOver(gTile))
                }
                for ((sheenName, sheen) in glassStops) {
                    add("floatingGlass($tileName,$sheenName)" to VayuGlassContrast.compositeGlassSurface(tile, colors.veil, sheen))
                    add("navGlass($tileName,$sheenName)" to VayuGlassContrast.compositeGlassSurface(tile, navVeil, sheen))
                    val scrimmed = VayuGlassSpec.OverlayScrimColor.compositeOver(tile)
                    add("sheetGlass($tileName,$sheenName)" to VayuGlassContrast.compositeGlassSurface(scrimmed, sheetVeil, sheen))
                }
            }
        }
    }

    private fun solidPixels(r: Int, g: Int, b: Int, width: Int = 64, height: Int = 64): CoverPixels {
        val argb = IntArray(width * height) {
            (0xFF shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)
        }
        return CoverPixels(width, height, argb)
    }
}
