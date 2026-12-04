package com.example.vayu.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.Track

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackOptionsSheet(
    track: Track,
    isFavorite: Boolean = false,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleFavorite: () -> Unit = {},
    onGoToAlbum: () -> Unit,
    onGoToArtist: () -> Unit,
    onViewInfo: () -> Unit,
    onDeleteFromDevice: (() -> Unit)? = null,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    VayuModalBottomSheet(
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = spacing.section),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.compact),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackArtworkBox(
                    track = track,
                    fallbackSeed = track.album + track.artist,
                    shape = shapes.thumbnail,
                    modifier = Modifier.size(48.dp),
                )
                Spacer(modifier = Modifier.width(spacing.standard))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = typography.trackTitle,
                        color = colors.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${track.artist} · ${track.album}",
                        style = typography.artistMetadata,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.compact))
            HorizontalDivider(color = colors.divider)
            Spacer(modifier = Modifier.height(spacing.compact))

            SheetActionItem(
                icon = Icons.Rounded.PlayArrow,
                label = "Play",
                onClick = {
                    onDismiss()
                    onPlay()
                },
            )
            SheetActionItem(
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                label = "Play next",
                onClick = {
                    onDismiss()
                    onPlayNext()
                },
            )
            SheetActionItem(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                label = "Add to queue",
                onClick = {
                    onDismiss()
                    onAddToQueue()
                },
            )
            SheetActionItem(
                icon = Icons.AutoMirrored.Rounded.PlaylistAdd,
                label = "Add to playlist",
                onClick = {
                    onDismiss()
                    onAddToPlaylist()
                },
            )
            SheetActionItem(
                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                label = if (isFavorite) "Remove from favorites" else "Add to favorites",
                tint = if (isFavorite) colors.accent else colors.primaryText,
                onClick = {
                    onDismiss()
                    onToggleFavorite()
                },
            )
            SheetActionItem(
                icon = Icons.Rounded.Album,
                label = "Go to album",
                onClick = {
                    onDismiss()
                    onGoToAlbum()
                },
            )
            SheetActionItem(
                icon = Icons.Rounded.Person,
                label = "Go to artist",
                onClick = {
                    onDismiss()
                    onGoToArtist()
                },
            )
            SheetActionItem(
                icon = Icons.Rounded.Info,
                label = "View file information",
                onClick = {
                    onDismiss()
                    onViewInfo()
                },
            )
            if (onDeleteFromDevice != null) {
                HorizontalDivider(color = colors.divider)
                SheetActionItem(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Delete from device",
                    tint = colors.error,
                    onClick = {
                        onDismiss()
                        onDeleteFromDevice()
                    },
                )
            }
        }
    }
}

@Composable
private fun SheetActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = VayuThemeTokens.colors.primaryText,
) {
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = spacing.minTouchTarget)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.standard),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(spacing.component))
        Text(
            text = label,
            style = typography.body,
            color = tint,
        )
    }
}
