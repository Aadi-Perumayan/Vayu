package com.example.vayu.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.vayu.R
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.resolveChipUnselectedFill
import com.example.vayu.core.designsystem.resolveFlatSurfaceFill
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.SleepTimerMath
import com.example.vayu.core.model.SleepTimerMode
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.ui.player.formatTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SleepTimerSheet(
    timerState: SleepTimerState,
    defaultMinutes: Int,
    defaultEndOfTrack: Boolean,
    fadeEnabled: Boolean,
    fadeDurationSec: Int,
    onStartTimed: (Int) -> Unit,
    onStartEndOfTrack: () -> Unit,
    onExtend: (Int) -> Unit,
    onCancel: () -> Unit,
    onToggleFade: (Boolean) -> Unit,
    onChangeFadeDurationSec: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val surfaceStyle = LocalSurfaceStyle.current
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val motion = VayuThemeTokens.motion
    val lifecycleOwner = LocalLifecycleOwner.current

    var nowElapsedMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(lifecycleOwner, timerState.isActive, timerState.mode, timerState.endElapsedMs) {
        if (timerState.isActive && timerState.mode == SleepTimerMode.TIMED) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    nowElapsedMs = SystemClock.elapsedRealtime()
                    delay(500L)
                }
            }
        }
    }

    var showCustomDialog by remember { mutableStateOf(false) }

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = "Sleep timer",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.compact),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = VayuIcons.Moon,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(spacing.compact))
                Text(
                    text = "Sleep timer",
                    style = typography.sectionHeading,
                    color = colors.primaryText,
                )
            }

            Spacer(modifier = Modifier.height(spacing.component))

            if (timerState.isActive) {
                Surface(
                    shape = shapes.card,
                    color = if (surfaceStyle == SurfaceStyle.FLAT) {
                        resolveFlatSurfaceFill(
                            colors = colors,
                            isFloatingOrControl = true,
                            immersiveDark = false,
                        )
                    } else if (colors.isLight) {
                        colors.primaryText.copy(alpha = 0.05f)
                    } else {
                        Color.White.copy(alpha = 0.08f)
                    },
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.component),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (timerState.mode == SleepTimerMode.TIMED) {
                            val remaining = SleepTimerMath.remainingMs(timerState, nowElapsedMs)
                            Text(
                                text = formatTime(remaining),
                                style = typography.screenTitle.copy(fontFeatureSettings = "tnum"),
                                color = colors.primaryText,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (timerState.isFading) {
                                    "Fading out volume…"
                                } else {
                                    "Playback will pause when the timer ends"
                                },
                                style = typography.artistMetadata,
                                color = if (timerState.isFading) colors.accentText else colors.secondaryText,
                            )
                        } else {
                            Text(
                                text = "Stop after this track",
                                style = typography.sectionHeading,
                                color = colors.primaryText,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (timerState.isFading) {
                                    "Fading out volume before track ends…"
                                } else {
                                    "Playback will pause when this track finishes"
                                },
                                style = typography.artistMetadata,
                                color = if (timerState.isFading) colors.accentText else colors.secondaryText,
                            )
                        }

                        Spacer(modifier = Modifier.height(spacing.component))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                        ) {
                            OutlinedButton(
                                onClick = { onExtend(5) },
                                shape = shapes.pill,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = spacing.minTouchTarget),
                            ) {
                                Text("+5 min", color = colors.primaryText)
                            }
                            OutlinedButton(
                                onClick = { onExtend(15) },
                                shape = shapes.pill,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = spacing.minTouchTarget),
                            ) {
                                Text("+15 min", color = colors.primaryText)
                            }
                        }

                        Spacer(modifier = Modifier.height(spacing.compact))

                        Button(
                            onClick = onCancel,
                            shape = shapes.pill,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = spacing.minTouchTarget),
                        ) {
                            Text("Off", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                val endOfTrackInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onStartEndOfTrack,
                    interactionSource = endOfTrackInteraction,
                    shape = shapes.smallButton,
                    color = if (defaultEndOfTrack) {
                        colors.selectedFill
                    } else {
                        resolveChipUnselectedFill(colors, surfaceStyle)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (defaultEndOfTrack) colors.accent.copy(alpha = 0.45f) else colors.border,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = spacing.minTouchTarget)
                        .pressScale(endOfTrackInteraction, enabled = true),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = spacing.component, vertical = spacing.standard),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = VayuIcons.Tracks,
                            contentDescription = null,
                            tint = if (defaultEndOfTrack) colors.accentText else colors.secondaryText,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(spacing.compact))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Stop after this track",
                                style = typography.trackTitle,
                                color = if (defaultEndOfTrack) colors.accentText else colors.primaryText,
                            )
                            Text(
                                text = "Pause automatically when this track finishes",
                                style = typography.artistMetadata,
                                color = colors.secondaryText,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.standard))

                Text(
                    text = "Quick presets",
                    style = typography.supportingLabel,
                    color = colors.secondaryText,
                )
                Spacer(modifier = Modifier.height(spacing.compact))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                    verticalArrangement = Arrangement.spacedBy(spacing.compact),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    listOf(15, 30, 45, 60).forEach { minutes ->
                        val isDefault = !defaultEndOfTrack && defaultMinutes == minutes
                        val chipInteraction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = { onStartTimed(minutes) },
                            interactionSource = chipInteraction,
                            shape = shapes.pill,
                            color = if (isDefault) {
                                colors.selectedFill
                            } else {
                                resolveChipUnselectedFill(colors, surfaceStyle)
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isDefault) colors.accent.copy(alpha = 0.45f) else colors.border,
                            ),
                            modifier = Modifier
                                .heightIn(min = spacing.minTouchTarget)
                                .pressScale(chipInteraction, enabled = true),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = spacing.component, vertical = spacing.standard),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "$minutes min",
                                    style = typography.trackTitle,
                                    fontWeight = if (isDefault) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isDefault) colors.accentText else colors.primaryText,
                                )
                            }
                        }
                    }

                    val customInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { showCustomDialog = true },
                        interactionSource = customInteraction,
                        shape = shapes.pill,
                        color = resolveChipUnselectedFill(colors, surfaceStyle),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .heightIn(min = spacing.minTouchTarget)
                            .pressScale(customInteraction, enabled = true),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = spacing.component, vertical = spacing.standard),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Custom…",
                                style = typography.trackTitle,
                                fontWeight = FontWeight.Medium,
                                color = colors.primaryText,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.component))
            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(spacing.compact))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = spacing.minTouchTarget)
                    .clickable { onToggleFade(!fadeEnabled) }
                    .padding(vertical = spacing.compact),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gradual fade-out",
                        style = typography.trackTitle,
                        color = colors.primaryText,
                    )
                    Text(
                        text = if (fadeEnabled) {
                            "Lower volume smoothly over the last ${fadeDurationSec}s"
                        } else {
                            "Pause immediately without fading volume"
                        },
                        style = typography.artistMetadata,
                        color = colors.secondaryText,
                    )
                }
                Spacer(modifier = Modifier.width(spacing.compact))
                VayuSwitch(
                    checked = fadeEnabled,
                    onCheckedChange = onToggleFade,
                )
            }

            AnimatedVisibility(
                visible = fadeEnabled,
                enter = if (motion.reducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                exit = if (motion.reducedMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Fade duration",
                            style = typography.artistMetadata,
                            color = colors.secondaryText,
                        )
                        Text(
                            text = "${fadeDurationSec}s",
                            style = typography.supportingLabel.copy(fontFeatureSettings = "tnum"),
                            color = colors.accentText,
                        )
                    }
                    Slider(
                        value = fadeDurationSec.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(
                                SleepTimerState.MIN_FADE_DURATION_SEC,
                                SleepTimerState.MAX_FADE_DURATION_SEC,
                            )
                            onChangeFadeDurationSec(snapped)
                        },
                        valueRange = SleepTimerState.MIN_FADE_DURATION_SEC.toFloat()..
                            SleepTimerState.MAX_FADE_DURATION_SEC.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accent,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = colors.rail,
                        ),
                    )
                }
            }
        }
    }

    if (showCustomDialog) {
        CustomSleepTimerDialog(
            onDismiss = { showCustomDialog = false },
            onStart = { minutes ->
                showCustomDialog = false
                onStartTimed(minutes)
            },
        )
    }
}

