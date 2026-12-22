package com.example.vayu.ui.player

import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.vayu.R
import com.example.vayu.core.designsystem.GlassStyle
import com.example.vayu.core.designsystem.GlassSurface
import com.example.vayu.core.designsystem.SurfaceRole
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.VayuAlwaysDarkScope
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuColors
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.resolveCoverShape
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LyricsStyle
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.model.PlaybackSpeedPitch
import com.example.vayu.core.model.SleepTimerMath
import com.example.vayu.core.model.SleepTimerMode
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.TechnicalAudioInfo
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverColorSample
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.lyrics.model.LyricsUiState
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.playback.TrackArtworkRequest
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.adaptive.VayuAdaptiveLayoutInfo
import com.example.vayu.ui.components.TrackArtworkBox
import com.example.vayu.ui.navigation.LocalAnimatedVisibilityScope
import com.example.vayu.ui.navigation.LocalSharedTransitionScope
import com.example.vayu.ui.navigation.SharedCoverMemoryKeyRegistry
import com.example.vayu.ui.navigation.SharedCoverType
import com.example.vayu.ui.navigation.VayuDestinationType
import com.example.vayu.ui.navigation.buildSharedCoverKey
import com.example.vayu.ui.navigation.buildTransitionSpecTable
import com.example.vayu.ui.navigation.rememberPredictiveBackProgress
import com.example.vayu.ui.navigation.selectTransitionKind
import com.example.vayu.ui.navigation.sharedCoverBounds
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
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

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    lyricsState: LyricsUiState,
    sleepTimerState: SleepTimerState = SleepTimerState(),
    playbackSpeed: Float = PlaybackSpeedPitch.DEFAULT_SPEED,
    playbackPitchSemitones: Float = PlaybackSpeedPitch.DEFAULT_PITCH_SEMITONES,
    scopeConfig: LibraryScopeConfig = LibraryScopeConfig(),
    favoriteIds: Set<Long> = emptySet(),
    queuePulseTick: Int,
    isFavorite: Boolean = false,
    onCollapse: () -> Unit,
    onOpenQueue: () -> Unit = {},
    onTapQueueTrack: (Int) -> Unit = {},
    onUnavailableQueueTap: () -> Unit = {},
    onRemoveQueueTrack: (Int) -> Unit = {},
    onRemoveQueueIndices: (Set<Int>) -> Unit = {},
    onPlayTracks: (List<Track>) -> Unit = {},
    onPlayNextTracks: (List<Track>) -> Unit = {},
    onAddTracksToQueue: (List<Track>) -> Unit = {},
    onAddTracksToPlaylist: (List<Track>) -> Unit = {},
    onSaveQueueAsPlaylist: () -> Unit = {},
    onSetFavorites: (List<Track>, Boolean) -> Unit = { _, _ -> },
    onMoveQueueTrack: (Int, Int) -> Unit = { _, _ -> },
    onClearQueue: () -> Unit = {},
    onReshuffleQueue: () -> Unit = {},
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
    onPlaybackSpeedChange: (Float) -> Unit = {},
    onPlaybackPitchChange: (Float) -> Unit = {},
    onResetSpeedPitch: () -> Unit = {},
    onToggleFavorite: (Track) -> Unit = {},
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onShowTrackInfo: (Track) -> Unit,
    onShowAudioInfo: (Track) -> Unit,
    onOpenSongPostcard: ((Track) -> Unit)? = null,
    onDeleteTrack: (Track) -> Unit = {},
    onDeleteTracks: (List<Track>) -> Unit = { tracks -> tracks.firstOrNull()?.let(onDeleteTrack) },
    onRetryLyrics: () -> Unit,
    onChooseLyricsResult: () -> Unit,
    onImportLrcFile: () -> Unit,
    onPasteLyrics: () -> Unit,
    modifier: Modifier = Modifier,
    onStepTimingOffset: (Int) -> Unit = {},
    onResetTimingOffset: () -> Unit = {},
    sharedTransitionScope: SharedTransitionScope? = LocalSharedTransitionScope.current,
    animatedVisibilityScope: AnimatedVisibilityScope? = LocalAnimatedVisibilityScope.current,
    dynamicArtworkEnabled: Boolean = true,
    nowPlayingBackground: NowPlayingBackground = NowPlayingBackground.COVER_FILL,
    lyricsStyle: LyricsStyle = LyricsStyle.FANCY,
    keepScreenOnEnabled: Boolean = true,
    darkCoverPalette: CoverPalette? = null,
    coverColorSample: CoverColorSample? = null,
    visualizerEnabled: Boolean = false,
    isVisualizerLoopActive: Boolean = false,
    onToggleVisualizer: (Boolean) -> Unit = {},
    onSampleVisualizerFrame: (FloatArray, FloatArray, Boolean) -> Unit = { _, _, _ -> },
    onSampleVisualizerFeatures: ((FloatArray, FloatArray, FloatArray, Boolean, Float, Boolean) -> Unit)? = null,
    backEnabled: Boolean = true,
    onLyricsVisibilityChanged: (Boolean) -> Unit = {},
    sourcePlaylistId: Long? = null,
    sourcePlaylistName: String? = null,
    onOpenSourcePlaylist: (Long) -> Unit = {},
) {
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var activeDockPanel by rememberSaveable { mutableStateOf(DockPanel.None) }
    var showMoreOptionsSheet by rememberSaveable { mutableStateOf(false) }

    val latestOnLyricsVisibilityChanged by rememberUpdatedState(onLyricsVisibilityChanged)
    val isLyricsShown = showLyrics || activeDockPanel == DockPanel.Lyrics
    androidx.compose.runtime.DisposableEffect(isLyricsShown) {
        latestOnLyricsVisibilityChanged(isLyricsShown)
        onDispose {
            latestOnLyricsVisibilityChanged(false)
        }
    }

    LaunchedEffect(backEnabled) {
        if (!backEnabled) {
            if (activeDockPanel != DockPanel.None) {
                activeDockPanel = DockPanel.None
            }
            if (showMoreOptionsSheet) {
                showMoreOptionsSheet = false
            }
        }
    }

    val track = playbackState.currentTrack
    if (track == null) {
        activeDockPanel = DockPanel.None
        showMoreOptionsSheet = false
        onCollapse()
        return
    }

    val motion = VayuThemeTokens.motion
    val backProgress = rememberPredictiveBackProgress(
        enabled = backEnabled && !showLyrics && activeDockPanel == DockPanel.None && !showMoreOptionsSheet,
        reducedMotion = motion.reducedMotion,
        onCommit = {
            activeDockPanel = DockPanel.None
            onCollapse()
        },
    )
    val lyricsTransition = remember(motion) {
        buildTransitionSpecTable(
            motion = motion,
            tabEnter = EnterTransition.None,
            tabExit = ExitTransition.None,
        ).getValue(
            selectTransitionKind(
                destinationType = VayuDestinationType.OVERLAY_MODE,
                reducedMotion = motion.reducedMotion,
            ),
        )
    }

    VayuAlwaysDarkScope(
        darkCoverPalette = darkCoverPalette,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
    ) { appColors ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = backProgress.value
                    if (p > 0f && !motion.reducedMotion) {
                        translationY = size.height * 0.14f * p
                        val s = 1f - 0.04f * p
                        scaleX = s
                        scaleY = s
                        alpha = 1f - 0.25f * p
                    }
                },
        ) {
            NowPlayingScreenContent(
                track = track,
                playbackState = playbackState,
                positionMsFlow = positionMsFlow,
                lyricsState = lyricsState,
                sleepTimerState = sleepTimerState,
                playbackSpeed = playbackSpeed,
                playbackPitchSemitones = playbackPitchSemitones,
                scopeConfig = scopeConfig,
                favoriteIds = favoriteIds,
                dynamicArtworkEnabled = dynamicArtworkEnabled,
                nowPlayingBackground = nowPlayingBackground,
                lyricsStyle = lyricsStyle,
                coverColorSample = coverColorSample,
                appColors = appColors,
                sharedTransitionScope = sharedTransitionScope,
                animatedVisibilityScope = animatedVisibilityScope,
                queuePulseTick = queuePulseTick,
                isFavorite = isFavorite,
                showLyrics = showLyrics,
                activeDockPanel = activeDockPanel,
                showMoreOptionsSheet = showMoreOptionsSheet,
                isControlsVisible = !showLyrics,
                onShowMoreOptionsChange = { showMoreOptionsSheet = it },
                onSelectDockPanel = { target ->
                    activeDockPanel = toggleDockPanel(activeDockPanel, target)
                },
                onCloseDockPanel = {
                    activeDockPanel = dismissDockPanel()
                },
                onExpandLyricsFromPanel = {
                    activeDockPanel = dismissDockPanel()
                    showLyrics = true
                },
                onCollapse = {
                    activeDockPanel = resolveDockPanelOnNavigateAway()
                    onCollapse()
                },
                onTapQueueTrack = onTapQueueTrack,
                onUnavailableQueueTap = onUnavailableQueueTap,
                onRemoveQueueTrack = onRemoveQueueTrack,
                onRemoveQueueIndices = onRemoveQueueIndices,
                onPlayTracks = onPlayTracks,
                onPlayNextTracks = onPlayNextTracks,
                onAddTracksToQueue = onAddTracksToQueue,
                onAddTracksToPlaylist = onAddTracksToPlaylist,
                onSaveQueueAsPlaylist = onSaveQueueAsPlaylist,
                onSetFavorites = onSetFavorites,
                onMoveQueueTrack = onMoveQueueTrack,
                onClearQueue = {
                    activeDockPanel = resolveDockPanelOnNavigateAway()
                    onClearQueue()
                },
                onReshuffleQueue = onReshuffleQueue,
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
                onPlaybackSpeedChange = onPlaybackSpeedChange,
                onPlaybackPitchChange = onPlaybackPitchChange,
                onResetSpeedPitch = onResetSpeedPitch,
                onToggleFavorite = onToggleFavorite,
                onAddToQueue = onAddToQueue,
                onAddToPlaylist = onAddToPlaylist,
                onGoToAlbum = { t ->
                    activeDockPanel = resolveDockPanelOnNavigateAway()
                    onGoToAlbum(t)
                },
                onGoToArtist = { t ->
                    activeDockPanel = resolveDockPanelOnNavigateAway()
                    onGoToArtist(t)
                },
                onShowTrackInfo = onShowTrackInfo,
                onShowAudioInfo = onShowAudioInfo,
                onOpenSongPostcard = onOpenSongPostcard,
                onDeleteTrack = onDeleteTrack,
                onDeleteTracks = onDeleteTracks,
                visualizerEnabled = visualizerEnabled,
                isVisualizerLoopActive = isVisualizerLoopActive,
                onToggleVisualizer = onToggleVisualizer,
                onSampleVisualizerFrame = onSampleVisualizerFrame,
                onSampleVisualizerFeatures = onSampleVisualizerFeatures,
                sourcePlaylistId = sourcePlaylistId,
                sourcePlaylistName = sourcePlaylistName,
                onOpenSourcePlaylist = onOpenSourcePlaylist,
                modifier = Modifier.fillMaxSize(),
            )

            AnimatedVisibility(
                visible = showLyrics,
                enter = lyricsTransition.enter,
                exit = lyricsTransition.exit,
            ) {
                LyricsScreen(
                    track = track,
                    playbackState = playbackState,
                    lyricsState = lyricsState,
                    positionMsFlow = positionMsFlow,
                    dynamicArtworkEnabled = dynamicArtworkEnabled,
                    nowPlayingBackground = nowPlayingBackground,
                    lyricsStyle = lyricsStyle,
                    darkCoverPalette = darkCoverPalette,
                    coverColorSample = coverColorSample,
                    isVisible = showLyrics,
                    keepScreenOnEnabled = keepScreenOnEnabled,
                    appColorsOverride = appColors,
                    onCollapse = { showLyrics = false },
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipNext = onSkipNext,
                    onSkipPrevious = onSkipPrevious,
                    onSeekTo = onSeekTo,
                    onRetryLyrics = onRetryLyrics,
                    onChooseAnotherResult = onChooseLyricsResult,
                    onImportLrc = onImportLrcFile,
                    onPasteLyrics = onPasteLyrics,
                    onStepTimingOffset = onStepTimingOffset,
                    onResetTimingOffset = onResetTimingOffset,
                )
            }
        }
    }
}

