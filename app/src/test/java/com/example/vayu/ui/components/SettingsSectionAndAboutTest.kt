package com.example.vayu.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSectionAndAboutTest {

    @Test
    fun resolvePaletteTweakAvailability_enablesOnlyWithDynamicArtwork() {
        val enabledState = resolvePaletteTweakAvailability(dynamicArtworkEnabled = true)
        assertTrue(enabledState.enabled)
        assertNull(enabledState.disabledDescription)

        val disabledState = resolvePaletteTweakAvailability(dynamicArtworkEnabled = false)
        assertFalse(disabledState.enabled)
        assertEquals("Available with Dynamic artwork", disabledState.disabledDescription)
    }

    @Test
    fun formatAppVersionDisplay_formatsRuntimeVersionOrFallback() {
        assertEquals("Version 1.0", formatAppVersionDisplay("1.0"))
        assertEquals("Version 2.4.1-beta", formatAppVersionDisplay(" 2.4.1-beta "))
        assertEquals("Version unavailable", formatAppVersionDisplay(null))
        assertEquals("Version unavailable", formatAppVersionDisplay("   "))
    }

    @Test
    fun normalizeGitHubRemoteUrl_handlesSshHttpsGitSuffixCredentialsAndEmpty() {
        assertEquals(
            "https://github.com/Aadi-Perumayan/Vayu",
            normalizeGitHubRemoteUrl("git@github.com:Aadi-Perumayan/Vayu.git"),
        )
        assertEquals(
            "https://github.com/Aadi-Perumayan/Vayu",
            normalizeGitHubRemoteUrl("ssh://git@github.com/Aadi-Perumayan/Vayu.git"),
        )
        assertEquals(
            "https://github.com/Aadi-Perumayan/Vayu",
            normalizeGitHubRemoteUrl("https://github.com/Aadi-Perumayan/Vayu.git"),
        )
        assertEquals(
            "https://github.com/Aadi-Perumayan/Vayu",
            normalizeGitHubRemoteUrl("https://github.com/Aadi-Perumayan/Vayu"),
        )
        assertEquals(
            "https://github.com/Aadi-Perumayan/Vayu",
            normalizeGitHubRemoteUrl("https://user:secret@github.com/Aadi-Perumayan/Vayu.git/"),
        )
        assertNull(normalizeGitHubRemoteUrl(null))
        assertNull(normalizeGitHubRemoteUrl(""))
        assertNull(normalizeGitHubRemoteUrl("   "))
        assertNull(normalizeGitHubRemoteUrl("not-a-url"))
    }

    @Test
    fun buildVisibleSettingsSections_skipsEmptySectionsAndEnforcesFixedOrder() {
        val sections = listOf(
            SettingsSectionSpec(SettingsSectionId.DANGER_ZONE, listOf("clear_cache")),
            SettingsSectionSpec(SettingsSectionId.OTHER, emptyList()),
            SettingsSectionSpec(SettingsSectionId.ABOUT, listOf("version")),
            SettingsSectionSpec(SettingsSectionId.PLAYBACK, listOf("resume")),
            SettingsSectionSpec(SettingsSectionId.LYRICS, emptyList()),
            SettingsSectionSpec(SettingsSectionId.APPEARANCE, listOf("theme")),
            SettingsSectionSpec(SettingsSectionId.HOME_LAYOUT, listOf("home_layout")),
            SettingsSectionSpec(SettingsSectionId.LIBRARY, listOf("scope")),
        )

        val visible = buildVisibleSettingsSections(sections)

        assertEquals(
            listOf(
                SettingsSectionId.APPEARANCE,
                SettingsSectionId.HOME_LAYOUT,
                SettingsSectionId.LIBRARY,
                SettingsSectionId.PLAYBACK,
                SettingsSectionId.ABOUT,
                SettingsSectionId.DANGER_ZONE,
            ),
            visible.map { it.id },
        )
    }
}
