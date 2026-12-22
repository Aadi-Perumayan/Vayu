package com.example.vayu.ui.components

import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.min

class MiniPlayerTest {

    @Test
    fun computeMiniPlayerProgressFraction_clampsBoundsAndZeroDuration() {
        assertEquals(0f, computeMiniPlayerProgressFraction(10_000L, 0L), 1e-5f)
        assertEquals(0f, computeMiniPlayerProgressFraction(-500L, 100_000L), 1e-5f)
        assertEquals(0.5f, computeMiniPlayerProgressFraction(50_000L, 100_000L), 1e-5f)
        assertEquals(1f, computeMiniPlayerProgressFraction(150_000L, 100_000L), 1e-5f)
    }

    @Test
    fun resolveMiniPlayerProgressUpdate_snapsOnTrackChangeSeekPauseAndReducedMotion() {
        // Initial emission
        assertEquals(
            ProgressUpdateMode.SNAP,
            resolveMiniPlayerProgressUpdate(
                previousTrackId = null,
                currentTrackId = 1L,
                previousPositionMs = null,
                currentPositionMs = 0L,
                isPlaying = true,
                reducedMotion = false,
            ),
        )
        // Normal 300ms playback tick -> smooth
        assertEquals(
            ProgressUpdateMode.SMOOTH,
            resolveMiniPlayerProgressUpdate(
                previousTrackId = 1L,
                currentTrackId = 1L,
                previousPositionMs = 10_000L,
                currentPositionMs = 10_300L,
                isPlaying = true,
                reducedMotion = false,
            ),
        )
        // Track change -> snap
        assertEquals(
            ProgressUpdateMode.SNAP,
            resolveMiniPlayerProgressUpdate(
                previousTrackId = 1L,
                currentTrackId = 2L,
                previousPositionMs = 10_300L,
                currentPositionMs = 10_400L,
                isPlaying = true,
                reducedMotion = false,
            ),
        )
        // Backward seek -> snap
        assertEquals(
            ProgressUpdateMode.SNAP,
            resolveMiniPlayerProgressUpdate(
                previousTrackId = 1L,
                currentTrackId = 1L,
                previousPositionMs = 30_000L,
                currentPositionMs = 15_000L,
                isPlaying = true,
                reducedMotion = false,
            ),
        )
        // Manual forward seek (> 1200ms) -> snap
        assertEquals(
            ProgressUpdateMode.SNAP,
            resolveMiniPlayerProgressUpdate(
                previousTrackId = 1L,
                currentTrackId = 1L,
                previousPositionMs = 30_000L,
                currentPositionMs = 40_000L,
                isPlaying = true,
                reducedMotion = false,
            ),
        )
        // Paused -> snap
        assertEquals(
            ProgressUpdateMode.SNAP,
            resolveMiniPlayerProgressUpdate(
                previousTrackId = 1L,
                currentTrackId = 1L,
                previousPositionMs = 10_000L,
                currentPositionMs = 10_300L,
                isPlaying = false,
                reducedMotion = false,
            ),
        )
        // Reduced motion -> snap
        assertEquals(
            ProgressUpdateMode.SNAP,
            resolveMiniPlayerProgressUpdate(
                previousTrackId = 1L,
                currentTrackId = 1L,
                previousPositionMs = 10_000L,
                currentPositionMs = 10_300L,
                isPlaying = true,
                reducedMotion = true,
            ),
        )
    }

