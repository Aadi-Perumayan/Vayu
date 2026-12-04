package com.example.vayu.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.Playlist
import com.example.vayu.core.model.Track
import com.example.vayu.playback.TrackArtworkRequest
import java.io.File
import kotlin.math.abs

@Composable
fun GeneratedArtworkPlaceholder(
    seedText: String,
    badgeLabel: String? = null,
    large: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val seed = abs(seedText.hashCode())
    val bgColor = when (seed % 3) {
        0 -> colors.accentContainer
        1 -> colors.secondarySurface
        else -> colors.accent.copy(alpha = 0.22f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = colors.primaryText.copy(alpha = 0.6f),
                modifier = Modifier.size(if (large) 56.dp else 22.dp),
            )
            if (large && !badgeLabel.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = badgeLabel,
                    style = typography.supportingLabel,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primaryText.copy(alpha = 0.7f),
                )
            }
        }
    }
}

@Composable
fun TrackArtworkBox(
    track: Track?,
    fallbackSeed: String,
    shape: Shape,
    largePlaceholder: Boolean = false,
    badgeLabel: String? = track?.format?.label,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors

    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.secondarySurface),
        contentAlignment = Alignment.Center,
    ) {
        if (track == null) {
            GeneratedArtworkPlaceholder(
                seedText = fallbackSeed,
                badgeLabel = badgeLabel,
                large = largePlaceholder,
            )
        } else {
            val artRequest = remember(track.mediaStoreId, track.albumArtUri, track.contentUri, track.format) {
                TrackArtworkRequest(
                    mediaStoreId = track.mediaStoreId,
                    albumArtUri = track.albumArtUri,
                    contentUri = track.contentUri,
                    format = track.format,
                )
            }
            SubcomposeAsyncImage(
                model = artRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    GeneratedArtworkPlaceholder(
                        seedText = fallbackSeed,
                        badgeLabel = badgeLabel,
                        large = largePlaceholder,
                    )
                },
                error = {
                    GeneratedArtworkPlaceholder(
                        seedText = fallbackSeed,
                        badgeLabel = badgeLabel,
                        large = largePlaceholder,
                    )
                },
            )
        }
    }
}

@Composable
fun PlaylistCoverBox(
    playlist: Playlist,
    shape: Shape,
    largePlaceholder: Boolean = false,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
) {
    val customPath = playlist.customCoverPath
    val customFile = remember(customPath) {
        customPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
    }

    if (customFile != null) {
        val colors = VayuThemeTokens.colors
        Box(
            modifier = modifier
                .clip(shape)
                .background(colors.secondarySurface),
            contentAlignment = Alignment.Center,
        ) {
            SubcomposeAsyncImage(
                model = customFile,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    GeneratedArtworkPlaceholder(
                        seedText = playlist.name,
                        badgeLabel = null,
                        large = largePlaceholder,
                    )
                },
                error = {
                    TrackArtworkBox(
                        track = playlist.coverTrack,
                        fallbackSeed = playlist.name,
                        shape = shape,
                        largePlaceholder = largePlaceholder,
                        badgeLabel = null,
                        contentDescription = contentDescription,
                        modifier = Modifier.fillMaxSize(),
                    )
                },
            )
        }
    } else {
        TrackArtworkBox(
            track = playlist.coverTrack,
            fallbackSeed = playlist.name,
            shape = shape,
            largePlaceholder = largePlaceholder,
            badgeLabel = null,
            contentDescription = contentDescription,
            modifier = modifier,
        )
    }
}
