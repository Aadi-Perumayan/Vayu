package com.example.vayu.ui.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.SystemClock
import android.text.format.DateFormat
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.vayu.R
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.VayuAlwaysDarkScope
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuMeshBackground
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.resolveCoverShape
import com.example.vayu.core.designsystem.vayuSurface
import com.example.vayu.core.model.BedsideClockDisplay
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.BedsideMath
import com.example.vayu.core.model.LyricsStyle
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverColorSample
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.lyrics.model.LyricsDisplayStatus
import com.example.vayu.lyrics.model.LyricsLine
import com.example.vayu.lyrics.model.LyricsUiState
import com.example.vayu.lyrics.parser.LrcParser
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

internal data class FocusBatteryState(
    val percent: Int,
    val isCharging: Boolean,
)

internal fun parseBatteryIntent(intent: Intent?): FocusBatteryState? {
    if (intent == null) return null
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    if (level < 0 || scale <= 0) return null
    val percent = ((level * 100f) / scale.toFloat()).roundToInt().coerceIn(0, 100)
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    return FocusBatteryState(percent = percent, isCharging = isCharging)
}

internal enum class FocusOverlay {
    NONE,
    LYRICS,
    VISUALIZER,
}

internal fun toggleFocusOverlay(
    current: FocusOverlay,
    target: FocusOverlay,
): FocusOverlay = if (current == target) FocusOverlay.NONE else target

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
    lyricsStyle: LyricsStyle = LyricsStyle.FANCY,
    darkCoverPalette: CoverPalette? = null,
    coverColorSample: CoverColorSample? = null,
    onRetryLyrics: () -> Unit = {},
    onChooseLyricsResult: () -> Unit = {},
    onImportLrcFile: () -> Unit = {},
    onPasteLyrics: () -> Unit = {},
    onLyricsVisibilityChanged: (Boolean) -> Unit = {},
    onVisualizerVisibilityChanged: (Boolean) -> Unit = {},
    onSampleVisualizerFrame: (FloatArray, FloatArray, Boolean) -> Unit = { _, _, _ -> },
    onSampleVisualizerFeatures: ((FloatArray, FloatArray, FloatArray, Boolean, Float, Boolean) -> Unit)? = null,
) {
    var activeOverlay by rememberSaveable { mutableStateOf(FocusOverlay.NONE) }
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

    val isClockActive = isForeground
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

    val shouldTickStopwatch = stopwatchIsRunning && isStopwatchVisible && isForeground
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

    var batteryState by remember { mutableStateOf<FocusBatteryState?>(null) }
    DisposableEffect(context, isForeground) {
        if (!isForeground) {
            onDispose {}
        } else {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    parseBatteryIntent(intent)?.let { batteryState = it }
                }
            }
            val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val sticky = ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            parseBatteryIntent(sticky)?.let { batteryState = it }
            onDispose {
                try {
                    context.unregisterReceiver(receiver)
                } catch (_: IllegalArgumentException) {
                    // Already unregistered.
                }
            }
        }
    }

    val isLyricsOverlayVisible = activeOverlay == FocusOverlay.LYRICS
    val latestOnLyricsVisibilityChanged by rememberUpdatedState(onLyricsVisibilityChanged)
    DisposableEffect(isLyricsOverlayVisible) {
        latestOnLyricsVisibilityChanged(isLyricsOverlayVisible)
        onDispose {
            latestOnLyricsVisibilityChanged(false)
        }
    }
    val isVisualizerOverlayVisible = activeOverlay == FocusOverlay.VISUALIZER
    val latestOnVisualizerVisibilityChanged by rememberUpdatedState(onVisualizerVisibilityChanged)
    DisposableEffect(isVisualizerOverlayVisible) {
        latestOnVisualizerVisibilityChanged(isVisualizerOverlayVisible)
        onDispose {
            latestOnVisualizerVisibilityChanged(false)
        }
    }

    val track = playbackState.currentTrack
    if (track == null) {
        LaunchedEffect(Unit) {
            activeOverlay = FocusOverlay.NONE
            onExit()
        }
        return
    }

    KeepScreenOnEffect(
        settingEnabled = keepScreenOnEnabled,
        isPlaying = playbackState.isPlaying,
        isScreenActive = true,
    )
    ImmersiveStatusBarEffect(active = true)

    val motion = VayuThemeTokens.motion
    val backProgress = rememberPredictiveBackProgress(
        enabled = true,
        reducedMotion = motion.reducedMotion,
        onCommit = onExit,
    )

    VayuAlwaysDarkScope(
        darkCoverPalette = darkCoverPalette,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
    ) { _ ->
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
                lyricsState = lyricsState,
                lyricsStyle = lyricsStyle,
                positionMsFlow = positionMsFlow,
                dynamicArtworkEnabled = dynamicArtworkEnabled,
                hasDarkPalette = darkCoverPalette != null,
                coverColorSample = coverColorSample,
                isControlsVisible = isForeground,
                isForeground = isForeground,
                activeOverlay = activeOverlay,
                clockDisplay = clockDisplay,
                batteryState = batteryState,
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
                onToggleLyricsOverlay = {
                    activeOverlay = toggleFocusOverlay(activeOverlay, FocusOverlay.LYRICS)
                },
                onToggleVisualizerOverlay = {
                    activeOverlay = toggleFocusOverlay(activeOverlay, FocusOverlay.VISUALIZER)
                },
                onSampleVisualizerFrame = onSampleVisualizerFrame,
                onSampleVisualizerFeatures = onSampleVisualizerFeatures,
                onTogglePlayPause = onTogglePlayPause,
                onSkipNext = onSkipNext,
                onSkipPrevious = onSkipPrevious,
                onSeekTo = onSeekTo,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun FocusModeContent(
    track: Track,
    playbackState: PlaybackUiState,
    lyricsState: LyricsUiState,
    lyricsStyle: LyricsStyle,
    positionMsFlow: StateFlow<Long>,
    dynamicArtworkEnabled: Boolean,
    hasDarkPalette: Boolean,
    coverColorSample: CoverColorSample?,
    isControlsVisible: Boolean,
    isForeground: Boolean,
    activeOverlay: FocusOverlay,
    clockDisplay: BedsideClockDisplay,
    batteryState: FocusBatteryState?,
    isStopwatchVisible: Boolean,
    stopwatchElapsedMs: Long,
    isStopwatchRunning: Boolean,
    onToggleStopwatchVisible: () -> Unit,
    onToggleStopwatchRunning: () -> Unit,
    onResetStopwatch: () -> Unit,
    onExit: () -> Unit,
    onToggleLyricsOverlay: () -> Unit,
    onToggleVisualizerOverlay: () -> Unit,
    onSampleVisualizerFrame: (FloatArray, FloatArray, Boolean) -> Unit,
    onSampleVisualizerFeatures: ((FloatArray, FloatArray, FloatArray, Boolean, Float, Boolean) -> Unit)?,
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
    val surfaceStyle = LocalSurfaceStyle.current
    val rippleState = rememberPlayerRippleState()

    Box(modifier = modifier.fillMaxSize()) {
        VayuMeshBackground(
            isDynamicMeshActive = dynamicArtworkEnabled && hasDarkPalette,
            isDarkAppearance = true,
            dynamicArtworkEnabled = dynamicArtworkEnabled,
            isBedsideVisible = false,
        )

        PlayerScreenRippleOverlay(
            rippleState = rippleState,
            rippleColorProvider = {
                if (surfaceStyle == SurfaceStyle.FLAT) colors.primaryText else colors.accent
            },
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

                    FocusClockAndBatteryRow(
                        clockDisplay = clockDisplay,
                        batteryState = batteryState,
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
                                activeOverlay = activeOverlay,
                                lyricsState = lyricsState,
                                lyricsStyle = lyricsStyle,
                                positionMsFlow = positionMsFlow,
                                isForeground = isForeground,
                                isPlaying = playbackState.isPlaying,
                                coverColorSample = coverColorSample,
                                onSampleVisualizerFrame = onSampleVisualizerFrame,
                                onSampleVisualizerFeatures = onSampleVisualizerFeatures,
                                modifier = Modifier.size(coverSize),
                            )

                            Spacer(modifier = Modifier.height(coverToMetaGap))

                            FocusTrackMetadata(track = track)

                            Spacer(modifier = Modifier.height(sectionGap))

                            NowPlayingSeekControlSection(
                                trackId = track.mediaStoreId,
                                positionMsFlow = positionMsFlow,
                                durationMs = playbackState.durationMs,
                                isPlaying = playbackState.isPlaying,
                                isVisible = isControlsVisible,
                                manualSeekTick = manualSeekTick,
                                onSeekTo = handleSeekTo,
                                controlsSize = ControlsSize.COMPACT,
                            )

                            Spacer(modifier = Modifier.height(sectionGap))

                            NowPlayingTransportRow(
                                isPlaying = playbackState.isPlaying,
                                playButtonScale = playButtonScale,
                                onSkipPrevious = onSkipPrevious,
                                onTogglePlayPause = onTogglePlayPause,
                                onSkipNext = onSkipNext,
                                controlsSize = ControlsSize.COMPACT,
                                useDeepQuickPress = true,
                                onButtonActivated = rippleState::trigger,
                            )

                            Spacer(modifier = Modifier.height(sectionGap))

                            FocusOverlayBottomRow(
                                activeOverlay = activeOverlay,
                                onToggleLyricsOverlay = onToggleLyricsOverlay,
                                onToggleVisualizerOverlay = onToggleVisualizerOverlay,
                            )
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
                            activeOverlay = activeOverlay,
                            lyricsState = lyricsState,
                            lyricsStyle = lyricsStyle,
                            positionMsFlow = positionMsFlow,
                            isForeground = isForeground,
                            isPlaying = playbackState.isPlaying,
                            coverColorSample = coverColorSample,
                            onSampleVisualizerFrame = onSampleVisualizerFrame,
                            onSampleVisualizerFeatures = onSampleVisualizerFeatures,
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

                                    NowPlayingSeekControlSection(
                                        trackId = track.mediaStoreId,
                                        positionMsFlow = positionMsFlow,
                                        durationMs = playbackState.durationMs,
                                        isPlaying = playbackState.isPlaying,
                                        isVisible = isControlsVisible,
                                        manualSeekTick = manualSeekTick,
                                        onSeekTo = handleSeekTo,
                                        controlsSize = ControlsSize.COMPACT,
                                    )

                                    Spacer(modifier = Modifier.height(if (isExpanded) 20.dp else 12.dp))

                                    NowPlayingTransportRow(
                                        isPlaying = playbackState.isPlaying,
                                        playButtonScale = playButtonScale,
                                        onSkipPrevious = onSkipPrevious,
                                        onTogglePlayPause = onTogglePlayPause,
                                        onSkipNext = onSkipNext,
                                        controlsSize = ControlsSize.COMPACT,
                                        useDeepQuickPress = true,
                                        onButtonActivated = rippleState::trigger,
                                    )

                                    Spacer(modifier = Modifier.height(if (isExpanded) 20.dp else 12.dp))

                                    FocusOverlayBottomRow(
                                        activeOverlay = activeOverlay,
                                        onToggleLyricsOverlay = onToggleLyricsOverlay,
                                        onToggleVisualizerOverlay = onToggleVisualizerOverlay,
                                    )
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
                        FocusClockAndBatteryRow(
                            clockDisplay = clockDisplay,
                            batteryState = batteryState,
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
                }
            }
        }
    }
}

