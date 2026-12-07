package com.example.vayu.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.R
import com.example.vayu.core.designsystem.CoverGradientBackground
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.model.BedsideBrightness
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.BedsideDefaults
import com.example.vayu.core.model.CoverGradientStrength
import com.example.vayu.core.model.DefaultExclusionItem
import com.example.vayu.core.model.EqualizerPresetType
import com.example.vayu.core.model.FolderScopeRule
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.LyricsStyle
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.SleepTimerMode
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.ui.theme.CoverGradientRoute
import com.example.vayu.ui.theme.rememberCoverGradientStops
import com.example.vayu.ui.theme.resolveCoverGradientSource
import com.example.vayu.lyrics.model.LyricsProviderInfo
import com.example.vayu.ui.components.ActionRow
import com.example.vayu.ui.components.DetailFloatingTopBar
import com.example.vayu.ui.components.FolderPickerSheet
import com.example.vayu.ui.components.HERO_COMPACT_BAR_HEIGHT_DP
import com.example.vayu.ui.components.HomeLayoutSettingsContent
import com.example.vayu.ui.components.SettingsCard
import com.example.vayu.ui.components.SettingsRow
import com.example.vayu.ui.components.SettingsRowDivider
import com.example.vayu.ui.components.SettingsRowTrailing
import com.example.vayu.ui.components.SettingsSectionHeader
import com.example.vayu.ui.components.SettingsSectionId
import com.example.vayu.ui.components.SettingsSectionSpec
import com.example.vayu.ui.components.VayuDialog
import com.example.vayu.ui.components.VayuFilterChoiceChip
import com.example.vayu.ui.components.VayuSegmentedSelector
import com.example.vayu.ui.components.VayuSheet
import com.example.vayu.ui.components.VayuSwitch
import com.example.vayu.ui.components.buildVisibleSettingsSections
import com.example.vayu.ui.components.formatAppVersionDisplay
import com.example.vayu.ui.components.normalizeGitHubRemoteUrl
import com.example.vayu.ui.components.resolveRuntimeVersionName
import com.example.vayu.ui.components.resolveSegmentedSelectedTextColor
import kotlin.math.roundToInt

private sealed interface SettingsSheetState {
    data object LibraryScope : SettingsSheetState
    data object DefaultExclusions : SettingsSheetState
    data object ReplayGainModePicker : SettingsSheetState
    data object DefaultTimerLength : SettingsSheetState
    data object DefaultFadeDuration : SettingsSheetState
    data object BedsideTimer : SettingsSheetState
    data object BedsideBrightnessPicker : SettingsSheetState
    data object BedsideClock : SettingsSheetState
    data object LyricsSources : SettingsSheetState
    data object Licenses : SettingsSheetState
}

private enum class SettingsConfirmAction {
    REBUILD_LIBRARY,
    RESTORE_DEFAULTS,
    CLEAR_QUEUE,
    CLEAR_ARTWORK_CACHE,
    CLEAR_LYRICS_CACHE,
    CLEAR_LISTENING_HISTORY,
}

private enum class SettingsEntryKey {
    APPEARANCE_THEME_MODE,
    APPEARANCE_ARTWORK,
    APPEARANCE_NOW_PLAYING_BACKGROUND,
    APPEARANCE_COVER_GRADIENT,
    APPEARANCE_COVER_GRADIENT_STRENGTH,
    HOME_LAYOUT_EDITOR,
    LIBRARY_FOLDERS,
    LIBRARY_SCOPE,
    LIBRARY_FILTER_BANNER,
    LIBRARY_EXCLUSIONS,
    LIBRARY_RESCAN,
    LIBRARY_AUDIO_PERMISSION,
    PLAYBACK_RESUME,
    PLAYBACK_SHEET,
    PLAYBACK_EQUALIZER,
    PLAYBACK_REPLAYGAIN,
    PLAYBACK_REPLAYGAIN_MODE,
    PLAYBACK_SLEEP_TIMER,
    PLAYBACK_DEFAULT_TIMER,
    PLAYBACK_FADE_OUT,
    PLAYBACK_FADE_DURATION,
    PLAYBACK_FOCUS_KEEP_SCREEN_ON,
    PLAYBACK_BEDSIDE_TIMER,
    PLAYBACK_BEDSIDE_BRIGHTNESS,
    PLAYBACK_BEDSIDE_CLOCK,
    PLAYBACK_SAVED_QUEUE,
    PLAYBACK_BATTERY_TIP,
    PLAYBACK_NOTIFICATIONS_PERMISSION,
    LYRICS_STYLE,
    LYRICS_ALL_FILES,
    LYRICS_SOURCES,
    LYRICS_NETWORK_PRIVACY,
    ABOUT_VERSION,
    ABOUT_GITHUB,
    ABOUT_LICENSES,
    DANGER_REBUILD,
    DANGER_RESTORE,
    DANGER_CLEAR_QUEUE,
    DANGER_CLEAR_ARTWORK,
    DANGER_CLEAR_LYRICS,
    LISTENING_HISTORY_RECORD,
    LISTENING_HISTORY_COUNT,
    LISTENING_HISTORY_CLEAR,
    EXPERIMENTAL_MONTHLY_STATS,
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    contentPadding: PaddingValues,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    focusLibrary: Boolean = false,
    coverGradientSourceTrack: Track? = null,
    dynamicArtworkEnabled: Boolean = true,
    isDarkAppearance: Boolean = false,
    embeddedArtworkLoader: EmbeddedArtworkLoader? = null,
    onOpenEqualizer: () -> Unit = {},
    onOpenSleepTimer: () -> Unit = {},
    onOpenPlaybackSettings: () -> Unit = {},
    onOpenFolders: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val recordListeningHistory by viewModel.recordListeningHistory.collectAsStateWithLifecycle()
    val recordedPlaysCount by viewModel.recordedPlaysCount.collectAsStateWithLifecycle()
    val monthlyStatsEnabled by viewModel.monthlyStatsEnabled.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val density = LocalDensity.current
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing

