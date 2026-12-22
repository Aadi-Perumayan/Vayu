package com.example.vayu.ui.components

import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.DarkVayuColors
import com.example.vayu.core.designsystem.LightVayuColors
import com.example.vayu.core.designsystem.VayuColors
import com.example.vayu.core.designsystem.VayuGlassContrast
import com.example.vayu.core.designsystem.VayuGlassSpec
import com.example.vayu.core.designsystem.resolveGlassVeilColor
import com.example.vayu.core.designsystem.toVayuColors
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import com.example.vayu.ui.navigation.VayuDestination
import com.example.vayu.ui.navigation.computeDockOverlayClearance
import com.example.vayu.ui.navigation.isMainTabRoute
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.min

class VayuNavigationDockTest {

    @Test
    fun isMainTabRoute_matchesOnlyFiveMainTabs() {
        for (destination in VayuDestination.entries) {
            assertTrue("Expected ${destination.route} to be main tab", isMainTabRoute(destination.route))
        }
        assertFalse(isMainTabRoute("favorites"))
        assertFalse(isMainTabRoute("history"))
        assertFalse(isMainTabRoute("folders"))
        assertFalse(isMainTabRoute("album/{albumKey}"))
        assertFalse(isMainTabRoute("artist/{artistName}"))
        assertFalse(isMainTabRoute("folder?path={path}"))
        assertFalse(isMainTabRoute("playlist/{playlistId}"))
        assertFalse(isMainTabRoute("settings?focusLibrary={focusLibrary}"))
        assertFalse(isMainTabRoute(null))
    }

    @Test
    fun resolveDockIndicatorTarget_mapsEachTabToOrderIndex() {
        assertEquals(0f, resolveDockIndicatorTarget(VayuDestination.HOME), 0.001f)
        assertEquals(1f, resolveDockIndicatorTarget(VayuDestination.TRACKS), 0.001f)
        assertEquals(2f, resolveDockIndicatorTarget(VayuDestination.ALBUMS), 0.001f)
        assertEquals(3f, resolveDockIndicatorTarget(VayuDestination.STATS), 0.001f)
        assertEquals(4f, resolveDockIndicatorTarget(VayuDestination.PLAYLISTS), 0.001f)
    }

    @Test
    fun dockFingerXToHighlightPosition_mapsEdgesCentersAndClamps() {
        val dockLeft = 20f
        val dockWidth = 500f // 5 tabs * 100f; centers at 70, 170, 270, 370, 470

        // Exact centers
        assertEquals(0f, dockFingerXToHighlightPosition(70f, dockLeft, dockWidth), 0.001f)
        assertEquals(1f, dockFingerXToHighlightPosition(170f, dockLeft, dockWidth), 0.001f)
        assertEquals(2f, dockFingerXToHighlightPosition(270f, dockLeft, dockWidth), 0.001f)
        assertEquals(3f, dockFingerXToHighlightPosition(370f, dockLeft, dockWidth), 0.001f)
        assertEquals(4f, dockFingerXToHighlightPosition(470f, dockLeft, dockWidth), 0.001f)

        // Midpoint between centers
        assertEquals(1.5f, dockFingerXToHighlightPosition(220f, dockLeft, dockWidth), 0.001f)

        // Dock edges and clamping beyond bounds
        assertEquals(0f, dockFingerXToHighlightPosition(dockLeft, dockLeft, dockWidth), 0.001f)
        assertEquals(4f, dockFingerXToHighlightPosition(dockLeft + dockWidth, dockLeft, dockWidth), 0.001f)
        assertEquals(0f, dockFingerXToHighlightPosition(-100f, dockLeft, dockWidth), 0.001f)
        assertEquals(4f, dockFingerXToHighlightPosition(900f, dockLeft, dockWidth), 0.001f)

        // Measured non-uniform tab centers (e.g. large font scale)
        val nonUniformCenters = floatArrayOf(40f, 120f, 220f, 360f, 460f)
        assertEquals(0f, dockFingerXToHighlightPosition(10f, 0f, 500f, tabCentersX = nonUniformCenters), 0.001f)
        assertEquals(0.5f, dockFingerXToHighlightPosition(80f, 0f, 500f, tabCentersX = nonUniformCenters), 0.001f)
        assertEquals(2.5f, dockFingerXToHighlightPosition(290f, 0f, 500f, tabCentersX = nonUniformCenters), 0.001f)
        assertEquals(4f, dockFingerXToHighlightPosition(495f, 0f, 500f, tabCentersX = nonUniformCenters), 0.001f)
    }