@Composable
private fun FocusArtworkCard(
    track: Track,
    coverSizeDp: Dp,
    activeOverlay: FocusOverlay,
    lyricsState: LyricsUiState,
    lyricsStyle: LyricsStyle,
    positionMsFlow: StateFlow<Long>,
    isForeground: Boolean,
    isPlaying: Boolean,
    coverColorSample: CoverColorSample?,
    onSampleVisualizerFrame: (FloatArray, FloatArray, Boolean) -> Unit,
    onSampleVisualizerFeatures: ((FloatArray, FloatArray, FloatArray, Boolean, Float, Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion
    val activeCoverShape = resolveCoverShape(VayuThemeTokens.coverShape, roundedDefault = FocusCoverShape)
    val density = LocalDensity.current
    val coverMaxPx = remember(density, coverSizeDp) {
        with(density) {
            coverSizeDp.roundToPx().coerceIn(512, TrackArtworkRequest.FULL_ART_DIM_PX)
        }
    }
    val showLyricsOverlay = activeOverlay == FocusOverlay.LYRICS
    val showVisualizerOverlay = activeOverlay == FocusOverlay.VISUALIZER

    Box(
        modifier = modifier.clip(activeCoverShape),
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
                shape = activeCoverShape,
                largePlaceholder = true,
                badgeLabel = null,
                contentDescription = "${targetTrack.album} artwork",
                maxDimensionPx = coverMaxPx,
                modifier = Modifier.fillMaxSize(),
            )
        }

        AnimatedVisibility(
            visible = showLyricsOverlay,
            enter = fadeIn(motion.mediumFade()),
            exit = fadeOut(motion.mediumFade()),
            modifier = Modifier.fillMaxSize(),
        ) {
            FocusCoverLyricsOverlay(
                track = track,
                coverShape = activeCoverShape,
                lyricsState = lyricsState,
                lyricsStyle = lyricsStyle,
                positionMsFlow = positionMsFlow,
                isVisible = showLyricsOverlay && isForeground,
            )
        }

        AnimatedVisibility(
            visible = showVisualizerOverlay,
            enter = fadeIn(motion.mediumFade()),
            exit = fadeOut(motion.mediumFade()),
            modifier = Modifier.fillMaxSize(),
        ) {
            FocusCoverVisualizerOverlay(
                track = track,
                coverShape = activeCoverShape,
                isVisible = showVisualizerOverlay && isForeground,
                isPlaying = isPlaying,
                coverColorSample = coverColorSample,
                onSampleFrame = onSampleVisualizerFrame,
                onSampleFeatures = onSampleVisualizerFeatures,
            )
        }
    }
}

