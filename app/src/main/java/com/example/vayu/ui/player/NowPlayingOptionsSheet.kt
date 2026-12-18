package com.example.vayu.ui.player

import android.os.SystemClock
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.PlaybackSpeedPitch
import com.example.vayu.core.model.RepeatMode
import com.example.vayu.core.model.SleepTimerMath
import com.example.vayu.core.model.SleepTimerMode
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.ui.components.ActionGroupDivider
import com.example.vayu.ui.components.ActionRow
import com.example.vayu.ui.components.VayuTopSheet

@Composable
fun NowPlayingOptionsSheet(
    visible: Boolean,
    trackTitle: String,
    playbackState: PlaybackUiState,
    sleepTimerState: SleepTimerState,
    playbackSpeed: Float = PlaybackSpeedPitch.DEFAULT_SPEED,
    playbackPitchSemitones: Float = PlaybackSpeedPitch.DEFAULT_PITCH_SEMITONES,
    visualizerEnabled: Boolean = false,
    returnFocusRequester: FocusRequester? = null,
    onDismiss: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleVisualizer: (Boolean) -> Unit = {},
    onPlaybackSpeedChange: (Float) -> Unit = {},
    onPlaybackPitchChange: (Float) -> Unit = {},
    onResetSpeedPitch: () -> Unit = {},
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
    val repeatStatus = formatModesRepeatStatus(playbackState.repeatMode)
    val timerStatus = if (sleepTimerState.isActive) {
        if (sleepTimerState.mode == SleepTimerMode.END_OF_TRACK) {
            stringResource(R.string.modes_status_end_of_track)
        } else {
            formatTime(SleepTimerMath.remainingMs(sleepTimerState, SystemClock.elapsedRealtime()))
        }
    } else {
        null
    }

    VayuTopSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        paneTitle = trackTitle,
        returnFocusRequester = returnFocusRequester,
    ) {
        ActionRow(
            icon = VayuIcons.Shuffle,
            label = "Shuffle",
            trailingText = if (playbackState.shuffleEnabled) "On" else "Off",
            accentHighlight = playbackState.shuffleEnabled,
            onClick = {
                onDismiss()
                onToggleShuffle()
            },
        )
        ActionRow(
            icon = if (playbackState.repeatMode == RepeatMode.ONE) {
                VayuIcons.RepeatOne
            } else {
                VayuIcons.Repeat
            },
            label = "Repeat",
            trailingText = repeatStatus,
            accentHighlight = playbackState.repeatMode != RepeatMode.OFF,
            onClick = {
                onDismiss()
                onCycleRepeat()
            },
        )

        ActionGroupDivider()

        SpeedAndPitchSection(
            speed = playbackSpeed,
            pitchSemitones = playbackPitchSemitones,
            onSpeedChange = onPlaybackSpeedChange,
            onPitchChange = onPlaybackPitchChange,
            onReset = onResetSpeedPitch,
        )

        ActionGroupDivider()

        ActionRow(
            icon = VayuIcons.PlaylistAdd,
            label = "Add to playlist",
            onClick = {
                onDismiss()
                onAddToPlaylist()
            },
        )
        ActionRow(
            icon = VayuIcons.Queue,
            label = "Add to queue",
            onClick = {
                onDismiss()
                onAddToQueue()
            },
        )
        ActionRow(
            icon = VayuIcons.Albums,
            label = "Go to album",
            onClick = {
                onDismiss()
                onGoToAlbum()
            },
        )
        ActionRow(
            icon = VayuIcons.Person,
            label = "Go to artist",
            onClick = {
                onDismiss()
                onGoToArtist()
            },
        )
        ActionRow(
            icon = VayuIcons.Share,
            label = "Share file",
            onClick = {
                onDismiss()
                onShareFile()
            },
        )
        ActionRow(
            icon = VayuIcons.Info,
            label = "Track information",
            onClick = {
                onDismiss()
                onShowTrackInfo()
            },
        )

        ActionGroupDivider()

        SpeedAndPitchSection(
            speed = playbackSpeed,
            pitchSemitones = playbackPitchSemitones,
            onSpeedChange = onPlaybackSpeedChange,
            onPitchChange = onPlaybackPitchChange,
            onReset = onResetSpeedPitch,
        )

        ActionGroupDivider()

        ActionRow(
            icon = VayuIcons.Moon,
            label = "Sleep timer",
            trailingText = timerStatus,
            accentHighlight = sleepTimerState.isActive,
            onClick = {
                onDismiss()
                onOpenSleepTimer()
            },
        )
        ActionRow(
            icon = VayuIcons.Equalizer,
            label = "Equalizer",
            onClick = {
                onDismiss()
                onOpenEqualizer()
            },
        )
        ActionRow(
            icon = VayuIcons.Settings,
            label = "Playback settings",
            onClick = {
                onDismiss()
                onOpenPlaybackSettings()
            },
        )
        ActionRow(
            icon = VayuIcons.Focus,
            label = "Focus mode",
            onClick = {
                onDismiss()
                onOpenFocusMode()
            },
        )
        ActionRow(
            icon = VayuIcons.Bedside,
            label = "Bedside mode",
            onClick = {
                onDismiss()
                onOpenBedsideMode()
            },
        )
        VisualizerOptionSwitchRow(
            checked = visualizerEnabled,
            onCheckedChange = onToggleVisualizer,
        )

        ActionGroupDivider()

        SpeedAndPitchSection(
            speed = playbackSpeed,
            pitchSemitones = playbackPitchSemitones,
            onSpeedChange = onPlaybackSpeedChange,
            onPitchChange = onPlaybackPitchChange,
            onReset = onResetSpeedPitch,
        )

        ActionGroupDivider()

        ActionRow(
            icon = VayuIcons.Delete,
            label = "Delete from device",
            isDestructive = true,
            onClick = {
                onDismiss()
                onDeleteTrack()
            },
        )
    }
}