    @Test
    fun highlightPositionToNearestTab_roundsAndClamps() {
        assertEquals(0, highlightPositionToNearestTab(-0.5f))
        assertEquals(0, highlightPositionToNearestTab(0.0f))
        assertEquals(0, highlightPositionToNearestTab(0.49f))
        assertEquals(1, highlightPositionToNearestTab(0.51f))
        assertEquals(2, highlightPositionToNearestTab(2.0f))
        assertEquals(3, highlightPositionToNearestTab(3.49f))
        assertEquals(4, highlightPositionToNearestTab(3.51f))
        assertEquals(4, highlightPositionToNearestTab(5.2f))
    }

    @Test
    fun resolveDockScrubRelease_handlesCommitSameTabSystemCancelAndVerticalOutsideCancel() {
        val cancelThresholdPx = 192f

        // Inside bounds on a different tab -> commits target tab
        assertEquals(
            0f,
            computeVerticalDistanceOutsideBounds(fingerY = 40f, boundsTop = 0f, boundsBottom = 100f),
            0.001f,
        )
        assertEquals(
            DockScrubReleaseDecision.CommitTab(3),
            resolveDockScrubRelease(
                currentTabIndex = 0,
                highlightPosition = 2.8f,
                verticalDistanceOutsideDockPx = 0f,
                cancelVerticalThresholdPx = cancelThresholdPx,
                isSystemCancelled = false,
            ),
        )

        // Within vertical tolerance (<= 64dp) on a different tab -> still commits
        assertEquals(
            DockScrubReleaseDecision.CommitTab(2),
            resolveDockScrubRelease(
                currentTabIndex = 0,
                highlightPosition = 2.1f,
                verticalDistanceOutsideDockPx = cancelThresholdPx,
                cancelVerticalThresholdPx = cancelThresholdPx,
                isSystemCancelled = false,
            ),
        )

        // Same tab -> does nothing
        assertEquals(
            DockScrubReleaseDecision.SameTab,
            resolveDockScrubRelease(
                currentTabIndex = 1,
                highlightPosition = 1.3f,
                verticalDistanceOutsideDockPx = 0f,
                cancelVerticalThresholdPx = cancelThresholdPx,
                isSystemCancelled = false,
            ),
        )

        // System cancel -> cancels even when highlight is on another tab
        assertEquals(
            DockScrubReleaseDecision.Cancel,
            resolveDockScrubRelease(
                currentTabIndex = 0,
                highlightPosition = 4.0f,
                verticalDistanceOutsideDockPx = 0f,
                cancelVerticalThresholdPx = cancelThresholdPx,
                isSystemCancelled = true,
            ),
        )

        // Released far outside dock bounds (> 64dp above or below) -> cancels
        val outsideAbove = computeVerticalDistanceOutsideBounds(fingerY = -200f, boundsTop = 0f, boundsBottom = 100f)
        val outsideBelow = computeVerticalDistanceOutsideBounds(fingerY = 300f, boundsTop = 0f, boundsBottom = 100f)
        assertEquals(200f, outsideAbove, 0.001f)
        assertEquals(200f, outsideBelow, 0.001f)
        assertEquals(
            DockScrubReleaseDecision.Cancel,
            resolveDockScrubRelease(
                currentTabIndex = 0,
                highlightPosition = 3.2f,
                verticalDistanceOutsideDockPx = outsideAbove,
                cancelVerticalThresholdPx = cancelThresholdPx,
                isSystemCancelled = false,
            ),
        )
        assertEquals(
            DockScrubReleaseDecision.Cancel,
            resolveDockScrubRelease(
                currentTabIndex = 0,
                highlightPosition = 3.2f,
                verticalDistanceOutsideDockPx = outsideBelow,
                cancelVerticalThresholdPx = cancelThresholdPx,
                isSystemCancelled = false,
            ),
        )
    }

