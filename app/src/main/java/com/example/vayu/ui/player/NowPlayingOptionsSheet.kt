package com.example.vayu.ui.player

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuIcons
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
    returnFocusRequester: FocusRequester? = null,
    onDismiss: () -> Unit,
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