private enum class CoverFadeDirection {
    BOTTOM,
    INNER_HORIZONTAL,
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun NowPlayingScreenContent(
    track: Track,
    playbackState: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    lyricsState: LyricsUiState,
    sleepTimerState: SleepTimerState,
    playbackSpeed: Float,
    playbackPitchSemitones: Float,
    scopeConfig: LibraryScopeConfig,
    favoriteIds: Set<Long>,
    dynamicArtworkEnabled: Boolean,
    nowPlayingBackground: NowPlayingBackground,
    lyricsStyle: LyricsStyle,
    coverColorSample: CoverColorSample?,
    appColors: VayuColors,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    queuePulseTick: Int,
    isFavorite: Boolean,
    showLyrics: Boolean,
    activeDockPanel: DockPanel,
    showMoreOptionsSheet: Boolean,
    isControlsVisible: Boolean,
    onShowMoreOptionsChange: (Boolean) -> Unit,
    onSelectDockPanel: (DockPanel) -> Unit,
    onCloseDockPanel: () -> Unit,
    onExpandLyricsFromPanel: () -> Unit,
    onCollapse: () -> Unit,
    onTapQueueTrack: (Int) -> Unit,
    onUnavailableQueueTap: () -> Unit,
    onRemoveQueueTrack: (Int) -> Unit,
    onRemoveQueueIndices: (Set<Int>) -> Unit,
    onPlayTracks: (List<Track>) -> Unit,
    onPlayNextTracks: (List<Track>) -> Unit,
    onAddTracksToQueue: (List<Track>) -> Unit,
    onAddTracksToPlaylist: (List<Track>) -> Unit,
    onSaveQueueAsPlaylist: () -> Unit,
    onSetFavorites: (List<Track>, Boolean) -> Unit,
    onMoveQueueTrack: (Int, Int) -> Unit,
    onClearQueue: () -> Unit,
    onReshuffleQueue: () -> Unit = {},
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
    onPlaybackSpeedChange: (Float) -> Unit = {},
    onPlaybackPitchChange: (Float) -> Unit = {},
    onResetSpeedPitch: () -> Unit = {},
    onToggleFavorite: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onGoToAlbum: (Track) -> Unit,
    onGoToArtist: (Track) -> Unit,
    onShowTrackInfo: (Track) -> Unit,
    onShowAudioInfo: (Track) -> Unit,
    onOpenSongPostcard: ((Track) -> Unit)? = null,
    onDeleteTrack: (Track) -> Unit,
    onDeleteTracks: (List<Track>) -> Unit,
    visualizerEnabled: Boolean = false,
    isVisualizerLoopActive: Boolean = false,
    onToggleVisualizer: (Boolean) -> Unit = {},
    onSampleVisualizerFrame: (FloatArray, FloatArray, Boolean) -> Unit = { _, _, _ -> },
    onSampleVisualizerFeatures: ((FloatArray, FloatArray, FloatArray, Boolean, Float, Boolean) -> Unit)? = null,
    sourcePlaylistId: Long? = null,
    sourcePlaylistName: String? = null,
    onOpenSourcePlaylist: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion
    val haptic = LocalHapticFeedback.current
    val adaptive = LocalVayuAdaptiveLayout.current

    val layoutMode = remember(adaptive) { selectNowPlayingLayoutMode(adaptive) }
    val layoutVariant = remember(adaptive, nowPlayingBackground) {
        selectNowPlayingLayoutVariant(adaptive, nowPlayingBackground)
    }
    val coverMaxDp = remember(layoutMode) { resolveNowPlayingCoverMaxDp(layoutMode) }

    var isQueueSelectionActive by remember { mutableStateOf(false) }
    var manualSeekTick by remember { mutableLongStateOf(0L) }
    var rootOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var dockBoundsInOverlay by remember { mutableStateOf<Rect?>(null) }
    var controlsBottomInOverlay by remember { mutableStateOf<Float?>(null) }
    val moreButtonFocusRequester = remember { FocusRequester() }
    val lyricsButtonFocusRequester = remember { FocusRequester() }
    val queueButtonFocusRequester = remember { FocusRequester() }
    val modesButtonFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isControlsVisible) {
        if (!isControlsVisible && activeDockPanel != DockPanel.None) {
            onCloseDockPanel()
        }
    }
    LaunchedEffect(activeDockPanel) {
        if (activeDockPanel != DockPanel.Queue) {
            isQueueSelectionActive = false
        }
    }

    val rawDurationMs = playbackState.durationMs
    val canStepSeek = playbackState.isLoaded && rawDurationMs > 0L

    val playButtonScale = rememberPlayButtonBounceScale(playbackState.isPlaying)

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

    var rapidSeekAnchorMs by remember(track.mediaStoreId) { mutableStateOf<Long?>(null) }
    var rapidSeekAnchorElapsedMs by remember(track.mediaStoreId) { mutableLongStateOf(0L) }

    val handleSeekTo: (Long) -> Unit = remember(onSeekTo, track.mediaStoreId) {
        { targetMs ->
            rapidSeekAnchorMs = targetMs
            rapidSeekAnchorElapsedMs = SystemClock.elapsedRealtime()
            onSeekTo(targetMs)
            manualSeekTick++
        }
    }

    var coverFlashSide by remember(track.mediaStoreId) { mutableStateOf<CoverDoubleTapSide?>(null) }
    var coverFlashTick by remember(track.mediaStoreId) { mutableIntStateOf(0) }
    val coverFlashAlpha = remember(track.mediaStoreId) { Animatable(0f) }