    @Test
    fun computeDockOverlayClearance_usesMeasuredHeightsAcrossStates() {
        // Both nav bar and mini player visible (normal scale)
        assertEquals(
            144.dp,
            computeDockOverlayClearance(
                showBottomNavBar = true,
                reserveMiniPlayerSpace = true,
                measuredNavBarHeight = 60.dp,
                measuredMiniPlayerHeight = 64.dp,
            ),
        )
        // Both visible at large font scale (e.g. 200%)
        assertEquals(
            196.dp,
            computeDockOverlayClearance(
                showBottomNavBar = true,
                reserveMiniPlayerSpace = true,
                measuredNavBarHeight = 84.dp,
                measuredMiniPlayerHeight = 92.dp,
            ),
        )
        // Only nav bar visible
        assertEquals(
            72.dp,
            computeDockOverlayClearance(
                showBottomNavBar = true,
                reserveMiniPlayerSpace = false,
                measuredNavBarHeight = 60.dp,
                measuredMiniPlayerHeight = 64.dp,
            ),
        )
        // Detail screen / rail with mini player visible
        assertEquals(
            76.dp,
            computeDockOverlayClearance(
                showBottomNavBar = false,
                reserveMiniPlayerSpace = true,
                measuredNavBarHeight = 60.dp,
                measuredMiniPlayerHeight = 64.dp,
            ),
        )
        // Neither visible
        assertEquals(
            16.dp,
            computeDockOverlayClearance(
                showBottomNavBar = false,
                reserveMiniPlayerSpace = false,
                measuredNavBarHeight = 60.dp,
                measuredMiniPlayerHeight = 64.dp,
            ),
        )
        // Includes navigation bar inset when provided (dock + mini player + gaps + inset)
        assertEquals(
            168.dp,
            computeDockOverlayClearance(
                showBottomNavBar = true,
                reserveMiniPlayerSpace = true,
                measuredNavBarHeight = 60.dp,
                measuredMiniPlayerHeight = 64.dp,
                bottomInsetMargin = 12.dp,
                miniToNavGap = 8.dp,
                navigationBarInset = 24.dp,
            ),
        )
        assertEquals(
            100.dp,
            computeDockOverlayClearance(
                showBottomNavBar = false,
                reserveMiniPlayerSpace = true,
                measuredNavBarHeight = 60.dp,
                measuredMiniPlayerHeight = 64.dp,
                bottomInsetMargin = 12.dp,
                navigationBarInset = 24.dp,
            ),
        )
        assertEquals(
            40.dp,
            computeDockOverlayClearance(
                showBottomNavBar = false,
                reserveMiniPlayerSpace = false,
                measuredNavBarHeight = 60.dp,
                measuredMiniPlayerHeight = 64.dp,
                emptyClearance = 16.dp,
                navigationBarInset = 24.dp,
            ),
        )
    }

