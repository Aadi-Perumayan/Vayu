package com.example.vayu.ui.adaptive

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.vayu.core.designsystem.VayuTheme
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.BedsideBrightness
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.Track
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.playback.QueueEntry
import com.example.vayu.ui.components.VayuNavigationRail
import com.example.vayu.ui.navigation.VayuDestination
import com.example.vayu.ui.player.BedsideScreen
import com.example.vayu.ui.player.FocusModeScreen
import com.example.vayu.ui.theme.DynamicArtworkPaletteCalculator
import com.example.vayu.ui.theme.DynamicNowPlayingVisuals
import kotlinx.coroutines.flow.MutableStateFlow

private val previewTrack = Track(
    mediaStoreId = 1L,
    contentUri = "content://media/external/audio/media/1",
    title = "Nocturne in E-flat Major, Op. 9 No. 2",
    artist = "Frédéric Chopin",
    artistId = 1L,
    album = "Complete Nocturnes",
    albumId = 1L,
    albumArtist = null,
    genre = "Classical",
    trackNumber = 2,
    year = 2020,
    durationMs = 272_000L,
    sizeBytes = 28_000_000L,
    mimeType = "audio/flac",
    format = AudioFormat.FLAC,
    displayName = "nocturne.flac",
    relativePath = "Music/Classical/",
    dateAddedSec = 1_700_000_000L,
    dateModifiedSec = 1_700_000_000L,
    isTagFallbackChecked = true,
)

private val previewPlaybackState = PlaybackUiState(
    queue = listOf(QueueEntry(queueUid = 1L, track = previewTrack)),
    currentIndex = 0,
    isPlaying = true,
    durationMs = previewTrack.durationMs,
)

@Preview(name = "Focus - Landscape Phone", widthDp = 891, heightDp = 411, showBackground = true)
@Composable
private fun FocusLandscapePreview() {
    VayuTheme(themeMode = ThemeMode.DARK) {
        CompositionLocalProvider(
            LocalVayuAdaptiveLayout provides VayuAdaptiveLayoutInfo(
                widthSizeClass = WindowWidthSizeClass.Expanded,
                heightSizeClass = WindowHeightSizeClass.Compact,
            ),
        ) {
            FocusModeScreen(
                playbackState = previewPlaybackState,
                positionMsFlow = MutableStateFlow(84_000L),
                dynamicVisuals = DynamicNowPlayingVisuals(
                    tints = DynamicArtworkPaletteCalculator.defaultTints(VayuThemeTokens.colors),
                    backdropBitmap = null,
                ),
                keepScreenOnEnabled = false,
                onExit = {},
                onTogglePlayPause = {},
                onSkipNext = {},
                onSkipPrevious = {},
                onSeekTo = {},
            )
        }
    }
}

@Preview(name = "Bedside - Landscape Phone", widthDp = 891, heightDp = 411, showBackground = true)
@Composable
private fun BedsideLandscapePreview() {
    VayuTheme(themeMode = ThemeMode.DARK) {
        CompositionLocalProvider(
            LocalVayuAdaptiveLayout provides VayuAdaptiveLayoutInfo(
                widthSizeClass = WindowWidthSizeClass.Expanded,
                heightSizeClass = WindowHeightSizeClass.Compact,
            ),
        ) {
            BedsideScreen(
                playbackState = previewPlaybackState,
                sleepTimerState = SleepTimerState(),
                bedsideTimerMinutes = 0,
                bedsideBrightness = BedsideBrightness.LOW,
                bedsideClockFormat = BedsideClockFormat.SYSTEM,
                onExit = {},
                onTogglePlayPause = {},
                onSkipNext = {},
                onSkipPrevious = {},
                onOpenSleepTimer = {},
                onStartTimedSleepTimer = {},
                onStartEndOfTrackSleepTimer = {},
            )
        }
    }
}

@Preview(name = "Tablet Medium - Rail", widthDp = 700, heightDp = 1000, showBackground = true)
@Composable
private fun TabletMediumRailPreview() {
    VayuTheme(themeMode = ThemeMode.LIGHT) {
        CompositionLocalProvider(
            LocalVayuAdaptiveLayout provides VayuAdaptiveLayoutInfo(
                widthSizeClass = WindowWidthSizeClass.Medium,
                heightSizeClass = WindowHeightSizeClass.Expanded,
            ),
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                VayuNavigationRail(
                    currentDestination = VayuDestination.ALBUMS,
                    onSelectDestination = {},
                )
                CenteredMaxWidthContainer {
                    // Content area placeholder in preview
                }
            }
        }
    }
}
