package com.example.vayu.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.EqualizerDeviceCapabilities
import com.example.vayu.core.model.EqualizerMapper
import com.example.vayu.core.model.EqualizerPresetType
import com.example.vayu.core.model.EqualizerSettingsState
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerSheet(
    settings: EqualizerSettingsState,
    capabilities: EqualizerDeviceCapabilities,
    onSheetVisibilityChanged: (Boolean) -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onBandLevelChanged: (bandIndex: Int, levelMb: Int) -> Unit,
    onSelectFlat: () -> Unit,
    onSelectBuiltInPreset: (Int) -> Unit,
    onSelectSavedPreset: (String) -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onReset: () -> Unit,
    onBassBoostChanged: (Int) -> Unit,
    onVirtualizerChanged: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    DisposableEffect(Unit) {
        onSheetVisibilityChanged(true)
        onDispose {
            onSheetVisibilityChanged(false)
        }
    }

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }

    VayuModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.largeSection),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Equalizer,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(spacing.compact))
                Text(
                    text = "Equalizer",
                    style = typography.sectionHeading,
                    color = colors.primaryText,
                    modifier = Modifier.weight(1f),
                )
                if (capabilities.isAvailable) {
                    IconButton(
                        onClick = onReset,
                        modifier = Modifier.size(spacing.minTouchTarget),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset equalizer to flat",
                            tint = colors.secondaryText,
                        )
                    }
                    Switch(
                        checked = settings.enabled,
                        onCheckedChange = onToggleEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onAccent,
                            checkedTrackColor = colors.accent,
                            uncheckedThumbColor = colors.secondaryText,
                            uncheckedTrackColor = colors.secondarySurface,
                            uncheckedBorderColor = colors.divider,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.standard))

            if (!capabilities.isAvailable || capabilities.bands.isEmpty()) {
                Surface(
                    shape = shapes.card,
                    color = colors.secondarySurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(spacing.component)) {
                        Text(
                            text = capabilities.unavailableMessage ?: "Equalizer unavailable on this device/output",
                            style = typography.trackTitle,
                            color = colors.primaryText,
                        )
                        Spacer(modifier = Modifier.height(spacing.iconGap))
                        Text(
                            text = "Start playback or switch to a supported output route to inspect and adjust equalizer bands.",
                            style = typography.artistMetadata,
                            color = colors.secondaryText,
                        )
                    }
                }
            } else {
                val mappedBands = remember(
                    settings.bandLevelsMb,
                    capabilities.bands.size,
                    capabilities.minLevelMb,
                    capabilities.maxLevelMb,
                ) {
                    EqualizerMapper.mapSavedBandsToDevice(
                        savedLevelsMb = settings.bandLevelsMb,
                        bandCount = capabilities.bands.size,
                        minMb = capabilities.minLevelMb,
                        maxMb = capabilities.maxLevelMb,
                    )
                }

                // Presets bar: Flat, Custom, Saved Custom Presets, Device Built-in Presets, + Save
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PresetChip(
                        label = "Flat",
                        selected = settings.presetSelection.type == EqualizerPresetType.FLAT,
                        onClick = onSelectFlat,
                    )

                    if (settings.presetSelection.type == EqualizerPresetType.CUSTOM_UNSAVED) {
                        PresetChip(
                            label = "Custom",
                            selected = true,
                            onClick = {},
                        )
                    }

                    settings.customPresets.forEach { preset ->
                        SavedCustomPresetChip(
                            name = preset.name,
                            selected = settings.presetSelection.type == EqualizerPresetType.SAVED_CUSTOM &&
                                settings.presetSelection.savedCustomId == preset.id,
                            onClick = { onSelectSavedPreset(preset.id) },
                            onDelete = { onDeleteCustomPreset(preset.id) },
                        )
                    }

                    capabilities.builtInPresets.forEach { builtIn ->
                        PresetChip(
                            label = builtIn.name,
                            selected = settings.presetSelection.type == EqualizerPresetType.BUILT_IN &&
                                settings.presetSelection.builtInIndex == builtIn.index,
                            onClick = { onSelectBuiltInPreset(builtIn.index) },
                        )
                    }

                    Surface(
                        onClick = {
                            presetNameInput = ""
                            showSaveDialog = true
                        },
                        shape = shapes.pill,
                        color = colors.secondarySurface,
                        modifier = Modifier.heightIn(min = 40.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = spacing.standard, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Save preset",
                                style = typography.supportingLabel,
                                color = colors.primaryText,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.component))

                // Band range caption
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${capabilities.bands.size} bands",
                        style = typography.supportingLabel,
                        color = colors.secondaryText,
                    )
                    Text(
                        text = "${EqualizerMapper.formatMillibelsAsDb(capabilities.minLevelMb)} to ${EqualizerMapper.formatMillibelsAsDb(capabilities.maxLevelMb)}",
                        style = typography.supportingLabel.copy(fontFeatureSettings = "tnum"),
                        color = colors.secondaryText,
                    )
                }

                Spacer(modifier = Modifier.height(spacing.compact))

                // Vertical band sliders (scroll horizontally if device has > 6 bands so touch targets stay >= 48dp)
                val needsHorizontalBandScroll = capabilities.bands.size > 6
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (needsHorizontalBandScroll) {
                                Modifier.horizontalScroll(rememberScrollState())
                            } else {
                                Modifier
                            },
                        ),
                    horizontalArrangement = if (needsHorizontalBandScroll) {
                        Arrangement.spacedBy(spacing.compact)
                    } else {
                        Arrangement.SpaceEvenly
                    },
                ) {
                    capabilities.bands.forEachIndexed { index, band ->
                        val levelMb = mappedBands.getOrElse(index) { 0 }
                        VerticalEqualizerBandSlider(
                            frequencyLabel = EqualizerMapper.formatFrequencyHz(band.centerFreqHz),
                            levelMb = levelMb,
                            minMb = capabilities.minLevelMb,
                            maxMb = capabilities.maxLevelMb,
                            active = settings.enabled,
                            onLevelChanged = { nextMb ->
                                onBandLevelChanged(band.index, nextMb)
                            },
                            modifier = if (needsHorizontalBandScroll) {
                                Modifier.width(56.dp)
                            } else {
                                Modifier.weight(1f)
                            },
                        )
                    }
                }

                if (capabilities.bassBoostSupported || capabilities.virtualizerSupported) {
                    Spacer(modifier = Modifier.height(spacing.component))
                    HorizontalDivider(color = colors.divider)
                    Spacer(modifier = Modifier.height(spacing.standard))

                    if (capabilities.bassBoostSupported) {
                        EffectStrengthSlider(
                            label = "Bass boost",
                            strength = settings.bassBoostStrength,
                            active = settings.enabled,
                            onValueChange = onBassBoostChanged,
                        )
                    }
                    if (capabilities.virtualizerSupported) {
                        EffectStrengthSlider(
                            label = "Virtualizer",
                            strength = settings.virtualizerStrength,
                            active = settings.enabled,
                            onValueChange = onVirtualizerChanged,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(spacing.component))

            Surface(
                shape = shapes.smallButton,
                color = colors.secondarySurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = SAMSUNG_EFFECTS_NOTE,
                    style = typography.artistMetadata,
                    color = colors.secondaryText,
                    modifier = Modifier.padding(spacing.component),
                )
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = colors.primarySurface,
            title = {
                Text(
                    text = "Save custom preset",
                    style = typography.sectionHeading,
                    color = colors.primaryText,
                )
            },
            text = {
                OutlinedTextField(
                    value = presetNameInput,
                    onValueChange = { if (it.length <= 40) presetNameInput = it },
                    label = { Text("Preset name") },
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
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = presetNameInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onSaveCustomPreset(trimmed)
                            showSaveDialog = false
                        }
                    },
                    enabled = presetNameInput.isNotBlank(),
                    shape = shapes.smallButton,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel", color = colors.secondaryText)
                }
            },
        )
    }
}