    val listState = rememberLazyListState()
    var isReorderingHomeLayout by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf<SettingsSheetState?>(null) }
    var activeConfirm by remember { mutableStateOf<SettingsConfirmAction?>(null) }
    var showFolderPicker by remember { mutableStateOf(false) }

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

    val rawGitHubUrl = stringResource(R.string.settings_about_github_url)
    val normalizedGitHubUrl = remember(rawGitHubUrl) {
        normalizeGitHubRemoteUrl(rawGitHubUrl)
    }
    val runtimeVersionName = remember(context) {
        resolveRuntimeVersionName(context)
    }

    val visibleSections = remember(
        uiState.replayGainEnabled,
        uiState.sleepTimerFadeEnabled,
        normalizedGitHubUrl,
    ) {
        buildVisibleSettingsSections(
            listOf(
                SettingsSectionSpec(
                    id = SettingsSectionId.APPEARANCE,
                    items = listOf(
                        SettingsEntryKey.APPEARANCE_THEME_MODE,
                        SettingsEntryKey.APPEARANCE_ARTWORK,
                        SettingsEntryKey.APPEARANCE_NOW_PLAYING_BACKGROUND,
                        SettingsEntryKey.APPEARANCE_COVER_GRADIENT,
                        SettingsEntryKey.APPEARANCE_COVER_GRADIENT_STRENGTH,
                    ),
                ),
                SettingsSectionSpec(
                    id = SettingsSectionId.HOME_LAYOUT,
                    items = listOf(SettingsEntryKey.HOME_LAYOUT_EDITOR),
                ),
                SettingsSectionSpec(
                    id = SettingsSectionId.LIBRARY,
                    items = listOf(
                        SettingsEntryKey.LIBRARY_FOLDERS,
                        SettingsEntryKey.LIBRARY_SCOPE,
                        SettingsEntryKey.LIBRARY_FILTER_BANNER,
                        SettingsEntryKey.LIBRARY_EXCLUSIONS,
                        SettingsEntryKey.LIBRARY_RESCAN,
                        SettingsEntryKey.LIBRARY_AUDIO_PERMISSION,
                    ),
                ),
                SettingsSectionSpec(
                    id = SettingsSectionId.PLAYBACK,
                    items = buildList {
                        add(SettingsEntryKey.PLAYBACK_RESUME)
                        add(SettingsEntryKey.PLAYBACK_SHEET)
                        add(SettingsEntryKey.PLAYBACK_EQUALIZER)
                        add(SettingsEntryKey.PLAYBACK_REPLAYGAIN)
                        if (uiState.replayGainEnabled) {
                            add(SettingsEntryKey.PLAYBACK_REPLAYGAIN_MODE)
                        }
                        add(SettingsEntryKey.PLAYBACK_SLEEP_TIMER)
                        add(SettingsEntryKey.PLAYBACK_DEFAULT_TIMER)
                        add(SettingsEntryKey.PLAYBACK_FADE_OUT)
                        if (uiState.sleepTimerFadeEnabled) {
                            add(SettingsEntryKey.PLAYBACK_FADE_DURATION)
                        }
                        add(SettingsEntryKey.PLAYBACK_FOCUS_KEEP_SCREEN_ON)
                        add(SettingsEntryKey.PLAYBACK_BEDSIDE_TIMER)
                        add(SettingsEntryKey.PLAYBACK_BEDSIDE_BRIGHTNESS)
                        add(SettingsEntryKey.PLAYBACK_BEDSIDE_CLOCK)
                        add(SettingsEntryKey.PLAYBACK_SAVED_QUEUE)
                        add(SettingsEntryKey.PLAYBACK_BATTERY_TIP)
                        add(SettingsEntryKey.PLAYBACK_NOTIFICATIONS_PERMISSION)
                    },
                ),
                SettingsSectionSpec(
                    id = SettingsSectionId.LYRICS,
                    items = listOf(
                        SettingsEntryKey.LYRICS_STYLE,
                        SettingsEntryKey.LYRICS_ALL_FILES,
                        SettingsEntryKey.LYRICS_SOURCES,
                        SettingsEntryKey.LYRICS_NETWORK_PRIVACY,
                    ),
                ),
                SettingsSectionSpec(
                    id = SettingsSectionId.OTHER,
                    items = emptyList(),
                ),
                SettingsSectionSpec(
                    id = SettingsSectionId.ABOUT,
                    items = buildList {
                        add(SettingsEntryKey.ABOUT_VERSION)
                        if (normalizedGitHubUrl != null) {
                            add(SettingsEntryKey.ABOUT_GITHUB)
                        }
                        add(SettingsEntryKey.ABOUT_LICENSES)
                    },
                ),
                SettingsSectionSpec(
                    id = SettingsSectionId.DANGER_ZONE,
                    items = listOf(
                        SettingsEntryKey.DANGER_REBUILD,
                        SettingsEntryKey.DANGER_RESTORE,
                        SettingsEntryKey.DANGER_CLEAR_QUEUE,
                        SettingsEntryKey.DANGER_CLEAR_ARTWORK,
                        SettingsEntryKey.DANGER_CLEAR_LYRICS,
                    ),
                ),
                SettingsSectionSpec(
                    id = SettingsSectionId.LISTENING_HISTORY,
                    items = listOf(
                        SettingsEntryKey.LISTENING_HISTORY_RECORD,
                        SettingsEntryKey.LISTENING_HISTORY_COUNT,
                        SettingsEntryKey.LISTENING_HISTORY_CLEAR,
                    ),
                ),
                SettingsSectionSpec(
                    id = SettingsSectionId.EXPERIMENTAL,
                    items = listOf(
                        SettingsEntryKey.EXPERIMENTAL_MONTHLY_STATS,
                    ),
                ),
            ),
        )
    }

    LaunchedEffect(focusLibrary, visibleSections) {
        if (focusLibrary) {
            val librarySectionIdx = visibleSections.indexOfFirst { it.id == SettingsSectionId.LIBRARY }
            if (librarySectionIdx >= 0) {
                listState.animateScrollToItem(librarySectionIdx + 1)
            }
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

    val noBrowserMessage = stringResource(R.string.settings_about_github_no_browser)
    val openGitHubRepo: () -> Unit = {
        // Note: the Vayu repository is private for now; tapping opens it in the user's browser.
        val targetUrl = normalizedGitHubUrl
        if (targetUrl != null) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
            try {
                context.startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(context, noBrowserMessage, Toast.LENGTH_SHORT).show()
            }
        }
    }

    val statusBarTopPx = WindowInsets.statusBars.getTop(density)
    val compactBarThresholdPx = remember(density, statusBarTopPx) {
        statusBarTopPx + with(density) { (HERO_COMPACT_BAR_HEIGHT_DP + 12).dp.roundToPx() }
    }
    val showCompactBar by remember(listState, compactBarThresholdPx) {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                true
            } else {
                val firstVisible = listState.layoutInfo.visibleItemsInfo.firstOrNull()
                firstVisible != null &&
                    firstVisible.index == 0 &&
                    (firstVisible.offset + firstVisible.size) <= compactBarThresholdPx
            }
        }
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPadding = maxOf(
        navBarBottom + 24.dp,
        contentPadding.calculateBottomPadding() + 24.dp,
    )

    val largeTitleStyle = remember(typography.screenTitle) {
        typography.screenTitle.copy(
            fontSize = 34.sp,
            lineHeight = 42.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.04).em,
        )
    }

    val settingsTitle = stringResource(R.string.settings_title)
    val coverAppearance = if (isDarkAppearance) CoverAppearance.DARK else CoverAppearance.LIGHT
    val gradientSource = remember(coverGradientSourceTrack) {
        resolveCoverGradientSource(
            route = CoverGradientRoute.SETTINGS,
            currentTrack = coverGradientSourceTrack,
        )
    }
    val gradientStops = rememberCoverGradientStops(
        source = gradientSource,
        enabled = uiState.coverGradientEnabled,
        dynamicArtworkEnabled = uiState.dynamicArtworkEnabled && dynamicArtworkEnabled,
        appearance = coverAppearance,
        embeddedArtworkLoader = embeddedArtworkLoader,
        strength = uiState.coverGradientStrength,
    )

    Box(modifier = modifier.fillMaxSize()) {
        CoverGradientBackground(targetStops = gradientStops)

        LazyColumn(
            state = listState,
            userScrollEnabled = !isReorderingHomeLayout,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = listBottomPadding),
        ) {
            item(key = "settings_title", contentType = "settings_header") {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = SETTINGS_MAX_CONTENT_WIDTH)
                            .statusBarsPadding()
                            .padding(start = 20.dp, end = 20.dp, top = 72.dp, bottom = 4.dp),
                    ) {
                        VayuColorText(
                            text = settingsTitle,
                            style = largeTitleStyle,
                            color = { colors.primaryText },
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                }
            }

            items(
                items = visibleSections,
                key = { section -> "section_${section.id.name}" },
                contentType = { "settings_section" },
            ) { section ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = SETTINGS_MAX_CONTENT_WIDTH),
                    ) {
                        SettingsSectionHeader(
                            title = sectionTitle(section.id),
                            subtitle = sectionSubtitle(section.id),
                        )
                        SettingsCard {
                            section.items.forEachIndexed { index, entry ->
                                if (index > 0) {
                                    SettingsRowDivider()
                                }
                                SettingsEntryRow(
                                    entry = entry,
                                    uiState = uiState,
                                    recordListeningHistory = recordListeningHistory,
                                    recordedPlaysCount = recordedPlaysCount,
                                    monthlyStatsEnabled = monthlyStatsEnabled,
                                    context = context,
                                    runtimeVersionName = runtimeVersionName,
                                    hasAudioPermission = hasAudioPermission,
                                    hasNotificationPermission = hasNotificationPermission,
                                    hasAllFilesAccess = hasAllFilesAccess,
                                    onSelectThemeMode = viewModel::setThemeMode,
                                    onSelectDynamicArtwork = viewModel::setDynamicArtworkEnabled,
                                    onSelectNowPlayingBackground = viewModel::setNowPlayingBackground,
                                    onSetCoverGradientEnabled = viewModel::setCoverGradientEnabled,
                                    onSelectCoverGradientStrength = viewModel::setCoverGradientStrength,
                                    onSaveHomeSectionOrder = viewModel::setHomeSectionOrder,
                                    onSetHomeSectionVisible = viewModel::setHomeSectionVisible,
                                    onResetHomeLayout = viewModel::resetHomeLayout,
                                    onHomeLayoutDragActiveChange = { isReorderingHomeLayout = it },
                                    onSelectLyricsStyle = viewModel::setLyricsStyle,
                                    onOpenSheet = { activeSheet = it },
                                    onOpenConfirm = { activeConfirm = it },
                                    onOpenFolderPicker = {
                                        viewModel.loadDeviceFolders()
                                        showFolderPicker = true
                                    },
                                    onOpenFolders = onOpenFolders,
                                    onToggleFolderSubfolders = viewModel::toggleFolderIncludeSubfolders,
                                    onRemoveFolderRule = viewModel::removeFolderRule,
                                    onSetShowFilterBanner = viewModel::setShowFilterBanner,
                                    onRescanLibrary = viewModel::rescanLibrary,
                                    onSetResumePlayback = viewModel::setResumePlaybackEnabled,
                                    onOpenPlaybackSettings = onOpenPlaybackSettings,
                                    onOpenEqualizer = onOpenEqualizer,
                                    onSetReplayGainEnabled = viewModel::setReplayGainEnabled,
                                    onOpenSleepTimer = onOpenSleepTimer,
                                    onSetSleepTimerFadeEnabled = viewModel::setSleepTimerFadeEnabled,
                                    onSetFocusKeepScreenOn = viewModel::setFocusKeepScreenOn,
                                    onOpenAppSettings = openAppSettings,
                                    onOpenAllFilesSettings = openAllFilesSettings,
                                    onOpenGitHub = openGitHubRepo,
                                    onSetRecordListeningHistory = viewModel::setRecordListeningHistory,
                                    onSetMonthlyStatsEnabled = viewModel::setMonthlyStatsEnabled,
                                )
                            }
                        }
                    }
                }
            }
        }

        DetailFloatingTopBar(
            title = settingsTitle,
            showCompactBar = showCompactBar,
            showBackButton = true,
            onBackClick = onNavigateBack,
            moreContentDescription = "",
            showMoreButton = false,
            useThemeSurfaceButtons = true,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }

    when (activeSheet) {
        SettingsSheetState.LibraryScope -> {
            LibraryScopeSheet(
                activeMode = uiState.scopeConfig.mode,
                onSelectMode = { mode ->
                    viewModel.setScopeMode(mode)
                    activeSheet = null
                },
                onDismiss = { activeSheet = null },
            )
        }
        SettingsSheetState.DefaultExclusions -> {
            DefaultExclusionsSheet(
                items = uiState.defaultExclusions,
                onToggleItem = viewModel::setDefaultExclusionEnabled,
                onDismiss = { activeSheet = null },
            )
        }
        SettingsSheetState.ReplayGainModePicker -> {
            ReplayGainModeSheet(
                selectedMode = uiState.replayGainMode,
                onSelectMode = { mode ->
                    viewModel.setReplayGainMode(mode)
                    activeSheet = null
                },
                onDismiss = { activeSheet = null },
            )
        }
        SettingsSheetState.DefaultTimerLength -> {
            DefaultTimerLengthSheet(
                defaultMinutes = uiState.sleepTimerDefaultMinutes,
                defaultEndOfTrack = uiState.sleepTimerDefaultEndOfTrack,
                onSelectMinutes = { mins ->
                    viewModel.setSleepTimerDefaultMinutes(mins)
                    activeSheet = null
                },
                onSelectEndOfTrack = {
                    viewModel.setSleepTimerDefaultEndOfTrack()
                    activeSheet = null
                },
                onDismiss = { activeSheet = null },
            )
        }
        SettingsSheetState.DefaultFadeDuration -> {
            DefaultFadeDurationSheet(
                durationSec = uiState.sleepTimerFadeDurationSec,
                onChangeDurationSec = viewModel::setSleepTimerFadeDurationSec,
                onDismiss = { activeSheet = null },
            )
        }
        SettingsSheetState.BedsideTimer -> {
            BedsideTimerSheet(
                selectedMinutes = uiState.bedsideTimerMinutes,
                onSelectMinutes = { mins ->
                    viewModel.setBedsideTimerMinutes(mins)
                    activeSheet = null
                },
                onDismiss = { activeSheet = null },
            )
        }
        SettingsSheetState.BedsideBrightnessPicker -> {
            BedsideBrightnessSheet(
                selectedBrightness = uiState.bedsideBrightness,
                onSelectBrightness = { brightness ->
                    viewModel.setBedsideBrightness(brightness)
                    activeSheet = null
                },
                onDismiss = { activeSheet = null },
            )
        }
        SettingsSheetState.BedsideClock -> {
            BedsideClockSheet(
                selectedFormat = uiState.bedsideClockFormat,
                onSelectFormat = { format ->
                    viewModel.setBedsideClockFormat(format)
                    activeSheet = null
                },
                onDismiss = { activeSheet = null },
            )
        }
        SettingsSheetState.LyricsSources -> {
            LyricsSourcesSheet(
                providers = uiState.lyricsProviders,
                onToggleProvider = viewModel::setLyricsProviderEnabled,
                onMoveProvider = viewModel::moveLyricsProvider,
                onDismiss = { activeSheet = null },
            )
        }
        SettingsSheetState.Licenses -> {
            OpenSourceLicensesSheet(onDismiss = { activeSheet = null })
        }
        null -> Unit
    }

    if (showFolderPicker && uiState.scopeConfig.mode != LibraryScopeMode.ALL) {
        val activeMode = uiState.scopeConfig.mode
        FolderPickerSheet(
            title = stringResource(
                if (activeMode == LibraryScopeMode.WHITELIST) {
                    R.string.settings_library_picker_include
                } else {
                    R.string.settings_library_picker_exclude
                },
            ),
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

    when (activeConfirm) {
        SettingsConfirmAction.REBUILD_LIBRARY -> {
            VayuDialog(
                title = stringResource(R.string.settings_rebuild_dialog_title),
                body = stringResource(R.string.settings_rebuild_dialog_body),
                confirmLabel = stringResource(R.string.settings_rebuild_confirm),
                dismissLabel = stringResource(R.string.action_cancel),
                isDestructive = true,
                onConfirm = {
                    activeConfirm = null
                    viewModel.rebuildLibrary()
                },
                onDismissRequest = { activeConfirm = null },
            )
        }
        SettingsConfirmAction.RESTORE_DEFAULTS -> {
            VayuDialog(
                title = stringResource(R.string.settings_restore_dialog_title),
                body = stringResource(R.string.settings_restore_dialog_body),
                confirmLabel = stringResource(R.string.settings_restore_confirm),
                dismissLabel = stringResource(R.string.action_cancel),
                isDestructive = true,
                onConfirm = {
                    activeConfirm = null
                    viewModel.restoreLibraryDefaults()
                },
                onDismissRequest = { activeConfirm = null },
            )
        }
        SettingsConfirmAction.CLEAR_QUEUE -> {
            VayuDialog(
                title = stringResource(R.string.settings_clear_queue_dialog_title),
                body = stringResource(R.string.settings_clear_queue_dialog_body),
                confirmLabel = stringResource(R.string.action_clear),
                dismissLabel = stringResource(R.string.action_cancel),
                isDestructive = true,
                onConfirm = {
                    activeConfirm = null
                    viewModel.clearSavedQueue()
                },
                onDismissRequest = { activeConfirm = null },
            )
        }
        SettingsConfirmAction.CLEAR_ARTWORK_CACHE -> {
            VayuDialog(
                title = stringResource(R.string.settings_clear_artwork_dialog_title),
                body = stringResource(R.string.settings_clear_artwork_dialog_body),
                confirmLabel = stringResource(R.string.action_clear),
                dismissLabel = stringResource(R.string.action_cancel),
                isDestructive = true,
                onConfirm = {
                    activeConfirm = null
                    viewModel.clearArtworkCache()
                },
                onDismissRequest = { activeConfirm = null },
            )
        }
        SettingsConfirmAction.CLEAR_LYRICS_CACHE -> {
            VayuDialog(
                title = stringResource(R.string.settings_clear_lyrics_dialog_title),
                body = stringResource(R.string.settings_clear_lyrics_dialog_body),
                confirmLabel = stringResource(R.string.action_clear),
                dismissLabel = stringResource(R.string.action_cancel),
                isDestructive = true,
                onConfirm = {
                    activeConfirm = null
                    viewModel.clearLyricsCache()
                },
                onDismissRequest = { activeConfirm = null },
            )
        }
        SettingsConfirmAction.CLEAR_LISTENING_HISTORY -> {
            VayuDialog(
                title = stringResource(R.string.settings_clear_listening_history_dialog_title),
                body = stringResource(R.string.settings_clear_listening_history_dialog_body),
                confirmLabel = stringResource(R.string.action_clear),
                dismissLabel = stringResource(R.string.action_cancel),
                isDestructive = true,
                onConfirm = {
                    activeConfirm = null
                    viewModel.clearListeningHistory()
                },
                onDismissRequest = { activeConfirm = null },
            )
        }
        null -> Unit
    }
}

@Composable
private fun sectionTitle(id: SettingsSectionId): String = when (id) {
    SettingsSectionId.APPEARANCE -> stringResource(R.string.settings_section_appearance)
    SettingsSectionId.HOME_LAYOUT -> stringResource(R.string.settings_section_home_layout)
    SettingsSectionId.LIBRARY -> stringResource(R.string.settings_section_library)
    SettingsSectionId.PLAYBACK -> stringResource(R.string.settings_section_playback)
    SettingsSectionId.LYRICS -> stringResource(R.string.settings_section_lyrics)
    SettingsSectionId.OTHER -> ""
    SettingsSectionId.ABOUT -> stringResource(R.string.settings_section_about)
    SettingsSectionId.DANGER_ZONE -> stringResource(R.string.settings_section_danger_zone)
    SettingsSectionId.LISTENING_HISTORY -> stringResource(R.string.settings_section_listening_history)
    SettingsSectionId.EXPERIMENTAL -> stringResource(R.string.settings_section_experimental)
}

@Composable
private fun sectionSubtitle(id: SettingsSectionId): String? = when (id) {
    SettingsSectionId.HOME_LAYOUT -> stringResource(R.string.settings_home_layout_subtitle)
    else -> null
}

@Composable
private fun SettingsEntryRow(
    entry: SettingsEntryKey,
    uiState: SettingsUiState,
    recordListeningHistory: Boolean,
    recordedPlaysCount: Int,
    monthlyStatsEnabled: Boolean,
    context: Context,
    runtimeVersionName: String?,
    hasAudioPermission: Boolean,
    hasNotificationPermission: Boolean,
    hasAllFilesAccess: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectDynamicArtwork: (Boolean) -> Unit,
    onSelectNowPlayingBackground: (NowPlayingBackground) -> Unit,
    onSetCoverGradientEnabled: (Boolean) -> Unit,
    onSelectCoverGradientStrength: (CoverGradientStrength) -> Unit,
    onSaveHomeSectionOrder: (List<String>) -> Unit,
    onSetHomeSectionVisible: (String, Boolean) -> Unit,
    onResetHomeLayout: () -> Unit,
    onHomeLayoutDragActiveChange: (Boolean) -> Unit,
    onSelectLyricsStyle: (LyricsStyle) -> Unit,
    onOpenSheet: (SettingsSheetState) -> Unit,
    onOpenConfirm: (SettingsConfirmAction) -> Unit,
    onOpenFolderPicker: () -> Unit,
    onOpenFolders: () -> Unit,
    onToggleFolderSubfolders: (LibraryScopeMode, String) -> Unit,
    onRemoveFolderRule: (LibraryScopeMode, String) -> Unit,
    onSetShowFilterBanner: (Boolean) -> Unit,
    onRescanLibrary: () -> Unit,
    onSetResumePlayback: (Boolean) -> Unit,
    onOpenPlaybackSettings: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onSetReplayGainEnabled: (Boolean) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onSetSleepTimerFadeEnabled: (Boolean) -> Unit,
    onSetFocusKeepScreenOn: (Boolean) -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenAllFilesSettings: () -> Unit,
    onOpenGitHub: () -> Unit,
    onSetRecordListeningHistory: (Boolean) -> Unit,
    onSetMonthlyStatsEnabled: (Boolean) -> Unit,
) {
    when (entry) {
        SettingsEntryKey.APPEARANCE_THEME_MODE -> {
            val options = listOf(
                stringResource(R.string.settings_theme_mode_system),
                stringResource(R.string.settings_theme_mode_light),
                stringResource(R.string.settings_theme_mode_dark),
            )
            val selectedIdx = when (uiState.themeMode) {
                ThemeMode.SYSTEM -> 0
                ThemeMode.LIGHT -> 1
                ThemeMode.DARK -> 2
            }
            SettingsRow(
                icon = VayuIcons.Contrast,
                title = stringResource(R.string.settings_theme_mode_title),
                description = stringResource(R.string.settings_theme_mode_desc),
                belowContent = {
                    VayuSegmentedSelector(
                        options = options,
                        selectedIndex = selectedIdx,
                        onSelect = { idx ->
                            val next = when (idx) {
                                1 -> ThemeMode.LIGHT
                                2 -> ThemeMode.DARK
                                else -> ThemeMode.SYSTEM
                            }
                            onSelectThemeMode(next)
                        },
                    )
                },
            )
        }

        SettingsEntryKey.APPEARANCE_ARTWORK -> {
            val options = listOf(
                stringResource(R.string.settings_artwork_default),
                stringResource(R.string.settings_artwork_dynamic),
            )
            val selectedIdx = if (uiState.dynamicArtworkEnabled) 1 else 0
            SettingsRow(
                icon = VayuIcons.Palette,
                title = stringResource(R.string.settings_artwork_title),
                description = stringResource(R.string.settings_artwork_desc),
                belowContent = {
                    VayuSegmentedSelector(
                        options = options,
                        selectedIndex = selectedIdx,
                        onSelect = { idx -> onSelectDynamicArtwork(idx == 1) },
                    )
                },
            )
        }

        SettingsEntryKey.APPEARANCE_NOW_PLAYING_BACKGROUND -> {
            val options = listOf(
                stringResource(R.string.settings_now_playing_background_cover_fill),
                stringResource(R.string.settings_now_playing_background_gradient_mesh),
                stringResource(R.string.settings_now_playing_background_plain_black),
            )
            val selectedIdx = when (uiState.nowPlayingBackground) {
                NowPlayingBackground.COVER_FILL -> 0
                NowPlayingBackground.GRADIENT_MESH -> 1
                NowPlayingBackground.PLAIN_BLACK -> 2
            }
            SettingsRow(
                icon = VayuIcons.Image,
                title = stringResource(R.string.settings_now_playing_background_title),
                description = stringResource(R.string.settings_now_playing_background_desc),
                belowContent = {
                    VayuSegmentedSelector(
                        options = options,
                        selectedIndex = selectedIdx,
                        onSelect = { idx ->
                            val next = when (idx) {
                                1 -> NowPlayingBackground.GRADIENT_MESH
                                2 -> NowPlayingBackground.PLAIN_BLACK
                                else -> NowPlayingBackground.COVER_FILL
                            }
                            onSelectNowPlayingBackground(next)
                        },
                    )
                },
            )
        }

        SettingsEntryKey.APPEARANCE_COVER_GRADIENT -> {
            SettingsRow(
                icon = VayuIcons.Palette,
                title = stringResource(R.string.settings_cover_gradient_title),
                description = stringResource(R.string.settings_cover_gradient_desc),
                trailing = SettingsRowTrailing.Switch(
                    checked = uiState.coverGradientEnabled,
                    onCheckedChange = onSetCoverGradientEnabled,
                ),
            )
        }

        SettingsEntryKey.APPEARANCE_COVER_GRADIENT_STRENGTH -> {
            val options = listOf(
                stringResource(R.string.settings_cover_gradient_strength_soft),
                stringResource(R.string.settings_cover_gradient_strength_normal),
                stringResource(R.string.settings_cover_gradient_strength_vivid),
            )
            val selectedIdx = when (uiState.coverGradientStrength) {
                CoverGradientStrength.SOFT -> 0
                CoverGradientStrength.NORMAL -> 1
                CoverGradientStrength.VIVID -> 2
            }
            SettingsRow(
                icon = VayuIcons.Palette,
                title = stringResource(R.string.settings_cover_gradient_strength_title),
                description = stringResource(R.string.settings_cover_gradient_strength_desc),
                enabled = uiState.coverGradientEnabled,
                dimBelowContent = false,
                belowContent = {
                    VayuSegmentedSelector(
                        options = options,
                        selectedIndex = selectedIdx,
                        enabled = uiState.coverGradientEnabled,
                        onSelect = { idx ->
                            val next = when (idx) {
                                0 -> CoverGradientStrength.SOFT
                                2 -> CoverGradientStrength.VIVID
                                else -> CoverGradientStrength.NORMAL
                            }
                            onSelectCoverGradientStrength(next)
                        },
                    )
                },
            )
        }

        SettingsEntryKey.HOME_LAYOUT_EDITOR -> {
            HomeLayoutSettingsContent(
                homeLayout = uiState.homeLayout,
                onSaveOrder = onSaveHomeSectionOrder,
                onToggleSectionVisible = onSetHomeSectionVisible,
                onResetToDefault = onResetHomeLayout,
                onDragActiveChange = onHomeLayoutDragActiveChange,
            )
        }

        SettingsEntryKey.LIBRARY_FOLDERS -> {
            SettingsRow(
                icon = VayuIcons.Folders,
                title = stringResource(R.string.settings_library_folders_action_title),
                description = stringResource(R.string.settings_library_folders_action_desc),
                trailing = SettingsRowTrailing.Chevron(),
                onClick = onOpenFolders,
            )
        }

        SettingsEntryKey.LIBRARY_SCOPE -> {
            val scopeConfig = uiState.scopeConfig
            val activeMode = scopeConfig.mode
            val activeRules = scopeConfig.activeRules
            val scopeValue = when (activeMode) {
                LibraryScopeMode.ALL -> stringResource(R.string.settings_library_scope_value_all)
                LibraryScopeMode.WHITELIST -> stringResource(
                    R.string.settings_library_scope_value_whitelist,
                    activeRules.size,
                )
                LibraryScopeMode.BLACKLIST -> stringResource(
                    R.string.settings_library_scope_value_blacklist,
                    activeRules.size,
                )
            }
            SettingsRow(
                icon = VayuIcons.Folders,
                title = stringResource(R.string.settings_library_scope_title),
                description = scopeConfig.activeFilterSummary(),
                trailing = SettingsRowTrailing.Value(
                    value = scopeValue,
                    highlightValue = scopeConfig.isFilterActive,
                ),
                onClick = { onOpenSheet(SettingsSheetState.LibraryScope) },
                belowContent = if (activeMode != LibraryScopeMode.ALL) {
                    {
                        FolderRulesInlineSection(
                            mode = activeMode,
                            rules = activeRules,
                            onBrowseFolders = onOpenFolderPicker,
                            onToggleSubfolders = { path -> onToggleFolderSubfolders(activeMode, path) },
                            onRemoveRule = { path -> onRemoveFolderRule(activeMode, path) },
                        )
                    }
                } else {
                    null
                },
            )
        }

        SettingsEntryKey.LIBRARY_FILTER_BANNER -> {
            SettingsRow(
                icon = VayuIcons.Filters,
                title = stringResource(R.string.settings_show_filter_banner_title),
                description = stringResource(R.string.settings_show_filter_banner_desc),
                trailing = SettingsRowTrailing.Switch(
                    checked = !uiState.hasSeenScopeExplanation,
                    onCheckedChange = onSetShowFilterBanner,
                ),
            )
        }

        SettingsEntryKey.LIBRARY_EXCLUSIONS -> {
            val enabledCount = uiState.defaultExclusions.count { it.isEnabled }
            val totalExclusions = uiState.defaultExclusions.size
            SettingsRow(
                icon = VayuIcons.Filters,
                title = stringResource(R.string.settings_exclusions_title),
                description = stringResource(R.string.settings_exclusions_desc),
                trailing = SettingsRowTrailing.Value(
                    value = stringResource(R.string.settings_exclusions_value, enabledCount, totalExclusions),
                ),
                onClick = { onOpenSheet(SettingsSheetState.DefaultExclusions) },
            )
        }

        SettingsEntryKey.LIBRARY_RESCAN -> {
            val isScanning = uiState.syncState.isScanning
            val baseDesc = if (isScanning) {
                stringResource(R.string.settings_rescan_scanning)
            } else {
                val base = if (uiState.totalTrackCount != uiState.trackCount) {
                    stringResource(
                        R.string.settings_rescan_visible_and_indexed,
                        uiState.trackCount,
                        uiState.totalTrackCount,
                    )
                } else {
                    stringResource(R.string.settings_rescan_visible_only, uiState.trackCount)
                }
                if (uiState.syncState.skippedUnsupportedCount > 0) {
                    base + stringResource(
                        R.string.settings_rescan_skipped_suffix,
                        uiState.syncState.skippedUnsupportedCount,
                    )
                } else {
                    base
                }
            }
            SettingsRow(
                icon = VayuIcons.Refresh,
                title = stringResource(R.string.settings_rescan_title),
                description = baseDesc,
                trailing = if (isScanning) SettingsRowTrailing.Loading else SettingsRowTrailing.Chevron(),
                enabled = !isScanning,
                onClick = onRescanLibrary,
            )
        }

        SettingsEntryKey.LIBRARY_AUDIO_PERMISSION -> {
            SettingsRow(
                icon = VayuIcons.Shield,
                title = stringResource(R.string.settings_perm_audio_title),
                description = stringResource(R.string.settings_perm_audio_desc),
                trailing = SettingsRowTrailing.Value(
                    value = stringResource(
                        if (hasAudioPermission) R.string.settings_perm_granted else R.string.settings_perm_not_granted,
                    ),
                    highlightValue = hasAudioPermission,
                ),
                onClick = onOpenAppSettings,
            )
        }

        SettingsEntryKey.PLAYBACK_RESUME -> {
            SettingsRow(
                icon = VayuIcons.PlayCircle,
                title = stringResource(R.string.settings_resume_playback_title),
                description = stringResource(R.string.settings_resume_playback_desc),
                trailing = SettingsRowTrailing.Switch(
                    checked = uiState.resumePlaybackEnabled,
                    onCheckedChange = onSetResumePlayback,
                ),
            )
        }

        SettingsEntryKey.PLAYBACK_SHEET -> {
            SettingsRow(
                icon = VayuIcons.Settings,
                title = stringResource(R.string.settings_playback_sheet_title),
                description = stringResource(R.string.settings_playback_sheet_desc),
                trailing = SettingsRowTrailing.Chevron(),
                onClick = onOpenPlaybackSettings,
            )
        }

        SettingsEntryKey.PLAYBACK_EQUALIZER -> {
            SettingsRow(
                icon = VayuIcons.Equalizer,
                title = stringResource(R.string.settings_equalizer_title),
                description = buildEqualizerSummary(uiState),
                trailing = SettingsRowTrailing.Chevron(),
                onClick = onOpenEqualizer,
            )
        }

        SettingsEntryKey.PLAYBACK_REPLAYGAIN -> {
            SettingsRow(
                icon = VayuIcons.Volume,
                title = stringResource(R.string.settings_replaygain_title),
                description = stringResource(R.string.settings_replaygain_desc),
                trailing = SettingsRowTrailing.Switch(
                    checked = uiState.replayGainEnabled,
                    onCheckedChange = onSetReplayGainEnabled,
                ),
            )
        }

        SettingsEntryKey.PLAYBACK_REPLAYGAIN_MODE -> {
            val modeLabel = stringResource(
                if (uiState.replayGainMode == ReplayGainMode.TRACK) {
                    R.string.settings_replaygain_track
                } else {
                    R.string.settings_replaygain_album
                },
            )
            SettingsRow(
                icon = VayuIcons.Volume,
                title = stringResource(R.string.settings_replaygain_mode_title),
                description = stringResource(R.string.settings_replaygain_mode_desc),
                trailing = SettingsRowTrailing.Value(value = modeLabel),
                onClick = { onOpenSheet(SettingsSheetState.ReplayGainModePicker) },
            )
        }

        SettingsEntryKey.PLAYBACK_SLEEP_TIMER -> {
            val timerDescription = if (uiState.sleepTimerState.isActive) {
                if (uiState.sleepTimerState.mode == SleepTimerMode.END_OF_TRACK) {
                    stringResource(R.string.settings_sleep_timer_active_eot)
                } else {
                    stringResource(R.string.settings_sleep_timer_active)
                }
            } else {
                stringResource(R.string.settings_sleep_timer_idle)
            }
            SettingsRow(
                icon = VayuIcons.Moon,
                title = stringResource(R.string.settings_sleep_timer_title),
                description = timerDescription,
                trailing = SettingsRowTrailing.Chevron(),
                onClick = onOpenSleepTimer,
            )
        }

        SettingsEntryKey.PLAYBACK_DEFAULT_TIMER -> {
            val valueLabel = if (uiState.sleepTimerDefaultEndOfTrack) {
                stringResource(R.string.settings_timer_end_of_track)
            } else {
                stringResource(R.string.settings_timer_minutes, uiState.sleepTimerDefaultMinutes)
            }
            SettingsRow(
                icon = VayuIcons.Moon,
                title = stringResource(R.string.settings_default_timer_title),
                description = stringResource(R.string.settings_default_timer_desc),
                trailing = SettingsRowTrailing.Value(value = valueLabel),
                onClick = { onOpenSheet(SettingsSheetState.DefaultTimerLength) },
            )
        }

        SettingsEntryKey.PLAYBACK_FADE_OUT -> {
            SettingsRow(
                icon = VayuIcons.Volume,
                title = stringResource(R.string.settings_fade_out_title),
                description = stringResource(
                    if (uiState.sleepTimerFadeEnabled) {
                        R.string.settings_fade_out_desc_on
                    } else {
                        R.string.settings_fade_out_desc_off
                    },
                ),
                trailing = SettingsRowTrailing.Switch(
                    checked = uiState.sleepTimerFadeEnabled,
                    onCheckedChange = onSetSleepTimerFadeEnabled,
                ),
            )
        }

        SettingsEntryKey.PLAYBACK_FADE_DURATION -> {
            SettingsRow(
                icon = VayuIcons.Volume,
                title = stringResource(R.string.settings_fade_duration_title),
                description = stringResource(R.string.settings_fade_duration_desc),
                trailing = SettingsRowTrailing.Value(
                    value = stringResource(
                        R.string.settings_fade_duration_value,
                        uiState.sleepTimerFadeDurationSec,
                    ),
                ),
                onClick = { onOpenSheet(SettingsSheetState.DefaultFadeDuration) },
            )
        }

        SettingsEntryKey.PLAYBACK_FOCUS_KEEP_SCREEN_ON -> {
            SettingsRow(
                icon = VayuIcons.Focus,
                title = stringResource(R.string.settings_focus_keep_screen_on_title),
                description = stringResource(R.string.settings_focus_keep_screen_on_desc),
                trailing = SettingsRowTrailing.Switch(
                    checked = uiState.focusKeepScreenOn,
                    onCheckedChange = onSetFocusKeepScreenOn,
                ),
            )
        }

        SettingsEntryKey.PLAYBACK_BEDSIDE_TIMER -> {
            val valueLabel = when (uiState.bedsideTimerMinutes) {
                BedsideDefaults.TIMER_OFF -> stringResource(R.string.settings_timer_off)
                BedsideDefaults.TIMER_END_OF_TRACK -> stringResource(R.string.settings_timer_end_of_track)
                else -> stringResource(R.string.settings_timer_minutes, uiState.bedsideTimerMinutes)
            }
            SettingsRow(
                icon = VayuIcons.Bedside,
                title = stringResource(R.string.settings_bedside_timer_title),
                description = stringResource(R.string.settings_bedside_timer_desc),
                trailing = SettingsRowTrailing.Value(value = valueLabel),
                onClick = { onOpenSheet(SettingsSheetState.BedsideTimer) },
            )
        }

        SettingsEntryKey.PLAYBACK_BEDSIDE_BRIGHTNESS -> {
            SettingsRow(
                icon = VayuIcons.Bedside,
                title = stringResource(R.string.settings_bedside_brightness_title),
                description = stringResource(R.string.settings_bedside_brightness_desc),
                trailing = SettingsRowTrailing.Value(value = uiState.bedsideBrightness.label),
                onClick = { onOpenSheet(SettingsSheetState.BedsideBrightnessPicker) },
            )
        }

        SettingsEntryKey.PLAYBACK_BEDSIDE_CLOCK -> {
            SettingsRow(
                icon = VayuIcons.Bedside,
                title = stringResource(R.string.settings_bedside_clock_title),
                description = stringResource(R.string.settings_bedside_clock_desc),
                trailing = SettingsRowTrailing.Value(value = uiState.bedsideClockFormat.label),
                onClick = { onOpenSheet(SettingsSheetState.BedsideClock) },
            )
        }

        SettingsEntryKey.PLAYBACK_SAVED_QUEUE -> {
            val count = uiState.persistedQueueCount
            val countText = when (count) {
                0 -> stringResource(R.string.settings_saved_queue_empty)
                1 -> stringResource(R.string.settings_saved_queue_one)
                else -> stringResource(R.string.settings_saved_queue_many, count)
            }
            val restoreText = stringResource(
                if (uiState.resumePlaybackEnabled) {
                    R.string.settings_saved_queue_restore_on
                } else {
                    R.string.settings_saved_queue_restore_off
                },
            )
            SettingsRow(
                icon = VayuIcons.Queue,
                title = countText,
                description = restoreText,
            )
        }

        SettingsEntryKey.PLAYBACK_BATTERY_TIP -> {
            SettingsRow(
                icon = VayuIcons.Battery,
                title = stringResource(R.string.settings_battery_tip_title),
                description = stringResource(R.string.settings_battery_tip_desc),
                trailing = SettingsRowTrailing.Value(
                    value = stringResource(R.string.settings_battery_tip_value),
                ),
                onClick = onOpenAppSettings,
            )
        }

        SettingsEntryKey.PLAYBACK_NOTIFICATIONS_PERMISSION -> {
            SettingsRow(
                icon = VayuIcons.Bell,
                title = stringResource(R.string.settings_perm_notifications_title),
                description = stringResource(R.string.settings_perm_notifications_desc),
                trailing = SettingsRowTrailing.Value(
                    value = stringResource(
                        if (hasNotificationPermission) {
                            R.string.settings_perm_granted
                        } else {
                            R.string.settings_perm_optional_off
                        },
                    ),
                    highlightValue = hasNotificationPermission,
                ),
                onClick = onOpenAppSettings,
            )
        }

        SettingsEntryKey.LYRICS_STYLE -> {
            val options = listOf(
                stringResource(R.string.settings_lyrics_style_fancy),
                stringResource(R.string.settings_lyrics_style_classic),
            )
            val selectedIdx = when (uiState.lyricsStyle) {
                LyricsStyle.FANCY -> 0
                LyricsStyle.CLASSIC -> 1
            }
            SettingsRow(
                icon = VayuIcons.Lyrics,
                title = stringResource(R.string.settings_lyrics_style_title),
                description = stringResource(R.string.settings_lyrics_style_desc),
                belowContent = {
                    VayuSegmentedSelector(
                        options = options,
                        selectedIndex = selectedIdx,
                        onSelect = { idx ->
                            val next = if (idx == 1) LyricsStyle.CLASSIC else LyricsStyle.FANCY
                            onSelectLyricsStyle(next)
                        },
                    )
                },
            )
        }

        SettingsEntryKey.LYRICS_ALL_FILES -> {
            SettingsRow(
                icon = VayuIcons.Shield,
                title = stringResource(R.string.settings_all_files_title),
                description = stringResource(R.string.settings_all_files_desc),
                trailing = SettingsRowTrailing.Value(
                    value = stringResource(
                        if (hasAllFilesAccess) {
                            R.string.settings_perm_granted
                        } else {
                            R.string.settings_perm_optional_off
                        },
                    ),
                    highlightValue = hasAllFilesAccess,
                ),
                onClick = onOpenAllFilesSettings,
            )
        }

        SettingsEntryKey.LYRICS_SOURCES -> {
            val enabledCount = uiState.lyricsProviders.count { it.isEnabled }
            val totalCount = uiState.lyricsProviders.size
            SettingsRow(
                icon = VayuIcons.Lyrics,
                title = stringResource(R.string.settings_lyrics_sources_title),
                description = stringResource(R.string.settings_lyrics_sources_desc),
                trailing = SettingsRowTrailing.Value(
                    value = stringResource(
                        R.string.settings_lyrics_sources_value,
                        enabledCount,
                        totalCount,
                    ),
                ),
                onClick = { onOpenSheet(SettingsSheetState.LyricsSources) },
            )
        }

        SettingsEntryKey.LYRICS_NETWORK_PRIVACY -> {
            SettingsRow(
                icon = VayuIcons.Shield,
                title = stringResource(R.string.settings_network_privacy_title),
                description = stringResource(R.string.settings_network_privacy_desc),
                trailing = SettingsRowTrailing.Value(
                    value = stringResource(R.string.settings_network_privacy_value),
                    showChevron = false,
                    highlightValue = true,
                ),
            )
        }

        SettingsEntryKey.ABOUT_VERSION -> {
            val versionLabel = formatAppVersionDisplay(runtimeVersionName)
            val codecsLabel = stringResource(R.string.settings_about_codecs_desc)
            SettingsRow(
                icon = VayuIcons.Info,
                title = stringResource(R.string.settings_about_app_title),
                description = stringResource(
                    R.string.settings_about_version_line,
                    versionLabel,
                    codecsLabel,
                ),
            )
        }

        SettingsEntryKey.ABOUT_GITHUB -> {
            SettingsRow(
                icon = VayuIcons.Document,
                title = stringResource(R.string.settings_about_github_title),
                description = stringResource(R.string.settings_about_github_desc),
                trailing = SettingsRowTrailing.Chevron(icon = VayuIcons.ExternalLink),
                onClick = onOpenGitHub,
                actionContentDescription = stringResource(R.string.settings_about_github_cd),
            )
        }

        SettingsEntryKey.ABOUT_LICENSES -> {
            SettingsRow(
                icon = VayuIcons.Document,
                title = stringResource(R.string.settings_about_licenses_title),
                description = stringResource(R.string.settings_about_licenses_desc),
                trailing = SettingsRowTrailing.Chevron(),
                onClick = { onOpenSheet(SettingsSheetState.Licenses) },
            )
        }

        SettingsEntryKey.DANGER_REBUILD -> {
            SettingsRow(
                icon = VayuIcons.Rebuild,
                title = stringResource(R.string.settings_rebuild_title),
                description = stringResource(R.string.settings_rebuild_desc),
                trailing = SettingsRowTrailing.Chevron(),
                isDestructive = true,
                enabled = !uiState.syncState.isScanning,
                onClick = { onOpenConfirm(SettingsConfirmAction.REBUILD_LIBRARY) },
            )
        }

        SettingsEntryKey.DANGER_RESTORE -> {
            SettingsRow(
                icon = VayuIcons.Restore,
                title = stringResource(R.string.settings_restore_title),
                description = stringResource(R.string.settings_restore_desc),
                trailing = SettingsRowTrailing.Chevron(),
                isDestructive = true,
                enabled = !uiState.syncState.isScanning,
                onClick = { onOpenConfirm(SettingsConfirmAction.RESTORE_DEFAULTS) },
            )
        }

        SettingsEntryKey.DANGER_CLEAR_QUEUE -> {
            val hasQueue = uiState.persistedQueueCount > 0
            SettingsRow(
                icon = VayuIcons.Delete,
                title = stringResource(R.string.settings_clear_queue_title),
                description = stringResource(
                    if (hasQueue) {
                        R.string.settings_clear_queue_desc
                    } else {
                        R.string.settings_clear_queue_empty_desc
                    },
                ),
                trailing = SettingsRowTrailing.Chevron(),
                isDestructive = true,
                enabled = hasQueue,
                onClick = { onOpenConfirm(SettingsConfirmAction.CLEAR_QUEUE) },
            )
        }

        SettingsEntryKey.DANGER_CLEAR_ARTWORK -> {
            val sizeLabel = Formatter.formatFileSize(context, uiState.artworkCacheBytes)
            val description = uiState.artworkCacheStatusMessage
                ?: stringResource(R.string.settings_clear_artwork_desc, sizeLabel)
            SettingsRow(
                icon = VayuIcons.Delete,
                title = stringResource(R.string.settings_clear_artwork_title),
                description = description,
                trailing = SettingsRowTrailing.Chevron(),
                isDestructive = true,
                onClick = { onOpenConfirm(SettingsConfirmAction.CLEAR_ARTWORK_CACHE) },
            )
        }

        SettingsEntryKey.DANGER_CLEAR_LYRICS -> {
            val lyricsSize = Formatter.formatFileSize(context, uiState.lyricsCacheBytes)
            val description = uiState.lyricsCacheStatusMessage
                ?: if (uiState.lyricsCacheEntryCount == 1) {
                    stringResource(R.string.settings_clear_lyrics_desc_one, lyricsSize)
                } else {
                    stringResource(
                        R.string.settings_clear_lyrics_desc_many,
                        lyricsSize,
                        uiState.lyricsCacheEntryCount,
                    )
                }
            SettingsRow(
                icon = VayuIcons.Delete,
                title = stringResource(R.string.settings_clear_lyrics_title),
                description = description,
                trailing = SettingsRowTrailing.Chevron(),
                isDestructive = true,
                onClick = { onOpenConfirm(SettingsConfirmAction.CLEAR_LYRICS_CACHE) },
            )
        }

        SettingsEntryKey.LISTENING_HISTORY_RECORD -> {
            SettingsRow(
                icon = VayuIcons.Restore,
                title = stringResource(R.string.settings_record_listening_history_title),
                description = stringResource(R.string.settings_record_listening_history_desc),
                trailing = SettingsRowTrailing.Switch(
                    checked = recordListeningHistory,
                    onCheckedChange = onSetRecordListeningHistory,
                ),
            )
        }

        SettingsEntryKey.LISTENING_HISTORY_COUNT -> {
            SettingsRow(
                icon = VayuIcons.Info,
                title = pluralStringResource(
                    R.plurals.settings_listening_history_count,
                    recordedPlaysCount,
                    recordedPlaysCount,
                ),
                description = stringResource(R.string.settings_listening_history_count_desc),
            )
        }

        SettingsEntryKey.LISTENING_HISTORY_CLEAR -> {
            SettingsRow(
                icon = VayuIcons.Delete,
                title = stringResource(R.string.settings_clear_listening_history_title),
                trailing = SettingsRowTrailing.Chevron(),
                isDestructive = true,
                onClick = { onOpenConfirm(SettingsConfirmAction.CLEAR_LISTENING_HISTORY) },
            )
        }

        SettingsEntryKey.EXPERIMENTAL_MONTHLY_STATS -> {
            SettingsRow(
                icon = VayuIcons.Stats,
                title = stringResource(R.string.settings_monthly_stats_title),
                description = stringResource(R.string.settings_monthly_stats_desc),
                trailing = SettingsRowTrailing.Switch(
                    checked = monthlyStatsEnabled,
                    onCheckedChange = onSetMonthlyStatsEnabled,
                ),
            )
        }
    }
}

@Composable
private fun FolderRulesInlineSection(
    mode: LibraryScopeMode,
    rules: List<FolderScopeRule>,
    onBrowseFolders: () -> Unit,
    onToggleSubfolders: (String) -> Unit,
    onRemoveRule: (String) -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(
                    if (mode == LibraryScopeMode.WHITELIST) {
                        R.string.settings_library_folders_included
                    } else {
                        R.string.settings_library_folders_excluded
                    },
                ),
                style = typography.trackTitle,
                color = colors.primaryText,
            )
            OutlinedButton(
                onClick = onBrowseFolders,
                shape = shapes.pill,
                modifier = Modifier.heightIn(min = spacing.minTouchTarget),
            ) {
                VayuTintedIcon(
                    imageVector = VayuIcons.Add,
                    contentDescription = null,
                    tint = { colors.accentText },
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(spacing.iconGap))
                Text(
                    text = stringResource(R.string.settings_library_folders_browse),
                    style = typography.supportingLabel,
                    color = colors.primaryText,
                )
            }
        }

        if (rules.isEmpty()) {
            Spacer(modifier = Modifier.height(spacing.compact))
            Text(
                text = stringResource(
                    if (mode == LibraryScopeMode.WHITELIST) {
                        R.string.settings_library_folders_empty_whitelist
                    } else {
                        R.string.settings_library_folders_empty_blacklist
                    },
                ),
                style = typography.artistMetadata,
                color = colors.secondaryText,
            )
        } else {
            Spacer(modifier = Modifier.height(spacing.compact))
            rules.forEachIndexed { index, rule ->
                if (index > 0) {
                    HorizontalDivider(color = colors.border)
                }
                FolderRuleRow(
                    rule = rule,
                    onToggleSubfolders = { onToggleSubfolders(rule.path) },
                    onRemove = { onRemoveRule(rule.path) },
                )
            }
        }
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
            VayuTintedIcon(
                imageVector = VayuIcons.Folders,
                contentDescription = null,
                tint = { colors.accentText },
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(spacing.compact))
            Column(modifier = Modifier.weight(1f)) {
                val displayName = if (rule.path.isEmpty()) {
                    stringResource(R.string.settings_library_folders_device_root)
                } else {
                    rule.path.substringAfterLast('/')
                }
                Text(
                    text = displayName,
                    style = typography.trackTitle,
                    color = colors.primaryText,
                )
                if (rule.path.contains('/')) {
                    Text(
                        text = rule.path,
                        style = typography.supportingLabel,
                        color = colors.secondaryText,
                    )
                }
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                VayuTintedIcon(
                    imageVector = VayuIcons.Close,
                    contentDescription = stringResource(
                        R.string.settings_library_folders_remove_cd,
                        rule.path,
                    ),
                    tint = { colors.secondaryText },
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
                text = stringResource(R.string.settings_library_folders_include_subfolders),
                style = typography.artistMetadata,
                color = colors.secondaryText,
            )
            VayuSwitch(
                checked = rule.includeSubfolders,
                onCheckedChange = { onToggleSubfolders() },
            )
        }
    }
}

