package com.example.vayu.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.BuildConfig
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.model.BedsideBrightness
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.BedsideDefaults
import com.example.vayu.core.model.EqualizerPresetType
import com.example.vayu.core.model.FolderScopeRule
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.SleepTimerMode
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.lyrics.model.LyricsProviderInfo
import com.example.vayu.ui.components.FolderPickerSheet
import com.example.vayu.ui.components.VayuModalBottomSheet
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    contentPadding: PaddingValues,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    focusLibrary: Boolean = false,
    onOpenEqualizer: () -> Unit = {},
    onOpenSleepTimer: () -> Unit = {},
    onOpenPlaybackSettings: () -> Unit = {},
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
    var showClearQueueConfirm by remember { mutableStateOf(false) }
    var showClearArtworkConfirm by remember { mutableStateOf(false) }
    var showClearLyricsConfirm by remember { mutableStateOf(false) }
    var showLicensesSheet by remember { mutableStateOf(false) }

    var hasAudioPermission by remember {
        mutableStateOf(hasPermission(context, Manifest.permission.READ_MEDIA_AUDIO))
    }
    var hasNotificationPermission by remember {
        mutableStateOf(hasPermission(context, Manifest.permission.POST_NOTIFICATIONS))
    }
    var hasAllFilesAccess by remember { mutableStateOf(Environment.isExternalStorageManager()) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasAudioPermission = hasPermission(context, Manifest.permission.READ_MEDIA_AUDIO)
        hasNotificationPermission = hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        hasAllFilesAccess = Environment.isExternalStorageManager()
        viewModel.refreshCacheStats()
    }

    LaunchedEffect(focusLibrary) {
        if (focusLibrary) {
            listState.animateScrollToItem(4)
        }
    }

    val openAppSettings: () -> Unit = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
        runCatching { context.startActivity(intent) }
    }

    val openAllFilesSettings: () -> Unit = {
        val appSpecific = Intent(
            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
            Uri.fromParts("package", context.packageName, null),
        )
        val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
        runCatching { context.startActivity(appSpecific) }
            .onFailure { runCatching { context.startActivity(fallback) } }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.compact, vertical = spacing.compact),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val backInteractionSource = remember { MutableInteractionSource() }
            IconButton(
                onClick = onNavigateBack,
                interactionSource = backInteractionSource,
                modifier = Modifier
                    .size(spacing.minTouchTarget)
                    .pressScale(backInteractionSource),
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
                bottom = contentPadding.calculateBottomPadding() + spacing.largeSection,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.section),
        ) {
            // 1. Appearance
            item(key = "settings_appearance") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.compact)) {
                    SettingsSectionHeader(
                        title = "Appearance",
                        description = "Choose light, dark, or follow your device setting.",
                    )
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column {
                            SettingsRadioRow(
                                label = "System default",
                                selected = uiState.themeMode == ThemeMode.SYSTEM,
                                onClick = { viewModel.setThemeMode(ThemeMode.SYSTEM) },
                            )
                            HorizontalDivider(color = colors.divider)
                            SettingsRadioRow(
                                label = "Light",
                                selected = uiState.themeMode == ThemeMode.LIGHT,
                                onClick = { viewModel.setThemeMode(ThemeMode.LIGHT) },
                            )
                            HorizontalDivider(color = colors.divider)
                            SettingsRadioRow(
                                label = "Dark",
                                selected = uiState.themeMode == ThemeMode.DARK,
                                onClick = { viewModel.setThemeMode(ThemeMode.DARK) },
                            )
                        }
                    }
                }
            }

            // 2. Theme
            item(key = "settings_theme") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.compact)) {
                    SettingsSectionHeader(
                        title = "Theme",
                        description = "Pick Vayu's warm neutral palette or tint backgrounds and glass controls from the current cover.",
                    )
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column {
                            SettingsRadioWithSubtitleRow(
                                label = "Default",
                                subtitle = "Consistent warm neutral surfaces",
                                selected = !uiState.dynamicArtworkEnabled,
                                onClick = { viewModel.setDynamicArtworkEnabled(false) },
                            )
                            HorizontalDivider(color = colors.divider)
                            SettingsRadioWithSubtitleRow(
                                label = "Dynamic artwork",
                                subtitle = "Tint backgrounds and glass controls from the current cover",
                                selected = uiState.dynamicArtworkEnabled,
                                onClick = { viewModel.setDynamicArtworkEnabled(true) },
                            )
                        }
                    }
                }
            }

            // 3. Playback
            item(key = "settings_playback") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.standard)) {
                    SettingsSectionHeader(
                        title = "Playback",
                        description = "Launch restoration, quick playback controls, and background reliability.",
                    )
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column {
                            SettingsSwitchRow(
                                title = "Resume playback",
                                subtitle = "Restore queue and position at launch without auto-playing",
                                checked = uiState.resumePlaybackEnabled,
                                onCheckedChange = viewModel::setResumePlaybackEnabled,
                            )
                            HorizontalDivider(color = colors.divider)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .clickable(onClick = onOpenPlaybackSettings)
                                    .padding(horizontal = spacing.component, vertical = spacing.compact),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(spacing.standard))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Playback settings sheet",
                                        style = typography.trackTitle,
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = "Quick access to ReplayGain and resume playback",
                                        style = typography.artistMetadata,
                                        color = colors.secondaryText,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.secondaryText,
                                )
                            }
                        }
                    }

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
                                    text = "Background playback tip",
                                    style = typography.trackTitle,
                                    color = colors.primaryText,
                                )
                            }
                            Spacer(modifier = Modifier.height(spacing.compact))
                            Text(
                                text = "If playback stops with the screen off, set Vayu's battery usage to Unrestricted in Android settings",
                                style = typography.artistMetadata,
                                color = colors.secondaryText,
                            )
                            Spacer(modifier = Modifier.height(spacing.compact))
                            TextButton(
                                onClick = openAppSettings,
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier.heightIn(min = spacing.minTouchTarget),
                            ) {
                                Text(
                                    text = "Open Android app settings",
                                    style = typography.trackTitle,
                                    color = colors.accent,
                                )
                            }
                        }
                    }
                }
            }

            // 4. Audio
            item(key = "settings_audio") {
                val eqSummary = buildEqualizerSummary(uiState)
                Column(verticalArrangement = Arrangement.spacedBy(spacing.compact)) {
                    SettingsSectionHeader(
                        title = "Audio",
                        description = "Equalizer shaping and ReplayGain loudness normalization.",
                    )
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .clickable(onClick = onOpenEqualizer)
                                    .padding(horizontal = spacing.component, vertical = spacing.compact),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Equalizer,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(spacing.standard))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Equalizer",
                                        style = typography.trackTitle,
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = eqSummary,
                                        style = typography.artistMetadata,
                                        color = colors.secondaryText,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.secondaryText,
                                )
                            }

                            HorizontalDivider(color = colors.divider)

                            SettingsSwitchRow(
                                title = "ReplayGain",
                                subtitle = "Normalize loudness using embedded tags",
                                checked = uiState.replayGainEnabled,
                                onCheckedChange = viewModel::setReplayGainEnabled,
                            )

                            AnimatedVisibility(visible = uiState.replayGainEnabled) {
                                Column {
                                    HorizontalDivider(color = colors.divider)
                                    SettingsRadioWithSubtitleRow(
                                        label = "Track",
                                        subtitle = "Normalize each track independently",
                                        selected = uiState.replayGainMode == ReplayGainMode.TRACK,
                                        onClick = { viewModel.setReplayGainMode(ReplayGainMode.TRACK) },
                                    )
                                    HorizontalDivider(color = colors.divider)
                                    SettingsRadioWithSubtitleRow(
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

            // 5. Library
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
                        Column(modifier = Modifier.weight(1f)) {
                            SettingsSectionHeader(
                                title = "Library",
                                description = "Folder scope, default non-music exclusions, and incremental scans.",
                            )
                        }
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
                            SettingsRadioWithSubtitleRow(
                                label = "All music",
                                subtitle = "Show all indexed music on your device",
                                selected = activeMode == LibraryScopeMode.ALL,
                                onClick = { viewModel.setScopeMode(LibraryScopeMode.ALL) },
                            )
                            HorizontalDivider(color = colors.divider)
                            SettingsRadioWithSubtitleRow(
                                label = "Only selected folders",
                                subtitle = "Whitelist only the folders you choose",
                                selected = activeMode == LibraryScopeMode.WHITELIST,
                                onClick = { viewModel.setScopeMode(LibraryScopeMode.WHITELIST) },
                            )
                            HorizontalDivider(color = colors.divider)
                            SettingsRadioWithSubtitleRow(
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
                            SettingsSwitchRow(
                                title = "Show filter banner",
                                subtitle = "Show active-filter banner and mode guide",
                                checked = !uiState.hasSeenScopeExplanation,
                                onCheckedChange = viewModel::setShowFilterBanner,
                            )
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

            // 6. Queue
            item(key = "settings_queue") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.compact)) {
                    SettingsSectionHeader(
                        title = "Queue",
                        description = "Your queue order, track position, shuffle, and repeat stay saved on device.",
                    )
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(spacing.component),
                            ) {
                                val count = uiState.persistedQueueCount
                                val countText = when (count) {
                                    0 -> "Saved queue is empty"
                                    1 -> "1 track saved in queue"
                                    else -> "$count tracks saved in queue"
                                }
                                Text(
                                    text = countText,
                                    style = typography.trackTitle,
                                    color = colors.primaryText,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (uiState.resumePlaybackEnabled) {
                                        "Restored at launch (paused) because Resume playback is on."
                                    } else {
                                        "Launch restore is off in Playback settings."
                                    },
                                    style = typography.artistMetadata,
                                    color = colors.secondaryText,
                                )
                            }
                            if (uiState.persistedQueueCount > 0) {
                                HorizontalDivider(color = colors.divider)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .clickable { showClearQueueConfirm = true }
                                        .padding(spacing.component),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Clear saved queue",
                                            style = typography.trackTitle,
                                            color = colors.error,
                                        )
                                        Text(
                                            text = "Remove all tracks from the active and saved queue",
                                            style = typography.artistMetadata,
                                            color = colors.secondaryText,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Clear saved queue",
                                        tint = colors.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Lyrics
            item(key = "settings_lyrics") {
                LyricsSettingsSection(
                    providers = uiState.lyricsProviders,
                    hasAllFilesAccess = hasAllFilesAccess,
                    onOpenAllFilesSettings = openAllFilesSettings,
                    onToggleProvider = viewModel::setLyricsProviderEnabled,
                    onMoveProvider = viewModel::moveLyricsProvider,
                )
            }

            // 8. Timer
            item(key = "settings_timer") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.compact)) {
                    SettingsSectionHeader(
                        title = "Timer",
                        description = "Default sleep timer length and gradual volume fade-out.",
                    )
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .clickable(onClick = onOpenSleepTimer)
                                    .padding(horizontal = spacing.component, vertical = spacing.compact),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(spacing.standard))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Sleep timer",
                                        style = typography.trackTitle,
                                        color = colors.primaryText,
                                    )
                                    val timerSubtitle = if (uiState.sleepTimerState.isActive) {
                                        if (uiState.sleepTimerState.mode == SleepTimerMode.END_OF_TRACK) {
                                            "Active · End of current track"
                                        } else {
                                            "Active · tap to view or adjust"
                                        }
                                    } else {
                                        "Start, extend, or cancel the sleep timer"
                                    }
                                    Text(
                                        text = timerSubtitle,
                                        style = typography.artistMetadata,
                                        color = if (uiState.sleepTimerState.isActive) colors.accent else colors.secondaryText,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.secondaryText,
                                )
                            }

                            HorizontalDivider(color = colors.divider)

                            Column(modifier = Modifier.padding(spacing.component)) {
                                Text(
                                    text = "Default timer length",
                                    style = typography.trackTitle,
                                    color = colors.primaryText,
                                )
                                Spacer(modifier = Modifier.height(spacing.compact))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                                    verticalArrangement = Arrangement.spacedBy(spacing.compact),
                                ) {
                                    listOf(15, 30, 45, 60).forEach { mins ->
                                        val selected = !uiState.sleepTimerDefaultEndOfTrack &&
                                            uiState.sleepTimerDefaultMinutes == mins
                                        TimerDefaultChip(
                                            label = "$mins min",
                                            selected = selected,
                                            onClick = { viewModel.setSleepTimerDefaultMinutes(mins) },
                                        )
                                    }
                                    TimerDefaultChip(
                                        label = "End of track",
                                        selected = uiState.sleepTimerDefaultEndOfTrack,
                                        onClick = { viewModel.setSleepTimerDefaultEndOfTrack() },
                                    )
                                }
                            }

                            HorizontalDivider(color = colors.divider)

                            SettingsSwitchRow(
                                title = "Default fade-out",
                                subtitle = if (uiState.sleepTimerFadeEnabled) {
                                    "Fade volume over the last ${uiState.sleepTimerFadeDurationSec}s"
                                } else {
                                    "Pause immediately without fading volume"
                                },
                                checked = uiState.sleepTimerFadeEnabled,
                                onCheckedChange = viewModel::setSleepTimerFadeEnabled,
                            )

                            AnimatedVisibility(visible = uiState.sleepTimerFadeEnabled) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            start = spacing.component,
                                            end = spacing.component,
                                            bottom = spacing.compact,
                                        ),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "Default fade duration",
                                            style = typography.artistMetadata,
                                            color = colors.secondaryText,
                                        )
                                        Text(
                                            text = "${uiState.sleepTimerFadeDurationSec}s",
                                            style = typography.supportingLabel.copy(fontFeatureSettings = "tnum"),
                                            color = colors.accent,
                                        )
                                    }
                                    Slider(
                                        value = uiState.sleepTimerFadeDurationSec.toFloat(),
                                        onValueChange = { raw ->
                                            val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(
                                                SleepTimerState.MIN_FADE_DURATION_SEC,
                                                SleepTimerState.MAX_FADE_DURATION_SEC,
                                            )
                                            viewModel.setSleepTimerFadeDurationSec(snapped)
                                        },
                                        valueRange = SleepTimerState.MIN_FADE_DURATION_SEC.toFloat()..
                                            SleepTimerState.MAX_FADE_DURATION_SEC.toFloat(),
                                        colors = SliderDefaults.colors(
                                            thumbColor = colors.accent,
                                            activeTrackColor = colors.accent,
                                            inactiveTrackColor = colors.secondarySurface,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 8b. Bedside and Focus
            item(key = "settings_bedside_focus") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.compact)) {
                    SettingsSectionHeader(
                        title = "Bedside and Focus",
                        description = "Distraction-free Focus mode and low-glare Bedside clock preset.",
                    )
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column {
                            SettingsSwitchRow(
                                title = "Keep screen on in Focus",
                                subtitle = "Stay awake while playing in Focus mode; releases on exit, pause, or background",
                                checked = uiState.focusKeepScreenOn,
                                onCheckedChange = viewModel::setFocusKeepScreenOn,
                            )

                            HorizontalDivider(color = colors.divider)

                            Column(modifier = Modifier.padding(spacing.component)) {
                                Text(
                                    text = "Bedside auto sleep timer",
                                    style = typography.trackTitle,
                                    color = colors.primaryText,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Starts automatically when opening Bedside (if no timer is active)",
                                    style = typography.artistMetadata,
                                    color = colors.secondaryText,
                                )
                                Spacer(modifier = Modifier.height(spacing.compact))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                                    verticalArrangement = Arrangement.spacedBy(spacing.compact),
                                ) {
                                    TimerDefaultChip(
                                        label = "Off",
                                        selected = uiState.bedsideTimerMinutes == BedsideDefaults.TIMER_OFF,
                                        onClick = { viewModel.setBedsideTimerMinutes(BedsideDefaults.TIMER_OFF) },
                                    )
                                    BedsideDefaults.MINUTE_PRESETS.forEach { mins ->
                                        TimerDefaultChip(
                                            label = "$mins min",
                                            selected = uiState.bedsideTimerMinutes == mins,
                                            onClick = { viewModel.setBedsideTimerMinutes(mins) },
                                        )
                                    }
                                    TimerDefaultChip(
                                        label = "End of track",
                                        selected = uiState.bedsideTimerMinutes == BedsideDefaults.TIMER_END_OF_TRACK,
                                        onClick = { viewModel.setBedsideTimerMinutes(BedsideDefaults.TIMER_END_OF_TRACK) },
                                    )
                                }
                            }

                            HorizontalDivider(color = colors.divider)

                            Column(modifier = Modifier.padding(spacing.component)) {
                                Text(
                                    text = "Bedside brightness",
                                    style = typography.trackTitle,
                                    color = colors.primaryText,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Applies to the Bedside window only and restores on exit",
                                    style = typography.artistMetadata,
                                    color = colors.secondaryText,
                                )
                                Spacer(modifier = Modifier.height(spacing.compact))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                                    verticalArrangement = Arrangement.spacedBy(spacing.compact),
                                ) {
                                    BedsideBrightness.entries.forEach { level ->
                                        TimerDefaultChip(
                                            label = level.label,
                                            selected = uiState.bedsideBrightness == level,
                                            onClick = { viewModel.setBedsideBrightness(level) },
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.divider)

                            Column(modifier = Modifier.padding(spacing.component)) {
                                Text(
                                    text = "Bedside clock",
                                    style = typography.trackTitle,
                                    color = colors.primaryText,
                                )
                                Spacer(modifier = Modifier.height(spacing.compact))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                                    verticalArrangement = Arrangement.spacedBy(spacing.compact),
                                ) {
                                    BedsideClockFormat.entries.forEach { format ->
                                        TimerDefaultChip(
                                            label = format.label,
                                            selected = uiState.bedsideClockFormat == format,
                                            onClick = { viewModel.setBedsideClockFormat(format) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 9. Storage and cache
            item(key = "settings_storage") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.compact)) {
                    SettingsSectionHeader(
                        title = "Storage and cache",
                        description = "Clear temporary artwork or lyrics caches. Playlists, favorites, history, and your library index are never deleted.",
                    )
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .clickable { showClearArtworkConfirm = true }
                                    .padding(spacing.component),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Artwork cache",
                                        style = typography.trackTitle,
                                        color = colors.primaryText,
                                    )
                                    val sizeLabel = Formatter.formatFileSize(context, uiState.artworkCacheBytes)
                                    Text(
                                        text = uiState.artworkCacheStatusMessage
                                            ?: "$sizeLabel · cached cover thumbnails",
                                        style = typography.artistMetadata,
                                        color = if (uiState.artworkCacheStatusMessage != null) {
                                            colors.accent
                                        } else {
                                            colors.secondaryText
                                        },
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Clear artwork cache",
                                    tint = colors.secondaryText,
                                )
                            }

                            HorizontalDivider(color = colors.divider)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 64.dp)
                                    .clickable { showClearLyricsConfirm = true }
                                    .padding(spacing.component),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Lyrics cache",
                                        style = typography.trackTitle,
                                        color = colors.primaryText,
                                    )
                                    val lyricsSize = Formatter.formatFileSize(context, uiState.lyricsCacheBytes)
                                    val entryLabel = if (uiState.lyricsCacheEntryCount == 1) "entry" else "entries"
                                    Text(
                                        text = uiState.lyricsCacheStatusMessage
                                            ?: "$lyricsSize · ${uiState.lyricsCacheEntryCount} cached $entryLabel (keeps imported & pasted)",
                                        style = typography.artistMetadata,
                                        color = if (uiState.lyricsCacheStatusMessage != null) {
                                            colors.accent
                                        } else {
                                            colors.secondaryText
                                        },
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
            }

            // 10. Privacy
            item(key = "settings_privacy") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.standard)) {
                    SettingsSectionHeader(
                        title = "Privacy",
                        description = "All playback, library indexing, playlists, and artwork stay on your device.",
                    )
                    Surface(
                        shape = shapes.card,
                        color = colors.accentContainer,
                    ) {
                        Text(
                            text = "The only network use in Vayu is lyrics lookup when online lyrics sources are enabled. There are no accounts, analytics, tracking, ads, or cloud sync.",
                            style = typography.artistMetadata,
                            color = colors.onAccentContainer,
                            modifier = Modifier.padding(spacing.component),
                        )
                    }
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column {
                            PrivacyPermissionRow(
                                title = "Music and audio",
                                status = if (hasAudioPermission) "Granted" else "Not granted",
                                granted = hasAudioPermission,
                                explanation = "Required to scan and play audio files stored on your device.",
                                onClick = openAppSettings,
                            )
                            HorizontalDivider(color = colors.divider)
                            PrivacyPermissionRow(
                                title = "Notifications",
                                status = if (hasNotificationPermission) "Granted" else "Optional · off",
                                granted = hasNotificationPermission,
                                explanation = "Shows playback controls in your notification shade and lock screen.",
                                onClick = openAppSettings,
                            )
                            HorizontalDivider(color = colors.divider)
                            PrivacyPermissionRow(
                                title = "All files access",
                                status = if (hasAllFilesAccess) "Granted" else "Optional · off",
                                granted = hasAllFilesAccess,
                                explanation = "Used only to read sidecar .lrc/.txt lyrics, folder artwork, and delete files you confirm.",
                                onClick = openAllFilesSettings,
                            )
                            HorizontalDivider(color = colors.divider)
                            PrivacyPermissionRow(
                                title = "Network access",
                                status = "Lyrics lookup only",
                                granted = true,
                                explanation = "Used strictly when fetching lyrics from enabled online sources.",
                                onClick = null,
                            )
                        }
                    }
                }
            }

            // 11. About
            item(key = "settings_about") {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.compact)) {
                    SettingsSectionHeader(
                        title = "About",
                        description = "App version and open-source software notices.",
                    )
                    Surface(
                        shape = shapes.card,
                        color = colors.primarySurface,
                    ) {
                        Column {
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
                                    text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · FLAC, MP3, M4A, OGG, OPUS, WAV",
                                    style = typography.artistMetadata,
                                    color = colors.secondaryText,
                                )
                            }
                            HorizontalDivider(color = colors.divider)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable { showLicensesSheet = true }
                                    .padding(horizontal = spacing.component, vertical = spacing.compact),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Open-source licenses",
                                        style = typography.trackTitle,
                                        color = colors.primaryText,
                                    )
                                    Text(
                                        text = "Libraries used in Vayu",
                                        style = typography.artistMetadata,
                                        color = colors.secondaryText,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.secondaryText,
                                )
                            }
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
        ConfirmSettingsDialog(
            title = "Rebuild library?",
            body = "This clears the cached track index and re-reads all audio files and tags from MediaStore. Playlists and queue stay intact.",
            confirmLabel = "Rebuild",
            onConfirm = {
                showRebuildConfirm = false
                viewModel.rebuildLibrary()
            },
            onDismiss = { showRebuildConfirm = false },
        )
    }

    if (showRestoreConfirm) {
        ConfirmSettingsDialog(
            title = "Restore library defaults?",
            body = "This sets Library scope to All music, clears custom folder rules, and re-enables all default non-music exclusions.",
            confirmLabel = "Restore",
            onConfirm = {
                showRestoreConfirm = false
                viewModel.restoreLibraryDefaults()
            },
            onDismiss = { showRestoreConfirm = false },
        )
    }

    if (showClearQueueConfirm) {
        ConfirmSettingsDialog(
            title = "Clear saved queue?",
            body = "This removes all tracks from the current and saved queue. Your playlists, favorites, and library stay untouched.",
            confirmLabel = "Clear",
            onConfirm = {
                showClearQueueConfirm = false
                viewModel.clearSavedQueue()
            },
            onDismiss = { showClearQueueConfirm = false },
        )
    }

    if (showClearArtworkConfirm) {
        ConfirmSettingsDialog(
            title = "Clear artwork cache?",
            body = "This clears cached cover thumbnails. Embedded artwork, custom playlist covers, playlists, favorites, history, and your library index are not affected.",
            confirmLabel = "Clear",
            onConfirm = {
                showClearArtworkConfirm = false
                viewModel.clearArtworkCache()
            },
            onDismiss = { showClearArtworkConfirm = false },
        )
    }

    if (showClearLyricsConfirm) {
        ConfirmSettingsDialog(
            title = "Clear lyrics cache?",
            body = "This removes cached online and local lookups so tracks will be searched again when played. Lyrics you imported or pasted manually stay saved.",
            confirmLabel = "Clear",
            onConfirm = {
                showClearLyricsConfirm = false
                viewModel.clearLyricsCache()
            },
            onDismiss = { showClearLyricsConfirm = false },
        )
    }

    if (showLicensesSheet) {
        OpenSourceLicensesSheet(onDismiss = { showLicensesSheet = false })
    }
}

