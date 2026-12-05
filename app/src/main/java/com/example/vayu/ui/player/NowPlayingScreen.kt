@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.example.vayu.ui.player

import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.AudioInfoFormatter
import com.example.vayu.core.model.RepeatMode
import com.example.vayu.core.model.SleepTimerMath
import com.example.vayu.core.model.SleepTimerMode
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.core.model.Track
import com.example.vayu.lyrics.model.LyricsUiState
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.ui.components.FavoriteHeartButton
import com.example.vayu.ui.components.PlayPauseMorphIcon
import com.example.vayu.ui.components.SHARED_ARTWORK_KEY
import com.example.vayu.ui.components.SquigglySeekBar
import com.example.vayu.ui.components.TrackArtworkBox
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.theme.DynamicNowPlayingVisuals
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import java.util.Locale

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    lyricsState: LyricsUiState,
    sleepTimerState: SleepTimerState = SleepTimerState(),
    dynamicVisuals: DynamicNowPlayingVisuals,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    queuePulseTick: Int,
    isFavorite: Boolean = false,
    onCollapse: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSleepTimer: () -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    onOpenPlaybackSettings: () -> Unit = {},
    onOpenFocusMode: () -> Unit = {},
    onOpenBedsideMode: () -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Track) -> Unit = {},
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onShowTrackInfo: (Track) -> Unit,
    onShowAudioInfo: (Track) -> Unit,
    onDeleteTrack: (Track) -> Unit = {},
    onRetryLyrics: () -> Unit,
    onChooseLyricsResult: () -> Unit,
    onImportLrcFile: () -> Unit,
    onPasteLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showLyrics by rememberSaveable { mutableStateOf(false) }

    BackHandler(
        onBack = {
            if (showLyrics) {
                showLyrics = false
            } else {
                onCollapse()
            }
        },
    )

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
    val tints = dynamicVisuals.tints
    val adaptive = LocalVayuAdaptiveLayout.current

    var menuExpanded by remember { mutableStateOf(false) }
    var dragDownAccumulated by remember { mutableFloatStateOf(0f) }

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

    val queueScale = remember { Animatable(1f) }
    var isQueueHighlighted by remember { mutableStateOf(false) }
    LaunchedEffect(queuePulseTick) {
        if (queuePulseTick > 0) {
            isQueueHighlighted = true
            if (!motion.reducedMotion) {
                queueScale.snapTo(1.16f)
                queueScale.animateTo(1f, animationSpec = motion.overshootSpring())
            }
            kotlinx.coroutines.delay(900L)
            isQueueHighlighted = false
        }
    }

    val shuffleScale by animateFloatAsState(
        targetValue = if (playbackState.shuffleEnabled) 1.08f else 1f,
        animationSpec = motion.tactileSpring(),
        label = "shuffleScale",
    )
    val shuffleColor by animateColorAsState(
        targetValue = if (playbackState.shuffleEnabled) colors.accent else colors.secondaryText,
        animationSpec = motion.shortTween(220),
        label = "shuffleTint",
    )

    val repeatScale by animateFloatAsState(
        targetValue = if (playbackState.repeatMode != RepeatMode.OFF) 1.08f else 1f,
        animationSpec = motion.tactileSpring(),
        label = "repeatScale",
    )
    val repeatColor by animateColorAsState(
        targetValue = if (playbackState.repeatMode != RepeatMode.OFF) colors.accent else colors.secondaryText,
        animationSpec = motion.shortTween(220),
        label = "repeatTint",
    )

    val queueTint by animateColorAsState(
        targetValue = if (isQueueHighlighted) colors.accent else colors.primaryText,
        animationSpec = motion.shortTween(220),
        label = "queueTint",
    )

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
                .pointerInput(showLyrics) {
                    if (!showLyrics) {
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
                }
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
                        onClick = { showLyrics = !showLyrics },
                        modifier = Modifier.size(spacing.minTouchTarget),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = if (showLyrics) "Show artwork" else "Show lyrics",
                            tint = if (showLyrics) colors.accent else colors.primaryText,
                        )
                    }

                    IconButton(
                        onClick = onOpenQueue,
                        modifier = Modifier
                            .size(spacing.minTouchTarget)
                            .scale(queueScale.value),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = "Open queue",
                            tint = queueTint,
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
                            DropdownMenuItem(
                                text = {
                                    val timerText = if (sleepTimerState.isActive) {
                                        if (sleepTimerState.mode == SleepTimerMode.END_OF_TRACK) {
                                            "Sleep timer · End of track"
                                        } else {
                                            "Sleep timer · ${formatTime(SleepTimerMath.remainingMs(sleepTimerState, SystemClock.elapsedRealtime()))}"
                                        }
                                    } else {
                                        "Sleep timer"
                                    }
                                    Text(timerText, color = colors.primaryText)
                                },
                                onClick = {
                                    menuExpanded = false
                                    onOpenSleepTimer()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Equalizer", color = colors.primaryText) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenEqualizer()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Focus mode", color = colors.primaryText) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenFocusMode()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Bedside mode", color = colors.primaryText) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenBedsideMode()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Playback settings", color = colors.primaryText) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenPlaybackSettings()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Delete from device", color = colors.error) },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteTrack(track)
                                },
                            )
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(visible = sleepTimerState.isActive) {
                var timerTickMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
                LaunchedEffect(sleepTimerState.isActive, sleepTimerState.mode, sleepTimerState.endElapsedMs) {
                    if (sleepTimerState.isActive && sleepTimerState.mode == SleepTimerMode.TIMED) {
                        while (isActive) {
                            timerTickMs = SystemClock.elapsedRealtime()
                            delay(1_000L)
                        }
                    }
                }
                val label = if (sleepTimerState.mode == SleepTimerMode.END_OF_TRACK) {
                    "End of track"
                } else {
                    formatTime(SleepTimerMath.remainingMs(sleepTimerState, timerTickMs))
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .padding(bottom = 4.dp)
                        .clip(shapes.pill)
                        .clickable(onClick = onOpenSleepTimer)
                        .semantics {
                            role = Role.Button
                            contentDescription = "Sleep timer active: $label"
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = shapes.pill,
                        color = colors.accentContainer.copy(alpha = 0.85f),
                        contentColor = colors.onAccentContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = spacing.standard, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = label,
                                style = typography.supportingLabel.copy(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            val badgeText = remember(track.format, playbackState.currentTrackAudioInfo) {
                AudioInfoFormatter.formatBadge(track.format, playbackState.currentTrackAudioInfo)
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
                    AnimatedContent(
                        targetState = showLyrics,
                        transitionSpec = {
                            fadeIn(motion.shortTween(200)) togetherWith fadeOut(motion.shortTween(160))
                        },
                        label = "nowPlayingLandscapeLeft",
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                    ) { lyricsVisible ->
                        if (lyricsVisible) {
                            NowPlayingLyricsPanel(
                                track = track,
                                lyricsState = lyricsState,
                                positionMsFlow = positionMsFlow,
                                tints = tints,
                                onSeekTo = onSeekTo,
                                onRetry = onRetryLyrics,
                                onChooseAnotherResult = onChooseLyricsResult,
                                onImportLrc = onImportLrcFile,
                                onPasteLyrics = onPasteLyrics,
                            )
                        } else {
                            BoxWithConstraints(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                val artSize = minOf(maxWidth, maxHeight, 320.dp)
                                NowPlayingSharedArtwork(
                                    track = track,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    modifier = Modifier.size(artSize),
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        NowPlayingTrackMetadata(
                            track = track,
                            badgeText = badgeText,
                            isFavorite = isFavorite,
                            accentColor = colors.accent,
                            badgeContainerColor = colors.accentContainer,
                            badgeContentColor = colors.onAccentContainer,
                            onToggleFavorite = { onToggleFavorite(track) },
                            onShowAudioInfo = { onShowAudioInfo(track) },
                        )
                        Spacer(modifier = Modifier.height(spacing.compact))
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
                        Spacer(modifier = Modifier.height(spacing.compact))
                        NowPlayingTransportControls(
                            isPlaying = playbackState.isPlaying,
                            shuffleEnabled = playbackState.shuffleEnabled,
                            repeatMode = playbackState.repeatMode,
                            shuffleScale = shuffleScale,
                            shuffleColor = shuffleColor,
                            repeatScale = repeatScale,
                            repeatColor = repeatColor,
                            playButtonScale = playButtonScale.value,
                            playContainerColor = colors.accent,
                            playContentColor = colors.onAccent,
                            onToggleShuffle = onToggleShuffle,
                            onSkipPrevious = onSkipPrevious,
                            onTogglePlayPause = onTogglePlayPause,
                            onSkipNext = onSkipNext,
                            onCycleRepeat = onCycleRepeat,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 580.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedContent(
                        targetState = showLyrics,
                        transitionSpec = {
                            fadeIn(motion.shortTween(200)) togetherWith fadeOut(motion.shortTween(160))
                        },
                        label = "nowPlayingCenterMode",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) { lyricsVisible ->
                        if (lyricsVisible) {
                            NowPlayingLyricsPanel(
                                track = track,
                                lyricsState = lyricsState,
                                positionMsFlow = positionMsFlow,
                                tints = tints,
                                onSeekTo = onSeekTo,
                                onRetry = onRetryLyrics,
                                onChooseAnotherResult = onChooseLyricsResult,
                                onImportLrc = onImportLrcFile,
                                onPasteLyrics = onPasteLyrics,
                            )
                        } else {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Spacer(modifier = Modifier.weight(0.45f))

                                NowPlayingSharedArtwork(
                                    track = track,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    modifier = Modifier
                                        .fillMaxWidth(0.84f)
                                        .widthIn(max = 360.dp)
                                        .aspectRatio(1f),
                                )

                                Spacer(modifier = Modifier.weight(0.55f))

                                NowPlayingTrackMetadata(
                                    track = track,
                                    badgeText = badgeText,
                                    isFavorite = isFavorite,
                                    accentColor = colors.accent,
                                    badgeContainerColor = colors.accentContainer,
                                    badgeContentColor = colors.onAccentContainer,
                                    onToggleFavorite = { onToggleFavorite(track) },
                                    onShowAudioInfo = { onShowAudioInfo(track) },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(spacing.compact))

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

                    NowPlayingTransportControls(
                        isPlaying = playbackState.isPlaying,
                        shuffleEnabled = playbackState.shuffleEnabled,
                        repeatMode = playbackState.repeatMode,
                        shuffleScale = shuffleScale,
                        shuffleColor = shuffleColor,
                        repeatScale = repeatScale,
                        repeatColor = repeatColor,
                        playButtonScale = playButtonScale.value,
                        playContainerColor = colors.accent,
                        playContentColor = colors.onAccent,
                        onToggleShuffle = onToggleShuffle,
                        onSkipPrevious = onSkipPrevious,
                        onTogglePlayPause = onTogglePlayPause,
                        onSkipNext = onSkipNext,
                        onCycleRepeat = onCycleRepeat,
                    )

                    Spacer(modifier = Modifier.height(spacing.component))
                }
            }
        }
    }
}

@Composable
private fun NowPlayingSharedArtwork(
    track: Track,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier,
) {
    val shapes = VayuThemeTokens.shapes
    val motion = VayuThemeTokens.motion
    with(sharedTransitionScope) {
        Box(
            modifier = modifier
                .sharedBounds(
                    sharedContentState = rememberSharedContentState(key = SHARED_ARTWORK_KEY),
                    animatedVisibilityScope = animatedVisibilityScope,
                    boundsTransform = { _, _ -> motion.sharedArtworkSpring() },
                    clipInOverlayDuringTransition = OverlayClip(shapes.artwork),
                )
                .shadow(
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
                label = "nowPlayingArtworkCrossfade",
            ) { targetTrack ->
                TrackArtworkBox(
                    track = targetTrack,
                    fallbackSeed = targetTrack.album + targetTrack.artist,
                    shape = shapes.artwork,
                    largePlaceholder = true,
                    badgeLabel = targetTrack.format.label,
                    contentDescription = "${targetTrack.album} artwork",
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun NowPlayingTrackMetadata(
    track: Track,
    badgeText: String,
    isFavorite: Boolean,
    accentColor: Color,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    onToggleFavorite: () -> Unit,
    onShowAudioInfo: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(modifier = Modifier.size(spacing.minTouchTarget))
            Column(
                modifier = Modifier.weight(1f),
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
            FavoriteHeartButton(
                isFavorite = isFavorite,
                onToggle = onToggleFavorite,
                activeTint = accentColor,
                inactiveTint = colors.secondaryText,
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = track.album,
            style = typography.artistMetadata,
            color = colors.secondaryText,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(spacing.compact))

        Box(
            modifier = Modifier
                .heightIn(min = spacing.minTouchTarget)
                .clip(shapes.pill)
                .clickable(onClick = onShowAudioInfo)
                .semantics {
                    role = Role.Button
                    contentDescription = "Audio information: $badgeText"
                },
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = shapes.pill,
                color = badgeContainerColor,
                contentColor = badgeContentColor,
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
    }
}

@Composable
private fun NowPlayingTransportControls(
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    shuffleScale: Float,
    shuffleColor: Color,
    repeatScale: Float,
    repeatColor: Color,
    playButtonScale: Float,
    playContainerColor: Color,
    playContentColor: Color,
    onToggleShuffle: () -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onCycleRepeat: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val motion = VayuThemeTokens.motion

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onToggleShuffle,
            modifier = Modifier
                .size(spacing.minTouchTarget)
                .scale(shuffleScale),
        ) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = if (shuffleEnabled) "Shuffle on" else "Shuffle off",
                tint = shuffleColor,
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
            color = playContainerColor,
            contentColor = playContentColor,
            shadowElevation = 4.dp,
            modifier = Modifier
                .size(72.dp)
                .scale(playButtonScale),
        ) {
            Box(contentAlignment = Alignment.Center) {
                PlayPauseMorphIcon(
                    isPlaying = isPlaying,
                    tint = playContentColor,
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

        IconButton(
            onClick = onCycleRepeat,
            modifier = Modifier
                .size(spacing.minTouchTarget)
                .scale(repeatScale),
        ) {
            val repeatLabel = when (repeatMode) {
                RepeatMode.OFF -> "Repeat off"
                RepeatMode.ALL -> "Repeat all"
                RepeatMode.ONE -> "Repeat one"
            }
            AnimatedContent(
                targetState = repeatMode,
                transitionSpec = {
                    (fadeIn(motion.shortTween(160)) + scaleIn(
                        initialScale = 0.85f,
                        animationSpec = motion.shortTween(160),
                    )) togetherWith (fadeOut(motion.shortTween(140)) + scaleOut(
                        targetScale = 0.85f,
                        animationSpec = motion.shortTween(140),
                    ))
                },
                label = "repeatIconSwap",
            ) { mode ->
                Icon(
                    imageVector = if (mode == RepeatMode.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    },
                    contentDescription = repeatLabel,
                    tint = repeatColor,
                )
            }
        }
    }
}

@Composable
internal fun NowPlayingAmbientBackdrop(
    dynamicVisuals: DynamicNowPlayingVisuals,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val tints = dynamicVisuals.tints
    Box(modifier = modifier.fillMaxSize()) {
        // Soft low-opacity blurred artwork layer (never competes with main cover)
        dynamicVisuals.backdropBitmap?.let { backdrop ->
            val imageBitmap = remember(backdrop) { backdrop.asImageBitmap() }
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(48.dp)
                    .alpha(if (colors.isLight) 0.10f else 0.14f),
            )
        }

        // Ambient Palette gradient overlay keeping text contrast crisp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            0.0f to colors.background.copy(alpha = 0.85f),
                            0.55f to colors.background.copy(alpha = 0.92f),
                            1.0f to colors.background,
                        ),
                    )
                },
        )
    }
}

@Composable
internal fun NowPlayingSeekSection(
    trackId: Long,
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    isPlaying: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    timeTextColor: Color,
    onSeekTo: (Long) -> Unit,
) {
    val typography = VayuThemeTokens.typography
    val positionMs by positionMsFlow.collectAsStateWithLifecycle()
    var isScrubbing by remember(trackId) { mutableStateOf(false) }
    var scrubPositionMs by remember(trackId) { mutableFloatStateOf(0f) }
    val displayPositionMs = if (isScrubbing) scrubPositionMs.toLong() else positionMs

    SquigglySeekBar(
        positionMs = displayPositionMs,
        durationMs = durationMs,
        isPlaying = isPlaying,
        activeColor = activeColor,
        inactiveColor = inactiveColor,
        onSeekPreview = { previewMs ->
            isScrubbing = true
            scrubPositionMs = previewMs.toFloat()
        },
        onSeekFinished = { targetMs ->
            isScrubbing = false
            onSeekTo(targetMs)
        },
        onSeekCancel = {
            isScrubbing = false
        },
    )

    val tabularStyle: TextStyle = remember(typography.supportingLabel) {
        typography.supportingLabel.copy(fontFeatureSettings = "tnum")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = formatTime(displayPositionMs),
            style = tabularStyle,
            color = timeTextColor,
        )
        val remaining = (durationMs - displayPositionMs).coerceAtLeast(0L)
        Text(
            text = "-${formatTime(remaining)}",
            style = tabularStyle,
            color = timeTextColor,
        )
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
