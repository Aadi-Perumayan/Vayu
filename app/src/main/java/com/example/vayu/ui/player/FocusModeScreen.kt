package com.example.vayu.ui.player

import android.os.SystemClock
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.vayu.R
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.VayuAlwaysDarkScope
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuMeshBackground
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.vayuSurface
import com.example.vayu.core.model.BedsideClockDisplay
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.BedsideMath
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.lyrics.model.LyricsUiState
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.playback.TrackArtworkRequest
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.adaptive.VayuAdaptiveLayoutInfo
import com.example.vayu.ui.components.TrackArtworkBox
import com.example.vayu.ui.navigation.VayuDestinationType
import com.example.vayu.ui.navigation.buildTransitionSpecTable
import com.example.vayu.ui.navigation.rememberPredictiveBackProgress
import com.example.vayu.ui.navigation.selectTransitionKind
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import java.util.Calendar

internal enum class FocusLayoutMode {
    PORTRAIT,
    TWO_PANE_LANDSCAPE,
    TWO_PANE_EXPANDED,
}

internal fun selectFocusLayoutMode(
    adaptiveInfo: VayuAdaptiveLayoutInfo,
): FocusLayoutMode = when (selectNowPlayingLayoutMode(adaptiveInfo)) {
    NowPlayingLayoutMode.PORTRAIT -> FocusLayoutMode.PORTRAIT
    NowPlayingLayoutMode.TWO_PANE_LANDSCAPE -> FocusLayoutMode.TWO_PANE_LANDSCAPE
    NowPlayingLayoutMode.TWO_PANE_EXPANDED -> FocusLayoutMode.TWO_PANE_EXPANDED
}

internal fun resolveFocusCoverMaxDp(layoutMode: FocusLayoutMode): Dp = when (layoutMode) {
    FocusLayoutMode.TWO_PANE_EXPANDED -> FOCUS_COVER_MAX_LARGE_DP
    FocusLayoutMode.PORTRAIT,
    FocusLayoutMode.TWO_PANE_LANDSCAPE -> FOCUS_COVER_MAX_COMPACT_DP
}

internal fun computeFocusPortraitCoverSizeDp(
    availableWidthDp: Dp,
    availableHeightDp: Dp,
    horizontalPaddingDp: Dp = FOCUS_HORIZONTAL_PADDING_DP,
    maxCoverDp: Dp = FOCUS_COVER_MAX_COMPACT_DP,
): Dp {
    val widthBound = (availableWidthDp - horizontalPaddingDp * 2).coerceAtLeast(0.dp)
    val heightBound = (availableHeightDp - FOCUS_PORTRAIT_CONTROLS_RESERVE_DP)
        .coerceAtLeast(FOCUS_PORTRAIT_MIN_COVER_DP)
    return minOf(widthBound, maxCoverDp, heightBound)
}

