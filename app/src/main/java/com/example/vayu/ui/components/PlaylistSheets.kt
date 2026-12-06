package com.example.vayu.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vayu.R
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.Playlist
import com.example.vayu.data.repository.PlaylistCoverUpdate
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreatePlaylistAndAdd: (name: String, description: String?) -> Unit,
    title: String = "Add to playlist",
    defaultNewPlaylistName: String = "",
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    var showCreateDialog by remember { mutableStateOf(false) }

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = title,
        scrollable = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = spacing.compact),
        ) {
            Text(
                text = title,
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
                    color = colors.accentText,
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
                    items(
                        items = playlists,
                        key = { it.id },
                        contentType = { "playlist_picker_row" },
                    ) { playlist ->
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
                            PlaylistCoverBox(
                                playlist = playlist,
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
            initialName = defaultNewPlaylistName,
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
    val spacing = VayuThemeTokens.spacing

    var name by remember(initialName) { mutableStateOf(initialName) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }

    VayuDialog(
        title = title,
        confirmLabel = confirmLabel,
        confirmEnabled = name.trim().isNotEmpty(),
        dismissLabel = stringResource(R.string.action_cancel),
        onDismissRequest = onDismiss,
        onConfirm = { onConfirm(name.trim(), description.trim().takeIf { it.isNotEmpty() }) },
    ) {
        VayuTextField(
            value = name,
            onValueChange = { name = it },
            label = "Playlist name",
            placeholder = "Playlist name",
            singleLine = true,
        )
        Spacer(modifier = Modifier.height(spacing.standard))
        VayuTextField(
            value = description,
            onValueChange = { description = it },
            label = "Description (optional)",
            placeholder = "Description (optional)",
            singleLine = false,
            minLines = 2,
            maxLines = 3,
        )
    }
}

@Composable
fun SingleDuplicateDialog(
    trackTitle: String,
    onDismiss: () -> Unit,
    onAddAnyway: () -> Unit,
) {
    VayuDialog(
        title = "Already in this playlist",
        body = "\"$trackTitle\" is already in this playlist.",
        confirmLabel = "Add anyway",
        dismissLabel = "Skip",
        onDismissRequest = onDismiss,
        onConfirm = onAddAnyway,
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
    val summaryText = if (duplicateCount == totalCount) {
        if (totalCount == 1) "1 track is already in this playlist." else "All $totalCount selected tracks are already in this playlist."
    } else {
        "$duplicateCount of $totalCount tracks are already in this playlist."
    }

    VayuDialog(
        title = "Already in this playlist",
        body = summaryText,
        confirmLabel = "Add all",
        secondaryActionLabel = "Skip duplicates",
        onSecondaryAction = onSkipDuplicates,
        dismissLabel = stringResource(R.string.action_cancel),
        onDismissRequest = onDismiss,
        onConfirm = onAddAll,
    )
}

@Composable
fun EditPlaylistDialog(
    playlist: Playlist,
    onLoadOrientedBitmap: suspend (Uri) -> Bitmap?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, description: String?, coverUpdate: PlaylistCoverUpdate) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val coroutineScope = rememberCoroutineScope()

    var name by remember(playlist.id, playlist.name) { mutableStateOf(playlist.name) }
    var description by remember(playlist.id, playlist.description) {
        mutableStateOf(playlist.description.orEmpty())
    }
    var coverUpdate by remember(playlist.id) { mutableStateOf<PlaylistCoverUpdate>(PlaylistCoverUpdate.Keep) }
    var bitmapToCrop by remember { mutableStateOf<Bitmap?>(null) }

    val hasCustomCover = when (coverUpdate) {
        PlaylistCoverUpdate.Keep -> !playlist.customCoverPath.isNullOrBlank()
        PlaylistCoverUpdate.Reset -> false
        is PlaylistCoverUpdate.Replace -> true
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val loaded = onLoadOrientedBitmap(uri)
                if (loaded != null) {
                    bitmapToCrop = loaded
                }
            }
        }
    }

    VayuDialog(
        title = "Edit playlist",
        confirmLabel = stringResource(R.string.action_save),
        confirmEnabled = name.trim().isNotEmpty(),
        dismissLabel = stringResource(R.string.action_cancel),
        onDismissRequest = onDismiss,
        onConfirm = {
            onConfirm(
                name.trim(),
                description.trim().takeIf { it.isNotEmpty() },
                coverUpdate,
            )
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val pendingReplace = coverUpdate as? PlaylistCoverUpdate.Replace
            when {
                pendingReplace != null -> {
                    val bmp = remember(pendingReplace.bitmap) {
                        pendingReplace.bitmap.asImageBitmap()
                    }
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(shapes.card)
                            .background(colors.secondarySurface),
                    ) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "New playlist cover",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                coverUpdate == PlaylistCoverUpdate.Reset -> {
                    TrackArtworkBox(
                        track = playlist.coverTrack,
                        fallbackSeed = playlist.name,
                        shape = shapes.card,
                        badgeLabel = null,
                        modifier = Modifier.size(72.dp),
                    )
                }
                else -> {
                    PlaylistCoverBox(
                        playlist = playlist,
                        shape = shapes.card,
                        modifier = Modifier.size(72.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(spacing.standard))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.compact),
            ) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    shape = shapes.smallButton,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(spacing.iconGap))
                    Text(
                        text = "Change cover",
                        style = typography.supportingLabel,
                        color = colors.primaryText,
                    )
                }

                if (hasCustomCover) {
                    TextButton(
                        onClick = { coverUpdate = PlaylistCoverUpdate.Reset },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            tint = colors.secondaryText,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(spacing.iconGap))
                        Text(
                            text = "Reset to generated cover",
                            style = typography.supportingLabel,
                            color = colors.secondaryText,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.component))

        VayuTextField(
            value = name,
            onValueChange = { name = it },
            label = "Playlist name",
            placeholder = "Playlist name",
            singleLine = true,
        )
        Spacer(modifier = Modifier.height(spacing.standard))
        VayuTextField(
            value = description,
            onValueChange = { description = it },
            label = "Description (optional)",
            placeholder = "Description (optional)",
            singleLine = false,
            minLines = 2,
            maxLines = 3,
        )
    }

    bitmapToCrop?.let { source ->
        SquareCropDialog(
            sourceBitmap = source,
            onDismiss = { bitmapToCrop = null },
            onConfirm = { cropped ->
                bitmapToCrop = null
                coverUpdate = PlaylistCoverUpdate.Replace(cropped)
            },
        )
    }
}
