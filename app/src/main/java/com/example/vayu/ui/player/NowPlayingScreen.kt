@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.example.vayu.ui.player

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.vayu.R
import com.example.vayu.core.designsystem.GlassStyle
import com.example.vayu.core.designsystem.GlassSurface
import com.example.vayu.core.designsystem.LocalVayuColors
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuColors
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuMeshBackground
import com.example.vayu.core.designsystem.VayuMotion
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.toNowPlayingDarkVayuColors
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.RepeatMode
import com.example.vayu.core.model.SleepTimerMath
import com.example.vayu.core.model.SleepTimerMode
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.core.model.TechnicalAudioInfo
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.lyrics.model.LyricsUiState
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.playback.TrackArtworkRequest
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.adaptive.VayuAdaptiveLayoutInfo
import com.example.vayu.ui.components.SHARED_ARTWORK_KEY
import com.example.vayu.ui.components.SquigglySeekBar
import com.example.vayu.ui.components.TrackArtworkBox
import com.example.vayu.ui.theme.DynamicNowPlayingVisuals
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

internal enum class NowPlayingLayoutMode {
    PORTRAIT,
    TWO_PANE_LANDSCAPE,
    TWO_PANE_EXPANDED,
}

internal fun selectNowPlayingLayoutMode(
    adaptiveInfo: VayuAdaptiveLayoutInfo,
): NowPlayingLayoutMode = when {
    adaptiveInfo.isLandscapeCompactHeight -> NowPlayingLayoutMode.TWO_PANE_LANDSCAPE
    adaptiveInfo.useTwoPaneMasterDetail -> NowPlayingLayoutMode.TWO_PANE_EXPANDED
    else -> NowPlayingLayoutMode.PORTRAIT
}

internal fun resolveNowPlayingCoverMaxDp(layoutMode: NowPlayingLayoutMode): Dp = when (layoutMode) {
    NowPlayingLayoutMode.TWO_PANE_EXPANDED -> COVER_MAX_LARGE_DP
    NowPlayingLayoutMode.PORTRAIT,
    NowPlayingLayoutMode.TWO_PANE_LANDSCAPE -> COVER_MAX_COMPACT_DP
}

internal fun computeRewind10TargetMs(
    currentPositionMs: Long,
    durationMs: Long,
    isLoaded: Boolean,
): Long? {
    if (!isLoaded || durationMs <= 0L) return null
    return (currentPositionMs - SEEK_STEP_MS).coerceIn(0L, durationMs)
}

internal fun computeForward10TargetMs(
    currentPositionMs: Long,
    durationMs: Long,
    isLoaded: Boolean,
): Long? {
    if (!isLoaded || durationMs <= 0L) return null
    return (currentPositionMs + SEEK_STEP_MS).coerceIn(0L, durationMs)
}

internal fun resolveNowPlayingCodecTag(
    format: AudioFormat?,
    info: TechnicalAudioInfo?,
): String? {
    val infoCodec = info?.codec?.trim()?.takeIf {
        it.isNotEmpty() && !it.equals("unknown", ignoreCase = true)
    }
    if (infoCodec != null) {
        return infoCodec.uppercase(Locale.US)
    }
    return format?.label?.trim()?.takeIf {
        it.isNotEmpty() && !it.equals("unknown", ignoreCase = true)
    }?.uppercase(Locale.US)
}

internal fun formatRemainingTime(
    positionMs: Long,
    durationMs: Long,
): String {
    val safeDuration = durationMs.coerceAtLeast(0L)
    val safePosition = positionMs.coerceIn(0L, safeDuration)
    val remaining = (safeDuration - safePosition).coerceAtLeast(0L)
    return "-${formatTime(remaining)}"
}

internal fun formatAccessibilityTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

internal fun formatSeekStateDescription(
    positionMs: Long,
    durationMs: Long,
): String {
    if (durationMs <= 0L) {
        return formatAccessibilityTime(0L)
    }
    val clampedPos = positionMs.coerceIn(0L, durationMs)
    return "${formatAccessibilityTime(clampedPos)} of ${formatAccessibilityTime(durationMs)}"
}

private enum class OptionsMenuAnchor {
    TOP_MORE,
    DOCK_MODES,
}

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
    dynamicArtworkEnabled: Boolean = true,
    darkCoverPalette: CoverPalette? = null,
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

    val appColors = VayuThemeTokens.colors
    val motion = VayuThemeTokens.motion
    val view = LocalView.current
    val currentParentIsLight by rememberUpdatedState(appColors.isLight)

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
        DisposableEffect(view) {
            onDispose {
                val window = (view.context as? Activity)?.window
                if (window != null) {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = currentParentIsLight
                    controller.isAppearanceLightNavigationBars = currentParentIsLight
                }
            }
        }
    }

    val targetDarkColors = remember(darkCoverPalette, dynamicArtworkEnabled) {
        darkCoverPalette.toNowPlayingDarkVayuColors(dynamicArtworkEnabled)
    }
    val nowPlayingColorState = remember { targetDarkColors.copyOf() }
    val transitionProgress = remember { Animatable(1f) }
    var lastDynamicArtworkEnabled by remember { mutableStateOf(dynamicArtworkEnabled) }

    LaunchedEffect(targetDarkColors, motion.reducedMotion) {
        val modeChanged = lastDynamicArtworkEnabled != dynamicArtworkEnabled
        lastDynamicArtworkEnabled = dynamicArtworkEnabled

        if (nowPlayingColorState.matchesColors(targetDarkColors)) {
            transitionProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (motion.reducedMotion) {
            transitionProgress.snapTo(1f)
            nowPlayingColorState.updateFrom(targetDarkColors)
            return@LaunchedEffect
        }
        val fromSnapshot = nowPlayingColorState.toOklabSnapshot()
        val toSnapshot = targetDarkColors.toOklabSnapshot()
        val durationMs = if (modeChanged) {
            VayuMotion.MODE_TRANSITION_DURATION_MS
        } else {
            VayuMotion.PALETTE_TRANSITION_DURATION_MS
        }
        transitionProgress.snapTo(0f)
        transitionProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = EaseOut),
        ) {
            nowPlayingColorState.interpolateOklabFrom(fromSnapshot, toSnapshot, value)
        }
        nowPlayingColorState.updateFrom(targetDarkColors)
    }

    CompositionLocalProvider(LocalVayuColors provides nowPlayingColorState) {
        NowPlayingScreenContent(
            track = track,
            playbackState = playbackState,
            positionMsFlow = positionMsFlow,
            lyricsState = lyricsState,
            sleepTimerState = sleepTimerState,
            dynamicVisuals = dynamicVisuals,
            dynamicArtworkEnabled = dynamicArtworkEnabled,
            hasDarkPalette = darkCoverPalette != null,
            appColors = appColors,
            sharedTransitionScope = sharedTransitionScope,
            animatedVisibilityScope = animatedVisibilityScope,
            queuePulseTick = queuePulseTick,
            isFavorite = isFavorite,
            showLyrics = showLyrics,
            onToggleLyrics = { showLyrics = !showLyrics },
            onCollapse = onCollapse,
            onOpenQueue = onOpenQueue,
            onOpenSleepTimer = onOpenSleepTimer,
            onOpenEqualizer = onOpenEqualizer,
            onOpenPlaybackSettings = onOpenPlaybackSettings,
            onOpenFocusMode = onOpenFocusMode,
            onOpenBedsideMode = onOpenBedsideMode,
            onTogglePlayPause = onTogglePlayPause,
            onSkipNext = onSkipNext,
            onSkipPrevious = onSkipPrevious,
            onSeekTo = onSeekTo,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            onToggleFavorite = onToggleFavorite,
            onAddToQueue = onAddToQueue,
            onAddToPlaylist = onAddToPlaylist,
            onGoToAlbum = onGoToAlbum,
            onGoToArtist = onGoToArtist,
            onShowTrackInfo = onShowTrackInfo,
            onShowAudioInfo = onShowAudioInfo,
            onDeleteTrack = onDeleteTrack,
            onRetryLyrics = onRetryLyrics,
            onChooseLyricsResult = onChooseLyricsResult,
            onImportLrcFile = onImportLrcFile,
            onPasteLyrics = onPasteLyrics,
            modifier = modifier,
        )
    }
}

