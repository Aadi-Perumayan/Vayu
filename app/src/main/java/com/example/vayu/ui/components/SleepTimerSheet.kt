package com.example.vayu.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuThemeTokens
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
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val focusManager = LocalFocusManager.current

    var nowElapsedMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(timerState.isActive, timerState.mode, timerState.endElapsedMs) {
        if (timerState.isActive && timerState.mode == SleepTimerMode.TIMED) {
            while (isActive) {
                nowElapsedMs = SystemClock.elapsedRealtime()
                delay(500L)
            }
        }
    }

    var customMinutesText by remember { mutableStateOf("") }
    val parsedCustomMinutes = customMinutesText.trim().toIntOrNull()?.takeIf { it in 1..720 }

    VayuModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.largeSection),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bedtime,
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
                    color = colors.secondarySurface,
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
                                color = if (timerState.isFading) colors.accent else colors.secondaryText,
                            )
                        } else {
                            Text(
                                text = "End of current track",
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
                                color = if (timerState.isFading) colors.accent else colors.secondaryText,
                            )
                        }

                        Spacer(modifier = Modifier.height(spacing.component))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                        ) {
                            OutlinedButton(
                                onClick = { onExtend(5) },
                                shape = shapes.smallButton,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = spacing.minTouchTarget),
                            ) {
                                Text("+5 min", color = colors.primaryText)
                            }
                            OutlinedButton(
                                onClick = { onExtend(15) },
                                shape = shapes.smallButton,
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
                            shape = shapes.smallButton,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = spacing.minTouchTarget),
                        ) {
                            Text("Cancel timer")
                        }
                    }
                }
            } else {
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
                        Surface(
                            onClick = { onStartTimed(minutes) },
                            shape = shapes.smallButton,
                            color = if (isDefault) colors.accentContainer else colors.secondarySurface,
                            modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = spacing.component, vertical = spacing.standard),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "$minutes min",
                                    style = typography.trackTitle,
                                    fontWeight = if (isDefault) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isDefault) colors.onAccentContainer else colors.primaryText,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.standard))

                Surface(
                    onClick = onStartEndOfTrack,
                    shape = shapes.smallButton,
                    color = if (defaultEndOfTrack) colors.accentContainer else colors.secondarySurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = spacing.minTouchTarget),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = spacing.component, vertical = spacing.standard),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = if (defaultEndOfTrack) colors.accent else colors.secondaryText,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(spacing.compact))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "End of current track",
                                style = typography.trackTitle,
                                color = if (defaultEndOfTrack) colors.onAccentContainer else colors.primaryText,
                            )
                            Text(
                                text = "Pause automatically when this track finishes",
                                style = typography.artistMetadata,
                                color = colors.secondaryText,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.component))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                ) {
                    OutlinedTextField(
                        value = customMinutesText,
                        onValueChange = { value ->
                            if (value.all { it.isDigit() } && value.length <= 3) {
                                customMinutesText = value
                            }
                        },
                        label = { Text("Custom minutes (1–720)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                parsedCustomMinutes?.let { onStartTimed(it) }
                            },
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.divider,
                            focusedTextColor = colors.primaryText,
                            unfocusedTextColor = colors.primaryText,
                            focusedLabelColor = colors.accent,
                            unfocusedLabelColor = colors.secondaryText,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            parsedCustomMinutes?.let { onStartTimed(it) }
                        },
                        enabled = parsedCustomMinutes != null,
                        shape = shapes.smallButton,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent,
                            disabledContainerColor = colors.secondarySurface,
                            disabledContentColor = colors.secondaryText,
                        ),
                        modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                    ) {
                        Text("Start")
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.component))
            HorizontalDivider(color = colors.divider)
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
                Switch(
                    checked = fadeEnabled,
                    onCheckedChange = onToggleFade,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onAccent,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.secondaryText,
                        uncheckedTrackColor = colors.secondarySurface,
                        uncheckedBorderColor = colors.divider,
                    ),
                )
            }

            AnimatedVisibility(visible = fadeEnabled) {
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
                            color = colors.accent,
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
                            inactiveTrackColor = colors.secondarySurface,
                        ),
                    )
                }
            }
        }
    }
}