@Composable
fun FocusModeScreen(
    playbackState: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    keepScreenOnEnabled: Boolean,
    onExit: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    lyricsState: LyricsUiState = LyricsUiState(),
    dynamicArtworkEnabled: Boolean = true,
    nowPlayingBackground: NowPlayingBackground = NowPlayingBackground.COVER_FILL,
    darkCoverPalette: CoverPalette? = null,
    onRetryLyrics: () -> Unit = {},
    onChooseLyricsResult: () -> Unit = {},
    onImportLrcFile: () -> Unit = {},
    onPasteLyrics: () -> Unit = {},
    onLyricsVisibilityChanged: (Boolean) -> Unit = {},
) {
    var showLyrics by rememberSaveable { mutableStateOf(false) }
    var isStopwatchVisible by rememberSaveable { mutableStateOf(false) }
    var stopwatchIsRunning by rememberSaveable { mutableStateOf(false) }
    var stopwatchAccumulatedMs by rememberSaveable { mutableLongStateOf(0L) }
    var stopwatchStartElapsedMs by rememberSaveable { mutableStateOf<Long?>(null) }
    val stopwatchState = FocusStopwatchState(
        isRunning = stopwatchIsRunning,
        accumulatedMs = stopwatchAccumulatedMs,
        startElapsedMs = stopwatchStartElapsedMs,
    )

    val context = LocalContext.current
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

    var clockHour24 by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    var clockMinute by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.MINUTE)) }
    var stopwatchTickElapsedMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val now = Calendar.getInstance()
        clockHour24 = now.get(Calendar.HOUR_OF_DAY)
        clockMinute = now.get(Calendar.MINUTE)
        stopwatchTickElapsedMs = SystemClock.elapsedRealtime()
    }

    val isClockActive = isForeground && !showLyrics
    LaunchedEffect(isClockActive) {
        if (!isClockActive) return@LaunchedEffect
        while (isActive) {
            val now = Calendar.getInstance()
            clockHour24 = now.get(Calendar.HOUR_OF_DAY)
            clockMinute = now.get(Calendar.MINUTE)
            val delayMs = BedsideMath.msUntilNextMinute(
                second = now.get(Calendar.SECOND),
                millisecond = now.get(Calendar.MILLISECOND),
            )
            delay(delayMs)
        }
    }

    val shouldTickStopwatch = stopwatchIsRunning && isStopwatchVisible && isForeground && !showLyrics
    LaunchedEffect(shouldTickStopwatch, isStopwatchVisible, stopwatchIsRunning) {
        stopwatchTickElapsedMs = SystemClock.elapsedRealtime()
        if (!shouldTickStopwatch) return@LaunchedEffect
        while (isActive) {
            val now = SystemClock.elapsedRealtime()
            stopwatchTickElapsedMs = now
            val elapsed = FocusStopwatchMath.elapsedMs(stopwatchState, now)
            val msToNextSecond = (1000L - (elapsed % 1000L)).coerceIn(50L, 1000L)
            delay(msToNextSecond)
        }
    }

    val systemIs24Hour = DateFormat.is24HourFormat(context)
    val clockDisplay = remember(clockHour24, clockMinute, systemIs24Hour) {
        BedsideMath.formatClock(
            hour24 = clockHour24,
            minute = clockMinute,
            format = BedsideClockFormat.SYSTEM,
            systemIs24Hour = systemIs24Hour,
        )
    }
    val displayedStopwatchMs = remember(stopwatchState, stopwatchTickElapsedMs) {
        FocusStopwatchMath.elapsedMs(stopwatchState, stopwatchTickElapsedMs)
    }

    val latestOnLyricsVisibilityChanged by rememberUpdatedState(onLyricsVisibilityChanged)
    DisposableEffect(showLyrics) {
        latestOnLyricsVisibilityChanged(showLyrics)
        onDispose {
            latestOnLyricsVisibilityChanged(false)
        }
    }

    val track = playbackState.currentTrack
    if (track == null) {
        LaunchedEffect(Unit) {
            showLyrics = false
            onExit()
        }
        return
    }

    KeepScreenOnEffect(
        settingEnabled = keepScreenOnEnabled,
        isPlaying = playbackState.isPlaying,
        isScreenActive = !showLyrics,
    )
    ImmersiveStatusBarEffect(active = !showLyrics)

    val motion = VayuThemeTokens.motion
    val backProgress = rememberPredictiveBackProgress(
        enabled = !showLyrics,
        reducedMotion = motion.reducedMotion,
        onCommit = onExit,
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
                        val s = 1f - 0.04f * p
                        scaleX = s
                        scaleY = s
                        alpha = 1f - 0.35f * p
                    }
                },
        ) {
            FocusModeContent(
                track = track,
                playbackState = playbackState,
                positionMsFlow = positionMsFlow,
                dynamicArtworkEnabled = dynamicArtworkEnabled,
                hasDarkPalette = darkCoverPalette != null,
                isControlsVisible = !showLyrics,
                clockDisplay = clockDisplay,
                isStopwatchVisible = isStopwatchVisible,
                stopwatchElapsedMs = displayedStopwatchMs,
                isStopwatchRunning = stopwatchIsRunning,
                onToggleStopwatchVisible = {
                    stopwatchTickElapsedMs = SystemClock.elapsedRealtime()
                    isStopwatchVisible = !isStopwatchVisible
                },
                onToggleStopwatchRunning = {
                    val now = SystemClock.elapsedRealtime()
                    val next = FocusStopwatchMath.toggle(stopwatchState, now)
                    stopwatchIsRunning = next.isRunning
                    stopwatchAccumulatedMs = next.accumulatedMs
                    stopwatchStartElapsedMs = next.startElapsedMs
                    stopwatchTickElapsedMs = now
                },
                onResetStopwatch = {
                    val next = FocusStopwatchMath.reset()
                    stopwatchIsRunning = next.isRunning
                    stopwatchAccumulatedMs = next.accumulatedMs
                    stopwatchStartElapsedMs = next.startElapsedMs
                    stopwatchTickElapsedMs = SystemClock.elapsedRealtime()
                },
                onExit = onExit,
                onOpenLyrics = { showLyrics = true },
                onTogglePlayPause = onTogglePlayPause,
                onSkipNext = onSkipNext,
                onSkipPrevious = onSkipPrevious,
                onSeekTo = onSeekTo,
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
                    darkCoverPalette = darkCoverPalette,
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
                )
            }
        }
    }
}