@Composable
private fun NowPlayingScreenContent(
    track: Track,
    playbackState: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    lyricsState: LyricsUiState,
    sleepTimerState: SleepTimerState,
    dynamicVisuals: DynamicNowPlayingVisuals,
    dynamicArtworkEnabled: Boolean,
    hasDarkPalette: Boolean,
    appColors: VayuColors,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    queuePulseTick: Int,
    isFavorite: Boolean,
    showLyrics: Boolean,
    onToggleLyrics: () -> Unit,
    onCollapse: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenPlaybackSettings: () -> Unit,
    onOpenFocusMode: () -> Unit,
    onOpenBedsideMode: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onShowTrackInfo: (Track) -> Unit,
    onShowAudioInfo: (Track) -> Unit,
    onDeleteTrack: (Track) -> Unit,
    onRetryLyrics: () -> Unit,
    onChooseLyricsResult: () -> Unit,
    onImportLrcFile: () -> Unit,
    onPasteLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion
    val adaptive = LocalVayuAdaptiveLayout.current
    val layoutMode = remember(adaptive) { selectNowPlayingLayoutMode(adaptive) }
    val coverMaxDp = remember(layoutMode) { resolveNowPlayingCoverMaxDp(layoutMode) }

    var activeOptionsAnchor by remember { mutableStateOf<OptionsMenuAnchor?>(null) }
    var dragDownAccumulated by remember { mutableFloatStateOf(0f) }
    var manualSeekTick by remember { mutableLongStateOf(0L) }

    val rawDurationMs = playbackState.durationMs
    val canStepSeek = playbackState.isLoaded && rawDurationMs > 0L

    val playButtonScale = remember { Animatable(1f) }
    var prevIsPlaying by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(playbackState.isPlaying, motion.reducedMotion) {
        val prev = prevIsPlaying
        prevIsPlaying = playbackState.isPlaying
        if (prev != null && prev != playbackState.isPlaying) {
            if (motion.reducedMotion) {
                playButtonScale.snapTo(1f)
            } else {
                playButtonScale.snapTo(1.10f)
                playButtonScale.animateTo(1f, animationSpec = motion.floatSpring())
            }
        }
    }

    var isQueueHighlighted by remember { mutableStateOf(false) }
    LaunchedEffect(queuePulseTick) {
        if (queuePulseTick > 0) {
            isQueueHighlighted = true
            delay(900L)
            isQueueHighlighted = false
        }
    }

    val codecTag = remember(track.format, playbackState.currentTrackAudioInfo) {
        resolveNowPlayingCodecTag(track.format, playbackState.currentTrackAudioInfo)
    }

    val handleSeekTo: (Long) -> Unit = remember(onSeekTo) {
        { targetMs ->
            onSeekTo(targetMs)
            manualSeekTick++
        }
    }
    val handleRewind10: () -> Unit = remember(track.mediaStoreId, rawDurationMs, playbackState.isLoaded, onSeekTo) {
        {
            computeRewind10TargetMs(
                currentPositionMs = positionMsFlow.value,
                durationMs = rawDurationMs,
                isLoaded = playbackState.isLoaded,
            )?.let { target ->
                onSeekTo(target)
                manualSeekTick++
            }
        }
    }
    val handleForward10: () -> Unit = remember(track.mediaStoreId, rawDurationMs, playbackState.isLoaded, onSeekTo) {
        {
            computeForward10TargetMs(
                currentPositionMs = positionMsFlow.value,
                durationMs = rawDurationMs,
                isLoaded = playbackState.isLoaded,
            )?.let { target ->
                onSeekTo(target)
                manualSeekTick++
            }
        }
    }

    val swipeToDismissModifier = Modifier.pointerInput(showLyrics) {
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

    val optionsMenuContent: @Composable (Boolean, () -> Unit) -> Unit = { expanded, onDismiss ->
        NowPlayingOptionsMenu(
            expanded = expanded,
            onDismiss = onDismiss,
            appColors = appColors,
            track = track,
            playbackState = playbackState,
            sleepTimerState = sleepTimerState,
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            onAddToPlaylist = { onAddToPlaylist(track) },
            onAddToQueue = { onAddToQueue(track) },
            onGoToAlbum = { onGoToAlbum(track) },
            onGoToArtist = { onGoToArtist(track) },
            onShareFile = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = track.mimeType.ifBlank { "audio/*" }
                    putExtra(Intent.EXTRA_STREAM, Uri.parse(track.contentUri))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share ${track.title}"))
            },
            onShowTrackInfo = { onShowTrackInfo(track) },
            onOpenSleepTimer = onOpenSleepTimer,
            onOpenEqualizer = onOpenEqualizer,
            onOpenFocusMode = onOpenFocusMode,
            onOpenBedsideMode = onOpenBedsideMode,
            onOpenPlaybackSettings = onOpenPlaybackSettings,
            onDeleteTrack = { onDeleteTrack(track) },
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        VayuMeshBackground(
            isDynamicMeshActive = dynamicArtworkEnabled && hasDarkPalette,
            isDarkAppearance = true,
            dynamicArtworkEnabled = dynamicArtworkEnabled,
            isBedsideVisible = false,
        )

        if (layoutMode == NowPlayingLayoutMode.PORTRAIT) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = PORTRAIT_MAX_CONTENT_WIDTH_DP),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    NowPlayingTopBar(
                        isFavorite = isFavorite,
                        onCollapse = onCollapse,
                        onToggleFavorite = { onToggleFavorite(track) },
                        onOpenMore = { activeOptionsAnchor = OptionsMenuAnchor.TOP_MORE },
                        moreMenu = {
                            optionsMenuContent(
                                activeOptionsAnchor == OptionsMenuAnchor.TOP_MORE,
                            ) { activeOptionsAnchor = null }
                        },
                        modifier = swipeToDismissModifier,
                    )

                    NowPlayingSleepTimerPill(
                        sleepTimerState = sleepTimerState,
                        onOpenSleepTimer = onOpenSleepTimer,
                    )

                    AnimatedContent(
                        targetState = showLyrics,
                        transitionSpec = {
                            fadeIn(motion.shortTween(200)) togetherWith fadeOut(motion.shortTween(160))
                        },
                        label = "nowPlayingCenterMode",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = SCREEN_CONTENT_PADDING_DP),
                    ) { lyricsVisible ->
                        if (lyricsVisible) {
                            NowPlayingLyricsPanel(
                                track = track,
                                lyricsState = lyricsState,
                                positionMsFlow = positionMsFlow,
                                tints = dynamicVisuals.tints,
                                onSeekTo = handleSeekTo,
                                onRetry = onRetryLyrics,
                                onChooseAnotherResult = onChooseLyricsResult,
                                onImportLrc = onImportLrcFile,
                                onPasteLyrics = onPasteLyrics,
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Spacer(modifier = Modifier.weight(0.45f, fill = true))

                                BoxWithConstraints(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val coverSize = minOf(maxWidth, coverMaxDp)
                                    NowPlayingSharedArtwork(
                                        track = track,
                                        coverSizeDp = coverSize,
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        modifier = Modifier
                                            .size(coverSize)
                                            .then(swipeToDismissModifier),
                                    )
                                }

                                Spacer(modifier = Modifier.weight(0.55f, fill = true))
                                Spacer(modifier = Modifier.height(spacing.component))

                                NowPlayingTrackMetadata(
                                    track = track,
                                    codecTag = codecTag,
                                    onShowAudioInfo = { onShowAudioInfo(track) },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(spacing.compact))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SCREEN_CONTENT_PADDING_DP),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        NowPlayingFlatSeekSection(
                            trackId = track.mediaStoreId,
                            positionMsFlow = positionMsFlow,
                            durationMs = rawDurationMs,
                            isPlaying = playbackState.isPlaying,
                            isVisible = true,
                            manualSeekTick = manualSeekTick,
                            onSeekTo = handleSeekTo,
                        )

                        Spacer(modifier = Modifier.height(spacing.standard))

                        NowPlayingTransportRow(
                            isPlaying = playbackState.isPlaying,
                            canStepSeek = canStepSeek,
                            playButtonScale = playButtonScale.value,
                            onRewind10 = handleRewind10,
                            onSkipPrevious = onSkipPrevious,
                            onTogglePlayPause = onTogglePlayPause,
                            onSkipNext = onSkipNext,
                            onForward10 = handleForward10,
                        )
                    }

                    Spacer(modifier = Modifier.height(spacing.component))

                    NowPlayingBottomDock(
                        showLyrics = showLyrics,
                        isQueueHighlighted = isQueueHighlighted,
                        onToggleLyrics = onToggleLyrics,
                        onOpenQueue = onOpenQueue,
                        onOpenModes = { activeOptionsAnchor = OptionsMenuAnchor.DOCK_MODES },
                        modesMenu = {
                            optionsMenuContent(
                                activeOptionsAnchor == OptionsMenuAnchor.DOCK_MODES,
                            ) { activeOptionsAnchor = null }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = DOCK_HORIZONTAL_MARGIN_DP)
                            .padding(bottom = DOCK_BOTTOM_SPACING_DP),
                    )
                }
            }
        } else {
            val isExpanded = layoutMode == NowPlayingLayoutMode.TWO_PANE_EXPANDED
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding(),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = TWO_PANE_MAX_WIDTH_DP)
                        .padding(
                            horizontal = if (isExpanded) spacing.section else spacing.compact,
                            vertical = if (isExpanded) spacing.component else 4.dp,
                        ),
                    horizontalArrangement = Arrangement.spacedBy(
                        if (isExpanded) spacing.largeSection else spacing.component,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedContent(
                        targetState = showLyrics,
                        transitionSpec = {
                            fadeIn(motion.shortTween(200)) togetherWith fadeOut(motion.shortTween(160))
                        },
                        label = "nowPlayingTwoPaneLeft",
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                    ) { lyricsVisible ->
                        if (lyricsVisible) {
                            NowPlayingLyricsPanel(
                                track = track,
                                lyricsState = lyricsState,
                                positionMsFlow = positionMsFlow,
                                tints = dynamicVisuals.tints,
                                onSeekTo = handleSeekTo,
                                onRetry = onRetryLyrics,
                                onChooseAnotherResult = onChooseLyricsResult,
                                onImportLrc = onImportLrcFile,
                                onPasteLyrics = onPasteLyrics,
                            )
                        } else {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        horizontal = if (isExpanded) spacing.component else spacing.compact,
                                        vertical = spacing.compact,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                val artSize = minOf(maxWidth, maxHeight, coverMaxDp)
                                NowPlayingSharedArtwork(
                                    track = track,
                                    coverSizeDp = artSize,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    modifier = Modifier
                                        .size(artSize)
                                        .then(swipeToDismissModifier),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .widthIn(max = TWO_PANE_CONTROLS_MAX_WIDTH_DP)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            NowPlayingTopBar(
                                isFavorite = isFavorite,
                                onCollapse = onCollapse,
                                onToggleFavorite = { onToggleFavorite(track) },
                                onOpenMore = { activeOptionsAnchor = OptionsMenuAnchor.TOP_MORE },
                                moreMenu = {
                                    optionsMenuContent(
                                        activeOptionsAnchor == OptionsMenuAnchor.TOP_MORE,
                                    ) { activeOptionsAnchor = null }
                                },
                                modifier = swipeToDismissModifier,
                            )

                            NowPlayingSleepTimerPill(
                                sleepTimerState = sleepTimerState,
                                onOpenSleepTimer = onOpenSleepTimer,
                            )

                            Spacer(modifier = Modifier.height(if (isExpanded) spacing.component else spacing.compact))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = SCREEN_CONTENT_PADDING_DP),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                NowPlayingTrackMetadata(
                                    track = track,
                                    codecTag = codecTag,
                                    onShowAudioInfo = { onShowAudioInfo(track) },
                                )

                                Spacer(modifier = Modifier.height(if (isExpanded) spacing.component else spacing.compact))

                                NowPlayingFlatSeekSection(
                                    trackId = track.mediaStoreId,
                                    positionMsFlow = positionMsFlow,
                                    durationMs = rawDurationMs,
                                    isPlaying = playbackState.isPlaying,
                                    isVisible = true,
                                    manualSeekTick = manualSeekTick,
                                    onSeekTo = handleSeekTo,
                                )

                                Spacer(modifier = Modifier.height(if (isExpanded) spacing.component else spacing.compact))

                                NowPlayingTransportRow(
                                    isPlaying = playbackState.isPlaying,
                                    canStepSeek = canStepSeek,
                                    playButtonScale = playButtonScale.value,
                                    onRewind10 = handleRewind10,
                                    onSkipPrevious = onSkipPrevious,
                                    onTogglePlayPause = onTogglePlayPause,
                                    onSkipNext = onSkipNext,
                                    onForward10 = handleForward10,
                                )
                            }

                            Spacer(modifier = Modifier.height(if (isExpanded) spacing.component else spacing.standard))

                            NowPlayingBottomDock(
                                showLyrics = showLyrics,
                                isQueueHighlighted = isQueueHighlighted,
                                onToggleLyrics = onToggleLyrics,
                                onOpenQueue = onOpenQueue,
                                onOpenModes = { activeOptionsAnchor = OptionsMenuAnchor.DOCK_MODES },
                                modesMenu = {
                                    optionsMenuContent(
                                        activeOptionsAnchor == OptionsMenuAnchor.DOCK_MODES,
                                    ) { activeOptionsAnchor = null }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = DOCK_HORIZONTAL_MARGIN_DP)
                                    .padding(bottom = if (isExpanded) DOCK_BOTTOM_SPACING_DP else spacing.compact),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NowPlayingTopBar(
    isFavorite: Boolean,
    onCollapse: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenMore: () -> Unit,
    moreMenu: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion

    val collapseInteraction = remember { MutableInteractionSource() }
    val collapseIndication = LocalIndication.current
    val collapseCd = stringResource(R.string.now_playing_collapse)
    val nowPlayingLabel = stringResource(R.string.now_playing_label)
    val moreCd = stringResource(R.string.now_playing_more_options)

    val favScale = remember { Animatable(1f) }
    var previousFavorite by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(isFavorite, motion.reducedMotion) {
        val prev = previousFavorite
        previousFavorite = isFavorite
        if (prev != null && prev != isFavorite && !motion.reducedMotion) {
            favScale.snapTo(if (isFavorite) 1.24f else 0.88f)
            favScale.animateTo(1f, animationSpec = motion.floatSpring())
        }
    }
    val favTint by animateColorAsState(
        targetValue = if (isFavorite) colors.accent else colors.primaryText,
        animationSpec = motion.shortTween(180),
        label = "nowPlayingFavTint",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TOP_BAR_HORIZONTAL_PADDING_DP, vertical = spacing.compact),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(spacing.minTouchTarget)
                .pressScale(collapseInteraction, enabled = true)
                .clip(CircleShape)
                .clickable(
                    enabled = true,
                    interactionSource = collapseInteraction,
                    indication = collapseIndication,
                    role = Role.Button,
                    onClick = onCollapse,
                )
                .semantics { contentDescription = collapseCd },
            contentAlignment = Alignment.Center,
        ) {
            VayuTintedIcon(
                imageVector = VayuIcons.ChevronDown,
                contentDescription = null,
                tint = { colors.primaryText },
                modifier = Modifier.size(24.dp),
            )
        }

        VayuColorText(
            text = nowPlayingLabel,
            style = TextStyle(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = { colors.secondaryText },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() },
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TopBarCircleButton(
                icon = if (isFavorite) VayuIcons.Favorite else VayuIcons.FavoriteOutline,
                contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                tintProvider = { favTint },
                onClick = onToggleFavorite,
                iconModifier = Modifier.scale(favScale.value),
            )

            Box {
                TopBarCircleButton(
                    icon = VayuIcons.More,
                    contentDescription = moreCd,
                    tintProvider = { colors.primaryText },
                    onClick = onOpenMore,
                )
                moreMenu()
            }
        }
    }
}

@Composable
private fun TopBarCircleButton(
    icon: ImageVector,
    contentDescription: String,
    tintProvider: () -> Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Box(
        modifier = modifier
            .size(spacing.minTouchTarget)
            .pressScale(interactionSource, enabled = true)
            .clickable(
                enabled = true,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .indication(interactionSource, indication)
                .drawBehind {
                    drawCircle(color = colors.primaryText.copy(alpha = 0.10f))
                },
            contentAlignment = Alignment.Center,
        ) {
            VayuTintedIcon(
                imageVector = icon,
                contentDescription = null,
                tint = tintProvider,
                modifier = iconModifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun NowPlayingSleepTimerPill(
    sleepTimerState: SleepTimerState,
    onOpenSleepTimer: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    AnimatedVisibility(visible = sleepTimerState.isActive) {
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
                color = colors.primaryText.copy(alpha = 0.10f),
                contentColor = colors.primaryText,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = spacing.standard, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = VayuIcons.Moon,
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
}

@Composable
private fun NowPlayingSharedArtwork(
    track: Track,
    coverSizeDp: Dp,
    sharedTransitionScope: SharedTransitionScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val coverMaxPx = remember(density, coverSizeDp) {
        with(density) {
            coverSizeDp.roundToPx().coerceIn(512, TrackArtworkRequest.FULL_ART_DIM_PX)
        }
    }

    with(sharedTransitionScope) {
        Box(
            modifier = modifier
                .aspectRatio(1f)
                .sharedBounds(
                    sharedContentState = rememberSharedContentState(key = SHARED_ARTWORK_KEY),
                    animatedVisibilityScope = animatedVisibilityScope,
                    boundsTransform = { _, _ -> motion.sharedArtworkSpring() },
                    clipInOverlayDuringTransition = OverlayClip(NowPlayingCoverShape),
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
                    shape = NowPlayingCoverShape,
                    largePlaceholder = true,
                    badgeLabel = targetTrack.format.label,
                    contentDescription = "${targetTrack.album} artwork",
                    maxDimensionPx = coverMaxPx,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun NowPlayingTrackMetadata(
    track: Track,
    codecTag: String?,
    onShowAudioInfo: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
    ) {
        VayuColorText(
            text = track.title,
            style = TextStyle(
                fontSize = 24.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
            ),
            color = { colors.primaryText },
            textAlign = TextAlign.Start,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(spacing.iconGap))

        VayuColorText(
            text = track.artist,
            style = TextStyle(
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = { colors.secondaryText },
            textAlign = TextAlign.Start,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        if (track.album.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            VayuColorText(
                text = track.album,
                style = TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = { colors.secondaryText },
                textAlign = TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (codecTag != null) {
            val interactionSource = remember { MutableInteractionSource() }
            val indication = LocalIndication.current
            Box(
                modifier = Modifier
                    .heightIn(min = spacing.minTouchTarget)
                    .pressScale(interactionSource, enabled = true)
                    .clickable(
                        enabled = true,
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onShowAudioInfo,
                    )
                    .semantics(mergeDescendants = true) {
                        contentDescription = "Audio information: $codecTag"
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .clip(NowPlayingCodecTagShape)
                        .indication(interactionSource, indication)
                        .border(
                            width = 1.dp,
                            color = colors.primaryText.copy(alpha = 0.30f),
                            shape = NowPlayingCodecTagShape,
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    VayuColorText(
                        text = codecTag,
                        style = TextStyle(
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.4.sp,
                        ),
                        color = { colors.primaryText },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingFlatSeekSection(
    trackId: Long,
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    isPlaying: Boolean,
    isVisible: Boolean,
    manualSeekTick: Long,
    onSeekTo: (Long) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val motion = VayuThemeTokens.motion
    val lifecycleOwner = LocalLifecycleOwner.current
    val safeDurationMs = durationMs.coerceAtLeast(0L)
    val currentDurationMs by rememberUpdatedState(safeDurationMs)

    var isScrubbing by remember(trackId) { mutableStateOf(false) }
    val scrubPositionMsState = remember(trackId) { mutableLongStateOf(0L) }
    val displayedSecondMsState = remember(trackId) {
        mutableLongStateOf(positionMsFlow.value.coerceAtLeast(0L))
    }

    val initialFraction = if (safeDurationMs > 0L) {
        (positionMsFlow.value.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val progressAnimatable = remember(trackId) { Animatable(initialFraction) }

    // Sync immediately on track change, manual seek, or pause state transition without polling when paused/hidden.
    LaunchedEffect(trackId, manualSeekTick, isPlaying, safeDurationMs) {
        if (!isScrubbing) {
            val pos = positionMsFlow.value.coerceAtLeast(0L)
            displayedSecondMsState.longValue = pos
            val frac = if (safeDurationMs > 0L) {
                (pos.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            progressAnimatable.snapTo(frac)
        }
    }

    // Observe positionMsFlow only while visible and playing.
    LaunchedEffect(positionMsFlow, lifecycleOwner, trackId, isVisible, isPlaying, motion.reducedMotion) {
        if (!isVisible || !isPlaying) return@LaunchedEffect

        var previousPositionMs: Long? = null
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            positionMsFlow.collectLatest { positionMs ->
                if (isScrubbing) return@collectLatest
                val dur = currentDurationMs
                val clampedPos = positionMs.coerceAtLeast(0L)
                if ((clampedPos / 1000L) != (displayedSecondMsState.longValue / 1000L)) {
                    displayedSecondMsState.longValue = clampedPos
                }
                val targetFraction = if (dur > 0L) {
                    (clampedPos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                val prev = previousPositionMs
                previousPositionMs = clampedPos
                val shouldSmooth = !motion.reducedMotion &&
                    prev != null &&
                    clampedPos > prev &&
                    (clampedPos - prev) <= SEEK_SMOOTH_THRESHOLD_MS

                if (shouldSmooth) {
                    progressAnimatable.animateTo(
                        targetValue = targetFraction,
                        animationSpec = tween(
                            durationMillis = SEEK_SMOOTH_DURATION_MS,
                            easing = LinearEasing,
                        ),
                    )
                } else {
                    progressAnimatable.snapTo(targetFraction)
                }
            }
        }
    }

    val scrubFractionState = remember(trackId) { mutableFloatStateOf(0f) }
    val seekScope = rememberCoroutineScope()

    NowPlayingFlatSeekBar(
        durationMs = safeDurationMs,
        progressFractionProvider = {
            if (isScrubbing) scrubFractionState.floatValue else progressAnimatable.value
        },
        displayPositionMsProvider = {
            if (isScrubbing) scrubPositionMsState.longValue else displayedSecondMsState.longValue
        },
        trackColorProvider = { colors.rail },
        activeColorProvider = { colors.accent },
        onSeekPreview = { previewMs ->
            isScrubbing = true
            scrubPositionMsState.longValue = previewMs
            scrubFractionState.floatValue = if (safeDurationMs > 0L) {
                (previewMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            displayedSecondMsState.longValue = previewMs
        },
        onSeekFinished = { targetMs ->
            displayedSecondMsState.longValue = targetMs
            val targetFrac = if (safeDurationMs > 0L) {
                (targetMs.toFloat() / safeDurationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            scrubPositionMsState.longValue = targetMs
            scrubFractionState.floatValue = targetFrac
            onSeekTo(targetMs)
            seekScope.launch {
                progressAnimatable.snapTo(targetFrac)
                isScrubbing = false
            }
        },
        onSeekCancel = {
            isScrubbing = false
            val pos = positionMsFlow.value.coerceAtLeast(0L)
            displayedSecondMsState.longValue = pos
        },
    )

    SeekTimeLabelsRow(
        displayedPositionMsState = displayedSecondMsState,
        durationMs = safeDurationMs,
        textColorProvider = { colors.secondaryText },
    )
}

@Composable
private fun NowPlayingFlatSeekBar(
    durationMs: Long,
    progressFractionProvider: () -> Float,
    displayPositionMsProvider: () -> Long,
    trackColorProvider: () -> Color,
    activeColorProvider: () -> Color,
    onSeekPreview: (Long) -> Unit,
    onSeekFinished: (Long) -> Unit,
    onSeekCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }

    val railHeightState: State<Dp> = animateDpAsState(
        targetValue = if (isDragging) SEEK_RAIL_DRAG_HEIGHT_DP else SEEK_RAIL_REST_HEIGHT_DP,
        animationSpec = motion.dpSpring(),
        label = "seekRailHeight",
    )

    val latestDuration by rememberUpdatedState(durationMs)
    val latestOnPreview by rememberUpdatedState(onSeekPreview)
    val latestOnFinished by rememberUpdatedState(onSeekFinished)
    val latestOnCancel by rememberUpdatedState(onSeekCancel)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                val dur = latestDuration
                val pos = displayPositionMsProvider()
                val frac = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
                stateDescription = formatSeekStateDescription(pos, dur)
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = frac,
                    range = 0f..1f,
                )
                setProgress { targetFraction ->
                    if (dur <= 0L) return@setProgress false
                    val targetMs = (targetFraction.coerceIn(0f, 1f) * dur).toLong()
                    latestOnFinished(targetMs)
                    true
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val dur = latestDuration
                    if (dur <= 0L || size.width <= 0) return@awaitEachGesture

                    fun xToMs(x: Float): Long {
                        val frac = (x / size.width.toFloat()).coerceIn(0f, 1f)
                        return (frac * dur).toLong()
                    }

                    val touchSlop = viewConfiguration.touchSlop
                    var horizontalDragged = false
                    var cancelled = false
                    var currentMs = xToMs(down.position.x)
                    isDragging = true
                    latestOnPreview(currentMs)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.changedToUpIgnoreConsumed()) {
                            change.consume()
                            break
                        }
                        if (change.isConsumed) {
                            cancelled = true
                            break
                        }

                        val totalDx = abs(change.position.x - down.position.x)
                        val totalDy = abs(change.position.y - down.position.y)

                        if (!horizontalDragged) {
                            if (totalDy > touchSlop && totalDy > totalDx) {
                                cancelled = true
                                break
                            }
                            if (totalDx > touchSlop) {
                                horizontalDragged = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                change.consume()
                                currentMs = xToMs(change.position.x)
                                latestOnPreview(currentMs)
                            }
                        } else {
                            if (change.positionChange() != Offset.Zero) {
                                change.consume()
                                currentMs = xToMs(change.position.x)
                                latestOnPreview(currentMs)
                            }
                        }
                    }

                    isDragging = false
                    if (cancelled) {
                        latestOnCancel()
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnFinished(currentMs)
                    }
                }
            },
    ) {
        val railHeightPx = railHeightState.value.toPx()
        val top = (size.height - railHeightPx) * 0.5f
        val cornerRadius = CornerRadius(railHeightPx * 0.5f, railHeightPx * 0.5f)
        val width = size.width.coerceAtLeast(0f)

        drawRoundRect(
            color = trackColorProvider(),
            topLeft = Offset(0f, top),
            size = Size(width, railHeightPx),
            cornerRadius = cornerRadius,
        )

        val fraction = progressFractionProvider().coerceIn(0f, 1f)
        val fillWidth = (width * fraction).coerceIn(0f, width)
        if (fillWidth > 0f) {
            drawRoundRect(
                color = activeColorProvider(),
                topLeft = Offset(0f, top),
                size = Size(fillWidth, railHeightPx),
                cornerRadius = cornerRadius,
            )
        }
    }
}

@Composable
private fun SeekTimeLabelsRow(
    displayedPositionMsState: State<Long>,
    durationMs: Long,
    textColorProvider: () -> Color,
) {
    val displayedMs = displayedPositionMsState.value
    val tabularStyle = remember {
        TextStyle(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        VayuColorText(
            text = formatTime(displayedMs),
            style = tabularStyle,
            color = textColorProvider,
            maxLines = 1,
        )
        VayuColorText(
            text = formatRemainingTime(displayedMs, durationMs),
            style = tabularStyle,
            color = textColorProvider,
            maxLines = 1,
        )
    }
}

@Composable
private fun NowPlayingTransportRow(
    isPlaying: Boolean,
    canStepSeek: Boolean,
    playButtonScale: Float,
    onRewind10: () -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onForward10: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion

    val rewindCd = stringResource(R.string.now_playing_rewind_10)
    val forwardCd = stringResource(R.string.now_playing_forward_10)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 1. Rewind 10
        StepSeekButton(
            icon = VayuIcons.Rewind10,
            contentDescription = rewindCd,
            enabled = canStepSeek,
            onClick = onRewind10,
        )

        // 2. Previous
        val prevInteraction = remember { MutableInteractionSource() }
        val prevIndication = LocalIndication.current
        Box(
            modifier = Modifier
                .size(spacing.minTouchTarget)
                .pressScale(prevInteraction, enabled = true)
                .clip(CircleShape)
                .clickable(
                    enabled = true,
                    interactionSource = prevInteraction,
                    indication = prevIndication,
                    role = Role.Button,
                    onClick = onSkipPrevious,
                )
                .semantics { contentDescription = "Previous track" },
            contentAlignment = Alignment.Center,
        ) {
            VayuTintedIcon(
                imageVector = VayuIcons.Previous,
                contentDescription = null,
                tint = { colors.primaryText },
                modifier = Modifier.size(28.dp),
            )
        }

        // 3. Play / Pause (64dp filled accent circle, dark #211610 glyph)
        val playInteraction = remember { MutableInteractionSource() }
        val playIndication = LocalIndication.current
        Box(
            modifier = Modifier
                .size(PLAY_BUTTON_SIZE_DP)
                .scale(playButtonScale)
                .pressScale(playInteraction, enabled = true)
                .clip(CircleShape)
                .indication(playInteraction, playIndication)
                .drawBehind {
                    drawCircle(color = colors.accent)
                }
                .clickable(
                    enabled = true,
                    interactionSource = playInteraction,
                    indication = null,
                    role = Role.Button,
                    onClick = onTogglePlayPause,
                )
                .semantics {
                    contentDescription = if (isPlaying) "Pause" else "Play"
                },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = isPlaying,
                transitionSpec = {
                    (fadeIn(motion.shortTween(140)) + scaleIn(
                        initialScale = 0.85f,
                        animationSpec = motion.floatSpring(),
                    )) togetherWith (fadeOut(motion.shortTween(120)) + scaleOut(
                        targetScale = 0.85f,
                        animationSpec = motion.floatSpring(),
                    ))
                },
                label = "playPauseIcon",
            ) { playing ->
                VayuTintedIcon(
                    imageVector = if (playing) VayuIcons.Pause else VayuIcons.Play,
                    contentDescription = null,
                    tint = { NOW_PLAYING_PLAY_GLYPH_COLOR },
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        // 4. Next
        val nextInteraction = remember { MutableInteractionSource() }
        val nextIndication = LocalIndication.current
        Box(
            modifier = Modifier
                .size(spacing.minTouchTarget)
                .pressScale(nextInteraction, enabled = true)
                .clip(CircleShape)
                .clickable(
                    enabled = true,
                    interactionSource = nextInteraction,
                    indication = nextIndication,
                    role = Role.Button,
                    onClick = onSkipNext,
                )
                .semantics { contentDescription = "Next track" },
            contentAlignment = Alignment.Center,
        ) {
            VayuTintedIcon(
                imageVector = VayuIcons.Next,
                contentDescription = null,
                tint = { colors.primaryText },
                modifier = Modifier.size(28.dp),
            )
        }

        // 5. Forward 10
        StepSeekButton(
            icon = VayuIcons.Forward10,
            contentDescription = forwardCd,
            enabled = canStepSeek,
            onClick = onForward10,
        )
    }
}

@Composable
private fun StepSeekButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Box(
        modifier = Modifier
            .size(spacing.minTouchTarget)
            .alpha(if (enabled) 1f else 0.38f)
            .pressScale(interactionSource, enabled = enabled)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .indication(interactionSource, indication),
            contentAlignment = Alignment.Center,
        ) {
            VayuTintedIcon(
                imageVector = icon,
                contentDescription = null,
                tint = { colors.primaryText },
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun NowPlayingBottomDock(
    showLyrics: Boolean,
    isQueueHighlighted: Boolean,
    onToggleLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenModes: () -> Unit,
    modesMenu: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val shapes = VayuThemeTokens.shapes
    val showLabels = LocalDensity.current.fontScale <= DOCK_LABEL_HIDE_FONT_SCALE

    val lyricsLabel = stringResource(R.string.now_playing_action_lyrics)
    val queueLabel = stringResource(R.string.now_playing_action_queue)
    val modesLabel = stringResource(R.string.now_playing_action_modes)

    GlassSurface(
        style = GlassStyle.Floating,
        shape = shapes.pill,
        veilAlphaOverride = DOCK_DARK_VEIL_ALPHA,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DockActionItem(
                icon = VayuIcons.Lyrics,
                label = lyricsLabel,
                showLabel = showLabels,
                isActive = showLyrics,
                activeColorProvider = { colors.accent },
                inactiveColorProvider = { colors.primaryText },
                onClick = onToggleLyrics,
                modifier = Modifier.weight(1f),
            )

            DockActionItem(
                icon = VayuIcons.Queue,
                label = queueLabel,
                showLabel = showLabels,
                isActive = isQueueHighlighted,
                activeColorProvider = { colors.accent },
                inactiveColorProvider = { colors.primaryText },
                onClick = onOpenQueue,
                modifier = Modifier.weight(1f),
            )

            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                DockActionItem(
                    icon = VayuIcons.Modes,
                    label = modesLabel,
                    showLabel = showLabels,
                    isActive = false,
                    activeColorProvider = { colors.accent },
                    inactiveColorProvider = { colors.primaryText },
                    onClick = onOpenModes,
                    modifier = Modifier.fillMaxWidth(),
                )
                modesMenu()
            }
        }
    }
}

@Composable
private fun DockActionItem(
    icon: ImageVector,
    label: String,
    showLabel: Boolean,
    isActive: Boolean,
    activeColorProvider: () -> Color,
    inactiveColorProvider: () -> Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shapes = VayuThemeTokens.shapes
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Column(
        modifier = modifier
            .heightIn(min = spacing.minTouchTarget)
            .pressScale(interactionSource, enabled = true)
            .clip(shapes.pill)
            .clickable(
                enabled = true,
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = label
                if (isActive) {
                    selected = true
                }
            }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        VayuTintedIcon(
            imageVector = icon,
            contentDescription = null,
            tint = { if (isActive) activeColorProvider() else inactiveColorProvider() },
            modifier = Modifier.size(20.dp),
        )
        if (showLabel) {
            Spacer(modifier = Modifier.height(2.dp))
            VayuColorText(
                text = label,
                style = TextStyle(
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                ),
                color = { if (isActive) activeColorProvider() else inactiveColorProvider() },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NowPlayingOptionsMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    appColors: VayuColors,
    track: Track,
    playbackState: PlaybackUiState,
    sleepTimerState: SleepTimerState,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onAddToQueue: () -> Unit,
    onGoToAlbum: () -> Unit,
    onGoToArtist: () -> Unit,
    onShareFile: () -> Unit,
    onShowTrackInfo: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenFocusMode: () -> Unit,
    onOpenBedsideMode: () -> Unit,
    onOpenPlaybackSettings: () -> Unit,
    onDeleteTrack: () -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = appColors.primarySurface,
    ) {
        DropdownMenuItem(
            text = {
                Text(
                    text = if (playbackState.shuffleEnabled) "Shuffle · On" else "Shuffle · Off",
                    color = if (playbackState.shuffleEnabled) appColors.accentText else appColors.primaryText,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = null,
                    tint = if (playbackState.shuffleEnabled) appColors.accent else appColors.secondaryText,
                )
            },
            onClick = {
                onDismiss()
                onToggleShuffle()
            },
        )
        DropdownMenuItem(
            text = {
                val repeatText = when (playbackState.repeatMode) {
                    RepeatMode.OFF -> "Repeat · Off"
                    RepeatMode.ALL -> "Repeat · All"
                    RepeatMode.ONE -> "Repeat · One"
                }
                Text(
                    text = repeatText,
                    color = if (playbackState.repeatMode != RepeatMode.OFF) appColors.accentText else appColors.primaryText,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = if (playbackState.repeatMode == RepeatMode.ONE) {
                        Icons.Rounded.RepeatOne
                    } else {
                        Icons.Rounded.Repeat
                    },
                    contentDescription = null,
                    tint = if (playbackState.repeatMode != RepeatMode.OFF) appColors.accent else appColors.secondaryText,
                )
            },
            onClick = {
                onDismiss()
                onCycleRepeat()
            },
        )
        DropdownMenuItem(
            text = { Text("Add to playlist", color = appColors.primaryText) },
            onClick = {
                onDismiss()
                onAddToPlaylist()
            },
        )
        DropdownMenuItem(
            text = { Text("Add to queue", color = appColors.primaryText) },
            onClick = {
                onDismiss()
                onAddToQueue()
            },
        )
        DropdownMenuItem(
            text = { Text("Go to album", color = appColors.primaryText) },
            onClick = {
                onDismiss()
                onGoToAlbum()
            },
        )
        DropdownMenuItem(
            text = { Text("Go to artist", color = appColors.primaryText) },
            onClick = {
                onDismiss()
                onGoToArtist()
            },
        )
        DropdownMenuItem(
            text = { Text("Share file", color = appColors.primaryText) },
            onClick = {
                onDismiss()
                onShareFile()
            },
        )
        DropdownMenuItem(
            text = { Text("Track information", color = appColors.primaryText) },
            onClick = {
                onDismiss()
                onShowTrackInfo()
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
                Text(timerText, color = appColors.primaryText)
            },
            onClick = {
                onDismiss()
                onOpenSleepTimer()
            },
        )
        DropdownMenuItem(
            text = { Text("Equalizer", color = appColors.primaryText) },
            onClick = {
                onDismiss()
                onOpenEqualizer()
            },
        )
        DropdownMenuItem(
            text = { Text("Focus mode", color = appColors.primaryText) },
            onClick = {
                onDismiss()
                onOpenFocusMode()
            },
        )
        DropdownMenuItem(
            text = { Text("Bedside mode", color = appColors.primaryText) },
            onClick = {
                onDismiss()
                onOpenBedsideMode()
            },
        )
        DropdownMenuItem(
            text = { Text("Playback settings", color = appColors.primaryText) },
            onClick = {
                onDismiss()
                onOpenPlaybackSettings()
            },
        )
        DropdownMenuItem(
            text = { Text("Delete from device", color = appColors.error) },
            onClick = {
                onDismiss()
                onDeleteTrack()
            },
        )
    }
}

@Composable
internal fun NowPlayingAmbientBackdrop(
    dynamicVisuals: DynamicNowPlayingVisuals,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    Box(modifier = modifier.fillMaxSize()) {
        dynamicVisuals.backdropBitmap?.let { backdrop ->
            val imageBitmap = remember(backdrop) { backdrop.asImageBitmap() }
            Image(
                bitmap = imageBitmap,
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(48.dp)
                    .alpha(if (colors.isLight) 0.10f else 0.14f),
            )
        }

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

internal const val SEEK_STEP_MS = 10_000L
private const val DISMISS_DRAG_THRESHOLD_PX = 120f
private const val SEEK_SMOOTH_DURATION_MS = 180
private const val SEEK_SMOOTH_THRESHOLD_MS = 1_200L
private const val DOCK_DARK_VEIL_ALPHA = 0.72f
private const val DOCK_LABEL_HIDE_FONT_SCALE = 1.2f

private val TOP_BAR_HORIZONTAL_PADDING_DP = 12.dp
private val SCREEN_CONTENT_PADDING_DP = 24.dp
private val DOCK_HORIZONTAL_MARGIN_DP = 20.dp
private val DOCK_BOTTOM_SPACING_DP = 16.dp
private val COVER_MAX_COMPACT_DP = 310.dp
private val COVER_MAX_LARGE_DP = 420.dp
private val PORTRAIT_MAX_CONTENT_WIDTH_DP = 520.dp
private val TWO_PANE_MAX_WIDTH_DP = 1120.dp
private val TWO_PANE_CONTROLS_MAX_WIDTH_DP = 540.dp
private val PLAY_BUTTON_SIZE_DP = 64.dp
private val SEEK_RAIL_REST_HEIGHT_DP = 5.dp
private val SEEK_RAIL_DRAG_HEIGHT_DP = 8.dp
private val NOW_PLAYING_PLAY_GLYPH_COLOR = Color(0xFF211610)
private val NowPlayingCoverShape = RoundedCornerShape(24.dp)
private val NowPlayingCodecTagShape = RoundedCornerShape(6.dp)
