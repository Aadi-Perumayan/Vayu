package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min

class VayuGlassTest {

    @Test
    fun resolveGlassVeilColor_respectsDefaultAndDynamicModes() {
        val defaultLightVeil = resolveGlassVeilColor(
            veilToken = LightVayuColors.veil,
            isLight = LightVayuColors.isLight,
            isDynamicPalette = LightVayuColors.isDynamicPalette,
        )
        assertEquals(Color(0xFFFFF9F2).copy(alpha = 0.73f), defaultLightVeil)

        val defaultDarkVeil = resolveGlassVeilColor(
            veilToken = DarkVayuColors.veil,
            isLight = DarkVayuColors.isLight,
            isDynamicPalette = DarkVayuColors.isDynamicPalette,
        )
        assertEquals(Color(0xFF181416).copy(alpha = 0.73f), defaultDarkVeil)

        val dynamicDark = CoverPalette.extract(
            solidPixels(0xFFBF1A33.toInt()),
            CoverAppearance.DARK,
        ).toVayuColors()
        val dynamicDarkVeil = resolveGlassVeilColor(
            veilToken = dynamicDark.veil,
            isLight = dynamicDark.isLight,
            isDynamicPalette = dynamicDark.isDynamicPalette,
        )
        assertEquals(dynamicDark.veil, dynamicDarkVeil)
        assertEquals(0.70f, dynamicDarkVeil.alpha, 0.01f)

        val dynamicLight = CoverPalette.extract(
            solidPixels(0xFFE6D9F2.toInt()),
            CoverAppearance.LIGHT,
        ).toVayuColors()
        val dynamicLightVeil = resolveGlassVeilColor(
            veilToken = dynamicLight.veil,
            isLight = dynamicLight.isLight,
            isDynamicPalette = dynamicLight.isDynamicPalette,
        )
        assertEquals(Color.White.copy(alpha = 0.55f), dynamicLightVeil)

        val miniDarkVeil = resolveGlassVeilColor(
            veilToken = DarkVayuColors.veil,
            isLight = DarkVayuColors.isLight,
            isDynamicPalette = DarkVayuColors.isDynamicPalette,
            veilAlphaOverride = 0xEB / 255f,
        )
        assertEquals(0xEB / 255f, miniDarkVeil.alpha, 0.005f)
    }

    @Test
    fun resolveGlassRimMode_matchesStyleAndAppearance() {
        assertEquals(
            GlassRimMode.DARK_GRADIENT,
            resolveGlassRimMode(isLight = false, immersiveDark = GlassStyle.Floating.defaultImmersiveDark),
        )
        assertEquals(
            GlassRimMode.DARK_GRADIENT,
            resolveGlassRimMode(isLight = false, immersiveDark = GlassStyle.Sheet.defaultImmersiveDark),
        )
        assertEquals(
            GlassRimMode.DARK_FLAT_15,
            resolveGlassRimMode(isLight = false, immersiveDark = GlassStyle.Capsule.defaultImmersiveDark),
        )
        assertEquals(
            GlassRimMode.DARK_FLAT_15,
            resolveGlassRimMode(isLight = false, immersiveDark = GlassStyle.Button.defaultImmersiveDark),
        )
        for (style in GlassStyle.entries) {
            assertEquals(
                GlassRimMode.LIGHT_FLAT_15,
                resolveGlassRimMode(isLight = true, immersiveDark = style.defaultImmersiveDark),
            )
        }
    }

    @Test
    fun contrastHelper_computesExpectedWcgRatios() {
        assertEquals(21f, VayuGlassContrast.contrastRatio(Color.Black, Color.White), 0.05f)
        assertEquals(1f, VayuGlassContrast.contrastRatio(Color.Gray, Color.Gray), 0.01f)

        val lightAccentOnBg = VayuGlassContrast.contrastRatio(
            foreground = LightVayuColors.accentText,
            background = LightVayuColors.background,
        )
        assertTrue("Expected ~6.45:1, got $lightAccentOnBg", lightAccentOnBg > 6.3f && lightAccentOnBg < 6.6f)
    }

