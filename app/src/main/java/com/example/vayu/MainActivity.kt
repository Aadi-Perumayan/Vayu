package com.example.vayu

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vayu.core.designsystem.VayuTheme
import com.example.vayu.ui.components.SingleDuplicateDialog
import com.example.vayu.ui.navigation.VayuAppScaffold
import com.example.vayu.ui.onboarding.PermissionViewModel
import com.example.vayu.ui.onboarding.WelcomePermissionScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val permissionViewModel: PermissionViewModel = hiltViewModel()
            val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
            val hasSeenWelcome by permissionViewModel.hasSeenWelcome.collectAsStateWithLifecycle()
            val playbackState by mainViewModel.playbackState.collectAsStateWithLifecycle()
            val hasPromptedNotification by mainViewModel.hasPromptedNotificationPermission.collectAsStateWithLifecycle()
            val playlists by mainViewModel.playlists.collectAsStateWithLifecycle()
            val scopeConfig by mainViewModel.scopeConfig.collectAsStateWithLifecycle()
            val pendingDuplicate by mainViewModel.pendingDuplicate.collectAsStateWithLifecycle()

            val context = LocalContext.current
            var hasAudioPermission by remember {
                mutableStateOf(hasPermission(context, Manifest.permission.READ_MEDIA_AUDIO))
            }
            var hasAttemptedPermissionInSession by remember { mutableStateOf(false) }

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

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                val grantedNow = hasPermission(context, Manifest.permission.READ_MEDIA_AUDIO)
                hasAudioPermission = grantedNow
                if (grantedNow) {
                    mainViewModel.onAudioPermissionGranted()
                }
            }

            LaunchedEffect(hasAudioPermission) {
                if (hasAudioPermission) {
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

            VayuTheme(themeMode = themeMode) {
                when {
                    hasAudioPermission -> {
                        VayuAppScaffold(
                            playbackState = playbackState,
                            playbackController = mainViewModel.playbackController,
                            embeddedArtworkLoader = mainViewModel.embeddedArtworkLoader,
                            lyricsCoordinator = mainViewModel.lyricsSessionCoordinator,
                            playlists = playlists,
                            scopeConfig = scopeConfig,
                            onAddTrackToPlaylist = mainViewModel::addTrackToPlaylist,
                            onCreatePlaylistWithTrack = mainViewModel::createPlaylistWithTrack,
                        )

                        pendingDuplicate?.let { pending ->
                            SingleDuplicateDialog(
                                trackTitle = pending.track.title,
                                onDismiss = mainViewModel::dismissDuplicatePrompt,
                                onAddAnyway = mainViewModel::confirmAddDuplicate,
                            )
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

    private fun hasPermission(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
