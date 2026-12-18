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
            SettingsSectionSpec(SettingsSectionId.ABOUT, listOf("version")),
            SettingsSectionSpec(SettingsSectionId.DANGER_ZONE, listOf("clear_cache")),
            SettingsSectionSpec(SettingsSectionId.OTHER, emptyList()),
            SettingsSectionSpec(SettingsSectionId.LISTENING_HISTORY, listOf("record_history")),
            SettingsSectionSpec(SettingsSectionId.PLAYBACK, listOf("resume")),
            SettingsSectionSpec(SettingsSectionId.LYRICS, emptyList()),
            SettingsSectionSpec(SettingsSectionId.APPEARANCE, listOf("theme")),
            SettingsSectionSpec(SettingsSectionId.LIBRARY, listOf("scope")),
        )

        val visible = buildVisibleSettingsSections(sections)

        assertEquals(
            listOf(
                SettingsSectionId.APPEARANCE,
                SettingsSectionId.LIBRARY,
                SettingsSectionId.PLAYBACK,
                SettingsSectionId.LISTENING_HISTORY,
                SettingsSectionId.DANGER_ZONE,
                SettingsSectionId.ABOUT,
            ),
            visible.map { it.id },
        )
    }

    private data class FakeSearchEntry(
        override val title: String,
        override val subtitle: String? = null,
        override val keywords: List<String> = emptyList(),
    ) : SettingsSearchable

    @Test
    fun filterSettingsSections_matchesTitleSubtitleAndKeywordsCaseInsensitively() {
        val sections = listOf(
            SettingsSectionSpec(
                SettingsSectionId.APPEARANCE,
                listOf(
                    FakeSearchEntry("Theme", "Choose light or dark", listOf("AMOLED", "black")),
                    FakeSearchEntry("Artwork", "Dynamic cover tint"),
                ),
            ),
            SettingsSectionSpec(
                SettingsSectionId.ABOUT,
                listOf(
                    FakeSearchEntry("Version", "1.0 FLAC"),
                ),
            ),
        )

        val byKeyword = filterSettingsSections(sections, "amoled")
        assertEquals(listOf(SettingsSectionId.APPEARANCE), byKeyword.map { it.id })
        assertEquals(listOf("Theme"), byKeyword.single().items.map { it.title })

        val bySubtitle = filterSettingsSections(sections, "FLAC")
        assertEquals(listOf(SettingsSectionId.ABOUT), bySubtitle.map { it.id })
        assertEquals(listOf("Version"), bySubtitle.single().items.map { it.title })

        val empty = filterSettingsSections(sections, "nonexistent")
        assertTrue(empty.isEmpty())
    }

    @Test
    fun filterSettingsSections_matchesHomeLayoutInAppearanceAndExperimentalInDangerZone() {
        val sections = listOf(
            SettingsSectionSpec(
                SettingsSectionId.APPEARANCE,
                listOf(
                    FakeSearchEntry("Theme", "Choose light or dark"),
                    FakeSearchEntry("Home layout", "Drag to reorder", listOf("home", "reorder")),
                ),
            ),
            SettingsSectionSpec(
                SettingsSectionId.DANGER_ZONE,
                listOf(
                    FakeSearchEntry("Clear artwork cache", "Free cached covers"),
                    FakeSearchEntry("Monthly statistics", "Wrapped summary", listOf("experimental", "monthly")),
                ),
            ),
            SettingsSectionSpec(
                SettingsSectionId.ABOUT,
                listOf(FakeSearchEntry("Vayu", "Version 1.0")),
            ),
        )

        val homeMatch = filterSettingsSections(sections, "reorder")
        assertEquals(listOf(SettingsSectionId.APPEARANCE), homeMatch.map { it.id })
        assertEquals(listOf("Home layout"), homeMatch.single().items.map { it.title })

        val experimentalMatch = filterSettingsSections(sections, "experimental")
        assertEquals(listOf(SettingsSectionId.DANGER_ZONE), experimentalMatch.map { it.id })
        assertEquals(listOf("Monthly statistics"), experimentalMatch.single().items.map { it.title })

        val expandedForExperimental = resolveEffectiveExpandedSections(
            userExpanded = emptySet(),
            visibleSections = experimentalMatch,
            query = "experimental",
        )
        assertEquals(setOf(SettingsSectionId.DANGER_ZONE), expandedForExperimental)
    }

    @Test
    fun resolveEffectiveExpandedSections_opensMatchesWithoutMutatingUserState() {
        val userExpanded = setOf(SettingsSectionId.ABOUT)
        val sections = listOf(
            SettingsSectionSpec(SettingsSectionId.APPEARANCE, listOf(FakeSearchEntry("Theme"))),
            SettingsSectionSpec(SettingsSectionId.ABOUT, listOf(FakeSearchEntry("Version"))),
        )

        val duringSearch = resolveEffectiveExpandedSections(
            userExpanded = userExpanded,
            visibleSections = listOf(sections.first()),
            query = "theme",
        )
        assertEquals(setOf(SettingsSectionId.APPEARANCE), duringSearch)

        val afterClear = resolveEffectiveExpandedSections(
            userExpanded = userExpanded,
            visibleSections = sections,
            query = "",
        )
        assertEquals(userExpanded, afterClear)
    }

    @Test
    fun nestedSubGroups_searchMatchesRowsAndSubGroupNamesAndExpandsBothLevels() {
        val sections = listOf(
            SettingsSectionSpec(
                id = SettingsSectionId.APPEARANCE,
                subGroups = listOf(
                    SettingsSubGroupSpec(
                        id = "APPEARANCE_COLOURS_AND_SURFACES",
                        title = "Colours & surfaces",
                        keywords = listOf("theme", "amoled"),
                        items = listOf(
                            FakeSearchEntry("AMOLED black", "True black background"),
                            FakeSearchEntry("Surface style", "Glass or flat"),
                        ),
                    ),
                    SettingsSubGroupSpec(
                        id = "APPEARANCE_TABS",
                        title = "Tabs",
                        items = listOf(
                            FakeSearchEntry("Albums", "Show Albums tab"),
                        ),
                    ),
                    SettingsSubGroupSpec(
                        id = "APPEARANCE_EMPTY",
                        title = "Empty",
                        items = emptyList(),
                    ),
                ),
            ),
        )

        // Empty sub-group is stripped
        val visible = buildVisibleSettingsSections(sections)
        assertEquals(listOf("APPEARANCE_COLOURS_AND_SURFACES", "APPEARANCE_TABS"), visible.single().subGroups.map { it.id })

        // Row search filters to the matching sub-group and row, and opens both section + sub-group
        val rowMatch = filterSettingsSections(sections, "amoled black")
        assertEquals(listOf("APPEARANCE_COLOURS_AND_SURFACES"), rowMatch.single().subGroups.map { it.id })
        assertEquals(listOf("AMOLED black"), rowMatch.single().subGroups.single().items.map { it.title })
        assertEquals(
            setOf(SettingsSectionId.APPEARANCE),
            resolveEffectiveExpandedSections(emptySet(), rowMatch, "amoled black"),
        )
        assertEquals(
            setOf("APPEARANCE_COLOURS_AND_SURFACES"),
            resolveEffectiveExpandedSubGroups(emptySet(), rowMatch, "amoled black"),
        )

        // Searching a sub-pill name exposes all rows inside that sub-pill
        val subGroupMatch = filterSettingsSections(sections, "Colours & surfaces")
        assertEquals(
            listOf("AMOLED black", "Surface style"),
            subGroupMatch.single().subGroups.single().items.map { it.title },
        )

        // Selecting a search result opens both parent main pill and sub-pill
        val (expandedSections, expandedSubGroups) = expandPathForSearchResult(
            userExpandedSections = emptySet(),
            userExpandedSubGroups = emptySet(),
            sectionId = SettingsSectionId.APPEARANCE,
            subGroupId = "APPEARANCE_COLOURS_AND_SURFACES",
        )
        assertEquals(setOf(SettingsSectionId.APPEARANCE), expandedSections)
        assertEquals(setOf("APPEARANCE_COLOURS_AND_SURFACES"), expandedSubGroups)
    }
}
