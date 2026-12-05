@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.example.vayu.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.ui.theme.DynamicThemeTints
import kotlinx.coroutines.flow.StateFlow

@Composable
fun MiniPlayer(
    playbackState: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    dynamicTints: DynamicThemeTints,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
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
    val motion = VayuThemeTokens.motion

    var horizontalDragTotal by remember { mutableFloatStateOf(0f) }
    var verticalDragTotal by remember { mutableFloatStateOf(0f) }

    val playPulseScale = remember { Animatable(1f) }
    var previousIsPlaying by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(playbackState.isPlaying) {
        val prev = previousIsPlaying
        previousIsPlaying = playbackState.isPlaying
        if (prev != null && prev != playbackState.isPlaying && !motion.reducedMotion) {
            playPulseScale.snapTo(1.10f)
            playPulseScale.animateTo(1f, animationSpec = motion.overshootSpring())
        }
    }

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
        color = Color.Transparent,
        shadowElevation = 6.dp,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind { drawRect(colors.primarySurface) }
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
                with(sharedTransitionScope) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .sharedBounds(
                                sharedContentState = rememberSharedContentState(key = SHARED_ARTWORK_KEY),
                                animatedVisibilityScope = animatedVisibilityScope,
                                boundsTransform = { _, _ -> motion.sharedArtworkSpring() },
                                clipInOverlayDuringTransition = OverlayClip(shapes.thumbnail),
                            ),
                    ) {
                        AnimatedContent(
                            targetState = track,
                            contentKey = { it.mediaStoreId },
                            transitionSpec = {
                                fadeIn(motion.shortTween(240)) togetherWith fadeOut(motion.shortTween(200))
                            },
                            label = "miniPlayerArtworkCrossfade",
                        ) { targetTrack ->
                            TrackThumbnail(
                                track = targetTrack,
                                size = 48.dp,
                                cornerShape = shapes.thumbnail,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(spacing.standard))

                Column(modifier = Modifier.weight(1f)) {
                    VayuColorText(
                        text = track.title,
                        style = typography.trackTitle,
                        color = { colors.primaryText },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    VayuColorText(
                        text = track.artist,
                        style = typography.artistMetadata,
                        color = { colors.secondaryText },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(spacing.minTouchTarget)
                        .scale(playPulseScale.value),
                ) {
                    PlayPauseMorphIcon(
                        isPlaying = playbackState.isPlaying,
                        tint = colors.primaryText,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(22.dp),
                    )
                }

                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.size(spacing.minTouchTarget),
                ) {
                    VayuTintedIcon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = { colors.primaryText },
                    )
                }
            }

            MiniPlayerProgressBar(
                positionMsFlow = positionMsFlow,
                durationMs = playbackState.durationMs,
                accentColorProvider = { colors.accent },
                trackColorProvider = { colors.rail },
            )
        }
    }
}

@Composable
private fun MiniPlayerProgressBar(
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    accentColorProvider: () -> androidx.compose.ui.graphics.Color,
    trackColorProvider: () -> androidx.compose.ui.graphics.Color,
) {
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    val progress = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.5.dp),
    ) {
        drawRect(color = trackColorProvider())
        if (progress > 0f) {
            drawRect(
                color = accentColorProvider(),
                size = size.copy(width = size.width * progress),
            )
        }
    }
}

internal const val SHARED_ARTWORK_KEY = "player_shared_artwork"
private const val SWIPE_THRESHOLD_PX = 96f
private const val SWIPE_UP_THRESHOLD_PX = 72f
