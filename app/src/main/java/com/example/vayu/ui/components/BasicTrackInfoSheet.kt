package com.example.vayu.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.text.format.DateFormat
import android.text.format.Formatter
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.vayuSurface
import com.example.vayu.core.model.AudioInfoFormatter
import com.example.vayu.core.model.Track
import com.example.vayu.data.repository.TrackLibraryDetails
import com.example.vayu.ui.player.formatTime
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BasicTrackInfoSheet(
    track: Track,
    libraryDetails: TrackLibraryDetails = TrackLibraryDetails(),
    onCopiedPath: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    val resolvedTrack = libraryDetails.track ?: track
    val isScanningAudio = !resolvedTrack.audioInfoChecked
    val isHiRes = AudioInfoFormatter.isHiRes(
        format = resolvedTrack.format,
        bitDepth = resolvedTrack.bitDepth,
        sampleRateHz = resolvedTrack.sampleRateHz,
    )

    val fullPath = remember(resolvedTrack.relativePath, resolvedTrack.displayName) {
        val folder = resolvedTrack.relativePath.trimEnd('/')
        when {
            folder.isNotEmpty() && resolvedTrack.displayName.isNotEmpty() -> "$folder/${resolvedTrack.displayName}"
            resolvedTrack.displayName.isNotEmpty() -> resolvedTrack.displayName
            folder.isNotEmpty() -> folder
            else -> ""
        }
    }

    val tagRows = remember(resolvedTrack) {
        buildList {
            if (resolvedTrack.title.isNotBlank()) add("Title" to resolvedTrack.title)
            if (resolvedTrack.artist.isNotBlank()) add("Artist" to resolvedTrack.artist)
            if (resolvedTrack.album.isNotBlank()) add("Album" to resolvedTrack.album)
            resolvedTrack.albumArtist?.takeIf { it.isNotBlank() }?.let { add("Album artist" to it) }
            resolvedTrack.genre?.takeIf { it.isNotBlank() }?.let { add("Genre" to it) }
            if (resolvedTrack.year > 0) add("Year" to resolvedTrack.year.toString())
            if (resolvedTrack.trackNumber > 0) add("Track number" to resolvedTrack.trackNumber.toString())
        }
    }

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = "Track details",
        scrollable = false,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
        ) {
            Text(
                text = "Track details",
                style = typography.sectionHeading,
                color = colors.primaryText,
                modifier = Modifier
                    .padding(horizontal = spacing.screenHorizontal)
                    .padding(bottom = spacing.standard)
                    .semantics { heading() },
            )

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(
                    start = spacing.screenHorizontal,
                    end = spacing.screenHorizontal,
                    bottom = spacing.component,
                ),
                verticalArrangement = Arrangement.spacedBy(spacing.standard),
            ) {
                item(key = "file", contentType = "details_card") {
                    TrackDetailsCard(heading = "File") {
                        TrackDetailRow(
                            label = "File name",
                            value = resolvedTrack.displayName.ifBlank { "Unknown" },
                        )
                        TrackDetailRow(
                            label = "Folder path",
                            value = resolvedTrack.relativePath.ifBlank { "Device storage root" },
                        )
                        TrackDetailRow(
                            label = "Size",
                            value = if (resolvedTrack.sizeBytes > 0L) {
                                Formatter.formatFileSize(context, resolvedTrack.sizeBytes)
                            } else {
                                "Unknown"
                            },
                        )
                        TrackDetailRow(
                            label = "Container / format",
                            value = AudioInfoFormatter.formatContainer(resolvedTrack.format, null),
                        )
                        TrackDetailRow(
                            label = "Date modified",
                            value = formatUnixSeconds(context, resolvedTrack.dateModifiedSec),
                        )
                        if (fullPath.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(spacing.compact))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                val copyInteraction = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(shapes.smallButton)
                                        .vayuSurface(
                                            shape = shapes.smallButton,
                                            isFloatingOrControl = true,
                                        )
                                        .pressScale(copyInteraction)
                                        .clickable(
                                            interactionSource = copyInteraction,
                                            indication = LocalIndication.current,
                                            role = Role.Button,
                                        ) {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            clipboard?.setPrimaryClip(ClipData.newPlainText("File path", fullPath))
                                            onCopiedPath()
                                        }
                                        .padding(horizontal = spacing.component, vertical = spacing.compact)
                                        .semantics { contentDescription = "Copy path" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Copy path",
                                        style = typography.supportingLabel.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.accentText,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "audio", contentType = "details_card") {
                    TrackDetailsCard(
                        heading = "Audio",
                        trailingBadge = if (isHiRes) "Hi-res" else null,
                    ) {
                        TrackDetailRow(
                            label = "Codec / format",
                            value = resolvedTrack.verifiedCodec?.takeIf { it.isNotBlank() }
                                ?: AudioInfoFormatter.formatCodecForSheet(resolvedTrack.format, null),
                        )
                        TrackDetailRow(
                            label = "Sample rate",
                            value = when {
                                resolvedTrack.sampleRateHz != null && resolvedTrack.sampleRateHz > 0 ->
                                    AudioInfoFormatter.formatSampleRate(resolvedTrack.sampleRateHz)
                                isScanningAudio -> "Scanning\u2026"
                                else -> "Unknown"
                            },
                        )
                        TrackDetailRow(
                            label = "Bit depth",
                            value = when {
                                resolvedTrack.bitDepth != null && resolvedTrack.bitDepth > 0 ->
                                    "${resolvedTrack.bitDepth}-bit"
                                isScanningAudio && AudioInfoFormatter.isLosslessFormat(resolvedTrack.format) ->
                                    "Scanning\u2026"
                                else -> "Unknown"
                            },
                        )
                        TrackDetailRow(
                            label = "Bitrate",
                            value = when {
                                resolvedTrack.bitrateBps != null && resolvedTrack.bitrateBps > 0 ->
                                    AudioInfoFormatter.formatBitrate(resolvedTrack.bitrateBps)
                                isScanningAudio -> "Scanning\u2026"
                                else -> "Unknown"
                            },
                        )
                        TrackDetailRow(
                            label = "Duration",
                            value = if (resolvedTrack.durationMs > 0L) formatTime(resolvedTrack.durationMs) else "Unknown",
                        )
                    }
                }

                if (tagRows.isNotEmpty()) {
                    item(key = "tags", contentType = "details_card") {
                        TrackDetailsCard(heading = "Tags") {
                            tagRows.forEach { (label, value) ->
                                TrackDetailRow(label = label, value = value)
                            }
                        }
                    }
                }

                item(key = "library", contentType = "details_card") {
                    TrackDetailsCard(heading = "Library") {
                        TrackDetailRow(
                            label = "Date added",
                            value = formatUnixSeconds(context, resolvedTrack.dateAddedSec),
                        )
                        TrackDetailRow(
                            label = "Counted plays",
                            value = libraryDetails.countedPlays.toString(),
                        )
                        TrackDetailRow(
                            label = "Last played",
                            value = libraryDetails.lastPlayedAtMs?.let { formatTimestampMs(context, it) } ?: "Never",
                        )
                        TrackDetailRow(
                            label = "Favourite",
                            value = if (libraryDetails.isFavorite) "Yes" else "No",
                        )
                        TrackDetailRow(
                            label = "Playlists",
                            value = libraryDetails.playlistCount.toString(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackDetailsCard(
    heading: String,
    trailingBadge: String? = null,
    content: @Composable () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vayuSurface(shape = shapes.card)
            .padding(spacing.component),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = spacing.compact),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = heading,
                style = typography.supportingLabel.copy(fontWeight = FontWeight.SemiBold),
                color = colors.secondaryText,
                modifier = Modifier.semantics { heading() },
            )
            if (trailingBadge != null) {
                Box(
                    modifier = Modifier
                        .vayuSurface(
                            shape = shapes.smallCard,
                            isSelected = true,
                            selectedBorder = true,
                        )
                        .padding(horizontal = spacing.compact, vertical = 2.dp),
                ) {
                    Text(
                        text = trailingBadge,
                        style = typography.supportingLabel.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accentText,
                    )
                }
            }
        }
        content()
    }
}

@Composable
private fun TrackDetailRow(
    label: String,
    value: String,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = typography.supportingLabel,
            color = colors.secondaryText,
            modifier = Modifier.width(120.dp),
        )
        Spacer(modifier = Modifier.width(spacing.standard))
        Text(
            text = value,
            style = typography.body,
            color = colors.primaryText,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}

private fun formatUnixSeconds(context: Context, seconds: Long): String {
    if (seconds <= 0L) return "Unknown"
    return formatTimestampMs(context, seconds * 1000L)
}

private fun formatTimestampMs(context: Context, timestampMs: Long): String {
    if (timestampMs <= 0L) return "Unknown"
    val date = Date(timestampMs)
    val dateStr = DateFormat.getMediumDateFormat(context).format(date)
    val timeStr = DateFormat.getTimeFormat(context).format(date)
    return "$dateStr, $timeStr"
}