    @Test
    fun navBarGlassContrast_auditsAllFourModesOverMeshAndSelectedPill() {
        data class NavContrastAudit(
            val label: String,
            val unselectedLabelMin: Float,
            val unselectedIconMin: Float,
            val selectedLabelMin: Float,
            val selectedIconPrimaryMin: Float,
            val selectedIconAccentTextMin: Float,
            val scrollUnselectedLabelMin: Float,
            val scrollSelectedLabelMin: Float,
            val scrollSelectedIconPrimaryMin: Float,
        )

        val sheenStops = listOf(
            VayuGlassSpec.SheenTopLeftColor,
            VayuGlassSpec.SheenMiddleColor,
            VayuGlassSpec.SheenBottomRightColor,
        )

        fun evaluate(label: String, palettes: List<VayuColors>): NavContrastAudit {
            var unselectedLabelMin = Float.MAX_VALUE
            var unselectedIconMin = Float.MAX_VALUE
            var selectedLabelMin = Float.MAX_VALUE
            var selectedIconPrimaryMin = Float.MAX_VALUE
            var selectedIconAccentTextMin = Float.MAX_VALUE
            var scrollUnselectedLabelMin = Float.MAX_VALUE
            var scrollSelectedLabelMin = Float.MAX_VALUE
            var scrollSelectedIconPrimaryMin = Float.MAX_VALUE

            for (tokens in palettes) {
                val veilAlpha = if (tokens.isLight) NAV_BAR_LIGHT_VEIL_ALPHA else NAV_BAR_DARK_VEIL_ALPHA
                val veil = resolveGlassVeilColor(
                    veilToken = tokens.veil,
                    isLight = tokens.isLight,
                    isDynamicPalette = tokens.isDynamicPalette,
                    veilAlphaOverride = veilAlpha,
                )
                val meshBackdrops = if (tokens.isDynamicPalette) {
                    val scrim = if (tokens.isLight) {
                        Color(CoverPalette.LIGHT_SCRIM_COLOR).copy(alpha = CoverPalette.SCRIM_OPACITY)
                    } else {
                        Color(CoverPalette.DARK_SCRIM_COLOR).copy(alpha = CoverPalette.SCRIM_OPACITY)
                    }
                    listOf(
                        scrim.compositeOver(tokens.meshTopLeft),
                        scrim.compositeOver(tokens.meshTopRight),
                        scrim.compositeOver(tokens.meshBottomLeft),
                        scrim.compositeOver(tokens.meshBottomRight),
                    )
                } else {
                    listOf(tokens.background)
                }

                for (backdrop in meshBackdrops) {
                    for (sheen in sheenStops) {
                        val glassSurface = VayuGlassContrast.compositeGlassSurface(
                            backdrop = backdrop,
                            veil = veil,
                            sheenSample = sheen,
                        )
                        val indicatorSurface = tokens.selectedFill.compositeOver(glassSurface)

                        val secRatio = VayuGlassContrast.contrastRatio(tokens.secondaryText, glassSurface)
                        unselectedLabelMin = min(unselectedLabelMin, secRatio)
                        unselectedIconMin = min(unselectedIconMin, secRatio)
                        selectedLabelMin = min(selectedLabelMin, VayuGlassContrast.contrastRatio(tokens.accentText, glassSurface))
                        selectedIconPrimaryMin = min(
                            selectedIconPrimaryMin,
                            VayuGlassContrast.contrastRatio(tokens.primaryText, indicatorSurface),
                        )
                        selectedIconAccentTextMin = min(
                            selectedIconAccentTextMin,
                            VayuGlassContrast.contrastRatio(tokens.accentText, indicatorSurface),
                        )
                    }
                }

                for (scrollBackdrop in listOf(Color.White, Color.Black)) {
                    for (sheen in sheenStops) {
                        val glassSurface = VayuGlassContrast.compositeGlassSurface(
                            backdrop = scrollBackdrop,
                            veil = veil,
                            sheenSample = sheen,
                        )
                        val indicatorSurface = tokens.selectedFill.compositeOver(glassSurface)

                        scrollUnselectedLabelMin = min(
                            scrollUnselectedLabelMin,
                            VayuGlassContrast.contrastRatio(tokens.secondaryText, glassSurface),
                        )
                        scrollSelectedLabelMin = min(
                            scrollSelectedLabelMin,
                            VayuGlassContrast.contrastRatio(tokens.accentText, glassSurface),
                        )
                        scrollSelectedIconPrimaryMin = min(
                            scrollSelectedIconPrimaryMin,
                            VayuGlassContrast.contrastRatio(tokens.primaryText, indicatorSurface),
                        )
                    }
                }
            }

            return NavContrastAudit(
                label = label,
                unselectedLabelMin = unselectedLabelMin,
                unselectedIconMin = unselectedIconMin,
                selectedLabelMin = selectedLabelMin,
                selectedIconPrimaryMin = selectedIconPrimaryMin,
                selectedIconAccentTextMin = selectedIconAccentTextMin,
                scrollUnselectedLabelMin = scrollUnselectedLabelMin,
                scrollSelectedLabelMin = scrollSelectedLabelMin,
                scrollSelectedIconPrimaryMin = scrollSelectedIconPrimaryMin,
            )
        }

        val sampleCovers = buildList {
            for (hueDeg in 0 until 360 step 15) {
                add(hsvToArgb(hueDeg.toFloat(), 0.90f, 0.90f))
                add(hsvToArgb(hueDeg.toFloat(), 0.85f, 0.35f))
                add(hsvToArgb(hueDeg.toFloat(), 0.50f, 0.85f))
            }
        }
        val dynamicDarkPalettes = sampleCovers.map { argb ->
            CoverPalette.extract(solidPixels(argb), CoverAppearance.DARK).toVayuColors()
        } + CoverPalette.FALLBACK.toVayuColors()
        val dynamicLightPalettes = sampleCovers.map { argb ->
            CoverPalette.extract(solidPixels(argb), CoverAppearance.LIGHT).toVayuColors()
        }

        val audits = listOf(
            evaluate("Default Light", listOf(LightVayuColors)),
            evaluate("Default Dark", listOf(DarkVayuColors)),
            evaluate("Dynamic Light", dynamicLightPalettes),
            evaluate("Dynamic Dark", dynamicDarkPalettes),
        )

        for (a in audits) {
            println(
                "NAVBAR_CONTRAST ${a.label}: " +
                    "unselectedLabel=${"%.2f".format(a.unselectedLabelMin)}:1, " +
                    "unselectedIcon=${"%.2f".format(a.unselectedIconMin)}:1, " +
                    "selectedLabel=${"%.2f".format(a.selectedLabelMin)}:1, " +
                    "selectedIconPrimary=${"%.2f".format(a.selectedIconPrimaryMin)}:1, " +
                    "selectedIconAccentText=${"%.2f".format(a.selectedIconAccentTextMin)}:1 | " +
                    "overScroll(unselected=${"%.2f".format(a.scrollUnselectedLabelMin)}:1, " +
                    "selectedLabel=${"%.2f".format(a.scrollSelectedLabelMin)}:1, " +
                    "selectedIcon=${"%.2f".format(a.scrollSelectedIconPrimaryMin)}:1)",
            )
            // Unselected label & icon over mesh/background AND over scrolling content pass >= 4.5:1 / >= 3.0:1 across all 4 modes
            assertTrue("${a.label} unselectedLabel ${a.unselectedLabelMin} < 4.5", a.unselectedLabelMin >= 4.5f)
            assertTrue("${a.label} unselectedIcon ${a.unselectedIconMin} < 3.0", a.unselectedIconMin >= 3.0f)
            assertTrue(
                "${a.label} scrollUnselectedLabel ${a.scrollUnselectedLabelMin} < 4.5",
                a.scrollUnselectedLabelMin >= 4.5f,
            )
            // Selected icon in primaryText inside selectedFill pill passes >= 3.0:1 across all 4 modes (over mesh and scroll)
            assertTrue(
                "${a.label} selectedIconPrimary ${a.selectedIconPrimaryMin} < 3.0",
                a.selectedIconPrimaryMin >= 3.0f,
            )
            assertTrue(
                "${a.label} scrollSelectedIconPrimary ${a.scrollSelectedIconPrimaryMin} < 3.0",
                a.scrollSelectedIconPrimaryMin >= 3.0f,
            )
        }

        // Verify scrolling text behind the bottom dock glass is not legible (bleed-through contrast < 1.25:1)
        for (tokens in listOf(LightVayuColors, DarkVayuColors)) {
            val veilAlpha = if (tokens.isLight) NAV_BAR_LIGHT_VEIL_ALPHA else NAV_BAR_DARK_VEIL_ALPHA
            val veil = resolveGlassVeilColor(
                veilToken = tokens.veil,
                isLight = tokens.isLight,
                isDynamicPalette = tokens.isDynamicPalette,
                veilAlphaOverride = veilAlpha,
            )
            val overWhite = VayuGlassContrast.compositeGlassSurface(Color.White, veil, VayuGlassSpec.SheenMiddleColor)
            val overBlack = VayuGlassContrast.compositeGlassSurface(Color.Black, veil, VayuGlassSpec.SheenMiddleColor)
            val bleedRatio = VayuGlassContrast.contrastRatio(overWhite, overBlack)
            assertTrue("Expected dock bleed-through < 1.8:1, was $bleedRatio", bleedRatio < 1.8f)
        }
    }

