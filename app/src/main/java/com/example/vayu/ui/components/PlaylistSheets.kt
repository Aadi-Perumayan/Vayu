package com.example.vayu.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.Playlist

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreatePlaylistAndAdd: (name: String, description: String?) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCreateDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = shapes.bottomSheet,
        containerColor = colors.primarySurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = spacing.section),
        ) {
            Text(
                text = "Add to playlist",
                style = typography.sectionHeading,
                color = colors.primaryText,
                modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
            )
            Spacer(modifier = Modifier.height(spacing.standard))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = spacing.minTouchTarget)
                    .clickable { showCreateDialog = true }
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.compact),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = shapes.thumbnail,
                    color = colors.accentContainer,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = colors.onAccentContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Spacer(modifier = Modifier.width(spacing.standard))
                Text(
                    text = "New playlist",
                    style = typography.trackTitle,
                    color = colors.accent,
                )
            }

            if (playlists.isNotEmpty()) {
                Spacer(modifier = Modifier.height(spacing.compact))
                HorizontalDivider(color = colors.divider)
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = spacing.minTouchTarget)
                                .clickable {
                                    onSelectPlaylist(playlist)
                                    onDismiss()
                                }
                                .padding(
                                    horizontal = spacing.screenHorizontal,
                                    vertical = spacing.compact,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TrackArtworkBox(
                                track = playlist.coverTrack,
                                fallbackSeed = playlist.name,
                                shape = shapes.thumbnail,
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(modifier = Modifier.width(spacing.standard))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    style = typography.trackTitle,
                                    color = colors.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val countLabel = if (playlist.trackCount == 1) "1 track" else "${playlist.trackCount} tracks"
                                Text(
                                    text = countLabel,
                                    style = typography.artistMetadata,
                                    color = colors.secondaryText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        PlaylistEditorDialog(
            title = "New playlist",
            confirmLabel = "Create & add",
            initialName = "",
            initialDescription = "",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc ->
                showCreateDialog = false
                onCreatePlaylistAndAdd(name, desc)
                onDismiss()
            },
        )
    }
}

@Composable
fun PlaylistEditorDialog(
    title: String,
    confirmLabel: String,
    initialName: String,
    initialDescription: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String?) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    var name by remember(initialName) { mutableStateOf(initialName) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.primarySurface,
        title = {
            Text(
                text = title,
                style = typography.sectionHeading,
                color = colors.primaryText,
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.divider,
                        focusedTextColor = colors.primaryText,
                        unfocusedTextColor = colors.primaryText,
                        focusedLabelColor = colors.accent,
                        unfocusedLabelColor = colors.secondaryText,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(spacing.standard))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.divider,
                        focusedTextColor = colors.primaryText,
                        unfocusedTextColor = colors.primaryText,
                        focusedLabelColor = colors.accent,
                        unfocusedLabelColor = colors.secondaryText,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim(), description.trim().takeIf { it.isNotEmpty() }) },
                enabled = name.trim().isNotEmpty(),
                shape = shapes.smallButton,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.secondaryText)
            }
        },
    )
}

@Composable
fun SingleDuplicateDialog(
    trackTitle: String,
    onDismiss: () -> Unit,
    onAddAnyway: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val shapes = VayuThemeTokens.shapes

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.primarySurface,
        title = {
            Text(
                text = "Already in this playlist",
                style = typography.sectionHeading,
                color = colors.primaryText,
            )
        },
        text = {
            Text(
                text = "\"$trackTitle\" is already in this playlist.",
                style = typography.body,
                color = colors.secondaryText,
            )
        },
        confirmButton = {
            Button(
                onClick = onAddAnyway,
                shape = shapes.smallButton,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
            ) {
                Text("Add anyway")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Skip", color = colors.secondaryText)
            }
        },
    )
}

@Composable
fun MultiDuplicateDialog(
    duplicateCount: Int,
    totalCount: Int,
    onDismiss: () -> Unit,
    onAddAll: () -> Unit,
    onSkipDuplicates: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val shapes = VayuThemeTokens.shapes

    val summaryText = if (duplicateCount == totalCount) {
        if (totalCount == 1) "1 track is already in this playlist." else "All $totalCount selected tracks are already in this playlist."
    } else {
        "$duplicateCount of $totalCount tracks are already in this playlist."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.primarySurface,
        title = {
            Text(
                text = "Already in this playlist",
                style = typography.sectionHeading,
                color = colors.primaryText,
            )
        },
        text = {
            Text(
                text = summaryText,
                style = typography.body,
                color = colors.secondaryText,
            )
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onSkipDuplicates) {
                    Text("Skip duplicates", color = colors.accent)
                }
                Button(
                    onClick = onAddAll,
                    shape = shapes.smallButton,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                ) {
                    Text("Add all")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.secondaryText)
            }
        },
    )
}