    LaunchedEffect(coverFlashTick, motion.reducedMotion) {
        if (coverFlashTick <= 0) return@LaunchedEffect
        if (motion.reducedMotion) {
            coverFlashAlpha.snapTo(1f)
            delay(COVER_FLASH_REDUCED_MOTION_HOLD_MS)
            coverFlashAlpha.snapTo(0f)
            coverFlashSide = null
        } else {
            coverFlashAlpha.snapTo(1f)
            coverFlashAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = COVER_FLASH_FADE_DURATION_MS,
                    easing = EaseOut,
                ),
            )
            coverFlashSide = null
        }
    }

    val triggerCoverStepSeek: (CoverDoubleTapSide, Boolean) -> Unit =
        remember(track.mediaStoreId, rawDurationMs, playbackState.isLoaded, onSeekTo, haptic) {
            { side, withFlashAndHaptic ->
                val now = SystemClock.elapsedRealtime()
                val basePos = if (now - rapidSeekAnchorElapsedMs <= RAPID_DOUBLE_TAP_WINDOW_MS) {
                    rapidSeekAnchorMs ?: positionMsFlow.value
                } else {
                    positionMsFlow.value
                }
                val target = when (side) {
                    CoverDoubleTapSide.REWIND -> computeRewind10TargetMs(
                        currentPositionMs = basePos,
                        durationMs = rawDurationMs,
                        isLoaded = playbackState.isLoaded,
                    )
                    CoverDoubleTapSide.FORWARD -> computeForward10TargetMs(
                        currentPositionMs = basePos,
                        durationMs = rawDurationMs,
                        isLoaded = playbackState.isLoaded,
                    )
                }
                if (target != null) {
                    rapidSeekAnchorMs = target
                    rapidSeekAnchorElapsedMs = now
                    onSeekTo(target)
                    manualSeekTick++
                    if (withFlashAndHaptic) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        coverFlashSide = side
                        coverFlashTick++
                    }
                }
            }
        }

    val swipeDownDismissModifier = Modifier.pointerInput(showLyrics) {
        if (!showLyrics) {
            var dragDownAccumulated = 0f
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val touchSlop = viewConfiguration.touchSlop
                var verticalLocked = false
                dragDownAccumulated = 0f
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (change.changedToUpIgnoreConsumed()) {
                        if (verticalLocked && dragDownAccumulated > DISMISS_DRAG_THRESHOLD_PX) {
                            onCollapse()
                        }
                        break
                    }
                    val totalDx = abs(change.position.x - down.position.x)
                    val totalDy = change.position.y - down.position.y
                    if (!verticalLocked) {
                        if (totalDy > touchSlop && totalDy > totalDx) {
                            verticalLocked = true
                            dragDownAccumulated = totalDy
                            change.consume()
                        } else if (totalDx > touchSlop && totalDx > abs(totalDy)) {
                            break
                        }
                    } else {
                        val dy = change.positionChange().y
                        if (dy > 0f) dragDownAccumulated += dy
                        change.consume()
                    }
                }
            }
        }
    }

    val readabilityOverlayColor = remember(dynamicArtworkEnabled, appColors.background) {
        resolveReadabilityOverlayColor(
            dynamicArtworkEnabled = dynamicArtworkEnabled,
            darkBackgroundToken = appColors.background,
        )
    }
    val surfaceStyle = LocalSurfaceStyle.current
    val rippleState = rememberPlayerRippleState()

    val updateDockBounds: (Offset, Int, Int) -> Unit = { pos, width, height ->
        dockBoundsInOverlay = Rect(
            left = pos.x - rootOriginInRoot.x,
            top = pos.y - rootOriginInRoot.y,
            right = pos.x - rootOriginInRoot.x + width,
            bottom = pos.y - rootOriginInRoot.y + height,
        )
    }
    val updateControlsBottom: (Offset, Int) -> Unit = { pos, height ->
        controlsBottomInOverlay = (pos.y - rootOriginInRoot.y) + height.toFloat()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootOriginInRoot = coords.positionInRoot()
            },
    ) {
        NowPlayingBackgroundLayer(
            track = track,
            nowPlayingBackground = nowPlayingBackground,
            dynamicArtworkEnabled = dynamicArtworkEnabled,
            colorSample = coverColorSample,
            modifier = Modifier.fillMaxSize(),
        )

        PlayerScreenRippleOverlay(
            rippleState = rippleState,
            rippleColorProvider = {
                if (surfaceStyle == SurfaceStyle.FLAT) appColors.primaryText else appColors.accent
            },
        )

        when (layoutVariant) {
            NowPlayingLayoutVariant.COVER_FILL_PORTRAIT -> {
                CoverFillPortraitLayout(
                    track = track,
                    playbackState = playbackState,
                    positionMsFlow = positionMsFlow,
                    sleepTimerState = sleepTimerState,
                    showSpeedPitchBadge = PlaybackSpeedPitch.isModified(playbackSpeed, playbackPitchSemitones),
                    optionsStateDescription = PlaybackSpeedPitch.formatOptionsButtonStateDescription(
                        playbackSpeed,
                        playbackPitchSemitones,
                    ),
                    isFavorite = isFavorite,
                    showLyrics = showLyrics,
                    isControlsVisible = isControlsVisible,
                    isQueueHighlighted = isQueueHighlighted,
                    activeDockPanel = activeDockPanel,
                    codecTag = codecTag,
                    canStepSeek = canStepSeek,
                    playButtonScale = playButtonScale,
                    manualSeekTick = manualSeekTick,
                    readabilityOverlayColor = readabilityOverlayColor,
                    coverFlashSide = coverFlashSide,
                    coverFlashAlphaProvider = { coverFlashAlpha.value },
                    moreButtonFocusRequester = moreButtonFocusRequester,
                    lyricsButtonFocusRequester = lyricsButtonFocusRequester,
                    queueButtonFocusRequester = queueButtonFocusRequester,
                    modesButtonFocusRequester = modesButtonFocusRequester,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    swipeDownDismissModifier = swipeDownDismissModifier,
                    onCollapse = onCollapse,
                    onToggleFavorite = { onToggleFavorite(track) },
                    onOpenMore = {
                        onCloseDockPanel()
                        onShowMoreOptionsChange(true)
                    },
                    onOpenSleepTimer = onOpenSleepTimer,
                    onShowAudioInfo = { onShowAudioInfo(track) },
                    onSeekTo = handleSeekTo,
                    onCoverDoubleTapSeek = { side -> triggerCoverStepSeek(side, true) },
                    onCoverA11yStepSeek = { side -> triggerCoverStepSeek(side, false) },
                    onSkipPrevious = onSkipPrevious,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipNext = onSkipNext,
                    onTransportActivated = rippleState::trigger,
                    onSelectDockPanel = onSelectDockPanel,
                    onDockBoundsChanged = updateDockBounds,
                    onControlsBottomChanged = updateControlsBottom,
                    visualizerEnabled = visualizerEnabled,
                    isVisualizerLoopActive = isVisualizerLoopActive,
                    coverColorSample = coverColorSample,
                    onSampleVisualizerFrame = onSampleVisualizerFrame,
                    onSampleVisualizerFeatures = onSampleVisualizerFeatures,
                    sourcePlaylistId = sourcePlaylistId,
                    sourcePlaylistName = sourcePlaylistName,
                    onOpenSourcePlaylist = onOpenSourcePlaylist,
                )
            }

            NowPlayingLayoutVariant.COVER_FILL_TWO_PANE_LANDSCAPE,
            NowPlayingLayoutVariant.COVER_FILL_TWO_PANE_EXPANDED -> {
                val isExpanded = layoutVariant == NowPlayingLayoutVariant.COVER_FILL_TWO_PANE_EXPANDED
                CoverFillTwoPaneLayout(
                    track = track,
                    playbackState = playbackState,
                    positionMsFlow = positionMsFlow,
                    sleepTimerState = sleepTimerState,
                    isExpanded = isExpanded,
                    showSpeedPitchBadge = PlaybackSpeedPitch.isModified(playbackSpeed, playbackPitchSemitones),
                    optionsStateDescription = PlaybackSpeedPitch.formatOptionsButtonStateDescription(
                        playbackSpeed,
                        playbackPitchSemitones,
                    ),
                    isFavorite = isFavorite,
                    showLyrics = showLyrics,
                    isControlsVisible = isControlsVisible,
                    isQueueHighlighted = isQueueHighlighted,
                    activeDockPanel = activeDockPanel,
                    codecTag = codecTag,
                    canStepSeek = canStepSeek,
                    playButtonScale = playButtonScale,
                    manualSeekTick = manualSeekTick,
                    readabilityOverlayColor = readabilityOverlayColor,
                    coverFlashSide = coverFlashSide,
                    coverFlashAlphaProvider = { coverFlashAlpha.value },
                    moreButtonFocusRequester = moreButtonFocusRequester,
                    lyricsButtonFocusRequester = lyricsButtonFocusRequester,
                    queueButtonFocusRequester = queueButtonFocusRequester,
                    modesButtonFocusRequester = modesButtonFocusRequester,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    swipeDownDismissModifier = swipeDownDismissModifier,
                    onCollapse = onCollapse,
                    onToggleFavorite = { onToggleFavorite(track) },
                    onOpenMore = {
                        onCloseDockPanel()
                        onShowMoreOptionsChange(true)
                    },
                    onOpenSleepTimer = onOpenSleepTimer,
                    onShowAudioInfo = { onShowAudioInfo(track) },
                    onSeekTo = handleSeekTo,
                    onCoverDoubleTapSeek = { side -> triggerCoverStepSeek(side, true) },
                    onCoverA11yStepSeek = { side -> triggerCoverStepSeek(side, false) },
                    onSkipPrevious = onSkipPrevious,
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipNext = onSkipNext,
                    onTransportActivated = rippleState::trigger,
                    onSelectDockPanel = onSelectDockPanel,
                    onDockBoundsChanged = updateDockBounds,
                    onControlsBottomChanged = updateControlsBottom,
                    visualizerEnabled = visualizerEnabled,
                    isVisualizerLoopActive = isVisualizerLoopActive,
                    coverColorSample = coverColorSample,
                    onSampleVisualizerFrame = onSampleVisualizerFrame,
                    onSampleVisualizerFeatures = onSampleVisualizerFeatures,
                    sourcePlaylistId = sourcePlaylistId,
                    sourcePlaylistName = sourcePlaylistName,
                    onOpenSourcePlaylist = onOpenSourcePlaylist,
                )
            }

            NowPlayingLayoutVariant.CLASSIC_PORTRAIT -> {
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
                            isCoverFill = false,
                            isFavorite = isFavorite,
                            showSpeedPitchBadge = PlaybackSpeedPitch.isModified(playbackSpeed, playbackPitchSemitones),
                            optionsStateDescription = PlaybackSpeedPitch.formatOptionsButtonStateDescription(
                                playbackSpeed,
                                playbackPitchSemitones,
                            ),
                            moreButtonFocusRequester = moreButtonFocusRequester,
                            onCollapse = onCollapse,
                            onToggleFavorite = { onToggleFavorite(track) },
                            onOpenMore = {
                                onCloseDockPanel()
                                onShowMoreOptionsChange(true)
                            },
                            sourcePlaylistId = sourcePlaylistId,
                            sourcePlaylistName = sourcePlaylistName,
                            onOpenSourcePlaylist = onOpenSourcePlaylist,
                            modifier = swipeDownDismissModifier,
                        )

                        NowPlayingSleepTimerPill(
                            sleepTimerState = sleepTimerState,
                            onOpenSleepTimer = onOpenSleepTimer,
                        )

                        val classicPortraitScroll = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = SCREEN_CONTENT_PADDING_DP)
                                .verticalScroll(classicPortraitScroll),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Spacer(
                                modifier = Modifier
                                    .weight(0.18f, fill = true)
                                    .heightIn(min = 8.dp),
                            )

                            BoxWithConstraints(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                val coverSize = minOf(maxWidth, coverMaxDp)
                                NowPlayingInteractiveCover(
                                    track = track,
                                    canStepSeek = canStepSeek,
                                    allowVerticalCollapse = { classicPortraitScroll.value == 0 },
                                    gesturesEnabled = !showLyrics,
                                    coverFlashSide = coverFlashSide,
                                    coverFlashAlphaProvider = { coverFlashAlpha.value },
                                    onDoubleTapSeek = { side -> triggerCoverStepSeek(side, true) },
                                    onA11yStepSeek = { side -> triggerCoverStepSeek(side, false) },
                                    onSkipNext = onSkipNext,
                                    onSkipPrevious = onSkipPrevious,
                                    onCollapse = onCollapse,
                                    modifier = Modifier.size(coverSize),
                                ) {
                                    NowPlayingSharedArtwork(
                                        track = track,
                                        coverSizeDp = coverSize,
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        visualizerEnabled = visualizerEnabled,
                                        isVisualizerLoopActive = isVisualizerLoopActive,
                                        isPlaying = playbackState.isPlaying,
                                        coverColorSample = coverColorSample,
                                        onSampleVisualizerFrame = onSampleVisualizerFrame,
                                        onSampleVisualizerFeatures = onSampleVisualizerFeatures,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(spacing.component))

                            NowPlayingTrackMetadata(
                                track = track,
                                codecTag = codecTag,
                                onShowAudioInfo = { onShowAudioInfo(track) },
                            )

                            Spacer(
                                modifier = Modifier.height(
                                    if (codecTag != null) 4.dp else 6.dp,
                                ),
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coords ->
                                        updateControlsBottom(coords.positionInRoot(), coords.size.height)
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                NowPlayingSeekControlSection(
                                    trackId = track.mediaStoreId,
                                    positionMsFlow = positionMsFlow,
                                    durationMs = rawDurationMs,
                                    isPlaying = playbackState.isPlaying,
                                    isVisible = isControlsVisible,
                                    manualSeekTick = manualSeekTick,
                                    onSeekTo = handleSeekTo,
                                )

                                Spacer(modifier = Modifier.height(spacing.compact))

                                NowPlayingTransportRow(
                                    isPlaying = playbackState.isPlaying,
                                    playButtonScale = playButtonScale,
                                    onSkipPrevious = onSkipPrevious,
                                    onTogglePlayPause = onTogglePlayPause,
                                    onSkipNext = onSkipNext,
                                    useDeepQuickPress = true,
                                    onButtonActivated = rippleState::trigger,
                                )
                            }

                            Spacer(
                                modifier = Modifier
                                    .weight(0.82f, fill = true)
                                    .heightIn(min = spacing.compact),
                            )
                        }

                        Spacer(modifier = Modifier.height(spacing.compact))

                        NowPlayingBottomDock(
                            activeDockPanel = activeDockPanel,
                            isQueueHighlighted = isQueueHighlighted,
                            lyricsButtonFocusRequester = lyricsButtonFocusRequester,
                            queueButtonFocusRequester = queueButtonFocusRequester,
                            modesButtonFocusRequester = modesButtonFocusRequester,
                            onSelectDockPanel = onSelectDockPanel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = DOCK_HORIZONTAL_MARGIN_DP)
                                .padding(bottom = DOCK_BOTTOM_SPACING_DP)
                                .onGloballyPositioned { coords ->
                                    val sz = coords.size
                                    updateDockBounds(coords.positionInRoot(), sz.width, sz.height)
                                },
                        )
                    }
                }
            }

            NowPlayingLayoutVariant.CLASSIC_TWO_PANE_LANDSCAPE,
            NowPlayingLayoutVariant.CLASSIC_TWO_PANE_EXPANDED -> {
                val isExpanded = layoutVariant == NowPlayingLayoutVariant.CLASSIC_TWO_PANE_EXPANDED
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
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight()
                                .padding(
                                    horizontal = if (isExpanded) spacing.component else spacing.compact,
                                    vertical = spacing.compact,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            val artSize = minOf(maxWidth, maxHeight, coverMaxDp)
                            NowPlayingInteractiveCover(
                                track = track,
                                canStepSeek = canStepSeek,
                                allowVerticalCollapse = { true },
                                gesturesEnabled = !showLyrics,
                                coverFlashSide = coverFlashSide,
                                coverFlashAlphaProvider = { coverFlashAlpha.value },
                                onDoubleTapSeek = { side -> triggerCoverStepSeek(side, true) },
                                onA11yStepSeek = { side -> triggerCoverStepSeek(side, false) },
                                onSkipNext = onSkipNext,
                                onSkipPrevious = onSkipPrevious,
                                onCollapse = onCollapse,
                                modifier = Modifier.size(artSize),
                            ) {
                                NowPlayingSharedArtwork(
                                    track = track,
                                    coverSizeDp = artSize,
                                    sharedTransitionScope = sharedTransitionScope,
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    visualizerEnabled = visualizerEnabled,
                                    isVisualizerLoopActive = isVisualizerLoopActive,
                                    isPlaying = playbackState.isPlaying,
                                    coverColorSample = coverColorSample,
                                    onSampleVisualizerFrame = onSampleVisualizerFrame,
                                    onSampleVisualizerFeatures = onSampleVisualizerFeatures,
                                    modifier = Modifier.fillMaxSize(),
                                )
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
                                    isCoverFill = false,
                                    isFavorite = isFavorite,
                                    showSpeedPitchBadge = PlaybackSpeedPitch.isModified(playbackSpeed, playbackPitchSemitones),
                                    optionsStateDescription = PlaybackSpeedPitch.formatOptionsButtonStateDescription(
                                        playbackSpeed,
                                        playbackPitchSemitones,
                                    ),
                                    moreButtonFocusRequester = moreButtonFocusRequester,
                                    onCollapse = onCollapse,
                                    onToggleFavorite = { onToggleFavorite(track) },
                                    onOpenMore = {
                                        onCloseDockPanel()
                                        onShowMoreOptionsChange(true)
                                    },
                                    sourcePlaylistId = sourcePlaylistId,
                                    sourcePlaylistName = sourcePlaylistName,
                                    onOpenSourcePlaylist = onOpenSourcePlaylist,
                                    modifier = swipeDownDismissModifier,
                                )

                                NowPlayingSleepTimerPill(
                                    sleepTimerState = sleepTimerState,
                                    onOpenSleepTimer = onOpenSleepTimer,
                                )

                                Spacer(modifier = Modifier.height(if (isExpanded) spacing.component else spacing.compact))

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = SCREEN_CONTENT_PADDING_DP)
                                        .onGloballyPositioned { coords ->
                                            updateControlsBottom(coords.positionInRoot(), coords.size.height)
                                        },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    NowPlayingTrackMetadata(
                                        track = track,
                                        codecTag = codecTag,
                                        onShowAudioInfo = { onShowAudioInfo(track) },
                                    )

                                    Spacer(modifier = Modifier.height(if (isExpanded) spacing.component else spacing.compact))

                                    NowPlayingSeekControlSection(
                                        trackId = track.mediaStoreId,
                                        positionMsFlow = positionMsFlow,
                                        durationMs = rawDurationMs,
                                        isPlaying = playbackState.isPlaying,
                                        isVisible = isControlsVisible,
                                        manualSeekTick = manualSeekTick,
                                        onSeekTo = handleSeekTo,
                                    )

                                    Spacer(modifier = Modifier.height(if (isExpanded) spacing.component else spacing.compact))

                                    NowPlayingTransportRow(
                                        isPlaying = playbackState.isPlaying,
                                        playButtonScale = playButtonScale,
                                        onSkipPrevious = onSkipPrevious,
                                        onTogglePlayPause = onTogglePlayPause,
                                        onSkipNext = onSkipNext,
                                        useDeepQuickPress = true,
                                        onButtonActivated = rippleState::trigger,
                                    )
                                }

                                Spacer(modifier = Modifier.height(if (isExpanded) spacing.component else spacing.standard))

                                NowPlayingBottomDock(
                                    activeDockPanel = activeDockPanel,
                                    isQueueHighlighted = isQueueHighlighted,
                                    lyricsButtonFocusRequester = lyricsButtonFocusRequester,
                                    queueButtonFocusRequester = queueButtonFocusRequester,
                                    modesButtonFocusRequester = modesButtonFocusRequester,
                                    onSelectDockPanel = onSelectDockPanel,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = DOCK_HORIZONTAL_MARGIN_DP)
                                        .padding(bottom = if (isExpanded) DOCK_BOTTOM_SPACING_DP else spacing.compact)
                                        .onGloballyPositioned { coords ->
                                            val sz = coords.size
                                            updateDockBounds(coords.positionInRoot(), sz.width, sz.height)
                                        },
                                )
                            }
                        }
                    }
                }
            }
        }

        DockPanelHost(
            activePanel = if (isControlsVisible) activeDockPanel else DockPanel.None,
            dockBoundsInOverlay = dockBoundsInOverlay,
            controlsBottomInOverlay = if (layoutMode == NowPlayingLayoutMode.PORTRAIT) controlsBottomInOverlay else null,
            lyricsButtonFocusRequester = lyricsButtonFocusRequester,
            queueButtonFocusRequester = queueButtonFocusRequester,
            modesButtonFocusRequester = modesButtonFocusRequester,
            isChildBackHandlingActive = activeDockPanel == DockPanel.Queue && isQueueSelectionActive,
            onDismiss = { onCloseDockPanel() },
            lyricsContent = { panelVisible ->
                LyricsDockPanel(
                    trackId = track.mediaStoreId,
                    isPlaying = playbackState.isPlaying,
                    isVisible = panelVisible,
                    lyricsState = lyricsState,
                    positionMsFlow = positionMsFlow,
                    lyricsStyle = lyricsStyle,
                    onCollapse = {
                        onCloseDockPanel()
                        runCatching { lyricsButtonFocusRequester.requestFocus() }
                    },
                    onExpandToFullScreen = onExpandLyricsFromPanel,
                )
            },
            queueContent = { panelVisible ->
                QueuePanelContent(
                    playbackState = playbackState,
                    scopeConfig = scopeConfig,
                    favoriteIds = favoriteIds,
                    scrollToCurrentOnOpen = panelVisible,
                    topPadding = 14.dp,
                    bottomPadding = 6.dp,
                    onTapTrack = onTapQueueTrack,
                    onUnavailableTap = onUnavailableQueueTap,
                    onRemoveTrack = onRemoveQueueTrack,
                    onRemoveIndices = onRemoveQueueIndices,
                    onPlayTracks = onPlayTracks,
                    onPlayNextTracks = onPlayNextTracks,
                    onAddTracksToQueue = onAddTracksToQueue,
                    onAddTracksToPlaylist = onAddTracksToPlaylist,
                    onSaveQueueAsPlaylist = onSaveQueueAsPlaylist,
                    onSetFavorites = onSetFavorites,
                    onDeleteTracks = onDeleteTracks,
                    onMoveTrack = onMoveQueueTrack,
                    onClearQueue = onClearQueue,
                    onReshuffle = onReshuffleQueue,
                    onSelectionActiveChanged = { isQueueSelectionActive = it },
                )
            },
            modesContent = { panelVisible ->
                ModesPanelContent(
                    visible = panelVisible,
                    sleepTimerState = sleepTimerState,
                    repeatMode = playbackState.repeatMode,
                    shuffleEnabled = playbackState.shuffleEnabled,
                    visualizerEnabled = visualizerEnabled,
                    onDismiss = onCloseDockPanel,
                    onOpenFocusMode = onOpenFocusMode,
                    onOpenBedsideMode = onOpenBedsideMode,
                    onOpenSleepTimer = onOpenSleepTimer,
                    onToggleVisualizer = onToggleVisualizer,
                    onCycleRepeat = onCycleRepeat,
                    onToggleShuffle = onToggleShuffle,
                )
            },
        )

        NowPlayingOptionsSheet(
            visible = showMoreOptionsSheet,
            trackTitle = track.title,
            playbackState = playbackState,
            sleepTimerState = sleepTimerState,
            playbackSpeed = playbackSpeed,
            playbackPitchSemitones = playbackPitchSemitones,
            returnFocusRequester = moreButtonFocusRequester,
            onDismiss = { onShowMoreOptionsChange(false) },
            onToggleShuffle = onToggleShuffle,
            onCycleRepeat = onCycleRepeat,
            onPlaybackSpeedChange = onPlaybackSpeedChange,
            onPlaybackPitchChange = onPlaybackPitchChange,
            onResetSpeedPitch = onResetSpeedPitch,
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
            onOpenSongPostcard = if (onOpenSongPostcard != null) {
                { onOpenSongPostcard(track) }
            } else {
                null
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
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun CoverFillPortraitLayout(
    track: Track,
    playbackState: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    sleepTimerState: SleepTimerState,
    showSpeedPitchBadge: Boolean,
    optionsStateDescription: String?,
    isFavorite: Boolean,
    showLyrics: Boolean,
    isControlsVisible: Boolean,
    isQueueHighlighted: Boolean,
    activeDockPanel: DockPanel,
    codecTag: String?,
    canStepSeek: Boolean,
    playButtonScale: Float,
    manualSeekTick: Long,
    readabilityOverlayColor: Color,
    coverFlashSide: CoverDoubleTapSide?,
    coverFlashAlphaProvider: () -> Float,
    moreButtonFocusRequester: FocusRequester,
    lyricsButtonFocusRequester: FocusRequester,
    queueButtonFocusRequester: FocusRequester,
    modesButtonFocusRequester: FocusRequester,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    swipeDownDismissModifier: Modifier,
    onCollapse: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onShowAudioInfo: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onCoverDoubleTapSeek: (CoverDoubleTapSide) -> Unit,
    onCoverA11yStepSeek: (CoverDoubleTapSide) -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onTransportActivated: (Offset) -> Unit,
    onSelectDockPanel: (DockPanel) -> Unit,
    onDockBoundsChanged: (Offset, Int, Int) -> Unit,
    onControlsBottomChanged: (Offset, Int) -> Unit,
    visualizerEnabled: Boolean = false,
    isVisualizerLoopActive: Boolean = false,
    coverColorSample: CoverColorSample? = null,
    onSampleVisualizerFrame: (FloatArray, FloatArray, Boolean) -> Unit = { _, _, _ -> },
    onSampleVisualizerFeatures: ((FloatArray, FloatArray, FloatArray, Boolean, Float, Boolean) -> Unit)? = null,
    sourcePlaylistId: Long? = null,
    sourcePlaylistName: String? = null,
    onOpenSourcePlaylist: (Long) -> Unit = {},
) {
    val density = LocalDensity.current
    val scrollState = rememberScrollState()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewportHeightDp = maxHeight
        val isTightHeight = viewportHeightDp <= 680.dp
        val coverHeightDp = computeCoverFillPortraitHeightDp(viewportHeightDp)
        val titleTopDp = (coverHeightDp - COVER_FILL_TITLE_OVERLAP_DP).coerceAtLeast(0.dp)
        val fadeStartPx = with(density) { (coverHeightDp * COVER_FILL_SHARP_FADE_START_FRACTION).toPx() }
        val titleReachPx = with(density) { (titleTopDp - 4.dp).coerceAtLeast(1.dp).toPx() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = viewportHeightDp),
            ) {
                NowPlayingInteractiveCover(
                    track = track,
                    canStepSeek = canStepSeek,
                    allowVerticalCollapse = { scrollState.value == 0 },
                    gesturesEnabled = !showLyrics,
                    coverFlashSide = coverFlashSide,
                    coverFlashAlphaProvider = coverFlashAlphaProvider,
                    onDoubleTapSeek = onCoverDoubleTapSeek,
                    onA11yStepSeek = onCoverA11yStepSeek,
                    onSkipNext = onSkipNext,
                    onSkipPrevious = onSkipPrevious,
                    onCollapse = onCollapse,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(coverHeightDp),
                ) {
                    CoverFillSharpCover(
                        track = track,
                        fadeDirection = CoverFadeDirection.BOTTOM,
                        sharedTransitionScope = sharedTransitionScope,
                        animatedVisibilityScope = animatedVisibilityScope,
                        visualizerEnabled = visualizerEnabled,
                        isVisualizerLoopActive = isVisualizerLoopActive,
                        isPlaying = playbackState.isPlaying,
                        coverColorSample = coverColorSample,
                        onSampleVisualizerFrame = onSampleVisualizerFrame,
                        onSampleVisualizerFeatures = onSampleVisualizerFeatures,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .drawWithCache {
                            val totalH = size.height.coerceAtLeast(1f)
                            val fadeStartStop = (fadeStartPx / totalH).coerceIn(0f, 0.98f)
                            val titleReachStop = (titleReachPx / totalH)
                                .coerceIn((fadeStartStop + 0.01f).coerceAtMost(0.99f), 0.995f)
                            val brush = Brush.verticalGradient(
                                fadeStartStop to readabilityOverlayColor.copy(alpha = 0f),
                                titleReachStop to readabilityOverlayColor.copy(alpha = 0.44f),
                                1.0f to readabilityOverlayColor.copy(alpha = 0.14f),
                                startY = 0f,
                                endY = totalH,
                            )
                            onDrawBehind {
                                drawRect(brush)
                            }
                        },
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = viewportHeightDp)
                        .navigationBarsPadding()
                        .displayCutoutPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(modifier = Modifier.height(titleTopDp))

                    Column(
                        modifier = Modifier
                            .widthIn(max = PORTRAIT_MAX_CONTENT_WIDTH_DP)
                            .fillMaxWidth()
                            .padding(horizontal = SCREEN_CONTENT_PADDING_DP),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        NowPlayingTrackMetadata(
                            track = track,
                            codecTag = codecTag,
                            onShowAudioInfo = onShowAudioInfo,
                        )

                        Spacer(
                            modifier = Modifier.height(
                                if (codecTag != null) 4.dp else 6.dp,
                            ),
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coords ->
                                    onControlsBottomChanged(coords.positionInRoot(), coords.size.height)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            NowPlayingSeekControlSection(
                                trackId = track.mediaStoreId,
                                positionMsFlow = positionMsFlow,
                                durationMs = playbackState.durationMs,
                                isPlaying = playbackState.isPlaying,
                                isVisible = isControlsVisible,
                                manualSeekTick = manualSeekTick,
                                onSeekTo = onSeekTo,
                            )

                            Spacer(modifier = Modifier.height(if (isTightHeight) 8.dp else 12.dp))

                            NowPlayingTransportRow(
                                isPlaying = playbackState.isPlaying,
                                playButtonScale = playButtonScale,
                                onSkipPrevious = onSkipPrevious,
                                onTogglePlayPause = onTogglePlayPause,
                                onSkipNext = onSkipNext,
                                useDeepQuickPress = true,
                                onButtonActivated = onTransportActivated,
                            )
                        }
                    }

                    Spacer(
                        modifier = Modifier
                            .weight(1f, fill = true)
                            .heightIn(min = if (isTightHeight) 8.dp else 12.dp),
                    )

                    NowPlayingBottomDock(
                        activeDockPanel = activeDockPanel,
                        isQueueHighlighted = isQueueHighlighted,
                        lyricsButtonFocusRequester = lyricsButtonFocusRequester,
                        queueButtonFocusRequester = queueButtonFocusRequester,
                        modesButtonFocusRequester = modesButtonFocusRequester,
                        onSelectDockPanel = onSelectDockPanel,
                        modifier = Modifier
                            .widthIn(max = PORTRAIT_MAX_CONTENT_WIDTH_DP)
                            .fillMaxWidth()
                            .padding(horizontal = DOCK_HORIZONTAL_MARGIN_DP)
                            .padding(bottom = if (isTightHeight) 8.dp else DOCK_BOTTOM_SPACING_DP)
                            .onGloballyPositioned { coords ->
                                val sz = coords.size
                                onDockBoundsChanged(coords.positionInRoot(), sz.width, sz.height)
                            },
                    )
                }
            }
        }

        CoverFillPinnedTopOverlay(
            isFavorite = isFavorite,
            showSpeedPitchBadge = showSpeedPitchBadge,
            optionsStateDescription = optionsStateDescription,
            sleepTimerState = sleepTimerState,
            moreButtonFocusRequester = moreButtonFocusRequester,
            swipeDownDismissModifier = swipeDownDismissModifier,
            onCollapse = onCollapse,
            onToggleFavorite = onToggleFavorite,
            onOpenMore = onOpenMore,
            onOpenSleepTimer = onOpenSleepTimer,
            sourcePlaylistId = sourcePlaylistId,
            sourcePlaylistName = sourcePlaylistName,
            onOpenSourcePlaylist = onOpenSourcePlaylist,
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun CoverFillTwoPaneLayout(
    track: Track,
    playbackState: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    sleepTimerState: SleepTimerState,
    isExpanded: Boolean,
    showSpeedPitchBadge: Boolean,
    optionsStateDescription: String?,
    isFavorite: Boolean,
    showLyrics: Boolean,
    isControlsVisible: Boolean,
    isQueueHighlighted: Boolean,
    activeDockPanel: DockPanel,
    codecTag: String?,
    canStepSeek: Boolean,
    playButtonScale: Float,
    manualSeekTick: Long,
    readabilityOverlayColor: Color,
    coverFlashSide: CoverDoubleTapSide?,
    coverFlashAlphaProvider: () -> Float,
    moreButtonFocusRequester: FocusRequester,
    lyricsButtonFocusRequester: FocusRequester,
    queueButtonFocusRequester: FocusRequester,
    modesButtonFocusRequester: FocusRequester,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    swipeDownDismissModifier: Modifier,
    onCollapse: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onShowAudioInfo: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onCoverDoubleTapSeek: (CoverDoubleTapSide) -> Unit,
    onCoverA11yStepSeek: (CoverDoubleTapSide) -> Unit,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onTransportActivated: (Offset) -> Unit,
    onSelectDockPanel: (DockPanel) -> Unit,
    onDockBoundsChanged: (Offset, Int, Int) -> Unit,
    onControlsBottomChanged: (Offset, Int) -> Unit,
    visualizerEnabled: Boolean = false,
    isVisualizerLoopActive: Boolean = false,
    coverColorSample: CoverColorSample? = null,
    onSampleVisualizerFrame: (FloatArray, FloatArray, Boolean) -> Unit = { _, _, _ -> },
    onSampleVisualizerFeatures: ((FloatArray, FloatArray, FloatArray, Boolean, Float, Boolean) -> Unit)? = null,
    sourcePlaylistId: Long? = null,
    sourcePlaylistName: String? = null,
    onOpenSourcePlaylist: (Long) -> Unit = {},
) {
    val spacing = VayuThemeTokens.spacing
    val layoutDirection = LocalLayoutDirection.current
    val coverWeight = if (isExpanded) 0.50f else 0.46f
    val controlsWeight = 1f - coverWeight
    val controlsScrollState = rememberScrollState()

    Box(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxSize()) {
            NowPlayingInteractiveCover(
                track = track,
                canStepSeek = canStepSeek,
                allowVerticalCollapse = { true },
                gesturesEnabled = !showLyrics,
                coverFlashSide = coverFlashSide,
                coverFlashAlphaProvider = coverFlashAlphaProvider,
                onDoubleTapSeek = onCoverDoubleTapSeek,
                onA11yStepSeek = onCoverA11yStepSeek,
                onSkipNext = onSkipNext,
                onSkipPrevious = onSkipPrevious,
                onCollapse = onCollapse,
                modifier = Modifier
                    .weight(coverWeight)
                    .fillMaxHeight(),
            ) {
                CoverFillSharpCover(
                    track = track,
                    fadeDirection = CoverFadeDirection.INNER_HORIZONTAL,
                    sharedTransitionScope = sharedTransitionScope,
                    animatedVisibilityScope = animatedVisibilityScope,
                    visualizerEnabled = visualizerEnabled,
                    isVisualizerLoopActive = isVisualizerLoopActive,
                    isPlaying = playbackState.isPlaying,
                    coverColorSample = coverColorSample,
                    onSampleVisualizerFrame = onSampleVisualizerFrame,
                    onSampleVisualizerFeatures = onSampleVisualizerFeatures,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(
                modifier = Modifier
                    .weight(controlsWeight)
                    .fillMaxHeight(),
            )
        }

        // Seamless readability gradient spanning from the sharp cover's inner fade start across the controls pane.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val isRtl = layoutDirection == LayoutDirection.Rtl
                    val fadeStartFraction = coverWeight * COVER_FILL_SHARP_FADE_START_FRACTION
                    val controlsStartFraction = coverWeight
                    val horizontalBrush = if (!isRtl) {
                        Brush.horizontalGradient(
                            fadeStartFraction to Color.Transparent,
                            controlsStartFraction to readabilityOverlayColor.copy(alpha = 0.36f),
                            1.0f to readabilityOverlayColor.copy(alpha = 0.14f),
                        )
                    } else {
                        val rtlFadeStop = (1f - fadeStartFraction).coerceIn(0.02f, 1f)
                        val rtlControlsStop = (1f - controlsStartFraction).coerceIn(0.01f, rtlFadeStop - 0.01f)
                        Brush.horizontalGradient(
                            0.0f to readabilityOverlayColor.copy(alpha = 0.14f),
                            rtlControlsStop to readabilityOverlayColor.copy(alpha = 0.36f),
                            rtlFadeStop to Color.Transparent,
                        )
                    }
                    onDrawBehind {
                        drawRect(horizontalBrush)
                    }
                },
        )

        Row(modifier = Modifier.fillMaxSize()) {
            Spacer(
                modifier = Modifier
                    .weight(coverWeight)
                    .fillMaxHeight(),
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(controlsWeight)
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding(),
                contentAlignment = Alignment.Center,
            ) {
                val paneViewportHeight = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(controlsScrollState),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = TWO_PANE_CONTROLS_MAX_WIDTH_DP)
                            .fillMaxWidth()
                            .heightIn(min = paneViewportHeight)
                            .padding(
                                top = if (isExpanded) 56.dp else 48.dp,
                                bottom = if (isExpanded) DOCK_BOTTOM_SPACING_DP else spacing.compact,
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SCREEN_CONTENT_PADDING_DP)
                                .onGloballyPositioned { coords ->
                                    onControlsBottomChanged(coords.positionInRoot(), coords.size.height)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            NowPlayingTrackMetadata(
                                track = track,
                                codecTag = codecTag,
                                onShowAudioInfo = onShowAudioInfo,
                            )

                            Spacer(modifier = Modifier.height(if (isExpanded) spacing.component else spacing.compact))

                            NowPlayingSeekControlSection(
                                trackId = track.mediaStoreId,
                                positionMsFlow = positionMsFlow,
                                durationMs = playbackState.durationMs,
                                isPlaying = playbackState.isPlaying,
                                isVisible = isControlsVisible,
                                manualSeekTick = manualSeekTick,
                                onSeekTo = onSeekTo,
                            )

                            Spacer(modifier = Modifier.height(if (isExpanded) spacing.component else spacing.compact))

                            NowPlayingTransportRow(
                                isPlaying = playbackState.isPlaying,
                                playButtonScale = playButtonScale,
                                onSkipPrevious = onSkipPrevious,
                                onTogglePlayPause = onTogglePlayPause,
                                onSkipNext = onSkipNext,
                                useDeepQuickPress = true,
                                onButtonActivated = onTransportActivated,
                            )
                        }

                        Spacer(modifier = Modifier.height(if (isExpanded) spacing.component else spacing.compact))

                        NowPlayingBottomDock(
                            activeDockPanel = activeDockPanel,
                            isQueueHighlighted = isQueueHighlighted,
                            lyricsButtonFocusRequester = lyricsButtonFocusRequester,
                            queueButtonFocusRequester = queueButtonFocusRequester,
                            modesButtonFocusRequester = modesButtonFocusRequester,
                            onSelectDockPanel = onSelectDockPanel,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = DOCK_HORIZONTAL_MARGIN_DP)
                                .onGloballyPositioned { coords ->
                                    val sz = coords.size
                                    onDockBoundsChanged(coords.positionInRoot(), sz.width, sz.height)
                                },
                        )
                    }
                }
            }
        }

        CoverFillPinnedTopOverlay(
            isFavorite = isFavorite,
            showSpeedPitchBadge = showSpeedPitchBadge,
            optionsStateDescription = optionsStateDescription,
            sleepTimerState = sleepTimerState,
            moreButtonFocusRequester = moreButtonFocusRequester,
            swipeDownDismissModifier = swipeDownDismissModifier,
            onCollapse = onCollapse,
            onToggleFavorite = onToggleFavorite,
            onOpenMore = onOpenMore,
            onOpenSleepTimer = onOpenSleepTimer,
            sourcePlaylistId = sourcePlaylistId,
            sourcePlaylistName = sourcePlaylistName,
            onOpenSourcePlaylist = onOpenSourcePlaylist,
        )
    }
}

