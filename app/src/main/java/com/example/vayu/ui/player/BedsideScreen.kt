package com.example.vayu.ui.player

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.SystemClock
import android.text.format.DateFormat
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.vayu.R
import com.example.vayu.core.designsystem.DarkVayuColors
import com.example.vayu.core.designsystem.LocalVayuColors
import com.example.vayu.core.designsystem.VayuAlwaysDarkScope
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuColors
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.BedsideBatteryInfo
import com.example.vayu.core.model.BedsideBatteryMath
import com.example.vayu.core.model.BedsideBrightness
import com.example.vayu.core.model.BedsideClockDisplay
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.BedsideDefaults
import com.example.vayu.core.model.BedsideMath
import com.example.vayu.core.model.ProgressBarStyle
import com.example.vayu.core.model.SleepTimerMath
import com.example.vayu.core.model.SleepTimerMode
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.adaptive.VayuAdaptiveLayoutInfo
import com.example.vayu.ui.navigation.rememberPredictiveBackProgress
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import java.util.Calendar
import kotlin.math.ceil

internal object BedsidePalette {
    val Background = Color(0xFF000000)
    val Cream = Color(0xFFF5F1EA)

    const val PRIMARY_TEXT_ALPHA = 0.60f
    // 0.45f yields ~4.03:1 on #000000; 0.50f satisfies >= 4.5:1 while staying muted.
    const val SECONDARY_TEXT_ALPHA = 0.50f
    const val GLYPH_OUTLINE_ALPHA = 0.56f
    const val CORNER_BUTTON_FILL_ALPHA = 0.08f
    const val PROGRESS_TRACK_ALPHA = 0.15f
    const val ACCENT_ALPHA = 0.65f

    val PrimaryText = Cream.copy(alpha = PRIMARY_TEXT_ALPHA)
    val SecondaryText = Cream.copy(alpha = SECONDARY_TEXT_ALPHA)
    val GlyphAndOutline = Cream.copy(alpha = GLYPH_OUTLINE_ALPHA)
    val CornerButtonFill = Cream.copy(alpha = CORNER_BUTTON_FILL_ALPHA)
    val ProgressTrack = Cream.copy(alpha = PROGRESS_TRACK_ALPHA)
    val ProgressFill = DarkVayuColors.accent.copy(alpha = ACCENT_ALPHA)

    fun toVayuColors(): VayuColors = VayuColors(
        background = Background,
        primarySurface = Background,
        secondarySurface = Background,
        primaryText = PrimaryText,
        secondaryText = SecondaryText,
        accent = ProgressFill,
        accentContainer = CornerButtonFill,
        onAccent = Background,
        onAccentContainer = PrimaryText,
        divider = ProgressTrack,
        error = DarkVayuColors.error,
        onError = Background,
        isLight = false,
        glassSurface = CornerButtonFill,
        selectedFill = CornerButtonFill,
        border = GlyphAndOutline,
        rim = GlyphAndOutline,
        rimSubtle = ProgressTrack,
        veil = Background,
        glow = Color.Transparent,
        accentText = PrimaryText,
        rail = ProgressTrack,
        switchOff = ProgressTrack,
        meshTopLeft = Background,
        meshTopRight = Background,
        meshBottomLeft = Background,
        meshBottomRight = Background,
        isDynamicPalette = false,
    )
}

internal const val BEDSIDE_DOUBLE_TAP_WINDOW_MS = 400L

internal enum class BedsideTransportControl {
    PREVIOUS,
    PLAY_PAUSE,
    NEXT,
}

internal enum class BedsideTapDecision {
    WAKE_ONLY,
    PERFORM_ACTION,
}

internal fun decideBedsideControlTap(
    isDim: Boolean,
    lastWakeTapControl: BedsideTransportControl?,
    lastWakeTapTime: Long,
    tappedControl: BedsideTransportControl,
    now: Long,
    accessibilityEnabled: Boolean = false,
): BedsideTapDecision {
    if (accessibilityEnabled) return BedsideTapDecision.PERFORM_ACTION
    if (!isDim) return BedsideTapDecision.PERFORM_ACTION
    val elapsed = now - lastWakeTapTime
    return if (
        lastWakeTapControl == tappedControl &&
        elapsed in 0L..BEDSIDE_DOUBLE_TAP_WINDOW_MS
    ) {
        BedsideTapDecision.PERFORM_ACTION
    } else {
        BedsideTapDecision.WAKE_ONLY
    }
}