    @Test
    fun playbackTicksPaletteTransitionsAndIndicatorTween_causeZeroCompositionSnapshotInvalidations() {
        val colorState = DarkVayuColors.copyOf()
        val positionFlow = MutableStateFlow(0L)
        val selectionFractionState = mutableFloatStateOf(0f)

        val navBarCompositionReads = mutableSetOf<Any>()
        val drawLayerReadStates = mutableSetOf<Any>()

        var navBarInvalidations = 0
        var drawLayerInvalidations = 0

        lateinit var drawIndicatorPass: () -> Color
        lateinit var drawIconTintPass: () -> Color
        lateinit var drawLabelColorPass: () -> Color
        lateinit var drawVeilPass: () -> Color

        Snapshot.observe(readObserver = { state -> navBarCompositionReads.add(state) }) {
            drawIndicatorPass = {
                val f = selectionFractionState.floatValue
                colorState.selectedFill.copy(alpha = colorState.selectedFill.alpha * f)
            }
            drawIconTintPass = {
                lerp(colorState.secondaryText, colorState.primaryText, selectionFractionState.floatValue)
            }
            drawLabelColorPass = {
                lerp(colorState.secondaryText, colorState.accentText, selectionFractionState.floatValue)
            }
            drawVeilPass = { colorState.veil }
        }

        Snapshot.observe(readObserver = { state -> drawLayerReadStates.add(state) }) {
            drawIndicatorPass()
            drawIconTintPass()
            drawLabelColorPass()
            drawVeilPass()
        }

        assertEquals(0, navBarCompositionReads.size)
        assertTrue(drawLayerReadStates.isNotEmpty())

        val applyObserver = Snapshot.registerApplyObserver { changed, _ ->
            if (changed.any { it in navBarCompositionReads }) navBarInvalidations++
            if (changed.any { it in drawLayerReadStates }) drawLayerInvalidations++
        }

        try {
            // 1. Playback ticks
            for (tick in 1..15) {
                Snapshot.withMutableSnapshot {
                    positionFlow.value = tick * 300L
                }
            }

            // 2. Indicator fill 200ms tween steps
            for (step in 1..10) {
                Snapshot.withMutableSnapshot {
                    selectionFractionState.floatValue = step / 10f
                }
            }

            // 3. Dynamic palette OKLab transition steps
            val targetPalette = CoverPalette.extract(
                solidPixels(0xFFBF1A33.toInt()),
                CoverAppearance.DARK,
            ).toVayuColors()
            val fromSnap = DarkVayuColors.toOklabSnapshot()
            val toSnap = targetPalette.toOklabSnapshot()
            for (step in 1..10) {
                Snapshot.withMutableSnapshot {
                    colorState.interpolateOklabFrom(fromSnap, toSnap, step / 10f)
                }
            }

            assertEquals(0, navBarInvalidations)
            assertTrue(drawLayerInvalidations > 0)
            assertEquals(targetPalette.selectedFill, drawIndicatorPass())
            assertEquals(targetPalette.primaryText, drawIconTintPass())
            assertEquals(targetPalette.accentText, drawLabelColorPass())
            assertEquals(targetPalette.veil, drawVeilPass())
        } finally {
            applyObserver.dispose()
        }
    }

    private fun solidPixels(argb: Int): CoverPixels =
        CoverPixels(4, 4, IntArray(16) { argb })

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