@Composable
private fun ConfirmSettingsDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val shapes = VayuThemeTokens.shapes

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.primarySurface,
        title = {
            Text(
                text = title,
                style = typography.sectionHeading,
                color = colors.primaryText,
            )
        },
        text = {
            Text(
                text = body,
                style = typography.body,
                color = colors.secondaryText,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = shapes.smallButton,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                ),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.secondaryText)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OpenSourceLicensesSheet(
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    val libraries = remember {
        listOf(
            "Kotlin Standard Library & Coroutines" to "JetBrains · Apache License 2.0",
            "Jetpack Compose & Material 3" to "Google AndroidX · Apache License 2.0",
            "AndroidX Core, Lifecycle, Navigation, Room, DataStore, Palette" to "Google AndroidX · Apache License 2.0",
            "AndroidX Media3 (ExoPlayer & MediaSession)" to "Google AndroidX · Apache License 2.0",
            "Dagger Hilt" to "Google · Apache License 2.0",
            "Coil (Image Loading)" to "Coil Contributors · Apache License 2.0",
            "OkHttp" to "Square · Apache License 2.0",
        )
    }

    VayuModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.largeSection),
        ) {
            Text(
                text = "Open-source licenses",
                style = typography.sectionHeading,
                color = colors.primaryText,
            )
            Spacer(modifier = Modifier.height(spacing.compact))
            Text(
                text = "Vayu is built with the following open-source libraries:",
                style = typography.artistMetadata,
                color = colors.secondaryText,
            )
            Spacer(modifier = Modifier.height(spacing.component))

            libraries.forEachIndexed { index, (name, license) ->
                if (index > 0) {
                    HorizontalDivider(color = colors.divider)
                }
                Column(modifier = Modifier.padding(vertical = spacing.standard)) {
                    Text(
                        text = name,
                        style = typography.trackTitle,
                        color = colors.primaryText,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = license,
                        style = typography.artistMetadata,
                        color = colors.secondaryText,
                    )
                }
            }
        }
    }
}