@Composable
private fun LibraryScopeSheet(
    activeMode: LibraryScopeMode,
    onSelectMode: (LibraryScopeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val title = stringResource(R.string.settings_library_scope_sheet_title)

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = title,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = typography.sectionHeading,
                color = colors.primaryText,
                modifier = Modifier
                    .padding(horizontal = spacing.screenHorizontal)
                    .semantics { heading() },
            )
            Spacer(modifier = Modifier.height(spacing.compact))
            Text(
                text = stringResource(R.string.settings_library_scope_help_body),
                style = typography.artistMetadata,
                color = colors.secondaryText,
                modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
            )
            Spacer(modifier = Modifier.height(spacing.standard))

            ActionRow(
                icon = VayuIcons.Folders,
                label = stringResource(R.string.settings_library_scope_all),
                trailingIcon = if (activeMode == LibraryScopeMode.ALL) VayuIcons.Check else null,
                selected = activeMode == LibraryScopeMode.ALL,
                onClick = { onSelectMode(LibraryScopeMode.ALL) },
            )
            ActionRow(
                icon = VayuIcons.Folders,
                label = stringResource(R.string.settings_library_scope_whitelist),
                trailingIcon = if (activeMode == LibraryScopeMode.WHITELIST) VayuIcons.Check else null,
                selected = activeMode == LibraryScopeMode.WHITELIST,
                onClick = { onSelectMode(LibraryScopeMode.WHITELIST) },
            )
            ActionRow(
                icon = VayuIcons.Folders,
                label = stringResource(R.string.settings_library_scope_blacklist),
                trailingIcon = if (activeMode == LibraryScopeMode.BLACKLIST) VayuIcons.Check else null,
                selected = activeMode == LibraryScopeMode.BLACKLIST,
                onClick = { onSelectMode(LibraryScopeMode.BLACKLIST) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DefaultExclusionsSheet(
    items: List<DefaultExclusionItem>,
    onToggleItem: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val title = stringResource(R.string.settings_exclusions_sheet_title)

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = title,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal),
        ) {
            Text(
                text = title,
                style = typography.sectionHeading,
                color = colors.primaryText,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(spacing.compact))
            Text(
                text = stringResource(R.string.settings_exclusions_sheet_body),
                style = typography.artistMetadata,
                color = colors.secondaryText,
            )
            Spacer(modifier = Modifier.height(spacing.component))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(spacing.compact),
                verticalArrangement = Arrangement.spacedBy(spacing.compact),
            ) {
                items.forEach { item ->
                    VayuFilterChoiceChip(
                        label = item.name,
                        selected = item.isEnabled,
                        onClick = { onToggleItem(item.name, !item.isEnabled) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(spacing.section))
            Button(
                onClick = onDismiss,
                shape = shapes.pill,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = resolveSegmentedSelectedTextColor(colors.accent, colors.onAccent),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = spacing.minTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.settings_exclusions_done),
                    style = typography.trackTitle,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun ReplayGainModeSheet(
    selectedMode: ReplayGainMode,
    onSelectMode: (ReplayGainMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val title = stringResource(R.string.settings_replaygain_mode_title)

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = title,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = typography.sectionHeading,
                color = colors.primaryText,
                modifier = Modifier
                    .padding(horizontal = spacing.screenHorizontal)
                    .semantics { heading() },
            )
            Spacer(modifier = Modifier.height(spacing.compact))
            ActionRow(
                icon = VayuIcons.Volume,
                label = stringResource(R.string.settings_replaygain_track),
                trailingIcon = if (selectedMode == ReplayGainMode.TRACK) VayuIcons.Check else null,
                selected = selectedMode == ReplayGainMode.TRACK,
                onClick = { onSelectMode(ReplayGainMode.TRACK) },
            )
            ActionRow(
                icon = VayuIcons.Albums,
                label = stringResource(R.string.settings_replaygain_album),
                trailingIcon = if (selectedMode == ReplayGainMode.ALBUM) VayuIcons.Check else null,
                selected = selectedMode == ReplayGainMode.ALBUM,
                onClick = { onSelectMode(ReplayGainMode.ALBUM) },
            )
        }
    }
}

@Composable
private fun DefaultTimerLengthSheet(
    defaultMinutes: Int,
    defaultEndOfTrack: Boolean,
    onSelectMinutes: (Int) -> Unit,
    onSelectEndOfTrack: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val title = stringResource(R.string.settings_default_timer_title)

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = title,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = typography.sectionHeading,
                color = colors.primaryText,
                modifier = Modifier
                    .padding(horizontal = spacing.screenHorizontal)
                    .semantics { heading() },
            )
            Spacer(modifier = Modifier.height(spacing.compact))
            listOf(15, 30, 45, 60).forEach { mins ->
                val selected = !defaultEndOfTrack && defaultMinutes == mins
                ActionRow(
                    icon = VayuIcons.Moon,
                    label = stringResource(R.string.settings_timer_minutes, mins),
                    trailingIcon = if (selected) VayuIcons.Check else null,
                    selected = selected,
                    onClick = { onSelectMinutes(mins) },
                )
            }
            ActionRow(
                icon = VayuIcons.Moon,
                label = stringResource(R.string.settings_timer_end_of_track),
                trailingIcon = if (defaultEndOfTrack) VayuIcons.Check else null,
                selected = defaultEndOfTrack,
                onClick = onSelectEndOfTrack,
            )
        }
    }
}