@Composable
private fun FocusDimmedBlurredCoverBox(
    track: Track,
    coverShape: androidx.compose.ui.graphics.Shape,
    content: @Composable () -> Unit,
) {
    val blurredState = rememberBlurredCoverState(track = track)
    val entry = blurredState.entry
    val scrimAlpha = remember(entry?.p90Luminance) {
        if (entry != null) {
            computeRequiredDarkScrimAlpha(backgroundLuminance = entry.p90Luminance)
        } else {
            0.85f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(coverShape),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (entry != null) {
                val imageBitmap = entry.bitmap.asImageBitmap()
                drawImage(
                    image = imageBitmap,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.Medium,
                )
            } else {
                drawRect(color = NOW_PLAYING_FALLBACK_BG)
            }
            drawRect(color = NOW_PLAYING_FALLBACK_BG.copy(alpha = scrimAlpha))
        }
        content()
    }
}

@Composable
private fun FocusCoverLyricsOverlay(
    track: Track,
    coverShape: androidx.compose.ui.graphics.Shape,
    lyricsState: LyricsUiState,
    lyricsStyle: LyricsStyle,
    positionMsFlow: StateFlow<Long>,
    isVisible: Boolean,
) {
    FocusDimmedBlurredCoverBox(track = track, coverShape = coverShape) {
        FocusCoverLyricsBody(
            trackId = track.mediaStoreId,
            lyricsState = lyricsState,
            lyricsStyle = lyricsStyle,
            positionMsFlow = positionMsFlow,
            isVisible = isVisible,
        )
    }
}

