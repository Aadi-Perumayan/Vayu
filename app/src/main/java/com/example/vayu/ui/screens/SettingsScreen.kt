package com.example.vayu.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Environment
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.FolderScopeRule
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.lyrics.model.LyricsProviderInfo
import com.example.vayu.ui.components.FolderPickerSheet

@Composable
fun SettingsScreen(
    contentPadding: PaddingValues,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    focusLibrary: Boolean = false,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    val listState = rememberLazyListState()
    var showFolderPicker by remember { mutableStateOf(false) }
    var exclusionsExpanded by remember { mutableStateOf(false) }
    var showModeHelp by remember { mutableStateOf(false) }
    var showRebuildConfirm by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var showClearLyricsConfirm by remember { mutableStateOf(false) }
    var hasAllFilesAccess by remember { mutableStateOf(Environment.isExternalStorageManager()) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasAllFilesAccess = Environment.isExternalStorageManager()
    }

    LaunchedEffect(focusLibrary) {
        if (focusLibrary) {
            listState.animateScrollToItem(2)
        }
    }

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
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = spacing.screenHorizontal,
                end = spacing.screenHorizontal,
                top = spacing.compact,
                bottom = contentPadding.calculateBottomPadding() + spacing.section,
            ),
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
                val scopeConfig = uiState.scopeConfig
                val activeMode = scopeConfig.mode
                val activeRules = scopeConfig.activeRules

                Column(verticalArrangement = Arrangement.spacedBy(spacing.standard)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SettingsSectionTitle("Library")
                        IconButton(
                            onClick = { showModeHelp = !showModeHelp },
                            modifier = Modifier.size(spacing.minTouchTarget),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "Explain library scope modes",
                                tint = colors.secondaryText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    AnimatedVisibility(visible = !uiState.hasSeenScopeExplanation || showModeHelp) {
                        Surface(
                            shape = shapes.card,
                            color = colors.accentContainer,
                        ) {
                            Column(modifier = Modifier.padding(spacing.component)) {
                                Text(
                                    text = "How Library scope works",
                                    style = typography.trackTitle,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onAccentContainer,
                                )
                                Spacer(modifier = Modifier.height(spacing.compact))
                                Text(
                                    text = "• All music: shows every music folder on your device (except active default exclusions).\n" +
                                        "• Only selected folders: hides everything except the folders you pick.\n" +
                                        "• Exclude folders: shows all music except the folders you hide.",
                                    style = typography.artistMetadata,
                                    color = colors.onAccentContainer,
                                )
                                Spacer(modifier = Modifier.height(spacing.compact))
                                TextButton(
                                    onClick = {
                                        showModeHelp = false
                                        viewModel.dismissScopeExplanation()
                                    },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                                ) {
                                    Text(
                                        text = "Got it",
                                        style = typography.trackTitle,
                                        color = colors.accent,
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column {
                            Text(
                                text = "Current scope: ${scopeConfig.activeFilterSummary()}",
                                style = typography.supportingLabel,
                                fontWeight = FontWeight.Medium,
                                color = if (scopeConfig.isFilterActive) colors.accent else colors.secondaryText,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = spacing.component,
                                        vertical = spacing.standard,
                                    ),
                            )
                            HorizontalDivider(color = colors.divider)
                            ScopeModeOptionRow(
                                label = "All music",
                                subtitle = "Show all indexed music on your device",
                                selected = activeMode == LibraryScopeMode.ALL,
                                onClick = { viewModel.setScopeMode(LibraryScopeMode.ALL) },
                            )
                            HorizontalDivider(color = colors.divider)
                            ScopeModeOptionRow(
                                label = "Only selected folders",
                                subtitle = "Whitelist only the folders you choose",
                                selected = activeMode == LibraryScopeMode.WHITELIST,
                                onClick = { viewModel.setScopeMode(LibraryScopeMode.WHITELIST) },
                            )
                            HorizontalDivider(color = colors.divider)
                            ScopeModeOptionRow(
                                label = "Exclude folders",
                                subtitle = "Hide specific folders from your library",
                                selected = activeMode == LibraryScopeMode.BLACKLIST,
                                onClick = { viewModel.setScopeMode(LibraryScopeMode.BLACKLIST) },
                            )

                            AnimatedVisibility(visible = activeMode != LibraryScopeMode.ALL) {
                                Column {
                                    HorizontalDivider(color = colors.divider)
                                    Column(modifier = Modifier.padding(spacing.component)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = if (activeMode == LibraryScopeMode.WHITELIST) {
                                                    "Included folders"
                                                } else {
                                                    "Excluded folders"
                                                },
                                                style = typography.trackTitle,
                                                color = colors.primaryText,
                                            )
                                            OutlinedButton(
                                                onClick = {
                                                    viewModel.loadDeviceFolders()
                                                    showFolderPicker = true
                                                },
                                                shape = shapes.smallButton,
                                                modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = null,
                                                    tint = colors.accent,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(modifier = Modifier.width(spacing.iconGap))
                                                Text(
                                                    text = "Browse folders",
                                                    style = typography.supportingLabel,
                                                    color = colors.primaryText,
                                                )
                                            }
                                        }

                                        if (activeRules.isEmpty()) {
                                            Spacer(modifier = Modifier.height(spacing.compact))
                                            Text(
                                                text = if (activeMode == LibraryScopeMode.WHITELIST) {
                                                    "No folders selected yet. Tap Browse folders to include one or more folders."
                                                } else {
                                                    "No folders excluded yet. Tap Browse folders to hide folders."
                                                },
                                                style = typography.artistMetadata,
                                                color = colors.secondaryText,
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.height(spacing.compact))
                                            activeRules.forEachIndexed { index, rule ->
                                                if (index > 0) {
                                                    HorizontalDivider(color = colors.divider)
                                                }
                                                FolderRuleRow(
                                                    rule = rule,
                                                    onToggleSubfolders = {
                                                        viewModel.toggleFolderIncludeSubfolders(activeMode, rule.path)
                                                    },
                                                    onRemove = {
                                                        viewModel.removeFolderRule(activeMode, rule.path)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.divider)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .clickable {
                                        viewModel.setShowFilterBanner(uiState.hasSeenScopeExplanation)
                                    }
                                    .padding(horizontal = spacing.component, vertical = spacing.compact),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Show filter banner",
                                        style = typography.trackTitle,
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = "Show active-filter banner and mode guide",
                                        style = typography.artistMetadata,
                                        color = colors.secondaryText,
                                    )
                                }
                                Spacer(modifier = Modifier.width(spacing.compact))
                                Switch(
                                    checked = !uiState.hasSeenScopeExplanation,
                                    onCheckedChange = viewModel::setShowFilterBanner,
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
                    }

                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column {
                            val enabledCount = uiState.defaultExclusions.count { it.isEnabled }
                            val totalExclusions = uiState.defaultExclusions.size
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .clickable { exclusionsExpanded = !exclusionsExpanded }
                                    .padding(spacing.component),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Default non-music exclusions",
                                        style = typography.trackTitle,
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = "$enabledCount of $totalExclusions active · voice notes, recorders, ringtones",
                                        style = typography.artistMetadata,
                                        color = colors.secondaryText,
                                    )
                                }
                                Icon(
                                    imageVector = if (exclusionsExpanded) {
                                        Icons.Rounded.ExpandLess
                                    } else {
                                        Icons.Rounded.ExpandMore
                                    },
                                    contentDescription = if (exclusionsExpanded) {
                                        "Collapse default exclusions"
                                    } else {
                                        "Expand default exclusions"
                                    },
                                    tint = colors.secondaryText,
                                )
                            }

                            AnimatedVisibility(visible = exclusionsExpanded) {
                                Column {
                                    HorizontalDivider(color = colors.divider)
                                    Text(
                                        text = "Turn off any folder you use for real music (for example, Recordings).",
                                        style = typography.supportingLabel,
                                        color = colors.secondaryText,
                                        modifier = Modifier.padding(
                                            horizontal = spacing.component,
                                            vertical = spacing.compact,
                                        ),
                                    )
                                    uiState.defaultExclusions.forEach { item ->
                                        HorizontalDivider(color = colors.divider)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .clickable {
                                                    viewModel.setDefaultExclusionEnabled(item.name, !item.isEnabled)
                                                }
                                                .padding(
                                                    horizontal = spacing.component,
                                                    vertical = 4.dp,
                                                ),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = item.name,
                                                style = typography.body,
                                                color = colors.primaryText,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Switch(
                                                checked = item.isEnabled,
                                                onCheckedChange = { enabled ->
                                                    viewModel.setDefaultExclusionEnabled(item.name, enabled)
                                                },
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
                                }
                            }
                        }
                    }

                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column {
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
                                        text = "Rescan library",
                                        style = typography.trackTitle,
                                        color = colors.primaryText,
                                    )
                                    val subtitle = buildString {
                                        append("${uiState.trackCount} visible")
                                        if (uiState.totalTrackCount != uiState.trackCount) {
                                            append(" · ${uiState.totalTrackCount} indexed")
                                        }
                                        if (uiState.syncState.skippedUnsupportedCount > 0) {
                                            append(" · ${uiState.syncState.skippedUnsupportedCount} unsupported skipped")
                                        }
                                    }
                                    Text(
                                        text = "$subtitle · incremental update",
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
                                        contentDescription = "Rescan library",
                                        tint = colors.accent,
                                    )
                                }
                            }

                            HorizontalDivider(color = colors.divider)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .clickable(enabled = !uiState.syncState.isScanning) {
                                        showRebuildConfirm = true
                                    }
                                    .padding(spacing.component),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Rebuild library",
                                        style = typography.trackTitle,
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = "Clear cached track index and re-read from MediaStore",
                                        style = typography.artistMetadata,
                                        color = colors.secondaryText,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Build,
                                    contentDescription = "Rebuild library",
                                    tint = colors.secondaryText,
                                )
                            }

                            HorizontalDivider(color = colors.divider)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .clickable(enabled = !uiState.syncState.isScanning) {
                                        showRestoreConfirm = true
                                    }
                                    .padding(spacing.component),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Restore defaults",
                                        style = typography.trackTitle,
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = "Reset scope to All music and re-enable default exclusions",
                                        style = typography.artistMetadata,
                                        color = colors.secondaryText,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = "Restore defaults",
                                    tint = colors.secondaryText,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "settings_lyrics") {
                LyricsSettingsSection(
                    providers = uiState.lyricsProviders,
                    hasAllFilesAccess = hasAllFilesAccess,
                    cacheStatusMessage = uiState.lyricsCacheStatusMessage,
                    onOpenAllFilesSettings = {
                        val appSpecific = Intent(
                            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            Uri.fromParts("package", context.packageName, null),
                        )
                        val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                        runCatching { context.startActivity(appSpecific) }
                            .onFailure { runCatching { context.startActivity(fallback) } }
                    },
                    onToggleProvider = viewModel::setLyricsProviderEnabled,
                    onMoveProvider = viewModel::moveLyricsProvider,
                    onClearCacheClick = { showClearLyricsConfirm = true },
                )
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
                                modifier = Modifier.heightIn(min = spacing.minTouchTarget),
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

    if (showFolderPicker && uiState.scopeConfig.mode != LibraryScopeMode.ALL) {
        val activeMode = uiState.scopeConfig.mode
        FolderPickerSheet(
            title = if (activeMode == LibraryScopeMode.WHITELIST) {
                "Select folders to include"
            } else {
                "Select folders to exclude"
            },
            folderStats = uiState.folderStats,
            isLoading = uiState.isLoadingFolders,
            initialSelectedPaths = uiState.scopeConfig.activeRules.map { it.path },
            onDismiss = { showFolderPicker = false },
            onConfirm = { paths ->
                showFolderPicker = false
                viewModel.applySelectedFolders(activeMode, paths)
            },
        )
    }

    if (showRebuildConfirm) {
        AlertDialog(
            onDismissRequest = { showRebuildConfirm = false },
            containerColor = colors.primarySurface,
            title = {
                Text(
                    text = "Rebuild library?",
                    style = typography.sectionHeading,
                    color = colors.primaryText,
                )
            },
            text = {
                Text(
                    text = "This clears the cached track index and re-reads all audio files and tags from MediaStore. Playlists and queue stay intact.",
                    style = typography.body,
                    color = colors.secondaryText,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRebuildConfirm = false
                        viewModel.rebuildLibrary()
                    },
                    shape = shapes.smallButton,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                ) {
                    Text("Rebuild")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRebuildConfirm = false }) {
                    Text("Cancel", color = colors.secondaryText)
                }
            },
        )
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            containerColor = colors.primarySurface,
            title = {
                Text(
                    text = "Restore library defaults?",
                    style = typography.sectionHeading,
                    color = colors.primaryText,
                )
            },
            text = {
                Text(
                    text = "This sets Library scope to All music, clears custom folder rules, and re-enables all default non-music exclusions.",
                    style = typography.body,
                    color = colors.secondaryText,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirm = false
                        viewModel.restoreLibraryDefaults()
                    },
                    shape = shapes.smallButton,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                ) {
                    Text("Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) {
                    Text("Cancel", color = colors.secondaryText)
                }
            },
        )
    }

    if (showClearLyricsConfirm) {
        AlertDialog(
            onDismissRequest = { showClearLyricsConfirm = false },
            containerColor = colors.primarySurface,
            title = {
                Text(
                    text = "Clear lyrics cache?",
                    style = typography.sectionHeading,
                    color = colors.primaryText,
                )
            },
            text = {
                Text(
                    text = "This removes cached online and local lookups so tracks will be searched again when played. Lyrics you imported or pasted manually stay saved.",
                    style = typography.body,
                    color = colors.secondaryText,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearLyricsConfirm = false
                        viewModel.clearLyricsCache()
                    },
                    shape = shapes.smallButton,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearLyricsConfirm = false }) {
                    Text("Cancel", color = colors.secondaryText)
                }
            },
        )
    }
}

