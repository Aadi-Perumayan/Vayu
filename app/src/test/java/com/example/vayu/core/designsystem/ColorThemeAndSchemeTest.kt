package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.vayu.core.model.ColorTheme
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

class ColorThemeAndSchemeTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun colorTheme_parseValidRemovedAndUnknownValues() {
        assertEquals(ColorTheme.DEFAULT, ColorTheme.fromStoredValue(null))
        assertEquals(ColorTheme.DEFAULT, ColorTheme.fromStoredValue(""))
        assertEquals(ColorTheme.WALLPAPER, ColorTheme.fromStoredValue("UNKNOWN_THEME"))
        assertEquals(ColorTheme.WALLPAPER, ColorTheme.fromStoredValue("WALLPAPER"))
        assertEquals(ColorTheme.CLASSIC, ColorTheme.fromStoredValue("CLASSIC"))
        assertEquals(ColorTheme.WALLPAPER, ColorTheme.fromStoredValue("OLD_PRESET_1"))
        assertEquals(ColorTheme.WALLPAPER, ColorTheme.fromStoredValue("OLD_PRESET_2"))
        assertEquals(ColorTheme.WALLPAPER, ColorTheme.fromStoredValue("REMOVED_THEME"))
    }

    @Test
    fun colorTheme_persistsAndFallsBackInDataStore() = runBlocking {
        val file = File(tempFolder.root, "color_theme_prefs.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { file })
        val prefs = AppPreferencesDataStore(dataStore)

        assertEquals(ColorTheme.WALLPAPER, prefs.colorTheme.first())

        prefs.setColorTheme(ColorTheme.CLASSIC)
        assertEquals(ColorTheme.CLASSIC, prefs.colorTheme.first())

        dataStore.edit { mutable ->
            mutable[stringPreferencesKey("color_theme")] = "INVALID_VALUE"
        }
        assertEquals(ColorTheme.WALLPAPER, prefs.colorTheme.first())

        dataStore.edit { mutable ->
            mutable[stringPreferencesKey("color_theme")] = "REMOVED_THEME"
        }
        assertEquals(ColorTheme.WALLPAPER, prefs.colorTheme.first())
    }

    @Test
    fun resolveBaseColorScheme_usesDynamicWallpaperAndFallsBackWhenUnavailable() {
        val dynamicScheme = DarkVayuColors.toMaterialColorScheme()
        val (classicDynamic, isClassicFallback) = resolveBaseColorScheme(
            colorTheme = ColorTheme.CLASSIC,
            isDark = true,
            dynamicSchemeProvider = { dynamicScheme },
        )
        assertFalse(isClassicFallback)
        assertEquals(dynamicScheme, classicDynamic)

        val (fallbackDark, isFallbackClassicDark) = resolveBaseColorScheme(
            colorTheme = ColorTheme.WALLPAPER,
            isDark = true,
            dynamicSchemeProvider = { null },
        )
        assertTrue(isFallbackClassicDark)
        assertEquals(DarkVayuColors, fallbackDark.toVayuColors(isLight = false, isClassic = true))
    }

    @Test
    fun amoledDark_overridesBackgroundAndSurfacesOnRemainingColorThemes() {
        for (theme in ColorTheme.entries) {
            val (scheme, isClassic) = resolveBaseColorScheme(
                colorTheme = theme,
                isDark = true,
                dynamicSchemeProvider = { null },
            )
            val darkColors = scheme.toVayuColors(isLight = false, isClassic = isClassic)
            val amoled = darkColors.withAmoledBlack()
            assertEquals(Color.Black, amoled.background)
            assertEquals(AmoledSurfaceColors.PrimarySurface, amoled.primarySurface)
            assertEquals(AmoledSurfaceColors.SecondarySurface, amoled.secondarySurface)
            assertTrue(amoled.isAmoledBlack)
            assertEquals(darkColors.accent, amoled.accent)
        }
    }

    @Test
    fun buildThemeTintColorSample_isNonNeutralAndUsesThreeThemeContainers() {
        val p = Color(0xFF112233)
        val s = Color(0xFF445566)
        val t = Color(0xFF778899)
        val sample = buildThemeTintColorSample(p, s, t)
        assertFalse(sample.isNeutral)
        assertEquals(3, sample.zoneColors.size)
        assertEquals(0xFF112233.toInt(), sample.zoneColors[0].argb)
        assertEquals(0xFF445566.toInt(), sample.zoneColors[1].argb)
        assertEquals(0xFF778899.toInt(), sample.zoneColors[2].argb)
    }
}
