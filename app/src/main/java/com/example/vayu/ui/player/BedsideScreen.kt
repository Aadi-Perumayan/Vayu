package com.example.vayu.ui.player

import android.os.SystemClock
import android.text.format.DateFormat
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.BedsideBrightness
import com.example.vayu.core.model.BedsideClockDisplay
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.BedsideDefaults
import com.example.vayu.core.model.BedsideMath
import com.example.vayu.core.model.SleepTimerMath
import com.example.vayu.core.model.SleepTimerMode
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.components.PlayPauseMorphIcon
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Calendar
import kotlin.math.ceil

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
) {
    BackHandler(onBack = onExit)

    val track = playbackState.currentTrack
    if (track == null) {
        LaunchedEffect(Unit) { onExit() }
        return
    }

    val context = LocalContext.current
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val motion = VayuThemeTokens.motion
    val typography = VayuThemeTokens.typography
    val adaptive = LocalVayuAdaptiveLayout.current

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

    BedsideWindowBrightnessAndKeepAwakeEffect(
        brightness = bedsideBrightness,
        isForeground = isForeground,
    )

    var clockHour24 by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    var clockMinute by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.MINUTE)) }
    var burnInStep by remember { mutableIntStateOf(0) }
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
            burnInStep = (burnInStep + 1) % BedsideMath.BURN_IN_PATTERN_SIZE
        }
    }

    LaunchedEffect(sleepTimerState.isActive, sleepTimerState.endElapsedMs, sleepTimerState.mode) {
        elapsedSnapshotMs = SystemClock.elapsedRealtime()
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var controlInteractionTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(controlsVisible, controlInteractionTick) {
        if (controlsVisible) {
            delay(CONTROLS_AUTO_HIDE_MS)
            controlsVisible = false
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

    val (offsetXdp, offsetYdp) = remember(burnInStep) { BedsideMath.burnInOffsetDp(burnInStep) }
    val rootInteraction = remember { MutableInteractionSource() }

    val clockColor = Color(0xFFB5ACA3)
    val primaryMuted = Color(0xFF968E86)
    val secondaryMuted = Color(0xFF6B645D)
    val controlSurface = Color(0xFF1A1816)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = rootInteraction,
                indication = null,
            ) {
                controlsVisible = !controlsVisible
                controlInteractionTick++
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = spacing.screenHorizontal)
                .offset {
                    IntOffset(
                        x = offsetXdp.dp.roundToPx(),
                        y = offsetYdp.dp.roundToPx(),
                    )
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top revealable bar (Exit + Timer chip)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = spacing.minTouchTarget)
                    .padding(top = spacing.compact),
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
                        Surface(
                            onClick = onExit,
                            shape = shapes.pill,
                            color = controlSurface,
                            contentColor = clockColor,
                            modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = spacing.component, vertical = spacing.compact),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Exit Bedside mode",
                                    tint = clockColor,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Exit",
                                    style = typography.supportingLabel,
                                    color = clockColor,
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                controlInteractionTick++
                                onOpenSleepTimer()
                            },
                            shape = shapes.pill,
                            color = controlSurface,
                            contentColor = primaryMuted,
                            modifier = Modifier
                                .heightIn(min = spacing.minTouchTarget)
                                .semantics {
                                    role = Role.Button
                                    contentDescription = "Sleep timer settings"
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = spacing.component, vertical = spacing.compact),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = null,
                                    tint = primaryMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = bedsideTimerLabel(sleepTimerState, elapsedSnapshotMs) ?: "Timer",
                                    style = typography.supportingLabel,
                                    color = primaryMuted,
                                )
                            }
                        }
                    }
                }
            }

            val passiveTimerLabel = bedsideTimerLabel(sleepTimerState, elapsedSnapshotMs)

            if (adaptive.isLandscapeCompactHeight) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.largeSection),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        BedsideClockBlock(
                            clockDisplay = clockDisplay,
                            passiveTimerLabel = passiveTimerLabel,
                            clockColor = clockColor,
                            secondaryMuted = secondaryMuted,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        BedsideTrackAndControls(
                            trackTitle = track.title,
                            trackArtist = track.artist,
                            isPlaying = playbackState.isPlaying,
                            controlsVisible = controlsVisible,
                            primaryMuted = primaryMuted,
                            secondaryMuted = secondaryMuted,
                            clockColor = clockColor,
                            controlSurface = controlSurface,
                            onSkipPrevious = {
                                controlInteractionTick++
                                onSkipPrevious()
                            },
                            onTogglePlayPause = {
                                controlInteractionTick++
                                onTogglePlayPause()
                            },
                            onSkipNext = {
                                controlInteractionTick++
                                onSkipNext()
                            },
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))

                BedsideClockBlock(
                    clockDisplay = clockDisplay,
                    passiveTimerLabel = passiveTimerLabel,
                    clockColor = clockColor,
                    secondaryMuted = secondaryMuted,
                )

                Spacer(modifier = Modifier.height(spacing.largeSection))

                BedsideTrackAndControls(
                    trackTitle = track.title,
                    trackArtist = track.artist,
                    isPlaying = playbackState.isPlaying,
                    controlsVisible = controlsVisible,
                    primaryMuted = primaryMuted,
                    secondaryMuted = secondaryMuted,
                    clockColor = clockColor,
                    controlSurface = controlSurface,
                    onSkipPrevious = {
                        controlInteractionTick++
                        onSkipPrevious()
                    },
                    onTogglePlayPause = {
                        controlInteractionTick++
                        onTogglePlayPause()
                    },
                    onSkipNext = {
                        controlInteractionTick++
                        onSkipNext()
                    },
                )

                Spacer(modifier = Modifier.weight(1f))
            }

            Box(
                modifier = Modifier
                    .heightIn(min = 32.dp)
                    .padding(bottom = spacing.component),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(motion.shortTween(200)),
                    exit = fadeOut(motion.shortTween(280)),
                ) {
                    Text(
                        text = "Tap anywhere to show or hide controls",
                        style = typography.supportingLabel,
                        color = secondaryMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun BedsideClockBlock(
    clockDisplay: BedsideClockDisplay,
    passiveTimerLabel: String?,
    clockColor: Color,
    secondaryMuted: Color,
) {
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = clockDisplay.timeText,
            style = TextStyle(
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Light,
                fontSize = 72.sp,
                lineHeight = 76.sp,
                letterSpacing = (-1.5).sp,
                fontFeatureSettings = "tnum",
            ),
            color = clockColor,
            maxLines = 1,
        )
        clockDisplay.amPmLabel?.let { amPm ->
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = amPm,
                style = typography.sectionHeading,
                color = secondaryMuted,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
    }

    if (passiveTimerLabel != null) {
        Spacer(modifier = Modifier.height(spacing.compact))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Bedtime,
                contentDescription = null,
                tint = secondaryMuted,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = passiveTimerLabel,
                style = typography.supportingLabel,
                color = secondaryMuted,
            )
        }
    }
}

