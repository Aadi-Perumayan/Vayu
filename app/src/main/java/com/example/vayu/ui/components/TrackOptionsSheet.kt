package com.example.vayu.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuIcons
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
    onRemoveFromPlaylist: (() -> Unit)? = null,
    onDeleteFromDevice: (() -> Unit)? = null,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = track.title,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = spacing.compact),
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
            HorizontalDivider(color = colors.border)

            ActionRow(
                icon = VayuIcons.Play,
                label = "Play",
                onClick = {
                    onDismiss()
                    onPlay()
                },
            )
            ActionRow(
                icon = VayuIcons.PlayNext,
                label = "Play next",
                onClick = {
                    onDismiss()
                    onPlayNext()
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
                icon = if (isFavorite) VayuIcons.Favorite else VayuIcons.FavoriteOutline,
                label = if (isFavorite) "Remove from favorites" else "Add to favorites",
                accentHighlight = isFavorite,
                onClick = {
                    onDismiss()
                    onToggleFavorite()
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
                icon = VayuIcons.Info,
                label = "View file information",
                onClick = {
                    onDismiss()
                    onViewInfo()
                },
            )
            if (onRemoveFromPlaylist != null) {
                ActionRow(
                    icon = VayuIcons.Delete,
                    label = "Remove from this playlist",
                    onClick = {
                        onDismiss()
                        onRemoveFromPlaylist()
                    },
                )
            }
            if (onDeleteFromDevice != null) {
                ActionGroupDivider()
                ActionRow(
                    icon = VayuIcons.Delete,
                    label = "Delete from device",
                    isDestructive = true,
                    onClick = {
                        onDismiss()
                        onDeleteFromDevice()
                    },
                )
            }
        }
    }
}