@Composable
private fun rememberAccessibilityEnabled(): Boolean {
    val context = LocalContext.current
    val accessibilityManager = remember(context) {
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    }
    var enabled by remember(accessibilityManager) {
        mutableStateOf(accessibilityManager?.isEnabled == true)
    }
    DisposableEffect(accessibilityManager) {
        if (accessibilityManager == null) {
            onDispose {}
        } else {
            enabled = accessibilityManager.isEnabled
            val listener = AccessibilityManager.AccessibilityStateChangeListener { isNowEnabled ->
                enabled = isNowEnabled
            }
            accessibilityManager.addAccessibilityStateChangeListener(listener)
            onDispose {
                accessibilityManager.removeAccessibilityStateChangeListener(listener)
            }
        }
    }
    return enabled
}

internal enum class BedsideLayoutMode {
    PORTRAIT,
    TWO_PANE_LANDSCAPE,
    TWO_PANE_EXPANDED,
}

internal fun selectBedsideLayoutMode(
    adaptiveInfo: VayuAdaptiveLayoutInfo,
): BedsideLayoutMode = when (selectNowPlayingLayoutMode(adaptiveInfo)) {
    NowPlayingLayoutMode.PORTRAIT -> BedsideLayoutMode.PORTRAIT
    NowPlayingLayoutMode.TWO_PANE_LANDSCAPE -> BedsideLayoutMode.TWO_PANE_LANDSCAPE
    NowPlayingLayoutMode.TWO_PANE_EXPANDED -> BedsideLayoutMode.TWO_PANE_EXPANDED
}