@Composable
private fun LyricsSettingsSection(
    providers: List<LyricsProviderInfo>,
    hasAllFilesAccess: Boolean,
    onOpenAllFilesSettings: () -> Unit,
    onToggleProvider: (String, Boolean) -> Unit,
    onMoveProvider: (String, Int) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Column(verticalArrangement = Arrangement.spacedBy(spacing.standard)) {
        SettingsSectionHeader(
            title = "Lyrics",
            description = "Sidecar file access and ordered lyrics sources.",
        )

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
            modifier = Modifier.size(48.dp),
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
            modifier = Modifier.size(48.dp),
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
private fun SettingsSectionHeader(
    title: String,
    description: String,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = typography.sectionHeading,
            color = colors.primaryText,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = description,
            style = typography.artistMetadata,
            color = colors.secondaryText,
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = spacing.component, vertical = spacing.compact),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = typography.trackTitle,
                color = colors.primaryText,
            )
            Text(
                text = subtitle,
                style = typography.artistMetadata,
                color = colors.secondaryText,
            )
        }
        Spacer(modifier = Modifier.width(spacing.compact))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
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
private fun SettingsRadioRow(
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
private fun SettingsRadioWithSubtitleRow(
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
private fun TimerDefaultChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val shapes = VayuThemeTokens.shapes

    Surface(
        onClick = onClick,
        shape = shapes.pill,
        color = if (selected) colors.accentContainer else colors.secondarySurface,
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = typography.supportingLabel,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) colors.onAccentContainer else colors.primaryText,
            )
        }
    }
}