@Composable
private fun BedsideTrackAndControls(
    trackTitle: String,
    trackArtist: String,
    isPlaying: Boolean,
    controlsVisible: Boolean,
    primaryMuted: Color,
    secondaryMuted: Color,
    clockColor: Color,
    controlSurface: Color,
    onSkipPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
) {
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val motion = VayuThemeTokens.motion

    Text(
        text = trackTitle,
        style = typography.trackTitle,
        color = primaryMuted,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(0.85f),
    )
    Spacer(modifier = Modifier.height(spacing.iconGap))
    Text(
        text = trackArtist,
        style = typography.artistMetadata,
        color = secondaryMuted,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(0.85f),
    )

    Spacer(modifier = Modifier.height(spacing.section))

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.section),
    ) {
        androidx.compose.animation.AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(motion.shortTween(180)),
            exit = fadeOut(motion.shortTween(240)),
        ) {
            IconButton(
                onClick = onSkipPrevious,
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous track",
                    tint = primaryMuted,
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        Surface(
            onClick = onTogglePlayPause,
            shape = shapes.playButton,
            color = controlSurface,
            contentColor = clockColor,
            modifier = Modifier.size(64.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                PlayPauseMorphIcon(
                    isPlaying = isPlaying,
                    tint = clockColor,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(motion.shortTween(180)),
            exit = fadeOut(motion.shortTween(240)),
        ) {
            IconButton(
                onClick = onSkipNext,
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next track",
                    tint = primaryMuted,
                    modifier = Modifier.size(28.dp),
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
        SleepTimerMode.END_OF_TRACK -> "Sleep · End of track"
        SleepTimerMode.TIMED -> {
            val remainingMs = SleepTimerMath.remainingMs(sleepTimerState, nowElapsedMs)
            val remainingMins = ceil(remainingMs / 60_000.0).toInt().coerceAtLeast(1)
            "Sleep · $remainingMins min"
        }
    }
}

@Composable
private fun BedsideWindowBrightnessAndKeepAwakeEffect(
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
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                attrs.screenBrightness = originalBrightness
                window.attributes = attrs
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
        onDispose {
            if (window != null) {
                val attrs = window.attributes
                attrs.screenBrightness = originalBrightness
                window.attributes = attrs
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }
}

private const val CONTROLS_AUTO_HIDE_MS = 4_000L
