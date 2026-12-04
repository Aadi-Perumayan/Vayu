package com.example.vayu

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import com.example.vayu.playback.CollageArtworkFetcher
import com.example.vayu.playback.CollageArtworkKeyer
import com.example.vayu.playback.EmbeddedArtworkLoader
import com.example.vayu.playback.SidecarCoverLoader
import com.example.vayu.playback.TrackArtworkFetcher
import com.example.vayu.playback.TrackArtworkKeyer
import dagger.hilt.android.HiltAndroidApp
import okio.Path.Companion.toOkioPath
import javax.inject.Inject

@HiltAndroidApp
class VayuApplication : Application(), SingletonImageLoader.Factory {

    @Inject
    lateinit var embeddedArtworkLoader: EmbeddedArtworkLoader

    @Inject
    lateinit var sidecarCoverLoader: SidecarCoverLoader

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