    @Test
    fun glassContrastAudit_allStylesAndWorstCaseMeshes() {
        data class AuditResult(
            val label: String,
            val primaryMin: Float,
            val secondaryMin: Float,
            val accentTextMin: Float,
        )

        fun auditTokens(label: String, tokens: VayuColors, scrimmedMeshTiles: List<Color>): AuditResult {
            val veil = resolveGlassVeilColor(
                veilToken = tokens.veil,
                isLight = tokens.isLight,
                isDynamicPalette = tokens.isDynamicPalette,
            )
            // Sheen peaks at top-left (#FFFFFF22 = 13.3% white), which is worst-case for dark mode,
            // while middle (#FFFFFF08) / bottom-right (#FFFFFF16) are checked too.
            val sheenStops = listOf(
                VayuGlassSpec.SheenTopLeftColor,
                VayuGlassSpec.SheenMiddleColor,
                VayuGlassSpec.SheenBottomRightColor,
            )

            var minPrimary = Float.MAX_VALUE
            var minSecondary = Float.MAX_VALUE
            var minAccent = Float.MAX_VALUE

            for (tile in scrimmedMeshTiles) {
                for (sheen in sheenStops) {
                    val surface = VayuGlassContrast.compositeGlassSurface(
                        backdrop = tile,
                        veil = veil,
                        sheenSample = sheen,
                    )
                    minPrimary = min(minPrimary, VayuGlassContrast.contrastRatio(tokens.primaryText, surface))
                    minSecondary = min(minSecondary, VayuGlassContrast.contrastRatio(tokens.secondaryText, surface))
                    minAccent = min(minAccent, VayuGlassContrast.contrastRatio(tokens.accentText, surface))
                }
            }
            return AuditResult(label, minPrimary, minSecondary, minAccent)
        }

        val defaultDarkAudit = auditTokens(
            label = "Default Dark (All Styles)",
            tokens = DarkVayuColors,
            scrimmedMeshTiles = listOf(DarkVayuColors.background),
        )
        val defaultLightAudit = auditTokens(
            label = "Default Light (All Styles)",
            tokens = LightVayuColors,
            scrimmedMeshTiles = listOf(LightVayuColors.background),
        )

        // Sweep synthetic vibrant covers across the full hue circle to locate true worst-case mesh tiles.
        val sampleCovers = buildList {
            for (hueDeg in 0 until 360 step 15) {
                // High saturation, high brightness cover & mid-dark cover
                add(hsvToArgb(hueDeg.toFloat(), 0.90f, 0.90f))
                add(hsvToArgb(hueDeg.toFloat(), 0.85f, 0.35f))
                add(hsvToArgb(hueDeg.toFloat(), 0.50f, 0.85f))
            }
        }

        fun worstDynamicAudit(appearance: CoverAppearance): AuditResult {
            var worstPrimary = Float.MAX_VALUE
            var worstSecondary = Float.MAX_VALUE
            var worstAccent = Float.MAX_VALUE
            var worstSecondaryNote = ""
            var worstAccentNote = ""

            val palettes = sampleCovers.map { argb ->
                CoverPalette.extract(solidPixels(argb), appearance)
            } + listOf(CoverPalette.FALLBACK).filter { appearance == CoverAppearance.DARK }

            for (palette in palettes) {
                val tokens = palette.toVayuColors()
                val scrim = if (tokens.isLight) {
                    Color(CoverPalette.LIGHT_SCRIM_COLOR).copy(alpha = CoverPalette.SCRIM_OPACITY)
                } else {
                    Color(CoverPalette.DARK_SCRIM_COLOR).copy(alpha = CoverPalette.SCRIM_OPACITY)
                }
                val scrimmedTiles = listOf(
                    scrim.compositeOver(tokens.meshTopLeft),
                    scrim.compositeOver(tokens.meshTopRight),
                    scrim.compositeOver(tokens.meshBottomLeft),
                    scrim.compositeOver(tokens.meshBottomRight),
                )
                val res = auditTokens("Dynamic ${appearance.name}", tokens, scrimmedTiles)
                if (res.secondaryMin < worstSecondary) {
                    worstSecondaryNote = "accent=${Integer.toHexString(palette.accent)} bgTL=${Integer.toHexString(palette.meshTopLeft)}"
                }
                if (res.accentTextMin < worstAccent) {
                    worstAccentNote = "accentText=${Integer.toHexString(palette.accentText)} " +
                        "(meshMeets=${palette.accentTextMeetsContrast}, meshRatio=${"%.2f".format(palette.accentTextContrastRatio)}) " +
                        "bgTL=${Integer.toHexString(palette.meshTopLeft)}"
                }
                worstPrimary = min(worstPrimary, res.primaryMin)
                worstSecondary = min(worstSecondary, res.secondaryMin)
                worstAccent = min(worstAccent, res.accentTextMin)
            }
            println("GLASS_NOTE Dynamic ${appearance.name} worst secondary: $worstSecondaryNote")
            println("GLASS_NOTE Dynamic ${appearance.name} worst accentText: $worstAccentNote")
            return AuditResult("Dynamic ${appearance.name} (All Styles)", worstPrimary, worstSecondary, worstAccent)
        }

        val dynamicDarkAudit = worstDynamicAudit(CoverAppearance.DARK)
        val dynamicLightAudit = worstDynamicAudit(CoverAppearance.LIGHT)

        val audits = listOf(defaultDarkAudit, defaultLightAudit, dynamicDarkAudit, dynamicLightAudit)
        for (a in audits) {
            println(
                "GLASS_AUDIT ${a.label}: primary=${"%.2f".format(a.primaryMin)}:1, " +
                    "secondary=${"%.2f".format(a.secondaryMin)}:1, " +
                    "accentText=${"%.2f".format(a.accentTextMin)}:1",
            )
        }

        // Primary text must meet >= 4.5:1 across every style and appearance
        for (a in audits) {
            assertTrue("${a.label} primaryText ${a.primaryMin} < 4.5", a.primaryMin >= 4.5f)
        }
        // Default themes must meet >= 4.5:1 for primary, secondary, and accentText
        assertTrue(defaultDarkAudit.secondaryMin >= 4.5f)
        assertTrue(defaultDarkAudit.accentTextMin >= 4.5f)
        assertTrue(defaultLightAudit.secondaryMin >= 4.5f)
        assertTrue(defaultLightAudit.accentTextMin >= 4.5f)
        // Dynamic light must meet >= 4.5:1 across all text roles
        assertTrue(dynamicLightAudit.secondaryMin >= 4.5f)
        assertTrue(dynamicLightAudit.accentTextMin >= 4.5f)
        // Dynamic dark must meet >= 4.5:1 across all text roles including accentText
        assertTrue(
            "Dynamic Dark secondary=${dynamicDarkAudit.secondaryMin} < 4.5",
            dynamicDarkAudit.secondaryMin >= 4.5f,
        )
        assertTrue(
            "Dynamic Dark accentText=${dynamicDarkAudit.accentTextMin} < 4.5",
            dynamicDarkAudit.accentTextMin >= 4.5f,
        )

        // Probe minimum dynamic dark veil alpha needed at lightness=0.12 if secondary/accentText falls under 4.5:1
        if (dynamicDarkAudit.secondaryMin < 4.5f || dynamicDarkAudit.accentTextMin < 4.5f) {
            var meshPassingAccentMinOnGlass = Float.MAX_VALUE
            var pureBlackVeilAccentMin = Float.MAX_VALUE
            for (argb in sampleCovers) {
                val palette = CoverPalette.extract(solidPixels(argb), CoverAppearance.DARK)
                val tokens = palette.toVayuColors()
                val scrim = Color(CoverPalette.DARK_SCRIM_COLOR).copy(alpha = CoverPalette.SCRIM_OPACITY)
                val tile = scrim.compositeOver(tokens.meshTopLeft)
                val surfaceDefaultVeil = VayuGlassContrast.compositeGlassSurface(tile, tokens.veil, VayuGlassSpec.SheenTopLeftColor)
                val ratioDefault = VayuGlassContrast.contrastRatio(tokens.accentText, surfaceDefaultVeil)
                if (palette.accentTextMeetsContrast) {
                    meshPassingAccentMinOnGlass = min(meshPassingAccentMinOnGlass, ratioDefault)
                }
                val nearOpaqueDarkVeil = Color(0xEB151416.toInt())
                val surfaceNearOpaque = VayuGlassContrast.compositeGlassSurface(tile, nearOpaqueDarkVeil, VayuGlassSpec.SheenTopLeftColor)
                pureBlackVeilAccentMin = min(pureBlackVeilAccentMin, VayuGlassContrast.contrastRatio(tokens.accentText, surfaceNearOpaque))
            }
            println(
                "GLASS_VEIL_CHECK meshPassingAccentMinOnGlass=${"%.2f".format(meshPassingAccentMinOnGlass)}:1, " +
                    "nearOpaque(#151416EB)AllAccentMin=${"%.2f".format(pureBlackVeilAccentMin)}:1",
            )
            for (alphaPct in 70..98 step 2) {
                val testAlpha = alphaPct / 100f
                var minSec = Float.MAX_VALUE
                var minAcc = Float.MAX_VALUE
                var minAccMeshPassing = Float.MAX_VALUE
                for (argb in sampleCovers) {
                    val palette = CoverPalette.extract(solidPixels(argb), CoverAppearance.DARK)
                    val tokens = palette.toVayuColors()
                    val scrim = Color(CoverPalette.DARK_SCRIM_COLOR).copy(alpha = CoverPalette.SCRIM_OPACITY)
                    val tile = scrim.compositeOver(tokens.meshTopLeft)
                    val veil = tokens.veil.copy(alpha = testAlpha)
                    val surface = VayuGlassContrast.compositeGlassSurface(tile, veil, VayuGlassSpec.SheenTopLeftColor)
                    minSec = min(minSec, VayuGlassContrast.contrastRatio(tokens.secondaryText, surface))
                    val accRatio = VayuGlassContrast.contrastRatio(tokens.accentText, surface)
                    minAcc = min(minAcc, accRatio)
                    if (palette.accentTextMeetsContrast) {
                        minAccMeshPassing = min(minAccMeshPassing, accRatio)
                    }
                }
                if (minAccMeshPassing >= 4.5f && minSec >= 4.5f) {
                    println(
                        "GLASS_VEIL_FIX Dynamic Dark (l=0.12) reaches >=4.5:1 for mesh-passing accentText at alpha=$testAlpha " +
                            "(sec=${"%.2f".format(minSec)}:1, accMeshPassing=${"%.2f".format(minAccMeshPassing)}:1, accAll=${"%.2f".format(minAcc)}:1)",
                    )
                    break
                } else if (alphaPct == 98) {
                    println(
                        "GLASS_VEIL_FIX Dynamic Dark (l=0.12) at alpha=$testAlpha: " +
                            "sec=${"%.2f".format(minSec)}:1, accMeshPassing=${"%.2f".format(minAccMeshPassing)}:1, accAll=${"%.2f".format(minAcc)}:1",
                    )
                }
            }
        }
    }