@Composable
fun BedsideScreen(
    playbackState: PlaybackUiState,
    sleepTimerState: SleepTimerState,
    bedsideTimerMinutes: Int,
    bedsideBrightness: BedsideBrightness,
    bedsideClockFormat: BedsideClockFormat,
    onExit: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onStartTimedSleepTimer: (Int) -> Unit,
    onStartEndOfTrackSleepTimer: () -> Unit,
    modifier: Modifier = Modifier,
    keepScreenOnEnabled: Boolean = true,
    onCancelSleepTimerOnExit: () -> Unit = {},
    positionMsFlow: StateFlow<Long> = remember { MutableStateFlow(0L) },
) {
    val track = playbackState.currentTrack
    if (track == null) {
        LaunchedEffect(Unit) { onExit() }
        return
    }

    val latestSleepTimerActive by rememberUpdatedState(sleepTimerState.isActive)
    val latestOnCancelSleepTimerOnExit by rememberUpdatedState(onCancelSleepTimerOnExit)
    val latestOnExit by rememberUpdatedState(onExit)
    val onUserExit: () -> Unit = remember {
        {
            if (latestSleepTimerActive) {
                latestOnCancelSleepTimerOnExit()
            }
            latestOnExit()
        }
    }

    val outerMotion = VayuThemeTokens.motion
    val backProgress = rememberPredictiveBackProgress(
        enabled = true,
        reducedMotion = outerMotion.reducedMotion,
        onCommit = onUserExit,
    )

    val context = LocalContext.current
    val adaptive = LocalVayuAdaptiveLayout.current
    val layoutMode = remember(adaptive) { selectBedsideLayoutMode(adaptive) }

    // Reuse Stage 4 sleep timer in service if user configured a Bedside default and no timer is active.
    LaunchedEffect(Unit) {
        if (!sleepTimerState.isActive) {
            when {
                bedsideTimerMinutes == BedsideDefaults.TIMER_END_OF_TRACK -> {
                    onStartEndOfTrackSleepTimer()
                }
                bedsideTimerMinutes > 0 -> {
                    onStartTimedSleepTimer(bedsideTimerMinutes)
                }
            }
        }
    }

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

    BedsideWindowBrightnessEffect(
        brightness = bedsideBrightness,
        isForeground = isForeground,
    )
    KeepScreenOnEffect(
        settingEnabled = keepScreenOnEnabled,
        isPlaying = playbackState.isPlaying,
    )
    ImmersiveStatusBarEffect()

    var clockHour24 by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    var clockMinute by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.MINUTE)) }
    var elapsedSnapshotMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val now = Calendar.getInstance()
        clockHour24 = now.get(Calendar.HOUR_OF_DAY)
        clockMinute = now.get(Calendar.MINUTE)
        elapsedSnapshotMs = SystemClock.elapsedRealtime()
    }

    // Minute-boundary ticker only while Bedside is visible and in foreground.
    LaunchedEffect(isForeground) {
        if (!isForeground) return@LaunchedEffect
        while (isActive) {
            val now = Calendar.getInstance()
            clockHour24 = now.get(Calendar.HOUR_OF_DAY)
            clockMinute = now.get(Calendar.MINUTE)
            elapsedSnapshotMs = SystemClock.elapsedRealtime()
            val delayMs = BedsideMath.msUntilNextMinute(
                second = now.get(Calendar.SECOND),
                millisecond = now.get(Calendar.MILLISECOND),
            )
            delay(delayMs)
        }
    }

    LaunchedEffect(sleepTimerState.isActive, sleepTimerState.endElapsedMs, sleepTimerState.mode) {
        elapsedSnapshotMs = SystemClock.elapsedRealtime()
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var controlInteractionTick by remember { mutableIntStateOf(0) }
    var lastWakeTapControl by remember { mutableStateOf<BedsideTransportControl?>(null) }
    var lastWakeTapTime by remember { mutableLongStateOf(0L) }
    LaunchedEffect(controlsVisible, controlInteractionTick) {
        if (controlsVisible) {
            delay(CONTROLS_AUTO_HIDE_MS)
            controlsVisible = false
            lastWakeTapControl = null
            lastWakeTapTime = 0L
        }
    }

    val systemIs24Hour = DateFormat.is24HourFormat(context)
    val clockDisplay = remember(clockHour24, clockMinute, bedsideClockFormat, systemIs24Hour) {
        BedsideMath.formatClock(
            hour24 = clockHour24,
            minute = clockMinute,
            format = bedsideClockFormat,
            systemIs24Hour = systemIs24Hour,
        )
    }

    val passiveTimerLabel = bedsideTimerLabel(sleepTimerState, elapsedSnapshotMs)
    val batteryInfo = rememberBedsideBatteryInfo(context)
    val playButtonScale = rememberPlayButtonBounceScale(playbackState.isPlaying)
    val accessibilityEnabled = rememberAccessibilityEnabled()
    val wakeControls: () -> Unit = remember {
        {
            controlsVisible = true
            controlInteractionTick++
        }
    }
    val handleControlTap: (BedsideTransportControl, () -> Unit) -> Unit = { control, action ->
        val now = SystemClock.elapsedRealtime()
        val decision = decideBedsideControlTap(
            isDim = !controlsVisible,
            lastWakeTapControl = lastWakeTapControl,
            lastWakeTapTime = lastWakeTapTime,
            tappedControl = control,
            now = now,
            accessibilityEnabled = accessibilityEnabled,
        )
        when (decision) {
            BedsideTapDecision.WAKE_ONLY -> {
                lastWakeTapControl = control
                lastWakeTapTime = now
                wakeControls()
            }
            BedsideTapDecision.PERFORM_ACTION -> {
                lastWakeTapControl = null
                lastWakeTapTime = 0L
                wakeControls()
                action()
            }
        }
    }
    val rootInteraction = remember { MutableInteractionSource() }
    val bedsideColors = remember { BedsidePalette.toVayuColors() }
    val density = LocalDensity.current
    val latestControlsVisible by rememberUpdatedState(controlsVisible)
    val latestWakeControls by rememberUpdatedState(wakeControls)

    VayuAlwaysDarkScope(
        darkCoverPalette = null,
        dynamicArtworkEnabled = false,
    ) {
        CompositionLocalProvider(LocalVayuColors provides bedsideColors) {
            val typography = VayuThemeTokens.typography
            val spacing = VayuThemeTokens.spacing
            val motion = VayuThemeTokens.motion

            val exitCd = stringResource(R.string.bedside_exit)
            val sleepTimerCd = stringResource(R.string.bedside_sleep_timer)

            Box(
                modifier = modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = backProgress.value
                        if (p > 0f && !outerMotion.reducedMotion) {
                            val s = 1f - 0.04f * p
                            scaleX = s
                            scaleY = s
                            alpha = 1f - 0.35f * p
                        }
                    }
                    .background(BedsidePalette.Background)
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                if (!latestControlsVisible) {
                                    val anyUp = event.changes.any { !it.pressed && it.previousPressed }
                                    event.changes.forEach { it.consume() }
                                    if (anyUp) {
                                        latestWakeControls()
                                    }
                                }
                            }
                        }
                    }
                    .clickable(
                        interactionSource = rootInteraction,
                        indication = null,
                    ) {
                        if (!controlsVisible) {
                            wakeControls()
                        } else {
                            controlsVisible = false
                            lastWakeTapControl = null
                            lastWakeTapTime = 0L
                        }
                    },
            ) {
                // Reserve the max burn-in shift inside system/cutout insets so translation never clips or enters bars.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .stableImmersiveBarsPadding()
                        .padding(BedsideMath.MAX_BURN_IN_OFFSET_DP.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val (offsetXdp, offsetYdp) = BedsideMath.burnInOffsetForTime(
                                    hour24 = clockHour24,
                                    minute = clockMinute,
                                )
                                with(density) {
                                    translationX = offsetXdp.dp.toPx()
                                    translationY = offsetYdp.dp.toPx()
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = spacing.minTouchTarget + BEDSIDE_CORNER_INNER_PADDING_DP * 2)
                                .padding(
                                    horizontal = BEDSIDE_CORNER_INNER_PADDING_DP,
                                    vertical = BEDSIDE_CORNER_INNER_PADDING_DP,
                                ),
                        ) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = controlsVisible,
                                enter = fadeIn(motion.shortTween(200)),
                                exit = fadeOut(motion.shortTween(280)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    PlayerTopBarCircleButton(
                                        icon = VayuIcons.Close,
                                        contentDescription = exitCd,
                                        tintProvider = { BedsidePalette.GlyphAndOutline },
                                        backgroundColorProvider = { BedsidePalette.CornerButtonFill },
                                        enabled = controlsVisible,
                                        onClick = onUserExit,
                                    )

                                    PlayerTopBarCircleButton(
                                        icon = VayuIcons.Moon,
                                        contentDescription = sleepTimerCd,
                                        tintProvider = { BedsidePalette.GlyphAndOutline },
                                        backgroundColorProvider = { BedsidePalette.CornerButtonFill },
                                        enabled = controlsVisible,
                                        onClick = {
                                            controlInteractionTick++
                                            onOpenSleepTimer()
                                        },
                                    )
                                }
                            }
                        }

                        if (layoutMode == BedsideLayoutMode.PORTRAIT) {
                            BoxWithConstraints(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                val viewportHeight = maxHeight
                                val isTightVertical = viewportHeight < BEDSIDE_TIGHT_HEIGHT_DP

                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState()),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .widthIn(max = BEDSIDE_PORTRAIT_MAX_CONTENT_WIDTH_DP)
                                            .fillMaxWidth()
                                            .heightIn(min = viewportHeight)
                                            .padding(horizontal = BEDSIDE_HORIZONTAL_PADDING_DP),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        BedsideClockBlock(
                                            clockDisplay = clockDisplay,
                                            batteryInfo = batteryInfo,
                                            passiveTimerLabel = passiveTimerLabel,
                                        )

                                        Spacer(
                                            modifier = Modifier.height(
                                                if (isTightVertical) 20.dp else 28.dp,
                                            ),
                                        )

                                        BedsideTrackAndControls(
                                            trackId = track.mediaStoreId,
                                            trackTitle = track.title,
                                            trackArtist = track.artist,
                                            positionMsFlow = positionMsFlow,
                                            durationMs = playbackState.durationMs,
                                            isPlaying = playbackState.isPlaying,
                                            isForeground = isForeground,
                                            isAwake = controlsVisible,
                                            accessibilityEnabled = accessibilityEnabled,
                                            playButtonScale = playButtonScale,
                                            onControlTap = { control ->
                                                when (control) {
                                                    BedsideTransportControl.PREVIOUS ->
                                                        handleControlTap(control, onSkipPrevious)
                                                    BedsideTransportControl.PLAY_PAUSE ->
                                                        handleControlTap(control, onTogglePlayPause)
                                                    BedsideTransportControl.NEXT ->
                                                        handleControlTap(control, onSkipNext)
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        } else {
                            val isExpanded = layoutMode == BedsideLayoutMode.TWO_PANE_EXPANDED
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(
                                        max = if (isExpanded) BEDSIDE_TWO_PANE_MAX_WIDTH_DP else Dp.Infinity,
                                    )
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = if (isExpanded) spacing.largeSection else spacing.component,
                                    ),
                                horizontalArrangement = Arrangement.spacedBy(
                                    if (isExpanded) 48.dp else spacing.section,
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BoxWithConstraints(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val paneHeight = maxHeight
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState()),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = paneHeight)
                                                .padding(horizontal = spacing.compact),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            BedsideClockBlock(
                                                clockDisplay = clockDisplay,
                                                batteryInfo = batteryInfo,
                                                passiveTimerLabel = passiveTimerLabel,
                                            )
                                        }
                                    }
                                }

                                BoxWithConstraints(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val paneHeight = maxHeight
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState()),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .widthIn(max = BEDSIDE_CONTROLS_PANE_MAX_WIDTH_DP)
                                                .fillMaxWidth()
                                                .heightIn(min = paneHeight)
                                                .padding(horizontal = spacing.compact),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            BedsideTrackAndControls(
                                                trackId = track.mediaStoreId,
                                                trackTitle = track.title,
                                                trackArtist = track.artist,
                                                positionMsFlow = positionMsFlow,
                                                durationMs = playbackState.durationMs,
                                                isPlaying = playbackState.isPlaying,
                                                isForeground = isForeground,
                                                isAwake = controlsVisible,
                                                accessibilityEnabled = accessibilityEnabled,
                                                playButtonScale = playButtonScale,
                                                onControlTap = { control ->
                                                    when (control) {
                                                        BedsideTransportControl.PREVIOUS ->
                                                            handleControlTap(control, onSkipPrevious)
                                                        BedsideTransportControl.PLAY_PAUSE ->
                                                            handleControlTap(control, onTogglePlayPause)
                                                        BedsideTransportControl.NEXT ->
                                                            handleControlTap(control, onSkipNext)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .heightIn(min = 28.dp)
                                .padding(bottom = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = controlsVisible,
                                enter = fadeIn(motion.shortTween(200)),
                                exit = fadeOut(motion.shortTween(280)),
                            ) {
                                VayuColorText(
                                    text = "Tap anywhere to show or hide controls",
                                    style = typography.supportingLabel,
                                    color = { BedsidePalette.SecondaryText },
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberBedsideBatteryInfo(context: Context): BedsideBatteryInfo? {
    var batteryInfo by remember(context) {
        mutableStateOf(
            readBatteryInfoFromIntent(
                context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)),
            ),
        )
    }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                    batteryInfo = readBatteryInfoFromIntent(intent)
                }
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = context.registerReceiver(receiver, filter)
        if (sticky != null) {
            batteryInfo = readBatteryInfoFromIntent(sticky)
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    return batteryInfo
}

private fun readBatteryInfoFromIntent(intent: Intent?): BedsideBatteryInfo? {
    if (intent == null) return null
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
    return BedsideBatteryMath.fromRaw(
        level = level,
        scale = scale,
        status = status,
        plugged = plugged,
    )
}

@Composable
private fun BedsideClockBlock(
    clockDisplay: BedsideClockDisplay,
    batteryInfo: BedsideBatteryInfo?,
    passiveTimerLabel: String?,
) {
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    val baseClockStyle = remember {
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Normal,
            fontSize = 56.sp,
            lineHeight = 62.sp,
            letterSpacing = (-1.0).sp,
            fontFeatureSettings = "tnum",
        )
    }
    val baseAmPmStyle = remember {
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp,
            lineHeight = 22.sp,
        )
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        val maxWidthPx = constraints.maxWidth
        val gapPx = with(density) { 6.dp.roundToPx() }
        val safetyPx = with(density) { 4.dp.roundToPx() }

        val fitScale = remember(
            clockDisplay.timeText,
            clockDisplay.amPmLabel,
            maxWidthPx,
            density.fontScale,
        ) {
            if (maxWidthPx <= 0) {
                1f
            } else {
                val timeWidth = textMeasurer.measure(
                    text = clockDisplay.timeText,
                    style = baseClockStyle,
                    maxLines = 1,
                    softWrap = false,
                ).size.width
                val amPmWidth = clockDisplay.amPmLabel?.let { label ->
                    textMeasurer.measure(
                        text = label,
                        style = baseAmPmStyle,
                        maxLines = 1,
                        softWrap = false,
                    ).size.width + gapPx
                } ?: 0
                val totalWidth = timeWidth + amPmWidth
                val available = (maxWidthPx - safetyPx).coerceAtLeast(1)
                if (totalWidth <= available) {
                    1f
                } else {
                    (available.toFloat() / totalWidth.toFloat()).coerceIn(0.35f, 1f)
                }
            }
        }

        val clockStyle = remember(fitScale) {
            if (fitScale >= 0.999f) {
                baseClockStyle
            } else {
                baseClockStyle.copy(
                    fontSize = baseClockStyle.fontSize * fitScale,
                    lineHeight = baseClockStyle.lineHeight * fitScale,
                    letterSpacing = baseClockStyle.letterSpacing * fitScale,
                )
            }
        }
        val amPmStyle = remember(fitScale) {
            if (fitScale >= 0.999f) {
                baseAmPmStyle
            } else {
                baseAmPmStyle.copy(
                    fontSize = baseAmPmStyle.fontSize * fitScale,
                    lineHeight = baseAmPmStyle.lineHeight * fitScale,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center,
        ) {
            VayuColorText(
                text = clockDisplay.timeText,
                style = clockStyle,
                color = { BedsidePalette.PrimaryText },
                maxLines = 1,
                softWrap = false,
            )
            clockDisplay.amPmLabel?.let { amPm ->
                Spacer(modifier = Modifier.width(6.dp))
                VayuColorText(
                    text = amPm,
                    style = amPmStyle,
                    color = { BedsidePalette.SecondaryText },
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(bottom = (8f * fitScale).dp),
                )
            }
        }
    }

    if (batteryInfo != null) {
        Spacer(modifier = Modifier.height(spacing.iconGap))
        val batteryCd = BedsideBatteryMath.contentDescription(batteryInfo)
        Row(
            modifier = Modifier.semantics(mergeDescendants = true) {
                contentDescription = batteryCd
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (batteryInfo.isCharging) {
                VayuTintedIcon(
                    imageVector = VayuIcons.Bolt,
                    contentDescription = null,
                    tint = { BedsidePalette.SecondaryText },
                    modifier = Modifier.size(12.dp),
                )
                Spacer(modifier = Modifier.width(2.dp))
            }
            VayuColorText(
                text = "${batteryInfo.percent}%",
                style = typography.supportingLabel.copy(
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = { BedsidePalette.SecondaryText },
                maxLines = 1,
                softWrap = false,
            )
        }
    }

    if (passiveTimerLabel != null) {
        Spacer(modifier = Modifier.height(spacing.compact))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            VayuTintedIcon(
                imageVector = VayuIcons.Moon,
                contentDescription = null,
                tint = { BedsidePalette.SecondaryText },
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            VayuColorText(
                text = passiveTimerLabel,
                style = typography.supportingLabel,
                color = { BedsidePalette.SecondaryText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BedsideTrackAndControls(
    trackId: Long,
    trackTitle: String,
    trackArtist: String,
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    isPlaying: Boolean,
    isForeground: Boolean,
    isAwake: Boolean,
    accessibilityEnabled: Boolean,
    playButtonScale: Float,
    onControlTap: (BedsideTransportControl) -> Unit,
) {
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion
    val controlsDimAlpha by animateFloatAsState(
        targetValue = if (isAwake) 1f else BEDSIDE_CONTROLS_DIM_ALPHA,
        animationSpec = if (motion.reducedMotion) snap() else motion.shortTween(220),
        label = "bedsideControlsDimAlpha",
    )

    val titleStyle = remember {
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val artistStyle = remember {
        TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VayuColorText(
            text = trackTitle,
            style = titleStyle,
            color = { BedsidePalette.PrimaryText },
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(spacing.iconGap))
        VayuColorText(
            text = trackArtist,
            style = artistStyle,
            color = { BedsidePalette.SecondaryText },
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(spacing.component))

        BedsideProgressLine(
            trackId = trackId,
            positionMsFlow = positionMsFlow,
            durationMs = durationMs,
            isPlaying = isPlaying,
            isVisible = isForeground,
            modifier = Modifier
                .widthIn(max = BEDSIDE_PROGRESS_MAX_WIDTH_DP)
                .fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(spacing.section))

        val prevCd = stringResource(R.string.now_playing_previous)
        val nextCd = stringResource(R.string.now_playing_next)
        val playPauseCd = stringResource(
            if (isPlaying) R.string.now_playing_pause else R.string.now_playing_play,
        )
        val doubleTapSuffix = stringResource(R.string.bedside_double_tap_to_activate)
        val needsDoubleTapHint = !isAwake && !accessibilityEnabled

        Row(
            modifier = Modifier.graphicsLayer { alpha = controlsDimAlpha },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
        ) {
            BedsideTransportIconButton(
                icon = VayuIcons.Previous,
                contentDescription = if (needsDoubleTapHint) "$prevCd, $doubleTapSuffix" else prevCd,
                onClick = { onControlTap(BedsideTransportControl.PREVIOUS) },
            )

            BedsidePlayPauseButton(
                isPlaying = isPlaying,
                playButtonScale = playButtonScale,
                contentDescription = if (needsDoubleTapHint) "$playPauseCd, $doubleTapSuffix" else playPauseCd,
                onClick = { onControlTap(BedsideTransportControl.PLAY_PAUSE) },
            )

            BedsideTransportIconButton(
                icon = VayuIcons.Next,
                contentDescription = if (needsDoubleTapHint) "$nextCd, $doubleTapSuffix" else nextCd,
                onClick = { onControlTap(BedsideTransportControl.NEXT) },
            )
        }
    }
}

@Composable
private fun BedsideTransportIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = VayuThemeTokens.spacing
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(spacing.minTouchTarget)
            .pressScale(interactionSource, enabled = true)
            .clip(CircleShape)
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
        VayuTintedIcon(
            imageVector = icon,
            contentDescription = null,
            tint = { BedsidePalette.GlyphAndOutline },
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun BedsidePlayPauseButton(
    isPlaying: Boolean,
    playButtonScale: Float,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = VayuThemeTokens.motion
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(64.dp)
            .scale(playButtonScale)
            .pressScale(interactionSource, enabled = true)
            .clip(CircleShape)
            .drawBehind {
                val strokePx = 1.5.dp.toPx()
                val radius = (minOf(size.width, size.height) - strokePx) * 0.5f
                if (radius > 0f) {
                    drawCircle(
                        color = BedsidePalette.GlyphAndOutline,
                        radius = radius,
                        style = Stroke(width = strokePx),
                    )
                }
            }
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
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = {
                if (motion.reducedMotion) {
                    fadeIn(motion.shortFade()) togetherWith fadeOut(motion.shortFade())
                } else {
                    (fadeIn(motion.shortFade()) + scaleIn(
                        initialScale = 0.85f,
                        animationSpec = motion.quickPressSpring(),
                    )) togetherWith (fadeOut(motion.shortFade()) + scaleOut(
                        targetScale = 0.85f,
                        animationSpec = motion.shortFade(),
                    ))
                }
            },
            label = "bedsidePlayPauseIcon",
        ) { playing ->
            VayuTintedIcon(
                imageVector = if (playing) VayuIcons.Pause else VayuIcons.Play,
                contentDescription = null,
                tint = { BedsidePalette.GlyphAndOutline },
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

@Composable
private fun BedsideProgressLine(
    trackId: Long,
    positionMsFlow: StateFlow<Long>,
    durationMs: Long,
    isPlaying: Boolean,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val safeDurationMs = durationMs.coerceAtLeast(0L)
    val currentDurationMs by rememberUpdatedState(safeDurationMs)

    val displayedPositionMsState = remember(trackId) {
        mutableLongStateOf(positionMsFlow.value.coerceAtLeast(0L))
    }

    LaunchedEffect(trackId, isPlaying, isVisible, safeDurationMs) {
        displayedPositionMsState.longValue = positionMsFlow.value.coerceAtLeast(0L)
    }

    LaunchedEffect(positionMsFlow, lifecycleOwner, trackId, isVisible, isPlaying) {
        if (!isVisible || !isPlaying) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            positionMsFlow.collect { positionMs ->
                displayedPositionMsState.longValue = positionMs.coerceAtLeast(0L)
            }
        }
    }

    val motion = VayuThemeTokens.motion
    val progressBarStyle = VayuThemeTokens.progressBarStyle
    val isWavy = progressBarStyle == ProgressBarStyle.WAVY
    val wavePhaseState = rememberWavyPhaseState(
        isAnimating = isWavy && isPlaying && isVisible && !motion.reducedMotion,
    )
    val wavyPath = remember { Path() }

    Canvas(
        modifier = modifier
            .height(if (isWavy) BEDSIDE_WAVY_PROGRESS_HEIGHT_DP else BEDSIDE_PROGRESS_HEIGHT_DP)
            .semantics {
                val dur = currentDurationMs
                val pos = displayedPositionMsState.longValue
                val frac = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
                stateDescription = formatSeekStateDescription(pos, dur)
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = frac,
                    range = 0f..1f,
                )
            },
    ) {
        val dur = currentDurationMs
        val pos = displayedPositionMsState.longValue
        val fraction = if (dur > 0L) (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
        if (isWavy) {
            drawWavyProgressBar(
                fraction = fraction,
                trackColor = BedsidePalette.ProgressTrack,
                activeColor = BedsidePalette.ProgressFill,
                railHeightPx = BEDSIDE_PROGRESS_HEIGHT_DP.toPx(),
                amplitudePx = 2.8.dp.toPx(),
                wavelengthPx = 24.dp.toPx(),
                phaseRad = wavePhaseState.value,
                wavyPath = wavyPath,
            )
        } else {
            val barHeightPx = size.height.coerceAtLeast(0f)
            val width = size.width.coerceAtLeast(0f)
            val cornerRadius = CornerRadius(barHeightPx * 0.5f, barHeightPx * 0.5f)

            drawRoundRect(
                color = BedsidePalette.ProgressTrack,
                size = Size(width, barHeightPx),
                cornerRadius = cornerRadius,
            )

            val fillWidth = (width * fraction).coerceIn(0f, width)
            if (fillWidth > 0f) {
                drawRoundRect(
                    color = BedsidePalette.ProgressFill,
                    size = Size(fillWidth, barHeightPx),
                    cornerRadius = cornerRadius,
                )
            }
        }
    }
}

private fun bedsideTimerLabel(
    sleepTimerState: SleepTimerState,
    nowElapsedMs: Long,
): String? {
    if (!sleepTimerState.isActive) return null
    return when (sleepTimerState.mode) {
        SleepTimerMode.END_OF_TRACK -> "Sleep · Stop after this track"
        SleepTimerMode.TIMED -> {
            val remainingMs = SleepTimerMath.remainingMs(sleepTimerState, nowElapsedMs)
            val remainingMins = ceil(remainingMs / 60_000.0).toInt().coerceAtLeast(1)
            "Sleep · $remainingMins min"
        }
    }
}

@Composable
private fun BedsideWindowBrightnessEffect(
    brightness: BedsideBrightness,
    isForeground: Boolean,
) {
    val view = LocalView.current
    val window = remember(view) { view.context.findActivityWindow() }
    val originalBrightness = remember(window) {
        window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }

    DisposableEffect(window, brightness, isForeground) {
        if (window != null) {
            val attrs = window.attributes
            if (isForeground) {
                attrs.screenBrightness = brightness.windowBrightness
                window.attributes = attrs
            } else {
                attrs.screenBrightness = originalBrightness
                window.attributes = attrs
            }
        }
        onDispose {
            if (window != null) {
                val attrs = window.attributes
                attrs.screenBrightness = originalBrightness
                window.attributes = attrs
            }
        }
    }
}

private const val CONTROLS_AUTO_HIDE_MS = 4_000L
private const val BEDSIDE_CONTROLS_DIM_ALPHA = 0.55f
private val BEDSIDE_CORNER_INNER_PADDING_DP = 6.dp
private val BEDSIDE_HORIZONTAL_PADDING_DP = 20.dp
private val BEDSIDE_PORTRAIT_MAX_CONTENT_WIDTH_DP = 480.dp
private val BEDSIDE_CONTROLS_PANE_MAX_WIDTH_DP = 420.dp
private val BEDSIDE_TWO_PANE_MAX_WIDTH_DP = 960.dp
private val BEDSIDE_PROGRESS_HEIGHT_DP = 3.dp
private val BEDSIDE_WAVY_PROGRESS_HEIGHT_DP = 10.dp
private val BEDSIDE_PROGRESS_MAX_WIDTH_DP = 320.dp
private val BEDSIDE_TIGHT_HEIGHT_DP = 520.dp
