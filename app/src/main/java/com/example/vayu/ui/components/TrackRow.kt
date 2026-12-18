@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.example.vayu.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.vayu.core.designsystem.LocalShowFormatBadge
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuMeshBackground
import com.example.vayu.core.designsystem.VayuTheme
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.resolveCoverShape
import com.example.vayu.core.designsystem.vayuSurface
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.AudioInfoFormatter
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.core.palette.CoverPalette
import com.example.vayu.core.palette.CoverPixels
import com.example.vayu.playback.TrackArtworkRequest
import com.example.vayu.ui.player.formatTime

sealed interface TrackRowLeading {
    data object Cover : TrackRowLeading
    data class Number(val number: Int?) : TrackRowLeading
}

internal sealed interface ResolvedTrackRowLeading {
    data object Cover : ResolvedTrackRowLeading
    data object PlayingIndicator : ResolvedTrackRowLeading
    data class TrackNumber(val label: String) : ResolvedTrackRowLeading
}

internal fun resolveTrackRowLeading(
    leading: TrackRowLeading,
    isCurrentTrack: Boolean,
): ResolvedTrackRowLeading = when (leading) {
    TrackRowLeading.Cover -> ResolvedTrackRowLeading.Cover
    is TrackRowLeading.Number -> {
        val number = leading.number
        if (number == null || number <= 0) {
            ResolvedTrackRowLeading.Cover
        } else if (isCurrentTrack) {
            ResolvedTrackRowLeading.PlayingIndicator
        } else {
            ResolvedTrackRowLeading.TrackNumber(number.toString())
        }
    }
}

internal fun shouldShowFlacBadge(track: Track): Boolean =
    track.format == AudioFormat.FLAC || track.verifiedCodec.equals("FLAC", ignoreCase = true)

