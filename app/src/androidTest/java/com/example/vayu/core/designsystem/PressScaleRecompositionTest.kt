@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.example.vayu.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.Track
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.playback.QueueEntry
import com.example.vayu.ui.components.MiniPlayer
import com.example.vayu.ui.components.TrackRow
import com.example.vayu.ui.components.VayuNavigationDock
import com.example.vayu.ui.navigation.VayuDestination
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PressScaleRecompositionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleTrack(id: Long) = Track(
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

    @Test
    fun pressingTrackRow_navItem_andMiniPlayer_triggersZeroRecompositions() {
        val tracks = (1L..4L).map(::sampleTrack)
        val playbackState = PlaybackUiState(
            queue = listOf(QueueEntry(1L, tracks.first())),
            currentIndex = 0,
            isPlaying = true,
            durationMs = 240_000L,
        )
        val positionFlow = MutableStateFlow(30_000L)

        var rowCompositions = 0
        var listCompositions = 0
        var navDockCompositions = 0
        var miniPlayerCompositions = 0

        composeRule.setContent {
            VayuTheme(
                themeMode = ThemeMode.DARK,
                dynamicArtworkEnabled = false,
            ) {
                Column(modifier = Modifier.width(412.dp)) {
                    SideEffect { listCompositions++ }
                    LazyColumn(modifier = Modifier.weight(1f)) {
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
                            SideEffect { miniPlayerCompositions++ }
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
                    SideEffect { navDockCompositions++ }
                    VayuNavigationDock(
                        currentDestination = VayuDestination.HOME,
                        onSelectDestination = {},
                    )
                }
            }
        }

        composeRule.waitForIdle()
        val baseRow = rowCompositions
        val baseList = listCompositions
        val baseMini = miniPlayerCompositions
        val baseNav = navDockCompositions

        // Press and hold a TrackRow across press-in frames, then release across spring-back frames.
        composeRule.onNodeWithText("Track 2").performTouchInput {
            down(center)
            advanceEventTime(60L)
        }
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Track 2").performTouchInput {
            up()
        }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()

        assertEquals(baseRow, rowCompositions)
        assertEquals(baseList, listCompositions)

        // Press and release a bottom nav item (staying on Home so selection doesn't change).
        composeRule.onNodeWithText("Home").performTouchInput {
            down(center)
            advanceEventTime(60L)
        }
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Home").performTouchInput {
            up()
        }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()

        assertEquals(baseNav, navDockCompositions)

        // Press and release MiniPlayer body.
        composeRule.onNodeWithContentDescription("Now playing: Track 1 by Artist 1").performTouchInput {
            down(center)
            advanceEventTime(60L)
        }
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Now playing: Track 1 by Artist 1").performTouchInput {
            up()
        }
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()

        assertEquals(baseMini, miniPlayerCompositions)
    }

    @Test
    fun trackRowLongPressSelection_andMiniPlayerSwipes_stillWork() {
        val track = sampleTrack(1L)
        var selected by mutableStateOf(false)
        var selectionMode by mutableStateOf(false)
        var skippedNext = false
        var expanded = false
        val playbackState = PlaybackUiState(
            queue = listOf(QueueEntry(1L, track)),
            currentIndex = 0,
            isPlaying = false,
            durationMs = 240_000L,
        )

        composeRule.setContent {
            val currentDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = currentDensity.density, fontScale = 2.0f),
            ) {
                VayuTheme(
                    themeMode = ThemeMode.DARK,
                    dynamicArtworkEnabled = false,
                ) {
                    Column(modifier = Modifier.width(412.dp)) {
                        TrackRow(
                            track = track,
                            selectionMode = selectionMode,
                            isSelected = selected,
                            onClick = {
                                if (selectionMode) {
                                    selected = !selected
                                }
                            },
                            onLongClick = {
                                selectionMode = true
                                selected = true
                            },
                            onMoreClick = {},
                        )
                        SharedTransitionLayout {
                            AnimatedVisibility(visible = true) {
                                MiniPlayer(
                                    playbackState = playbackState,
                                    positionMsFlow = MutableStateFlow(0L),
                                    sharedTransitionScope = this@SharedTransitionLayout,
                                    animatedVisibilityScope = this@AnimatedVisibility,
                                    onExpandNowPlaying = { expanded = true },
                                    onTogglePlayPause = {},
                                    onSkipNext = { skippedNext = true },
                                    onSkipPrevious = {},
                                )
                            }
                        }
                    }
                }
            }
        }

        val rowNode = composeRule.onNodeWithText("Track 1")
        rowNode.assertHeightIsAtLeast(48.dp)
        rowNode.performTouchInput {
            down(center)
            advanceEventTime(700L)
            up()
        }
        composeRule.waitForIdle()
        assertTrue(selectionMode)
        assertTrue(selected)

        val miniBody = composeRule.onNodeWithContentDescription("Now playing: Track 1 by Artist 1")
        miniBody.assertHeightIsAtLeast(48.dp)
        miniBody.performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        assertTrue(skippedNext)

        miniBody.performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        assertTrue(expanded)
    }
}
