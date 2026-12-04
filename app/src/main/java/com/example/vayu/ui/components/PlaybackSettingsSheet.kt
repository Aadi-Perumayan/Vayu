package com.example.vayu.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.ReplayGainMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaybackSettingsSheet(
    replayGainEnabled: Boolean,
    replayGainMode: ReplayGainMode,
    resumePlaybackEnabled: Boolean,
    onSetReplayGainEnabled: (Boolean) -> Unit,
    onSetReplayGainMode: (ReplayGainMode) -> Unit,
    onSetResumePlaybackEnabled: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    VayuModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.largeSection),
        ) {
            Text(
                text = "Playback settings",
                style = typography.sectionHeading,
                color = colors.primaryText,
            )
            Spacer(modifier = Modifier.height(spacing.compact))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clickable { onSetResumePlaybackEnabled(!resumePlaybackEnabled) }
                    .padding(vertical = spacing.compact),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Resume playback",
                        style = typography.trackTitle,
                        color = colors.primaryText,
                    )
                    Text(
                        text = "Restore queue and position at launch without auto-playing",
                        style = typography.artistMetadata,
                        color = colors.secondaryText,
                    )
                }
                Spacer(modifier = Modifier.width(spacing.compact))
                Switch(
                    checked = resumePlaybackEnabled,
                    onCheckedChange = onSetResumePlaybackEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onAccent,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.secondaryText,
                        uncheckedTrackColor = colors.secondarySurface,
                        uncheckedBorderColor = colors.divider,
                    ),
                )
            }

            HorizontalDivider(color = colors.divider)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clickable { onSetReplayGainEnabled(!replayGainEnabled) }
                    .padding(vertical = spacing.compact),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ReplayGain",
                        style = typography.trackTitle,
                        color = colors.primaryText,
                    )
                    Text(
                        text = "Normalize loudness using embedded tags",
                        style = typography.artistMetadata,
                        color = colors.secondaryText,
                    )
                }
                Spacer(modifier = Modifier.width(spacing.compact))
                Switch(
                    checked = replayGainEnabled,
                    onCheckedChange = onSetReplayGainEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onAccent,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.secondaryText,
                        uncheckedTrackColor = colors.secondarySurface,
                        uncheckedBorderColor = colors.divider,
                    ),
                )
            }

            AnimatedVisibility(visible = replayGainEnabled) {
                Column {
                    PlaybackModeRadioRow(
                        label = "Track mode",
                        subtitle = "Normalize each track independently",
                        selected = replayGainMode == ReplayGainMode.TRACK,
                        onClick = { onSetReplayGainMode(ReplayGainMode.TRACK) },
                    )
                    PlaybackModeRadioRow(
                        label = "Album mode",
                        subtitle = "Preserve relative loudness across an album",
                        selected = replayGainMode == ReplayGainMode.ALBUM,
                        onClick = { onSetReplayGainMode(ReplayGainMode.ALBUM) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaybackModeRadioRow(
    label: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = spacing.minTouchTarget)
            .clickable(onClick = onClick)
            .padding(vertical = spacing.compact),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = colors.accent,
                unselectedColor = colors.secondaryText,
            ),
        )
        Spacer(modifier = Modifier.width(spacing.compact))
        Column {
            Text(
                text = label,
                style = typography.body,
                color = colors.primaryText,
            )
            Text(
                text = subtitle,
                style = typography.supportingLabel,
                color = colors.secondaryText,
            )
        }
    }
}