@Composable
private fun CoverFillPinnedTopOverlay(
    isFavorite: Boolean,
    showSpeedPitchBadge: Boolean,
    optionsStateDescription: String?,
    sleepTimerState: SleepTimerState,
    moreButtonFocusRequester: FocusRequester,
    swipeDownDismissModifier: Modifier,
    onCollapse: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenMore: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    sourcePlaylistId: Long? = null,
    sourcePlaylistName: String? = null,
    onOpenSourcePlaylist: (Long) -> Unit = {},
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(COVER_FILL_TOP_SCRIM_HEIGHT_DP)
                .drawWithCache {
                    val topScrim = Brush.verticalGradient(
                        0.0f to NowPlayingTopScrimBlack,
                        1.0f to NowPlayingTopScrimBlack.copy(alpha = 0f),
                    )
                    onDrawBehind {
                        drawRect(topScrim)
                    }
                },
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .displayCutoutPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NowPlayingTopBar(
                isCoverFill = true,
                isFavorite = isFavorite,
                showSpeedPitchBadge = showSpeedPitchBadge,
                optionsStateDescription = optionsStateDescription,
                moreButtonFocusRequester = moreButtonFocusRequester,
                onCollapse = onCollapse,
                onToggleFavorite = onToggleFavorite,
                onOpenMore = onOpenMore,
                sourcePlaylistId = sourcePlaylistId,
                sourcePlaylistName = sourcePlaylistName,
                onOpenSourcePlaylist = onOpenSourcePlaylist,
                modifier = swipeDownDismissModifier,
            )

            NowPlayingSleepTimerPill(
                sleepTimerState = sleepTimerState,
                onOpenSleepTimer = onOpenSleepTimer,
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun CoverFillSharpCover(
    track: Track,
    fadeDirection: CoverFadeDirection,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    visualizerEnabled: Boolean = false,
    isVisualizerLoopActive: Boolean = false,
    isPlaying: Boolean = false,
    coverColorSample: CoverColorSample? = null,
    onSampleVisualizerFrame: (FloatArray, FloatArray, Boolean) -> Unit = { _, _, _ -> },
    onSampleVisualizerFeatures: ((FloatArray, FloatArray, FloatArray, Boolean, Float, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val motion = VayuThemeTokens.motion
    val layoutDirection = LocalLayoutDirection.current
    var coverSizePx by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val nowPlayingCoverKey = buildSharedCoverKey(SharedCoverType.NOW_PLAYING)

    val fadeMaskModifier = Modifier
        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithCache {
            val brush = when (fadeDirection) {
                CoverFadeDirection.BOTTOM -> Brush.verticalGradient(
                    0.0f to Color.Black,
                    COVER_FILL_SHARP_FADE_START_FRACTION to Color.Black,
                    1.0f to Color.Transparent,
                    startY = 0f,
                    endY = size.height,
                )
                CoverFadeDirection.INNER_HORIZONTAL -> {
                    val isRtl = layoutDirection == LayoutDirection.Rtl
                    if (!isRtl) {
                        Brush.horizontalGradient(
                            0.0f to Color.Black,
                            COVER_FILL_SHARP_FADE_START_FRACTION to Color.Black,
                            1.0f to Color.Transparent,
                            startX = 0f,
                            endX = size.width,
                        )
                    } else {
                        Brush.horizontalGradient(
                            0.0f to Color.Transparent,
                            1f - COVER_FILL_SHARP_FADE_START_FRACTION to Color.Black,
                            1.0f to Color.Black,
                            startX = 0f,
                            endX = size.width,
                        )
                    }
                }
            }
            onDrawWithContent {
                drawContent()
                drawRect(brush = brush, blendMode = BlendMode.DstIn)
            }
        }

    Box(
        modifier = modifier
            .onSizeChanged { coverSizePx = it }
            .sharedCoverBounds(
                sharedKey = nowPlayingCoverKey,
                shape = RectangleShape,
                zIndexInOverlay = 2f,
                sharedTransitionScopeOverride = sharedTransitionScope,
                animatedVisibilityScopeOverride = animatedVisibilityScope,
            )
            .then(fadeMaskModifier),
    ) {
        val fallbackDimPx = with(density) { 540.dp.roundToPx() }
        val targetW = coverSizePx.width.takeIf { it > 0 } ?: fallbackDimPx
        val targetH = coverSizePx.height.takeIf { it > 0 } ?: fallbackDimPx
        val maxDimPx = maxOf(targetW, targetH).coerceIn(512, TrackArtworkRequest.FULL_ART_DIM_PX)
        val displayedTrackState = rememberPreloadedArtworkTrack(
            track = track,
            targetWidthPx = targetW,
            targetHeightPx = targetH,
            maxDimensionPx = maxDimPx,
        )

        AnimatedContent(
            targetState = displayedTrackState.track,
            contentKey = { it.mediaStoreId },
            transitionSpec = {
                if (motion.reducedMotion || !displayedTrackState.shouldFade) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else {
                    val spec = tween<Float>(
                        durationMillis = ARTWORK_CROSSFADE_DURATION_MS,
                        easing = FastOutSlowInEasing,
                    )
                    fadeIn(spec) togetherWith fadeOut(spec)
                }
            },
            label = "nowPlayingCoverFillSharpCrossfade",
        ) { targetTrack ->
            var loadFailed by remember(
                targetTrack.mediaStoreId,
                targetTrack.dateModifiedSec,
                targetTrack.albumArtUri,
            ) {
                mutableStateOf(false)
            }
            val contentSignature = "${targetTrack.mediaStoreId}_${targetTrack.dateModifiedSec}"
            val placeholderKey = remember(nowPlayingCoverKey, contentSignature) {
                SharedCoverMemoryKeyRegistry.get(nowPlayingCoverKey, contentSignature)
            }
            val imageRequest = remember(
                context,
                targetTrack.mediaStoreId,
                targetTrack.dateModifiedSec,
                targetTrack.albumArtUri,
                targetTrack.contentUri,
                targetTrack.format,
                targetW,
                targetH,
                maxDimPx,
                placeholderKey,
            ) {
                val data = TrackArtworkRequest(
                    mediaStoreId = targetTrack.mediaStoreId,
                    dateModifiedSec = targetTrack.dateModifiedSec,
                    albumArtUri = targetTrack.albumArtUri,
                    contentUri = targetTrack.contentUri,
                    format = targetTrack.format,
                    relativePath = targetTrack.relativePath,
                    displayName = targetTrack.displayName,
                    maxDimensionPx = maxDimPx,
                )
                ImageRequest.Builder(context)
                    .data(data)
                    .size(targetW, targetH)
                    .placeholderMemoryCacheKey(placeholderKey)
                    .crossfade(false)
                    .build()
            }

            if (loadFailed) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(NowPlayingCoverFallbackBlack),
                    contentAlignment = Alignment.Center,
                ) {
                    VayuTintedIcon(
                        imageVector = VayuIcons.Tracks,
                        contentDescription = "${targetTrack.album} artwork unavailable",
                        tint = { NowPlayingPrimaryWhite.copy(alpha = 0.50f) },
                        modifier = Modifier.size(72.dp),
                    )
                }
            } else {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = "${targetTrack.album} artwork",
                    contentScale = ContentScale.Crop,
                    onSuccess = { state ->
                        loadFailed = false
                        SharedCoverMemoryKeyRegistry.put(
                            sharedKey = nowPlayingCoverKey,
                            contentSignature = contentSignature,
                            memoryCacheKey = state.result.memoryCacheKey,
                        )
                    },
                    onError = {
                        loadFailed = true
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        AnimatedVisibility(
            visible = visualizerEnabled,
            enter = if (motion.reducedMotion) fadeIn(snap()) else fadeIn(motion.shortTween(300)),
            exit = if (motion.reducedMotion) fadeOut(snap()) else fadeOut(motion.shortTween(300)),
            modifier = Modifier.fillMaxSize(),
        ) {
            NowPlayingVisualizerCoverLayer(
                track = track,
                coverShape = RectangleShape,
                isVisible = isVisualizerLoopActive,
                isPlaying = isPlaying,
                coverColorSample = coverColorSample,
                onSampleVisualizerFrame = onSampleVisualizerFrame,
                onSampleVisualizerFeatures = onSampleVisualizerFeatures,
            )
        }
    }
}

@Composable
private fun NowPlayingInteractiveCover(
    track: Track,
    canStepSeek: Boolean,
    allowVerticalCollapse: () -> Boolean,
    gesturesEnabled: Boolean,
    coverFlashSide: CoverDoubleTapSide?,
    coverFlashAlphaProvider: () -> Float,
    onDoubleTapSeek: (CoverDoubleTapSide) -> Unit,
    onA11yStepSeek: (CoverDoubleTapSide) -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val motion = VayuThemeTokens.motion
    val windowInfo = LocalWindowInfo.current
    val scope = rememberCoroutineScope()

    val systemGestures = WindowInsets.systemGestures
    val leftEdgeInsetPx = systemGestures.getLeft(density, layoutDirection).toFloat()
    val rightEdgeInsetPx = systemGestures.getRight(density, layoutDirection).toFloat()
    val windowWidthPx = windowInfo.containerSize.width.takeIf { it > 0 }?.toFloat()
        ?: context.resources.displayMetrics.widthPixels.toFloat()

    val maxNudgePx = with(density) { COVER_SWIPE_MAX_NUDGE_DP.toPx() }
    val flingVelocityThresholdPx = with(density) { COVER_SWIPE_FLING_VELOCITY_DP_PER_SEC.toPx() }
    val nudgeOffsetX = remember { Animatable(0f) }

    var coverWidthPx by remember { mutableFloatStateOf(0f) }
    var coverLeftInWindowPx by remember { mutableFloatStateOf(0f) }

    val latestCanStepSeek by rememberUpdatedState(canStepSeek)
    val latestAllowVerticalCollapse by rememberUpdatedState(allowVerticalCollapse)
    val latestOnDoubleTapSeek by rememberUpdatedState(onDoubleTapSeek)
    val latestOnSkipNext by rememberUpdatedState(onSkipNext)
    val latestOnSkipPrevious by rememberUpdatedState(onSkipPrevious)
    val latestOnCollapse by rememberUpdatedState(onCollapse)

    val rewindCd = stringResource(R.string.now_playing_rewind_10)
    val forwardCd = stringResource(R.string.now_playing_forward_10)
    val prevCd = stringResource(R.string.now_playing_previous)
    val nextCd = stringResource(R.string.now_playing_next)

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                coverWidthPx = coords.size.width.toFloat()
                coverLeftInWindowPx = coords.positionInWindow().x
            }
            .semantics {
                customActions = buildList {
                    if (canStepSeek) {
                        add(
                            CustomAccessibilityAction(label = rewindCd) {
                                onA11yStepSeek(CoverDoubleTapSide.REWIND)
                                true
                            },
                        )
                        add(
                            CustomAccessibilityAction(label = forwardCd) {
                                onA11yStepSeek(CoverDoubleTapSide.FORWARD)
                                true
                            },
                        )
                    }
                    add(
                        CustomAccessibilityAction(label = prevCd) {
                            onSkipPrevious()
                            true
                        },
                    )
                    add(
                        CustomAccessibilityAction(label = nextCd) {
                            onSkipNext()
                            true
                        },
                    )
                }
            }
            .pointerInput(gesturesEnabled, track.mediaStoreId) {
                if (!gesturesEnabled) return@pointerInput
                detectTapGestures(
                    onDoubleTap = { offset ->
                        if (!latestCanStepSeek) return@detectTapGestures
                        val side = resolveCoverDoubleTapSide(
                            tapX = offset.x,
                            width = size.width.toFloat(),
                        ) ?: return@detectTapGestures
                        latestOnDoubleTapSeek(side)
                    },
                )
            }
            .pointerInput(
                gesturesEnabled,
                track.mediaStoreId,
                motion.reducedMotion,
                leftEdgeInsetPx,
                rightEdgeInsetPx,
                windowWidthPx,
            ) {
                if (!gesturesEnabled) return@pointerInput
                val velocityTracker = VelocityTracker()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val touchSlop = viewConfiguration.touchSlop
                    val startInEdge = isWithinHorizontalEdgeInset(
                        startXInWindowPx = coverLeftInWindowPx + down.position.x,
                        windowWidthPx = windowWidthPx,
                        leftInsetPx = leftEdgeInsetPx,
                        rightInsetPx = rightEdgeInsetPx,
                    )
                    velocityTracker.resetTracking()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                    var lockedAxis = 0 // 0 = none, 1 = horizontal, 2 = vertical
                    var totalDx = 0f
                    var dragDownAccumulated = 0f

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.changedToUpIgnoreConsumed()) {
                            if (lockedAxis == 1) {
                                val vx = velocityTracker.calculateVelocity().x
                                when (
                                    resolveCoverHorizontalSwipeAction(
                                        dragDistancePx = totalDx,
                                        coverWidthPx = coverWidthPx,
                                        velocityXPxPerSec = vx,
                                        flingVelocityThresholdPxPerSec = flingVelocityThresholdPx,
                                    )
                                ) {
                                    CoverHorizontalSwipeAction.NEXT -> latestOnSkipNext()
                                    CoverHorizontalSwipeAction.PREVIOUS -> latestOnSkipPrevious()
                                    CoverHorizontalSwipeAction.NONE -> Unit
                                }
                                change.consume()
                            } else if (lockedAxis == 2 && dragDownAccumulated > DISMISS_DRAG_THRESHOLD_PX) {
                                latestOnCollapse()
                                change.consume()
                            }
                            break
                        }

                        if (change.isConsumed && lockedAxis == 0) {
                            break
                        }

                        val dxFromStart = change.position.x - down.position.x
                        val dyFromStart = change.position.y - down.position.y

                        if (lockedAxis == 0) {
                            if (abs(dxFromStart) > touchSlop && abs(dxFromStart) > abs(dyFromStart)) {
                                if (startInEdge) {
                                    // Leave edge drags untouched so system predictive back can handle them.
                                    break
                                }
                                lockedAxis = 1
                                totalDx = dxFromStart
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                change.consume()
                                if (!motion.reducedMotion) {
                                    val clamped = clampCoverHorizontalNudgePx(totalDx, maxNudgePx)
                                    scope.launch { nudgeOffsetX.snapTo(clamped) }
                                }
                            } else if (abs(dyFromStart) > touchSlop && abs(dyFromStart) > abs(dxFromStart)) {
                                if (dyFromStart > 0f && latestAllowVerticalCollapse()) {
                                    lockedAxis = 2
                                    dragDownAccumulated = dyFromStart
                                    change.consume()
                                } else {
                                    // Allow outer verticalScroll to handle upward scroll or scroll-back.
                                    break
                                }
                            }
                        } else if (lockedAxis == 1) {
                            val delta = change.positionChange()
                            totalDx += delta.x
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            change.consume()
                            if (!motion.reducedMotion) {
                                val clamped = clampCoverHorizontalNudgePx(totalDx, maxNudgePx)
                                scope.launch { nudgeOffsetX.snapTo(clamped) }
                            }
                        } else {
                            val dy = change.positionChange().y
                            if (dy > 0f) dragDownAccumulated += dy
                            change.consume()
                        }
                    }

                    if (nudgeOffsetX.value != 0f) {
                        scope.launch {
                            if (motion.reducedMotion) {
                                nudgeOffsetX.snapTo(0f)
                            } else {
                                nudgeOffsetX.animateTo(0f, animationSpec = motion.floatSpring())
                            }
                        }
                    }
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = nudgeOffsetX.value
                },
            content = content,
        )

        if (coverFlashSide != null) {
            CoverStepSeekFlashOverlay(
                side = coverFlashSide,
                alphaProvider = coverFlashAlphaProvider,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun CoverStepSeekFlashOverlay(
    side: CoverDoubleTapSide,
    alphaProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val icon = when (side) {
        CoverDoubleTapSide.REWIND -> VayuIcons.Rewind10
        CoverDoubleTapSide.FORWARD -> VayuIcons.Forward10
    }
    val alignment = when (side) {
        CoverDoubleTapSide.REWIND -> Alignment.CenterStart
        CoverDoubleTapSide.FORWARD -> Alignment.CenterEnd
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .align(alignment)
                .fillMaxWidth(0.5f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = alphaProvider().coerceIn(0f, 1f)
                    }
                    .size(COVER_FLASH_CIRCLE_SIZE_DP)
                    .clip(CircleShape)
                    .drawBehind {
                        drawCircle(color = Color.Black.copy(alpha = COVER_FLASH_CIRCLE_BG_ALPHA))
                    },
                contentAlignment = Alignment.Center,
            ) {
                VayuTintedIcon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = { NowPlayingPrimaryWhite },
                    modifier = Modifier.size(34.dp),
                )
            }
        }
    }
}

@Composable
private fun NowPlayingTopBar(
    isCoverFill: Boolean,
    isFavorite: Boolean,
    showSpeedPitchBadge: Boolean = false,
    optionsStateDescription: String? = null,
    moreButtonFocusRequester: FocusRequester,
    onCollapse: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenMore: () -> Unit,
    sourcePlaylistId: Long? = null,
    sourcePlaylistName: String? = null,
    onOpenSourcePlaylist: (Long) -> Unit = {},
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
    val burstProgress = remember { Animatable(0f) }
    var burstTrigger by remember { mutableIntStateOf(0) }
    var showBurstOverlay by remember { mutableStateOf(false) }
    val burstHeartPath = remember { Path() }
    val view = LocalView.current

    LaunchedEffect(burstTrigger) {
        if (burstTrigger <= 0) return@LaunchedEffect
        showBurstOverlay = true
        try {
            favScale.snapTo(1f)
            coroutineScope {
                launch {
                    favScale.animateTo(1.3f, animationSpec = motion.quickPressSpring())
                    favScale.animateTo(1f, animationSpec = motion.quickPressSpring())
                }
                launch {
                    burstProgress.snapTo(0f)
                    burstProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = NOW_PLAYING_HEART_BURST_DURATION_MS,
                            easing = EaseOut,
                        ),
                    )
                }
            }
        } finally {
            showBurstOverlay = false
        }
    }
    val favTint by animateColorAsState(
        targetValue = if (isFavorite) NowPlayingFavoritePink else NowPlayingPrimaryWhite,
        animationSpec = motion.shortTween(180),
        label = "nowPlayingFavTint",
    )

    val showSourcePlaylist = sourcePlaylistId != null && !sourcePlaylistName.isNullOrBlank()
    var lastSourceTapElapsedMs by remember { mutableLongStateOf(0L) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TOP_BAR_HORIZONTAL_PADDING_DP, vertical = spacing.compact),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (isCoverFill) {
            PlayerTopBarCircleButton(
                icon = VayuIcons.ChevronDown,
                contentDescription = collapseCd,
                tintProvider = { NowPlayingPrimaryWhite },
                backgroundColorProvider = { NowPlayingTopBarCircleBlack },
                iconSize = 22.dp,
                onClick = onCollapse,
            )
            if (showSourcePlaylist) {
                NowPlayingSourcePlaylistLabel(
                    playlistName = sourcePlaylistName!!,
                    onClick = {
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastSourceTapElapsedMs >= SOURCE_TAP_DEBOUNCE_MS) {
                            lastSourceTapElapsedMs = now
                            onOpenSourcePlaylist(sourcePlaylistId!!)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                )
            }
        } else {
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
                    tint = { NowPlayingPrimaryWhite },
                    modifier = Modifier.size(24.dp),
                )
            }

            if (showSourcePlaylist) {
                NowPlayingSourcePlaylistLabel(
                    playlistName = sourcePlaylistName!!,
                    onClick = {
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastSourceTapElapsedMs >= SOURCE_TAP_DEBOUNCE_MS) {
                            lastSourceTapElapsedMs = now
                            onOpenSourcePlaylist(sourcePlaylistId!!)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                )
            } else {
                VayuColorText(
                    text = nowPlayingLabel,
                    style = TextStyle(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = { NowPlayingSecondaryWhite },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val circleBgProvider: (() -> Color)? = if (isCoverFill) {
                { NowPlayingTopBarCircleBlack }
            } else {
                null
            }
            Box(contentAlignment = Alignment.Center) {
                PlayerTopBarCircleButton(
                    icon = if (isFavorite) VayuIcons.Favorite else VayuIcons.FavoriteOutline,
                    contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                    tintProvider = { favTint },
                    backgroundColorProvider = circleBgProvider,
                    onClick = {
                        val addingFavorite = !isFavorite
                        view.announceForAccessibility(
                            if (addingFavorite) "Added to favourites" else "Removed from favourites",
                        )
                        onToggleFavorite()
                        if (addingFavorite && !motion.reducedMotion) {
                            burstTrigger++
                        }
                    },
                    iconModifier = Modifier.scale(favScale.value),
                )
                if (showBurstOverlay) {
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                            .graphicsLayer { clip = false },
                    ) {
                        val progress = burstProgress.value.coerceIn(0f, 1f)
                        if (progress < 1f) {
                            drawFloatingMiniPinkHearts(
                                progress = progress,
                                heartColor = NowPlayingFavoritePink,
                                reusablePath = burstHeartPath,
                            )
                        }
                    }
                }
            }

            PlayerTopBarCircleButton(
                icon = VayuIcons.More,
                contentDescription = moreCd,
                tintProvider = { NowPlayingPrimaryWhite },
                backgroundColorProvider = circleBgProvider,
                onClick = onOpenMore,
                showBadgeDot = showSpeedPitchBadge,
                stateDescriptionText = optionsStateDescription,
                modifier = Modifier.focusRequester(moreButtonFocusRequester),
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
    val motion = VayuThemeTokens.motion
    val lifecycleOwner = LocalLifecycleOwner.current

    AnimatedVisibility(
        visible = sleepTimerState.isActive,
        enter = if (motion.reducedMotion) EnterTransition.None else fadeIn(),
        exit = if (motion.reducedMotion) ExitTransition.None else fadeOut(),
    ) {
        var timerTickMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
        LaunchedEffect(lifecycleOwner, sleepTimerState.isActive, sleepTimerState.mode, sleepTimerState.endElapsedMs) {
            if (sleepTimerState.isActive && sleepTimerState.mode == SleepTimerMode.TIMED) {
                lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (isActive) {
                        timerTickMs = SystemClock.elapsedRealtime()
                        delay(1_000L)
                    }
                }
            }
        }
        val label = if (sleepTimerState.mode == SleepTimerMode.END_OF_TRACK) {
            "Stop after this track"
        } else {
            formatTime(SleepTimerMath.remainingMs(sleepTimerState, timerTickMs))
        }
        Box(
            modifier = Modifier
                .heightIn(min = spacing.minTouchTarget)
                .padding(bottom = 4.dp)
                .clip(shapes.pill)
                .clickable(onClick = onOpenSleepTimer)
                .semantics {
                    role = Role.Button
                    contentDescription = "Sleep timer active: $label"
                },
            contentAlignment = Alignment.Center,
        ) {
            val surfaceStyle = LocalSurfaceStyle.current
            Surface(
                shape = shapes.pill,
                color = if (surfaceStyle == SurfaceStyle.FLAT) {
                    colors.primarySurface
                } else {
                    NowPlayingPrimaryWhite.copy(alpha = 0.12f)
                },
                contentColor = NowPlayingPrimaryWhite,
                border = if (surfaceStyle == SurfaceStyle.FLAT) {
                    androidx.compose.foundation.BorderStroke(1.dp, colors.border)
                } else {
                    null
                },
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

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun NowPlayingSharedArtwork(
    track: Track,
    coverSizeDp: Dp,
    sharedTransitionScope: SharedTransitionScope?,
    animatedVisibilityScope: AnimatedVisibilityScope?,
    visualizerEnabled: Boolean = false,
    isVisualizerLoopActive: Boolean = false,
    isPlaying: Boolean = false,
    coverColorSample: CoverColorSample? = null,
    onSampleVisualizerFrame: (FloatArray, FloatArray, Boolean) -> Unit = { _, _, _ -> },
    onSampleVisualizerFeatures: ((FloatArray, FloatArray, FloatArray, Boolean, Float, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion
    val activeCoverShape = resolveCoverShape(VayuThemeTokens.coverShape, roundedDefault = NowPlayingCoverShape)
    val density = LocalDensity.current
    val coverMaxPx = remember(density, coverSizeDp) {
        with(density) {
            coverSizeDp.roundToPx().coerceIn(512, TrackArtworkRequest.FULL_ART_DIM_PX)
        }
    }
    val nowPlayingCoverKey = buildSharedCoverKey(SharedCoverType.NOW_PLAYING)
    val displayedTrackState = rememberPreloadedArtworkTrack(
        track = track,
        targetWidthPx = coverMaxPx,
        targetHeightPx = coverMaxPx,
        maxDimensionPx = coverMaxPx,
    )

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .sharedCoverBounds(
                sharedKey = nowPlayingCoverKey,
                shape = activeCoverShape,
                zIndexInOverlay = 2f,
                sharedTransitionScopeOverride = sharedTransitionScope,
                animatedVisibilityScopeOverride = animatedVisibilityScope,
            ),
    ) {
        AnimatedContent(
            targetState = displayedTrackState.track,
            contentKey = { it.mediaStoreId },
            transitionSpec = {
                if (motion.reducedMotion || !displayedTrackState.shouldFade) {
                    fadeIn(snap()) togetherWith fadeOut(snap())
                } else {
                    val spec = tween<Float>(
                        durationMillis = ARTWORK_CROSSFADE_DURATION_MS,
                        easing = FastOutSlowInEasing,
                    )
                    fadeIn(spec) togetherWith fadeOut(spec)
                }
            },
            label = "nowPlayingArtworkCrossfade",
        ) { targetTrack ->
            TrackArtworkBox(
                track = targetTrack,
                fallbackSeed = targetTrack.album + targetTrack.artist,
                shape = activeCoverShape,
                largePlaceholder = true,
                badgeLabel = targetTrack.format.label,
                contentDescription = "${targetTrack.album} artwork",
                maxDimensionPx = coverMaxPx,
                sharedCoverKey = nowPlayingCoverKey,
                modifier = Modifier.fillMaxSize(),
            )
        }

        AnimatedVisibility(
            visible = visualizerEnabled,
            enter = if (motion.reducedMotion) fadeIn(snap()) else fadeIn(motion.shortTween(300)),
            exit = if (motion.reducedMotion) fadeOut(snap()) else fadeOut(motion.shortTween(300)),
            modifier = Modifier.fillMaxSize(),
        ) {
            NowPlayingVisualizerCoverLayer(
                track = track,
                coverShape = activeCoverShape,
                isVisible = isVisualizerLoopActive,
                isPlaying = isPlaying,
                coverColorSample = coverColorSample,
                onSampleVisualizerFrame = onSampleVisualizerFrame,
                onSampleVisualizerFeatures = onSampleVisualizerFeatures,
            )
        }
    }
}

@Composable
private fun NowPlayingVisualizerCoverLayer(
    track: Track,
    coverShape: Shape,
    isVisible: Boolean,
    isPlaying: Boolean,
    coverColorSample: CoverColorSample?,
    onSampleVisualizerFrame: (FloatArray, FloatArray, Boolean) -> Unit,
    onSampleVisualizerFeatures: ((FloatArray, FloatArray, FloatArray, Boolean, Float, Boolean) -> Unit)?,
) {
    val blurredState = rememberBlurredCoverState(track = track, strength = BlurredCoverStrength.MEDIUM)
    val entry = blurredState.entry

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(coverShape),
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            if (entry != null) {
                drawImage(
                    image = entry.bitmap.asImageBitmap(),
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.Medium,
                )
            } else {
                drawRect(color = NowPlayingCoverFallbackBlack)
            }
            drawRect(color = Color.Black.copy(alpha = 0.25f))
        }
        CoverVisualizerOverlay(
            isVisible = isVisible,
            isPlaying = isPlaying,
            coverShape = coverShape,
            coverColorSample = coverColorSample,
            onSampleFrame = onSampleVisualizerFrame,
            onSampleFeatures = onSampleVisualizerFeatures,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun NowPlayingTrackMetadata(
    track: Track,
    codecTag: String?,
    onShowAudioInfo: () -> Unit,
) {
    val spacing = VayuThemeTokens.spacing

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VayuColorText(
            text = track.title,
            style = TextStyle(
                fontSize = 24.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
            ),
            color = { NowPlayingPrimaryWhite },
            textAlign = TextAlign.Center,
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
            color = { NowPlayingSecondaryWhite },
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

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
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .clip(NowPlayingCodecTagShape)
                        .indication(interactionSource, indication)
                        .border(
                            width = 1.dp,
                            color = NowPlayingPrimaryWhite.copy(alpha = 0.30f),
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
                        color = { NowPlayingPrimaryWhite },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingBottomDock(
    activeDockPanel: DockPanel,
    isQueueHighlighted: Boolean,
    lyricsButtonFocusRequester: FocusRequester,
    queueButtonFocusRequester: FocusRequester,
    modesButtonFocusRequester: FocusRequester,
    onSelectDockPanel: (DockPanel) -> Unit,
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
        surfaceRole = SurfaceRole.PILL,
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
                isActive = activeDockPanel == DockPanel.Lyrics,
                activeColorProvider = { colors.accentText },
                inactiveColorProvider = { NowPlayingPrimaryWhite },
                onClick = { onSelectDockPanel(DockPanel.Lyrics) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("now_playing_lyrics_button")
                    .focusRequester(lyricsButtonFocusRequester),
            )

            DockActionItem(
                icon = VayuIcons.Queue,
                label = queueLabel,
                showLabel = showLabels,
                isActive = activeDockPanel == DockPanel.Queue || isQueueHighlighted,
                activeColorProvider = { colors.accentText },
                inactiveColorProvider = { NowPlayingPrimaryWhite },
                onClick = { onSelectDockPanel(DockPanel.Queue) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("now_playing_queue_button")
                    .focusRequester(queueButtonFocusRequester),
            )

            DockActionItem(
                icon = VayuIcons.Modes,
                label = modesLabel,
                showLabel = showLabels,
                isActive = activeDockPanel == DockPanel.Modes,
                activeColorProvider = { colors.accentText },
                inactiveColorProvider = { NowPlayingPrimaryWhite },
                onClick = { onSelectDockPanel(DockPanel.Modes) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("now_playing_modes_button")
                    .focusRequester(modesButtonFocusRequester),
            )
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

private fun DrawScope.drawFloatingMiniPinkHearts(
    progress: Float,
    heartColor: Color,
    reusablePath: Path,
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val fadeIn = (progress * 5f).coerceIn(0f, 1f)
    val fadeOut = (1f - progress).coerceIn(0f, 1f)
    val baseAlpha = fadeIn * fadeOut
    if (baseAlpha <= 0.01f) return

    for (index in FLOATING_HEART_DX_DP.indices) {
        val stagger = index * 0.04f
        val localP = ((progress - stagger) / (1f - stagger)).coerceIn(0f, 1f)
        val x = cx + FLOATING_HEART_DX_DP[index].dp.toPx() * (0.35f + 0.65f * localP)
        val y = cy - 8.dp.toPx() - FLOATING_HEART_RISE_DP[index].dp.toPx() * localP
        val heartSizePx = FLOATING_HEART_SIZE_DP[index].dp.toPx() * (0.7f + 0.3f * (1f - localP))
        val alpha = (baseAlpha * (1f - localP * 0.35f)).coerceIn(0f, 1f)

        reusablePath.reset()
        val half = heartSizePx * 0.5f
        reusablePath.moveTo(0f, half * 0.85f)
        reusablePath.cubicTo(-half * 1.15f, half * 0.05f, -half, -half * 0.75f, 0f, -half * 0.25f)
        reusablePath.cubicTo(half, -half * 0.75f, half * 1.15f, half * 0.05f, 0f, half * 0.85f)
        reusablePath.close()

        translate(left = x, top = y) {
            drawPath(
                path = reusablePath,
                color = heartColor.copy(alpha = alpha),
            )
        }
    }
}

private data class PreloadedArtworkTrackState(
    val track: Track,
    val shouldFade: Boolean,
)

@Composable
private fun rememberPreloadedArtworkTrack(
    track: Track,
    targetWidthPx: Int,
    targetHeightPx: Int,
    maxDimensionPx: Int,
): PreloadedArtworkTrackState {
    val context = LocalContext.current
    var state by remember {
        mutableStateOf(PreloadedArtworkTrackState(track = track, shouldFade = false))
    }

    LaunchedEffect(
        track.mediaStoreId,
        track.dateModifiedSec,
        track.albumArtUri,
        targetWidthPx,
        targetHeightPx,
        maxDimensionPx,
    ) {
        if (state.track.mediaStoreId == track.mediaStoreId) {
            if (state.track != track) {
                state = PreloadedArtworkTrackState(track = track, shouldFade = false)
            }
            return@LaunchedEffect
        }
        val preloadRequest = ImageRequest.Builder(context)
            .data(
                TrackArtworkRequest(
                    mediaStoreId = track.mediaStoreId,
                    dateModifiedSec = track.dateModifiedSec,
                    albumArtUri = track.albumArtUri,
                    contentUri = track.contentUri,
                    format = track.format,
                    relativePath = track.relativePath,
                    displayName = track.displayName,
                    maxDimensionPx = maxDimensionPx,
                ),
            )
            .size(targetWidthPx, targetHeightPx)
            .build()
        val loadedInTime = withTimeoutOrNull(ARTWORK_PRELOAD_TIMEOUT_MS) {
            SingletonImageLoader.get(context).execute(preloadRequest)
            true
        } == true
        state = PreloadedArtworkTrackState(track = track, shouldFade = loadedInTime)
    }

    return state
}

@Composable
private fun NowPlayingSourcePlaylistLabel(
    playlistName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Row(
        modifier = modifier
            .heightIn(min = spacing.minTouchTarget)
            .clip(shapes.pill)
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = "Playing from playlist $playlistName. Opens playlist."
            }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        VayuTintedIcon(
            imageVector = VayuIcons.Playlists,
            contentDescription = null,
            tint = { NowPlayingSecondaryWhite },
            modifier = Modifier.size(14.dp),
        )
        VayuColorText(
            text = playlistName,
            style = TextStyle(
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = { NowPlayingSecondaryWhite },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

internal const val SEEK_STEP_MS = 10_000L
private const val ARTWORK_CROSSFADE_DURATION_MS = 180
private const val ARTWORK_PRELOAD_TIMEOUT_MS = 400L
private const val SOURCE_TAP_DEBOUNCE_MS = 500L
private const val NOW_PLAYING_HEART_BURST_DURATION_MS = 600
private val NowPlayingFavoritePink = Color(0xFFFF4D8D)
private val FLOATING_HEART_DX_DP = floatArrayOf(-15f, -6f, 4f, 14f, -10f, 9f)
private val FLOATING_HEART_RISE_DP = floatArrayOf(30f, 40f, 34f, 28f, 44f, 38f)
private val FLOATING_HEART_SIZE_DP = floatArrayOf(8f, 10f, 7f, 8f, 9f, 7f)
private const val DISMISS_DRAG_THRESHOLD_PX = 120f
private const val DOCK_DARK_VEIL_ALPHA = 0.72f
private const val DOCK_LABEL_HIDE_FONT_SCALE = 1.2f
private const val COVER_FLASH_FADE_DURATION_MS = 500
private const val COVER_FLASH_REDUCED_MOTION_HOLD_MS = 600L
private const val COVER_FLASH_CIRCLE_BG_ALPHA = 0.52f
private const val RAPID_DOUBLE_TAP_WINDOW_MS = 1_000L

private val TOP_BAR_HORIZONTAL_PADDING_DP = 12.dp
private val SCREEN_CONTENT_PADDING_DP = 24.dp
private val DOCK_HORIZONTAL_MARGIN_DP = 20.dp
private val DOCK_BOTTOM_SPACING_DP = 16.dp
private val COVER_MAX_COMPACT_DP = 310.dp
private val COVER_MAX_LARGE_DP = 420.dp
private val PORTRAIT_MAX_CONTENT_WIDTH_DP = 520.dp
private val TWO_PANE_MAX_WIDTH_DP = 1120.dp
private val TWO_PANE_CONTROLS_MAX_WIDTH_DP = 540.dp
private val COVER_FLASH_CIRCLE_SIZE_DP = 68.dp
private val NowPlayingCoverShape = RoundedCornerShape(24.dp)
private val NowPlayingCodecTagShape = RoundedCornerShape(6.dp)
