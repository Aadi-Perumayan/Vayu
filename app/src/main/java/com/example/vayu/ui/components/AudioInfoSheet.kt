package com.example.vayu.ui.components

import android.text.format.Formatter
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.AudioInfoFormatter
import com.example.vayu.core.model.TechnicalAudioInfo
import com.example.vayu.core.model.Track
import com.example.vayu.ui.player.formatTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioInfoSheet(
    track: Track,
    initialInfo: TechnicalAudioInfo?,
    onLoadTechnicalInfo: suspend (Track) -> TechnicalAudioInfo,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var technicalInfo by remember(track.mediaStoreId, track.contentUri) {
        mutableStateOf(initialInfo)
    }

    LaunchedEffect(track.mediaStoreId, track.contentUri) {
        technicalInfo = runCatching { onLoadTechnicalInfo(track) }.getOrNull() ?: technicalInfo
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = shapes.bottomSheet,
        containerColor = colors.primarySurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.largeSection),
        ) {
            Text(
                text = "Audio information",
                style = typography.sectionHeading,
                color = colors.primaryText,
            )
            Spacer(modifier = Modifier.height(spacing.compact))
            Text(
                text = track.title,
                style = typography.trackTitle,
                color = colors.secondaryText,
            )
            Spacer(modifier = Modifier.height(spacing.component))

            AudioInfoRow(
                label = "Codec",
                value = AudioInfoFormatter.formatCodecForSheet(track.format, technicalInfo),
            )
            AudioInfoRow(
                label = "Container",
                value = AudioInfoFormatter.formatContainer(track.format, technicalInfo),
            )
            AudioInfoRow(
                label = "Bit depth",
                value = AudioInfoFormatter.formatBitDepth(
                    bitDepth = technicalInfo?.bitDepth,
                    codec = technicalInfo?.codec,
                ),
            )
            AudioInfoRow(
                label = "Sample rate",
                value = AudioInfoFormatter.formatSampleRate(technicalInfo?.sampleRateHz),
            )
            AudioInfoRow(
                label = "Channels",
                value = AudioInfoFormatter.formatChannels(technicalInfo?.channels),
            )
            AudioInfoRow(
                label = "Bitrate",
                value = AudioInfoFormatter.formatBitrate(technicalInfo?.bitrateBps),
            )
            AudioInfoRow(
                label = "Duration",
                value = if (track.durationMs > 0L) formatTime(track.durationMs) else "Unknown",
            )
            AudioInfoRow(
                label = "File size",
                value = if (track.sizeBytes > 0L) Formatter.formatFileSize(context, track.sizeBytes) else "Unknown",
            )
            AudioInfoRow(
                label = "File path",
                value = formatTrackFilePath(track),
            )
            technicalInfo?.outputRouteLabel?.let { route ->
                AudioInfoRow(
                    label = "Current output",
                    value = route,
                )
            }

            Spacer(modifier = Modifier.height(spacing.component))
            HorizontalDivider(color = colors.divider)
            Spacer(modifier = Modifier.height(spacing.component))

            Surface(
                shape = shapes.smallButton,
                color = colors.secondarySurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = SOURCE_VS_OUTPUT_NOTE,
                    style = typography.artistMetadata,
                    color = colors.secondaryText,
                    modifier = Modifier.padding(spacing.component),
                )
            }
        }
    }
}

@Composable
private fun AudioInfoRow(label: String, value: String) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Column(modifier = Modifier.padding(vertical = spacing.compact)) {
        Text(
            text = label,
            style = typography.supportingLabel,
            color = colors.secondaryText,
        )
        Text(
            text = value,
            style = typography.body,
            color = colors.primaryText,
        )
    }
}

private fun formatTrackFilePath(track: Track): String {
    val rel = track.relativePath.trim()
    val name = track.displayName.trim()
    return when {
        rel.isNotEmpty() && name.isNotEmpty() -> {
            if (rel.endsWith("/")) "$rel$name" else "$rel/$name"
        }

        name.isNotEmpty() -> name
        rel.isNotEmpty() -> rel
        else -> "Unknown"
    }
}

private const val SOURCE_VS_OUTPUT_NOTE =
    "This shows the quality of the source file. What you hear also depends on your device, " +
        "the output (speaker, Bluetooth, USB) and system sound effects such as Samsung's " +
        "Dolby Atmos or UHQ upscaler, which Vayu cannot control."
