package com.example.vayu

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.playback.CollageArtworkFetcher
import com.example.vayu.playback.CollageArtworkKeyer
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.playback.SidecarCoverLoader
import com.example.vayu.playback.TrackArtworkFetcher
import com.example.vayu.playback.TrackArtworkKeyer
import com.example.vayu.recap.RecapNotificationScheduler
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

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            if (preferencesRepository.recapNotificationEnabled.first()) {
                recapNotificationScheduler.scheduleNext()
            }
        }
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
