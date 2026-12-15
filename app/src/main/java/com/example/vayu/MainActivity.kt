package com.example.vayu

import android.Manifest
import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import android.window.SplashScreenView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.DarkSurfaceContext
import com.example.vayu.core.designsystem.LocalDarkSurfaceContext
import com.example.vayu.core.designsystem.VayuTheme
import com.example.vayu.core.designsystem.isReducedMotionEnabled
import com.example.vayu.core.designsystem.resolveCoverAppearance
import com.example.vayu.core.model.Track
import com.example.vayu.core.palette.CoverAppearance
import com.example.vayu.ui.adaptive.LocalVayuAdaptiveLayout
import com.example.vayu.ui.adaptive.toVayuAdaptiveLayoutInfo
import com.example.vayu.ui.components.DeleteTracksConfirmationDialog
import com.example.vayu.ui.components.MultiDuplicateDialog
import com.example.vayu.ui.components.SingleDuplicateDialog
import com.example.vayu.ui.components.SplashExitPlan
import com.example.vayu.ui.components.SplashLogoHandoverCoordinator
import com.example.vayu.ui.components.SplashRectPx
import com.example.vayu.ui.components.computeSplashExitPlan
import com.example.vayu.ui.navigation.VayuAppScaffold
import com.example.vayu.ui.onboarding.PermissionViewModel
import com.example.vayu.ui.onboarding.WelcomePermissionScreen
import com.example.vayu.ui.theme.rememberActiveCoverPalette
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private var activeSplashAnimator: ValueAnimator? = null

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val isColdStart = savedInstanceState == null
        if (isColdStart) {
            SplashLogoHandoverCoordinator.beginColdStart()
            splashScreen.setOnExitAnimationListener { splashScreenView ->
                handleSplashExit(splashScreenView)
            }
        } else {
            SplashLogoHandoverCoordinator.markHandoverComplete()
        }

        setContent {
            LaunchedEffect(isColdStart) {
                if (isColdStart) {
                    delay(SPLASH_SAFETY_UNHIDE_MS)
                    if (!SplashLogoHandoverCoordinator.hasColdStartSplashExited) {
                        SplashLogoHandoverCoordinator.markHandoverComplete()
                    }
                }
            }
            val windowSizeClass = calculateWindowSizeClass(this)
            val adaptiveLayout = remember(windowSizeClass) {
                windowSizeClass.toVayuAdaptiveLayoutInfo()
            }
            val mainViewModel: MainViewModel = hiltViewModel()
            val permissionViewModel: PermissionViewModel = hiltViewModel()
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
            val amoledBlack by mainViewModel.amoledBlack.collectAsStateWithLifecycle()
            val dynamicArtworkEnabled by mainViewModel.dynamicArtworkEnabled.collectAsStateWithLifecycle()
            val nowPlayingBackground by mainViewModel.nowPlayingBackground.collectAsStateWithLifecycle()
            val coverGradientEnabled by mainViewModel.coverGradientEnabled.collectAsStateWithLifecycle()
            val coverGradientStrength by mainViewModel.coverGradientStrength.collectAsStateWithLifecycle()
            val lastPlayedTrack by mainViewModel.lastPlayedTrack.collectAsStateWithLifecycle()
            val newestAlbumTrack by mainViewModel.newestAlbumTrack.collectAsStateWithLifecycle()
            val hasLibraryTracks by mainViewModel.hasLibraryTracks.collectAsStateWithLifecycle()
            val lyricsStyle by mainViewModel.lyricsStyle.collectAsStateWithLifecycle()
            val keepScreenOnEnabled by mainViewModel.keepScreenOnEnabled.collectAsStateWithLifecycle()
            val bedsideTimerMinutes by mainViewModel.bedsideTimerMinutes.collectAsStateWithLifecycle()
            val bedsideBrightness by mainViewModel.bedsideBrightness.collectAsStateWithLifecycle()
            val bedsideClockFormat by mainViewModel.bedsideClockFormat.collectAsStateWithLifecycle()
            val hasSeenWelcome by permissionViewModel.hasSeenWelcome.collectAsStateWithLifecycle()
            val playbackState by mainViewModel.playbackState.collectAsStateWithLifecycle()
            val hasPromptedNotification by mainViewModel.hasPromptedNotificationPermission.collectAsStateWithLifecycle()
            val playlists by mainViewModel.playlists.collectAsStateWithLifecycle()
            val scopeConfig by mainViewModel.scopeConfig.collectAsStateWithLifecycle()
            val favoriteIds by mainViewModel.favoriteIds.collectAsStateWithLifecycle()
            val pendingDuplicate by mainViewModel.pendingDuplicate.collectAsStateWithLifecycle()
            val pendingDeleteTracks by mainViewModel.pendingDeleteConfirmation.collectAsStateWithLifecycle()

            val context = LocalContext.current
            var hasAudioPermission by remember {
                mutableStateOf(hasPermission(context, Manifest.permission.READ_MEDIA_AUDIO))
            }
            var hasAttemptedPermissionInSession by remember { mutableStateOf(false) }
            var activeMediaStoreDeleteBatch by remember { mutableStateOf<List<Track>>(emptyList()) }

            val audioPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { granted ->
                hasAudioPermission = granted
                hasAttemptedPermissionInSession = true
                permissionViewModel.markWelcomeSeen()
                if (granted) {
                    mainViewModel.onAudioPermissionGranted()
                }
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { _ ->
                mainViewModel.markNotificationPermissionPrompted()
            }

            val mediaStoreDeleteLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartIntentSenderForResult(),
            ) { activityResult ->
                val batch = activeMediaStoreDeleteBatch
                activeMediaStoreDeleteBatch = emptyList()
                if (batch.isEmpty()) return@rememberLauncherForActivityResult
                if (activityResult.resultCode == Activity.RESULT_OK) {
                    mainViewModel.onMediaStoreDeleteConfirmed(batch)
                } else {
                    mainViewModel.onMediaStoreDeleteCancelled()
                }
            }

            LaunchedEffect(mainViewModel) {
                mainViewModel.mediaStoreDeleteRequest.collect { tracks ->
                    val uris = tracks.mapNotNull { track ->
                        runCatching { track.contentUri.toUri() }.getOrNull()
                    }
                    if (uris.isEmpty()) {
                        mainViewModel.onMediaStoreDeleteUnavailable("Could not prepare files for deletion")
                        return@collect
                    }
                    runCatching {
                        val pendingIntent = MediaStore.createDeleteRequest(context.contentResolver, uris)
                        activeMediaStoreDeleteBatch = tracks
                        mediaStoreDeleteLauncher.launch(
                            IntentSenderRequest.Builder(pendingIntent.intentSender).build(),
                        )
                    }.onFailure {
                        activeMediaStoreDeleteBatch = emptyList()
                        // If a file is already gone from MediaStore, verify & clean up stale cache.
                        mainViewModel.onMediaStoreDeleteConfirmed(tracks)
                    }
                }
            }

            var hasCompletedFirstFrame by remember { mutableStateOf(false) }

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                val grantedNow = hasPermission(context, Manifest.permission.READ_MEDIA_AUDIO)
                hasAudioPermission = grantedNow
                if (grantedNow && hasCompletedFirstFrame) {
                    mainViewModel.onAudioPermissionGranted()
                }
            }

            LaunchedEffect(hasAudioPermission) {
                if (hasAudioPermission) {
                    // Defer service binding and MediaStore sync until after the first frame draws.
                    withFrameNanos { }
                    hasCompletedFirstFrame = true
                    mainViewModel.onAudioPermissionGranted()
                }
            }

            LaunchedEffect(playbackState.isPlaying, hasPromptedNotification) {
                if (playbackState.isPlaying &&
                    !hasPromptedNotification &&
                    !hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                ) {
                    mainViewModel.markNotificationPermissionPrompted()
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            val coverAppearance = resolveCoverAppearance(themeMode)
            val activeCoverPalette = rememberActiveCoverPalette(
                track = if (hasAudioPermission && playbackState.isLoaded) playbackState.currentTrack else null,
                appearance = coverAppearance,
                enabled = dynamicArtworkEnabled,
                embeddedArtworkLoader = mainViewModel.embeddedArtworkLoader,
            )

            CompositionLocalProvider(LocalVayuAdaptiveLayout provides adaptiveLayout) {
                VayuTheme(
                    themeMode = themeMode,
                    amoledBlack = amoledBlack,
                    dynamicPalette = activeCoverPalette,
                    dynamicArtworkEnabled = dynamicArtworkEnabled,
                ) {
                when {
                    hasAudioPermission -> {
                        var activeDarkSurfaceContext by remember { mutableStateOf(DarkSurfaceContext()) }

                        VayuAppScaffold(
                            playbackState = playbackState,
                            playbackController = mainViewModel.playbackController,
                            embeddedArtworkLoader = mainViewModel.embeddedArtworkLoader,
                            lyricsCoordinator = mainViewModel.lyricsSessionCoordinator,
                            dynamicArtworkEnabled = dynamicArtworkEnabled,
                            coverGradientEnabled = coverGradientEnabled,
                            coverGradientStrength = coverGradientStrength,
                            nowPlayingBackground = nowPlayingBackground,
                            lyricsStyle = lyricsStyle,
                            hasDynamicPalette = activeCoverPalette != null,
                            isDarkAppearance = coverAppearance == CoverAppearance.DARK,
                            lastPlayedTrack = lastPlayedTrack,
                            newestAlbumTrack = newestAlbumTrack,
                            hasLibraryTracks = hasLibraryTracks,
                            keepScreenOnEnabled = keepScreenOnEnabled,
                            bedsideTimerMinutes = bedsideTimerMinutes,
                            bedsideBrightness = bedsideBrightness,
                            bedsideClockFormat = bedsideClockFormat,
                            playlists = playlists,
                            scopeConfig = scopeConfig,
                            favoriteIds = favoriteIds,
                            onToggleFavorite = mainViewModel::toggleFavorite,
                            onSetFavorites = mainViewModel::setFavorites,
                            onAddTracksToPlaylist = mainViewModel::addTracksToPlaylist,
                            onCreatePlaylistWithTracks = mainViewModel::createPlaylistWithTracks,
                            onRequestDeleteTracks = mainViewModel::requestDeleteTracks,
                            onDarkSurfaceContextChanged = { activeDarkSurfaceContext = it },
                        )

                        CompositionLocalProvider(LocalDarkSurfaceContext provides activeDarkSurfaceContext) {
                            pendingDuplicate?.let { pending ->
                                if (pending.duplicateCount == 1 && pending.selectedTracks.size == 1) {
                                    SingleDuplicateDialog(
                                        trackTitle = pending.selectedTracks.first().title,
                                        onDismiss = mainViewModel::dismissDuplicatePrompt,
                                        onAddAnyway = mainViewModel::confirmAddAllDuplicates,
                                    )
                                } else {
                                    MultiDuplicateDialog(
                                        duplicateCount = pending.duplicateCount,
                                        totalCount = pending.selectedTracks.size,
                                        onDismiss = mainViewModel::dismissDuplicatePrompt,
                                        onAddAll = mainViewModel::confirmAddAllDuplicates,
                                        onSkipDuplicates = mainViewModel::confirmSkipDuplicates,
                                    )
                                }
                            }

                            pendingDeleteTracks?.let { tracksToDelete ->
                                DeleteTracksConfirmationDialog(
                                    tracks = tracksToDelete,
                                    onDismiss = mainViewModel::dismissDeleteConfirmation,
                                    onConfirm = mainViewModel::confirmDeleteTracks,
                                )
                            }
                        }
                    }
                    hasSeenWelcome == null -> {
                        // Brief wait while DataStore emits initial onboarding flag.
                    }
                    else -> {
                        val isDenied = hasSeenWelcome == true || hasAttemptedPermissionInSession
                        val canShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                            this@MainActivity,
                            Manifest.permission.READ_MEDIA_AUDIO,
                        )
                        val showOpenSettings = isDenied && !canShowRationale

                        WelcomePermissionScreen(
                            isDeniedState = isDenied,
                            showOpenSettingsAction = showOpenSettings,
                            onRequestPermission = {
                                audioPermissionLauncher.launch(Manifest.permission.READ_MEDIA_AUDIO)
                            },
                            onOpenSettings = {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", packageName, null),
                                )
                                startActivity(intent)
                            },
                        )
                    }
                }
            }
            }
        }
    }

    override fun onDestroy() {
        activeSplashAnimator?.cancel()
        activeSplashAnimator = null
        super.onDestroy()
    }

    private fun handleSplashExit(splashScreenView: SplashScreenView) {
        val iconView = splashScreenView.iconView
        val iconBounds = if (iconView != null && iconView.width > 0 && iconView.height > 0) {
            val loc = IntArray(2)
            iconView.getLocationInWindow(loc)
            SplashRectPx(
                left = loc[0].toFloat(),
                top = loc[1].toFloat(),
                right = loc[0].toFloat() + iconView.width,
                bottom = loc[1].toFloat() + iconView.height,
            )
        } else {
            null
        }
        val plan = computeSplashExitPlan(
            logoBounds = SplashLogoHandoverCoordinator.heroLogoWindowBoundsPx,
            iconViewBounds = iconBounds,
            reducedMotion = isReducedMotionEnabled(this),
            isActivityFinishing = isFinishing || isDestroyed,
        )

        SplashLogoHandoverCoordinator.hasColdStartSplashExited = true

        when (plan) {
            SplashExitPlan.None -> {
                SplashLogoHandoverCoordinator.markHandoverComplete()
                splashScreenView.remove()
            }

            is SplashExitPlan.Fade -> {
                SplashLogoHandoverCoordinator.markHandoverComplete()
                var removed = false
                fun finishFade() {
                    if (!removed) {
                        removed = true
                        splashScreenView.remove()
                        activeSplashAnimator = null
                    }
                }
                val fadeAnimator = ValueAnimator.ofFloat(1f, 0f).apply {
                    duration = plan.durationMs
                    interpolator = DecelerateInterpolator()
                    addUpdateListener { anim ->
                        splashScreenView.alpha = anim.animatedValue as Float
                    }
                    addListener(
                        object : AnimatorListenerAdapter() {
                            override fun onAnimationEnd(animation: Animator) = finishFade()
                            override fun onAnimationCancel(animation: Animator) = finishFade()
                        },
                    )
                }
                activeSplashAnimator = fadeAnimator
                fadeAnimator.start()
            }

            is SplashExitPlan.Fly -> {
                if (iconView == null) {
                    SplashLogoHandoverCoordinator.markHandoverComplete()
                    splashScreenView.remove()
                    return
                }
                splashScreenView.clipChildren = false
                (iconView.parent as? ViewGroup)?.clipChildren = false
                val bgDrawable = splashScreenView.background?.mutate()
                val decelerate = PathInterpolator(0.22f, 1f, 0.36f, 1f)
                val initialTx = iconView.translationX
                val initialTy = iconView.translationY
                var removed = false
                fun finishFly() {
                    if (!removed) {
                        removed = true
                        SplashLogoHandoverCoordinator.markHandoverComplete()
                        splashScreenView.remove()
                        activeSplashAnimator = null
                    }
                }
                val flyAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
                    duration = plan.flyDurationMs
                    interpolator = LinearInterpolator()
                    addUpdateListener { anim ->
                        val fraction = (anim.animatedValue as Float).coerceIn(0f, 1f)
                        val flyT = decelerate.getInterpolation(fraction)
                        iconView.translationX = initialTx + plan.translationX * flyT
                        iconView.translationY = initialTy + plan.translationY * flyT
                        val scale = 1f + (plan.targetScale - 1f) * flyT
                        iconView.scaleX = scale
                        iconView.scaleY = scale

                        if (bgDrawable != null) {
                            val elapsedMs = fraction * plan.flyDurationMs
                            val bgT = (elapsedMs / plan.backgroundFadeDurationMs.toFloat()).coerceIn(0f, 1f)
                            val bgAlpha = 1f - decelerate.getInterpolation(bgT)
                            bgDrawable.alpha = (bgAlpha * 255f).roundToInt().coerceIn(0, 255)
                        }

                        if (fraction >= plan.crossfadeStartFraction) {
                            val crossfadeSpan = (1f - plan.crossfadeStartFraction).coerceAtLeast(0.01f)
                            val crossfadeT = ((fraction - plan.crossfadeStartFraction) / crossfadeSpan).coerceIn(0f, 1f)
                            SplashLogoHandoverCoordinator.updateCrossfadeProgress(crossfadeT)
                            iconView.alpha = 1f - crossfadeT
                        }
                    }
                    addListener(
                        object : AnimatorListenerAdapter() {
                            override fun onAnimationEnd(animation: Animator) = finishFly()
                            override fun onAnimationCancel(animation: Animator) = finishFly()
                        },
                    )
                }
                activeSplashAnimator = flyAnimator
                flyAnimator.start()
            }
        }
    }

    private fun hasPermission(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private companion object {
        private const val SPLASH_SAFETY_UNHIDE_MS = 600L
    }
}