@Composable
private fun DefaultFadeDurationSheet(
    durationSec: Int,
    onChangeDurationSec: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val title = stringResource(R.string.settings_fade_duration_title)

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = title,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = typography.sectionHeading,
                    color = colors.primaryText,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.settings_fade_duration_value, durationSec),
                    style = typography.trackTitle.copy(fontFeatureSettings = "tnum"),
                    color = colors.accentText,
                )
            }
            Spacer(modifier = Modifier.height(spacing.compact))
            Text(
                text = stringResource(R.string.settings_fade_duration_desc),
                style = typography.artistMetadata,
                color = colors.secondaryText,
            )
            Spacer(modifier = Modifier.height(spacing.component))
            Slider(
                value = durationSec.toFloat(),
                onValueChange = { raw ->
                    val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(
                        SleepTimerState.MIN_FADE_DURATION_SEC,
                        SleepTimerState.MAX_FADE_DURATION_SEC,
                    )
                    onChangeDurationSec(snapped)
                },
                valueRange = SleepTimerState.MIN_FADE_DURATION_SEC.toFloat()..
                    SleepTimerState.MAX_FADE_DURATION_SEC.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = colors.accent,
                    activeTrackColor = colors.accent,
                    inactiveTrackColor = colors.rail,
                ),
            )
            Spacer(modifier = Modifier.height(spacing.component))
            Button(
                onClick = onDismiss,
                shape = shapes.pill,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = resolveSegmentedSelectedTextColor(colors.accent, colors.onAccent),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = spacing.minTouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.detail_action_done),
                    style = typography.trackTitle,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun BedsideTimerSheet(
    selectedMinutes: Int,
    onSelectMinutes: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val title = stringResource(R.string.settings_bedside_timer_title)

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = title,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = typography.sectionHeading,
                color = colors.primaryText,
                modifier = Modifier
                    .padding(horizontal = spacing.screenHorizontal)
                    .semantics { heading() },
            )
            Spacer(modifier = Modifier.height(spacing.compact))
            ActionRow(
                icon = VayuIcons.Bedside,
                label = stringResource(R.string.settings_timer_off),
                trailingIcon = if (selectedMinutes == BedsideDefaults.TIMER_OFF) VayuIcons.Check else null,
                selected = selectedMinutes == BedsideDefaults.TIMER_OFF,
                onClick = { onSelectMinutes(BedsideDefaults.TIMER_OFF) },
            )
            BedsideDefaults.MINUTE_PRESETS.forEach { mins ->
                val selected = selectedMinutes == mins
                ActionRow(
                    icon = VayuIcons.Bedside,
                    label = stringResource(R.string.settings_timer_minutes, mins),
                    trailingIcon = if (selected) VayuIcons.Check else null,
                    selected = selected,
                    onClick = { onSelectMinutes(mins) },
                )
            }
            ActionRow(
                icon = VayuIcons.Bedside,
                label = stringResource(R.string.settings_timer_end_of_track),
                trailingIcon = if (selectedMinutes == BedsideDefaults.TIMER_END_OF_TRACK) VayuIcons.Check else null,
                selected = selectedMinutes == BedsideDefaults.TIMER_END_OF_TRACK,
                onClick = { onSelectMinutes(BedsideDefaults.TIMER_END_OF_TRACK) },
            )
        }
    }
}

