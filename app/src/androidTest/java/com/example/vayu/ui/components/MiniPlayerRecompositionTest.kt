@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.example.vayu.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import com.example.vayu.core.designsystem.VayuTheme
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.playback.QueueEntry
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class MiniPlayerRecompositionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun playbackTicks_andPaletteTransitions_doNotRecomposeRowsOrMiniPlayer() {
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
                genre = "FLAC",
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
        val playbackState = PlaybackUiState(
            queue = listOf(QueueEntry(1L, tracks.first())),
            currentIndex = 0,
            isPlaying = true,
            durationMs = 240_000L,
        )
        val positionFlow = MutableStateFlow(0L)
        var activePalette by mutableStateOf<CoverPalette?>(
            CoverPalette.extract(
                CoverPixels(4, 4, IntArray(16) { 0xFFBF1A33.toInt() }),
                CoverAppearance.DARK,
            ),
        )

        var rowCompositions = 0
        var miniPlayerContainerCompositions = 0

        composeRule.setContent {
            VayuTheme(
                themeMode = ThemeMode.DARK,
                dynamicPalette = activePalette,
                dynamicArtworkEnabled = true,
            ) {
                Column {
                    LazyColumn(modifier = androidx.compose.ui.Modifier.weight(1f)) {
                        items(tracks, key = { it.mediaStoreId }) { track ->
                            SideEffect { rowCompositions++ }
                            TrackRow(
                                track = track,
                                isCurrentTrack = track.mediaStoreId == 1L,
                                onClick = {},
                                onMoreClick = {},
                            )
                        }
                    }
                    SharedTransitionLayout {
                        AnimatedVisibility(visible = true) {
                            SideEffect { miniPlayerContainerCompositions++ }
                            MiniPlayer(
                                playbackState = playbackState,
                                positionMsFlow = positionFlow,
                                sharedTransitionScope = this@SharedTransitionLayout,
                                animatedVisibilityScope = this@AnimatedVisibility,
                                onExpandNowPlaying = {},
                                onTogglePlayPause = {},
                                onSkipNext = {},
                                onSkipPrevious = {},
                            )
                        }
                    }
                }
            }
        }

        composeRule.waitForIdle()
        val baselineRows = rowCompositions
        val baselineMini = miniPlayerContainerCompositions

        // Emit 10 playback ticks
        for (i in 1..10) {
            positionFlow.value = i * 300L
            composeRule.mainClock.advanceTimeBy(300L)
        }
        composeRule.waitForIdle()

        assertEquals(baselineRows, rowCompositions)
        assertEquals(baselineMini, miniPlayerContainerCompositions)

        // Trigger a dynamic cover palette transition (dark -> dark)
        composeRule.runOnUiThread {
            activePalette = CoverPalette.extract(
                CoverPixels(4, 4, IntArray(16) { 0xFF285E58.toInt() }),
                CoverAppearance.DARK,
            )
        }
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()

        assertEquals(baselineRows, rowCompositions)
        assertEquals(baselineMini, miniPlayerContainerCompositions)
    }
}
