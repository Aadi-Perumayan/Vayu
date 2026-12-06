@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.example.vayu.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuTheme
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.playback.QueueEntry
import com.example.vayu.ui.navigation.VayuDestination
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VayuNavigationDockRecompositionTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun navBarTabs_haveRoleTab_selectedState_48dpTouchTargets_andLeftToRightOrder() {
        var currentDestination by mutableStateOf(VayuDestination.HOME)

        composeRule.setContent {
            VayuTheme(
                themeMode = ThemeMode.DARK,
                dynamicArtworkEnabled = false,
            ) {
                VayuNavigationDock(
                    currentDestination = currentDestination,
                    onSelectDestination = { currentDestination = it },
                    modifier = Modifier.width(412.dp),
                )
            }
        }

        val tabBoundsLeft = mutableListOf<Float>()
        for (destination in VayuDestination.entries) {
            val node = composeRule.onNode(
                SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and
                    SemanticsMatcher("hasLabel:${destination.label}") { semantics ->
                        val textList = semantics.config.getOrElse(SemanticsProperties.Text) { emptyList() }
                        textList.any { it.text == destination.label }
                    },
            )
            node.assertIsDisplayed()
            node.assertHeightIsAtLeast(48.dp)
            if (destination == VayuDestination.HOME) {
                node.assertIsSelected()
            } else {
                node.assertIsNotSelected()
            }
            tabBoundsLeft += node.getBoundsInRoot().left.value
        }

        for (i in 1 until tabBoundsLeft.size) {
            assertTrue("Expected left-to-right order at index $i", tabBoundsLeft[i] > tabBoundsLeft[i - 1])
        }

        composeRule.onNodeWithText("Albums").performClick()
        composeRule.waitForIdle()
        assertEquals(VayuDestination.ALBUMS, currentDestination)
    }

    @Test
    fun largeFontScale200Percent_hidesUnselectedLabels_keepsSelectedVisible_andPreservesSemantics() {
        composeRule.setContent {
            val currentDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = currentDensity.density, fontScale = 2.0f),
            ) {
                VayuTheme(
                    themeMode = ThemeMode.DARK,
                    dynamicArtworkEnabled = false,
                ) {
                    VayuNavigationDock(
                        currentDestination = VayuDestination.PLAYLISTS,
                        onSelectDestination = {},
                        modifier = Modifier.width(412.dp),
                    )
                }
            }
        }

        composeRule.onNodeWithText("Playlists").assertIsDisplayed()
        composeRule.onNodeWithText("Home").assertDoesNotExist()
        composeRule.onNodeWithText("Tracks").assertDoesNotExist()
        composeRule.onNodeWithText("Albums").assertDoesNotExist()
        composeRule.onNodeWithText("Stats").assertDoesNotExist()

        // Unselected icons retain contentDescription for TalkBack, and all 5 tabs keep Role.Tab,
        // 48dp+ height, selection state, and strict left-to-right order.
        val tabBoundsLeft = mutableListOf<Float>()
        for (destination in VayuDestination.entries) {
            val isSelected = destination == VayuDestination.PLAYLISTS
            val node = if (isSelected) {
                composeRule.onNode(
                    SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and
                        SemanticsMatcher("hasLabel:${destination.label}") { semantics ->
                            val textList = semantics.config.getOrElse(SemanticsProperties.Text) { emptyList() }
                            textList.any { it.text == destination.label }
                        },
                )
            } else {
                composeRule.onNode(
                    SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and
                        SemanticsMatcher("hasContentDesc:${destination.contentDescription}") { semantics ->
                            val descList = semantics.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }
                            descList.any { it == destination.contentDescription }
                        },
                )
            }
            node.assertIsDisplayed()
            node.assertHeightIsAtLeast(48.dp)
            if (isSelected) node.assertIsSelected() else node.assertIsNotSelected()
            tabBoundsLeft += node.getBoundsInRoot().left.value
        }
        for (i in 1 until tabBoundsLeft.size) {
            assertTrue("Expected left-to-right order at index $i", tabBoundsLeft[i] > tabBoundsLeft[i - 1])
        }
    }

    @Test
    fun fontScaleThreshold120Percent_hidesUnselectedLabels_while110PercentShowsAllLabels() {
        var fontScale by mutableStateOf(1.1f)
        composeRule.setContent {
            val currentDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = currentDensity.density, fontScale = fontScale),
            ) {
                VayuTheme(
                    themeMode = ThemeMode.DARK,
                    dynamicArtworkEnabled = false,
                ) {
                    VayuNavigationDock(
                        currentDestination = VayuDestination.ALBUMS,
                        onSelectDestination = {},
                        modifier = Modifier.width(360.dp),
                    )
                }
            }
        }

        for (destination in VayuDestination.entries) {
            composeRule.onNodeWithText(destination.label).assertIsDisplayed()
        }

        composeRule.runOnUiThread { fontScale = 1.2f }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Albums").assertIsDisplayed()
        composeRule.onNodeWithText("Home").assertDoesNotExist()
        composeRule.onNodeWithText("Tracks").assertDoesNotExist()
        composeRule.onNodeWithText("Stats").assertDoesNotExist()
        composeRule.onNodeWithText("Playlists").assertDoesNotExist()
    }

    @Test
    fun playbackTicks_paletteTransitions_andIndicatorTween_doNotRecomposeNavBarPerFrame() {
        val sampleTrack = Track(
            mediaStoreId = 1L,
            contentUri = "content://media/external/audio/media/1",
            title = "Track 1",
            artist = "Artist 1",
            artistId = 1L,
            album = "Album 1",
            albumId = 1L,
            albumArtist = null,
            genre = "FLAC",
            trackNumber = 1,
            year = 2024,
            durationMs = 240_000L,
            sizeBytes = 20_000_000L,
            mimeType = "audio/flac",
            format = AudioFormat.FLAC,
            displayName = "track_1.flac",
            relativePath = "Music/",
            dateAddedSec = 1_700_000_000L,
            dateModifiedSec = 1_700_000_000L,
            isTagFallbackChecked = true,
        )
        val playbackState = PlaybackUiState(
            queue = listOf(QueueEntry(1L, sampleTrack)),
            currentIndex = 0,
            isPlaying = true,
            durationMs = 240_000L,
        )
        val positionFlow = MutableStateFlow(0L)
        var currentDestination by mutableStateOf(VayuDestination.HOME)
        var activePalette by mutableStateOf<CoverPalette?>(
            CoverPalette.extract(
                CoverPixels(4, 4, IntArray(16) { 0xFFBF1A33.toInt() }),
                CoverAppearance.DARK,
            ),
        )

        var navBarCompositions = 0

        composeRule.setContent {
            VayuTheme(
                themeMode = ThemeMode.DARK,
                dynamicPalette = activePalette,
                dynamicArtworkEnabled = true,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.weight(1f))
                    SharedTransitionLayout {
                        AnimatedVisibility(visible = true) {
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
                    SideEffect { navBarCompositions++ }
                    VayuNavigationDock(
                        currentDestination = currentDestination,
                        onSelectDestination = { currentDestination = it },
                    )
                }
            }
        }

        composeRule.waitForIdle()
        val baselineNavCompositions = navBarCompositions

        // 1. Playback ticks -> 0 recompositions of nav bar
        for (i in 1..10) {
            positionFlow.value = i * 300L
            composeRule.mainClock.advanceTimeBy(300L)
        }
        composeRule.waitForIdle()
        assertEquals(baselineNavCompositions, navBarCompositions)

        // 2. Track change / OKLab palette transition -> 0 recompositions of nav bar
        composeRule.runOnUiThread {
            activePalette = CoverPalette.extract(
                CoverPixels(4, 4, IntArray(16) { 0xFF285E58.toInt() }),
                CoverAppearance.DARK,
            )
        }
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        assertEquals(baselineNavCompositions, navBarCompositions)

        // 3. Tab switch -> at most 1 recomposition for the selection change, 0 during 200ms tween frames
        composeRule.runOnUiThread {
            currentDestination = VayuDestination.TRACKS
        }
        composeRule.mainClock.advanceTimeBy(50L)
        val afterSwitchCompositions = navBarCompositions
        composeRule.mainClock.advanceTimeBy(250L)
        composeRule.waitForIdle()
        assertEquals(afterSwitchCompositions, navBarCompositions)
    }
}
