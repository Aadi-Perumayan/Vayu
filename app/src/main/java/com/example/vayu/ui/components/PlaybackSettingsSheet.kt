package com.example.vayu.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.ReplayGainMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaybackSettingsSheet(
    resumePlaybackEnabled: Boolean,
    onSetResumePlaybackEnabled: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = "Playback settings",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.compact),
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
                VayuSwitch(
                    checked = resumePlaybackEnabled,
                    onCheckedChange = onSetResumePlaybackEnabled,
                )
            }
        }
    }
}
