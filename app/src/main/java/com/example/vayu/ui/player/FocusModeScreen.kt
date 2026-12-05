package com.example.vayu.ui.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.Window
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.core.model.Track
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.components.PlayPauseMorphIcon
import com.example.vayu.ui.components.TrackArtworkBox
import com.example.vayu.ui.theme.DynamicNowPlayingVisuals
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

internal const val FOCUS_PAUSE_GRACE_MS = 10_000L

internal fun shouldKeepScreenOnInFocus(
    settingEnabled: Boolean,
    isForeground: Boolean,
    withinPlayOrGraceWindow: Boolean,
): Boolean = settingEnabled && isForeground && withinPlayOrGraceWindow

@Composable
fun FocusModeScreen(
    playbackState: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    dynamicVisuals: DynamicNowPlayingVisuals,
    keepScreenOnEnabled: Boolean,
    onExit: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExit)

    val track = playbackState.currentTrack
    if (track == null) {
        LaunchedEffect(Unit) { onExit() }
        return
    }

    FocusKeepScreenOnEffect(
        enabled = keepScreenOnEnabled,
        isPlaying = playbackState.isPlaying,
    )

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val motion = VayuThemeTokens.motion
    val adaptive = LocalVayuAdaptiveLayout.current
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)

    val playButtonScale = remember { Animatable(1f) }
    var prevIsPlaying by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(playbackState.isPlaying) {
        val prev = prevIsPlaying
        prevIsPlaying = playbackState.isPlaying
        if (prev != null && prev != playbackState.isPlaying && !motion.reducedMotion) {
            playButtonScale.snapTo(1.10f)
            playButtonScale.animateTo(1f, animationSpec = motion.overshootSpring())
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind { drawRect(colors.background) },
    ) {
        NowPlayingAmbientBackdrop(dynamicVisuals = dynamicVisuals)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = spacing.screenHorizontal),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.compact, bottom = spacing.compact),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onExit,
                    modifier = Modifier.size(spacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Exit Focus mode",
                        tint = colors.primaryText,
                    )
                }

                Text(
                    text = "FOCUS",
                    style = typography.supportingLabel,
                    color = colors.secondaryText,
                    modifier = Modifier.semantics { heading() },
                )

                Spacer(modifier = Modifier.size(spacing.minTouchTarget))
            }

            if (adaptive.isLandscapeCompactHeight) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = spacing.compact),
                    horizontalArrangement = Arrangement.spacedBy(spacing.section),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        val artSize = minOf(maxWidth, maxHeight, 320.dp)
                        FocusArtworkCard(
                            track = track,
                            modifier = Modifier.size(artSize),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        FocusTrackMetadata(track = track)
                        Spacer(modifier = Modifier.height(spacing.component))
                        NowPlayingSeekSection(
                            trackId = track.mediaStoreId,
                            positionMsFlow = positionMsFlow,
                            durationMs = durationMs,
                            isPlaying = playbackState.isPlaying,
                            activeColor = colors.accent,
                            inactiveColor = colors.divider.copy(alpha = 0.65f),
                            timeTextColor = colors.secondaryText,
                            onSeekTo = onSeekTo,
                        )
                        Spacer(modifier = Modifier.height(spacing.component))
                        FocusTransportControls(
                            isPlaying = playbackState.isPlaying,
                            playButtonScale = playButtonScale.value,
                            accentColor = colors.accent,
                            onAccentColor = colors.onAccent,
                            onSkipPrevious = onSkipPrevious,
                            onTogglePlayPause = onTogglePlayPause,
                            onSkipNext = onSkipNext,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(modifier = Modifier.weight(0.5f))

                    FocusArtworkCard(
                        track = track,
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .widthIn(max = 380.dp)
                            .aspectRatio(1f),
                    )

                    Spacer(modifier = Modifier.weight(0.5f))

                    FocusTrackMetadata(track = track)

                    Spacer(modifier = Modifier.height(spacing.section))

                    NowPlayingSeekSection(
                        trackId = track.mediaStoreId,
                        positionMsFlow = positionMsFlow,
                        durationMs = durationMs,
                        isPlaying = playbackState.isPlaying,
                        activeColor = colors.accent,
                        inactiveColor = colors.divider.copy(alpha = 0.65f),
                        timeTextColor = colors.secondaryText,
                        onSeekTo = onSeekTo,
                    )

                    Spacer(modifier = Modifier.height(spacing.component))

                    FocusTransportControls(
                        isPlaying = playbackState.isPlaying,
                        playButtonScale = playButtonScale.value,
                        accentColor = colors.accent,
                        onAccentColor = colors.onAccent,
                        onSkipPrevious = onSkipPrevious,
                        onTogglePlayPause = onTogglePlayPause,
                        onSkipNext = onSkipNext,
                    )

                    Spacer(modifier = Modifier.height(spacing.section))
                }
            }
        }
    }
}

@Composable
private fun FocusArtworkCard(
    track: Track,
    modifier: Modifier = Modifier,
) {
    val shapes = VayuThemeTokens.shapes
    val motion = VayuThemeTokens.motion
    Box(
        modifier = modifier.shadow(
            elevation = 16.dp,
            shape = shapes.artwork,
            ambientColor = Color.Black.copy(alpha = 0.18f),
            spotColor = Color.Black.copy(alpha = 0.22f),
        ),
    ) {
        AnimatedContent(
            targetState = track,
            contentKey = { it.mediaStoreId },
            transitionSpec = {
                fadeIn(motion.shortTween(260)) togetherWith fadeOut(motion.shortTween(220))
            },
            label = "focusArtworkCrossfade",
        ) { targetTrack ->
            TrackArtworkBox(
                track = targetTrack,
                fallbackSeed = targetTrack.album + targetTrack.artist,
                shape = shapes.artwork,
                largePlaceholder = true,
                badgeLabel = null,
                contentDescription = "${targetTrack.album} artwork",
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun FocusTrackMetadata(track: Track) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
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
    }
}

@Composable
private fun FocusTransportControls(
    isPlaying: Boolean,
    playButtonScale: Float,
    accentColor: Color,
    onAccentColor: Color,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val shapes = VayuThemeTokens.shapes
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
            color = accentColor,
            contentColor = onAccentColor,
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(72.dp)
                .scale(playButtonScale),
        ) {
            Box(contentAlignment = Alignment.Center) {
                PlayPauseMorphIcon(
                    isPlaying = isPlaying,
                    tint = onAccentColor,
                    contentDescription = if (isPlaying) "Pause" else "Play",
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
    }
}

@Composable
private fun FocusKeepScreenOnEffect(
    enabled: Boolean,
    isPlaying: Boolean,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isForeground by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        isForeground = true
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        isForeground = false
    }

    var withinGrace by remember { mutableStateOf(isPlaying) }
    LaunchedEffect(enabled, isForeground, isPlaying) {
        if (!enabled || !isForeground) {
            withinGrace = false
        } else if (isPlaying) {
            withinGrace = true
        } else if (withinGrace) {
            delay(FOCUS_PAUSE_GRACE_MS)
            withinGrace = false
        }
    }

    val shouldKeepOn = shouldKeepScreenOnInFocus(
        settingEnabled = enabled,
        isForeground = isForeground,
        withinPlayOrGraceWindow = withinGrace,
    )
    val view = LocalView.current
    val window = remember(view) { view.context.findActivityWindow() }

    DisposableEffect(window, shouldKeepOn) {
        if (shouldKeepOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

internal tailrec fun Context.findActivityWindow(): Window? = when (this) {
    is Activity -> window
    is ContextWrapper -> baseContext.findActivityWindow()
    else -> null
}