@Composable
private fun FocusModeContent(
    track: Track,
    playbackState: PlaybackUiState,
    positionMsFlow: StateFlow<Long>,
    dynamicArtworkEnabled: Boolean,
    hasDarkPalette: Boolean,
    isControlsVisible: Boolean,
    clockDisplay: BedsideClockDisplay,
    isStopwatchVisible: Boolean,
    stopwatchElapsedMs: Long,
    isStopwatchRunning: Boolean,
    onToggleStopwatchVisible: () -> Unit,
    onToggleStopwatchRunning: () -> Unit,
    onResetStopwatch: () -> Unit,
    onExit: () -> Unit,
    onOpenLyrics: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val adaptive = LocalVayuAdaptiveLayout.current
    val layoutMode = remember(adaptive) { selectFocusLayoutMode(adaptive) }
    val coverMaxDp = remember(layoutMode) { resolveFocusCoverMaxDp(layoutMode) }

    var manualSeekTick by remember { mutableLongStateOf(0L) }
    val playButtonScale = rememberPlayButtonBounceScale(playbackState.isPlaying)
    val handleSeekTo: (Long) -> Unit = remember(onSeekTo) {
        { targetMs ->
            onSeekTo(targetMs)
            manualSeekTick++
        }
    }
    val exitCd = stringResource(R.string.focus_exit)
    val stopwatchCd = stringResource(R.string.focus_stopwatch)
    val motion = VayuThemeTokens.motion

    Box(modifier = modifier.fillMaxSize()) {
        VayuMeshBackground(
            isDynamicMeshActive = dynamicArtworkEnabled && hasDarkPalette,
            isDarkAppearance = true,
            dynamicArtworkEnabled = dynamicArtworkEnabled,
            isBedsideVisible = false,
        )

        if (layoutMode == FocusLayoutMode.PORTRAIT) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .stableImmersiveBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = TOP_BAR_EDGE_PADDING_DP,
                            vertical = TOP_BAR_VERTICAL_PADDING_DP,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlayerTopBarCircleButton(
                        icon = VayuIcons.Close,
                        contentDescription = exitCd,
                        tintProvider = { colors.primaryText },
                        onClick = onExit,
                    )

                    FocusClockLabel(
                        clockDisplay = clockDisplay,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                    )

                    PlayerTopBarCircleButton(
                        icon = VayuIcons.Stopwatch,
                        contentDescription = stopwatchCd,
                        tintProvider = {
                            if (isStopwatchVisible) colors.accentText else colors.primaryText
                        },
                        backgroundColorProvider = {
                            if (isStopwatchVisible) colors.selectedFill else colors.glassSurface
                        },
                        onClick = onToggleStopwatchVisible,
                    )
                }

                AnimatedVisibility(
                    visible = isStopwatchVisible,
                    enter = fadeIn(motion.shortTween(180)),
                    exit = fadeOut(motion.shortTween(150)),
                ) {
                    FocusStopwatchBar(
                        elapsedMs = stopwatchElapsedMs,
                        isRunning = isStopwatchRunning,
                        onToggleRunning = onToggleStopwatchRunning,
                        onReset = onResetStopwatch,
                        modifier = Modifier.padding(horizontal = TOP_BAR_EDGE_PADDING_DP),
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val constrainedWidth = minOf(maxWidth, FOCUS_PORTRAIT_MAX_CONTENT_WIDTH_DP)
                    val viewportHeight = maxHeight
                    val coverSize = computeFocusPortraitCoverSizeDp(
                        availableWidthDp = constrainedWidth,
                        availableHeightDp = viewportHeight,
                        horizontalPaddingDp = FOCUS_HORIZONTAL_PADDING_DP,
                        maxCoverDp = coverMaxDp,
                    )
                    val isTightVertical = viewportHeight < FOCUS_TIGHT_HEIGHT_THRESHOLD_DP
                    val coverToMetaGap = if (isTightVertical) 12.dp else 20.dp
                    val sectionGap = if (isTightVertical) 10.dp else 16.dp
                    val bottomPad = if (isTightVertical) 8.dp else 16.dp

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = FOCUS_PORTRAIT_MAX_CONTENT_WIDTH_DP)
                                .fillMaxWidth()
                                .heightIn(min = viewportHeight)
                                .padding(horizontal = FOCUS_HORIZONTAL_PADDING_DP)
                                .padding(bottom = bottomPad),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            FocusArtworkCard(
                                track = track,
                                coverSizeDp = coverSize,
                                modifier = Modifier.size(coverSize),
                            )

                            Spacer(modifier = Modifier.height(coverToMetaGap))

                            FocusTrackMetadata(track = track)

                            Spacer(modifier = Modifier.height(sectionGap))

                            NowPlayingFlatSeekSection(
                                trackId = track.mediaStoreId,
                                positionMsFlow = positionMsFlow,
                                durationMs = playbackState.durationMs,
                                isPlaying = playbackState.isPlaying,
                                isVisible = isControlsVisible,
                                manualSeekTick = manualSeekTick,
                                onSeekTo = handleSeekTo,
                            )

                            Spacer(modifier = Modifier.height(sectionGap))

                            FocusTransportControls(
                                isPlaying = playbackState.isPlaying,
                                playButtonScale = playButtonScale,
                                onSkipPrevious = onSkipPrevious,
                                onTogglePlayPause = onTogglePlayPause,
                                onSkipNext = onSkipNext,
                            )

                            Spacer(modifier = Modifier.height(sectionGap))

                            FocusLyricsPill(onClick = onOpenLyrics)
                        }
                    }
                }
            }
        } else {
            val isExpanded = layoutMode == FocusLayoutMode.TWO_PANE_EXPANDED
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .stableImmersiveBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxSize()
                        .widthIn(max = FOCUS_TWO_PANE_MAX_WIDTH_DP)
                        .padding(
                            start = if (isExpanded) spacing.section else 56.dp,
                            end = if (isExpanded) spacing.section else FOCUS_HORIZONTAL_PADDING_DP,
                            top = if (isExpanded) spacing.section else spacing.compact,
                            bottom = if (isExpanded) spacing.section else spacing.compact,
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
                        FocusArtworkCard(
                            track = track,
                            coverSizeDp = artSize,
                            modifier = Modifier.size(artSize),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val paneHeight = maxHeight
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(max = FOCUS_PORTRAIT_MAX_CONTENT_WIDTH_DP)
                                        .fillMaxWidth()
                                        .heightIn(min = paneHeight)
                                        .padding(horizontal = FOCUS_HORIZONTAL_PADDING_DP),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    AnimatedVisibility(
                                        visible = isStopwatchVisible,
                                        enter = fadeIn(motion.shortTween(180)),
                                        exit = fadeOut(motion.shortTween(150)),
                                    ) {
                                        FocusStopwatchBar(
                                            elapsedMs = stopwatchElapsedMs,
                                            isRunning = isStopwatchRunning,
                                            onToggleRunning = onToggleStopwatchRunning,
                                            onReset = onResetStopwatch,
                                            modifier = Modifier.padding(bottom = if (isExpanded) 16.dp else 10.dp),
                                        )
                                    }

                                    FocusTrackMetadata(track = track)

                                    Spacer(modifier = Modifier.height(if (isExpanded) 20.dp else 12.dp))

                                    NowPlayingFlatSeekSection(
                                        trackId = track.mediaStoreId,
                                        positionMsFlow = positionMsFlow,
                                        durationMs = playbackState.durationMs,
                                        isPlaying = playbackState.isPlaying,
                                        isVisible = isControlsVisible,
                                        manualSeekTick = manualSeekTick,
                                        onSeekTo = handleSeekTo,
                                    )

                                    Spacer(modifier = Modifier.height(if (isExpanded) 20.dp else 12.dp))

                                    FocusTransportControls(
                                        isPlaying = playbackState.isPlaying,
                                        playButtonScale = playButtonScale,
                                        onSkipPrevious = onSkipPrevious,
                                        onTogglePlayPause = onTogglePlayPause,
                                        onSkipNext = onSkipNext,
                                    )

                                    Spacer(modifier = Modifier.height(if (isExpanded) 20.dp else 12.dp))

                                    FocusLyricsPill(onClick = onOpenLyrics)
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .fillMaxWidth()
                        .padding(
                            horizontal = TOP_BAR_EDGE_PADDING_DP,
                            vertical = TOP_BAR_VERTICAL_PADDING_DP,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    PlayerTopBarCircleButton(
                        icon = VayuIcons.Close,
                        contentDescription = exitCd,
                        tintProvider = { colors.primaryText },
                        onClick = onExit,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FocusClockLabel(clockDisplay = clockDisplay)

                        PlayerTopBarCircleButton(
                            icon = VayuIcons.Stopwatch,
                            contentDescription = stopwatchCd,
                            tintProvider = {
                                if (isStopwatchVisible) colors.accentText else colors.primaryText
                            },
                            backgroundColorProvider = {
                                if (isStopwatchVisible) colors.selectedFill else colors.glassSurface
                            },
                            onClick = onToggleStopwatchVisible,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusArtworkCard(
    track: Track,
    coverSizeDp: Dp,
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion
    val density = LocalDensity.current
    val coverMaxPx = remember(density, coverSizeDp) {
        with(density) {
            coverSizeDp.roundToPx().coerceIn(512, TrackArtworkRequest.FULL_ART_DIM_PX)
        }
    }

    Box(modifier = modifier) {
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
                shape = FocusCoverShape,
                largePlaceholder = true,
                badgeLabel = null,
                contentDescription = "${targetTrack.album} artwork",
                maxDimensionPx = coverMaxPx,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun FocusTrackMetadata(track: Track) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing

    val titleStyle = remember {
        TextStyle(
            fontSize = 24.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp,
        )
    }
    val artistStyle = remember {
        TextStyle(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VayuColorText(
            text = track.title,
            style = titleStyle,
            color = { colors.primaryText },
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(spacing.iconGap))
        VayuColorText(
            text = track.artist,
            style = artistStyle,
            color = { colors.secondaryText },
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
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
) {
    val prevCd = stringResource(R.string.now_playing_previous)
    val nextCd = stringResource(R.string.now_playing_next)

    Row(
        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerTransportIconButton(
            icon = VayuIcons.Previous,
            contentDescription = prevCd,
            onClick = onSkipPrevious,
            iconSize = 28.dp,
            rippleColor = Color.White,
        )

        PlayerPlayPauseButton(
            isPlaying = isPlaying,
            playButtonScale = playButtonScale,
            onTogglePlayPause = onTogglePlayPause,
            buttonSize = FOCUS_PLAY_BUTTON_SIZE_DP,
            iconSize = 28.dp,
            rippleColor = Color.White,
        )

        PlayerTransportIconButton(
            icon = VayuIcons.Next,
            contentDescription = nextCd,
            onClick = onSkipNext,
            iconSize = 28.dp,
            rippleColor = Color.White,
        )
    }
}

@Composable
private fun FocusLyricsPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val shapes = VayuThemeTokens.shapes
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
    val label = stringResource(R.string.now_playing_action_lyrics)
    val surfaceStyle = LocalSurfaceStyle.current

    val labelStyle = remember {
        TextStyle(
            fontSize = 15.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
        )
    }

    Row(
        modifier = modifier
            .heightIn(min = spacing.minTouchTarget)
            .pressScale(interactionSource, enabled = true)
            .vayuSurface(
                shape = shapes.pill,
                immersiveDark = true,
                isFloatingOrControl = true,
                showBorder = surfaceStyle == SurfaceStyle.FLAT,
                fillProvider = { colors.primaryText.copy(alpha = 0.10f) },
            )
            .indication(interactionSource, indication)
            .clickable(
                enabled = true,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        VayuTintedIcon(
            imageVector = VayuIcons.Lyrics,
            contentDescription = null,
            tint = { colors.primaryText },
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(spacing.compact))
        VayuColorText(
            text = label,
            style = labelStyle,
            color = { colors.primaryText },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FocusClockLabel(
    clockDisplay: BedsideClockDisplay,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        VayuColorText(
            text = clockDisplay.timeText,
            color = { colors.primaryText },
            style = TextStyle(
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum",
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (clockDisplay.amPmLabel != null) {
            Spacer(modifier = Modifier.width(4.dp))
            VayuColorText(
                text = clockDisplay.amPmLabel,
                color = { colors.secondaryText },
                style = TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
        }
    }
}

private val TOP_BAR_EDGE_PADDING_DP = 12.dp
private val TOP_BAR_VERTICAL_PADDING_DP = 8.dp
private val FOCUS_HORIZONTAL_PADDING_DP = 24.dp
private val FOCUS_COVER_MAX_COMPACT_DP = 344.dp
private val FOCUS_COVER_MAX_LARGE_DP = 420.dp
private val FOCUS_PORTRAIT_MAX_CONTENT_WIDTH_DP = 480.dp
private val FOCUS_TWO_PANE_MAX_WIDTH_DP = 1120.dp
private val FOCUS_PLAY_BUTTON_SIZE_DP = 68.dp
private val FOCUS_PORTRAIT_CONTROLS_RESERVE_DP = 328.dp
private val FOCUS_PORTRAIT_MIN_COVER_DP = 160.dp
private val FOCUS_TIGHT_HEIGHT_THRESHOLD_DP = 560.dp
private val FocusCoverShape = RoundedCornerShape(24.dp)
