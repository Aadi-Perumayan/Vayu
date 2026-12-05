package com.example.vayu.ui.components

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.vayu.core.designsystem.VayuTheme
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.FolderItem
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TrackRowRecompositionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun trackChange_recomposesOnlyOldAndNewRows_andPaletteAnimationRecomposesZero() {
        val tracks = (1L..5L).map { id ->
            Track(
                mediaStoreId = id,
                contentUri = "content://media/external/audio/media/$id",
                title = "Track $id",
                artist = "Artist $id",
                artistId = id,
                album = "Album $id",
                albumId = id,
                albumArtist = null,
                genre = "Classical",
                trackNumber = id.toInt(),
                year = 2024,
                durationMs = 240_000L,
                sizeBytes = 20_000_000L,
                mimeType = "audio/flac",
                format = AudioFormat.FLAC,
                displayName = "track_$id.flac",
                relativePath = "Music/",
                dateAddedSec = 1_700_000_000L,
                dateModifiedSec = 1_700_000_000L,
                isTagFallbackChecked = true,
            )
        }
        val folders = listOf(
            FolderItem(path = "Music/FLAC", name = "FLAC", trackCount = 10),
        )

        var activeTrackId by mutableStateOf(1L)
        var activePalette by mutableStateOf<CoverPalette?>(
            CoverPalette.extract(
                CoverPixels(4, 4, IntArray(16) { 0xFFBF1A33.toInt() }),
                CoverAppearance.DARK,
            ),
        )
        val rowCompositions = mutableMapOf<Long, Int>()
        var folderCompositions = 0

        composeRule.setContent {
            VayuTheme(
                themeMode = ThemeMode.DARK,
                dynamicPalette = activePalette,
                dynamicArtworkEnabled = true,
            ) {
                LazyColumn {
                    items(
                        items = folders,
                        key = { "folder_${it.path}" },
                        contentType = { "folder" },
                    ) { folder ->
                        SideEffect { folderCompositions++ }
                        FolderRow(folder = folder, onClick = {})
                    }
                    items(
                        items = tracks,
                        key = { it.mediaStoreId },
                        contentType = { "track" },
                    ) { track ->
                        val isCurrent = track.mediaStoreId == activeTrackId
                        SideEffect {
                            rowCompositions[track.mediaStoreId] =
                                (rowCompositions[track.mediaStoreId] ?: 0) + 1
                        }
                        TrackRow(
                            track = track,
                            isCurrentTrack = isCurrent,
                            onClick = {},
                            onMoreClick = {},
                        )
                    }
                }
            }
        }

        composeRule.waitForIdle()
        val baseline = rowCompositions.toMap()
        val baselineFolders = folderCompositions

        // 1. Track change from 1L -> 3L should recompose ONLY rows 1L and 3L
        composeRule.runOnUiThread {
            activeTrackId = 3L
        }
        composeRule.waitForIdle()

        assertEquals((baseline[1L] ?: 0) + 1, rowCompositions[1L])
        assertEquals((baseline[3L] ?: 0) + 1, rowCompositions[3L])
        assertEquals(baseline[2L], rowCompositions[2L])
        assertEquals(baseline[4L], rowCompositions[4L])
        assertEquals(baseline[5L], rowCompositions[5L])
        assertEquals(baselineFolders, folderCompositions)

        // 2. Dynamic cover palette animation should cause 0 recompositions on rows
        val afterTrackChange = rowCompositions.toMap()
        composeRule.runOnUiThread {
            activePalette = CoverPalette.extract(
                CoverPixels(4, 4, IntArray(16) { 0xFF285E58.toInt() }),
                CoverAppearance.DARK,
            )
        }
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()

        assertEquals(afterTrackChange, rowCompositions)
        assertEquals(baselineFolders, folderCompositions)
    }
}