@Composable
fun TrackRow(
    track: Track,
    isCurrentTrack: Boolean = false,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: TrackRowLeading = TrackRowLeading.Cover,
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    isPlaying: Boolean = false,
    onTogglePlayPause: (() -> Unit)? = null,
    showDuration: Boolean = true,
    showFormatBadge: Boolean = LocalShowFormatBadge.current,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val listDensity = VayuThemeTokens.listDensity
    val coverShape = resolveCoverShape(VayuThemeTokens.coverShape, shapes.thumbnail)

    val isLargeFontScale = LocalDensity.current.fontScale >= TRACK_ROW_LARGE_FONT_SCALE_THRESHOLD
    val titleMaxLines = if (isLargeFontScale) 2 else 1

    val fallbackSeed = remember(track.album, track.artist) { track.album + track.artist }
    val durationText = remember(track.durationMs) { formatTime(track.durationMs) }

    val titleStyle = remember(typography.trackTitle) {
        typography.trackTitle.copy(
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    val artistStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Normal,
        )
    }
    val badgeStyle = remember(typography.supportingLabel) {
        typography.supportingLabel.copy(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.05.em,
        )
    }
    val durationStyle = remember(typography.supportingLabel) {
        typography.supportingLabel.copy(
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Normal,
            fontFeatureSettings = "tnum",
        )
    }
    val trackNumberStyle = remember(typography.artistMetadata) {
        typography.artistMetadata.copy(
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            fontFeatureSettings = "tnum",
        )
    }
    val resolvedLeading = remember(leading, isCurrentTrack) {
        resolveTrackRowLeading(leading = leading, isCurrentTrack = isCurrentTrack)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = indication,
            onClick = onClick,
            onLongClick = onLongClick,
        )
    } else {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = indication,
            onClick = onClick,
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("track_row")
            .padding(horizontal = spacing.standard)
            .heightIn(min = listDensity.trackRowMinHeight)
            .pressScale(interactionSource)
            .clip(TrackRowShape)
            .drawBehind {
                if (isCurrentTrack || isSelected) {
                    drawRect(colors.glassSurface)
                    drawRect(colors.selectedFill)
                }
            }
            .then(clickModifier)
            .semantics(mergeDescendants = true) {
                if (selectionMode) {
                    selected = isSelected
                }
                if (isCurrentTrack) {
                    stateDescription = if (isPlaying) "Playing" else "Current track"
                }
            }
            .padding(
                start = spacing.compact,
                end = spacing.iconGap,
                top = listDensity.trackRowVerticalPadding,
                bottom = listDensity.trackRowVerticalPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (resolvedLeading) {
            ResolvedTrackRowLeading.Cover -> {
                TrackArtworkBox(
                    track = track,
                    fallbackSeed = fallbackSeed,
                    shape = coverShape,
                    badgeLabel = track.format.label,
                    maxDimensionPx = TrackArtworkRequest.THUMBNAIL_DIM_PX,
                    modifier = Modifier.size(listDensity.trackRowThumbnailSize),
                )
            }
            ResolvedTrackRowLeading.PlayingIndicator -> {
                Box(
                    modifier = Modifier
                        .size(listDensity.trackRowThumbnailSize)
                        .clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    VayuTintedIcon(
                        imageVector = VayuIcons.Play,
                        contentDescription = null,
                        tint = { colors.accentText },
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            is ResolvedTrackRowLeading.TrackNumber -> {
                Box(
                    modifier = Modifier
                        .size(listDensity.trackRowThumbnailSize)
                        .clearAndSetSemantics {},
                    contentAlignment = Alignment.Center,
                ) {
                    VayuColorText(
                        text = resolvedLeading.label,
                        style = trackNumberStyle,
                        color = { colors.secondaryText },
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(spacing.standard))

        Column(modifier = Modifier.weight(1f)) {
            VayuColorText(
                text = track.title,
                style = titleStyle,
                color = { if (isCurrentTrack) colors.accentText else colors.primaryText },
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            VayuColorText(
                text = track.artist,
                style = artistStyle,
                color = { colors.secondaryText },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isLargeFontScale && (showFormatBadge || showDuration)) {
                Spacer(modifier = Modifier.size(spacing.iconGap))
                TrackMetadataEndCluster(
                    track = track,
                    showFormatBadge = showFormatBadge,
                    showDuration = showDuration,
                    durationText = durationText,
                    badgeStyle = badgeStyle,
                    durationStyle = durationStyle,
                )
            }
        }

        if (!isLargeFontScale && (showFormatBadge || showDuration)) {
            Spacer(modifier = Modifier.width(spacing.compact))
            TrackMetadataEndCluster(
                track = track,
                showFormatBadge = showFormatBadge,
                showDuration = showDuration,
                durationText = durationText,
                badgeStyle = badgeStyle,
                durationStyle = durationStyle,
            )
        }

        Spacer(modifier = Modifier.width(spacing.iconGap))

        if (selectionMode) {
            val checkInteractionSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(spacing.minTouchTarget)
                    .toggleable(
                        value = isSelected,
                        onValueChange = { onClick() },
                        role = Role.Checkbox,
                        interactionSource = checkInteractionSource,
                        indication = null,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .drawBehind {
                            if (isSelected) {
                                drawCircle(colors.accent)
                            } else {
                                drawCircle(
                                    color = colors.secondaryText,
                                    style = Stroke(width = 1.5.dp.toPx()),
                                )
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        VayuTintedIcon(
                            imageVector = VayuIcons.Check,
                            contentDescription = "Selected",
                            tint = { colors.onAccent },
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        } else if (isCurrentTrack && onTogglePlayPause != null) {
            IconButton(
                onClick = onTogglePlayPause,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.Unspecified,
                    disabledContainerColor = Color.Transparent,
                    disabledContentColor = Color.Unspecified,
                ),
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                VayuTintedIcon(
                    imageVector = if (isPlaying) VayuIcons.Pause else VayuIcons.Play,
                    contentDescription = if (isPlaying) "Pause ${track.title}" else "Play ${track.title}",
                    tint = { colors.accentText },
                    modifier = Modifier.size(20.dp),
                )
            }
        } else {
            IconButton(
                onClick = onMoreClick,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.Unspecified,
                    disabledContainerColor = Color.Transparent,
                    disabledContentColor = Color.Unspecified,
                ),
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                VayuTintedIcon(
                    imageVector = VayuIcons.More,
                    contentDescription = "Track options for ${track.title}",
                    tint = { colors.secondaryText },
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun TrackMetadataEndCluster(
    track: Track,
    showFormatBadge: Boolean,
    showDuration: Boolean,
    durationText: String,
    badgeStyle: androidx.compose.ui.text.TextStyle,
    durationStyle: androidx.compose.ui.text.TextStyle,
) {
    val colors = VayuThemeTokens.colors
    val spacing = VayuThemeTokens.spacing

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.compact),
    ) {
        if (showFormatBadge) {
            TrackFormatBadge(
                track = track,
                badgeStyle = badgeStyle,
            )
        }
        if (showDuration) {
            VayuColorText(
                text = durationText,
                style = durationStyle,
                color = { colors.secondaryText },
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun TrackFormatBadge(
    track: Track,
    modifier: Modifier = Modifier,
    badgeStyle: androidx.compose.ui.text.TextStyle = VayuThemeTokens.typography.supportingLabel.copy(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.05.em,
    ),
) {
    val colors = VayuThemeTokens.colors
    val badgeText = AudioInfoFormatter.formatTrackRowBadge(track.format, track.bitDepth)
    val isHiRes = AudioInfoFormatter.isHiRes(track.format, track.bitDepth, track.sampleRateHz)
    Box(
        modifier = modifier
            .vayuSurface(
                shape = CircleShape,
                isSelected = isHiRes,
                selectedBorder = false,
                showBorder = !isHiRes,
            )
            .padding(horizontal = 8.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        VayuColorText(
            text = badgeText,
            style = badgeStyle,
            color = { if (isHiRes) colors.accentText else colors.secondaryText },
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun TrackThumbnail(
    track: Track,
    size: Dp,
    cornerShape: Shape,
    modifier: Modifier = Modifier,
    sharedCoverKey: String? = null,
) {
    TrackArtworkBox(
        track = track,
        fallbackSeed = track.album + track.artist,
        shape = cornerShape,
        badgeLabel = track.format.label,
        modifier = modifier.size(size),
        sharedCoverKey = sharedCoverKey,
    )
}

private val TRACK_ROW_MIN_HEIGHT = 60.dp
private val TRACK_ROW_THUMBNAIL_SIZE = 44.dp
private val TrackRowShape = RoundedCornerShape(14.dp)
private const val TRACK_ROW_LARGE_FONT_SCALE_THRESHOLD = 1.5f

// --- Previews ---

private fun previewSampleTrack(
    id: Long = 1L,
    title: String = "Clair de Lune",
    artist: String = "Claude Debussy",
    format: AudioFormat = AudioFormat.FLAC,
): Track = Track(
    mediaStoreId = id,
    contentUri = "content://media/external/audio/media/$id",
    title = title,
    artist = artist,
    artistId = id,
    album = "Suite bergamasque",
    albumId = 0L, // renders clean generated placeholder in preview
    albumArtist = null,
    genre = "Classical",
    trackNumber = id.toInt(),
    year = 2021,
    durationMs = 285_000L,
    sizeBytes = 32_000_000L,
    mimeType = if (format == AudioFormat.FLAC) "audio/flac" else "audio/mpeg",
    format = format,
    displayName = "track_$id.${format.label.lowercase()}",
    relativePath = "Music/Classical/",
    dateAddedSec = 1_700_000_000L,
    dateModifiedSec = 1_700_000_000L,
    isTagFallbackChecked = true,
)

private fun previewMeshPalette(appearance: CoverAppearance): CoverPalette {
    val pixels = IntArray(16) { index ->
        when (index) {
            0, 1, 4, 5 -> 0xFFC26A27.toInt()
            2, 3, 6, 7 -> 0xFF3E6C96.toInt()
            8, 9, 12, 13 -> 0xFF7B3B48.toInt()
            else -> 0xFF285E58.toInt()
        }
    }
    return CoverPalette.extract(CoverPixels(4, 4, pixels), appearance)
}

@Composable
private fun TrackRowPreviewHost(
    themeMode: ThemeMode,
    dynamicArtworkEnabled: Boolean,
    useMeshBackdrop: Boolean,
) {
    val appearance = if (themeMode == ThemeMode.DARK) CoverAppearance.DARK else CoverAppearance.LIGHT
    val palette = if (dynamicArtworkEnabled) previewMeshPalette(appearance) else null
    VayuTheme(
        themeMode = themeMode,
        dynamicPalette = palette,
        dynamicArtworkEnabled = dynamicArtworkEnabled,
    ) {
        val colors = VayuThemeTokens.colors
        Box(modifier = Modifier.fillMaxWidth()) {
            if (useMeshBackdrop && palette != null) {
                VayuMeshBackground(
                    isDynamicMeshActive = true,
                    isDarkAppearance = themeMode == ThemeMode.DARK,
                    dynamicArtworkEnabled = true,
                    isBedsideVisible = false,
                    modifier = Modifier.matchParentSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(colors.background),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TrackRow(
                    track = previewSampleTrack(id = 1L, format = AudioFormat.MP3),
                    onClick = {},
                    onMoreClick = {},
                )
                TrackRow(
                    track = previewSampleTrack(
                        id = 2L,
                        title = "Reverie in Warm Amber Light (Extended 24-bit Master Recording)",
                        artist = "Anoushka Shankar & London Chamber Orchestra",
                        format = AudioFormat.FLAC,
                    ),
                    isCurrentTrack = true,
                    isPlaying = true,
                    onTogglePlayPause = {},
                    onClick = {},
                    onMoreClick = {},
                )
                TrackRow(
                    track = previewSampleTrack(id = 3L, title = "Selected Item", format = AudioFormat.FLAC),
                    selectionMode = true,
                    isSelected = true,
                    onClick = {},
                    onMoreClick = {},
                )
                TrackRow(
                    track = previewSampleTrack(id = 4L, title = "Unselected Item", format = AudioFormat.OPUS),
                    selectionMode = true,
                    isSelected = false,
                    onClick = {},
                    onMoreClick = {},
                )
            }
        }
    }
}

@Preview(name = "TrackRow - Default Light", showBackground = true, widthDp = 412)
@Composable
private fun TrackRowDefaultLightPreview() {
    TrackRowPreviewHost(
        themeMode = ThemeMode.LIGHT,
        dynamicArtworkEnabled = false,
        useMeshBackdrop = false,
    )
}

@Preview(name = "TrackRow - Default Dark", showBackground = true, widthDp = 412)
@Composable
private fun TrackRowDefaultDarkPreview() {
    TrackRowPreviewHost(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = false,
        useMeshBackdrop = false,
    )
}

@Preview(name = "TrackRow - Dynamic Light Mesh", showBackground = true, widthDp = 412)
@Composable
private fun TrackRowDynamicLightMeshPreview() {
    TrackRowPreviewHost(
        themeMode = ThemeMode.LIGHT,
        dynamicArtworkEnabled = true,
        useMeshBackdrop = true,
    )
}

@Preview(name = "TrackRow - Dynamic Dark Mesh", showBackground = true, widthDp = 412)
@Composable
private fun TrackRowDynamicDarkMeshPreview() {
    TrackRowPreviewHost(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = true,
        useMeshBackdrop = true,
    )
}

@Preview(name = "TrackRow - 200% Font Scale", showBackground = true, widthDp = 412, fontScale = 2.0f)
@Composable
private fun TrackRowLargeFontPreview() {
    TrackRowPreviewHost(
        themeMode = ThemeMode.DARK,
        dynamicArtworkEnabled = true,
        useMeshBackdrop = true,
    )
}