@Composable
private fun LyricsSettingsSection(
    providers: List<LyricsProviderInfo>,
    hasAllFilesAccess: Boolean,
    cacheStatusMessage: String?,
    onOpenAllFilesSettings: () -> Unit,
    onToggleProvider: (String, Boolean) -> Unit,
    onMoveProvider: (String, Int) -> Unit,
    onClearCacheClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Column(verticalArrangement = Arrangement.spacedBy(spacing.standard)) {
        SettingsSectionTitle("Lyrics")

        Surface(
            shape = shapes.card,
            color = colors.primarySurface,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clickable(onClick = onOpenAllFilesSettings)
                    .padding(spacing.component),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "All files access (optional)",
                        style = typography.trackTitle,
                        color = colors.primaryText,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Used only to read sidecar .lrc/.txt lyrics and folder.jpg / cover.jpg artwork next to your audio files. Vayu works without it.",
                        style = typography.artistMetadata,
                        color = colors.secondaryText,
                    )
                }
                Spacer(modifier = Modifier.width(spacing.compact))
                Switch(
                    checked = hasAllFilesAccess,
                    onCheckedChange = { onOpenAllFilesSettings() },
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

        Surface(
            shape = shapes.card,
            color = colors.primarySurface,
        ) {
            Column {
                Text(
                    text = "Sources and priority order",
                    style = typography.supportingLabel,
                    fontWeight = FontWeight.Medium,
                    color = colors.secondaryText,
                    modifier = Modifier.padding(
                        horizontal = spacing.component,
                        vertical = spacing.standard,
                    ),
                )
                providers.forEachIndexed { index, provider ->
                    HorizontalDivider(color = colors.divider)
                    LyricsProviderRow(
                        provider = provider,
                        canMoveUp = index > 0,
                        canMoveDown = index < providers.lastIndex,
                        onMoveUp = { onMoveProvider(provider.id, -1) },
                        onMoveDown = { onMoveProvider(provider.id, 1) },
                        onToggle = { enabled -> onToggleProvider(provider.id, enabled) },
                    )
                }
            }
        }

        Surface(
            shape = shapes.card,
            color = colors.primarySurface,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clickable(onClick = onClearCacheClick)
                    .padding(spacing.component),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Clear lyrics cache",
                        style = typography.trackTitle,
                        color = colors.primaryText,
                    )
                    Text(
                        text = cacheStatusMessage
                            ?: "Remove cached lookups and negative misses (keeps imported & pasted lyrics)",
                        style = typography.artistMetadata,
                        color = if (cacheStatusMessage != null) colors.accent else colors.secondaryText,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Clear lyrics cache",
                    tint = colors.secondaryText,
                )
            }
        }
    }
}

