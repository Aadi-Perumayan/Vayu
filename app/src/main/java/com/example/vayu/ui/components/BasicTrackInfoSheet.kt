package com.example.vayu.ui.components

import android.text.format.Formatter
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.Track
import com.example.vayu.ui.player.formatTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BasicTrackInfoSheet(
    track: Track,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = shapes.bottomSheet,
        containerColor = colors.primarySurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.largeSection),
        ) {
            Text(
                text = "Track information",
                style = typography.sectionHeading,
                color = colors.primaryText,
            )
            Spacer(modifier = Modifier.height(spacing.component))

            TrackInfoRow("Title", track.title)
            TrackInfoRow("Artist", track.artist)
            TrackInfoRow("Album", track.album)
            track.albumArtist?.takeIf { it.isNotBlank() }?.let { TrackInfoRow("Album artist", it) }
            track.genre?.takeIf { it.isNotBlank() }?.let { TrackInfoRow("Genre", it) }
            if (track.trackNumber > 0) {
                TrackInfoRow("Track number", track.trackNumber.toString())
            }
            if (track.year > 0) {
                TrackInfoRow("Year", track.year.toString())
            }
            TrackInfoRow("Duration", formatTime(track.durationMs))
            TrackInfoRow("Format", track.format.label)
            if (track.mimeType.isNotBlank()) {
                TrackInfoRow("MIME type", track.mimeType)
            }
            TrackInfoRow("File size", Formatter.formatFileSize(context, track.sizeBytes))
            TrackInfoRow("File name", track.displayName.ifBlank { "Unknown" })
            TrackInfoRow(
                label = "Folder path",
                value = track.relativePath.ifBlank { "Device storage root" },
            )
        }
    }
}

@Composable
private fun TrackInfoRow(label: String, value: String) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Column(modifier = Modifier.padding(vertical = spacing.compact)) {
        Text(
            text = label,
            style = typography.supportingLabel,
            color = colors.secondaryText,
        )
        Text(
            text = value,
            style = typography.body,
            color = colors.primaryText,
        )
    }
}
