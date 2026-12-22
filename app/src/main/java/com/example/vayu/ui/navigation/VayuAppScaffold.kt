package com.example.vayu.ui.navigation

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.vayu.core.model.SavedPositionPolicy
import kotlinx.coroutines.delay
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.vayu.core.designsystem.CoverGradientBackground
import com.example.vayu.core.designsystem.CoverGradientSpec
import com.example.vayu.core.designsystem.DarkSurfaceContext
import com.example.vayu.core.designsystem.LocalBaseDarkVayuColors
import com.example.vayu.core.designsystem.LocalDarkSurfaceContext
import com.example.vayu.core.designsystem.LocalSurfaceStyle
import com.example.vayu.core.designsystem.LocalThemeTintSample
import com.example.vayu.core.designsystem.LocalVayuBackdropSource
import com.example.vayu.core.designsystem.LocalVayuDockOverlayMetrics
import com.example.vayu.core.designsystem.NowPlayingDefaultDarkVayuColors
import com.example.vayu.core.designsystem.VayuDockOverlayMetrics
import com.example.vayu.core.designsystem.VayuMeshBackground
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.designsystem.decorativeGradientsEnabled
import com.example.vayu.core.designsystem.rememberVayuBackdropSource
import com.example.vayu.core.designsystem.toNowPlayingDarkColorsFromTheme
import com.example.vayu.core.designsystem.toNowPlayingDarkVayuColors
import com.example.vayu.core.designsystem.vayuBackdropSource
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.ui.theme.CoverGradientRoute
import com.example.vayu.ui.theme.rememberCoverGradientStops
import com.example.vayu.ui.theme.resolveCoverGradientSource
import com.example.vayu.core.model.BedsideBrightness
import com.example.vayu.core.model.BedsideClockFormat
import com.example.vayu.core.model.CoverGradientStrength
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeFilter
import com.example.vayu.core.model.LyricsStyle
import com.example.vayu.core.model.NowPlayingBackground
import com.example.vayu.core.model.Playlist
import com.example.vayu.core.model.SmartPlaylistType
import com.example.vayu.core.model.SurfaceStyle
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.albumGroupingKey
import com.example.vayu.lyrics.session.LyricsSessionCoordinator
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.playback.PlaybackController
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.ui.components.LyricsCandidatesSheet
import com.example.vayu.ui.components.PasteLyricsDialog
import com.example.vayu.ui.theme.rememberDarkCoverPalette
import com.example.vayu.ui.theme.rememberTrackCoverColorSample
import com.example.vayu.ui.components.AddToPlaylistSheet
import com.example.vayu.ui.components.AudioInfoSheet
import com.example.vayu.ui.components.BasicTrackInfoSheet
import com.example.vayu.ui.components.EqualizerSheet
import com.example.vayu.ui.components.JumpToCurrentTrackHost
import com.example.vayu.ui.components.LocalJumpToCurrentTrackHost
import com.example.vayu.ui.components.MiniPlayer
import com.example.vayu.ui.components.PlaybackSettingsSheet
import com.example.vayu.ui.components.RecapOverlayHost
import com.example.vayu.ui.onboarding.IntroScreen
import com.example.vayu.ui.components.SleepTimerSheet
import com.example.vayu.ui.components.SplashLogoHandoverCoordinator
import com.example.vayu.ui.components.TrackOptionsSheet
import com.example.vayu.ui.components.VayuNavigationDock
import com.example.vayu.ui.components.VayuNavigationRail
import com.example.vayu.ui.adaptive.CenteredMaxWidthContainer
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.player.BedsideScreen
import com.example.vayu.ui.player.FocusModeScreen
import com.example.vayu.ui.player.NowPlayingScreen
import com.example.vayu.ui.player.defaultQueuePlaylistName
import com.example.vayu.ui.screens.AlbumDetailScreen
import com.example.vayu.ui.screens.AlbumsScreen
import com.example.vayu.ui.screens.ArtistDetailScreen
import com.example.vayu.ui.screens.ArtistsScreen
import com.example.vayu.ui.screens.FavoritesScreen
import com.example.vayu.ui.screens.FolderDetailScreen
import com.example.vayu.ui.screens.FoldersScreen
import com.example.vayu.ui.screens.HistoryScreen
import com.example.vayu.ui.screens.HomeScreen
import com.example.vayu.ui.screens.PlaylistDetailScreen
import com.example.vayu.ui.screens.PlaylistsScreen
import com.example.vayu.ui.screens.RecapViewModel
import com.example.vayu.ui.screens.SettingsScreen
import com.example.vayu.ui.screens.OpenSourceLicensesScreen
import com.example.vayu.ui.screens.SongPostcardSheet
import com.example.vayu.ui.screens.StatisticsScreen
import com.example.vayu.ui.screens.StatisticsViewModel
import com.example.vayu.ui.screens.TracksScreen

private const val ROUTE_SETTINGS = "settings?focusLibrary={focusLibrary}"
private const val ROUTE_SETTINGS_DEFAULT = "settings?focusLibrary=false"
private const val ROUTE_SETTINGS_LIBRARY = "settings?focusLibrary=true"
private const val ROUTE_OPEN_SOURCE_LICENSES = "settings/licenses"
private const val ROUTE_FAVORITES = "favorites"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_FOLDERS = "folders"
private const val ROUTE_ALBUM_DETAIL = "album/{albumKey}"
private const val ROUTE_ARTIST_DETAIL = "artist/{artistName}"
private const val ROUTE_FOLDER_DETAIL = "folder?path={path}"
private const val ROUTE_PLAYLIST_DETAIL = "playlist/{playlistId}"
private const val ROUTE_SMART_PLAYLIST_DETAIL = "smart_playlist/{smartType}"

