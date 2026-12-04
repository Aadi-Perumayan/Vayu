package com.example.vayu.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.playback.PlaybackUiState

@Composable
fun MiniPlayer(
    playbackState: PlaybackUiState,
    onExpandNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = playbackState.currentTrack ?: return
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    var horizontalDragTotal by remember { mutableFloatStateOf(0f) }
    var verticalDragTotal by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.screenHorizontal)
            .pointerInput(track.mediaStoreId) {
                detectHorizontalDragGestures(
                    onDragStart = { horizontalDragTotal = 0f },
                    onHorizontalDrag = { _, dragAmount -> horizontalDragTotal += dragAmount },
                    onDragEnd = {
                        when {
                            horizontalDragTotal <= -SWIPE_THRESHOLD_PX -> onSkipNext()
                            horizontalDragTotal >= SWIPE_THRESHOLD_PX -> onSkipPrevious()
                        }
                        horizontalDragTotal = 0f
                    },
                    onDragCancel = { horizontalDragTotal = 0f },
                )
            }
            .pointerInput(track.mediaStoreId) {
                detectVerticalDragGestures(
                    onDragStart = { verticalDragTotal = 0f },
                    onVerticalDrag = { _, dragAmount -> verticalDragTotal += dragAmount },
                    onDragEnd = {
                        if (verticalDragTotal <= -SWIPE_UP_THRESHOLD_PX) {
                            onExpandNowPlaying()
                        }
                        verticalDragTotal = 0f
                    },
                    onDragCancel = { verticalDragTotal = 0f },
                )
            },
        shape = shapes.card,
        color = colors.primarySurface,
        shadowElevation = 6.dp,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onExpandNowPlaying),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = spacing.standard,
                        end = spacing.compact,
                        top = spacing.compact,
                        bottom = spacing.compact,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackThumbnail(
                    track = track,
                    size = 48.dp,
                    cornerShape = shapes.thumbnail,
                )

                Spacer(modifier = Modifier.width(spacing.standard))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = typography.trackTitle,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        style = typography.artistMetadata,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.size(spacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        tint = colors.primaryText,
                    )
                }

                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.size(spacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = colors.primaryText,
                    )
                }
            }

            LinearProgressIndicator(
                progress = { playbackState.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = colors.accent,
                trackColor = colors.divider,
            )
        }
    }
}

private const val SWIPE_THRESHOLD_PX = 96f
private const val SWIPE_UP_THRESHOLD_PX = 72f