@Composable
private fun VisualizerOptionSwitchRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing
    val typography = VayuThemeTokens.typography
    val label = stringResource(R.string.visualizer_label)
    val stateText = if (checked) "On" else "Off"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .semantics(mergeDescendants = true) {
                contentDescription = label
                stateDescription = stateText
            }
            .padding(horizontal = spacing.section, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = VayuIcons.Visualizer,
            contentDescription = null,
            tint = if (checked) colors.accent else colors.secondaryText,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = typography.body,
            color = colors.primaryText,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = null,
        )
    }
}

@Composable
private fun SpeedAndPitchSection(
    speed: Float,
    pitchSemitones: Float,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onReset: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val isModified = PlaybackSpeedPitch.isModified(speed, pitchSemitones)
    val speedLabel = PlaybackSpeedPitch.formatSpeed(speed)
    val pitchLabel = PlaybackSpeedPitch.formatPitchSemitones(pitchSemitones)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.section, vertical = spacing.compact),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Speed & pitch",
                style = typography.artistMetadata,
                fontWeight = FontWeight.SemiBold,
                color = colors.secondaryText,
            )
            TextButton(
                onClick = onReset,
                enabled = isModified,
            ) {
                Text(
                    text = "Reset",
                    style = typography.artistMetadata,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isModified) colors.accentText else colors.secondaryText.copy(alpha = 0.5f),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Speed",
                style = typography.trackTitle,
                color = colors.primaryText,
            )
            Text(
                text = speedLabel,
                style = typography.trackTitle.copy(fontFeatureSettings = "tnum"),
                color = colors.accentText,
            )
        }
        Slider(
            value = PlaybackSpeedPitch.clampSpeed(speed),
            onValueChange = { onSpeedChange(PlaybackSpeedPitch.snapSpeed(it)) },
            valueRange = PlaybackSpeedPitch.MIN_SPEED..PlaybackSpeedPitch.MAX_SPEED,
            steps = 29,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.rail,
            ),
            modifier = Modifier.semantics {
                contentDescription = "Playback speed"
                stateDescription = speedLabel
            },
        )

        Spacer(modifier = Modifier.height(spacing.compact))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Pitch",
                style = typography.trackTitle,
                color = colors.primaryText,
            )
            Text(
                text = pitchLabel,
                style = typography.trackTitle.copy(fontFeatureSettings = "tnum"),
                color = colors.accentText,
            )
        }
        Slider(
            value = PlaybackSpeedPitch.clampPitchSemitones(pitchSemitones),
            onValueChange = { onPitchChange(PlaybackSpeedPitch.snapPitchSemitones(it)) },
            valueRange = PlaybackSpeedPitch.MIN_PITCH_SEMITONES..PlaybackSpeedPitch.MAX_PITCH_SEMITONES,
            steps = 23,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.rail,
            ),
            modifier = Modifier.semantics {
                contentDescription = "Playback pitch"
                stateDescription = pitchLabel
            },
        )
    }
}
