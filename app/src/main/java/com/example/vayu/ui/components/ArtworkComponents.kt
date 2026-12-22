package com.example.vayu.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.model.AlbumSummary
import com.example.vayu.core.model.Playlist
import com.example.vayu.core.model.Track
import com.example.vayu.playback.CollageArtworkRequest
import com.example.vayu.playback.TrackArtworkRequest
import com.example.vayu.ui.navigation.SharedCoverMemoryKeyRegistry
import java.io.File
import kotlin.math.abs

private const val LIST_ARTWORK_CROSSFADE_MS = 150

@Composable
fun GeneratedArtworkPlaceholder(
    seedText: String,
    badgeLabel: String? = null,
    large: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val bucket = abs(seedText.hashCode()) % 3

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val bgColor = when (bucket) {
                    0 -> colors.accentContainer
                    1 -> colors.secondarySurface
                    else -> colors.accent.copy(alpha = 0.22f)
                }
                drawRect(bgColor)
            },
        contentAlignment = Alignment.Center,
    ) {
        if (large) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                VayuTintedIcon(
                    imageVector = VayuIcons.Tracks,
                    contentDescription = null,
                    tint = { colors.primaryText.copy(alpha = 0.6f) },
                    modifier = Modifier.size(56.dp),
                )
                if (!badgeLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    VayuColorText(
                        text = badgeLabel,
                        style = typography.supportingLabel,
                        fontWeight = FontWeight.SemiBold,
                        color = { colors.primaryText.copy(alpha = 0.7f) },
                    )
                }
            }
        } else {
            VayuTintedIcon(
                imageVector = VayuIcons.Tracks,
                contentDescription = null,
                tint = { colors.primaryText.copy(alpha = 0.55f) },
                modifier = Modifier.size(22.dp),
            )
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
    maxDimensionPx: Int = if (largePlaceholder) {
        TrackArtworkRequest.FULL_ART_DIM_PX
    } else {
        TrackArtworkRequest.THUMBNAIL_DIM_PX
    },
    modifier: Modifier = Modifier,
    sharedCoverKey: String? = null,
) {
    val colors = VayuThemeTokens.colors
    val context = LocalContext.current
    val reducedMotion = VayuThemeTokens.motion.reducedMotion

    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind { drawRect(colors.secondarySurface) },
        contentAlignment = Alignment.Center,
    ) {
        GeneratedArtworkPlaceholder(
            seedText = fallbackSeed,
            badgeLabel = badgeLabel,
            large = largePlaceholder,
        )
        if (track != null) {
            val contentSignature = "${track.mediaStoreId}_${track.dateModifiedSec}"
            val placeholderKey = remember(sharedCoverKey, contentSignature) {
                SharedCoverMemoryKeyRegistry.get(sharedCoverKey, contentSignature)
            }
            val imageRequest = remember(
                context,
                track.mediaStoreId,
                track.dateModifiedSec,
                track.albumArtUri,
                track.contentUri,
                track.format,
                maxDimensionPx,
                placeholderKey,
            ) {
                val data = TrackArtworkRequest(
                    mediaStoreId = track.mediaStoreId,
                    dateModifiedSec = track.dateModifiedSec,
                    albumArtUri = track.albumArtUri,
                    contentUri = track.contentUri,
                    format = track.format,
                    relativePath = track.relativePath,
                    displayName = track.displayName,
                    maxDimensionPx = maxDimensionPx,
                )
                ImageRequest.Builder(context)
                    .data(data)
                    .size(maxDimensionPx)
                    .placeholderMemoryCacheKey(placeholderKey)
                    .crossfade(if (reducedMotion || placeholderKey != null) 0 else LIST_ARTWORK_CROSSFADE_MS)
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onSuccess = if (sharedCoverKey != null) {
                    { state ->
                        SharedCoverMemoryKeyRegistry.put(
                            sharedKey = sharedCoverKey,
                            contentSignature = contentSignature,
                            memoryCacheKey = state.result.memoryCacheKey,
                        )
                    }
                } else {
                    null
                },
                modifier = Modifier.fillMaxSize(),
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
    maxDimensionPx: Int = if (largePlaceholder) 512 else TrackArtworkRequest.THUMBNAIL_DIM_PX,
    modifier: Modifier = Modifier,
    sharedCoverKey: String? = null,
) {
    val customPath = playlist.customCoverPath
    val customFile = remember(customPath) {
        customPath?.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
    }
    val playlistSignature = "playlist_${playlist.id}_${playlist.updatedAtMs}"

    if (customFile != null) {
        val colors = VayuThemeTokens.colors
        val context = LocalContext.current
        val reducedMotion = VayuThemeTokens.motion.reducedMotion
        var customLoadFailed by remember(customFile.absolutePath) { mutableStateOf(false) }

        if (customLoadFailed) {
            GroupCollageArtworkBox(
                groupKey = "playlist_${playlist.id}",
                tracks = playlist.coverTracks.ifEmpty { listOfNotNull(playlist.coverTrack) },
                fallbackSeed = playlist.name,
                shape = shape,
                largePlaceholder = largePlaceholder,
                contentDescription = contentDescription,
                maxDimensionPx = maxDimensionPx,
                modifier = modifier,
                sharedCoverKey = sharedCoverKey,
                sharedSignatureOverride = playlistSignature,
            )
        } else {
            val fileRequest = remember(context, customFile.absolutePath, maxDimensionPx, reducedMotion) {
                ImageRequest.Builder(context)
                    .data(customFile)
                    .size(maxDimensionPx)
                    .crossfade(if (reducedMotion) 0 else LIST_ARTWORK_CROSSFADE_MS)
                    .build()
            }
            Box(
                modifier = modifier
                    .clip(shape)
                    .drawBehind { drawRect(colors.secondarySurface) },
                contentAlignment = Alignment.Center,
            ) {
                GeneratedArtworkPlaceholder(
                    seedText = playlist.name,
                    badgeLabel = null,
                    large = largePlaceholder,
                )
                AsyncImage(
                    model = fileRequest,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    onSuccess = if (sharedCoverKey != null) {
                        { state ->
                            SharedCoverMemoryKeyRegistry.put(
                                sharedKey = sharedCoverKey,
                                contentSignature = playlistSignature,
                                memoryCacheKey = state.result.memoryCacheKey,
                            )
                        }
                    } else {
                        null
                    },
                    onError = { customLoadFailed = true },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    } else {
        GroupCollageArtworkBox(
            groupKey = "playlist_${playlist.id}",
            tracks = playlist.coverTracks.ifEmpty { listOfNotNull(playlist.coverTrack) },
            fallbackSeed = playlist.name,
            shape = shape,
            largePlaceholder = largePlaceholder,
            contentDescription = contentDescription,
            maxDimensionPx = maxDimensionPx,
            modifier = modifier,
            sharedCoverKey = sharedCoverKey,
            sharedSignatureOverride = playlistSignature,
        )
    }
}

@Composable
fun AlbumArtworkBox(
    album: AlbumSummary,
    shape: Shape,
    largePlaceholder: Boolean = true,
    contentDescription: String? = null,
    maxDimensionPx: Int = TrackArtworkRequest.ALBUM_CARD_DIM_PX,
    modifier: Modifier = Modifier,
    sharedCoverKey: String? = null,
) {
    val distinctAlbumIds = remember(album.albumKey, album.coverTracks) {
        album.coverTracks.map { it.albumId }.filter { it > 0L }.distinct()
    }
    var fallbackToCollage by remember(album.albumKey, album.representativeTrack.mediaStoreId) {
        mutableStateOf(false)
    }
    val repTrack = album.representativeTrack
    val sharedSignature = "${repTrack.mediaStoreId}_${repTrack.dateModifiedSec}"

    if (distinctAlbumIds.size == 1 && repTrack.albumId > 0L && !fallbackToCollage) {
        val colors = VayuThemeTokens.colors
        val context = LocalContext.current
        val reducedMotion = VayuThemeTokens.motion.reducedMotion
        val imageRequest = remember(
            context,
            repTrack.mediaStoreId,
            repTrack.dateModifiedSec,
            repTrack.albumArtUri,
            repTrack.contentUri,
            repTrack.format,
            maxDimensionPx,
            reducedMotion,
        ) {
            val data = TrackArtworkRequest(
                mediaStoreId = repTrack.mediaStoreId,
                dateModifiedSec = repTrack.dateModifiedSec,
                albumArtUri = repTrack.albumArtUri,
                contentUri = repTrack.contentUri,
                format = repTrack.format,
                relativePath = repTrack.relativePath,
                displayName = repTrack.displayName,
                maxDimensionPx = maxDimensionPx,
            )
            ImageRequest.Builder(context)
                .data(data)
                .size(maxDimensionPx)
                .crossfade(if (reducedMotion) 0 else LIST_ARTWORK_CROSSFADE_MS)
                .build()
        }
        Box(
            modifier = modifier
                .clip(shape)
                .drawBehind { drawRect(colors.secondarySurface) },
            contentAlignment = Alignment.Center,
        ) {
            GeneratedArtworkPlaceholder(
                seedText = album.title + album.artist,
                badgeLabel = repTrack.format.label,
                large = largePlaceholder,
            )
            AsyncImage(
                model = imageRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onSuccess = if (sharedCoverKey != null) {
                    { state ->
                        SharedCoverMemoryKeyRegistry.put(
                            sharedKey = sharedCoverKey,
                            contentSignature = sharedSignature,
                            memoryCacheKey = state.result.memoryCacheKey,
                        )
                    }
                } else {
                    null
                },
                onError = { fallbackToCollage = true },
                modifier = Modifier.fillMaxSize(),
            )
        }
    } else {
        GroupCollageArtworkBox(
            groupKey = "album_${album.albumKey}",
            tracks = album.coverTracks.ifEmpty { listOf(repTrack) },
            fallbackSeed = album.title + album.artist,
            shape = shape,
            largePlaceholder = largePlaceholder,
            contentDescription = contentDescription,
            maxDimensionPx = maxDimensionPx,
            modifier = modifier,
            sharedCoverKey = sharedCoverKey,
            sharedSignatureOverride = sharedSignature,
        )
    }
}

@Composable
fun GroupCollageArtworkBox(
    groupKey: String,
    tracks: List<Track>,
    fallbackSeed: String,
    shape: Shape,
    largePlaceholder: Boolean = false,
    contentDescription: String? = null,
    maxDimensionPx: Int = TrackArtworkRequest.ALBUM_CARD_DIM_PX,
    modifier: Modifier = Modifier,
    sharedCoverKey: String? = null,
    sharedSignatureOverride: String? = null,
) {
    val colors = VayuThemeTokens.colors
    val context = LocalContext.current
    val reducedMotion = VayuThemeTokens.motion.reducedMotion
    Box(
        modifier = modifier
            .clip(shape)
            .drawBehind { drawRect(colors.secondarySurface) },
        contentAlignment = Alignment.Center,
    ) {
        GeneratedArtworkPlaceholder(
            seedText = fallbackSeed,
            badgeLabel = null,
            large = largePlaceholder,
        )
        if (tracks.isNotEmpty()) {
            val sharedSignature = sharedSignatureOverride ?: groupKey
            val imageRequest = remember(context, groupKey, tracks, maxDimensionPx, reducedMotion) {
                ImageRequest.Builder(context)
                    .data(CollageArtworkRequest(groupKey = groupKey, tracks = tracks))
                    .size(maxDimensionPx)
                    .crossfade(if (reducedMotion) 0 else LIST_ARTWORK_CROSSFADE_MS)
                    .build()
            }
            AsyncImage(
                model = imageRequest,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onSuccess = if (sharedCoverKey != null) {
                    { state ->
                        SharedCoverMemoryKeyRegistry.put(
                            sharedKey = sharedCoverKey,
                            contentSignature = sharedSignature,
                            memoryCacheKey = state.result.memoryCacheKey,
                        )
                    }
                } else {
                    null
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