@Composable
private fun PrivacyPermissionRow(
    title: String,
    status: String,
    granted: Boolean,
    explanation: String,
    onClick: (() -> Unit)?,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(spacing.component),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = typography.trackTitle,
                color = colors.primaryText,
            )
            Text(
                text = status,
                style = typography.supportingLabel,
                color = if (granted) colors.accent else colors.secondaryText,
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = explanation,
            style = typography.artistMetadata,
            color = colors.secondaryText,
        )
    }
}

private fun buildEqualizerSummary(uiState: SettingsUiState): String {
    val eq = uiState.equalizerSettings
    val caps = uiState.equalizerCapabilities
    if (caps.unavailableMessage != null && !caps.isAvailable) {
        return caps.unavailableMessage
    }
    if (!eq.enabled) return "Off · tap to adjust bands and presets"
    val presetLabel = when (eq.presetSelection.type) {
        EqualizerPresetType.FLAT -> "Flat"
        EqualizerPresetType.BUILT_IN ->
            caps.builtInPresets.firstOrNull { it.index == eq.presetSelection.builtInIndex }?.name ?: "Built-in"
        EqualizerPresetType.SAVED_CUSTOM ->
            eq.customPresets.firstOrNull { it.id == eq.presetSelection.savedCustomId }?.name ?: "Custom"
        EqualizerPresetType.CUSTOM_UNSAVED -> "Custom"
    }
    return "On · $presetLabel"
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
