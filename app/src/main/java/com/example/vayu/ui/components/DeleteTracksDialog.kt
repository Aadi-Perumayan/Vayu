package com.example.vayu.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.Track

@Composable
fun DeleteTracksConfirmationDialog(
    tracks: List<Track>,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    if (tracks.isEmpty()) return

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    val count = tracks.size
    val titleText = if (count == 1) {
        "Delete 1 file from your phone?"
    } else {
        "Delete $count files from your phone?"
    }

    val fileNamesSummary = when {
        count <= 3 -> tracks.joinToString("\n") { "• ${it.displayName.ifBlank { it.title }}" }
        else -> tracks.take(2).joinToString("\n") { "• ${it.displayName.ifBlank { it.title }}" } +
            "\n• and ${count - 2} more"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.primarySurface,
        title = {
            Text(
                text = titleText,
                style = typography.sectionHeading,
                color = colors.primaryText,
            )
        },
        text = {
            Column {
                Text(
                    text = "This cannot be undone.",
                    style = typography.body,
                    color = colors.secondaryText,
                )
                Spacer(modifier = Modifier.height(spacing.compact))
                Text(
                    text = fileNamesSummary,
                    style = typography.artistMetadata,
                    color = colors.primaryText,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = shapes.smallButton,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.error,
                    contentColor = colors.onAccent,
                ),
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.secondaryText)
            }
        },
    )
}