@Composable
private fun FocusCoverVisualizerOverlay(
    track: Track,
    coverShape: androidx.compose.ui.graphics.Shape,
    isVisible: Boolean,
    isPlaying: Boolean,
    coverColorSample: CoverColorSample?,
    onSampleFrame: (FloatArray, FloatArray, Boolean) -> Unit,
    onSampleFeatures: ((FloatArray, FloatArray, FloatArray, Boolean, Float, Boolean) -> Unit)? = null,
) {
    FocusDimmedBlurredCoverBox(track = track, coverShape = coverShape) {
        CoverVisualizerOverlay(
            isVisible = isVisible,
            isPlaying = isPlaying,
            coverShape = coverShape,
            coverColorSample = coverColorSample,
            onSampleFrame = onSampleFrame,
            onSampleFeatures = onSampleFeatures,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun FocusCoverLyricsBody(
    trackId: Long,
    lyricsState: LyricsUiState,
    lyricsStyle: LyricsStyle,
    positionMsFlow: StateFlow<Long>,
    isVisible: Boolean,
) {
    when (lyricsState.status) {
        LyricsDisplayStatus.LOADING -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(
                        color = NowPlayingPrimaryWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp),
                    )
                    VayuColorText(
                        text = stringResource(R.string.lyrics_loading_message),
                        color = { NowPlayingSecondaryWhite },
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        LyricsDisplayStatus.LOADED -> {
            if (lyricsState.isSynced && lyricsState.syncedLines.isNotEmpty()) {
                FocusCoverSyncedLyricsList(
                    trackId = trackId,
                    lines = lyricsState.syncedLines,
                    offsetMs = lyricsState.offsetMs,
                    lyricsStyle = lyricsStyle,
                    positionMsFlow = positionMsFlow,
                    isVisible = isVisible,
                )
            } else if (lyricsState.plainLines.isNotEmpty()) {
                FocusCoverPlainLyricsList(
                    lines = lyricsState.plainLines,
                )
            } else {
                FocusCoverLyricsMessage(
                    title = stringResource(R.string.lyrics_state_not_found_title),
                    subtitle = stringResource(R.string.lyrics_state_not_found_subtitle),
                )
            }
        }

        LyricsDisplayStatus.INSTRUMENTAL -> {
            FocusCoverLyricsMessage(
                title = stringResource(R.string.lyrics_state_instrumental_title),
                subtitle = stringResource(R.string.lyrics_state_instrumental_subtitle),
            )
        }

        LyricsDisplayStatus.OFFLINE -> {
            FocusCoverLyricsMessage(
                title = stringResource(R.string.lyrics_state_offline_title),
                subtitle = stringResource(R.string.lyrics_state_offline_subtitle),
            )
        }

        LyricsDisplayStatus.NOT_FOUND -> {
            FocusCoverLyricsMessage(
                title = stringResource(R.string.lyrics_state_not_found_title),
                subtitle = stringResource(R.string.lyrics_state_not_found_subtitle),
            )
        }

        LyricsDisplayStatus.IDLE -> {
            FocusCoverLyricsMessage(
                title = stringResource(R.string.lyrics_state_idle_title),
                subtitle = stringResource(R.string.lyrics_state_idle_subtitle),
            )
        }
    }
}

internal fun isFocusUserScrollActive(
    isPointerDown: Boolean,
    isDragging: Boolean,
    isScrollInProgress: Boolean,
    isProgrammaticScroll: Boolean,
): Boolean = isPointerDown || isDragging || (isScrollInProgress && !isProgrammaticScroll)

@Composable
private fun FocusCoverSyncedLyricsList(
    trackId: Long,
    lines: List<LyricsLine>,
    offsetMs: Long,
    lyricsStyle: LyricsStyle,
    positionMsFlow: StateFlow<Long>,
    isVisible: Boolean,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val motion = VayuThemeTokens.motion
    val textSizeScale = VayuThemeTokens.lyricsTextSize.multiplier
    val isFancy = lyricsStyle == LyricsStyle.FANCY
    val listState = rememberLazyListState()
    var browseState by remember(trackId) {
        mutableStateOf(FancyLyricsBrowseState(trackId = trackId, isFollowing = true))
    }
    var isPointerDown by remember(trackId) { mutableStateOf(false) }
    var isDragging by remember(trackId) { mutableStateOf(false) }
    var isProgrammaticScroll by remember(trackId) { mutableStateOf(false) }

    LaunchedEffect(trackId) {
        browseState = reduceFancyBrowseOnTrackChange(browseState, trackId)
    }

    LaunchedEffect(listState.interactionSource, trackId) {
        listState.interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is DragInteraction.Start -> {
                    isDragging = true
                    browseState = reduceFancyBrowseOnUserDragStart(browseState)
                }
                is DragInteraction.Stop,
                is DragInteraction.Cancel -> {
                    isDragging = false
                }
                is PressInteraction.Press -> {
                    if (!browseState.isFollowing) {
                        browseState = reduceFancyBrowseOnTouchOrFlingActive(browseState)
                    }
                }
            }
        }
    }

    val userScrollPauseConnection = remember(trackId) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) {
                    browseState = reduceFancyBrowseOnUserDragStart(browseState)
                }
                return Offset.Zero
            }
        }
    }

    // Track pointer/drag/fling activity only while paused and visible so the 3s return timer resets on touch.
    LaunchedEffect(trackId, browseState.isFollowing, isVisible) {
        if (browseState.isFollowing || !isVisible) return@LaunchedEffect
        snapshotFlow {
            isFocusUserScrollActive(
                isPointerDown = isPointerDown,
                isDragging = isDragging,
                isScrollInProgress = listState.isScrollInProgress,
                isProgrammaticScroll = isProgrammaticScroll,
            )
        }.collect { active ->
            browseState = if (active) {
                reduceFancyBrowseOnTouchOrFlingActive(browseState)
            } else {
                reduceFancyBrowseOnTouchAndFlingSettled(browseState)
            }
        }
    }

    // Single 3s auto-return timer: exists only while Focus lyrics are shown, paused, and settled.
    LaunchedEffect(
        isVisible,
        browseState.trackId,
        browseState.isFollowing,
        browseState.isTouchOrFlingActive,
        browseState.interactionRevision,
    ) {
        if (!isVisible || !browseState.shouldRunAutoReturnTimer) return@LaunchedEffect
        val expectedRevision = browseState.interactionRevision
        delay(FOCUS_LYRICS_BROWSE_TIMEOUT_MS)
        browseState = reduceFancyBrowseOnTimeout(browseState, expectedRevision = expectedRevision)
    }

    val observedPositionMsState = remember(trackId) {
        mutableLongStateOf(positionMsFlow.value.coerceAtLeast(0L))
    }

    LaunchedEffect(positionMsFlow, lifecycleOwner, isVisible, trackId) {
        if (!isVisible) return@LaunchedEffect
        observedPositionMsState.longValue = positionMsFlow.value.coerceAtLeast(0L)
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            positionMsFlow.collect { positionMs ->
                observedPositionMsState.longValue = positionMs.coerceAtLeast(0L)
            }
        }
    }

    val activeIndex by remember(lines, offsetMs) {
        derivedStateOf {
            resolveActiveLyricLineIndex(lines, observedPositionMsState.longValue, offsetMs)
        }
    }

    var lastComposedTrackId by remember { mutableLongStateOf(-1L) }
    var lastComposedActiveIndex by remember { mutableStateOf<Int?>(null) }
    val isTrackResetForComposition = lastComposedTrackId != trackId
    val itemTransitionMode = decideLyricScrollMode(
        reducedMotion = motion.reducedMotion,
        targetIndex = activeIndex.coerceAtLeast(0),
        currentAnchorIndex = lastComposedActiveIndex,
        isInitialOrTrackReset = isTrackResetForComposition,
        largeJumpThreshold = FANCY_LARGE_LYRIC_JUMP_THRESHOLD_ITEMS,
    )
    SideEffect {
        lastComposedTrackId = trackId
        lastComposedActiveIndex = activeIndex.coerceAtLeast(0)
    }

    val expansionByIndex = remember(trackId) { mutableStateMapOf<Int, Float>() }
    val currentLineLabel = stringResource(R.string.lyrics_current_line)
    val instrumentalGapLabel = stringResource(R.string.lyrics_instrumental_gap)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val viewportHeightPx = with(density) { maxHeight.roundToPx() }
        val cardScale = (maxWidth.value / 300f).coerceIn(0.72f, 1f)
        val activeFontSp = if (isFancy) {
            FANCY_LYRICS_FULLSCREEN_ACTIVE_FONT_SIZE_SP * textSizeScale * cardScale
        } else {
            20f * textSizeScale * cardScale
        }
        val activeLineHeightSp = if (isFancy) {
            FANCY_LYRICS_FULLSCREEN_LINE_HEIGHT_SP * textSizeScale * cardScale
        } else {
            26f * textSizeScale * cardScale
        }
        val lineTextStyle = remember(activeFontSp, activeLineHeightSp) {
            TextStyle(
                fontSize = activeFontSp.sp,
                lineHeight = activeLineHeightSp.sp,
                textAlign = TextAlign.Center,
            )
        }
        val inactiveScale = if (isFancy) FANCY_LYRICS_FULLSCREEN_INACTIVE_SCALE else 1f
        val lineVerticalPadding = if (isFancy) 8.dp else 6.dp
        val centeringMetrics = remember(viewportHeightPx) {
            computeFancyLyricsCenteringMetrics(
                listViewportHeightPx = viewportHeightPx,
                topOverlayPx = 0,
                bottomOverlayPx = 0,
                anchorFraction = FOCUS_LYRICS_ANCHOR_FRACTION,
            )
        }
        val topPaddingDp = with(density) { centeringMetrics.topPaddingPx.toDp() }
        val bottomPaddingDp = with(density) { centeringMetrics.bottomPaddingPx.toDp() }
        val topFadeDp = (maxHeight * 0.18f).coerceAtLeast(16.dp)
        val bottomFadeDp = (maxHeight * 0.22f).coerceAtLeast(20.dp)

        var previousHandledTrackId by remember { mutableLongStateOf(-1L) }
        var previousHandledActiveIndex by remember { mutableStateOf<Int?>(null) }
        var previousHandledFollowing by remember { mutableStateOf(true) }
        var previousHandledCenterY by remember { mutableIntStateOf(-1) }
        var previousHandledVisible by remember { mutableStateOf(false) }

        LaunchedEffect(
            activeIndex,
            browseState.isFollowing,
            trackId,
            lines,
            isVisible,
            motion.reducedMotion,
            centeringMetrics,
            activeLineHeightSp,
        ) {
            val isTrackReset = previousHandledTrackId != trackId
            val becameVisible = isVisible && !previousHandledVisible
            previousHandledVisible = isVisible
            if (isTrackReset) {
                previousHandledTrackId = trackId
                previousHandledActiveIndex = null
                previousHandledFollowing = true
                previousHandledCenterY = -1
            }
            if (!isVisible) return@LaunchedEffect

            if (!browseState.isFollowing) {
                previousHandledFollowing = false
                if (activeIndex >= 0) {
                    previousHandledActiveIndex = activeIndex
                }
                return@LaunchedEffect
            }

            val targetIdx = activeIndex.coerceAtLeast(0)
            if (targetIdx !in lines.indices) return@LaunchedEffect

            val layoutViewportHeight = listState.layoutInfo.viewportSize.height.takeIf { it > 0 }
                ?: snapshotFlow { listState.layoutInfo.viewportSize.height }.first { it > 0 }
            val effectiveMetrics = if (layoutViewportHeight == viewportHeightPx) {
                centeringMetrics
            } else {
                computeFancyLyricsCenteringMetrics(
                    listViewportHeightPx = layoutViewportHeight,
                    topOverlayPx = 0,
                    bottomOverlayPx = 0,
                    anchorFraction = FOCUS_LYRICS_ANCHOR_FRACTION,
                )
            }

            val isReturningFromBrowse = !previousHandledFollowing
            val isLayoutSettleOnly = !isTrackReset &&
                !becameVisible &&
                !isReturningFromBrowse &&
                previousHandledActiveIndex == targetIdx &&
                previousHandledCenterY != effectiveMetrics.targetCenterYInListViewportPx

            val anchor = if (isReturningFromBrowse) {
                resolveCenterVisibleItemIndex(
                    listState,
                    listState.layoutInfo.viewportStartOffset + effectiveMetrics.targetCenterYInListViewportPx,
                ) ?: listState.firstVisibleItemIndex
            } else {
                previousHandledActiveIndex ?: listState.firstVisibleItemIndex
            }

            val scrollMode = if (isLayoutSettleOnly || becameVisible) {
                LyricScrollMode.INSTANT
            } else {
                decideLyricScrollMode(
                    reducedMotion = motion.reducedMotion,
                    targetIndex = targetIdx,
                    currentAnchorIndex = anchor,
                    isInitialOrTrackReset = isTrackReset,
                    largeJumpThreshold = FANCY_LARGE_LYRIC_JUMP_THRESHOLD_ITEMS,
                )
            }
            previousHandledActiveIndex = targetIdx
            previousHandledFollowing = true
            previousHandledCenterY = effectiveMetrics.targetCenterYInListViewportPx

            isProgrammaticScroll = true
            try {
                scrollToFancyLyricLine(
                    listState = listState,
                    targetIndex = targetIdx,
                    targetCenterY = effectiveMetrics.targetCenterYInListViewportPx,
                    scrollMode = scrollMode,
                    durationMs = FANCY_LYRICS_TRANSITION_DURATION_MS,
                    defaultHalfHeightPx = with(density) {
                        ((activeLineHeightSp.sp.toPx() + lineVerticalPadding.toPx() * 2f) * 0.5f).roundToInt()
                    },
                )
            } finally {
                isProgrammaticScroll = false
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .lyricsVerticalEdgeFade(topFadeDp = topFadeDp, bottomFadeDp = bottomFadeDp)
                .nestedScroll(userScrollPauseConnection)
                .pointerInput(trackId) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val anyPressed = event.changes.any { it.pressed }
                            isPointerDown = anyPressed
                            if (anyPressed && !browseState.isFollowing) {
                                browseState = reduceFancyBrowseOnTouchOrFlingActive(browseState)
                            }
                        }
                    }
                },
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = topPaddingDp,
                bottom = bottomPaddingDp,
            ),
        ) {
            itemsIndexed(
                items = lines,
                key = { index, line -> "focus_synced_${trackId}_${index}_${line.timeMs}" },
                contentType = { _, _ -> "focus_synced_lyric_line" },
            ) { index, line ->
                val isActive = index == activeIndex
                val isBrowseMode = !browseState.isFollowing
                val distance = abs(index - activeIndex)
                val baseAlpha = if (isFancy) {
                    resolveFancyLyricAlphaByDistance(
                        index = index,
                        activeIndex = activeIndex,
                        maxRadius = FOCUS_LYRICS_SYNCED_RADIUS,
                        isBrowseMode = isBrowseMode,
                    )
                } else {
                    when {
                        isActive -> LYRICS_ACTIVE_LINE_ALPHA
                        isBrowseMode -> LYRICS_INACTIVE_LINE_ALPHA
                        distance <= FOCUS_LYRICS_SYNCED_RADIUS -> LYRICS_INACTIVE_LINE_ALPHA
                        else -> 0f
                    }
                }
                val isPlaceholder = line.text.isBlank()
                val targetAlpha = if (isPlaceholder && baseAlpha > 0f) {
                    minOf(baseAlpha, FANCY_LYRICS_PLACEHOLDER_MAX_ALPHA)
                } else {
                    baseAlpha
                }
                val targetScale = if (isFancy && isActive) {
                    FANCY_LYRICS_ACTIVE_SCALE
                } else {
                    inactiveScale
                }

                FancySyncedLyricLineItem(
                    trackId = trackId,
                    index = index,
                    line = line,
                    isActive = isActive,
                    targetAlpha = targetAlpha,
                    targetScale = targetScale,
                    inactiveScale = inactiveScale,
                    isInstantTransition = itemTransitionMode == LyricScrollMode.INSTANT,
                    expansionByIndex = expansionByIndex,
                    textStyle = lineTextStyle,
                    verticalPadding = lineVerticalPadding,
                    currentLineLabel = currentLineLabel,
                    seekToLineLabel = "",
                    instrumentalGapLabel = instrumentalGapLabel,
                    onClick = null,
                    minTouchHeight = 0.dp,
                    centerAligned = true,
                )
            }
        }
    }
}

