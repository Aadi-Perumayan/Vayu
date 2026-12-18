package com.example.vayu

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.playback.CollageArtworkFetcher
import com.example.vayu.playback.CollageArtworkKeyer
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.playback.SidecarCoverLoader
import com.example.vayu.playback.TrackArtworkFetcher
import com.example.vayu.playback.TrackArtworkKeyer
import com.example.vayu.recap.RecapNotificationScheduler
import com.example.vayu.widget.VayuWidgetUpdater
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import okio.Path.Companion.toOkioPath
import javax.inject.Inject

@HiltAndroidApp
class VayuApplication : Application(), SingletonImageLoader.Factory {

    @Inject
    lateinit var embeddedArtworkLoader: EmbeddedArtworkLoader

    @Inject
    lateinit var sidecarCoverLoader: SidecarCoverLoader

    @Inject
    lateinit var preferencesRepository: PreferencesRepository

    @Inject
    lateinit var recapNotificationScheduler: RecapNotificationScheduler

    @Inject
    lateinit var libraryRepository: dagger.Lazy<LibraryRepository>

    @Inject
    lateinit var widgetUpdater: VayuWidgetUpdater

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var startedActivityCount = 0

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(
            object : ActivityLifecycleCallbacks {
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
                override fun onActivityStarted(activity: Activity) {
                    startedActivityCount++
                    if (startedActivityCount == 1) {
                        libraryRepository.get().setAppInForeground(true)
                    }
                }
                override fun onActivityResumed(activity: Activity) = Unit
                override fun onActivityPaused(activity: Activity) = Unit
                override fun onActivityStopped(activity: Activity) {
                    startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
                    if (startedActivityCount == 0) {
                        libraryRepository.get().setAppInForeground(false)
                    }
                }
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
                override fun onActivityDestroyed(activity: Activity) = Unit
            },
        )
        appScope.launch {
            if (preferencesRepository.recapNotificationEnabled.first()) {
                recapNotificationScheduler.scheduleNext()
            }
        }
        widgetUpdater.startObservingAppearance()
    }

    override fun newImageLoader(context: Context): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(TrackArtworkKeyer())
                add(TrackArtworkFetcher.Factory(context, embeddedArtworkLoader, sidecarCoverLoader))
                add(CollageArtworkKeyer())
                add(CollageArtworkFetcher.Factory(embeddedArtworkLoader))
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("artwork_cache").toOkioPath())
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .build()
}
