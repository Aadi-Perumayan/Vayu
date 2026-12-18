package com.example.vayu.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.vayu.core.model.ColorTheme
import com.example.vayu.core.model.isTintCoversWithThemeEnabled
import com.example.vayu.data.preferences.AppPreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ColorThemeAndSchemeTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun colorTheme_parseValidAndUnknownValuesFallBackToWallpaper() {
        assertEquals(ColorTheme.WALLPAPER, ColorTheme.fromStoredValue(null))
        assertEquals(ColorTheme.WALLPAPER, ColorTheme.fromStoredValue(""))
        assertEquals(ColorTheme.WALLPAPER, ColorTheme.fromStoredValue("UNKNOWN_THEME"))
        assertEquals(ColorTheme.WALLPAPER, ColorTheme.fromStoredValue("WALLPAPER"))
        assertEquals(ColorTheme.CLASSIC, ColorTheme.fromStoredValue("CLASSIC"))
        assertEquals(ColorTheme.ACCENT_BLUE, ColorTheme.fromStoredValue("ACCENT_BLUE"))
        assertEquals(ColorTheme.ACCENT_GREEN, ColorTheme.fromStoredValue("ACCENT_GREEN"))
        assertEquals(ColorTheme.ACCENT_PURPLE, ColorTheme.fromStoredValue("ACCENT_PURPLE"))
        assertEquals(ColorTheme.ACCENT_RED, ColorTheme.fromStoredValue("ACCENT_RED"))
        assertEquals(ColorTheme.ACCENT_ORANGE, ColorTheme.fromStoredValue("ACCENT_ORANGE"))
        assertEquals(ColorTheme.ACCENT_TEAL, ColorTheme.fromStoredValue("ACCENT_TEAL"))
    }

    @Test
    fun colorThemeAndTintSwitch_persistAndFallbackInDataStore() = runBlocking {
        val file = File(tempFolder.root, "color_theme_prefs.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(produceFile = { file })
        val prefs = AppPreferencesDataStore(dataStore)

        assertEquals(ColorTheme.WALLPAPER, prefs.colorTheme.first())
        assertFalse(prefs.tintCoversWithTheme.first())

        prefs.setColorTheme(ColorTheme.ACCENT_PURPLE)
        prefs.setTintCoversWithTheme(true)
        assertEquals(ColorTheme.ACCENT_PURPLE, prefs.colorTheme.first())
        assertTrue(prefs.tintCoversWithTheme.first())

        dataStore.edit { mutable ->
            mutable[stringPreferencesKey("color_theme")] = "INVALID_VALUE"
        }
        assertEquals(ColorTheme.WALLPAPER, prefs.colorTheme.first())
    }

    @Test
    fun tintCoversWithTheme_isEnabledOnlyWhenColorThemeIsWallpaper() {
        assertTrue(isTintCoversWithThemeEnabled(ColorTheme.WALLPAPER))
        for (theme in ColorTheme.entries) {
            if (theme != ColorTheme.WALLPAPER) {
                assertFalse(
                    "Expected tintCoversWithTheme disabled for $theme",
                    isTintCoversWithThemeEnabled(theme),
                )
            }
        }
    }

    @Test
    fun resolveBaseColorScheme_classicUnchangedAndWallpaperFallbackToClassicWhenUnavailable() {
        val (classicLight, isClassicLight) = resolveBaseColorScheme(
            colorTheme = ColorTheme.CLASSIC,
            isDark = false,
            dynamicSchemeProvider = { null },
        )
        assertTrue(isClassicLight)
        assertEquals(LightVayuColors, classicLight.toVayuColors(isLight = true, isClassic = true))

        val (fallbackDark, isFallbackClassicDark) = resolveBaseColorScheme(
            colorTheme = ColorTheme.WALLPAPER,
            isDark = true,
            dynamicSchemeProvider = { null },
        )
        assertTrue(isFallbackClassicDark)
        assertEquals(DarkVayuColors, fallbackDark.toVayuColors(isLight = false, isClassic = true))
    }

    @Test
    fun allSixAccentSeeds_meetBodyTextAndButtonContrastInLightAndDark() {
        assertEquals(6, ColorTheme.ACCENT_SWATCHES.size)

        for (theme in ColorTheme.ACCENT_SWATCHES) {
            val seedArgb = theme.seedArgb
            assertNotNull("Seed must be present for $theme", seedArgb)
            val seed = Color(seedArgb!!)

            for (isDark in listOf(false, true)) {
                val scheme = buildAccentColorScheme(seed = seed, isDark = isDark)
                val surfaces = listOf(
                    scheme.background,
                    scheme.surface,
                    scheme.surfaceContainerLowest,
                    scheme.surfaceContainerLow,
                    scheme.surfaceContainer,
                    scheme.surfaceContainerHigh,
                    scheme.surfaceContainerHighest,
                )

                for ((surfaceIdx, surface) in surfaces.withIndex()) {
                    val bodyContrast = VayuGlassContrast.contrastRatio(scheme.onBackground, surface)
                    assertTrue(
                        "$theme isDark=$isDark surface[$surfaceIdx] onBackground contrast $bodyContrast < 4.5",
                        bodyContrast >= 4.5f,
                    )
                    val supportingContrast = VayuGlassContrast.contrastRatio(scheme.onSurfaceVariant, surface)
                    assertTrue(
                        "$theme isDark=$isDark surface[$surfaceIdx] onSurfaceVariant contrast $supportingContrast < 4.5",
                        supportingContrast >= 4.5f,
                    )
                }

                val primaryBtnContrast = VayuGlassContrast.contrastRatio(scheme.onPrimary, scheme.primary)
                assertTrue(
                    "$theme isDark=$isDark primary button label contrast $primaryBtnContrast < 4.5",
                    primaryBtnContrast >= 4.5f,
                )

                val containerBtnContrast = VayuGlassContrast.contrastRatio(
                    scheme.onPrimaryContainer,
                    scheme.primaryContainer,
                )
                assertTrue(
                    "$theme isDark=$isDark primaryContainer label contrast $containerBtnContrast < 4.5",
                    containerBtnContrast >= 4.5f,
                )

                val vayuColors = scheme.toVayuColors(isLight = !isDark, isClassic = false)
                assertTrue(
                    "$theme isDark=$isDark VayuColors primaryText on background < 4.5",
                    VayuGlassContrast.contrastRatio(vayuColors.primaryText, vayuColors.background) >= 4.5f,
                )
                assertTrue(
                    "$theme isDark=$isDark VayuColors secondaryText on primarySurface < 4.5",
                    VayuGlassContrast.contrastRatio(vayuColors.secondaryText, vayuColors.primarySurface) >= 4.5f,
                )
                assertTrue(
                    "$theme isDark=$isDark VayuColors onAccent on accent < 4.5",
                    VayuGlassContrast.contrastRatio(vayuColors.onAccent, vayuColors.accent) >= 4.5f,
                )
                assertTrue(
                    "$theme isDark=$isDark VayuColors accentText on primarySurface < 4.5",
                    VayuGlassContrast.contrastRatio(vayuColors.accentText, vayuColors.primarySurface) >= 4.5f,
                )
            }
        }
    }

    @Test
    fun amoledDark_overridesBackgroundAndSurfacesOnAnyColorTheme() {
        for (theme in ColorTheme.ACCENT_SWATCHES + ColorTheme.CLASSIC) {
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