@Composable
private fun BedsideBrightnessSheet(
    selectedBrightness: BedsideBrightness,
    onSelectBrightness: (BedsideBrightness) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val title = stringResource(R.string.settings_bedside_brightness_title)

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = title,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = typography.sectionHeading,
                color = colors.primaryText,
                modifier = Modifier
                    .padding(horizontal = spacing.screenHorizontal)
                    .semantics { heading() },
            )
            Spacer(modifier = Modifier.height(spacing.compact))
            BedsideBrightness.entries.forEach { level ->
                val selected = selectedBrightness == level
                ActionRow(
                    icon = VayuIcons.Bedside,
                    label = level.label,
                    trailingIcon = if (selected) VayuIcons.Check else null,
                    selected = selected,
                    onClick = { onSelectBrightness(level) },
                )
            }
        }
    }
}

@Composable
private fun BedsideClockSheet(
    selectedFormat: BedsideClockFormat,
    onSelectFormat: (BedsideClockFormat) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val title = stringResource(R.string.settings_bedside_clock_title)

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = title,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = typography.sectionHeading,
                color = colors.primaryText,
                modifier = Modifier
                    .padding(horizontal = spacing.screenHorizontal)
                    .semantics { heading() },
            )
            Spacer(modifier = Modifier.height(spacing.compact))
            BedsideClockFormat.entries.forEach { format ->
                val selected = selectedFormat == format
                ActionRow(
                    icon = VayuIcons.Bedside,
                    label = format.label,
                    trailingIcon = if (selected) VayuIcons.Check else null,
                    selected = selected,
                    onClick = { onSelectFormat(format) },
                )
            }
        }
    }
}

