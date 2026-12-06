package com.example.vayu.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.vayu.R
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

    val count = tracks.size
    val titleText = if (count == 1) {
        stringResource(R.string.dialog_delete_tracks_one)
    } else {
        stringResource(R.string.dialog_delete_tracks_many, count)
    }

    val moreText = if (count > 3) {
        stringResource(R.string.dialog_delete_tracks_more, count - 2)
    } else {
        null
    }
    val fileNamesSummary = when {
        count <= 3 -> tracks.joinToString("\n") { "• ${it.displayName.ifBlank { it.title }}" }
        else -> tracks.take(2).joinToString("\n") { "• ${it.displayName.ifBlank { it.title }}" } +
            "\n• $moreText"
    }

    VayuDialog(
        title = titleText,
        body = stringResource(R.string.dialog_delete_tracks_body),
        confirmLabel = stringResource(R.string.action_delete),
        dismissLabel = stringResource(R.string.action_cancel),
        isDestructive = true,
        onDismissRequest = onDismiss,
        onConfirm = onConfirm,
    ) {
        Spacer(modifier = Modifier.height(spacing.compact))
        Text(
            text = fileNamesSummary,
            style = typography.artistMetadata,
            color = colors.primaryText,
        )
    }
}
