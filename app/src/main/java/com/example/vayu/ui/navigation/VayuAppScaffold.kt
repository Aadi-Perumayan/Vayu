@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)

package com.example.vayu.ui.navigation

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.vayu.core.designsystem.VayuThemeTokens
import com.example.vayu.core.model.LibraryScopeConfig
import com.example.vayu.core.model.LibraryScopeFilter
import com.example.vayu.core.model.Playlist
import com.example.vayu.core.model.Track
import com.example.vayu.core.model.albumGroupingKey
import com.example.vayu.lyrics.session.LyricsSessionCoordinator
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.playback.PlaybackController
import com.example.vayu.playback.PlaybackUiState
import com.example.vayu.ui.components.LyricsCandidatesSheet
import com.example.vayu.ui.components.PasteLyricsSheet
import com.example.vayu.ui.theme.rememberDynamicNowPlayingVisuals
import com.example.vayu.ui.components.AddToPlaylistSheet
import com.example.vayu.ui.components.AudioInfoSheet
import com.example.vayu.ui.components.BasicTrackInfoSheet
import com.example.vayu.ui.components.EqualizerSheet
import com.example.vayu.ui.components.MiniPlayer
import com.example.vayu.ui.components.PlaybackSettingsSheet
import com.example.vayu.ui.components.SleepTimerSheet
import com.example.vayu.ui.components.TrackOptionsSheet
import com.example.vayu.ui.components.VayuNavigationDock
import com.example.vayu.ui.player.NowPlayingScreen
import com.example.vayu.ui.player.QueueScreen
import com.example.vayu.ui.screens.AlbumDetailScreen
import com.example.vayu.ui.screens.AlbumsScreen
import com.example.vayu.ui.screens.ArtistDetailScreen
import com.example.vayu.ui.screens.FavoritesScreen
import com.example.vayu.ui.screens.FolderDetailScreen
import com.example.vayu.ui.screens.FoldersScreen
import com.example.vayu.ui.screens.HistoryScreen
import com.example.vayu.ui.screens.HomeScreen
import com.example.vayu.ui.screens.PlaylistDetailScreen
import com.example.vayu.ui.screens.PlaylistsScreen
import com.example.vayu.ui.screens.SettingsScreen
import com.example.vayu.ui.screens.TracksScreen

private const val ROUTE_SETTINGS = "settings?focusLibrary={focusLibrary}"
private const val ROUTE_SETTINGS_DEFAULT = "settings?focusLibrary=false"
private const val ROUTE_SETTINGS_LIBRARY = "settings?focusLibrary=true"
private const val ROUTE_FAVORITES = "favorites"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_ALBUM_DETAIL = "album/{albumKey}"
private const val ROUTE_ARTIST_DETAIL = "artist/{artistName}"
private const val ROUTE_FOLDER_DETAIL = "folder?path={path}"
private const val ROUTE_PLAYLIST_DETAIL = "playlist/{playlistId}"