@Composable
private fun FocusCoverPlainLyricsList(
    lines: List<String>,
) {
    val textSizeScale = VayuThemeTokens.lyricsTextSize.multiplier
    val excerptLines = remember(lines) {
        lines.filter { it.isNotBlank() }.take(FOCUS_PLAIN_LYRICS_EXCERPT_LINES)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        val cardScale = (maxWidth.value / 300f).coerceIn(0.75f, 1f)
        val lineStyle = remember(textSizeScale, cardScale) {
            TextStyle(
                fontSize = (16f * textSizeScale * cardScale).sp,
                lineHeight = (22f * textSizeScale * cardScale).sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }
        val fadeDp = (maxHeight * 0.16f).coerceAtLeast(12.dp)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .lyricsVerticalEdgeFade(topFadeDp = fadeDp, bottomFadeDp = fadeDp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        ) {
            excerptLines.forEach { line ->
                VayuColorText(
                    text = line,
                    color = { NowPlayingPrimaryWhite.copy(alpha = 0.90f) },
                    style = lineStyle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun FocusCoverLyricsMessage(
    title: String,
    subtitle: String,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            VayuColorText(
                text = title,
                color = { NowPlayingPrimaryWhite },
                style = TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                textAlign = TextAlign.Center,
            )
            if (subtitle.isNotBlank()) {
                VayuColorText(
                    text = subtitle,
                    color = { NowPlayingSecondaryWhite },
                    style = TextStyle(
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    textAlign = TextAlign.Center,
                )
            }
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
private fun FocusOverlayBottomRow(
    activeOverlay: FocusOverlay,
    onToggleLyricsOverlay: () -> Unit,
    onToggleVisualizerOverlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FocusOverlayPill(
            icon = VayuIcons.Lyrics,
            label = stringResource(R.string.now_playing_action_lyrics),
            contentDescription = stringResource(
                if (activeOverlay == FocusOverlay.LYRICS) {
                    R.string.focus_hide_lyrics
                } else {
                    R.string.focus_show_lyrics_on_cover
                },
            ),
            isSelected = activeOverlay == FocusOverlay.LYRICS,
            onClick = onToggleLyricsOverlay,
        )
        FocusOverlayPill(
            icon = VayuIcons.Visualizer,
            label = stringResource(R.string.visualizer_label),
            contentDescription = stringResource(
                if (activeOverlay == FocusOverlay.VISUALIZER) {
                    R.string.focus_hide_visualizer
                } else {
                    R.string.focus_show_visualizer_on_cover
                },
            ),
            isSelected = activeOverlay == FocusOverlay.VISUALIZER,
            onClick = onToggleVisualizerOverlay,
        )
    }
}

@Composable
private fun FocusOverlayPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    contentDescription: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val shapes = VayuThemeTokens.shapes
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current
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
                fillProvider = {
                    if (isSelected) colors.selectedFill else colors.primaryText.copy(alpha = 0.10f)
                },
            )
            .indication(interactionSource, indication)
            .clickable(
                enabled = true,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
                selected = isSelected
            }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        VayuTintedIcon(
            imageVector = icon,
            contentDescription = null,
            tint = { if (isSelected) colors.accentText else colors.primaryText },
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(spacing.compact))
        VayuColorText(
            text = label,
            style = labelStyle,
            color = { if (isSelected) colors.accentText else colors.primaryText },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FocusClockAndBatteryRow(
    clockDisplay: BedsideClockDisplay,
    batteryState: FocusBatteryState?,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FocusClockLabel(clockDisplay = clockDisplay)
        if (batteryState != null) {
            Spacer(modifier = Modifier.width(10.dp))
            val batteryIcon = when {
                batteryState.isCharging -> VayuIcons.Battery
                batteryState.percent < 15 -> VayuIcons.BatteryEmpty
                batteryState.percent < 40 -> VayuIcons.BatteryLow
                batteryState.percent < 75 -> VayuIcons.BatteryMedium
                else -> VayuIcons.BatteryFull
            }
            val isLowUnplugged = batteryState.percent < 15 && !batteryState.isCharging
            val batteryCd = if (batteryState.isCharging) {
                "Battery ${batteryState.percent} percent, charging"
            } else {
                "Battery ${batteryState.percent} percent"
            }
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = batteryCd
                },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                VayuTintedIcon(
                    imageVector = batteryIcon,
                    contentDescription = null,
                    tint = { if (isLowUnplugged) colors.error else colors.secondaryText },
                    modifier = Modifier.size(16.dp),
                )
                VayuColorText(
                    text = "${batteryState.percent}%",
                    color = { colors.secondaryText },
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                )
            }
        }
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
private val FOCUS_PORTRAIT_CONTROLS_RESERVE_DP = 328.dp
private val FOCUS_PORTRAIT_MIN_COVER_DP = 160.dp
private val FOCUS_TIGHT_HEIGHT_THRESHOLD_DP = 560.dp
private const val FOCUS_LYRICS_SYNCED_RADIUS = 2
internal const val FOCUS_LYRICS_ANCHOR_FRACTION = 0.5f
internal const val FOCUS_LYRICS_BROWSE_TIMEOUT_MS = 3_000L
private const val FOCUS_PLAIN_LYRICS_EXCERPT_LINES = 5
private val FocusCoverShape = RoundedCornerShape(24.dp)
