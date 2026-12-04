package com.example.vayu.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.Track
import com.example.vayu.playback.TrackArtworkRequest

@Composable
fun TrackRow(
    track: Track,
    isCurrentTrack: Boolean = false,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val fallbackSeed = remember(track.album, track.artist) { track.album + track.artist }
    val subtitle = remember(track.artist, track.album) { "${track.artist} · ${track.album}" }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(
                start = spacing.screenHorizontal,
                end = spacing.compact,
                top = 6.dp,
                bottom = 6.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackArtworkBox(
            track = track,
            fallbackSeed = fallbackSeed,
            shape = shapes.thumbnail,
            badgeLabel = track.format.label,
            maxDimensionPx = TrackArtworkRequest.THUMBNAIL_DIM_PX,
            modifier = Modifier.size(52.dp),
        )

        Spacer(modifier = Modifier.width(spacing.standard))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = typography.trackTitle,
                fontWeight = if (isCurrentTrack) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isCurrentTrack) colors.accent else colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = typography.artistMetadata,
                color = colors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        IconButton(
            onClick = onMoreClick,
            modifier = Modifier.size(spacing.minTouchTarget),
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Track options for ${track.title}",
                tint = colors.secondaryText,
            )
        }
    }
}

@Composable
fun TrackThumbnail(
    track: Track,
    size: Dp,
    cornerShape: androidx.compose.ui.graphics.Shape,
    modifier: Modifier = Modifier,
) {
    TrackArtworkBox(
        track = track,
        fallbackSeed = track.album + track.artist,
        shape = cornerShape,
        badgeLabel = track.format.label,
        modifier = modifier.size(size),
    )
}