@Composable
private fun LyricsProviderRow(
    provider: LyricsProviderInfo,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable { onToggle(!provider.isEnabled) }
            .padding(start = spacing.component, end = spacing.compact, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = provider.displayName,
                    style = typography.trackTitle,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (provider.isUnofficial) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "unofficial, may break",
                        style = typography.supportingLabel,
                        color = colors.accent,
                    )
                }
            }
            Text(
                text = provider.description,
                style = typography.artistMetadata,
                color = colors.secondaryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        IconButton(
            onClick = onMoveUp,
            enabled = canMoveUp,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowUpward,
                contentDescription = "Move ${provider.displayName} up",
                tint = if (canMoveUp) colors.secondaryText else colors.divider,
                modifier = Modifier.size(18.dp),
            )
        }

        IconButton(
            onClick = onMoveDown,
            enabled = canMoveDown,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowDownward,
                contentDescription = "Move ${provider.displayName} down",
                tint = if (canMoveDown) colors.secondaryText else colors.divider,
                modifier = Modifier.size(18.dp),
            )
        }

        Switch(
            checked = provider.isEnabled,
            onCheckedChange = onToggle,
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

@Composable
private fun FolderRuleRow(
    rule: FolderScopeRule,
    onToggleSubfolders: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = spacing.compact),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Folder,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(spacing.compact))
            Column(modifier = Modifier.weight(1f)) {
                val displayName = if (rule.path.isEmpty()) "Device root" else rule.path.substringAfterLast('/')
                Text(
                    text = displayName,
                    style = typography.trackTitle,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (rule.path.contains('/')) {
                    Text(
                        text = rule.path,
                        style = typography.supportingLabel,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove ${rule.path}",
                    tint = colors.secondaryText,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleSubfolders)
                .padding(start = 28.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Include subfolders",
                style = typography.artistMetadata,
                color = colors.secondaryText,
            )
            Switch(
                checked = rule.includeSubfolders,
                onCheckedChange = { onToggleSubfolders() },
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
private fun ScopeModeOptionRow(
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
