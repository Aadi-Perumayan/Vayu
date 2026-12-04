package com.example.vayu.playback

import android.content.Context
import android.net.Uri
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.key.Keyer
import coil3.request.Options
import com.example.vayu.core.model.AudioFormat
import okio.Buffer

data class TrackArtworkRequest(
    val mediaStoreId: Long,
    val albumArtUri: String?,
    val contentUri: String,
    val format: AudioFormat,
)

class TrackArtworkKeyer : Keyer<TrackArtworkRequest> {
    override fun key(data: TrackArtworkRequest, options: Options): String =
        "track_art_${data.mediaStoreId}_${data.albumArtUri ?: "embedded"}"
}

class TrackArtworkFetcher(
    private val context: Context,
    private val embeddedArtworkLoader: EmbeddedArtworkLoader,
    private val data: TrackArtworkRequest,
    private val options: Options,
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val albumUri = data.albumArtUri?.let(Uri::parse)
        if (albumUri != null) {
            val bytes = runCatching {
                context.contentResolver.openInputStream(albumUri)?.use { it.readBytes() }
            }.getOrNull()
            if (bytes != null && bytes.isNotEmpty()) {
                return SourceFetchResult(
                    source = ImageSource(Buffer().write(bytes), options.fileSystem),
                    mimeType = null,
                    dataSource = DataSource.DISK,
                )
            }
        }

        val embedded = embeddedArtworkLoader.extractArtBytes(Uri.parse(data.contentUri), data.format)
            ?: return null
        if (embedded.isEmpty()) return null

        return SourceFetchResult(
            source = ImageSource(Buffer().write(embedded), options.fileSystem),
            mimeType = null,
            dataSource = DataSource.DISK,
        )
    }

    class Factory(
        private val context: Context,
        private val embeddedArtworkLoader: EmbeddedArtworkLoader,
    ) : Fetcher.Factory<TrackArtworkRequest> {
        override fun create(
            data: TrackArtworkRequest,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher = TrackArtworkFetcher(context, embeddedArtworkLoader, data, options)
    }
}