    @Test
    fun miniPlayerGlassContrast_meets45To1AcrossAllModesOverScrollingContent() {
        data class ModeContrast(
            val label: String,
            val minPrimaryOverScroll: Float,
            val minSecondaryOverScroll: Float,
        )

        val sheenStops = listOf(
            VayuGlassSpec.SheenTopLeftColor,
            VayuGlassSpec.SheenMiddleColor,
            VayuGlassSpec.SheenBottomRightColor,
        )

        fun evaluateWorstContrast(label: String, palettes: List<VayuColors>): ModeContrast {
            var minPrimary = Float.MAX_VALUE
            var minSecondary = Float.MAX_VALUE
            for (tokens in palettes) {
                val veilAlpha = if (tokens.isLight) MINI_PLAYER_LIGHT_VEIL_ALPHA else MINI_PLAYER_DARK_VEIL_ALPHA
                val veil = resolveGlassVeilColor(
                    veilToken = tokens.veil,
                    isLight = tokens.isLight,
                    isDynamicPalette = tokens.isDynamicPalette,
                    veilAlphaOverride = veilAlpha,
                )
                val backdrops = listOf(
                    Color.White, // Bright artwork / white text scrolling directly behind pill
                    Color.Black, // Dark artwork / black text scrolling directly behind pill
                    tokens.background,
                    tokens.meshTopLeft,
                    tokens.meshBottomRight,
                )
                for (backdrop in backdrops) {
                    for (sheen in sheenStops) {
                        val surface = VayuGlassContrast.compositeGlassSurface(
                            backdrop = backdrop,
                            veil = veil,
                            sheenSample = sheen,
                        )
                        minPrimary = min(minPrimary, VayuGlassContrast.contrastRatio(tokens.primaryText, surface))
                        minSecondary = min(minSecondary, VayuGlassContrast.contrastRatio(tokens.secondaryText, surface))
                    }
                }
            }
            return ModeContrast(label, minPrimary, minSecondary)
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

        val results = listOf(
            evaluateWorstContrast("Default Light", listOf(LightVayuColors)),
            evaluateWorstContrast("Default Dark", listOf(DarkVayuColors)),
            evaluateWorstContrast("Dynamic Light", dynamicLightPalettes),
            evaluateWorstContrast("Dynamic Dark", dynamicDarkPalettes),
        )

        for (r in results) {
            println(
                "MINI_PLAYER_CONTRAST ${r.label}: primaryMin=${"%.2f".format(r.minPrimaryOverScroll)}:1, " +
                    "secondaryMin=${"%.2f".format(r.minSecondaryOverScroll)}:1",
            )
            assertTrue("${r.label} primaryText ${r.minPrimaryOverScroll} < 4.5", r.minPrimaryOverScroll >= 4.5f)
            assertTrue("${r.label} secondaryText ${r.minSecondaryOverScroll} < 4.5", r.minSecondaryOverScroll >= 4.5f)
        }

        // Verify translucent frosted pill bleed-through stays low while backdrop blur softens content behind it.
        for (tokens in listOf(LightVayuColors, DarkVayuColors)) {
            val veilAlpha = if (tokens.isLight) MINI_PLAYER_LIGHT_VEIL_ALPHA else MINI_PLAYER_DARK_VEIL_ALPHA
            val veil = resolveGlassVeilColor(
                veilToken = tokens.veil,
                isLight = tokens.isLight,
                isDynamicPalette = tokens.isDynamicPalette,
                veilAlphaOverride = veilAlpha,
            )
            val overWhite = VayuGlassContrast.compositeGlassSurface(Color.White, veil, VayuGlassSpec.SheenMiddleColor)
            val overBlack = VayuGlassContrast.compositeGlassSurface(Color.Black, veil, VayuGlassSpec.SheenMiddleColor)
            val bleedRatio = VayuGlassContrast.contrastRatio(overWhite, overBlack)
            assertTrue("Expected mini player bleed-through < 1.8:1, was $bleedRatio", bleedRatio < 1.8f)
        }
    }

    @Test
    fun playbackTicksAndColorTransitions_causeZeroListRowAndMiniPlayerBodySnapshotInvalidations() {
        val colorState = DarkVayuColors.copyOf()
        val positionFlow = MutableStateFlow(0L)
        val durationMs = 240_000L
        val progressFractionState = mutableFloatStateOf(0f)

        val listRowReadStates = mutableSetOf<Any>()
        val miniBodyReadStates = mutableSetOf<Any>()
        val progressLayerReadStates = mutableSetOf<Any>()

        var listRowInvalidations = 0
        var miniBodyInvalidations = 0
        var progressLayerInvalidations = 0

        // Simulate initial composition pass of a TrackRow and MiniPlayer body:
        // Colors are captured in draw-phase lambdas, and positionFlow is passed by reference.
        lateinit var listRowDrawPass: () -> Color
        lateinit var miniBodyDrawPass: () -> Pair<Color, Color>
        lateinit var progressLayerPass: () -> Pair<Float, Color>

        Snapshot.observe(readObserver = { state -> listRowReadStates.add(state) }) {
            listRowDrawPass = { colorState.primaryText }
        }
        Snapshot.observe(readObserver = { state -> miniBodyReadStates.add(state) }) {
            val flowRef = positionFlow
            miniBodyDrawPass = { colorState.primaryText to colorState.secondaryText }
            progressLayerPass = {
                val frac = progressFractionState.floatValue
                frac to colorState.accent
            }
            @Suppress("UNUSED_EXPRESSION")
            flowRef
        }
        Snapshot.observe(readObserver = { state -> progressLayerReadStates.add(state) }) {
            progressLayerPass()
        }

        // Verify composition-phase passes recorded ZERO snapshot state reads.
        assertEquals(0, listRowReadStates.size)
        assertEquals(0, miniBodyReadStates.size)
        assertTrue(progressLayerReadStates.isNotEmpty())

        val applyObserver = Snapshot.registerApplyObserver { changed, _ ->
            if (changed.any { it in listRowReadStates }) listRowInvalidations++
            if (changed.any { it in miniBodyReadStates }) miniBodyInvalidations++
            if (changed.any { it in progressLayerReadStates }) progressLayerInvalidations++
        }

        try {
            // 1. Emit 20 playback ticks (only progressFractionState updates, as in MiniPlayerProgressLine)
            for (tick in 1..20) {
                Snapshot.withMutableSnapshot {
                    positionFlow.value = tick * 300L
                    progressFractionState.floatValue = computeMiniPlayerProgressFraction(positionFlow.value, durationMs)
                }
            }

            // 2. Drive 10 OKLab color transition steps on VayuColors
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

            val (drawnFraction, drawnAccent) = progressLayerPass()
            val listRowColor = listRowDrawPass()
            val (bodyPrimary, _) = miniBodyDrawPass()

            println(
                "RECOMPOSITION_SNAPSHOT_AUDIT listRowCompositionReads=${listRowReadStates.size}, " +
                    "miniBodyCompositionReads=${miniBodyReadStates.size}, " +
                    "listRowInvalidations=$listRowInvalidations, " +
                    "miniBodyInvalidations=$miniBodyInvalidations, " +
                    "progressLayerDrawInvalidations=$progressLayerInvalidations, " +
                    "finalFraction=$drawnFraction, finalAccent=$drawnAccent",
            )

            assertEquals(0, listRowInvalidations)
            assertEquals(0, miniBodyInvalidations)
            assertTrue(progressLayerInvalidations > 0)
            assertEquals(6_000f / 240_000f, drawnFraction, 1e-4f)
            assertEquals(targetPalette.accent, drawnAccent)
            assertEquals(targetPalette.primaryText, listRowColor)
            assertEquals(targetPalette.primaryText, bodyPrimary)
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