@Composable
private fun CustomSleepTimerDialog(
    onDismiss: () -> Unit,
    onStart: (Int) -> Unit,
) {
    var customMinutesText by remember { mutableStateOf("") }
    val trimmed = customMinutesText.trim()
    val parsedMinutes = trimmed.toIntOrNull()?.takeIf { it in 1..720 }
    val hasError = trimmed.isNotEmpty() && parsedMinutes == null

    VayuDialog(
        title = stringResource(R.string.dialog_custom_sleep_timer_title),
        confirmLabel = stringResource(R.string.dialog_custom_sleep_timer_start),
        confirmEnabled = parsedMinutes != null,
        dismissLabel = stringResource(R.string.action_cancel),
        onDismissRequest = onDismiss,
        onConfirm = {
            parsedMinutes?.let(onStart)
        },
    ) {
        VayuTextField(
            value = customMinutesText,
            onValueChange = { value ->
                if (value.all { it.isDigit() } && value.length <= 3) {
                    customMinutesText = value
                }
            },
            label = stringResource(R.string.dialog_custom_sleep_timer_hint),
            placeholder = "30",
            singleLine = true,
            isError = hasError,
            errorMessage = if (hasError) stringResource(R.string.dialog_custom_sleep_timer_error) else null,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    parsedMinutes?.let(onStart)
                },
            ),
        )
    }
}