@Composable
private fun LyricsSourcesSheet(
    providers: List<LyricsProviderInfo>,
    onToggleProvider: (String, Boolean) -> Unit,
    onMoveProvider: (String, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val title = stringResource(R.string.settings_lyrics_sources_sheet_title)

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = title,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = typography.sectionHeading,
                color = colors.primaryText,
                modifier = Modifier
                    .padding(horizontal = spacing.screenHorizontal)
                    .semantics { heading() },
            )
            Spacer(modifier = Modifier.height(spacing.compact))
            Text(
                text = stringResource(R.string.settings_lyrics_sources_desc),
                style = typography.artistMetadata,
                color = colors.secondaryText,
                modifier = Modifier.padding(horizontal = spacing.screenHorizontal),
            )
            Spacer(modifier = Modifier.height(spacing.standard))

            providers.forEachIndexed { index, provider ->
                if (index > 0) {
                    HorizontalDivider(color = colors.border)
                }
                LyricsProviderSheetRow(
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

@Composable
private fun LyricsProviderSheetRow(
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
    val interactionSource = remember { MutableInteractionSource() }
    val indication = LocalIndication.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = indication,
                onClick = { onToggle(!provider.isEnabled) },
            )
            .padding(
                start = spacing.screenHorizontal,
                end = spacing.compact,
                top = 8.dp,
                bottom = 8.dp,
            ),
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
                        text = stringResource(R.string.settings_lyrics_sources_unofficial),
                        style = typography.supportingLabel,
                        color = colors.accentText,
                    )
                }
            }
            Text(
                text = provider.description,
                style = typography.artistMetadata,
                color = colors.secondaryText,
            )
        }

        IconButton(
            onClick = onMoveUp,
            enabled = canMoveUp,
            modifier = Modifier.size(48.dp),
        ) {
            VayuTintedIcon(
                imageVector = VayuIcons.ChevronUp,
                contentDescription = stringResource(
                    R.string.settings_lyrics_move_up_cd,
                    provider.displayName,
                ),
                tint = { if (canMoveUp) colors.secondaryText else colors.border },
                modifier = Modifier.size(18.dp),
            )
        }

        IconButton(
            onClick = onMoveDown,
            enabled = canMoveDown,
            modifier = Modifier.size(48.dp),
        ) {
            VayuTintedIcon(
                imageVector = VayuIcons.ChevronDown,
                contentDescription = stringResource(
                    R.string.settings_lyrics_move_down_cd,
                    provider.displayName,
                ),
                tint = { if (canMoveDown) colors.secondaryText else colors.border },
                modifier = Modifier.size(18.dp),
            )
        }

        VayuSwitch(
            checked = provider.isEnabled,
            onCheckedChange = onToggle,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OpenSourceLicensesSheet(
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val title = stringResource(R.string.settings_about_licenses_title)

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

    VayuSheet(
        onDismissRequest = onDismiss,
        paneTitle = title,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal)
                .padding(bottom = spacing.compact),
        ) {
            Text(
                text = title,
                style = typography.sectionHeading,
                color = colors.primaryText,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(modifier = Modifier.height(spacing.compact))
            Text(
                text = stringResource(R.string.settings_about_licenses_intro),
                style = typography.artistMetadata,
                color = colors.secondaryText,
            )
            Spacer(modifier = Modifier.height(spacing.component))

            libraries.forEachIndexed { index, (name, license) ->
                if (index > 0) {
                    HorizontalDivider(color = colors.border)
                }
                Column(modifier = Modifier.padding(vertical = spacing.standard)) {
                    Text(
                        text = name,
                        style = typography.trackTitle,
                        color = colors.primaryText,
                    )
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
private fun buildEqualizerSummary(uiState: SettingsUiState): String {
    val eq = uiState.equalizerSettings
    val caps = uiState.equalizerCapabilities
    if (caps.unavailableMessage != null && !caps.isAvailable) {
        return caps.unavailableMessage
    }
    if (!eq.enabled) return stringResource(R.string.settings_equalizer_off)
    val presetLabel = when (eq.presetSelection.type) {
        EqualizerPresetType.FLAT -> stringResource(R.string.settings_equalizer_flat)
        EqualizerPresetType.BUILT_IN ->
            caps.builtInPresets.firstOrNull { it.index == eq.presetSelection.builtInIndex }?.name
                ?: stringResource(R.string.settings_equalizer_builtin)
        EqualizerPresetType.SAVED_CUSTOM ->
            eq.customPresets.firstOrNull { it.id == eq.presetSelection.savedCustomId }?.name
                ?: stringResource(R.string.settings_equalizer_custom)
        EqualizerPresetType.CUSTOM_UNSAVED -> stringResource(R.string.settings_equalizer_custom)
    }
    return stringResource(R.string.settings_equalizer_on, presetLabel)
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

private val SETTINGS_MAX_CONTENT_WIDTH = 640.dp
