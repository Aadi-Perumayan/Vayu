package com.example.vayu.ui.player

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.AudioInfoFormatter
import com.example.vayu.core.model.RepeatMode
import com.example.vayu.core.model.Track
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.ui.components.TrackArtworkBox
import java.util.Locale

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    onCollapse: () -> Unit,
    onOpenQueue: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onShowTrackInfo: (Track) -> Unit,
    onShowAudioInfo: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onCollapse)

    val track = playbackState.currentTrack
    if (track == null) {
        onCollapse()
        return
    }

    val context = LocalContext.current
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val motion = VayuThemeTokens.motion

    var menuExpanded by remember { mutableStateOf(false) }
    var dragDownAccumulated by remember { mutableFloatStateOf(0f) }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember(track.mediaStoreId) { mutableFloatStateOf(0f) }
    val displayPositionMs = if (isScrubbing) scrubPositionMs.toLong() else playbackState.positionMs
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragDownAccumulated = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f) dragDownAccumulated += dragAmount
                    },
                    onDragEnd = {
                        if (dragDownAccumulated > DISMISS_DRAG_THRESHOLD_PX) {
                            onCollapse()
                        }
                        dragDownAccumulated = 0f
                    },
                    onDragCancel = { dragDownAccumulated = 0f },
                )
            }
            .padding(horizontal = spacing.screenHorizontal),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = spacing.compact, bottom = spacing.component),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onCollapse,
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Collapse Now Playing",
                    tint = colors.primaryText,
                )
            }

            Text(
                text = "NOW PLAYING",
                style = typography.supportingLabel,
                color = colors.secondaryText,
                modifier = Modifier.semantics { heading() },
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onOpenQueue,
                    modifier = Modifier.size(spacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Open queue",
                        tint = colors.primaryText,
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(spacing.minTouchTarget),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = colors.primaryText,
                        )
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = colors.primarySurface,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Add to playlist", color = colors.primaryText) },
                            onClick = {
                                menuExpanded = false
                                onAddToPlaylist(track)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Add to queue", color = colors.primaryText) },
                            onClick = {
                                menuExpanded = false
                                onAddToQueue(track)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Go to album", color = colors.primaryText) },
                            onClick = {
                                menuExpanded = false
                                onGoToAlbum(track)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Go to artist", color = colors.primaryText) },
                            onClick = {
                                menuExpanded = false
                                onGoToArtist(track)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Share file", color = colors.primaryText) },
                            onClick = {
                                menuExpanded = false
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = track.mimeType.ifBlank { "audio/*" }
                                    putExtra(Intent.EXTRA_STREAM, Uri.parse(track.contentUri))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share ${track.title}"))
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Track information", color = colors.primaryText) },
                            onClick = {
                                menuExpanded = false
                                onShowTrackInfo(track)
                            },
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(0.4f))

        TrackArtworkBox(
            track = track,
            fallbackSeed = track.album + track.artist,
            shape = shapes.artwork,
            largePlaceholder = true,
            badgeLabel = track.format.label,
            contentDescription = "${track.album} artwork",
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .widthIn(max = 380.dp)
                .aspectRatio(1f)
                .shadow(
                    elevation = 16.dp,
                    shape = shapes.artwork,
                    ambientColor = Color.Black.copy(alpha = 0.18f),
                    spotColor = Color.Black.copy(alpha = 0.22f),
                ),
        )

        Spacer(modifier = Modifier.weight(0.5f))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = track.title,
                style = typography.nowPlayingTitle,
                color = colors.primaryText,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(spacing.iconGap))
            Text(
                text = track.artist,
                style = typography.trackTitle,
                color = colors.secondaryText,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = track.album,
                style = typography.artistMetadata,
                color = colors.secondaryText,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(spacing.standard))

            val badgeText = remember(track.format, playbackState.currentTrackAudioInfo) {
                AudioInfoFormatter.formatBadge(track.format, playbackState.currentTrackAudioInfo)
            }
            Surface(
                onClick = { onShowAudioInfo(track) },
                shape = shapes.pill,
                color = colors.secondarySurface,
                contentColor = colors.secondaryText,
                modifier = Modifier.semantics {
                    role = Role.Button
                    contentDescription = "Audio information: $badgeText"
                },
            ) {
                Text(
                    text = badgeText,
                    style = typography.supportingLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = spacing.standard, vertical = 6.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.component))

        Slider(
            value = displayPositionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
            onValueChange = { value ->
                isScrubbing = true
                scrubPositionMs = value
            },
            onValueChangeFinished = {
                onSeekTo(scrubPositionMs.toLong())
                isScrubbing = false
            },
            valueRange = 0f..durationMs.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.divider,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatTime(displayPositionMs),
                style = typography.supportingLabel,
                color = colors.secondaryText,
            )
            val remaining = (durationMs - displayPositionMs).coerceAtLeast(0L)
            Text(
                text = "-${formatTime(remaining)}",
                style = typography.supportingLabel,
                color = colors.secondaryText,
            )
        }

        Spacer(modifier = Modifier.height(spacing.component))

        val playScale by animateFloatAsState(
            targetValue = if (playbackState.isPlaying) 1.0f else 0.96f,
            animationSpec = motion.tactileSpring(),
            label = "playButtonScale",
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onToggleShuffle,
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = if (playbackState.shuffleEnabled) "Shuffle on" else "Shuffle off",
                    tint = if (playbackState.shuffleEnabled) colors.accent else colors.secondaryText,
                )
            }

            IconButton(
                onClick = onSkipPrevious,
                modifier = Modifier.size(56.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous track",
                    tint = colors.primaryText,
                    modifier = Modifier.size(34.dp),
                )
            }

            Surface(
                onClick = onTogglePlayPause,
                shape = shapes.playButton,
                color = colors.accent,
                contentColor = colors.onAccent,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(72.dp)
                    .scale(playScale),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(34.dp),
                    )
                }
            }

            IconButton(
                onClick = onSkipNext,
                modifier = Modifier.size(56.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    tint = colors.primaryText,
                    modifier = Modifier.size(34.dp),
                )
            }

            IconButton(
                onClick = onCycleRepeat,
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                val repeatIcon = if (playbackState.repeatMode == RepeatMode.ONE) {
                    Icons.Rounded.RepeatOne
                } else {
                    Icons.Rounded.Repeat
                }
                val repeatLabel = when (playbackState.repeatMode) {
                    RepeatMode.OFF -> "Repeat off"
                    RepeatMode.ALL -> "Repeat all"
                    RepeatMode.ONE -> "Repeat one"
                }
                Icon(
                    imageVector = repeatIcon,
                    contentDescription = repeatLabel,
                    tint = if (playbackState.repeatMode != RepeatMode.OFF) colors.accent else colors.secondaryText,
                )
            }
        }

        Spacer(modifier = Modifier.weight(0.6f))
        Spacer(modifier = Modifier.height(spacing.component))
    }
}

fun formatTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

private const val DISMISS_DRAG_THRESHOLD_PX = 120f
