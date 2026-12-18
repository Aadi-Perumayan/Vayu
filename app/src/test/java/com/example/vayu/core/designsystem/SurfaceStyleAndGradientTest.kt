package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.vayu.core.model.CoverGradientStrength
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.palette.CoverColorSample
import com.example.vayu.core.palette.CoverCorner
import com.example.vayu.core.palette.CoverZonePosition
import com.example.vayu.core.palette.ZoneColorSample
import com.example.vayu.data.preferences.AppPreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SurfaceStyleAndGradientTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun surfaceStyle_parseValidAndUnknownFallbackToGlass() {
        assertEquals(SurfaceStyle.GLASS, SurfaceStyle.fromStoredValue(null))
        assertEquals(SurfaceStyle.GLASS, SurfaceStyle.fromStoredValue(""))
        assertEquals(SurfaceStyle.GLASS, SurfaceStyle.fromStoredValue("UNKNOWN"))
        assertEquals(SurfaceStyle.GLASS, SurfaceStyle.fromStoredValue("GLASS"))
        assertEquals(SurfaceStyle.FLAT, SurfaceStyle.fromStoredValue("FLAT"))
    }

    @Test
    fun surfaceStyle_persistsAndFallsBackInDataStore() = runBlocking {
        val file = File(tempFolder.root, "surface_style_prefs.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { file })
        val prefs = AppPreferencesDataStore(dataStore)

        assertEquals(SurfaceStyle.GLASS, prefs.surfaceStyle.first())

        prefs.setSurfaceStyle(SurfaceStyle.FLAT)
        assertEquals(SurfaceStyle.FLAT, prefs.surfaceStyle.first())

        dataStore.edit { mutable ->
            mutable[stringPreferencesKey("surface_style")] = "BAD_VALUE"
        }
        assertEquals(SurfaceStyle.GLASS, prefs.surfaceStyle.first())
    }

    @Test
    fun decorativeGradientsEnabled_allCombinationsOfSurfaceStyleGradientAndAmoled() {
        for (amoled in listOf(false, true)) {
            for (style in SurfaceStyle.entries) {
                for (coverGradientEnabled in listOf(false, true)) {
                    val base = DarkVayuColors.let { if (amoled) it.withAmoledBlack() else it }
                    val themed = if (style == SurfaceStyle.FLAT) base.withFlatSurfaceStyle() else base

                    assertEquals(amoled, themed.isAmoledBlack)

                    val expected = style != SurfaceStyle.FLAT && coverGradientEnabled
                    assertEquals(
                        "Failed for style=$style, coverGradientEnabled=$coverGradientEnabled, amoled=$amoled",
                        expected,
                        decorativeGradientsEnabled(
                            coverGradientEnabled = coverGradientEnabled,
                            surfaceStyle = style,
                        ),
                    )
                }
            }
        }
    }

    @Test
    fun withFlatSurfaceStyle_usesOpaqueFillsAndRemovesGlow() {
        val flatLight = LightVayuColors.withFlatSurfaceStyle()
        assertEquals(1f, flatLight.glassSurface.alpha, 0.001f)
        assertEquals(1f, flatLight.veil.alpha, 0.001f)
        assertEquals(Color.Transparent, flatLight.glow)

        val flatAmoledDark = DarkVayuColors.withAmoledBlack().withFlatSurfaceStyle()
        assertEquals(AmoledSurfaceColors.PrimarySurface, flatAmoledDark.glassSurface)
        assertEquals(AmoledSurfaceColors.SecondarySurface, flatAmoledDark.veil)
        assertEquals(Color.Transparent, flatAmoledDark.glow)
        assertTrue(flatAmoledDark.isAmoledBlack)
        assertFalse(flatAmoledDark.isLight)
    }

    @Test
    fun amoledGlass_preservesVisibleCoverGradientAndMeshWithContrastAndSmoothZeroFade() {
        assertTrue(decorativeGradientsEnabled(coverGradientEnabled = true, surfaceStyle = SurfaceStyle.GLASS))
        assertTrue(shouldRenderDynamicMesh(isDynamicMeshActive = true, surfaceStyle = SurfaceStyle.GLASS))
        assertFalse(decorativeGradientsEnabled(coverGradientEnabled = true, surfaceStyle = SurfaceStyle.FLAT))
        assertFalse(shouldRenderDynamicMesh(isDynamicMeshActive = true, surfaceStyle = SurfaceStyle.FLAT))

        val sample = CoverColorSample(
            zoneColors = listOf(
                ZoneColorSample(0xFF2855C8.toInt(), CoverZonePosition.TOP_LEFT),
                ZoneColorSample(0xFFE6397A.toInt(), CoverZonePosition.TOP_RIGHT),
                ZoneColorSample(0xFFF2B705.toInt(), CoverZonePosition.BOTTOM_LEFT),
            ),
            brightestCorner = CoverCorner.TOP_RIGHT,
            isNeutral = false,
        )
        val amoledDynamicStops = resolveCoverGradientColorsFromSample(
            enabled = true,
            dynamicArtworkEnabled = true,
            isDarkAppearance = true,
            colorSample = sample,
            strength = CoverGradientStrength.VIVID,
            isAmoledBlack = true,
        )!!
        assertEquals(CoverGradientSpec.DYNAMIC_AMOLED_DARK_TOP_ALPHA, amoledDynamicStops.primary.alpha, 1e-3f)
        val builtStops = buildCoverGradientStops(amoledDynamicStops)
        assertEquals(0f, builtStops.last().second.alpha, 1e-5f)

        val amoledTheme = DarkVayuColors.withAmoledBlack()
        val topBackdrop = amoledDynamicStops.primary.compositeOver(amoledTheme.background)
        assertTrue(VayuGlassContrast.contrastRatio(amoledTheme.primaryText, topBackdrop) >= 4.5f)
        assertTrue(VayuGlassContrast.contrastRatio(amoledTheme.secondaryText, topBackdrop) >= 4.5f)
    }
}