@Composable
private fun PresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Surface(
        onClick = onClick,
        shape = shapes.pill,
        color = if (selected) colors.accentContainer else colors.secondarySurface,
        modifier = Modifier.heightIn(min = 40.dp),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = spacing.standard, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = typography.supportingLabel,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) colors.onAccentContainer else colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SavedCustomPresetChip(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val shapes = VayuThemeTokens.shapes

    Surface(
        shape = shapes.pill,
        color = if (selected) colors.accentContainer else colors.secondarySurface,
        modifier = Modifier.heightIn(min = 40.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(start = 12.dp, end = 4.dp),
        ) {
            Text(
                text = name,
                style = typography.supportingLabel,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) colors.onAccentContainer else colors.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Delete preset $name",
                    tint = colors.secondaryText,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun VerticalEqualizerBandSlider(
    frequencyLabel: String,
    levelMb: Int,
    minMb: Int,
    maxMb: Int,
    active: Boolean,
    onLevelChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val accentColor = if (active) colors.accent else colors.secondaryText
    val trackColor = colors.secondarySurface
    val dividerColor = colors.divider

    var dragLevelMb by remember(levelMb) { mutableIntStateOf(levelMb) }
    val span = (maxMb - minMb).coerceAtLeast(1)
    val dbText = EqualizerMapper.formatMillibelsAsDb(levelMb)

    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = dbText,
            style = typography.supportingLabel.copy(fontFeatureSettings = "tnum"),
            color = if (active && levelMb != 0) colors.accent else colors.secondaryText,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .semantics {
                    contentDescription = "$frequencyLabel band, $dbText"
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = levelMb.toFloat(),
                        range = minMb.toFloat()..maxMb.toFloat(),
                    )
                    setProgress { target ->
                        val clamped = EqualizerMapper.clampBandLevel(target.roundToInt(), minMb, maxMb)
                        onLevelChanged(clamped)
                        true
                    }
                }
                .pointerInput(minMb, maxMb) {
                    detectTapGestures { offset ->
                        val heightPx = size.height.toFloat().coerceAtLeast(1f)
                        val fractionFromBottom = (1f - (offset.y / heightPx)).coerceIn(0f, 1f)
                        val nextMb = (minMb + fractionFromBottom * span).roundToInt()
                        onLevelChanged(EqualizerMapper.clampBandLevel(nextMb, minMb, maxMb))
                    }
                }
                .pointerInput(minMb, maxMb) {
                    detectVerticalDragGestures(
                        onDragStart = { startOffset ->
                            val heightPx = size.height.toFloat().coerceAtLeast(1f)
                            val fractionFromBottom = (1f - (startOffset.y / heightPx)).coerceIn(0f, 1f)
                            val nextMb = (minMb + fractionFromBottom * span).roundToInt()
                            dragLevelMb = EqualizerMapper.clampBandLevel(nextMb, minMb, maxMb)
                            onLevelChanged(dragLevelMb)
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            val heightPx = size.height.toFloat().coerceAtLeast(1f)
                            val deltaMb = (-dragAmount / heightPx) * span
                            val nextMb = (dragLevelMb + deltaMb).roundToInt()
                            val clamped = EqualizerMapper.clampBandLevel(nextMb, minMb, maxMb)
                            if (clamped != dragLevelMb) {
                                dragLevelMb = clamped
                                onLevelChanged(clamped)
                            }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .width(48.dp)
                    .height(164.dp),
            ) {
                val trackWidth = 6.dp.toPx()
                val thumbRadius = 9.dp.toPx()
                val centerX = size.width / 2f
                val usableTop = thumbRadius
                val usableBottom = size.height - thumbRadius
                val usableHeight = (usableBottom - usableTop).coerceAtLeast(1f)

                // Background track
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(centerX - trackWidth / 2f, usableTop),
                    size = Size(trackWidth, usableHeight),
                    cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f),
                )

                val zeroFraction = ((0 - minMb).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                val zeroY = usableBottom - zeroFraction * usableHeight

                // Subtle 0 dB tick
                drawLine(
                    color = dividerColor,
                    start = Offset(centerX - 11.dp.toPx(), zeroY),
                    end = Offset(centerX + 11.dp.toPx(), zeroY),
                    strokeWidth = 1.5.dp.toPx(),
                )

                val currentFraction = ((levelMb - minMb).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                val thumbY = usableBottom - currentFraction * usableHeight

                // Active fill from 0 dB center to thumb
                val fillTop = minOf(zeroY, thumbY)
                val fillHeight = abs(thumbY - zeroY)
                if (fillHeight > 0.5f) {
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(centerX - trackWidth / 2f, fillTop),
                        size = Size(trackWidth, fillHeight),
                        cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f),
                    )
                }

                // Thumb
                drawCircle(
                    color = accentColor,
                    radius = thumbRadius,
                    center = Offset(centerX, thumbY),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = frequencyLabel,
            style = typography.supportingLabel,
            color = colors.primaryText,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EffectStrengthSlider(
    label: String,
    strength: Int,
    active: Boolean,
    onValueChange: (Int) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val percent = ((strength / 1000f) * 100f).roundToInt().coerceIn(0, 100)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = typography.trackTitle,
                color = colors.primaryText,
            )
            Text(
                text = "$percent%",
                style = typography.supportingLabel.copy(fontFeatureSettings = "tnum"),
                color = if (active && strength > 0) colors.accent else colors.secondaryText,
            )
        }
        Slider(
            value = strength.toFloat(),
            onValueChange = { onValueChange(EqualizerMapper.clampStrength(it.roundToInt())) },
            valueRange = 0f..1000f,
            colors = SliderDefaults.colors(
                thumbColor = if (active) colors.accent else colors.secondaryText,
                activeTrackColor = if (active) colors.accent else colors.secondaryText,
                inactiveTrackColor = colors.secondarySurface,
            ),
        )
    }
}

private const val SAMSUNG_EFFECTS_NOTE =
    "Samsung system sound effects (Dolby Atmos, Adapt Sound, UHQ upscaler) are separate and not controlled by Vayu."