@OptIn(ExperimentalSharedTransitionApi::class, ExperimentalComposeUiApi::class)
@Composable
fun VayuAppScaffold(
    playbackState: PlaybackUiState,
    playbackController: PlaybackController,
    embeddedArtworkLoader: EmbeddedArtworkLoader,
    lyricsCoordinator: LyricsSessionCoordinator,
    dynamicArtworkEnabled: Boolean,
    coverGradientEnabled: Boolean = true,
    coverGradientStrength: CoverGradientStrength = CoverGradientStrength.NORMAL,
    nowPlayingBackground: NowPlayingBackground = NowPlayingBackground.COVER_FILL,
    lyricsStyle: LyricsStyle = LyricsStyle.FANCY,
    tabVisibilityConfig: TabVisibilityConfig = TabVisibilityConfig(),
    keepScreenOnEnabled: Boolean,
    bedsideTimerMinutes: Int,
    bedsideBrightness: BedsideBrightness,
    bedsideClockFormat: BedsideClockFormat,
    playlists: List<Playlist>,
    scopeConfig: LibraryScopeConfig,
    favoriteIds: Set<Long>,
    onToggleFavorite: (Track) -> Unit,
    onSetFavorites: (List<Track>, Boolean) -> Unit,
    onAddTracksToPlaylist: (playlistId: Long, List<Track>) -> Unit,
    onCreatePlaylistWithTracks: (name: String, description: String?, List<Track>) -> Unit,
    onRequestDeleteTracks: (List<Track>) -> Unit,
    onObserveTrackLibraryDetails: (Long) -> kotlinx.coroutines.flow.Flow<com.example.vayu.data.repository.TrackLibraryDetails> =
        { kotlinx.coroutines.flow.flowOf(com.example.vayu.data.repository.TrackLibraryDetails()) },
    modifier: Modifier = Modifier,
    hasDynamicPalette: Boolean = false,
    isDarkAppearance: Boolean = false,
    lastPlayedTrack: Track? = null,
    newestAlbumTrack: Track? = null,
    hasLibraryTracks: Boolean = false,
    onDarkSurfaceContextChanged: (DarkSurfaceContext) -> Unit = {},
    openRecapFromNotification: Boolean = false,
    onConsumedRecapNotification: () -> Unit = {},
    openNowPlayingFromWidget: Boolean = false,
    onConsumedOpenNowPlaying: () -> Unit = {},
    recapViewModel: RecapViewModel = hiltViewModel(),
    postcardViewModel: StatisticsViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val visibleEntries by navController.visibleEntries.collectAsStateWithLifecycle(emptyList())
    val visibleMainTabRoutes = remember(visibleEntries) {
        visibleEntries.mapNotNull { entry ->
            entry.destination.route?.takeIf(::isMainTabRoute)
        }
    }
    val hasMultipleMainTabsComposed = visibleMainTabRoutes.size > 1
    val hasFlyingDetailVisible = remember(visibleEntries) {
        visibleEntries.any { entry ->
            val route = entry.destination.route
            route == ROUTE_ALBUM_DETAIL ||
                route == ROUTE_ARTIST_DETAIL ||
                route == ROUTE_PLAYLIST_DETAIL ||
                route == ROUTE_SMART_PLAYLIST_DETAIL
        }
    }

    val visibleDestinations = remember(tabVisibilityConfig) {
        visibleVayuDestinations(tabVisibilityConfig)
    }
    val visibleTabIds = remember(tabVisibilityConfig) {
        resolveVisibleTabs(tabVisibilityConfig).toSet()
    }

    LaunchedEffect(currentRoute, visibleDestinations) {
        if (isMainTabRoute(currentRoute) && visibleDestinations.none { it.route == currentRoute }) {
            navController.navigate(VayuDestination.HOME.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    inclusive = false
                }
                launchSingleTop = true
            }
        }
    }

    val currentDestination = when {
        currentRoute == VayuDestination.HOME.route ||
            currentRoute == ROUTE_FAVORITES ||
            currentRoute == ROUTE_HISTORY ||
            currentRoute == ROUTE_FOLDERS ||
            currentRoute?.startsWith("folder?") == true ||
            currentRoute?.startsWith("settings") == true -> VayuDestination.HOME
        currentRoute == VayuDestination.TRACKS.route -> VayuDestination.TRACKS
        currentRoute == VayuDestination.ALBUMS.route ||
            currentRoute?.startsWith("album/") == true -> VayuDestination.ALBUMS
        currentRoute == VayuDestination.ARTISTS.route -> VayuDestination.ARTISTS
        currentRoute?.startsWith("artist/") == true -> when {
            TabId.ARTISTS in visibleTabIds -> VayuDestination.ARTISTS
            TabId.ALBUMS in visibleTabIds -> VayuDestination.ALBUMS
            else -> VayuDestination.HOME
        }
        currentRoute == VayuDestination.STATS.route -> VayuDestination.STATS
        currentRoute == VayuDestination.PLAYLISTS.route ||
            currentRoute?.startsWith("playlist/") == true ||
            currentRoute?.startsWith("smart_playlist/") == true -> VayuDestination.PLAYLISTS
        else -> VayuDestination.HOME
    }

    val showRail = currentRoute?.startsWith("settings") != true
    var isNowPlayingOpen by rememberSaveable { mutableStateOf(false) }
    var isFocusModeOpen by rememberSaveable { mutableStateOf(false) }
    var isBedsideModeOpen by rememberSaveable { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(playbackState.isLoaded) {
        if (!playbackState.isLoaded) {
            isFocusModeOpen = false
            isBedsideModeOpen = false
        }
    }
    var queuePulseTick by remember { mutableIntStateOf(0) }

    var trackForOptionsPayload by remember { mutableStateOf<Pair<Track, List<Track>>?>(null) }
    var trackOptionsRemoveCallback by remember { mutableStateOf<(() -> Unit)?>(null) }
    var tracksForPlaylist by remember { mutableStateOf<List<Track>?>(null) }
    var saveQueueDefaultName by remember { mutableStateOf("") }
    var trackForInfo by remember { mutableStateOf<Track?>(null) }
    var trackForAudioInfo by remember { mutableStateOf<Track?>(null) }
    var showLyricsCandidates by remember { mutableStateOf(false) }
    var showPasteLyrics by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showIntroReplay by rememberSaveable { mutableStateOf(false) }
    var showPlaybackSettingsSheet by remember { mutableStateOf(false) }
    var isNowPlayingLyricsVisible by remember { mutableStateOf(false) }
    var isFocusLyricsVisible by remember { mutableStateOf(false) }
    var isFocusVisualizerVisible by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    val sourcePlaylistId by playbackController.sourcePlaylistId.collectAsStateWithLifecycle()
    val sourcePlaylistName by playbackController.sourcePlaylistName.collectAsStateWithLifecycle()
    val recapState by recapViewModel.uiState.collectAsStateWithLifecycle()
    val isFocusShowing = isNowPlayingOpen && isFocusModeOpen && !isBedsideModeOpen && playbackState.isLoaded
    val isBedsideShowingNow = isNowPlayingOpen && isBedsideModeOpen && playbackState.isLoaded
    val isBlockedByImmersiveMode = isFocusShowing || isBedsideShowingNow

    var isColdStartWaitDone by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!isColdStartWaitDone) {
            delay(1_200L)
            isColdStartWaitDone = true
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        if (isColdStartWaitDone) {
            recapViewModel.checkPendingRecapOnStart(isBlockedByImmersiveMode)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        playbackController.onAppBackgrounded()
    }

    LaunchedEffect(isColdStartWaitDone) {
        if (isColdStartWaitDone) {
            recapViewModel.checkPendingRecapOnStart(isBlockedByImmersiveMode)
        }
    }

    LaunchedEffect(isBlockedByImmersiveMode) {
        if (!isBlockedByImmersiveMode) {
            recapViewModel.onImmersiveModeExited()
        }
    }

    LaunchedEffect(openRecapFromNotification) {
        if (openRecapFromNotification) {
            recapViewModel.openLatestRecap(markShown = true)
            onConsumedRecapNotification()
        }
    }

    LaunchedEffect(openNowPlayingFromWidget, playbackState.isLoaded) {
        if (openNowPlayingFromWidget && playbackState.isLoaded) {
            isNowPlayingOpen = true
            onConsumedOpenNowPlaying()
        }
    }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val waitMs = recapViewModel.currentMillisUntilNextMonthStart()
                delay(waitMs)
                recapViewModel.onMonthRolloverInForeground(isBlockedByImmersiveMode)
            }
        }
    }
    val anyLyricsUiVisible = isNowPlayingOpen && playbackState.isLoaded &&
        (isNowPlayingLyricsVisible || (isFocusModeOpen && isFocusLyricsVisible))
    LaunchedEffect(lifecycleOwner, anyLyricsUiVisible) {
        if (!anyLyricsUiVisible) {
            lyricsCoordinator.setLyricsUiActive(false)
            return@LaunchedEffect
        }
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            lyricsCoordinator.setLyricsUiActive(true)
            try {
                kotlinx.coroutines.awaitCancellation()
            } finally {
                lyricsCoordinator.setLyricsUiActive(false)
            }
        }
    }

    val context = LocalContext.current
    val lyricsState by lyricsCoordinator.uiState.collectAsStateWithLifecycle()
    val sleepTimerState by playbackController.sleepTimerState.collectAsStateWithLifecycle()
    val sleepTimerDefaultMinutes by playbackController.sleepTimerDefaultMinutes.collectAsStateWithLifecycle()
    val sleepTimerDefaultEndOfTrack by playbackController.sleepTimerDefaultEndOfTrack.collectAsStateWithLifecycle()
    val sleepTimerFadeEnabled by playbackController.sleepTimerFadeEnabled.collectAsStateWithLifecycle()
    val sleepTimerFadeDurationSec by playbackController.sleepTimerFadeDurationSec.collectAsStateWithLifecycle()
    val pendingResumePrompt by playbackController.pendingResumePrompt.collectAsStateWithLifecycle()
    val equalizerSettings by playbackController.equalizerSettings.collectAsStateWithLifecycle()
    val equalizerCapabilities by playbackController.equalizerCapabilities.collectAsStateWithLifecycle()
    val replayGainEnabled by playbackController.replayGainEnabled.collectAsStateWithLifecycle()
    val replayGainMode by playbackController.replayGainMode.collectAsStateWithLifecycle()
    val resumePlaybackEnabled by playbackController.resumePlaybackEnabled.collectAsStateWithLifecycle()
    val playbackSpeed by playbackController.playbackSpeed.collectAsStateWithLifecycle()
    val playbackPitchSemitones by playbackController.playbackPitchSemitones.collectAsStateWithLifecycle()
    var visualizerEnabled by remember { mutableStateOf(false) }

    LaunchedEffect(isNowPlayingOpen) {
        if (!isNowPlayingOpen) {
            visualizerEnabled = false
            isFocusVisualizerVisible = false
            playbackController.setVisualizerSurfaceActive(false)
        }
    }

    val isNowPlayingVisualizerActive =
        isNowPlayingOpen && playbackState.isLoaded && !isFocusModeOpen && !isBedsideModeOpen && visualizerEnabled
    val isFocusVisualizerActive = isFocusShowing && isFocusVisualizerVisible
    val anyVisualizerUiVisible = isNowPlayingVisualizerActive || isFocusVisualizerActive
    LaunchedEffect(lifecycleOwner, anyVisualizerUiVisible) {
        if (!anyVisualizerUiVisible) {
            playbackController.setVisualizerSurfaceActive(false)
            return@LaunchedEffect
        }
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            playbackController.setVisualizerSurfaceActive(true)
            try {
                kotlinx.coroutines.awaitCancellation()
            } finally {
                playbackController.setVisualizerSurfaceActive(false)
            }
        }
    }

    val lrcFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val imported = runCatching {
            val fileName = context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
            val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                if (bytes.size > 512 * 1024) {
                    null
                } else {
                    String(bytes, Charsets.UTF_8).trimStart('\uFEFF')
                }
            }
            fileName to text
        }.getOrNull()

        val text = imported?.second?.takeIf { it.isNotBlank() }
        if (text != null) {
            lyricsCoordinator.importLyricsText(text, imported.first)
            playbackController.showMessage("Imported lyrics")
        } else {
            playbackController.showMessage("Could not read lyrics file")
        }
    }

    val navigateToAlbum: (Track) -> Unit = { track ->
        isNowPlayingOpen = false
        navController.navigate("album/${Uri.encode(track.albumGroupingKey())}")
    }

    val navigateToArtist: (String) -> Unit = { artistName ->
        isNowPlayingOpen = false
        navController.navigate("artist/${Uri.encode(artistName)}")
    }

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val motion = VayuThemeTokens.motion
    val adaptive = LocalVayuAdaptiveLayout.current
    val showBottomNavBar = !adaptive.useNavigationRail && isMainTabRoute(currentRoute)

    val onSelectTab: (VayuDestination) -> Unit = { destination ->
        if (destination != currentDestination || currentRoute != destination.route) {
            navController.navigate(destination.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val density = LocalDensity.current
    var measuredNavBarHeightPx by rememberSaveable { mutableIntStateOf(0) }
    var measuredMiniPlayerHeightPx by rememberSaveable { mutableIntStateOf(0) }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val effectiveNavBarHeightDp = if (measuredNavBarHeightPx > 0) {
        with(density) { measuredNavBarHeightPx.toDp() }
    } else {
        NAV_BAR_FALLBACK_HEIGHT_DP
    }
    val effectiveMiniPlayerHeightDp = if (measuredMiniPlayerHeightPx > 0) {
        with(density) { measuredMiniPlayerHeightPx.toDp() }
    } else {
        MINI_PLAYER_FALLBACK_HEIGHT_DP
    }
    val targetTabClearanceDp = computeDockOverlayClearance(
        showBottomNavBar = !adaptive.useNavigationRail,
        reserveMiniPlayerSpace = playbackState.isLoaded,
        measuredNavBarHeight = effectiveNavBarHeightDp,
        measuredMiniPlayerHeight = effectiveMiniPlayerHeightDp,
        bottomInsetMargin = spacing.standard,
        miniToNavGap = spacing.compact,
        emptyClearance = spacing.component,
        navigationBarInset = navBarBottom,
    )
    val targetDetailClearanceDp = computeDockOverlayClearance(
        showBottomNavBar = false,
        reserveMiniPlayerSpace = playbackState.isLoaded,
        measuredNavBarHeight = effectiveNavBarHeightDp,
        measuredMiniPlayerHeight = effectiveMiniPlayerHeightDp,
        bottomInsetMargin = spacing.standard,
        miniToNavGap = spacing.compact,
        emptyClearance = spacing.component,
        navigationBarInset = navBarBottom,
    )
    val clearanceAnimSpec = remember(motion.reducedMotion) {
        if (motion.reducedMotion) {
            snap()
        } else {
            tween<Dp>(durationMillis = DOCK_CLEARANCE_ANIMATION_MS, easing = FastOutSlowInEasing)
        }
    }
    val animatedTabClearanceDp by animateDpAsState(
        targetValue = targetTabClearanceDp,
        animationSpec = clearanceAnimSpec,
        label = "tabBottomClearance",
    )
    val animatedDetailClearanceDp by animateDpAsState(
        targetValue = targetDetailClearanceDp,
        animationSpec = clearanceAnimSpec,
        label = "detailBottomClearance",
    )
    val tabDockClearancePadding = PaddingValues(bottom = animatedTabClearanceDp)
    val detailDockClearancePadding = PaddingValues(bottom = animatedDetailClearanceDp)
    val activeBottomClearanceDp = if (showBottomNavBar) animatedTabClearanceDp else animatedDetailClearanceDp
    val dockOverlayHeight = computeDockOverlayClearance(
        showBottomNavBar = showBottomNavBar,
        reserveMiniPlayerSpace = playbackState.isLoaded,
        measuredNavBarHeight = effectiveNavBarHeightDp,
        measuredMiniPlayerHeight = effectiveMiniPlayerHeightDp,
        bottomInsetMargin = spacing.standard,
        miniToNavGap = spacing.compact,
        emptyClearance = spacing.component,
    )
    val dockOverlayMetrics = remember { VayuDockOverlayMetrics() }
    with(density) {
        dockOverlayMetrics.hasBottomNavBar = !adaptive.useNavigationRail
        dockOverlayMetrics.hasMiniPlayer = playbackState.isLoaded
        dockOverlayMetrics.navBarBottomInsetPx = navBarBottom.toPx()
        dockOverlayMetrics.bottomMarginPx = spacing.standard.toPx()
        dockOverlayMetrics.miniToNavGapPx = spacing.compact.toPx()
        dockOverlayMetrics.navBarHeightPx = effectiveNavBarHeightDp.toPx()
        dockOverlayMetrics.miniPlayerHeightPx = effectiveMiniPlayerHeightDp.toPx()
    }

    val tabEnterSpec = if (motion.reducedMotion) {
        EnterTransition.None
    } else {
        fadeIn(animationSpec = motion.tabCrossfadeTween()) +
            scaleIn(initialScale = 0.985f, animationSpec = motion.tabCrossfadeTween())
    }
    val tabExitSpec = if (motion.reducedMotion) {
        ExitTransition.None
    } else {
        fadeOut(animationSpec = motion.shortTween(180))
    }

    val transitionTable = remember(motion, tabEnterSpec, tabExitSpec) {
        buildTransitionSpecTable(
            motion = motion,
            tabEnter = tabEnterSpec,
            tabExit = tabExitSpec,
        )
    }
    val tabDefaultSpec = transitionTable.getValue(
        selectTransitionKind(
            destinationType = VayuDestinationType.TAB,
            reducedMotion = motion.reducedMotion,
        ),
    )
    val detailSlideSpec = transitionTable.getValue(
        selectTransitionKind(
            destinationType = VayuDestinationType.DETAIL,
            reducedMotion = motion.reducedMotion,
            flyingCoverActive = false,
        ),
    )
    val settingsPopToHomeSpec = transitionTable.getValue(
        if (motion.reducedMotion) VayuTransitionKind.INSTANT else VayuTransitionKind.TAB_SLIDE_FROM_RIGHT,
    )
    val overlayModeSpec = transitionTable.getValue(
        selectTransitionKind(
            destinationType = VayuDestinationType.OVERLAY_MODE,
            reducedMotion = motion.reducedMotion,
        ),
    )
    val nowPlayingTransitionState = remember { MutableTransitionState(false) }
    LaunchedEffect(isNowPlayingOpen, playbackState.isLoaded) {
        nowPlayingTransitionState.targetState = isNowPlayingOpen && playbackState.isLoaded
    }

    val baseDarkColors = LocalBaseDarkVayuColors.current
    val themeTintActive = LocalThemeTintSample.current != null
    val nowPlayingDarkPalette = rememberDarkCoverPalette(
        track = if (isNowPlayingOpen && playbackState.isLoaded) playbackState.currentTrack else null,
        enabled = dynamicArtworkEnabled && !themeTintActive,
        embeddedArtworkLoader = embeddedArtworkLoader,
    )
    val nowPlayingColorSample = rememberTrackCoverColorSample(
        track = if (isNowPlayingOpen && playbackState.isLoaded) playbackState.currentTrack else null,
        enabled = dynamicArtworkEnabled,
        embeddedArtworkLoader = embeddedArtworkLoader,
    )
    val isAlwaysDarkPlayerActive = isNowPlayingOpen && playbackState.isLoaded
    val fallbackDarkTokens = remember(baseDarkColors) {
        baseDarkColors.toNowPlayingDarkColorsFromTheme()
    }
    val activeDarkSurfaceContext = remember(
        isAlwaysDarkPlayerActive,
        isBedsideModeOpen,
        nowPlayingDarkPalette,
        dynamicArtworkEnabled,
        fallbackDarkTokens,
        themeTintActive,
    ) {
        if (isAlwaysDarkPlayerActive) {
            val darkColors = if (isBedsideModeOpen) {
                NowPlayingDefaultDarkVayuColors
            } else if (themeTintActive) {
                fallbackDarkTokens
            } else {
                nowPlayingDarkPalette.toNowPlayingDarkVayuColors(
                    dynamicArtworkEnabled = dynamicArtworkEnabled,
                    fallbackDarkColors = fallbackDarkTokens,
                )
            }
            DarkSurfaceContext(
                isDarkContext = true,
                darkColors = darkColors,
            )
        } else {
            DarkSurfaceContext()
        }
    }
    LaunchedEffect(activeDarkSurfaceContext) {
        onDarkSurfaceContextChanged(activeDarkSurfaceContext)
    }

    val jumpToCurrentTrackHost = remember { JumpToCurrentTrackHost() }
    val rootBackdropSource = rememberVayuBackdropSource()
    val backdropScrollNotifier = remember(rootBackdropSource) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if ((consumed.x != 0f || consumed.y != 0f) && rootBackdropSource.hasActiveConsumers) {
                    rootBackdropSource.invalidateConsumers()
                }
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(currentRoute, playbackState.currentTrack?.mediaStoreId) {
        if (rootBackdropSource.hasActiveConsumers) {
            rootBackdropSource.invalidateConsumers()
        }
    }
    SharedTransitionLayout(modifier = modifier.fillMaxSize()) {
        CompositionLocalProvider(
            LocalSharedTransitionScope provides this@SharedTransitionLayout,
            LocalVayuDockOverlayMetrics provides dockOverlayMetrics,
            LocalVayuBottomClearance provides activeBottomClearanceDp,
            LocalVayuBackdropSource provides rootBackdropSource,
            LocalJumpToCurrentTrackHost provides jumpToCurrentTrackHost,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { testTagsAsResourceId = true },
            ) {
            val isBedsideShowing = isNowPlayingOpen && isBedsideModeOpen && playbackState.isLoaded
            VayuMeshBackground(
                isDynamicMeshActive = dynamicArtworkEnabled && hasDynamicPalette,
                isDarkAppearance = isDarkAppearance,
                dynamicArtworkEnabled = dynamicArtworkEnabled,
                isBedsideVisible = isBedsideShowing,
            )

            val coverAppearance = if (isDarkAppearance) CoverAppearance.DARK else CoverAppearance.LIGHT
            val rootGradientRoute = if (currentRoute == VayuDestination.HOME.route) {
                CoverGradientRoute.HOME
            } else {
                CoverGradientRoute.TAB
            }
            val rootGradientSource = remember(
                rootGradientRoute,
                playbackState.currentTrack,
                lastPlayedTrack,
                newestAlbumTrack,
                hasLibraryTracks,
            ) {
                resolveCoverGradientSource(
                    route = rootGradientRoute,
                    currentTrack = playbackState.currentTrack,
                    lastPlayedTrack = lastPlayedTrack,
                    homeHeroFallbackTrack = if (hasLibraryTracks) newestAlbumTrack else null,
                )
            }
            val rootGradientStops = rememberCoverGradientStops(
                source = rootGradientSource,
                enabled = decorativeGradientsEnabled(coverGradientEnabled, LocalSurfaceStyle.current),
                dynamicArtworkEnabled = dynamicArtworkEnabled,
                appearance = coverAppearance,
                embeddedArtworkLoader = embeddedArtworkLoader,
                strength = coverGradientStrength,
                heightFraction = if (rootGradientRoute == CoverGradientRoute.HOME) {
                    CoverGradientSpec.HOME_GRADIENT_HEIGHT_FRACTION
                } else {
                    CoverGradientSpec.GRADIENT_HEIGHT_FRACTION
                },
            )
            CoverGradientBackground(
                targetStops = rootGradientStops,
                isVisible = (isMainTabRoute(currentRoute) || isRootGradientDetailRoute(currentRoute)) && !isBedsideShowing,
            )

            Row(modifier = Modifier.fillMaxSize()) {
                if (adaptive.useNavigationRail) {
                    androidx.compose.animation.AnimatedVisibility(visible = showRail) {
                        VayuNavigationRail(
                            currentDestination = currentDestination,
                            onSelectDestination = onSelectTab,
                            visibleDestinations = visibleDestinations,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .nestedScroll(backdropScrollNotifier)
                            .vayuBackdropSource(rootBackdropSource),
                    ) {
                        NavHost(
                        navController = navController,
                        startDestination = VayuDestination.HOME.route,
                        enterTransition = {
                            val fromRoute = initialState.destination.route
                            val toRoute = targetState.destination.route
                            if (isMainTabRoute(fromRoute) && isMainTabRoute(toRoute)) {
                                transitionTable.getValue(
                                    selectTabTransitionKind(
                                        fromIndex = tabIndexForRoute(fromRoute, visibleDestinations),
                                        toIndex = tabIndexForRoute(toRoute, visibleDestinations),
                                        reducedMotion = motion.reducedMotion,
                                    ),
                                ).enter
                            } else {
                                tabDefaultSpec.enter
                            }
                        },
                        exitTransition = {
                            val fromRoute = initialState.destination.route
                            val toRoute = targetState.destination.route
                            if (isMainTabRoute(fromRoute) && isMainTabRoute(toRoute)) {
                                transitionTable.getValue(
                                    selectTabTransitionKind(
                                        fromIndex = tabIndexForRoute(fromRoute, visibleDestinations),
                                        toIndex = tabIndexForRoute(toRoute, visibleDestinations),
                                        reducedMotion = motion.reducedMotion,
                                    ),
                                ).exit
                            } else {
                                val flyingCover = isAlbumFlyingCoverRoute(
                                    fromRoute = fromRoute,
                                    toRoute = toRoute,
                                    useTwoPane = adaptive.useTwoPaneMasterDetail,
                                ) || isArtistFlyingCoverRoute(
                                    fromRoute = fromRoute,
                                    toRoute = toRoute,
                                    useTwoPane = adaptive.useTwoPaneMasterDetail,
                                ) || isPlaylistFlyingCoverRoute(
                                    fromRoute = fromRoute,
                                    toRoute = toRoute,
                                    useTwoPane = adaptive.useTwoPaneMasterDetail,
                                )
                                transitionTable.getValue(
                                    selectTransitionKind(
                                        destinationType = VayuDestinationType.DETAIL,
                                        reducedMotion = motion.reducedMotion,
                                        flyingCoverActive = flyingCover,
                                    ),
                                ).exit
                            }
                        },
                        popEnterTransition = {
                            val fromRoute = initialState.destination.route
                            val toRoute = targetState.destination.route
                            if (fromRoute == ROUTE_SETTINGS && toRoute == VayuDestination.HOME.route) {
                                settingsPopToHomeSpec.popEnter
                            } else if (isMainTabRoute(fromRoute) && isMainTabRoute(toRoute)) {
                                transitionTable.getValue(
                                    selectTabTransitionKind(
                                        fromIndex = tabIndexForRoute(fromRoute, visibleDestinations),
                                        toIndex = tabIndexForRoute(toRoute, visibleDestinations),
                                        reducedMotion = motion.reducedMotion,
                                    ),
                                ).popEnter
                            } else if (isMainTabRoute(fromRoute)) {
                                tabDefaultSpec.popEnter
                            } else {
                                val flyingCover = isAlbumFlyingCoverRoute(
                                    fromRoute = toRoute,
                                    toRoute = fromRoute,
                                    useTwoPane = adaptive.useTwoPaneMasterDetail,
                                ) || isArtistFlyingCoverRoute(
                                    fromRoute = toRoute,
                                    toRoute = fromRoute,
                                    useTwoPane = adaptive.useTwoPaneMasterDetail,
                                ) || isPlaylistFlyingCoverRoute(
                                    fromRoute = toRoute,
                                    toRoute = fromRoute,
                                    useTwoPane = adaptive.useTwoPaneMasterDetail,
                                )
                                transitionTable.getValue(
                                    selectTransitionKind(
                                        destinationType = VayuDestinationType.DETAIL,
                                        reducedMotion = motion.reducedMotion,
                                        flyingCoverActive = flyingCover,
                                    ),
                                ).popEnter
                            }
                        },
                        popExitTransition = {
                            val fromRoute = initialState.destination.route
                            val toRoute = targetState.destination.route
                            if (isMainTabRoute(fromRoute) && isMainTabRoute(toRoute)) {
                                transitionTable.getValue(
                                    selectTabTransitionKind(
                                        fromIndex = tabIndexForRoute(fromRoute, visibleDestinations),
                                        toIndex = tabIndexForRoute(toRoute, visibleDestinations),
                                        reducedMotion = motion.reducedMotion,
                                    ),
                                ).popExit
                            } else {
                                detailSlideSpec.popExit
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    ) {
            composable(VayuDestination.HOME.route) {
                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@composable) {
                    CenteredMaxWidthContainer {
                        HomeScreen(
                            contentPadding = tabDockClearancePadding,
                            dynamicArtworkEnabled = dynamicArtworkEnabled,
                            embeddedArtworkLoader = embeddedArtworkLoader,
                            isHomeVisible = currentRoute == VayuDestination.HOME.route && !isNowPlayingOpen,
                            onOpenSettings = { navController.navigate(ROUTE_SETTINGS_DEFAULT) },
                            onOpenLibrarySettings = { navController.navigate(ROUTE_SETTINGS_LIBRARY) },
                            onOpenFavorites = { navController.navigate(ROUTE_FAVORITES) },
                            onOpenHistory = { navController.navigate(ROUTE_HISTORY) },
                            onOpenNowPlaying = { isNowPlayingOpen = true },
                            onOpenRecentlyAdded = {
                                navController.navigate("smart_playlist/${SmartPlaylistType.RECENTLY_ADDED.routeKey}")
                            },
                            onOpenMostPlayed = {
                                navController.navigate("smart_playlist/${SmartPlaylistType.MOST_PLAYED.routeKey}")
                            },
                            onOpenTrackOptions = { track, context -> trackForOptionsPayload = track to context },
                        )
                    }
                }
            }
            composable(
                route = ROUTE_FAVORITES,
                enterTransition = { detailSlideSpec.enter },
                exitTransition = { detailSlideSpec.exit },
                popEnterTransition = { detailSlideSpec.popEnter },
                popExitTransition = { detailSlideSpec.popExit },
            ) {
                CenteredMaxWidthContainer {
                    FavoritesScreen(
                        contentPadding = detailDockClearancePadding,
                        favoriteIds = favoriteIds,
                        onNavigateBack = { navController.popBackStack() },
                        onOpenTrackOptions = { track, context -> trackForOptionsPayload = track to context },
                        onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                        onSetFavorites = onSetFavorites,
                        onDeleteTracks = onRequestDeleteTracks,
                    )
                }
            }
            composable(
                route = ROUTE_HISTORY,
                enterTransition = { detailSlideSpec.enter },
                exitTransition = { detailSlideSpec.exit },
                popEnterTransition = { detailSlideSpec.popEnter },
                popExitTransition = { detailSlideSpec.popExit },
            ) {
                CenteredMaxWidthContainer {
                    HistoryScreen(
                        contentPadding = detailDockClearancePadding,
                        favoriteIds = favoriteIds,
                        onNavigateBack = { navController.popBackStack() },
                        onOpenAlbum = { albumKey ->
                            navController.navigate("album/${Uri.encode(albumKey)}")
                        },
                        onOpenTrackOptions = { track, context -> trackForOptionsPayload = track to context },
                        onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                        onSetFavorites = onSetFavorites,
                        onDeleteTracks = onRequestDeleteTracks,
                    )
                }
            }
            composable(
                route = ROUTE_SETTINGS,
                arguments = listOf(
                    navArgument("focusLibrary") {
                        type = NavType.BoolType
                        defaultValue = false
                    },
                ),
                enterTransition = { detailSlideSpec.enter },
                exitTransition = { detailSlideSpec.exit },
                popEnterTransition = { detailSlideSpec.popEnter },
                popExitTransition = {
                    if (targetState.destination.route == VayuDestination.HOME.route) {
                        settingsPopToHomeSpec.popExit
                    } else {
                        detailSlideSpec.popExit
                    }
                },
            ) { entry ->
                val focusLibrary = entry.arguments?.getBoolean("focusLibrary") == true
                val navigateBackFromSettings = { popBackOnce(navController, entry) }
                BackHandler(enabled = currentRoute == ROUTE_SETTINGS) {
                    navigateBackFromSettings()
                }
                CenteredMaxWidthContainer {
                    SettingsScreen(
                        contentPadding = detailDockClearancePadding,
                        onNavigateBack = navigateBackFromSettings,
                        focusLibrary = focusLibrary,
                        coverGradientSourceTrack = playbackState.currentTrack ?: lastPlayedTrack,
                        dynamicArtworkEnabled = dynamicArtworkEnabled,
                        isDarkAppearance = isDarkAppearance,
                        embeddedArtworkLoader = embeddedArtworkLoader,
                        onOpenEqualizer = { showEqualizerSheet = true },
                        onOpenSleepTimer = { showSleepTimerSheet = true },
                        onOpenPlaybackSettings = { showPlaybackSettingsSheet = true },
                        onOpenFolders = { navController.navigate(ROUTE_FOLDERS) },
                        onPreviewMonthlyRecap = {
                            recapViewModel.openPreviewRecap(isYearly = false) {
                                playbackController.showMessage(
                                    context.getString(com.example.vayu.R.string.recap_preview_no_data),
                                )
                            }
                        },
                        onPreviewYearlyRecap = {
                            recapViewModel.openPreviewRecap(isYearly = true) {
                                playbackController.showMessage(
                                    context.getString(com.example.vayu.R.string.recap_preview_no_data),
                                )
                            }
                        },
                        onShowIntro = { showIntroReplay = true },
                        onOpenLicenses = { navController.navigate(ROUTE_OPEN_SOURCE_LICENSES) },
                    )
                }
            }
            composable(
                route = ROUTE_OPEN_SOURCE_LICENSES,
                enterTransition = { detailSlideSpec.enter },
                exitTransition = { detailSlideSpec.exit },
                popEnterTransition = { detailSlideSpec.popEnter },
                popExitTransition = { detailSlideSpec.popExit },
            ) {
                CenteredMaxWidthContainer {
                    OpenSourceLicensesScreen(
                        contentPadding = detailDockClearancePadding,
                        onNavigateBack = { navController.popBackStack() },
                    )
                }
            }
            composable(VayuDestination.TRACKS.route) {
                BackHandler(enabled = currentRoute == VayuDestination.TRACKS.route) {
                    onSelectTab(VayuDestination.HOME)
                }
                CenteredMaxWidthContainer {
                    TracksScreen(
                        contentPadding = tabDockClearancePadding,
                        favoriteIds = favoriteIds,
                        isFrontScreen = !isNowPlayingOpen && currentRoute == VayuDestination.TRACKS.route,
                        onOpenTrackOptions = { track, context -> trackForOptionsPayload = track to context },
                        onOpenLibrarySettings = { navController.navigate(ROUTE_SETTINGS_LIBRARY) },
                        onOpenFolders = { navController.navigate(ROUTE_FOLDERS) },
                        onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                        onSetFavorites = onSetFavorites,
                        onDeleteTracks = onRequestDeleteTracks,
                    )
                }
            }
            composable(VayuDestination.ALBUMS.route) {
                if (TabId.ALBUMS in visibleTabIds) {
                    BackHandler(enabled = currentRoute == VayuDestination.ALBUMS.route) {
                        onSelectTab(VayuDestination.HOME)
                    }
                    val tabTransition = this@composable.transition
                val enableAlbumsSharedElement = shouldEnableTabSharedElement(
                    tab = VayuDestination.ALBUMS,
                    selectedTabRoute = currentRoute,
                    isTabSettled = tabTransition.currentState == EnterExitState.Visible &&
                        tabTransition.targetState == EnterExitState.Visible,
                    isDetailTransitionForThisTab = !hasMultipleMainTabsComposed &&
                        hasFlyingDetailVisible &&
                        visibleMainTabRoutes.singleOrNull() == VayuDestination.ALBUMS.route,
                    hasMultipleMainTabsComposed = hasMultipleMainTabsComposed,
                )
                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@composable) {
                    if (adaptive.useTwoPaneMasterDetail) {
                        var selectedAlbumKey by rememberSaveable { mutableStateOf<String?>(null) }
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(0.45f)
                                    .fillMaxHeight(),
                            ) {
                                AlbumsScreen(
                                    contentPadding = tabDockClearancePadding,
                                    selectedAlbumKey = selectedAlbumKey,
                                    enableSharedElement = enableAlbumsSharedElement,
                                    onOpenAlbum = { selectedAlbumKey = it },
                                    onOpenLibrarySettings = { navController.navigate(ROUTE_SETTINGS_LIBRARY) },
                                )
                            }
                            VerticalDivider(color = colors.divider)
                            Box(
                                modifier = Modifier
                                    .weight(0.55f)
                                    .fillMaxHeight(),
                            ) {
                                val activeKey = selectedAlbumKey
                                if (activeKey != null) {
                                    AlbumDetailScreen(
                                        albumKey = activeKey,
                                        contentPadding = detailDockClearancePadding,
                                        favoriteIds = favoriteIds,
                                        showBackButton = false,
                                        isFrontScreen = !isNowPlayingOpen && currentRoute == VayuDestination.ALBUMS.route,
                                        onNavigateBack = { selectedAlbumKey = null },
                                        onOpenArtist = navigateToArtist,
                                        onOpenTrackOptions = { track, context -> trackForOptionsPayload = track to context },
                                        onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                                        onSetFavorites = onSetFavorites,
                                        onDeleteTracks = onRequestDeleteTracks,
                                    )
                                } else {
                                    TwoPaneEmptyPlaceholder(message = "Select an album to inspect its tracks")
                                }
                            }
                        }
                    } else {
                        CenteredMaxWidthContainer(maxWidth = 1120.dp) {
                            AlbumsScreen(
                                contentPadding = tabDockClearancePadding,
                                enableSharedElement = enableAlbumsSharedElement,
                                onOpenAlbum = { albumKey ->
                                    navController.navigate("album/${Uri.encode(albumKey)}")
                                },
                                onOpenLibrarySettings = { navController.navigate(ROUTE_SETTINGS_LIBRARY) },
                            )
                        }
                    }
                }
                }
            }
            composable(VayuDestination.ARTISTS.route) {
                if (TabId.ARTISTS in visibleTabIds) {
                    BackHandler(enabled = currentRoute == VayuDestination.ARTISTS.route) {
                        onSelectTab(VayuDestination.HOME)
                    }
                    val tabTransition = this@composable.transition
                    val enableArtistsSharedElement = shouldEnableTabSharedElement(
                        tab = VayuDestination.ARTISTS,
                        selectedTabRoute = currentRoute,
                        isTabSettled = tabTransition.currentState == EnterExitState.Visible &&
                            tabTransition.targetState == EnterExitState.Visible,
                        isDetailTransitionForThisTab = !hasMultipleMainTabsComposed &&
                            hasFlyingDetailVisible &&
                            visibleMainTabRoutes.singleOrNull() == VayuDestination.ARTISTS.route,
                        hasMultipleMainTabsComposed = hasMultipleMainTabsComposed,
                    )
                    CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@composable) {
                        CenteredMaxWidthContainer(maxWidth = 1120.dp) {
                            ArtistsScreen(
                                contentPadding = tabDockClearancePadding,
                                isTabVisible = currentRoute == VayuDestination.ARTISTS.route,
                                enableSharedElement = enableArtistsSharedElement,
                                onOpenArtist = { artistName ->
                                    navController.navigate("artist/${Uri.encode(artistName)}")
                                },
                                onOpenLibrarySettings = { navController.navigate(ROUTE_SETTINGS_LIBRARY) },
                            )
                        }
                    }
                }
            }
            composable(
                route = ROUTE_ALBUM_DETAIL,
                arguments = listOf(navArgument("albumKey") { type = NavType.StringType }),
                enterTransition = {
                    val flying = isAlbumFlyingCoverRoute(
                        fromRoute = initialState.destination.route,
                        toRoute = targetState.destination.route,
                        useTwoPane = adaptive.useTwoPaneMasterDetail,
                    )
                    selectFlyingDetailTransition(transitionTable, motion.reducedMotion, flying).enter
                },
                exitTransition = { detailSlideSpec.exit },
                popEnterTransition = { detailSlideSpec.popEnter },
                popExitTransition = {
                    val flying = isAlbumFlyingCoverRoute(
                        fromRoute = targetState.destination.route,
                        toRoute = initialState.destination.route,
                        useTwoPane = adaptive.useTwoPaneMasterDetail,
                    )
                    selectFlyingDetailTransition(transitionTable, motion.reducedMotion, flying).popExit
                },
            ) { entry ->
                val albumKey = Uri.decode(entry.arguments?.getString("albumKey").orEmpty())
                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@composable) {
                    CenteredMaxWidthContainer {
                        AlbumDetailScreen(
                            albumKey = albumKey,
                            contentPadding = detailDockClearancePadding,
                            favoriteIds = favoriteIds,
                            isFrontScreen = !isNowPlayingOpen && currentRoute == ROUTE_ALBUM_DETAIL,
                            coverGradientEnabled = coverGradientEnabled,
                            coverGradientStrength = coverGradientStrength,
                            dynamicArtworkEnabled = dynamicArtworkEnabled,
                            isDarkAppearance = isDarkAppearance,
                            embeddedArtworkLoader = embeddedArtworkLoader,
                            onNavigateBack = { navController.popBackStack() },
                            onOpenArtist = navigateToArtist,
                            onOpenTrackOptions = { track, context -> trackForOptionsPayload = track to context },
                            onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                            onSetFavorites = onSetFavorites,
                            onDeleteTracks = onRequestDeleteTracks,
                        )
                    }
                }
            }
            composable(
                route = ROUTE_ARTIST_DETAIL,
                arguments = listOf(navArgument("artistName") { type = NavType.StringType }),
                enterTransition = {
                    val flying = isArtistFlyingCoverRoute(
                        fromRoute = initialState.destination.route,
                        toRoute = targetState.destination.route,
                        useTwoPane = adaptive.useTwoPaneMasterDetail,
                    )
                    selectFlyingDetailTransition(transitionTable, motion.reducedMotion, flying).enter
                },
                exitTransition = { detailSlideSpec.exit },
                popEnterTransition = { detailSlideSpec.popEnter },
                popExitTransition = {
                    val flying = isArtistFlyingCoverRoute(
                        fromRoute = targetState.destination.route,
                        toRoute = initialState.destination.route,
                        useTwoPane = adaptive.useTwoPaneMasterDetail,
                    )
                    selectFlyingDetailTransition(transitionTable, motion.reducedMotion, flying).popExit
                },
            ) { entry ->
                val artistName = Uri.decode(entry.arguments?.getString("artistName").orEmpty())
                val navigateBackFromArtist = { popBackOnce(navController, entry) }
                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@composable) {
                    CenteredMaxWidthContainer {
                        ArtistDetailScreen(
                            artistName = artistName,
                            contentPadding = detailDockClearancePadding,
                            onNavigateBack = navigateBackFromArtist,
                            onOpenTrackOptions = { track, context -> trackForOptionsPayload = track to context },
                            favoriteIds = favoriteIds,
                            onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                            onSetFavorites = onSetFavorites,
                            onDeleteTracks = onRequestDeleteTracks,
                            onOpenAlbum = { albumKey ->
                                navController.navigate("album/${Uri.encode(albumKey)}")
                            },
                            isFrontScreen = !isNowPlayingOpen && currentRoute == ROUTE_ARTIST_DETAIL,
                            coverGradientEnabled = coverGradientEnabled,
                            coverGradientStrength = coverGradientStrength,
                            dynamicArtworkEnabled = dynamicArtworkEnabled,
                            isDarkAppearance = isDarkAppearance,
                            embeddedArtworkLoader = embeddedArtworkLoader,
                        )
                    }
                }
            }
            composable(VayuDestination.STATS.route) {
                if (TabId.STATS in visibleTabIds) {
                    BackHandler(enabled = currentRoute == VayuDestination.STATS.route) {
                        onSelectTab(VayuDestination.HOME)
                    }
                    CenteredMaxWidthContainer {
                        StatisticsScreen(
                            contentPadding = tabDockClearancePadding,
                            isTabVisible = currentRoute == VayuDestination.STATS.route,
                            onOpenPlaylist = { playlistId ->
                                navController.navigate("playlist/$playlistId")
                            },
                        )
                    }
                }
            }
            composable(
                route = ROUTE_FOLDERS,
                enterTransition = { detailSlideSpec.enter },
                exitTransition = { detailSlideSpec.exit },
                popEnterTransition = { detailSlideSpec.popEnter },
                popExitTransition = { detailSlideSpec.popExit },
            ) {
                CenteredMaxWidthContainer {
                    FoldersScreen(
                        contentPadding = detailDockClearancePadding,
                        onNavigateBack = { navController.popBackStack() },
                        onOpenFolder = { path ->
                            navController.navigate("folder?path=${Uri.encode(path)}")
                        },
                        onOpenLibrarySettings = { navController.navigate(ROUTE_SETTINGS_LIBRARY) },
                        onOpenTrackOptions = { track, context -> trackForOptionsPayload = track to context },
                    )
                }
            }
            composable(
                route = ROUTE_FOLDER_DETAIL,
                arguments = listOf(
                    navArgument("path") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
                enterTransition = { detailSlideSpec.enter },
                exitTransition = { detailSlideSpec.exit },
                popEnterTransition = { detailSlideSpec.popEnter },
                popExitTransition = { detailSlideSpec.popExit },
            ) { entry ->
                val folderPath = Uri.decode(entry.arguments?.getString("path").orEmpty())
                CenteredMaxWidthContainer {
                    FolderDetailScreen(
                        folderPath = folderPath,
                        contentPadding = detailDockClearancePadding,
                        favoriteIds = favoriteIds,
                        onNavigateBack = { navController.popBackStack() },
                        onOpenFolder = { path ->
                            navController.navigate("folder?path=${Uri.encode(path)}")
                        },
                        onOpenTrackOptions = { track, context -> trackForOptionsPayload = track to context },
                        onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                        onSetFavorites = onSetFavorites,
                        onDeleteTracks = onRequestDeleteTracks,
                    )
                }
            }
            composable(VayuDestination.PLAYLISTS.route) {
                if (TabId.PLAYLISTS in visibleTabIds) {
                    BackHandler(enabled = currentRoute == VayuDestination.PLAYLISTS.route) {
                        onSelectTab(VayuDestination.HOME)
                    }
                    val tabTransition = this@composable.transition
                val enablePlaylistsSharedElement = shouldEnableTabSharedElement(
                    tab = VayuDestination.PLAYLISTS,
                    selectedTabRoute = currentRoute,
                    isTabSettled = tabTransition.currentState == EnterExitState.Visible &&
                        tabTransition.targetState == EnterExitState.Visible,
                    isDetailTransitionForThisTab = !hasMultipleMainTabsComposed &&
                        hasFlyingDetailVisible &&
                        visibleMainTabRoutes.singleOrNull() == VayuDestination.PLAYLISTS.route,
                    hasMultipleMainTabsComposed = hasMultipleMainTabsComposed,
                )
                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@composable) {
                    if (adaptive.useTwoPaneMasterDetail) {
                        var selectedPlaylistKey by rememberSaveable { mutableStateOf<String?>(null) }
                        val activePlaylistId = selectedPlaylistKey
                            ?.takeIf { it.startsWith("user:") }
                            ?.removePrefix("user:")
                            ?.toLongOrNull()
                            ?.takeIf { id -> playlists.any { it.id == id } }
                        val activeSmartType = selectedPlaylistKey
                            ?.takeIf { it.startsWith("smart:") }
                            ?.removePrefix("smart:")
                            ?.let(SmartPlaylistType::fromRouteKey)
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(0.42f)
                                    .fillMaxHeight(),
                            ) {
                                PlaylistsScreen(
                                    contentPadding = tabDockClearancePadding,
                                    selectedPlaylistId = activePlaylistId,
                                    selectedSmartPlaylistType = activeSmartType,
                                    enableSharedElement = enablePlaylistsSharedElement,
                                    onOpenPlaylist = { id -> selectedPlaylistKey = "user:$id" },
                                    onOpenSmartPlaylist = { type -> selectedPlaylistKey = "smart:${type.routeKey}" },
                                )
                            }
                            VerticalDivider(color = colors.divider)
                            Box(
                                modifier = Modifier
                                    .weight(0.58f)
                                    .fillMaxHeight(),
                            ) {
                                if (activeSmartType != null) {
                                    PlaylistDetailScreen(
                                        playlistId = -1L,
                                        smartPlaylistType = activeSmartType,
                                        contentPadding = detailDockClearancePadding,
                                        favoriteIds = favoriteIds,
                                        showBackButton = false,
                                        isFrontScreen = !isNowPlayingOpen && currentRoute == VayuDestination.PLAYLISTS.route,
                                        onNavigateBack = { selectedPlaylistKey = null },
                                        onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                                        onSetFavorites = onSetFavorites,
                                        onDeleteTracks = onRequestDeleteTracks,
                                        onOpenTrackOptions = { track, contextList, onRemove ->
                                            trackForOptionsPayload = track to contextList
                                            trackOptionsRemoveCallback = onRemove
                                        },
                                    )
                                } else if (activePlaylistId != null) {
                                    PlaylistDetailScreen(
                                        playlistId = activePlaylistId,
                                        contentPadding = detailDockClearancePadding,
                                        favoriteIds = favoriteIds,
                                        showBackButton = false,
                                        isFrontScreen = !isNowPlayingOpen && currentRoute == VayuDestination.PLAYLISTS.route,
                                        onNavigateBack = { selectedPlaylistKey = null },
                                        onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                                        onSetFavorites = onSetFavorites,
                                        onDeleteTracks = onRequestDeleteTracks,
                                        onOpenTrackOptions = { track, contextList, onRemove ->
                                            trackForOptionsPayload = track to contextList
                                            trackOptionsRemoveCallback = onRemove
                                        },
                                    )
                                } else {
                                    TwoPaneEmptyPlaceholder(message = "Select a playlist to view or reorder tracks")
                                }
                            }
                        }
                    } else {
                        CenteredMaxWidthContainer(maxWidth = 1120.dp) {
                            PlaylistsScreen(
                                contentPadding = tabDockClearancePadding,
                                enableSharedElement = enablePlaylistsSharedElement,
                                onOpenPlaylist = { id ->
                                    navController.navigate("playlist/$id")
                                },
                                onOpenSmartPlaylist = { type ->
                                    navController.navigate("smart_playlist/${type.routeKey}")
                                },
                            )
                        }
                    }
                }
                }
            }
            composable(
                route = ROUTE_PLAYLIST_DETAIL,
                arguments = listOf(navArgument("playlistId") { type = NavType.LongType }),
                enterTransition = {
                    val flying = isPlaylistFlyingCoverRoute(
                        fromRoute = initialState.destination.route,
                        toRoute = targetState.destination.route,
                        useTwoPane = adaptive.useTwoPaneMasterDetail,
                    )
                    transitionTable.getValue(
                        selectTransitionKind(
                            destinationType = VayuDestinationType.DETAIL,
                            reducedMotion = motion.reducedMotion,
                            flyingCoverActive = flying,
                        ),
                    ).enter
                },
                exitTransition = { detailSlideSpec.exit },
                popEnterTransition = { detailSlideSpec.popEnter },
                popExitTransition = {
                    val flying = isPlaylistFlyingCoverRoute(
                        fromRoute = targetState.destination.route,
                        toRoute = initialState.destination.route,
                        useTwoPane = adaptive.useTwoPaneMasterDetail,
                    )
                    transitionTable.getValue(
                        selectTransitionKind(
                            destinationType = VayuDestinationType.DETAIL,
                            reducedMotion = motion.reducedMotion,
                            flyingCoverActive = flying,
                        ),
                    ).popExit
                },
            ) { entry ->
                val playlistId = entry.arguments?.getLong("playlistId") ?: 0L
                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@composable) {
                    CenteredMaxWidthContainer {
                        PlaylistDetailScreen(
                            playlistId = playlistId,
                            contentPadding = detailDockClearancePadding,
                            favoriteIds = favoriteIds,
                            isFrontScreen = !isNowPlayingOpen && currentRoute == ROUTE_PLAYLIST_DETAIL,
                            coverGradientEnabled = coverGradientEnabled,
                            coverGradientStrength = coverGradientStrength,
                            dynamicArtworkEnabled = dynamicArtworkEnabled,
                            isDarkAppearance = isDarkAppearance,
                            embeddedArtworkLoader = embeddedArtworkLoader,
                            onNavigateBack = { navController.popBackStack() },
                            onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                            onSetFavorites = onSetFavorites,
                            onDeleteTracks = onRequestDeleteTracks,
                            onOpenTrackOptions = { track, contextList, onRemove ->
                                trackForOptionsPayload = track to contextList
                                trackOptionsRemoveCallback = onRemove
                            },
                        )
                    }
                }
            }
            composable(
                route = ROUTE_SMART_PLAYLIST_DETAIL,
                arguments = listOf(navArgument("smartType") { type = NavType.StringType }),
                enterTransition = {
                    val flying = isPlaylistFlyingCoverRoute(
                        fromRoute = initialState.destination.route,
                        toRoute = targetState.destination.route,
                        useTwoPane = adaptive.useTwoPaneMasterDetail,
                    )
                    transitionTable.getValue(
                        selectTransitionKind(
                            destinationType = VayuDestinationType.DETAIL,
                            reducedMotion = motion.reducedMotion,
                            flyingCoverActive = flying,
                        ),
                    ).enter
                },
                exitTransition = { detailSlideSpec.exit },
                popEnterTransition = { detailSlideSpec.popEnter },
                popExitTransition = {
                    val flying = isPlaylistFlyingCoverRoute(
                        fromRoute = targetState.destination.route,
                        toRoute = initialState.destination.route,
                        useTwoPane = adaptive.useTwoPaneMasterDetail,
                    )
                    transitionTable.getValue(
                        selectTransitionKind(
                            destinationType = VayuDestinationType.DETAIL,
                            reducedMotion = motion.reducedMotion,
                            flyingCoverActive = flying,
                        ),
                    ).popExit
                },
            ) { entry ->
                val smartType = SmartPlaylistType.fromRouteKey(
                    entry.arguments?.getString("smartType"),
                )
                CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@composable) {
                    CenteredMaxWidthContainer {
                        PlaylistDetailScreen(
                            playlistId = -1L,
                            smartPlaylistType = smartType,
                            contentPadding = detailDockClearancePadding,
                            favoriteIds = favoriteIds,
                            isFrontScreen = !isNowPlayingOpen && currentRoute == ROUTE_SMART_PLAYLIST_DETAIL,
                            coverGradientEnabled = coverGradientEnabled,
                            coverGradientStrength = coverGradientStrength,
                            dynamicArtworkEnabled = dynamicArtworkEnabled,
                            isDarkAppearance = isDarkAppearance,
                            embeddedArtworkLoader = embeddedArtworkLoader,
                            onNavigateBack = { navController.popBackStack() },
                            onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                            onSetFavorites = onSetFavorites,
                            onDeleteTracks = onRequestDeleteTracks,
                            onOpenTrackOptions = { track, contextList, onRemove ->
                                trackForOptionsPayload = track to contextList
                                trackOptionsRemoveCallback = onRemove
                            },
                        )
                    }
                }
            }
        }
                    }

                    val dockHorizontalInsets = if (adaptive.useNavigationRail) {
                        WindowInsets.safeDrawing.only(WindowInsetsSides.End)
                    } else {
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .windowInsetsPadding(dockHorizontalInsets)
                            .navigationBarsPadding()
                            .padding(bottom = spacing.standard),
                        verticalArrangement = Arrangement.Bottom,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val isMiniPlayerVisible = playbackState.isLoaded && !isNowPlayingOpen
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isMiniPlayerVisible,
                            enter = if (motion.reducedMotion) {
                                EnterTransition.None
                            } else {
                                fadeIn(motion.shortFade()) + slideInVertically(motion.defaultSpring()) { it / 3 }
                            },
                            exit = if (motion.reducedMotion) {
                                ExitTransition.None
                            } else {
                                fadeOut(motion.shortFade()) + slideOutVertically(motion.shortFade()) { it / 3 }
                            },
                        ) {
                            CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@AnimatedVisibility) {
                                MiniPlayer(
                                    playbackState = playbackState,
                                    positionMsFlow = playbackController.positionMs,
                                    isProgressActive = isMiniPlayerVisible,
                                    sharedTransitionScope = this@SharedTransitionLayout,
                                    animatedVisibilityScope = this@AnimatedVisibility,
                                    onExpandNowPlaying = { isNowPlayingOpen = true },
                                    onTogglePlayPause = playbackController::togglePlayPause,
                                    onSkipNext = playbackController::skipNext,
                                    onSkipPrevious = playbackController::skipPrevious,
                                    modifier = (if (adaptive.isWideScreen) {
                                        Modifier.widthIn(max = 640.dp)
                                    } else {
                                        Modifier
                                    })
                                        .then(
                                            if (!motion.reducedMotion) {
                                                with(this@SharedTransitionLayout) {
                                                    Modifier.renderInSharedTransitionScopeOverlay(
                                                        renderInOverlay = {
                                                            isTransitionActive &&
                                                                nowPlayingTransitionState.isIdle &&
                                                                isMiniPlayerVisible
                                                        },
                                                        zIndexInOverlay = 1f,
                                                    )
                                                }
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .onSizeChanged { size ->
                                            if (size.height != measuredMiniPlayerHeightPx) {
                                                measuredMiniPlayerHeightPx = size.height
                                            }
                                        },
                                )
                            }
                        }

                        if (!adaptive.useNavigationRail) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = showBottomNavBar,
                                enter = if (motion.reducedMotion) {
                                    EnterTransition.None
                                } else {
                                    fadeIn(motion.shortFade()) +
                                        expandVertically(
                                            animationSpec = motion.defaultSpring(),
                                            expandFrom = Alignment.Bottom,
                                        )
                                },
                                exit = if (motion.reducedMotion) {
                                    ExitTransition.None
                                } else {
                                    fadeOut(motion.shortFade()) +
                                        shrinkVertically(
                                            animationSpec = motion.shortFade(),
                                            shrinkTowards = Alignment.Bottom,
                                        )
                                },
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (isMiniPlayerVisible) {
                                        Spacer(modifier = Modifier.height(spacing.compact))
                                    }
                                    VayuNavigationDock(
                                        currentDestination = currentDestination,
                                        onSelectDestination = onSelectTab,
                                        visibleDestinations = visibleDestinations,
                                        onBarHeightChanged = { heightPx ->
                                            if (heightPx != measuredNavBarHeightPx) {
                                                measuredNavBarHeightPx = heightPx
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

        val nowPlayingSpec = transitionTable.getValue(
            selectTransitionKind(
                destinationType = VayuDestinationType.NOW_PLAYING,
                reducedMotion = motion.reducedMotion,
                flyingCoverActive = isFlyingCoverEnabled(
                    reducedMotion = motion.reducedMotion,
                    hasSource = playbackState.isLoaded,
                ),
            ),
        )
        AnimatedVisibility(
            visibleState = nowPlayingTransitionState,
            enter = nowPlayingSpec.enter,
            exit = nowPlayingSpec.exit,
        ) {
            CompositionLocalProvider(LocalAnimatedVisibilityScope provides this@AnimatedVisibility) {
                NowPlayingScreen(
                    playbackState = playbackState,
                    positionMsFlow = playbackController.positionMs,
                    lyricsState = lyricsState,
                    sleepTimerState = sleepTimerState,
                    playbackSpeed = playbackSpeed,
                    playbackPitchSemitones = playbackPitchSemitones,
                    scopeConfig = scopeConfig,
                    favoriteIds = favoriteIds,
                    dynamicArtworkEnabled = dynamicArtworkEnabled,
                    nowPlayingBackground = nowPlayingBackground,
                    lyricsStyle = lyricsStyle,
                    keepScreenOnEnabled = keepScreenOnEnabled,
                    darkCoverPalette = nowPlayingDarkPalette,
                    coverColorSample = nowPlayingColorSample,
                    visualizerEnabled = visualizerEnabled,
                    isVisualizerLoopActive = isNowPlayingVisualizerActive,
                    onToggleVisualizer = { visualizerEnabled = it },
                    onSampleVisualizerFrame = playbackController::sampleVisualizerFrame,
                    onSampleVisualizerFeatures = { bands, wave, features, playing, dtMs, reduced ->
                        playbackController.sampleVisualizerFrame(bands, wave, features, playing, dtMs, reduced)
                    },
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@AnimatedVisibility,
                    queuePulseTick = queuePulseTick,
                    isFavorite = playbackState.currentTrack?.mediaStoreId in favoriteIds,
                    backEnabled = isNowPlayingOpen && !isFocusModeOpen && !isBedsideModeOpen,
                    onCollapse = { isNowPlayingOpen = false },
                    onTapQueueTrack = { index ->
                        playbackController.jumpToQueueIndex(index) { track ->
                            LibraryScopeFilter.isTrackVisible(
                                relativePath = track.relativePath,
                                displayName = track.displayName,
                                config = scopeConfig,
                            )
                        }
                    },
                    onUnavailableQueueTap = {
                        playbackController.showMessage("Track unavailable · folder hidden")
                    },
                    onRemoveQueueTrack = playbackController::removeFromQueue,
                    onRemoveQueueIndices = playbackController::removeQueueIndices,
                    onPlayTracks = { tracks -> playbackController.playTracks(tracks, 0) },
                    onPlayNextTracks = playbackController::playNextTracks,
                    onAddTracksToQueue = playbackController::addTracksToQueue,
                    onAddTracksToPlaylist = { tracks ->
                        saveQueueDefaultName = ""
                        tracksForPlaylist = tracks
                    },
                    onSaveQueueAsPlaylist = {
                        val queueTracks = playbackState.queue.map { it.track }
                        if (queueTracks.isNotEmpty()) {
                            saveQueueDefaultName = defaultQueuePlaylistName()
                            tracksForPlaylist = queueTracks
                        }
                    },
                    onSetFavorites = onSetFavorites,
                    onMoveQueueTrack = playbackController::moveQueueItem,
                    onReshuffleQueue = playbackController::reshuffleQueue,
                    onClearQueue = {
                        playbackController.clearQueue()
                        isFocusModeOpen = false
                        isBedsideModeOpen = false
                        isNowPlayingOpen = false
                    },
                onOpenSleepTimer = { showSleepTimerSheet = true },
                onOpenEqualizer = { showEqualizerSheet = true },
                onOpenPlaybackSettings = { showPlaybackSettingsSheet = true },
                onOpenFocusMode = {
                    isBedsideModeOpen = false
                    isFocusModeOpen = true
                },
                onOpenBedsideMode = {
                    isFocusModeOpen = false
                    isBedsideModeOpen = true
                },
                onTogglePlayPause = playbackController::togglePlayPause,
                onSkipNext = playbackController::skipNext,
                onSkipPrevious = playbackController::skipPrevious,
                onSeekTo = playbackController::seekTo,
                onToggleShuffle = playbackController::toggleShuffle,
                onCycleRepeat = playbackController::cycleRepeatMode,
                onPlaybackSpeedChange = playbackController::setPlaybackSpeed,
                onPlaybackPitchChange = playbackController::setPlaybackPitchSemitones,
                onResetSpeedPitch = playbackController::resetPlaybackSpeedAndPitch,
                onToggleFavorite = onToggleFavorite,
                onAddToQueue = { track ->
                    playbackController.addToQueue(track)
                    queuePulseTick++
                },
                onAddToPlaylist = { track -> tracksForPlaylist = listOf(track) },
                onGoToAlbum = navigateToAlbum,
                onGoToArtist = { track -> navigateToArtist(track.artist) },
                onShowTrackInfo = { track -> trackForInfo = track },
                onShowAudioInfo = { track -> trackForAudioInfo = track },
                onOpenSongPostcard = { track ->
                    postcardViewModel.openSongPostcard(
                        trackId = track.mediaStoreId,
                        title = track.title,
                        artist = track.artist,
                    )
                },
                    sourcePlaylistId = sourcePlaylistId,
                    sourcePlaylistName = sourcePlaylistName,
                    onOpenSourcePlaylist = { targetPlaylistId ->
                        val activeDetailId = navBackStackEntry?.arguments?.getLong("playlistId")
                        val alreadyOnPlaylistDetail =
                            currentRoute == ROUTE_PLAYLIST_DETAIL && activeDetailId == targetPlaylistId
                        isNowPlayingOpen = false
                        if (!alreadyOnPlaylistDetail) {
                            navController.navigate("playlist/$targetPlaylistId") {
                                launchSingleTop = true
                            }
                        }
                    },
                onDeleteTrack = { track -> onRequestDeleteTracks(listOf(track)) },
                onDeleteTracks = onRequestDeleteTracks,
                onRetryLyrics = lyricsCoordinator::retryCurrentTrack,
                onChooseLyricsResult = {
                    lyricsCoordinator.loadCandidatesForCurrentTrack()
                    showLyricsCandidates = true
                },
                onImportLrcFile = {
                    lrcFilePickerLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
                },
                onPasteLyrics = { showPasteLyrics = true },
                onStepTimingOffset = lyricsCoordinator::stepTimingOffset,
                onResetTimingOffset = lyricsCoordinator::resetTimingOffset,
                onLyricsVisibilityChanged = { isNowPlayingLyricsVisible = it },
                )
            }
        }

        AnimatedVisibility(
            visible = isNowPlayingOpen && isFocusModeOpen && !isBedsideModeOpen && playbackState.isLoaded,
            enter = overlayModeSpec.enter,
            exit = overlayModeSpec.exit,
        ) {
            FocusModeScreen(
                playbackState = playbackState,
                positionMsFlow = playbackController.positionMs,
                lyricsState = lyricsState,
                dynamicArtworkEnabled = dynamicArtworkEnabled,
                nowPlayingBackground = nowPlayingBackground,
                lyricsStyle = lyricsStyle,
                darkCoverPalette = nowPlayingDarkPalette,
                coverColorSample = nowPlayingColorSample,
                keepScreenOnEnabled = keepScreenOnEnabled,
                onExit = { isFocusModeOpen = false },
                onTogglePlayPause = playbackController::togglePlayPause,
                onSkipNext = playbackController::skipNext,
                onSkipPrevious = playbackController::skipPrevious,
                onSeekTo = playbackController::seekTo,
                onRetryLyrics = lyricsCoordinator::retryCurrentTrack,
                onChooseLyricsResult = {
                    lyricsCoordinator.loadCandidatesForCurrentTrack()
                    showLyricsCandidates = true
                },
                onImportLrcFile = {
                    lrcFilePickerLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
                },
                onPasteLyrics = { showPasteLyrics = true },
                onLyricsVisibilityChanged = { isFocusLyricsVisible = it },
                onVisualizerVisibilityChanged = { isFocusVisualizerVisible = it },
                onSampleVisualizerFrame = playbackController::sampleVisualizerFrame,
                onSampleVisualizerFeatures = { bands, wave, features, playing, dtMs, reduced ->
                    playbackController.sampleVisualizerFrame(bands, wave, features, playing, dtMs, reduced)
                },
            )
        }

        AnimatedVisibility(
            visible = isNowPlayingOpen && isBedsideModeOpen && playbackState.isLoaded,
            enter = overlayModeSpec.enter,
            exit = overlayModeSpec.exit,
        ) {
            BedsideScreen(
                playbackState = playbackState,
                sleepTimerState = sleepTimerState,
                bedsideTimerMinutes = bedsideTimerMinutes,
                bedsideBrightness = bedsideBrightness,
                bedsideClockFormat = bedsideClockFormat,
                keepScreenOnEnabled = keepScreenOnEnabled,
                positionMsFlow = playbackController.positionMs,
                onExit = { isBedsideModeOpen = false },
                onCancelSleepTimerOnExit = {
                    playbackController.cancelSleepTimer()
                    playbackController.showMessage("Sleep timer off")
                },
                onTogglePlayPause = playbackController::togglePlayPause,
                onSkipNext = playbackController::skipNext,
                onSkipPrevious = playbackController::skipPrevious,
                onOpenSleepTimer = { showSleepTimerSheet = true },
                onStartTimedSleepTimer = playbackController::startTimedSleepTimer,
                onStartEndOfTrackSleepTimer = playbackController::startEndOfTrackSleepTimer,
            )
        }

        RecapOverlayHost(
            activeRecap = recapState.activeRecap,
            bannerPeriod = recapState.bannerPeriod,
            isBlockedByImmersiveMode = isBlockedByImmersiveMode,
            onTapBanner = recapViewModel::openBannerRecap,
            onDismissBanner = recapViewModel::dismissBanner,
            onCloseRecap = recapViewModel::closeRecap,
        )

        if (showIntroReplay) {
            IntroScreen(
                onFinish = { showIntroReplay = false },
            )
        }

        AnimatedVisibility(
            visible = playbackState.quietMessage != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    bottom = if (!isNowPlayingOpen) {
                        dockOverlayHeight + spacing.compact
                    } else {
                        spacing.component
                    },
                ),
        ) {
            val msg = playbackState.quietMessage.orEmpty()
            val actionLabel = playbackState.quietMessageActionLabel
            Surface(
                shape = shapes.pill,
                color = colors.primaryText,
                contentColor = colors.background,
                shadowElevation = if (LocalSurfaceStyle.current == SurfaceStyle.FLAT) 0.dp else 4.dp,
                modifier = Modifier.padding(
                    horizontal = spacing.screenHorizontal,
                    vertical = spacing.compact,
                ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(
                        horizontal = spacing.component,
                        vertical = spacing.compact,
                    ),
                ) {
                    Text(
                        text = msg,
                        style = typography.supportingLabel,
                    )
                    if (actionLabel != null) {
                        Spacer(modifier = Modifier.width(spacing.standard))
                        Text(
                            text = actionLabel,
                            style = typography.supportingLabel.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent,
                            modifier = Modifier
                                .clickable(role = Role.Button) {
                                    playbackController.invokeMessageAction()
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
            }
        }
    }

    CompositionLocalProvider(LocalDarkSurfaceContext provides activeDarkSurfaceContext) {
    trackForOptionsPayload?.let { (track, contextList) ->
        TrackOptionsSheet(
            track = track,
            isFavorite = track.mediaStoreId in favoriteIds,
            onDismiss = {
                trackForOptionsPayload = null
                trackOptionsRemoveCallback = null
            },
            onPlay = {
                val listToPlay = if (contextList.isNotEmpty()) contextList else listOf(track)
                val startIndex = listToPlay.indexOfFirst { it.mediaStoreId == track.mediaStoreId }.coerceAtLeast(0)
                playbackController.playTracks(listToPlay, startIndex)
            },
            onPlayNext = {
                playbackController.playNext(track)
                queuePulseTick++
            },
            onAddToQueue = {
                playbackController.addToQueue(track)
                queuePulseTick++
            },
            onAddToPlaylist = { tracksForPlaylist = listOf(track) },
            onToggleFavorite = { onToggleFavorite(track) },
            onGoToAlbum = { navigateToAlbum(track) },
            onGoToArtist = { navigateToArtist(track.artist) },
            onViewInfo = { trackForInfo = track },
            onRemoveFromPlaylist = trackOptionsRemoveCallback,
            onDeleteFromDevice = { onRequestDeleteTracks(listOf(track)) },
        )
    }

    tracksForPlaylist?.let { tracks ->
        AddToPlaylistSheet(
            playlists = playlists,
            onDismiss = {
                tracksForPlaylist = null
                saveQueueDefaultName = ""
            },
            onSelectPlaylist = { playlist -> onAddTracksToPlaylist(playlist.id, tracks) },
            onCreatePlaylistAndAdd = { name, desc -> onCreatePlaylistWithTracks(name, desc, tracks) },
            title = if (saveQueueDefaultName.isNotEmpty()) "Save queue as playlist" else "Add to playlist",
            defaultNewPlaylistName = saveQueueDefaultName,
        )
    }

    trackForInfo?.let { track ->
        val libraryDetails by remember(track.mediaStoreId) {
            onObserveTrackLibraryDetails(track.mediaStoreId)
        }.collectAsStateWithLifecycle(
            initialValue = com.example.vayu.data.repository.TrackLibraryDetails(
                track = track,
                isFavorite = track.mediaStoreId in favoriteIds,
            ),
        )
        BasicTrackInfoSheet(
            track = track,
            libraryDetails = libraryDetails,
            onCopiedPath = { playbackController.showMessage("Copied") },
            onDismiss = { trackForInfo = null },
        )
    }

    trackForAudioInfo?.let { track ->
        val initialInfo = if (playbackState.currentTrack?.mediaStoreId == track.mediaStoreId) {
            playbackState.currentTrackAudioInfo
        } else {
            null
        }
        AudioInfoSheet(
            track = track,
            initialInfo = initialInfo,
            onLoadTechnicalInfo = playbackController::loadDetailedAudioInfo,
            onDismiss = { trackForAudioInfo = null },
        )
    }

    NowPlayingPostcardSheetHost(viewModel = postcardViewModel)

    if (showLyricsCandidates) {
        val currentTitle = playbackState.currentTrack?.title.orEmpty()
        LyricsCandidatesSheet(
            trackTitle = currentTitle,
            isLoading = lyricsState.isLoadingCandidates,
            candidates = lyricsState.candidates,
            errorMessage = lyricsState.candidatesError,
            onSelectCandidate = { candidate ->
                lyricsCoordinator.selectCandidate(candidate)
                playbackController.showMessage("Lyrics updated")
            },
            onRetrySearch = lyricsCoordinator::loadCandidatesForCurrentTrack,
            onDismiss = {
                showLyricsCandidates = false
                lyricsCoordinator.clearCandidates()
            },
        )
    }

    if (showPasteLyrics) {
        val currentTitle = playbackState.currentTrack?.title.orEmpty()
        val existingText = remember(lyricsState.trackId, lyricsState.syncedLines, lyricsState.plainLines) {
            if (lyricsState.isSynced && lyricsState.syncedLines.isNotEmpty()) {
                lyricsState.syncedLines.joinToString("\n") { line ->
                    val totalSec = line.timeMs / 1000L
                    val min = totalSec / 60L
                    val sec = totalSec % 60L
                    val centi = (line.timeMs % 1000L) / 10L
                    String.format(java.util.Locale.US, "[%02d:%02d.%02d]%s", min, sec, centi, line.text)
                }
            } else {
                lyricsState.plainLines.joinToString("\n")
            }
        }
        PasteLyricsDialog(
            trackTitle = currentTitle,
            initialText = existingText,
            onSave = { raw ->
                lyricsCoordinator.savePastedLyrics(raw)
                playbackController.showMessage("Saved lyrics")
            },
            onDismiss = { showPasteLyrics = false },
        )
    }

    if (showSleepTimerSheet) {
        SleepTimerSheet(
            timerState = sleepTimerState,
            defaultMinutes = sleepTimerDefaultMinutes,
            defaultEndOfTrack = sleepTimerDefaultEndOfTrack,
            fadeEnabled = sleepTimerFadeEnabled,
            fadeDurationSec = sleepTimerFadeDurationSec,
            onStartTimed = { minutes -> playbackController.startTimedSleepTimer(minutes) },
            onStartEndOfTrack = { playbackController.startEndOfTrackSleepTimer() },
            onExtend = { minutes -> playbackController.extendSleepTimer(minutes) },
            onCancel = { playbackController.cancelSleepTimer() },
            onToggleFade = playbackController::setSleepTimerFadeEnabled,
            onChangeFadeDurationSec = playbackController::setSleepTimerFadeDurationSec,
            onDismiss = { showSleepTimerSheet = false },
        )
    }

    if (showEqualizerSheet) {
        EqualizerSheet(
            settings = equalizerSettings,
            capabilities = equalizerCapabilities,
            onSheetVisibilityChanged = playbackController::setEqualizerSheetOpen,
            onToggleEnabled = playbackController::setEqualizerEnabled,
            onBandLevelChanged = playbackController::setEqualizerBandLevel,
            onSelectFlat = playbackController::selectFlatEqualizerPreset,
            onSelectBuiltInPreset = playbackController::selectBuiltInEqualizerPreset,
            onSelectSavedPreset = playbackController::selectSavedCustomEqualizerPreset,
            onSaveCustomPreset = playbackController::saveCustomEqualizerPreset,
            onDeleteCustomPreset = playbackController::deleteCustomEqualizerPreset,
            onReset = playbackController::resetEqualizer,
            onBassBoostChanged = playbackController::setBassBoostStrength,
            onVirtualizerChanged = playbackController::setVirtualizerStrength,
            onDismiss = { showEqualizerSheet = false },
        )
    }

    if (showPlaybackSettingsSheet) {
        PlaybackSettingsSheet(
            resumePlaybackEnabled = resumePlaybackEnabled,
            onSetResumePlaybackEnabled = playbackController::setResumePlaybackEnabled,
            onDismiss = { showPlaybackSettingsSheet = false },
        )
    }

    pendingResumePrompt?.let { prompt ->
        val pickedTrack = prompt.tracks[prompt.startIndex]
        val formattedTime = SavedPositionPolicy.formatResumePosition(prompt.savedPositionMs)
        com.example.vayu.ui.components.VayuDialog(
            title = "Resume where you left off?",
            body = pickedTrack.title,
            confirmLabel = "Resume at $formattedTime",
            onConfirm = { playbackController.confirmResumePrompt(resume = true) },
            dismissLabel = "Start over",
            onDismissAction = { playbackController.confirmResumePrompt(resume = false) },
            onDismissRequest = { playbackController.dismissResumePrompt() },
        )
    }
    }
}

@Composable
private fun TwoPaneEmptyPlaceholder(
    message: String,
    modifier: Modifier = Modifier,
) {
    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(spacing.largeSection),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = typography.body,
            color = colors.secondaryText,
        )
    }
}

private fun popBackOnce(
    navController: NavHostController,
    entry: NavBackStackEntry,
) {
    if (entry.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) &&
        navController.currentBackStackEntry?.id == entry.id
    ) {
        navController.popBackStack()
    }
}

internal fun isMainTabRoute(route: String?): Boolean =
    route == VayuDestination.HOME.route ||
        route == VayuDestination.TRACKS.route ||
        route == VayuDestination.ALBUMS.route ||
        route == VayuDestination.ARTISTS.route ||
        route == VayuDestination.STATS.route ||
        route == VayuDestination.PLAYLISTS.route

internal fun isRootGradientDetailRoute(route: String?): Boolean =
    route == ROUTE_FAVORITES ||
        route == ROUTE_HISTORY ||
        route == ROUTE_FOLDERS ||
        route == ROUTE_FOLDER_DETAIL ||
        route?.startsWith("folder?") == true

/**
 * Current animated bottom overlay clearance (dock height + mini player height when shown + gaps +
 * navigation bar inset) provided by [VayuAppScaffold].
 */
val LocalVayuBottomClearance = compositionLocalOf<Dp> { 0.dp }

internal const val DOCK_CLEARANCE_ANIMATION_MS = 300

internal fun computeDockOverlayClearance(
    showBottomNavBar: Boolean,
    reserveMiniPlayerSpace: Boolean,
    measuredNavBarHeight: Dp,
    measuredMiniPlayerHeight: Dp,
    bottomInsetMargin: Dp = 12.dp,
    miniToNavGap: Dp = 8.dp,
    emptyClearance: Dp = 16.dp,
    navigationBarInset: Dp = 0.dp,
): Dp = navigationBarInset + when {
    showBottomNavBar && reserveMiniPlayerSpace ->
        bottomInsetMargin + measuredNavBarHeight + miniToNavGap + measuredMiniPlayerHeight
    showBottomNavBar ->
        bottomInsetMargin + measuredNavBarHeight
    reserveMiniPlayerSpace ->
        bottomInsetMargin + measuredMiniPlayerHeight
    else -> emptyClearance
}

private fun selectFlyingDetailTransition(
    transitionTable: Map<VayuTransitionKind, VayuTransitionSpec>,
    reducedMotion: Boolean,
    flyingCoverActive: Boolean,
): VayuTransitionSpec = transitionTable.getValue(
    selectTransitionKind(
        destinationType = VayuDestinationType.DETAIL,
        reducedMotion = reducedMotion,
        flyingCoverActive = flyingCoverActive,
    ),
)

@Composable
private fun NowPlayingPostcardSheetHost(
    viewModel: StatisticsViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val activePostcard = state.activePostcard ?: return
    SongPostcardSheet(
        state = activePostcard,
        onDismiss = viewModel::dismissSongPostcard,
        onSharingChanged = viewModel::setPostcardSharing,
    )
}

private fun isAlbumFlyingCoverRoute(
    fromRoute: String?,
    toRoute: String?,
    useTwoPane: Boolean,
): Boolean = !useTwoPane &&
    (fromRoute == VayuDestination.HOME.route || fromRoute == VayuDestination.ALBUMS.route) &&
    toRoute == ROUTE_ALBUM_DETAIL

private fun isArtistFlyingCoverRoute(
    fromRoute: String?,
    toRoute: String?,
    useTwoPane: Boolean,
): Boolean = !useTwoPane &&
    fromRoute == VayuDestination.ARTISTS.route &&
    toRoute == ROUTE_ARTIST_DETAIL

private fun isPlaylistFlyingCoverRoute(
    fromRoute: String?,
    toRoute: String?,
    useTwoPane: Boolean,
): Boolean = !useTwoPane &&
    fromRoute == VayuDestination.PLAYLISTS.route &&
    (toRoute == ROUTE_PLAYLIST_DETAIL || toRoute == ROUTE_SMART_PLAYLIST_DETAIL)

private val NAV_BAR_FALLBACK_HEIGHT_DP = 58.dp
private val MINI_PLAYER_FALLBACK_HEIGHT_DP = 64.dp
