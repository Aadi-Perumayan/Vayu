package com.example.vayu.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.ThemeMode

@Composable
fun SettingsScreen(
    contentPadding: PaddingValues,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.compact, vertical = spacing.compact),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.primaryText,
                )
            }
            Spacer(modifier = Modifier.width(spacing.compact))
            Text(
                text = "Settings",
                style = typography.sectionHeading,
                color = colors.primaryText,
                modifier = Modifier.semantics { heading() },
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = spacing.screenHorizontal,
                vertical = spacing.component,
            ).let {
                PaddingValues(
                    start = spacing.screenHorizontal,
                    end = spacing.screenHorizontal,
                    top = spacing.compact,
                    bottom = contentPadding.calculateBottomPadding() + spacing.section,
                )
            },
            verticalArrangement = Arrangement.spacedBy(spacing.section),
        ) {
            item(key = "settings_theme") {
                Column {
                    SettingsSectionTitle("Theme")
                    Spacer(modifier = Modifier.height(spacing.compact))
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column {
                            ThemeOptionRow(
                                label = "System default",
                                selected = uiState.themeMode == ThemeMode.SYSTEM,
                                onClick = { viewModel.setThemeMode(ThemeMode.SYSTEM) },
                            )
                            HorizontalDivider(color = colors.divider)
                            ThemeOptionRow(
                                label = "Light",
                                selected = uiState.themeMode == ThemeMode.LIGHT,
                                onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) },
                            )
                            HorizontalDivider(color = colors.divider)
                            ThemeOptionRow(
                                label = "Dark",
                                selected = uiState.themeMode == ThemeMode.DARK,
                                onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                            )
                        }
                    }
                }
            }

            item(key = "settings_audio") {
                Column {
                    SettingsSectionTitle("Audio")
                    Spacer(modifier = Modifier.height(spacing.compact))
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .clickable {
                                        viewModel.setReplayGainEnabled(!uiState.replayGainEnabled)
                                    }
                                    .padding(horizontal = spacing.component, vertical = spacing.compact),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "ReplayGain",
                                        style = typography.trackTitle,
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = "Normalize loudness using embedded tags",
                                        style = typography.artistMetadata,
                                        color = colors.secondaryText,
                                    )
                                }
                                Spacer(modifier = Modifier.width(spacing.compact))
                                Switch(
                                    checked = uiState.replayGainEnabled,
                                    onCheckedChange = viewModel::setReplayGainEnabled,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = colors.onAccent,
                                        checkedTrackColor = colors.accent,
                                        uncheckedThumbColor = colors.secondaryText,
                                        uncheckedTrackColor = colors.secondarySurface,
                                        uncheckedBorderColor = colors.divider,
                                    ),
                                )
                            }

                            AnimatedVisibility(visible = uiState.replayGainEnabled) {
                                Column {
                                    HorizontalDivider(color = colors.divider)
                                    ReplayGainModeRow(
                                        label = "Track",
                                        subtitle = "Normalize each track independently",
                                        selected = uiState.replayGainMode == ReplayGainMode.TRACK,
                                        onClick = { viewModel.setReplayGainMode(ReplayGainMode.TRACK) },
                                    )
                                    HorizontalDivider(color = colors.divider)
                                    ReplayGainModeRow(
                                        label = "Album",
                                        subtitle = "Preserve relative loudness across an album",
                                        selected = uiState.replayGainMode == ReplayGainMode.ALBUM,
                                        onClick = { viewModel.setReplayGainMode(ReplayGainMode.ALBUM) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "settings_library") {
                Column {
                    SettingsSectionTitle("Library")
                    Spacer(modifier = Modifier.height(spacing.compact))
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .clickable(enabled = !uiState.syncState.isScanning) {
                                    viewModel.rescanLibrary()
                                }
                                .padding(spacing.component),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Scan audio library",
                                    style = typography.trackTitle,
                                    color = colors.primaryText,
                                )
                                val subtitle = buildString {
                                    append("${uiState.trackCount} indexed")
                                    if (uiState.syncState.skippedUnsupportedCount > 0) {
                                        append(" · ${uiState.syncState.skippedUnsupportedCount} unsupported skipped")
                                    }
                                }
                                Text(
                                    text = subtitle,
                                    style = typography.artistMetadata,
                                    color = colors.secondaryText,
                                )
                            }
                            if (uiState.syncState.isScanning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.accent,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Scan library",
                                    tint = colors.accent,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "settings_battery") {
                Column {
                    SettingsSectionTitle("Background playback")
                    Spacer(modifier = Modifier.height(spacing.compact))
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column(modifier = Modifier.padding(spacing.component)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.BatteryChargingFull,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(spacing.compact))
                                Text(
                                    text = "Keep screen-off playback uninterrupted",
                                    style = typography.trackTitle,
                                    color = colors.primaryText,
                                )
                            }
                            Spacer(modifier = Modifier.height(spacing.compact))
                            Text(
                                text = "On Samsung One UI, set Vayu's battery usage to Unrestricted in App info if playback stops while the screen is off.",
                                style = typography.artistMetadata,
                                color = colors.secondaryText,
                            )
                            Spacer(modifier = Modifier.height(spacing.compact))
                            TextButton(
                                onClick = {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null),
                                    )
                                    context.startActivity(intent)
                                },
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                Text(
                                    text = "Open app battery settings",
                                    style = typography.trackTitle,
                                    color = colors.accent,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "settings_about") {
                Column {
                    SettingsSectionTitle("About")
                    Spacer(modifier = Modifier.height(spacing.compact))
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.component),
                        ) {
                            Text(
                                text = "Vayu",
                                style = typography.trackTitle,
                                color = colors.primaryText,
                            )
                            Text(
                                text = "Offline local audio player · FLAC, MP3, M4A, OGG, OPUS, WAV",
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

@Composable
private fun SettingsSectionTitle(text: String) {
    Text(
        text = text,
        style = VayuThemeTokens.typography.supportingLabel,
        color = VayuThemeTokens.colors.secondaryText,
        modifier = Modifier.semantics { heading() },
    )
}

@Composable
private fun ThemeOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = spacing.minTouchTarget)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.component, vertical = spacing.compact),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = colors.accent,
                unselectedColor = colors.secondaryText,
            ),
        )
        Spacer(modifier = Modifier.width(spacing.compact))
        Text(
            text = label,
            style = typography.body,
            color = colors.primaryText,
        )
    }
}

@Composable
private fun ReplayGainModeRow(
    label: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = spacing.minTouchTarget)
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.component, vertical = spacing.compact),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = colors.accent,
                unselectedColor = colors.secondaryText,
            ),
        )
        Spacer(modifier = Modifier.width(spacing.compact))
        Column {
            Text(
                text = label,
                style = typography.body,
                color = colors.primaryText,
            )
            Text(
                text = subtitle,
                style = typography.supportingLabel,
                color = colors.secondaryText,
            )
        }
    }
}