@Composable
fun VayuAppScaffold(
    playbackState: PlaybackUiState,
    playbackController: PlaybackController,
    embeddedArtworkLoader: EmbeddedArtworkLoader,
    lyricsCoordinator: LyricsSessionCoordinator,
    dynamicArtworkEnabled: Boolean,
    playlists: List<Playlist>,
    scopeConfig: LibraryScopeConfig,
    favoriteIds: Set<Long>,
    onToggleFavorite: (Track) -> Unit,
    onSetFavorites: (List<Track>, Boolean) -> Unit,
    onAddTracksToPlaylist: (playlistId: Long, List<Track>) -> Unit,
    onCreatePlaylistWithTracks: (name: String, description: String?, List<Track>) -> Unit,
    onRequestDeleteTracks: (List<Track>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val currentDestination = when {
        currentRoute == VayuDestination.HOME.route ||
            currentRoute == ROUTE_FAVORITES ||
            currentRoute == ROUTE_HISTORY ||
            currentRoute?.startsWith("settings") == true -> VayuDestination.HOME
        currentRoute == VayuDestination.TRACKS.route -> VayuDestination.TRACKS
        currentRoute == VayuDestination.ALBUMS.route ||
            currentRoute?.startsWith("album/") == true ||
            currentRoute?.startsWith("artist/") == true -> VayuDestination.ALBUMS
        currentRoute == VayuDestination.FOLDERS.route ||
            currentRoute?.startsWith("folder?") == true -> VayuDestination.FOLDERS
        currentRoute == VayuDestination.PLAYLISTS.route ||
            currentRoute?.startsWith("playlist/") == true -> VayuDestination.PLAYLISTS
        else -> VayuDestination.HOME
    }

    val showDock = currentRoute?.startsWith("settings") != true
    var isNowPlayingOpen by rememberSaveable { mutableStateOf(false) }
    var isQueueOpen by rememberSaveable { mutableStateOf(false) }
    var queuePulseTick by remember { mutableIntStateOf(0) }

    var trackForOptionsPayload by remember { mutableStateOf<Pair<Track, List<Track>>?>(null) }
    var tracksForPlaylist by remember { mutableStateOf<List<Track>?>(null) }
    var trackForInfo by remember { mutableStateOf<Track?>(null) }
    var trackForAudioInfo by remember { mutableStateOf<Track?>(null) }
    var showLyricsCandidates by remember { mutableStateOf(false) }
    var showPasteLyrics by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showPlaybackSettingsSheet by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val lyricsState by lyricsCoordinator.uiState.collectAsStateWithLifecycle()
    val sleepTimerState by playbackController.sleepTimerState.collectAsStateWithLifecycle()
    val sleepTimerDefaultMinutes by playbackController.sleepTimerDefaultMinutes.collectAsStateWithLifecycle()
    val sleepTimerDefaultEndOfTrack by playbackController.sleepTimerDefaultEndOfTrack.collectAsStateWithLifecycle()
    val sleepTimerFadeEnabled by playbackController.sleepTimerFadeEnabled.collectAsStateWithLifecycle()
    val sleepTimerFadeDurationSec by playbackController.sleepTimerFadeDurationSec.collectAsStateWithLifecycle()
    val equalizerSettings by playbackController.equalizerSettings.collectAsStateWithLifecycle()
    val equalizerCapabilities by playbackController.equalizerCapabilities.collectAsStateWithLifecycle()
    val replayGainEnabled by playbackController.replayGainEnabled.collectAsStateWithLifecycle()
    val replayGainMode by playbackController.replayGainMode.collectAsStateWithLifecycle()
    val resumePlaybackEnabled by playbackController.resumePlaybackEnabled.collectAsStateWithLifecycle()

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
        isQueueOpen = false
        navController.navigate("album/${Uri.encode(track.albumGroupingKey())}")
    }

    val navigateToArtist: (String) -> Unit = { artistName ->
        isNowPlayingOpen = false
        isQueueOpen = false
        navController.navigate("artist/${Uri.encode(artistName)}")
    }

    val colors = VayuThemeTokens.colors
    val typography = VayuThemeTokens.typography
    val spacing = VayuThemeTokens.spacing
    val shapes = VayuThemeTokens.shapes
    val motion = VayuThemeTokens.motion

    val dynamicVisuals = rememberDynamicNowPlayingVisuals(
        track = playbackState.currentTrack,
        embeddedArtworkLoader = embeddedArtworkLoader,
        enabled = dynamicArtworkEnabled,
    )

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomOverlayHeight = when {
        showDock && playbackState.isLoaded -> 172.dp
        showDock -> 96.dp
        playbackState.isLoaded -> 88.dp
        else -> 16.dp
    }
    val dockClearancePadding = PaddingValues(bottom = navBarBottom + bottomOverlayHeight)

    val detailEnterSpec = slideInHorizontally(
        initialOffsetX = { (it * 0.12f).toInt() },
        animationSpec = motion.shortTween(180),
    ) + fadeIn(animationSpec = motion.shortTween(180))
    val detailExitSpec = fadeOut(animationSpec = motion.shortTween(150))
    val detailPopEnterSpec = fadeIn(animationSpec = motion.shortTween(180))
    val detailPopExitSpec = slideOutHorizontally(
        targetOffsetX = { (it * 0.12f).toInt() },
        animationSpec = motion.shortTween(150),
    ) + fadeOut(animationSpec = motion.shortTween(150))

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

    SharedTransitionLayout(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = VayuDestination.HOME.route,
                enterTransition = { tabEnterSpec },
                exitTransition = { tabExitSpec },
                popEnterTransition = { tabEnterSpec },
                popExitTransition = { tabExitSpec },
                modifier = Modifier.fillMaxSize(),
            ) {
            composable(VayuDestination.HOME.route) {
                HomeScreen(
                    contentPadding = dockClearancePadding,
                    onOpenSettings = { navController.navigate(ROUTE_SETTINGS_DEFAULT) },
                    onOpenLibrarySettings = { navController.navigate(ROUTE_SETTINGS_LIBRARY) },
                    onOpenFavorites = { navController.navigate(ROUTE_FAVORITES) },
                    onOpenHistory = { navController.navigate(ROUTE_HISTORY) },
                    onOpenTrackOptions = { track, context -> trackForOptionsPayload = track to context },
                )
            }
            composable(
                route = ROUTE_FAVORITES,
                enterTransition = { detailEnterSpec },
                exitTransition = { detailExitSpec },
                popEnterTransition = { detailPopEnterSpec },
                popExitTransition = { detailPopExitSpec },
            ) {
                FavoritesScreen(
                    contentPadding = dockClearancePadding,
                    favoriteIds = favoriteIds,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenTrackOptions = { track, context -> trackForOptionsPayload = track to context },
                    onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                    onSetFavorites = onSetFavorites,
                    onDeleteTracks = onRequestDeleteTracks,
                )
            }
            composable(
                route = ROUTE_HISTORY,
                enterTransition = { detailEnterSpec },
                exitTransition = { detailExitSpec },
                popEnterTransition = { detailPopEnterSpec },
                popExitTransition = { detailPopExitSpec },
            ) {
                HistoryScreen(
                    contentPadding = dockClearancePadding,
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
            composable(
                route = ROUTE_SETTINGS,
                arguments = listOf(
                    navArgument("focusLibrary") {
                        type = NavType.BoolType
                        defaultValue = false
                    },
                ),
                enterTransition = { detailEnterSpec },
                exitTransition = { detailExitSpec },
                popEnterTransition = { detailPopEnterSpec },
                popExitTransition = { detailPopExitSpec },
            ) { entry ->
                val focusLibrary = entry.arguments?.getBoolean("focusLibrary") == true
                SettingsScreen(
                    contentPadding = dockClearancePadding,
                    onNavigateBack = { navController.popBackStack() },
                    focusLibrary = focusLibrary,
                    onOpenEqualizer = { showEqualizerSheet = true },
                    onOpenSleepTimer = { showSleepTimerSheet = true },
                    onOpenPlaybackSettings = { showPlaybackSettingsSheet = true },
                )
            }
            composable(VayuDestination.TRACKS.route) {
                TracksScreen(
                    contentPadding = dockClearancePadding,
                    favoriteIds = favoriteIds,
                    onOpenTrackOptions = { track, context -> trackForOptionsPayload = track to context },
                    onOpenLibrarySettings = { navController.navigate(ROUTE_SETTINGS_LIBRARY) },
                    onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                    onSetFavorites = onSetFavorites,
                    onDeleteTracks = onRequestDeleteTracks,
                )
            }
            composable(VayuDestination.ALBUMS.route) {
                AlbumsScreen(
                    contentPadding = dockClearancePadding,
                    onOpenAlbum = { albumKey ->
                        navController.navigate("album/${Uri.encode(albumKey)}")
                    },
                    onOpenLibrarySettings = { navController.navigate(ROUTE_SETTINGS_LIBRARY) },
                )
            }
            composable(
                route = ROUTE_ALBUM_DETAIL,
                arguments = listOf(navArgument("albumKey") { type = NavType.StringType }),
                enterTransition = { detailEnterSpec },
                exitTransition = { detailExitSpec },
                popEnterTransition = { detailPopEnterSpec },
                popExitTransition = { detailPopExitSpec },
            ) { entry ->
                val albumKey = Uri.decode(entry.arguments?.getString("albumKey").orEmpty())
                AlbumDetailScreen(
                    albumKey = albumKey,
                    contentPadding = dockClearancePadding,
                    favoriteIds = favoriteIds,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenArtist = navigateToArtist,
                    onOpenTrackOptions = { track, context -> trackForOptionsPayload = track to context },
                    onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                    onSetFavorites = onSetFavorites,
                    onDeleteTracks = onRequestDeleteTracks,
                )
            }
            composable(
                route = ROUTE_ARTIST_DETAIL,
                arguments = listOf(navArgument("artistName") { type = NavType.StringType }),
                enterTransition = { detailEnterSpec },
                exitTransition = { detailExitSpec },
                popEnterTransition = { detailPopEnterSpec },
                popExitTransition = { detailPopExitSpec },
            ) { entry ->
                val artistName = Uri.decode(entry.arguments?.getString("artistName").orEmpty())
                ArtistDetailScreen(
                    artistName = artistName,
                    contentPadding = dockClearancePadding,
                    onNavigateBack = { navController.popBackStack() },
                    onOpenTrackOptions = { track, context -> trackForOptionsPayload = track to context },
                )
            }
            composable(VayuDestination.FOLDERS.route) {
                FoldersScreen(
                    contentPadding = dockClearancePadding,
                    onOpenFolder = { path ->
                        navController.navigate("folder?path=${Uri.encode(path)}")
                    },
                    onOpenLibrarySettings = { navController.navigate(ROUTE_SETTINGS_LIBRARY) },
                    onOpenTrackOptions = { track, context -> trackForOptionsPayload = track to context },
                )
            }
            composable(
                route = ROUTE_FOLDER_DETAIL,
                arguments = listOf(
                    navArgument("path") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
                enterTransition = { detailEnterSpec },
                exitTransition = { detailExitSpec },
                popEnterTransition = { detailPopEnterSpec },
                popExitTransition = { detailPopExitSpec },
            ) { entry ->
                val folderPath = Uri.decode(entry.arguments?.getString("path").orEmpty())
                FolderDetailScreen(
                    folderPath = folderPath,
                    contentPadding = dockClearancePadding,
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
            composable(VayuDestination.PLAYLISTS.route) {
                PlaylistsScreen(
                    contentPadding = dockClearancePadding,
                    onOpenPlaylist = { id ->
                        navController.navigate("playlist/$id")
                    },
                )
            }
            composable(
                route = ROUTE_PLAYLIST_DETAIL,
                arguments = listOf(navArgument("playlistId") { type = NavType.LongType }),
                enterTransition = { detailEnterSpec },
                exitTransition = { detailExitSpec },
                popEnterTransition = { detailPopEnterSpec },
                popExitTransition = { detailPopExitSpec },
            ) { entry ->
                val playlistId = entry.arguments?.getLong("playlistId") ?: 0L
                PlaylistDetailScreen(
                    playlistId = playlistId,
                    contentPadding = dockClearancePadding,
                    favoriteIds = favoriteIds,
                    onNavigateBack = { navController.popBackStack() },
                    onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                    onSetFavorites = onSetFavorites,
                    onDeleteTracks = onRequestDeleteTracks,
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(
                visible = playbackState.quietMessage != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
            ) {
                val msg = playbackState.quietMessage.orEmpty()
                Surface(
                    shape = shapes.pill,
                    color = colors.primaryText,
                    contentColor = colors.background,
                    shadowElevation = 4.dp,
                    modifier = Modifier.padding(
                        horizontal = spacing.screenHorizontal,
                        vertical = spacing.compact,
                    ),
                ) {
                    Text(
                        text = msg,
                        style = typography.supportingLabel,
                        modifier = Modifier.padding(
                            horizontal = spacing.component,
                            vertical = spacing.compact,
                        ),
                    )
                }
            }

            AnimatedVisibility(
                visible = playbackState.isLoaded && !isNowPlayingOpen,
                enter = fadeIn(motion.shortTween(180)) + slideInVertically(motion.gentleSpring()) { it / 2 },
                exit = fadeOut(motion.shortTween(150)) + slideOutVertically(motion.shortTween(150)) { it / 2 },
            ) {
                Column {
                    MiniPlayer(
                        playbackState = playbackState,
                        positionMsFlow = playbackController.positionMs,
                        dynamicTints = dynamicVisuals.tints,
                        sharedTransitionScope = this@SharedTransitionLayout,
                        animatedVisibilityScope = this@AnimatedVisibility,
                        onExpandNowPlaying = { isNowPlayingOpen = true },
                        onTogglePlayPause = playbackController::togglePlayPause,
                        onSkipNext = playbackController::skipNext,
                        onSkipPrevious = playbackController::skipPrevious,
                    )
                    Spacer(modifier = Modifier.height(if (showDock) spacing.compact else navBarBottom + spacing.standard))
                }
            }

            AnimatedVisibility(visible = showDock) {
                VayuNavigationDock(
                    currentDestination = currentDestination,
                    onSelectDestination = { destination ->
                        if (destination != currentDestination || currentRoute != destination.route) {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
            }
        }

        AnimatedVisibility(
            visible = isNowPlayingOpen && playbackState.isLoaded,
            enter = fadeIn(animationSpec = motion.shortTween(220)) +
                slideInVertically(animationSpec = motion.gentleSpring()) { it / 10 },
            exit = fadeOut(animationSpec = motion.shortTween(200)) +
                slideOutVertically(animationSpec = motion.shortTween(200)) { it / 10 },
        ) {
            NowPlayingScreen(
                playbackState = playbackState,
                positionMsFlow = playbackController.positionMs,
                lyricsState = lyricsState,
                sleepTimerState = sleepTimerState,
                dynamicVisuals = dynamicVisuals,
                sharedTransitionScope = this@SharedTransitionLayout,
                animatedVisibilityScope = this@AnimatedVisibility,
                queuePulseTick = queuePulseTick,
                isFavorite = playbackState.currentTrack?.mediaStoreId in favoriteIds,
                onCollapse = { isNowPlayingOpen = false },
                onOpenQueue = { isQueueOpen = true },
                onOpenSleepTimer = { showSleepTimerSheet = true },
                onOpenEqualizer = { showEqualizerSheet = true },
                onOpenPlaybackSettings = { showPlaybackSettingsSheet = true },
                onTogglePlayPause = playbackController::togglePlayPause,
                onSkipNext = playbackController::skipNext,
                onSkipPrevious = playbackController::skipPrevious,
                onSeekTo = playbackController::seekTo,
                onToggleShuffle = playbackController::toggleShuffle,
                onCycleRepeat = playbackController::cycleRepeatMode,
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
                onDeleteTrack = { track -> onRequestDeleteTracks(listOf(track)) },
                onRetryLyrics = lyricsCoordinator::retryCurrentTrack,
                onChooseLyricsResult = {
                    lyricsCoordinator.loadCandidatesForCurrentTrack()
                    showLyricsCandidates = true
                },
                onImportLrcFile = {
                    lrcFilePickerLauncher.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
                },
                onPasteLyrics = { showPasteLyrics = true },
            )
        }

        AnimatedVisibility(
            visible = isQueueOpen,
            enter = slideInVertically(animationSpec = motion.gentleSpring()) { it } + fadeIn(animationSpec = motion.shortTween(180)),
            exit = slideOutVertically(animationSpec = motion.shortTween(200)) { it } + fadeOut(animationSpec = motion.shortTween(180)),
        ) {
            QueueScreen(
                playbackState = playbackState,
                scopeConfig = scopeConfig,
                favoriteIds = favoriteIds,
                onClose = { isQueueOpen = false },
                onTapTrack = { index ->
                    playbackController.jumpToQueueIndex(index) { track ->
                        LibraryScopeFilter.isTrackVisible(
                            relativePath = track.relativePath,
                            displayName = track.displayName,
                            config = scopeConfig,
                        )
                    }
                },
                onUnavailableTap = {
                    playbackController.showMessage("Track unavailable · folder hidden")
                },
                onRemoveTrack = playbackController::removeFromQueue,
                onRemoveIndices = playbackController::removeQueueIndices,
                onPlayTracks = { tracks -> playbackController.playTracks(tracks, 0) },
                onPlayNextTracks = playbackController::playNextTracks,
                onAddTracksToQueue = playbackController::addTracksToQueue,
                onAddTracksToPlaylist = { tracks -> tracksForPlaylist = tracks },
                onSetFavorites = onSetFavorites,
                onDeleteTracks = onRequestDeleteTracks,
                onMoveTrack = playbackController::moveQueueItem,
                onClearQueue = {
                    playbackController.clearQueue()
                    isQueueOpen = false
                    isNowPlayingOpen = false
                },
            )
        }
        }
    }

    trackForOptionsPayload?.let { (track, contextList) ->
        TrackOptionsSheet(
            track = track,
            isFavorite = track.mediaStoreId in favoriteIds,
            onDismiss = { trackForOptionsPayload = null },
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
            onDeleteFromDevice = { onRequestDeleteTracks(listOf(track)) },
        )
    }

    tracksForPlaylist?.let { tracks ->
        AddToPlaylistSheet(
            playlists = playlists,
            onDismiss = { tracksForPlaylist = null },
            onSelectPlaylist = { playlist -> onAddTracksToPlaylist(playlist.id, tracks) },
            onCreatePlaylistAndAdd = { name, desc -> onCreatePlaylistWithTracks(name, desc, tracks) },
        )
    }

    trackForInfo?.let { track ->
        BasicTrackInfoSheet(
            track = track,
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
        PasteLyricsSheet(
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
            replayGainEnabled = replayGainEnabled,
            replayGainMode = replayGainMode,
            resumePlaybackEnabled = resumePlaybackEnabled,
            onSetReplayGainEnabled = playbackController::setReplayGainEnabled,
            onSetReplayGainMode = playbackController::setReplayGainMode,
            onSetResumePlaybackEnabled = playbackController::setResumePlaybackEnabled,
            onDismiss = { showPlaybackSettingsSheet = false },
        )
    }
}