    @Test
    fun computeTopPillGlassAlpha_interpolatesMonotonicallyAndRespectsReduceMotion() {
        val rest = 0.95f
        val scrolled = 0.88f
        val threshold = 144f

        // Rest and clamped below zero / non-finite
        assertEquals(rest, computeTopPillGlassAlpha(0f, threshold, rest, scrolled, reducedMotion = false), 0.0001f)
        assertEquals(rest, computeTopPillGlassAlpha(-20f, threshold, rest, scrolled, reducedMotion = false), 0.0001f)
        assertEquals(rest, computeTopPillGlassAlpha(Float.NaN, threshold, rest, scrolled, reducedMotion = false), 0.0001f)

        // At and beyond threshold
        assertEquals(scrolled, computeTopPillGlassAlpha(threshold, threshold, rest, scrolled, reducedMotion = false), 0.0001f)
        assertEquals(scrolled, computeTopPillGlassAlpha(threshold * 3f, threshold, rest, scrolled, reducedMotion = false), 0.0001f)

        // Monotonic interpolation in between and clamped within [scrolled, rest]
        val samples = listOf(0f, 18f, 36f, 72f, 108f, 144f, 200f).map { offset ->
            computeTopPillGlassAlpha(offset, threshold, rest, scrolled, reducedMotion = false)
        }
        assertEquals(0.915f, samples[3], 0.001f)
        for (i in 0 until samples.lastIndex) {
            assertTrue("Expected non-increasing alpha at step $i: ${samples[i]} -> ${samples[i + 1]}", samples[i] >= samples[i + 1])
            assertTrue(samples[i] in scrolled..rest)
        }

        // Reduce motion: firm at top, scrolled immediately when offset > 0
        assertEquals(rest, computeTopPillGlassAlpha(0f, threshold, rest, scrolled, reducedMotion = true), 0.0001f)
        assertEquals(scrolled, computeTopPillGlassAlpha(1f, threshold, rest, scrolled, reducedMotion = true), 0.0001f)
        assertEquals(scrolled, computeTopPillGlassAlpha(threshold * 0.5f, threshold, rest, scrolled, reducedMotion = true), 0.0001f)

        // Zero threshold snaps to scrolled when offset > 0
        assertEquals(scrolled, computeTopPillGlassAlpha(10f, 0f, rest, scrolled, reducedMotion = false), 0.0001f)

        // Theme helper constants stay within Stage G3 bounds
        assertEquals(0.94f, resolveBottomPillGlassAlpha(isLight = false, isAmoledBlack = false), 0.0001f)
        assertEquals(0.88f, resolveBottomPillGlassAlpha(isLight = true, isAmoledBlack = false), 0.0001f)
        assertEquals(0.82f, resolveBottomPillGlassAlpha(isLight = false, isAmoledBlack = true), 0.0001f)
        assertEquals(0.95f, resolveTopPillRestGlassAlpha(isLight = false, isAmoledBlack = false), 0.0001f)
        assertEquals(0.95f, resolveTopPillRestGlassAlpha(isLight = true, isAmoledBlack = false), 0.0001f)
        assertEquals(0.95f, resolveTopPillRestGlassAlpha(isLight = false, isAmoledBlack = true), 0.0001f)
        assertTrue(resolveBottomPillGlassAlpha(true, false) <= 0.90f)
        assertTrue(resolveBottomPillGlassAlpha(false, false) <= 0.95f)
        assertTrue(resolveTopPillRestGlassAlpha(false, false) <= 0.95f)
    }

    private fun solidPixels(argb: Int): CoverPixels =
        CoverPixels(4, 4, IntArray(16) { argb })

    private fun hsvToArgb(hue: Float, sat: Float, value: Float): Int {
        val c = value * sat
        val x = c * (1f - kotlin.math.abs((hue / 60f) % 2f - 1f))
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
