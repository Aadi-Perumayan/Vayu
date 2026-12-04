package com.example.vayu.core.model

import com.example.vayu.data.mediastore.NonMusicAudioFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryScopeFilterTest {

    @Test
    fun allModeIncludesNormalMusicAndExcludesDefaultExclusions() {
        val config = LibraryScopeConfig(mode = LibraryScopeMode.ALL)

        assertTrue(
            LibraryScopeFilter.isTrackVisible(
                relativePath = "Music/Pink Floyd/Animals/",
                displayName = "01 Pigs on the Wing.flac",
                config = config,
            ),
        )
        assertFalse(
            LibraryScopeFilter.isTrackVisible(
                relativePath = "Recordings/",
                displayName = "memo.m4a",
                config = config,
            ),
        )
        assertFalse(
            LibraryScopeFilter.isTrackVisible(
                relativePath = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Voice Notes/",
                displayName = "PTT.opus",
                config = config,
            ),
        )
    }

    @Test
    fun whitelistModeWithSubfoldersMatchesNestedAndRespectsFolderBoundary() {
        val config = LibraryScopeConfig(
            mode = LibraryScopeMode.WHITELIST,
            whitelistFolders = listOf(
                FolderScopeRule(path = "Music/Rock", includeSubfolders = true),
            ),
        )

        assertTrue(LibraryScopeFilter.isTrackVisible("Music/Rock/", "a.flac", config))
        assertTrue(LibraryScopeFilter.isTrackVisible("music/rock/1970s/disc 1/", "b.flac", config))
        // Must not match sibling folder sharing prefix
        assertFalse(LibraryScopeFilter.isTrackVisible("Music/Rockstar/", "c.mp3", config))
        assertFalse(LibraryScopeFilter.isTrackVisible("Music/Jazz/", "d.flac", config))
    }

    @Test
    fun whitelistModeWithoutSubfoldersMatchesExactFolderOnly() {
        val config = LibraryScopeConfig(
            mode = LibraryScopeMode.WHITELIST,
            whitelistFolders = listOf(
                FolderScopeRule(path = "Music/Singles", includeSubfolders = false),
            ),
        )

        assertTrue(LibraryScopeFilter.isTrackVisible("Music/Singles/", "single.flac", config))
        assertFalse(LibraryScopeFilter.isTrackVisible("Music/Singles/Remixes/", "remix.flac", config))
        assertFalse(LibraryScopeFilter.isTrackVisible("Music/", "other.flac", config))
    }

    @Test
    fun emptyWhitelistMatchesNothing() {
        val config = LibraryScopeConfig(
            mode = LibraryScopeMode.WHITELIST,
            whitelistFolders = emptyList(),
        )

        assertFalse(LibraryScopeFilter.isTrackVisible("Music/", "song.flac", config))
        assertFalse(LibraryScopeFilter.isTrackVisible("", "root.mp3", config))
    }

    @Test
    fun blacklistModeSupportsSubfolderToggle() {
        val config = LibraryScopeConfig(
            mode = LibraryScopeMode.BLACKLIST,
            blacklistFolders = listOf(
                FolderScopeRule(path = "Music/Podcasts", includeSubfolders = true),
                FolderScopeRule(path = "Music/Demos", includeSubfolders = false),
            ),
        )

        assertFalse(LibraryScopeFilter.isTrackVisible("Music/Podcasts/", "ep1.mp3", config))
        assertFalse(LibraryScopeFilter.isTrackVisible("Music/Podcasts/2026/", "ep2.mp3", config))
        assertFalse(LibraryScopeFilter.isTrackVisible("Music/Demos/", "rough.wav", config))
        // Subfolder of a non-recursive blacklist rule remains visible
        assertTrue(LibraryScopeFilter.isTrackVisible("Music/Demos/Final/", "master.flac", config))
        assertTrue(LibraryScopeFilter.isTrackVisible("Music/Classical/", "sonata.flac", config))
    }

    @Test
    fun defaultExclusionsCanBeIndividuallyToggledOff() {
        val recordingsDisabled = LibraryScopeConfig(
            mode = LibraryScopeMode.ALL,
            disabledDefaultExclusions = setOf("Recordings"),
        )

        assertTrue(
            LibraryScopeFilter.isTrackVisible(
                relativePath = "Recordings/Studio/",
                displayName = "live_take.flac",
                config = recordingsDisabled,
            ),
        )
        // Other default exclusions remain active
        assertFalse(
            LibraryScopeFilter.isTrackVisible(
                relativePath = "WhatsApp/WhatsApp Audio/",
                displayName = "clip.opus",
                config = recordingsDisabled,
            ),
        )
        assertFalse(
            LibraryScopeFilter.isTrackVisible(
                relativePath = "Ringtones/",
                displayName = "chime.ogg",
                config = recordingsDisabled,
            ),
        )
    }

    @Test
    fun mediaStoreFlagsRespectToggledDefaultExclusions() {
        assertTrue(
            NonMusicAudioFilter.isExcludedByMediaStoreFlags(
                isRingtone = false,
                isNotification = false,
                isAlarm = false,
                isPodcast = false,
                isRecording = true,
                disabledExclusions = emptySet(),
            ),
        )
        assertFalse(
            NonMusicAudioFilter.isExcludedByMediaStoreFlags(
                isRingtone = false,
                isNotification = false,
                isAlarm = false,
                isPodcast = false,
                isRecording = true,
                disabledExclusions = setOf("Recordings"),
            ),
        )
        // Voice Recorder remains excluded by folder path even if Recordings is disabled
        assertFalse(
            NonMusicAudioFilter.shouldIncludeAudioTrack(
                relativePath = "Voice Recorder/",
                displayName = "memo.m4a",
                isRecording = true,
                disabledExclusions = setOf("Recordings"),
            ),
        )
    }

    @Test
    fun folderScopeRuleCodecRoundTripsSpecialCharacters() {
        val rules = listOf(
            FolderScopeRule(path = "Music/100% Hits | Vol 1", includeSubfolders = true),
            FolderScopeRule(path = "Download/FLAC & DSD/", includeSubfolders = false),
        )
        val encoded = FolderScopeRuleCodec.encode(rules)
        val decoded = FolderScopeRuleCodec.decode(encoded)

        assertEquals(
            listOf(
                FolderScopeRule(path = "Music/100% Hits | Vol 1", includeSubfolders = true),
                FolderScopeRule(path = "Download/FLAC & DSD", includeSubfolders = false),
            ),
            decoded,
        )
    }

    @Test
    fun folderPickerTreeBuilderAggregatesCountsAndSubfolderFlags() {
        val stats = mapOf(
            "Music" to 2,
            "Music/Rock" to 10,
            "Music/Rock/Live" to 5,
            "Download" to 3,
        )

        val rootLevel = FolderPickerTreeBuilder.buildLevel(stats, "")
        assertEquals(2, rootLevel.size)
        assertEquals("Download", rootLevel[0].name)
        assertEquals(3, rootLevel[0].totalTrackCount)
        assertFalse(rootLevel[0].hasSubfolders)

        assertEquals("Music", rootLevel[1].name)
        assertEquals(17, rootLevel[1].totalTrackCount)
        assertEquals(2, rootLevel[1].directTrackCount)
        assertTrue(rootLevel[1].hasSubfolders)

        val musicLevel = FolderPickerTreeBuilder.buildLevel(stats, "Music")
        assertEquals(1, musicLevel.size)
        assertEquals("Music/Rock", musicLevel[0].path)
        assertEquals(15, musicLevel[0].totalTrackCount)
        assertEquals(10, musicLevel[0].directTrackCount)
        assertTrue(musicLevel[0].hasSubfolders)
    }

    @Test
    fun filterBannerShownOnlyWhenFilterActiveAndNotDismissed() {
        val allConfig = LibraryScopeConfig(mode = LibraryScopeMode.ALL)
        val whitelistConfig = LibraryScopeConfig(
            mode = LibraryScopeMode.WHITELIST,
            whitelistFolders = listOf(FolderScopeRule("Music/FLAC", includeSubfolders = true)),
        )
        val blacklistConfig = LibraryScopeConfig(
            mode = LibraryScopeMode.BLACKLIST,
            blacklistFolders = listOf(FolderScopeRule("Music/Podcasts", includeSubfolders = true)),
        )

        assertFalse(LibraryScopeFilter.shouldShowFilterBanner(allConfig, isDismissed = false))
        assertFalse(LibraryScopeFilter.shouldShowFilterBanner(allConfig, isDismissed = true))

        assertTrue(LibraryScopeFilter.shouldShowFilterBanner(whitelistConfig, isDismissed = false))
        assertFalse(LibraryScopeFilter.shouldShowFilterBanner(whitelistConfig, isDismissed = true))

        assertTrue(LibraryScopeFilter.shouldShowFilterBanner(blacklistConfig, isDismissed = false))
        assertFalse(LibraryScopeFilter.shouldShowFilterBanner(blacklistConfig, isDismissed = true))

        assertTrue(LibraryFilterBannerState(whitelistConfig, isDismissed = false).shouldShow)
        assertFalse(LibraryFilterBannerState(whitelistConfig, isDismissed = true).shouldShow)
    }
}
