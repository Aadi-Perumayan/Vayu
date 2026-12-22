package com.example.vayu.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.text.format.Formatter
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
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
import kotlinx.coroutines.launch
import com.example.vayu.R
import com.example.vayu.core.backup.BackupRestoreMode
import com.example.vayu.core.designsystem.CoverGradientBackground
import com.example.vayu.core.designsystem.decorativeGradientsEnabled
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.vayuSurface
import com.example.vayu.core.designsystem.VayuColorText
import com.example.vayu.core.designsystem.VayuIcons
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.pickBestContrastInk
import com.example.vayu.core.designsystem.pressScale
import com.example.vayu.core.designsystem.VayuTintedIcon
import com.example.vayu.core.model.BedsideBrightness
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.BedsideDefaults
import com.example.vayu.core.model.CardRoundness
import com.example.vayu.core.model.ColorTheme
import com.example.vayu.core.model.ColourSource
import com.example.vayu.core.model.CoverGradientStrength
import com.example.vayu.core.model.CoverShape
import com.example.vayu.core.model.DefaultExclusionItem
import com.example.vayu.core.model.DockLabelsMode
import com.example.vayu.core.model.EqualizerPresetType
import com.example.vayu.core.model.FolderScopeRule
import com.example.vayu.core.model.LibraryScopeMode
import com.example.vayu.core.model.ListDensity
import com.example.vayu.core.model.LyricsStyle
import com.example.vayu.core.model.LyricsTextSize
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.model.ProgressBarStyle
import com.example.vayu.core.model.ReplayGainMode
import com.example.vayu.core.model.SleepTimerMode
import com.example.vayu.core.model.SleepTimerState
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.ThemeMode
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.isTintCoversWithThemeEnabled
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.ui.theme.CoverGradientRoute
import com.example.vayu.ui.theme.rememberCoverGradientStops
import com.example.vayu.ui.theme.resolveCoverGradientSource
import com.example.vayu.lyrics.model.LyricsProviderInfo
import com.example.vayu.ui.components.ActionRow
import com.example.vayu.ui.components.DetailFloatingTopBar
import com.example.vayu.ui.components.FolderPickerSheet
import com.example.vayu.ui.components.HomeLayoutSettingsContent
import com.example.vayu.ui.navigation.TabId
import com.example.vayu.ui.navigation.TabVisibilityConfig
import com.example.vayu.ui.components.SettingsCard
import com.example.vayu.ui.components.SettingsCollapsibleSectionHeader
import com.example.vayu.ui.components.SettingsCollapsibleSubSectionHeader
import com.example.vayu.ui.components.SettingsRow
import com.example.vayu.ui.components.SettingsRowDivider
import com.example.vayu.ui.components.SettingsRowTrailing
import com.example.vayu.ui.components.SettingsSearchable
import com.example.vayu.ui.components.SettingsSectionHeader
import com.example.vayu.ui.components.SettingsSectionId
import com.example.vayu.ui.components.SettingsSectionSpec
import com.example.vayu.ui.components.SettingsSubBlockHeader
import com.example.vayu.ui.components.SettingsSubGroupSpec
import com.example.vayu.ui.components.VayuDialog
import com.example.vayu.ui.components.VayuFilterChoiceChip
import com.example.vayu.ui.components.VayuSearchPill
import com.example.vayu.ui.components.VayuSegmentedSelector
import com.example.vayu.ui.components.VayuSheet
import com.example.vayu.ui.components.VayuSwitch
import com.example.vayu.ui.components.filterSettingsSections
import com.example.vayu.ui.components.formatAppVersionDisplay
import com.example.vayu.ui.components.normalizeGitHubRemoteUrl
import com.example.vayu.ui.components.resolveEffectiveExpandedSections
import com.example.vayu.ui.components.resolveEffectiveExpandedSubGroups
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
    data object BackupAndRestore : SettingsSheetState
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
    APPEARANCE_COLOR_THEME,
    APPEARANCE_TINT_COVERS_WITH_THEME,
    APPEARANCE_THEME_MODE,
    APPEARANCE_AMOLED_BLACK,
    APPEARANCE_SURFACE_STYLE,
    APPEARANCE_ARTWORK,
    APPEARANCE_NOW_PLAYING_BACKGROUND,
    APPEARANCE_COVER_GRADIENT,
    APPEARANCE_COVER_GRADIENT_STRENGTH,
    APPEARANCE_LIST_DENSITY,
    APPEARANCE_CARD_ROUNDNESS,
    APPEARANCE_COVER_SHAPE,
    APPEARANCE_SHOW_FORMAT_BADGE,
    APPEARANCE_DOCK_LABELS,
    APPEARANCE_PROGRESS_BAR_STYLE,
    APPEARANCE_LYRICS_TEXT_SIZE,
    HOME_LAYOUT_EDITOR,
    APPEARANCE_TAB_HOME,
    APPEARANCE_TAB_TRACKS,
    APPEARANCE_TAB_ALBUMS,
    APPEARANCE_TAB_ARTISTS,
    APPEARANCE_TAB_STATS,
    APPEARANCE_TAB_PLAYLISTS,
    LIBRARY_FOLDERS,
    LIBRARY_SCOPE,
    LIBRARY_FILTER_BANNER,
    LIBRARY_EXCLUSIONS,
    LIBRARY_RESCAN,
    LIBRARY_AUDIO_PERMISSION,
    LIBRARY_BACKUP_RESTORE,
    PLAYBACK_REPLAYGAIN,
    PLAYBACK_SKIP_SILENCE,
    PLAYBACK_RESUME,
    PLAYBACK_AUTO_RESUME,
    PLAYBACK_SHEET,
    PLAYBACK_EQUALIZER,
    PLAYBACK_SLEEP_TIMER,
    PLAYBACK_DEFAULT_TIMER,
    PLAYBACK_FADE_OUT,
    PLAYBACK_FADE_DURATION,
    PLAYBACK_KEEP_SCREEN_ON,
    PLAYBACK_BEDSIDE_TIMER,
    PLAYBACK_BEDSIDE_BRIGHTNESS,
    PLAYBACK_BEDSIDE_CLOCK,
    PLAYBACK_SAVED_QUEUE,
    PLAYBACK_BATTERY_TIP,
    PLAYBACK_NOTIFICATIONS_PERMISSION,
    PLAYBACK_RECAP_NOTIFICATION,
    LYRICS_STYLE,
    LYRICS_ALL_FILES,
    LYRICS_SOURCES,
    LYRICS_NETWORK_PRIVACY,
    ABOUT_VERSION,
    ABOUT_GITHUB,
    ABOUT_LICENSES,
    ABOUT_LYRICS_SOURCES,
    ABOUT_DIAGNOSTIC_INFO,
    ABOUT_SHOW_INTRO,
    DANGER_REBUILD,
    DANGER_RESTORE,
    DANGER_CLEAR_QUEUE,
    DANGER_CLEAR_ARTWORK,
    DANGER_CLEAR_LYRICS,
    LISTENING_HISTORY_RECORD,
    LISTENING_HISTORY_COUNT,
    LISTENING_HISTORY_CLEAR,
    EXPERIMENTAL_PREVIEW_MONTHLY_RECAP,
    EXPERIMENTAL_PREVIEW_YEARLY_RECAP,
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
    onPreviewMonthlyRecap: () -> Unit = {},
    onPreviewYearlyRecap: () -> Unit = {},
    onShowIntro: () -> Unit = {},
    onOpenLicenses: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val amoledBlack by viewModel.amoledBlack.collectAsStateWithLifecycle()
    val tabVisibilityConfig by viewModel.tabVisibilityConfig.collectAsStateWithLifecycle()
    val recordListeningHistory by viewModel.recordListeningHistory.collectAsStateWithLifecycle()
    val recordedPlaysCount by viewModel.recordedPlaysCount.collectAsStateWithLifecycle()
    val recapNotificationEnabled by viewModel.recapNotificationEnabled.collectAsStateWithLifecycle()
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(uri)
        }
    }
    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.onRestoreFilePicked(uri)
        }
    }
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val motion = VayuThemeTokens.motion
    val snackbarScope = androidx.compose.runtime.rememberCoroutineScope()
    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }

    val listState = rememberLazyListState()
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var userExpandedSectionNames by rememberSaveable { mutableStateOf(listOf<String>()) }
    val userExpandedSections = remember(userExpandedSectionNames) {
        userExpandedSectionNames.mapNotNull { name ->
            SettingsSectionId.entries.firstOrNull { it.name == name }
        }.toSet()
    }
    var userExpandedSubGroupIds by rememberSaveable { mutableStateOf(listOf<String>()) }
    val userExpandedSubGroups = remember(userExpandedSubGroupIds) {
        userExpandedSubGroupIds.toSet()
    }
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
    val deniedNotificationMsg = stringResource(R.string.settings_recap_notification_permission_denied)
    val recapNotificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            hasNotificationPermission = true
            viewModel.setRecapNotificationEnabled(true)
        } else {
            hasNotificationPermission = false
            viewModel.setRecapNotificationEnabled(false)
            Toast.makeText(context, deniedNotificationMsg, Toast.LENGTH_SHORT).show()
        }
    }
    var hasAllFilesAccess by remember { mutableStateOf(Environment.isExternalStorageManager()) }
    var hasBluetoothConnectPermission by remember {
        mutableStateOf(hasPermission(context, Manifest.permission.BLUETOOTH_CONNECT))
    }

    val openAppSettings: () -> Unit = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
        runCatching { context.startActivity(intent) }
    }

    val bluetoothConnectPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            hasBluetoothConnectPermission = true
            viewModel.setAutoResumeEnabled(true)
        } else {
            hasBluetoothConnectPermission = false
            viewModel.setAutoResumeEnabled(false)
            val activity = context.findActivity()
            val permanentlyDenied = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.BLUETOOTH_CONNECT,
                )
            snackbarScope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = "Bluetooth permission is needed to resume on reconnect.",
                    actionLabel = if (permanentlyDenied) "Settings" else null,
                    duration = androidx.compose.material3.SnackbarDuration.Long,
                )
                if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                    openAppSettings()
                }
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasAudioPermission = hasPermission(context, Manifest.permission.READ_MEDIA_AUDIO)
        hasNotificationPermission = hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
        hasBluetoothConnectPermission = hasPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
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

    val copiedMessage = stringResource(R.string.settings_about_diagnostic_copied)
    val copyDiagnosticInfo: () -> Unit = {
        val pkgInfo = runCatching {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0),
            )
        }.getOrNull()
        val versionName = pkgInfo?.versionName ?: com.example.vayu.BuildConfig.VERSION_NAME
        val versionCode = pkgInfo?.longVersionCode ?: com.example.vayu.BuildConfig.VERSION_CODE.toLong()
        val lastError = viewModel.lastPlaybackError.value ?: "none"
        val diagnosticText = buildString {
            appendLine("App: Vayu $versionName ($versionCode)")
            appendLine("Build type: ${com.example.vayu.BuildConfig.BUILD_TYPE}")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("All files access: ${if (hasAllFilesAccess) "granted" else "denied"}")
            appendLine("Notifications: ${if (hasNotificationPermission) "granted" else "denied"}")
            appendLine("Last playback error: $lastError")
            append("Tracks: ${uiState.totalTrackCount}")
        }
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("Vayu diagnostic info", diagnosticText))
        snackbarScope.launch {
            snackbarHostState.showSnackbar(copiedMessage)
        }
    }

    val allSections = buildSettingsSectionSpecs(
        uiState = uiState,
        amoledBlack = amoledBlack,
        tabVisibilityConfig = tabVisibilityConfig,
        recordListeningHistory = recordListeningHistory,
        recordedPlaysCount = recordedPlaysCount,
        recapNotificationEnabled = recapNotificationEnabled,
        context = context,
        runtimeVersionName = runtimeVersionName,
        normalizedGitHubUrl = normalizedGitHubUrl,
        hasAudioPermission = hasAudioPermission,
        hasNotificationPermission = hasNotificationPermission,
        hasAllFilesAccess = hasAllFilesAccess,
        onSelectThemeMode = viewModel::setThemeMode,
        onSelectColorTheme = viewModel::setColorTheme,
        onSelectColourSource = viewModel::setColourSource,
        onSetTintCoversWithTheme = viewModel::setTintCoversWithTheme,
        onSetAmoledBlack = viewModel::setAmoledBlack,
        onSelectSurfaceStyle = viewModel::setSurfaceStyle,
        onSelectDynamicArtwork = viewModel::setDynamicArtworkEnabled,
        onSelectNowPlayingBackground = viewModel::setNowPlayingBackground,
        onSetCoverGradientEnabled = viewModel::setCoverGradientEnabled,
        onSelectCoverGradientStrength = viewModel::setCoverGradientStrength,
        onSelectListDensity = viewModel::setListDensity,
        onSelectCardRoundness = viewModel::setCardRoundness,
        onSelectCoverShape = viewModel::setCoverShape,
        onSetShowFormatBadge = viewModel::setShowFormatBadge,
        onSelectDockLabelsMode = viewModel::setDockLabelsMode,
        onSelectProgressBarStyle = viewModel::setProgressBarStyle,
        onSelectLyricsTextSize = viewModel::setLyricsTextSize,
        onSaveHomeSectionOrder = viewModel::setHomeSectionOrder,
        onSetHomeSectionVisible = viewModel::setHomeSectionVisible,
        onResetHomeLayout = viewModel::resetHomeLayout,
        onHomeLayoutDragActiveChange = { isReorderingHomeLayout = it },
        onSetTabVisible = viewModel::setTabVisible,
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
        onToggleAutoResume = { enabled ->
            if (!enabled) {
                viewModel.setAutoResumeEnabled(false)
            } else if (hasBluetoothConnectPermission) {
                viewModel.setAutoResumeEnabled(true)
            } else {
                bluetoothConnectPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
            }
        },
        onOpenPlaybackSettings = onOpenPlaybackSettings,
        onOpenEqualizer = onOpenEqualizer,
        onSetReplayGainEnabled = viewModel::setReplayGainEnabled,
        onSetSkipSilenceEnabled = viewModel::setSkipSilenceEnabled,
        onOpenSleepTimer = onOpenSleepTimer,
        onSetSleepTimerFadeEnabled = viewModel::setSleepTimerFadeEnabled,
        onSetKeepScreenOnEnabled = viewModel::setKeepScreenOnEnabled,
        onOpenAppSettings = openAppSettings,
        onOpenAllFilesSettings = openAllFilesSettings,
        onOpenGitHub = openGitHubRepo,
        onSetRecordListeningHistory = viewModel::setRecordListeningHistory,
        onToggleRecapNotification = { enabled ->
            if (!enabled) {
                viewModel.setRecapNotificationEnabled(false)
            } else if (hasNotificationPermission) {
                viewModel.setRecapNotificationEnabled(true)
            } else {
                recapNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onPreviewMonthlyRecap = onPreviewMonthlyRecap,
        onPreviewYearlyRecap = onPreviewYearlyRecap,
        onShowIntro = onShowIntro,
        onOpenLicenses = onOpenLicenses,
        onCopyDiagnosticInfo = copyDiagnosticInfo,
    )

    val visibleSections = remember(allSections, searchQuery) {
        filterSettingsSections(allSections, searchQuery)
    }
    val effectiveExpandedSections = remember(userExpandedSections, visibleSections, searchQuery) {
        resolveEffectiveExpandedSections(userExpandedSections, visibleSections, searchQuery)
    }
    val effectiveExpandedSubGroups = remember(userExpandedSubGroups, visibleSections, searchQuery) {
        resolveEffectiveExpandedSubGroups(userExpandedSubGroups, visibleSections, searchQuery)
    }
    val isSearching = searchQuery.isNotBlank()

    LaunchedEffect(focusLibrary, visibleSections) {
        if (focusLibrary) {
            val librarySectionIdx = visibleSections.indexOfFirst { it.id == SettingsSectionId.LIBRARY }
            if (librarySectionIdx >= 0) {
                listState.animateScrollToItem(librarySectionIdx)
            }
        }
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listBottomPadding = maxOf(
        navBarBottom + 24.dp,
        contentPadding.calculateBottomPadding() + 24.dp,
    )

    val settingsTitle = stringResource(R.string.settings_title)
    val searchHint = stringResource(R.string.settings_search_hint)
    val searchEmptyText = stringResource(R.string.settings_search_empty)
    val coverAppearance = if (isDarkAppearance) CoverAppearance.DARK else CoverAppearance.LIGHT
    val gradientSource = remember(coverGradientSourceTrack) {
        resolveCoverGradientSource(
            route = CoverGradientRoute.SETTINGS,
            currentTrack = coverGradientSourceTrack,
        )
    }
    val gradientStops = rememberCoverGradientStops(
        source = gradientSource,
        enabled = decorativeGradientsEnabled(uiState.coverGradientEnabled, LocalSurfaceStyle.current),
        dynamicArtworkEnabled = uiState.dynamicArtworkEnabled && dynamicArtworkEnabled,
        appearance = coverAppearance,
        embeddedArtworkLoader = embeddedArtworkLoader,
        strength = uiState.coverGradientStrength,
    )

    val sectionExpandEnter = remember(motion.reducedMotion) {
        if (motion.reducedMotion) {
            fadeIn(animationSpec = snap())
        } else {
            expandVertically(
                animationSpec = motion.intSizeSpring(),
                expandFrom = Alignment.Top,
            ) + fadeIn(animationSpec = motion.shortTween())
        }
    }
    val sectionExpandExit = remember(motion.reducedMotion) {
        if (motion.reducedMotion) {
            fadeOut(animationSpec = snap())
        } else {
            shrinkVertically(
                animationSpec = motion.intSizeSpring(),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(animationSpec = motion.shortTween())
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        CoverGradientBackground(targetStops = gradientStops)

        Column(modifier = Modifier.fillMaxSize()) {
            DetailFloatingTopBar(
                title = settingsTitle,
                showCompactBar = true,
                showBackButton = true,
                onBackClick = onNavigateBack,
                moreContentDescription = "",
                showMoreButton = false,
                useThemeSurfaceButtons = true,
            )

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                VayuSearchPill(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onClear = { searchQuery = "" },
                    placeholder = searchHint,
                    contentDescription = searchHint,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = SETTINGS_MAX_CONTENT_WIDTH)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            if (isSearching && visibleSections.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = listBottomPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    VayuColorText(
                        text = searchEmptyText,
                        style = typography.body,
                        color = { colors.secondaryText },
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    userScrollEnabled = !isReorderingHomeLayout,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = listBottomPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = visibleSections,
                        key = { section -> "section_${section.id.name}" },
                        contentType = { "settings_section" },
                    ) { section ->
                        val isAbout = section.id == SettingsSectionId.ABOUT
                        val isExpanded = isAbout || effectiveExpandedSections.contains(section.id)
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = SETTINGS_MAX_CONTENT_WIDTH),
                            ) {
                                if (isAbout) {
                                    SettingsSectionHeader(
                                        title = sectionTitle(section.id),
                                        contentPadding = PaddingValues(
                                            start = 20.dp,
                                            end = 20.dp,
                                            top = 14.dp,
                                            bottom = 8.dp,
                                        ),
                                    )
                                    SettingsSectionCardContent(items = section.items)
                                } else {
                                    SettingsCollapsibleSectionHeader(
                                        title = sectionTitle(section.id),
                                        expanded = isExpanded,
                                        onToggle = {
                                            if (!isSearching) {
                                                userExpandedSectionNames = if (section.id.name in userExpandedSectionNames) {
                                                    userExpandedSectionNames - section.id.name
                                                } else {
                                                    userExpandedSectionNames + section.id.name
                                                }
                                            }
                                        },
                                    )
                                    AnimatedVisibility(
                                        visible = isExpanded,
                                        enter = sectionExpandEnter,
                                        exit = sectionExpandExit,
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Spacer(modifier = Modifier.height(0.dp))
                                            if (section.subGroups.isNotEmpty()) {
                                                section.subGroups.forEach { subGroup ->
                                                    key(subGroup.id) {
                                                        val isSubExpanded = effectiveExpandedSubGroups.contains(subGroup.id)
                                                        SettingsCollapsibleSubSectionHeader(
                                                            title = subGroup.title,
                                                            expanded = isSubExpanded,
                                                            onToggle = {
                                                                if (!isSearching) {
                                                                    userExpandedSubGroupIds = if (subGroup.id in userExpandedSubGroupIds) {
                                                                        userExpandedSubGroupIds - subGroup.id
                                                                    } else {
                                                                        userExpandedSubGroupIds + subGroup.id
                                                                    }
                                                                }
                                                            },
                                                        )
                                                        AnimatedVisibility(
                                                            visible = isSubExpanded,
                                                            enter = sectionExpandEnter,
                                                            exit = sectionExpandExit,
                                                        ) {
                                                            SettingsSectionCardContent(items = subGroup.items)
                                                        }
                                                    }
                                                }
                                            }
                                            if (section.items.isNotEmpty()) {
                                                SettingsSectionCardContent(items = section.items)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        androidx.compose.material3.SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = listBottomPadding, start = 16.dp, end = 16.dp),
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
        SettingsSheetState.BackupAndRestore -> {
            BackupAndRestoreSheet(
                state = backupState,
                onExportClick = {
                    val dateStr = java.time.LocalDate.now().toString()
                    exportBackupLauncher.launch("vayu-backup-$dateStr.json")
                },
                onRestoreClick = {
                    restoreBackupLauncher.launch(arrayOf("application/json", "*/*"))
                },
                onDismiss = {
                    viewModel.clearBackupStatus()
                    activeSheet = null
                },
            )
        }
        null -> Unit
    }

    if (backupState.showModeDialog) {
        VayuDialog(
            title = stringResource(R.string.backup_mode_dialog_title),
            onDismissRequest = viewModel::dismissRestoreDialogs,
            confirmLabel = stringResource(R.string.backup_restore_button),
            onConfirm = viewModel::proceedWithSelectedRestoreMode,
            dismissLabel = "Cancel",
            onDismissAction = viewModel::dismissRestoreDialogs,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val mergeSelected = backupState.selectedMode == BackupRestoreMode.MERGE
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { viewModel.selectRestoreMode(BackupRestoreMode.MERGE) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = mergeSelected,
                        onClick = { viewModel.selectRestoreMode(BackupRestoreMode.MERGE) },
                    )
                    Spacer(Modifier.width(8.dp))
                    VayuColorText(
                        text = stringResource(R.string.backup_mode_merge),
                        style = typography.artistMetadata,
                        color = { colors.primaryText },
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { viewModel.selectRestoreMode(BackupRestoreMode.REPLACE) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = !mergeSelected,
                        onClick = { viewModel.selectRestoreMode(BackupRestoreMode.REPLACE) },
                    )
                    Spacer(Modifier.width(8.dp))
                    VayuColorText(
                        text = stringResource(R.string.backup_mode_replace),
                        style = typography.artistMetadata,
                        color = { colors.primaryText },
                    )
                }
            }
        }
    }

    if (backupState.showReplaceConfirmDialog) {
        VayuDialog(
            title = stringResource(R.string.backup_replace_confirm_title),
            body = stringResource(R.string.backup_replace_confirm_body),
            onDismissRequest = viewModel::dismissRestoreDialogs,
            confirmLabel = stringResource(R.string.backup_replace_confirm_action),
            onConfirm = viewModel::confirmReplaceRestore,
            isDestructive = true,
            dismissLabel = "Cancel",
            onDismissAction = viewModel::dismissRestoreDialogs,
        )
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
private fun SettingsSectionCardContent(
    items: List<SettingsRowEntry>,
) {
    SettingsCard {
        items.forEachIndexed { index, rowEntry ->
            key(rowEntry.id.name) {
                if (index > 0) {
                    SettingsRowDivider()
                }
                if (!rowEntry.subHeading.isNullOrBlank()) {
                    SettingsSubBlockHeader(title = rowEntry.subHeading)
                }
                rowEntry.content(rowEntry.title, rowEntry.subtitle)
            }
        }
    }
}

@Composable
private fun sectionTitle(id: SettingsSectionId): String = when (id) {
    SettingsSectionId.APPEARANCE -> stringResource(R.string.settings_section_appearance)
    SettingsSectionId.LIBRARY -> stringResource(R.string.settings_section_library)
    SettingsSectionId.PLAYBACK -> stringResource(R.string.settings_section_playback)
    SettingsSectionId.LYRICS -> stringResource(R.string.settings_section_lyrics)
    SettingsSectionId.OTHER -> ""
    SettingsSectionId.LISTENING_HISTORY -> stringResource(R.string.settings_section_listening_history)
    SettingsSectionId.DANGER_ZONE -> stringResource(R.string.settings_section_danger_zone)
    SettingsSectionId.ABOUT -> stringResource(R.string.settings_section_about)
}

private data class SettingsRowEntry(
    val id: SettingsEntryKey,
    override val title: String,
    override val subtitle: String? = null,
    override val keywords: List<String> = emptyList(),
    val subHeading: String? = null,
    val content: @Composable (title: String, subtitle: String?) -> Unit,
) : SettingsSearchable

@Composable
private fun buildSettingsSectionSpecs(
    uiState: SettingsUiState,
    amoledBlack: Boolean,
    tabVisibilityConfig: TabVisibilityConfig,
    recordListeningHistory: Boolean,
    recordedPlaysCount: Int,
    recapNotificationEnabled: Boolean,
    context: Context,
    runtimeVersionName: String?,
    normalizedGitHubUrl: String?,
    hasAudioPermission: Boolean,
    hasNotificationPermission: Boolean,
    hasAllFilesAccess: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectColorTheme: (ColorTheme) -> Unit,
    onSelectColourSource: (ColourSource) -> Unit,
    onSetTintCoversWithTheme: (Boolean) -> Unit,
    onSetAmoledBlack: (Boolean) -> Unit,
    onSelectSurfaceStyle: (SurfaceStyle) -> Unit,
    onSelectDynamicArtwork: (Boolean) -> Unit,
    onSelectNowPlayingBackground: (NowPlayingBackground) -> Unit,
    onSetCoverGradientEnabled: (Boolean) -> Unit,
    onSelectCoverGradientStrength: (CoverGradientStrength) -> Unit,
    onSelectListDensity: (ListDensity) -> Unit,
    onSelectCardRoundness: (CardRoundness) -> Unit,
    onSelectCoverShape: (CoverShape) -> Unit,
    onSetShowFormatBadge: (Boolean) -> Unit,
    onSelectDockLabelsMode: (DockLabelsMode) -> Unit,
    onSelectProgressBarStyle: (ProgressBarStyle) -> Unit,
    onSelectLyricsTextSize: (LyricsTextSize) -> Unit,
    onSaveHomeSectionOrder: (List<String>) -> Unit,
    onSetHomeSectionVisible: (String, Boolean) -> Unit,
    onResetHomeLayout: () -> Unit,
    onHomeLayoutDragActiveChange: (Boolean) -> Unit,
    onSetTabVisible: (TabId, Boolean) -> Unit,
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
        onToggleAutoResume: (Boolean) -> Unit,
        onOpenPlaybackSettings: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onSetReplayGainEnabled: (Boolean) -> Unit,
    onSetSkipSilenceEnabled: (Boolean) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onSetSleepTimerFadeEnabled: (Boolean) -> Unit,
    onSetKeepScreenOnEnabled: (Boolean) -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenAllFilesSettings: () -> Unit,
    onOpenGitHub: () -> Unit,
    onSetRecordListeningHistory: (Boolean) -> Unit,
    onToggleRecapNotification: (Boolean) -> Unit,
    onPreviewMonthlyRecap: () -> Unit,
    onPreviewYearlyRecap: () -> Unit,
    onShowIntro: () -> Unit,
    onOpenLicenses: () -> Unit,
    onCopyDiagnosticInfo: () -> Unit,
): List<SettingsSectionSpec<SettingsRowEntry>> {
    val appearanceItems = listOf(
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_COLOR_THEME,
            title = stringResource(R.string.settings_color_source_title),
            subtitle = stringResource(R.string.settings_color_source_desc),
            keywords = listOf(
                "color",
                "colour",
                "source",
                "theme",
                "wallpaper",
                "track",
                "material you",
                "dynamic",
                "artwork",
                "classic",
                "accent",
                "blue",
                "green",
                "purple",
                "red",
                "orange",
                "teal",
            ),
        ) { title, subtitle ->
            val colors = VayuThemeTokens.colors
            val shapes = VayuThemeTokens.shapes
            val sourceOptions = listOf(
                Triple(
                    ColourSource.WALLPAPER,
                    stringResource(R.string.settings_color_source_wallpaper),
                    stringResource(R.string.settings_color_source_wallpaper_desc),
                ),
                Triple(
                    ColourSource.THEME,
                    stringResource(R.string.settings_color_source_theme),
                    stringResource(R.string.settings_color_source_theme_desc),
                ),
                Triple(
                    ColourSource.TRACK,
                    stringResource(R.string.settings_color_source_track),
                    stringResource(R.string.settings_color_source_track_desc),
                ),
            )
            SettingsRow(
                icon = VayuIcons.Palette,
                title = title,
                description = subtitle,
                belowContent = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectableGroup(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            sourceOptions.forEach { (source, label, desc) ->
                                val isSelected = uiState.colourSource == source
                                val interactionSource = remember { MutableInteractionSource() }
                                val optionCd = "$label. $desc. ${if (isSelected) "Selected" else "Not selected"}"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .pressScale(interactionSource)
                                        .clip(shapes.card)
                                        .vayuSurface(
                                            shape = shapes.card,
                                            isSelected = isSelected,
                                            selectedBorder = isSelected,
                                            isFloatingOrControl = true,
                                        )
                                        .selectable(
                                            selected = isSelected,
                                            interactionSource = interactionSource,
                                            indication = null,
                                            role = Role.RadioButton,
                                            onClick = { onSelectColourSource(source) },
                                        )
                                        .semantics(mergeDescendants = true) {
                                            contentDescription = optionCd
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            style = VayuThemeTokens.typography.trackTitle,
                                            color = if (isSelected) colors.accentText else colors.primaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = desc,
                                            style = VayuThemeTokens.typography.artistMetadata,
                                            color = colors.secondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (isSelected) {
                                        Icon(
                                            imageVector = VayuIcons.Check,
                                            contentDescription = null,
                                            tint = colors.accentText,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.colourSource == ColourSource.THEME) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                VayuFilterChoiceChip(
                                    label = stringResource(R.string.settings_color_theme_classic),
                                    selected = uiState.colorTheme == ColorTheme.CLASSIC,
                                    onClick = { onSelectColorTheme(ColorTheme.CLASSIC) },
                                )
                                ColorTheme.ACCENT_SWATCHES.forEach { swatch ->
                                    val seedColor = Color(swatch.seedArgb ?: 0xFF3B82F6.toInt())
                                    val isSelected = uiState.colorTheme == swatch
                                    val interactionSource = remember { MutableInteractionSource() }
                                    val swatchCd = "${swatch.displayName}, ${if (isSelected) "selected" else "not selected"}"
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .pressScale(interactionSource)
                                            .selectable(
                                                selected = isSelected,
                                                interactionSource = interactionSource,
                                                indication = null,
                                                role = Role.RadioButton,
                                                onClick = { onSelectColorTheme(swatch) },
                                            )
                                            .semantics { contentDescription = swatchCd },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .drawBehind {
                                                    drawCircle(seedColor)
                                                    val strokeWidthPx = (if (isSelected) 2.dp else 1.dp).toPx()
                                                    drawCircle(
                                                        color = if (isSelected) colors.primaryText else colors.border,
                                                        radius = (size.minDimension - strokeWidthPx) * 0.5f,
                                                        style = Stroke(width = strokeWidthPx),
                                                    )
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = VayuIcons.Check,
                                                    contentDescription = null,
                                                    tint = pickBestContrastInk(seedColor),
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_TINT_COVERS_WITH_THEME,
            title = stringResource(R.string.settings_tint_covers_with_theme_title),
            subtitle = stringResource(R.string.settings_tint_covers_with_theme_desc),
            keywords = listOf("wallpaper", "tint", "covers", "glow", "home", "now playing", "material you"),
        ) { title, _ ->
            val tintEnabled = uiState.colourSource == ColourSource.WALLPAPER
            val description = stringResource(
                if (tintEnabled) {
                    R.string.settings_tint_covers_with_theme_desc
                } else {
                    R.string.settings_tint_covers_with_theme_disabled_desc
                },
            )
            SettingsRow(
                icon = VayuIcons.Palette,
                title = title,
                description = description,
                enabled = tintEnabled,
                trailing = SettingsRowTrailing.Switch(
                    checked = uiState.tintCoversWithTheme,
                    onCheckedChange = onSetTintCoversWithTheme,
                ),
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_THEME_MODE,
            title = stringResource(R.string.settings_theme_mode_title),
            subtitle = stringResource(R.string.settings_theme_mode_desc),
            keywords = listOf("theme", "dark", "light", "system", "amoled", "black"),
        ) { title, subtitle ->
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
                title = title,
                description = subtitle,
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
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_AMOLED_BLACK,
            title = stringResource(R.string.settings_amoled_black_title),
            subtitle = stringResource(R.string.settings_amoled_black_desc),
            keywords = listOf("amoled", "oled", "black", "true black", "dark", "theme", "gradient"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Moon,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Switch(
                    checked = amoledBlack,
                    onCheckedChange = onSetAmoledBlack,
                ),
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_SURFACE_STYLE,
            title = stringResource(R.string.settings_surface_style_title),
            subtitle = stringResource(R.string.settings_surface_style_desc),
            keywords = listOf("surface", "style", "glass", "flat", "solid", "gradient"),
        ) { title, subtitle ->
            val options = listOf(
                stringResource(R.string.settings_surface_style_glass),
                stringResource(R.string.settings_surface_style_flat),
            )
            val selectedIdx = if (uiState.surfaceStyle == SurfaceStyle.FLAT) 1 else 0
            SettingsRow(
                icon = VayuIcons.Contrast,
                title = title,
                description = subtitle,
                belowContent = {
                    VayuSegmentedSelector(
                        options = options,
                        selectedIndex = selectedIdx,
                        onSelect = { idx ->
                            onSelectSurfaceStyle(
                                if (idx == 1) SurfaceStyle.FLAT else SurfaceStyle.GLASS,
                            )
                        },
                    )
                },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_ARTWORK,
            title = stringResource(R.string.settings_artwork_title),
            subtitle = stringResource(R.string.settings_artwork_desc),
            keywords = listOf("dynamic", "artwork", "cover", "palette", "colors", "default"),
        ) { title, subtitle ->
            val options = listOf(
                stringResource(R.string.settings_artwork_default),
                stringResource(R.string.settings_artwork_dynamic),
            )
            val selectedIdx = if (uiState.dynamicArtworkEnabled) 1 else 0
            SettingsRow(
                icon = VayuIcons.Palette,
                title = title,
                description = subtitle,
                belowContent = {
                    VayuSegmentedSelector(
                        options = options,
                        selectedIndex = selectedIdx,
                        onSelect = { idx -> onSelectDynamicArtwork(idx == 1) },
                    )
                },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_NOW_PLAYING_BACKGROUND,
            title = stringResource(R.string.settings_now_playing_background_title),
            subtitle = stringResource(R.string.settings_now_playing_background_desc),
            keywords = listOf("now playing", "background", "cover fill", "gradient", "mesh", "plain black", "amoled"),
        ) { title, subtitle ->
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
                title = title,
                description = subtitle,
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
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_COVER_GRADIENT,
            title = stringResource(R.string.settings_cover_gradient_title),
            subtitle = stringResource(R.string.settings_cover_gradient_desc),
            keywords = listOf("gradient", "fade", "cover", "background", "flat"),
        ) { title, subtitle ->
            val isFlat = uiState.surfaceStyle == SurfaceStyle.FLAT
            val description = if (isFlat) {
                stringResource(R.string.settings_gradient_flat_disabled_desc)
            } else {
                subtitle
            }
            SettingsRow(
                icon = VayuIcons.Palette,
                title = title,
                description = description,
                enabled = !isFlat,
                trailing = SettingsRowTrailing.Switch(
                    checked = uiState.coverGradientEnabled,
                    onCheckedChange = onSetCoverGradientEnabled,
                ),
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_COVER_GRADIENT_STRENGTH,
            title = stringResource(R.string.settings_cover_gradient_strength_title),
            subtitle = stringResource(R.string.settings_cover_gradient_strength_desc),
            keywords = listOf("gradient", "strength", "soft", "normal", "vivid", "flat"),
        ) { title, subtitle ->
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
            val isFlat = uiState.surfaceStyle == SurfaceStyle.FLAT
            val strengthEnabled = uiState.coverGradientEnabled && !isFlat
            val description = if (isFlat) {
                stringResource(R.string.settings_gradient_flat_disabled_desc)
            } else {
                subtitle
            }
            SettingsRow(
                icon = VayuIcons.Palette,
                title = title,
                description = description,
                enabled = strengthEnabled,
                dimBelowContent = false,
                belowContent = {
                    VayuSegmentedSelector(
                        options = options,
                        selectedIndex = selectedIdx,
                        enabled = strengthEnabled,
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
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_LIST_DENSITY,
            title = stringResource(R.string.settings_list_density_title),
            subtitle = stringResource(R.string.settings_list_density_desc),
            keywords = listOf("list", "density", "compact", "comfortable", "spacing", "row height"),
        ) { title, subtitle ->
            val options = listOf(
                stringResource(R.string.settings_list_density_comfortable),
                stringResource(R.string.settings_list_density_compact),
            )
            val selectedIdx = if (uiState.listDensity == ListDensity.COMPACT) 1 else 0
            SettingsRow(
                icon = VayuIcons.Queue,
                title = title,
                description = subtitle,
                belowContent = {
                    VayuSegmentedSelector(
                        options = options,
                        selectedIndex = selectedIdx,
                        onSelect = { idx ->
                            onSelectListDensity(
                                if (idx == 1) ListDensity.COMPACT else ListDensity.COMFORTABLE,
                            )
                        },
                    )
                },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_CARD_ROUNDNESS,
            title = stringResource(R.string.settings_card_roundness_title),
            subtitle = stringResource(R.string.settings_card_roundness_desc),
            keywords = listOf("card", "roundness", "corner", "radius", "sharp", "round", "normal"),
        ) { title, subtitle ->
            val options = listOf(
                stringResource(R.string.settings_card_roundness_sharp),
                stringResource(R.string.settings_card_roundness_normal),
                stringResource(R.string.settings_card_roundness_round),
            )
            val selectedIdx = when (uiState.cardRoundness) {
                CardRoundness.SHARP -> 0
                CardRoundness.NORMAL -> 1
                CardRoundness.ROUND -> 2
            }
            SettingsRow(
                icon = VayuIcons.Albums,
                title = title,
                description = subtitle,
                belowContent = {
                    VayuSegmentedSelector(
                        options = options,
                        selectedIndex = selectedIdx,
                        onSelect = { idx ->
                            val next = when (idx) {
                                0 -> CardRoundness.SHARP
                                2 -> CardRoundness.ROUND
                                else -> CardRoundness.NORMAL
                            }
                            onSelectCardRoundness(next)
                        },
                    )
                },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_COVER_SHAPE,
            title = stringResource(R.string.settings_cover_shape_title),
            subtitle = stringResource(R.string.settings_cover_shape_desc),
            keywords = listOf("cover", "artwork", "shape", "rounded", "square", "circle"),
        ) { title, subtitle ->
            val options = listOf(
                stringResource(R.string.settings_cover_shape_rounded),
                stringResource(R.string.settings_cover_shape_square),
                stringResource(R.string.settings_cover_shape_circle),
            )
            val selectedIdx = when (uiState.coverShape) {
                CoverShape.ROUNDED -> 0
                CoverShape.SQUARE -> 1
                CoverShape.CIRCLE -> 2
            }
            SettingsRow(
                icon = VayuIcons.Image,
                title = title,
                description = subtitle,
                belowContent = {
                    VayuSegmentedSelector(
                        options = options,
                        selectedIndex = selectedIdx,
                        onSelect = { idx ->
                            val next = when (idx) {
                                1 -> CoverShape.SQUARE
                                2 -> CoverShape.CIRCLE
                                else -> CoverShape.ROUNDED
                            }
                            onSelectCoverShape(next)
                        },
                    )
                },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_SHOW_FORMAT_BADGE,
            title = "Show format badge",
            subtitle = "Shows FLAC, MP3 and bit depth on track rows",
            keywords = listOf("format", "badge", "flac", "bit depth", "quality"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Info,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Switch(
                    checked = uiState.showFormatBadge,
                    onCheckedChange = onSetShowFormatBadge,
                ),
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_DOCK_LABELS,
            title = stringResource(R.string.settings_dock_labels_title),
            subtitle = stringResource(R.string.settings_dock_labels_desc),
            keywords = listOf("dock", "navigation", "labels", "tabs", "icons only", "selected"),
        ) { title, subtitle ->
            val options = listOf(
                stringResource(R.string.settings_dock_labels_always),
                stringResource(R.string.settings_dock_labels_selected),
                stringResource(R.string.settings_dock_labels_none),
            )
            val selectedIdx = when (uiState.dockLabelsMode) {
                DockLabelsMode.ALWAYS -> 0
                DockLabelsMode.SELECTED_ONLY -> 1
                DockLabelsMode.NONE -> 2
            }
            SettingsRow(
                icon = VayuIcons.Home,
                title = title,
                description = subtitle,
                belowContent = {
                    VayuSegmentedSelector(
                        options = options,
                        selectedIndex = selectedIdx,
                        onSelect = { idx ->
                            val next = when (idx) {
                                1 -> DockLabelsMode.SELECTED_ONLY
                                2 -> DockLabelsMode.NONE
                                else -> DockLabelsMode.ALWAYS
                            }
                            onSelectDockLabelsMode(next)
                        },
                    )
                },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_PROGRESS_BAR_STYLE,
            title = stringResource(R.string.settings_progress_bar_style_title),
            subtitle = stringResource(R.string.settings_progress_bar_style_desc),
            keywords = listOf("progress", "seek", "bar", "wavy", "straight", "wave", "now playing"),
        ) { title, subtitle ->
            val options = listOf(
                stringResource(R.string.settings_progress_bar_style_straight),
                stringResource(R.string.settings_progress_bar_style_wavy),
            )
            val selectedIdx = if (uiState.progressBarStyle == ProgressBarStyle.WAVY) 1 else 0
            SettingsRow(
                icon = VayuIcons.Tracks,
                title = title,
                description = subtitle,
                belowContent = {
                    VayuSegmentedSelector(
                        options = options,
                        selectedIndex = selectedIdx,
                        onSelect = { idx ->
                            onSelectProgressBarStyle(
                                if (idx == 1) ProgressBarStyle.WAVY else ProgressBarStyle.STRAIGHT,
                            )
                        },
                    )
                },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_LYRICS_TEXT_SIZE,
            title = stringResource(R.string.settings_lyrics_text_size_title),
            subtitle = stringResource(R.string.settings_lyrics_text_size_desc),
            keywords = listOf("lyrics", "text", "font", "size", "small", "medium", "large", "extra large"),
        ) { title, subtitle ->
            val options = listOf(
                stringResource(R.string.settings_lyrics_text_size_small),
                stringResource(R.string.settings_lyrics_text_size_medium),
                stringResource(R.string.settings_lyrics_text_size_large),
                stringResource(R.string.settings_lyrics_text_size_xl),
            )
            val selectedIdx = when (uiState.lyricsTextSize) {
                LyricsTextSize.SMALL -> 0
                LyricsTextSize.MEDIUM -> 1
                LyricsTextSize.LARGE -> 2
                LyricsTextSize.EXTRA_LARGE -> 3
            }
            SettingsRow(
                icon = VayuIcons.Lyrics,
                title = title,
                description = subtitle,
                belowContent = {
                    VayuSegmentedSelector(
                        options = options,
                        selectedIndex = selectedIdx,
                        onSelect = { idx ->
                            val next = when (idx) {
                                0 -> LyricsTextSize.SMALL
                                2 -> LyricsTextSize.LARGE
                                3 -> LyricsTextSize.EXTRA_LARGE
                                else -> LyricsTextSize.MEDIUM
                            }
                            onSelectLyricsTextSize(next)
                        },
                    )
                },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.HOME_LAYOUT_EDITOR,
            title = stringResource(R.string.settings_section_home_layout),
            subtitle = stringResource(R.string.settings_home_layout_subtitle),
            keywords = listOf(
                "home",
                "layout",
                "sections",
                "reorder",
                "recently added",
                "recently played",
                "on repeat",
                "quick picks",
                "reset",
            ),
            subHeading = stringResource(R.string.settings_section_home_layout),
        ) { _, _ ->
            HomeLayoutSettingsContent(
                homeLayout = uiState.homeLayout,
                onSaveOrder = onSaveHomeSectionOrder,
                onToggleSectionVisible = onSetHomeSectionVisible,
                onResetToDefault = onResetHomeLayout,
                onDragActiveChange = onHomeLayoutDragActiveChange,
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_TAB_HOME,
            title = stringResource(R.string.settings_tab_home),
            subtitle = stringResource(R.string.settings_tab_always_shown),
            keywords = listOf("tabs", "hide", "show", "navigation", "dock", "home"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Home,
                title = title,
                description = subtitle,
                enabled = false,
                trailing = SettingsRowTrailing.Switch(
                    checked = true,
                    onCheckedChange = {},
                ),
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_TAB_TRACKS,
            title = stringResource(R.string.settings_tab_tracks),
            subtitle = stringResource(R.string.settings_tab_always_shown),
            keywords = listOf("tabs", "hide", "show", "navigation", "dock", "tracks"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Tracks,
                title = title,
                description = subtitle,
                enabled = false,
                trailing = SettingsRowTrailing.Switch(
                    checked = true,
                    onCheckedChange = {},
                ),
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_TAB_ALBUMS,
            title = stringResource(R.string.settings_tab_albums),
            subtitle = "",
            keywords = listOf("tabs", "hide", "show", "navigation", "dock", "albums"),
        ) { title, _ ->
            SettingsRow(
                icon = VayuIcons.Albums,
                title = title,
                trailing = SettingsRowTrailing.Switch(
                    checked = tabVisibilityConfig.albumsVisible,
                    onCheckedChange = { onSetTabVisible(TabId.ALBUMS, it) },
                ),
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_TAB_ARTISTS,
            title = stringResource(R.string.settings_tab_artists),
            subtitle = "",
            keywords = listOf("tabs", "hide", "show", "navigation", "dock", "artists"),
        ) { title, _ ->
            SettingsRow(
                icon = VayuIcons.Artists,
                title = title,
                trailing = SettingsRowTrailing.Switch(
                    checked = tabVisibilityConfig.artistsVisible,
                    onCheckedChange = { onSetTabVisible(TabId.ARTISTS, it) },
                ),
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_TAB_STATS,
            title = stringResource(R.string.settings_tab_stats),
            subtitle = "",
            keywords = listOf("tabs", "hide", "show", "navigation", "dock", "stats", "statistics"),
        ) { title, _ ->
            SettingsRow(
                icon = VayuIcons.Stats,
                title = title,
                trailing = SettingsRowTrailing.Switch(
                    checked = tabVisibilityConfig.statsVisible,
                    onCheckedChange = { onSetTabVisible(TabId.STATS, it) },
                ),
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.APPEARANCE_TAB_PLAYLISTS,
            title = stringResource(R.string.settings_tab_playlists),
            subtitle = "",
            keywords = listOf("tabs", "hide", "show", "navigation", "dock", "playlists"),
        ) { title, _ ->
            SettingsRow(
                icon = VayuIcons.Playlists,
                title = title,
                trailing = SettingsRowTrailing.Switch(
                    checked = tabVisibilityConfig.playlistsVisible,
                    onCheckedChange = { onSetTabVisible(TabId.PLAYLISTS, it) },
                ),
            )
        },
    )

    val libraryItems = listOf(
        SettingsRowEntry(
            id = SettingsEntryKey.LIBRARY_FOLDERS,
            title = stringResource(R.string.settings_library_folders_action_title),
            subtitle = stringResource(R.string.settings_library_folders_action_desc),
            keywords = listOf("folders", "browse", "directory", "directories"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Folders,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Chevron(),
                onClick = onOpenFolders,
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.LIBRARY_SCOPE,
            title = stringResource(R.string.settings_library_scope_title),
            subtitle = uiState.scopeConfig.activeFilterSummary(),
            keywords = listOf("scope", "include", "exclude", "whitelist", "blacklist", "folders"),
        ) { title, subtitle ->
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
                title = title,
                description = subtitle,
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
        },
        SettingsRowEntry(
            id = SettingsEntryKey.LIBRARY_FILTER_BANNER,
            title = stringResource(R.string.settings_show_filter_banner_title),
            subtitle = stringResource(R.string.settings_show_filter_banner_desc),
            keywords = listOf("banner", "filter", "scope"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Filters,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Switch(
                    checked = !uiState.hasSeenScopeExplanation,
                    onCheckedChange = onSetShowFilterBanner,
                ),
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.LIBRARY_EXCLUSIONS,
            title = stringResource(R.string.settings_exclusions_title),
            subtitle = stringResource(R.string.settings_exclusions_desc),
            keywords = listOf("exclusions", "ringtones", "whatsapp", "voice", "recordings", "ignore"),
        ) { title, subtitle ->
            val enabledCount = uiState.defaultExclusions.count { it.isEnabled }
            val totalExclusions = uiState.defaultExclusions.size
            SettingsRow(
                icon = VayuIcons.Filters,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Value(
                    value = stringResource(R.string.settings_exclusions_value, enabledCount, totalExclusions),
                ),
                onClick = { onOpenSheet(SettingsSheetState.DefaultExclusions) },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.LIBRARY_RESCAN,
            title = stringResource(R.string.settings_rescan_title),
            subtitle = if (uiState.syncState.isScanning) {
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
            },
            keywords = listOf("rescan", "scan", "sync", "mediastore", "refresh"),
        ) { title, subtitle ->
            val isScanning = uiState.syncState.isScanning
            SettingsRow(
                icon = VayuIcons.Refresh,
                title = title,
                description = subtitle,
                trailing = if (isScanning) SettingsRowTrailing.Loading else SettingsRowTrailing.Chevron(),
                enabled = !isScanning,
                onClick = onRescanLibrary,
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.LIBRARY_AUDIO_PERMISSION,
            title = stringResource(R.string.settings_perm_audio_title),
            subtitle = stringResource(R.string.settings_perm_audio_desc),
            keywords = listOf("permission", "audio", "storage", "access"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Shield,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Value(
                    value = stringResource(
                        if (hasAudioPermission) R.string.settings_perm_granted else R.string.settings_perm_not_granted,
                    ),
                    highlightValue = hasAudioPermission,
                ),
                onClick = onOpenAppSettings,
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.LIBRARY_BACKUP_RESTORE,
            title = stringResource(R.string.settings_backup_restore_title),
            subtitle = stringResource(R.string.settings_backup_restore_desc),
            keywords = listOf("backup", "restore", "export", "import", "save", "history"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Restore,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Chevron(),
                onClick = { onOpenSheet(SettingsSheetState.BackupAndRestore) },
            )
        },
    )

    val playbackItems = buildList {
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_REPLAYGAIN,
                title = stringResource(R.string.settings_replaygain_title),
                subtitle = stringResource(R.string.settings_replaygain_desc),
                keywords = listOf("replaygain", "volume", "normalization", "gain", "loudness"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Volume,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Switch(
                        checked = uiState.replayGainEnabled,
                        onCheckedChange = onSetReplayGainEnabled,
                    ),
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_SKIP_SILENCE,
                title = "Skip silence",
                subtitle = "Skips quiet gaps inside tracks.",
                keywords = listOf("skip", "silence", "quiet", "gaps", "gapless"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Forward10,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Switch(
                        checked = uiState.skipSilenceEnabled,
                        onCheckedChange = onSetSkipSilenceEnabled,
                    ),
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_AUTO_RESUME,
                title = "Resume when headphones reconnect",
                subtitle = "If music paused because headphones or Bluetooth disconnected, it resumes when the same kind of device reconnects within 5 minutes.",
                keywords = listOf("resume", "bluetooth", "headphones", "playback"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.PlayCircle,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Switch(
                        checked = uiState.autoResumeEnabled,
                        onCheckedChange = onToggleAutoResume,
                    ),
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_RESUME,
                title = stringResource(R.string.settings_resume_playback_title),
                subtitle = stringResource(R.string.settings_resume_playback_desc),
                keywords = listOf("resume", "startup", "restore", "queue"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.PlayCircle,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Switch(
                        checked = uiState.resumePlaybackEnabled,
                        onCheckedChange = onSetResumePlayback,
                    ),
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_SHEET,
                title = stringResource(R.string.settings_playback_sheet_title),
                subtitle = stringResource(R.string.settings_playback_sheet_desc),
                keywords = listOf("playback", "gapless", "settings", "speed", "pitch"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Settings,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Chevron(),
                    onClick = onOpenPlaybackSettings,
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_EQUALIZER,
                title = stringResource(R.string.settings_equalizer_title),
                subtitle = buildEqualizerSummary(uiState),
                keywords = listOf("equalizer", "eq", "bass", "treble", "presets", "audio"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Equalizer,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Chevron(),
                    onClick = onOpenEqualizer,
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_SLEEP_TIMER,
                title = stringResource(R.string.settings_sleep_timer_title),
                subtitle = if (uiState.sleepTimerState.isActive) {
                    if (uiState.sleepTimerState.mode == SleepTimerMode.END_OF_TRACK) {
                        stringResource(R.string.settings_sleep_timer_active_eot)
                    } else {
                        stringResource(R.string.settings_sleep_timer_active)
                    }
                } else {
                    stringResource(R.string.settings_sleep_timer_idle)
                },
                keywords = listOf("sleep", "timer", "bedtime"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Moon,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Chevron(),
                    onClick = onOpenSleepTimer,
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_DEFAULT_TIMER,
                title = stringResource(R.string.settings_default_timer_title),
                subtitle = stringResource(R.string.settings_default_timer_desc),
                keywords = listOf("sleep", "timer", "default", "minutes"),
            ) { title, subtitle ->
                val valueLabel = if (uiState.sleepTimerDefaultEndOfTrack) {
                    stringResource(R.string.settings_timer_end_of_track)
                } else {
                    stringResource(R.string.settings_timer_minutes, uiState.sleepTimerDefaultMinutes)
                }
                SettingsRow(
                    icon = VayuIcons.Moon,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Value(value = valueLabel),
                    onClick = { onOpenSheet(SettingsSheetState.DefaultTimerLength) },
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_FADE_OUT,
                title = stringResource(R.string.settings_fade_out_title),
                subtitle = stringResource(
                    if (uiState.sleepTimerFadeEnabled) {
                        R.string.settings_fade_out_desc_on
                    } else {
                        R.string.settings_fade_out_desc_off
                    },
                ),
                keywords = listOf("fade", "sleep", "timer", "volume"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Volume,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Switch(
                        checked = uiState.sleepTimerFadeEnabled,
                        onCheckedChange = onSetSleepTimerFadeEnabled,
                    ),
                )
            },
        )
        if (uiState.sleepTimerFadeEnabled) {
            add(
                SettingsRowEntry(
                    id = SettingsEntryKey.PLAYBACK_FADE_DURATION,
                    title = stringResource(R.string.settings_fade_duration_title),
                    subtitle = stringResource(R.string.settings_fade_duration_desc),
                    keywords = listOf("fade", "duration", "seconds"),
                ) { title, subtitle ->
                    SettingsRow(
                        icon = VayuIcons.Volume,
                        title = title,
                        description = subtitle,
                        trailing = SettingsRowTrailing.Value(
                            value = stringResource(
                                R.string.settings_fade_duration_value,
                                uiState.sleepTimerFadeDurationSec,
                            ),
                        ),
                        onClick = { onOpenSheet(SettingsSheetState.DefaultFadeDuration) },
                    )
                },
            )
        }
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_KEEP_SCREEN_ON,
                title = stringResource(R.string.settings_keep_screen_on_title),
                subtitle = stringResource(R.string.settings_keep_screen_on_desc),
                keywords = listOf("awake", "screen", "display", "timeout", "sleep"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Focus,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Switch(
                        checked = uiState.keepScreenOnEnabled,
                        onCheckedChange = onSetKeepScreenOnEnabled,
                    ),
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_BEDSIDE_TIMER,
                title = stringResource(R.string.settings_bedside_timer_title),
                subtitle = stringResource(R.string.settings_bedside_timer_desc),
                keywords = listOf("bedside", "sleep", "timer", "oled"),
            ) { title, subtitle ->
                val valueLabel = when (uiState.bedsideTimerMinutes) {
                    BedsideDefaults.TIMER_OFF -> stringResource(R.string.settings_timer_off)
                    BedsideDefaults.TIMER_END_OF_TRACK -> stringResource(R.string.settings_timer_end_of_track)
                    else -> stringResource(R.string.settings_timer_minutes, uiState.bedsideTimerMinutes)
                }
                SettingsRow(
                    icon = VayuIcons.Bedside,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Value(value = valueLabel),
                    onClick = { onOpenSheet(SettingsSheetState.BedsideTimer) },
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_BEDSIDE_BRIGHTNESS,
                title = stringResource(R.string.settings_bedside_brightness_title),
                subtitle = stringResource(R.string.settings_bedside_brightness_desc),
                keywords = listOf("bedside", "brightness", "dim"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Bedside,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Value(value = uiState.bedsideBrightness.label),
                    onClick = { onOpenSheet(SettingsSheetState.BedsideBrightnessPicker) },
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_BEDSIDE_CLOCK,
                title = stringResource(R.string.settings_bedside_clock_title),
                subtitle = stringResource(R.string.settings_bedside_clock_desc),
                keywords = listOf("bedside", "clock", "12h", "24h"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Bedside,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Value(value = uiState.bedsideClockFormat.label),
                    onClick = { onOpenSheet(SettingsSheetState.BedsideClock) },
                )
            },
        )
        val queueCount = uiState.persistedQueueCount
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_SAVED_QUEUE,
                title = when (queueCount) {
                    0 -> stringResource(R.string.settings_saved_queue_empty)
                    1 -> stringResource(R.string.settings_saved_queue_one)
                    else -> stringResource(R.string.settings_saved_queue_many, queueCount)
                },
                subtitle = stringResource(
                    if (uiState.resumePlaybackEnabled) {
                        R.string.settings_saved_queue_restore_on
                    } else {
                        R.string.settings_saved_queue_restore_off
                    },
                ),
                keywords = listOf("queue", "saved"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Queue,
                    title = title,
                    description = subtitle,
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_BATTERY_TIP,
                title = stringResource(R.string.settings_battery_tip_title),
                subtitle = stringResource(R.string.settings_battery_tip_desc),
                keywords = listOf("battery", "unrestricted", "background", "samsung", "one ui"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Battery,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Value(
                        value = stringResource(R.string.settings_battery_tip_value),
                    ),
                    onClick = onOpenAppSettings,
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_NOTIFICATIONS_PERMISSION,
                title = stringResource(R.string.settings_perm_notifications_title),
                subtitle = stringResource(R.string.settings_perm_notifications_desc),
                keywords = listOf("notifications", "permission", "lock screen", "media"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Bell,
                    title = title,
                    description = subtitle,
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
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.PLAYBACK_RECAP_NOTIFICATION,
                title = stringResource(R.string.settings_recap_notification_title),
                subtitle = stringResource(R.string.settings_recap_notification_desc),
                keywords = listOf("recap", "notification", "monthly", "remind"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Bell,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Switch(
                        checked = recapNotificationEnabled && hasNotificationPermission,
                        onCheckedChange = onToggleRecapNotification,
                    ),
                )
            },
        )
    }

    val lyricsItems = listOf(
        SettingsRowEntry(
            id = SettingsEntryKey.LYRICS_STYLE,
            title = stringResource(R.string.settings_lyrics_style_title),
            subtitle = stringResource(R.string.settings_lyrics_style_desc),
            keywords = listOf("lyrics", "style", "fancy", "classic", "synced"),
        ) { title, subtitle ->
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
                title = title,
                description = subtitle,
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
        },
        SettingsRowEntry(
            id = SettingsEntryKey.LYRICS_ALL_FILES,
            title = stringResource(R.string.settings_all_files_title),
            subtitle = stringResource(R.string.settings_all_files_desc),
            keywords = listOf("all files", "sidecar", "lrc", "folder.jpg", "cover.jpg", "permission"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Shield,
                title = title,
                description = subtitle,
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
        },
        SettingsRowEntry(
            id = SettingsEntryKey.LYRICS_SOURCES,
            title = stringResource(R.string.settings_lyrics_sources_title),
            subtitle = stringResource(R.string.settings_lyrics_sources_desc),
            keywords = listOf("lyrics", "sources", "lrclib", "musixmatch", "netease", "providers"),
        ) { title, subtitle ->
            val enabledCount = uiState.lyricsProviders.count { it.isEnabled }
            val totalCount = uiState.lyricsProviders.size
            SettingsRow(
                icon = VayuIcons.Lyrics,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Value(
                    value = stringResource(
                        R.string.settings_lyrics_sources_value,
                        enabledCount,
                        totalCount,
                    ),
                ),
                onClick = { onOpenSheet(SettingsSheetState.LyricsSources) },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.LYRICS_NETWORK_PRIVACY,
            title = stringResource(R.string.settings_network_privacy_title),
            subtitle = stringResource(R.string.settings_network_privacy_desc),
            keywords = listOf("network", "privacy", "offline", "lyrics"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Shield,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Value(
                    value = stringResource(R.string.settings_network_privacy_value),
                    showChevron = false,
                    highlightValue = true,
                ),
            )
        },
    )

    val aboutItems = buildList {
        val versionLabel = formatAppVersionDisplay(runtimeVersionName)
        val codecsLabel = stringResource(R.string.settings_about_codecs_desc)
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.ABOUT_VERSION,
                title = stringResource(R.string.settings_about_app_title),
                subtitle = stringResource(
                    R.string.settings_about_version_line,
                    versionLabel,
                    codecsLabel,
                ),
                keywords = listOf("version", "about", "codecs", "flac", "vayu", "debug"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Info,
                    title = title,
                    description = subtitle,
                )
            },
        )
        if (normalizedGitHubUrl != null) {
            add(
                SettingsRowEntry(
                    id = SettingsEntryKey.ABOUT_GITHUB,
                    title = stringResource(R.string.settings_about_github_title),
                    subtitle = stringResource(R.string.settings_about_github_desc),
                    keywords = listOf("github", "source", "repository", "code"),
                ) { title, subtitle ->
                    SettingsRow(
                        icon = VayuIcons.Document,
                        title = title,
                        description = subtitle,
                        trailing = SettingsRowTrailing.Chevron(icon = VayuIcons.ExternalLink),
                        onClick = onOpenGitHub,
                        actionContentDescription = stringResource(R.string.settings_about_github_cd),
                    )
                },
            )
        }
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.ABOUT_LICENSES,
                title = stringResource(R.string.settings_about_licenses_title),
                subtitle = stringResource(R.string.settings_about_licenses_desc),
                keywords = listOf("licence", "license", "licences", "licenses", "open source", "libraries", "legal"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Document,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Chevron(),
                    onClick = onOpenLicenses,
                    actionContentDescription = stringResource(R.string.settings_about_licenses_cd),
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.ABOUT_LYRICS_SOURCES,
                title = stringResource(R.string.settings_about_lyrics_sources_title),
                subtitle = stringResource(R.string.settings_about_lyrics_sources_desc),
                keywords = listOf("lyrics", "sources", "privacy", "lrclib", "netease"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Lyrics,
                    title = title,
                    description = subtitle,
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.ABOUT_DIAGNOSTIC_INFO,
                title = stringResource(R.string.settings_about_diagnostic_title),
                subtitle = stringResource(R.string.settings_about_diagnostic_desc),
                keywords = listOf("diagnostic", "debug", "version", "privacy"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Info,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Chevron(),
                    onClick = onCopyDiagnosticInfo,
                    actionContentDescription = stringResource(R.string.settings_about_diagnostic_cd),
                )
            },
        )
        add(
            SettingsRowEntry(
                id = SettingsEntryKey.ABOUT_SHOW_INTRO,
                title = stringResource(R.string.settings_about_show_intro_title),
                subtitle = stringResource(R.string.settings_about_show_intro_desc),
                keywords = listOf("intro", "tutorial", "welcome", "help"),
            ) { title, subtitle ->
                SettingsRow(
                    icon = VayuIcons.Info,
                    title = title,
                    description = subtitle,
                    trailing = SettingsRowTrailing.Chevron(),
                    onClick = onShowIntro,
                )
            },
        )
    }

    val dangerItems = listOf(
        SettingsRowEntry(
            id = SettingsEntryKey.DANGER_REBUILD,
            title = stringResource(R.string.settings_rebuild_title),
            subtitle = stringResource(R.string.settings_rebuild_desc),
            keywords = listOf("rebuild", "database", "rescan", "reset"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Rebuild,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Chevron(),
                isDestructive = true,
                enabled = !uiState.syncState.isScanning,
                onClick = { onOpenConfirm(SettingsConfirmAction.REBUILD_LIBRARY) },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.DANGER_RESTORE,
            title = stringResource(R.string.settings_restore_title),
            subtitle = stringResource(R.string.settings_restore_desc),
            keywords = listOf("restore", "defaults", "reset", "library"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Restore,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Chevron(),
                isDestructive = true,
                enabled = !uiState.syncState.isScanning,
                onClick = { onOpenConfirm(SettingsConfirmAction.RESTORE_DEFAULTS) },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.DANGER_CLEAR_QUEUE,
            title = stringResource(R.string.settings_clear_queue_title),
            subtitle = stringResource(
                if (uiState.persistedQueueCount > 0) {
                    R.string.settings_clear_queue_desc
                } else {
                    R.string.settings_clear_queue_empty_desc
                },
            ),
            keywords = listOf("clear", "queue"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Delete,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Chevron(),
                isDestructive = true,
                enabled = uiState.persistedQueueCount > 0,
                onClick = { onOpenConfirm(SettingsConfirmAction.CLEAR_QUEUE) },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.DANGER_CLEAR_ARTWORK,
            title = stringResource(R.string.settings_clear_artwork_title),
            subtitle = uiState.artworkCacheStatusMessage
                ?: stringResource(
                    R.string.settings_clear_artwork_desc,
                    Formatter.formatFileSize(context, uiState.artworkCacheBytes),
                ),
            keywords = listOf("clear", "artwork", "cache", "images"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Delete,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Chevron(),
                isDestructive = true,
                onClick = { onOpenConfirm(SettingsConfirmAction.CLEAR_ARTWORK_CACHE) },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.DANGER_CLEAR_LYRICS,
            title = stringResource(R.string.settings_clear_lyrics_title),
            subtitle = uiState.lyricsCacheStatusMessage
                ?: Formatter.formatFileSize(context, uiState.lyricsCacheBytes).let { lyricsSize ->
                    if (uiState.lyricsCacheEntryCount == 1) {
                        stringResource(R.string.settings_clear_lyrics_desc_one, lyricsSize)
                    } else {
                        stringResource(
                            R.string.settings_clear_lyrics_desc_many,
                            lyricsSize,
                            uiState.lyricsCacheEntryCount,
                        )
                    }
                },
            keywords = listOf("clear", "lyrics", "cache"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Delete,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Chevron(),
                isDestructive = true,
                onClick = { onOpenConfirm(SettingsConfirmAction.CLEAR_LYRICS_CACHE) },
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.EXPERIMENTAL_PREVIEW_MONTHLY_RECAP,
            title = stringResource(R.string.settings_preview_monthly_recap_title),
            subtitle = stringResource(R.string.settings_preview_monthly_recap_desc),
            keywords = listOf("experimental", "recap", "monthly", "preview", "stats"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Stats,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Chevron(),
                onClick = onPreviewMonthlyRecap,
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.EXPERIMENTAL_PREVIEW_YEARLY_RECAP,
            title = stringResource(R.string.settings_preview_yearly_recap_title),
            subtitle = stringResource(R.string.settings_preview_yearly_recap_desc),
            keywords = listOf("experimental", "recap", "yearly", "preview", "stats"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Stats,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Chevron(),
                onClick = onPreviewYearlyRecap,
            )
        },
    )

    val listeningHistoryItems = listOf(
        SettingsRowEntry(
            id = SettingsEntryKey.LISTENING_HISTORY_RECORD,
            title = stringResource(R.string.settings_record_listening_history_title),
            subtitle = stringResource(R.string.settings_record_listening_history_desc),
            keywords = listOf("history", "record", "stats", "statistics", "tracking"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Restore,
                title = title,
                description = subtitle,
                trailing = SettingsRowTrailing.Switch(
                    checked = recordListeningHistory,
                    onCheckedChange = onSetRecordListeningHistory,
                ),
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.LISTENING_HISTORY_COUNT,
            title = pluralStringResource(
                R.plurals.settings_listening_history_count,
                recordedPlaysCount,
                recordedPlaysCount,
            ),
            subtitle = stringResource(R.string.settings_listening_history_count_desc),
            keywords = listOf("history", "count", "plays", "stats"),
        ) { title, subtitle ->
            SettingsRow(
                icon = VayuIcons.Info,
                title = title,
                description = subtitle,
            )
        },
        SettingsRowEntry(
            id = SettingsEntryKey.LISTENING_HISTORY_CLEAR,
            title = stringResource(R.string.settings_clear_listening_history_title),
            keywords = listOf("clear", "history", "delete", "stats"),
        ) { title, _ ->
            SettingsRow(
                icon = VayuIcons.Delete,
                title = title,
                trailing = SettingsRowTrailing.Chevron(),
                isDestructive = true,
                onClick = { onOpenConfirm(SettingsConfirmAction.CLEAR_LISTENING_HISTORY) },
            )
        },
    )

    val appearanceColoursKeys = setOf(
        SettingsEntryKey.APPEARANCE_COLOR_THEME,
        SettingsEntryKey.APPEARANCE_TINT_COVERS_WITH_THEME,
        SettingsEntryKey.APPEARANCE_THEME_MODE,
        SettingsEntryKey.APPEARANCE_AMOLED_BLACK,
        SettingsEntryKey.APPEARANCE_SURFACE_STYLE,
        SettingsEntryKey.APPEARANCE_NOW_PLAYING_BACKGROUND,
        SettingsEntryKey.APPEARANCE_COVER_GRADIENT,
        SettingsEntryKey.APPEARANCE_COVER_GRADIENT_STRENGTH,
    )
    val appearanceLayoutKeys = setOf(
        SettingsEntryKey.APPEARANCE_LIST_DENSITY,
        SettingsEntryKey.APPEARANCE_CARD_ROUNDNESS,
        SettingsEntryKey.APPEARANCE_COVER_SHAPE,
        SettingsEntryKey.APPEARANCE_SHOW_FORMAT_BADGE,
        SettingsEntryKey.APPEARANCE_DOCK_LABELS,
        SettingsEntryKey.APPEARANCE_PROGRESS_BAR_STYLE,
        SettingsEntryKey.APPEARANCE_LYRICS_TEXT_SIZE,
        SettingsEntryKey.HOME_LAYOUT_EDITOR,
    )
    val appearanceTabsKeys = setOf(
        SettingsEntryKey.APPEARANCE_TAB_HOME,
        SettingsEntryKey.APPEARANCE_TAB_TRACKS,
        SettingsEntryKey.APPEARANCE_TAB_ALBUMS,
        SettingsEntryKey.APPEARANCE_TAB_ARTISTS,
        SettingsEntryKey.APPEARANCE_TAB_STATS,
        SettingsEntryKey.APPEARANCE_TAB_PLAYLISTS,
    )
    val appearanceSubGroups = listOf(
        SettingsSubGroupSpec(
            id = "APPEARANCE_COLOURS_AND_SURFACES",
            title = stringResource(R.string.settings_subsection_colours_surfaces),
            keywords = listOf("colours", "colors", "surfaces", "theme", "amoled", "glass", "flat", "artwork", "gradient"),
            items = appearanceItems.filter { it.id in appearanceColoursKeys },
        ),
        SettingsSubGroupSpec(
            id = "APPEARANCE_LAYOUT_AND_COVERS",
            title = stringResource(R.string.settings_subsection_layout_covers),
            keywords = listOf("layout", "covers", "density", "roundness", "shape", "dock", "progress", "home"),
            items = appearanceItems.filter { it.id in appearanceLayoutKeys },
        ),
        SettingsSubGroupSpec(
            id = "APPEARANCE_TABS",
            title = stringResource(R.string.settings_section_tabs),
            keywords = listOf("tabs", "navigation", "dock", "albums", "artists", "stats", "playlists"),
            items = appearanceItems.filter { it.id in appearanceTabsKeys },
        ),
    )

    val libraryFoldersKeys = setOf(
        SettingsEntryKey.LIBRARY_FOLDERS,
        SettingsEntryKey.LIBRARY_SCOPE,
        SettingsEntryKey.LIBRARY_FILTER_BANNER,
        SettingsEntryKey.LIBRARY_EXCLUSIONS,
    )
    val libraryScanKeys = setOf(
        SettingsEntryKey.LIBRARY_RESCAN,
        SettingsEntryKey.LIBRARY_AUDIO_PERMISSION,
        SettingsEntryKey.LIBRARY_BACKUP_RESTORE,
    )
    val librarySubGroups = listOf(
        SettingsSubGroupSpec(
            id = "LIBRARY_FOLDERS_AND_SCOPE",
            title = stringResource(R.string.settings_subsection_folders_scope),
            keywords = listOf("folders", "scope", "exclusions", "filter"),
            items = libraryItems.filter { it.id in libraryFoldersKeys },
        ),
        SettingsSubGroupSpec(
            id = "LIBRARY_SCANNING_AND_BACKUP",
            title = stringResource(R.string.settings_subsection_scanning_backup),
            keywords = listOf("rescan", "scan", "permission", "backup", "restore"),
            items = libraryItems.filter { it.id in libraryScanKeys },
        ),
    )

    val playbackSoundKeys = setOf(
        SettingsEntryKey.PLAYBACK_REPLAYGAIN,
        SettingsEntryKey.PLAYBACK_SKIP_SILENCE,
        SettingsEntryKey.PLAYBACK_EQUALIZER,
    )
    val playbackQueueKeys = setOf(
        SettingsEntryKey.PLAYBACK_AUTO_RESUME,
        SettingsEntryKey.PLAYBACK_RESUME,
        SettingsEntryKey.PLAYBACK_SHEET,
        SettingsEntryKey.PLAYBACK_SAVED_QUEUE,
    )
    val playbackTimerBedsideKeys = setOf(
        SettingsEntryKey.PLAYBACK_SLEEP_TIMER,
        SettingsEntryKey.PLAYBACK_DEFAULT_TIMER,
        SettingsEntryKey.PLAYBACK_FADE_OUT,
        SettingsEntryKey.PLAYBACK_FADE_DURATION,
        SettingsEntryKey.PLAYBACK_KEEP_SCREEN_ON,
        SettingsEntryKey.PLAYBACK_BEDSIDE_TIMER,
        SettingsEntryKey.PLAYBACK_BEDSIDE_BRIGHTNESS,
        SettingsEntryKey.PLAYBACK_BEDSIDE_CLOCK,
    )
    val playbackDeviceKeys = setOf(
        SettingsEntryKey.PLAYBACK_BATTERY_TIP,
        SettingsEntryKey.PLAYBACK_NOTIFICATIONS_PERMISSION,
        SettingsEntryKey.PLAYBACK_RECAP_NOTIFICATION,
    )
    val playbackSubGroups = listOf(
        SettingsSubGroupSpec(
            id = "PLAYBACK_SOUND",
            title = stringResource(R.string.settings_subsection_sound),
            keywords = listOf("sound", "audio", "replaygain", "skip silence", "equalizer", "eq"),
            items = playbackItems.filter { it.id in playbackSoundKeys },
        ),
        SettingsSubGroupSpec(
            id = "PLAYBACK_QUEUE_AND_RESUME",
            title = stringResource(R.string.settings_subsection_queue_resume),
            keywords = listOf("queue", "resume", "bluetooth", "headphones", "saved"),
            items = playbackItems.filter { it.id in playbackQueueKeys },
        ),
        SettingsSubGroupSpec(
            id = "PLAYBACK_TIMER_BEDSIDE_FOCUS",
            title = stringResource(R.string.settings_subsection_timer_bedside_focus),
            keywords = listOf("timer", "sleep", "bedside", "focus", "fade", "clock", "brightness"),
            items = playbackItems.filter { it.id in playbackTimerBedsideKeys },
        ),
        SettingsSubGroupSpec(
            id = "PLAYBACK_DEVICE_AND_NOTIFICATIONS",
            title = stringResource(R.string.settings_subsection_device_notifications),
            keywords = listOf("battery", "notifications", "permission", "recap"),
            items = playbackItems.filter { it.id in playbackDeviceKeys },
        ),
    )

    val dangerLibraryCacheKeys = setOf(
        SettingsEntryKey.DANGER_REBUILD,
        SettingsEntryKey.DANGER_RESTORE,
        SettingsEntryKey.DANGER_CLEAR_QUEUE,
        SettingsEntryKey.DANGER_CLEAR_ARTWORK,
        SettingsEntryKey.DANGER_CLEAR_LYRICS,
    )
    val dangerExperimentalKeys = setOf(
        SettingsEntryKey.EXPERIMENTAL_PREVIEW_MONTHLY_RECAP,
        SettingsEntryKey.EXPERIMENTAL_PREVIEW_YEARLY_RECAP,
    )
    val dangerSubGroups = listOf(
        SettingsSubGroupSpec(
            id = "DANGER_LIBRARY_AND_CACHE",
            title = stringResource(R.string.settings_subsection_library_cache),
            keywords = listOf("rebuild", "restore", "clear", "cache", "queue", "artwork", "lyrics"),
            items = dangerItems.filter { it.id in dangerLibraryCacheKeys },
        ),
        SettingsSubGroupSpec(
            id = "DANGER_EXPERIMENTAL",
            title = stringResource(R.string.settings_section_experimental),
            keywords = listOf("experimental", "recap", "preview", "monthly", "yearly"),
            items = dangerItems.filter { it.id in dangerExperimentalKeys },
        ),
    )

    return listOf(
        SettingsSectionSpec(id = SettingsSectionId.APPEARANCE, subGroups = appearanceSubGroups),
        SettingsSectionSpec(id = SettingsSectionId.PLAYBACK, subGroups = playbackSubGroups),
        SettingsSectionSpec(id = SettingsSectionId.LIBRARY, subGroups = librarySubGroups),
        SettingsSectionSpec(id = SettingsSectionId.LYRICS, items = lyricsItems),
        SettingsSectionSpec(id = SettingsSectionId.OTHER, items = emptyList()),
        SettingsSectionSpec(id = SettingsSectionId.LISTENING_HISTORY, items = listeningHistoryItems),
        SettingsSectionSpec(id = SettingsSectionId.DANGER_ZONE, subGroups = dangerSubGroups),
        SettingsSectionSpec(id = SettingsSectionId.ABOUT, items = aboutItems),
    )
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
            .pressScale(interactionSource)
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

@Composable
private fun BackupAndRestoreSheet(
    state: BackupUiState,
    onExportClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val exportInteraction = remember { MutableInteractionSource() }
    val restoreInteraction = remember { MutableInteractionSource() }

    VayuSheet(
        onDismissRequest = { if (!state.isBusy) onDismiss() },
        paneTitle = stringResource(R.string.settings_backup_restore_title),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.component),
            verticalArrangement = Arrangement.spacedBy(spacing.standard),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VayuColorText(
                    text = stringResource(R.string.settings_backup_restore_title),
                    style = typography.sectionHeading,
                    color = { colors.primaryText },
                )
                IconButton(
                    onClick = onDismiss,
                    enabled = !state.isBusy,
                    modifier = Modifier.size(48.dp),
                ) {
                    VayuTintedIcon(
                        imageVector = VayuIcons.Close,
                        contentDescription = "Close",
                        tint = { colors.primaryText },
                    )
                }
            }

            VayuColorText(
                text = stringResource(R.string.backup_sheet_note),
                style = typography.artistMetadata,
                color = { colors.secondaryText },
            )

            if (state.isBusy) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = colors.accent,
                    trackColor = colors.secondarySurface,
                )
            }

            state.statusMessage?.let { message ->
                VayuColorText(
                    text = message,
                    style = typography.artistMetadata,
                    color = { if (state.isError) colors.error else colors.accentText },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.standard),
            ) {
                Button(
                    onClick = onExportClick,
                    enabled = !state.isBusy,
                    interactionSource = exportInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .pressScale(interactionSource = exportInteraction, enabled = !state.isBusy),
                ) {
                    Text(stringResource(R.string.backup_export_button))
                }

                OutlinedButton(
                    onClick = onRestoreClick,
                    enabled = !state.isBusy,
                    interactionSource = restoreInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .pressScale(interactionSource = restoreInteraction, enabled = !state.isBusy),
                ) {
                    Text(stringResource(R.string.backup_restore_button))
                }
            }

            Spacer(modifier = Modifier.height(spacing.compact))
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

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private val SETTINGS_MAX_CONTENT_WIDTH = 640.dp
