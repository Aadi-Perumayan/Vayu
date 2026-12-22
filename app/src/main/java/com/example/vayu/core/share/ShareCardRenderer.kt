package com.example.vayu.core.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.vayu.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Pure metadata descriptor for share card cache cleanup, enabling JVM unit tests.
 */
data class CachedCardEntry(
    val name: String,
    val lastModifiedMs: Long,
)

/**
 * Selects which cached share card files should be deleted before writing a new card.
 * Deletes any entry older than [maxAgeMs] and any entry beyond the newest [maxKeep] files.
 */
internal fun selectExpiredShareCards(
    entries: List<CachedCardEntry>,
    nowMs: Long,
    maxAgeMs: Long = ShareCardRenderer.MAX_CACHE_AGE_MS,
    maxKeep: Int = ShareCardRenderer.MAX_CACHED_CARDS,
): Set<String> {
    if (entries.isEmpty()) return emptySet()
    val sortedNewestFirst = entries.sortedByDescending { it.lastModifiedMs }
    val cutoffMs = nowMs - maxAgeMs
    val toDelete = linkedSetOf<String>()
    sortedNewestFirst.forEachIndexed { index, entry ->
        if (entry.lastModifiedMs < cutoffMs || index >= maxKeep) {
            toDelete.add(entry.name)
        }
    }
    return toDelete
}

/**
 * Reusable off-main-thread renderer and FileProvider sharer for PNG share cards.
 * Never logs titles, artists, paths, lyrics, or playlist names.
 */
object ShareCardRenderer {
    const val DEFAULT_WIDTH_PX = 1080
    const val DEFAULT_HEIGHT_PX = 1080
    const val SHARE_CARDS_DIR = "share_cards"
    const val MAX_CACHE_AGE_MS = 24L * 60L * 60L * 1000L
    const val MAX_CACHED_CARDS = 5

    suspend fun renderToCache(
        context: Context,
        widthPx: Int = DEFAULT_WIDTH_PX,
        heightPx: Int = DEFAULT_HEIGHT_PX,
        draw: (canvas: Canvas, width: Int, height: Int) -> Unit,
    ): File? = withContext(Dispatchers.Default) {
        var bitmap: Bitmap? = null
        try {
            val safeWidth = widthPx.coerceAtLeast(1)
            val safeHeight = heightPx.coerceAtLeast(1)
            bitmap = Bitmap.createBitmap(safeWidth, safeHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            draw(canvas, safeWidth, safeHeight)

            withContext(Dispatchers.IO) {
                val folder = File(context.cacheDir, SHARE_CARDS_DIR)
                if (!folder.exists()) {
                    folder.mkdirs()
                }
                cleanupOldCards(folder, nowMs = System.currentTimeMillis())

                val fileName = "card_${System.currentTimeMillis()}.png"
                val outFile = File(folder, fileName)
                FileOutputStream(outFile).use { stream ->
                    val ok = bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                    if (!ok) {
                        outFile.delete()
                        return@withContext null
                    }
                }
                outFile
            }
        } catch (_: Throwable) {
            null
        } finally {
            bitmap?.let {
                if (!it.isRecycled) {
                    it.recycle()
                }
            }
        }
    }

    private fun cleanupOldCards(folder: File, nowMs: Long) {
        try {
            val files = folder.listFiles()?.filter { it.isFile } ?: return
            if (files.isEmpty()) return
            val entries = files.map { CachedCardEntry(name = it.name, lastModifiedMs = it.lastModified()) }
            val deleteNames = selectExpiredShareCards(entries = entries, nowMs = nowMs)
            files.forEach { file ->
                if (file.name in deleteNames) {
                    file.delete()
                }
            }
        } catch (_: Throwable) {
            // Best-effort cleanup only.
        }
    }

    fun shareImage(context: Context, file: File): Boolean {
        return try {
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, file)
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, null).apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            context.startActivity(chooser)
            true
        } catch (_: Throwable) {
            showCardError(context)
            false
        }
    }

    fun showCardError(context: Context) {
        try {
            Toast.makeText(
                context.applicationContext,
                R.string.share_card_error,
                Toast.LENGTH_SHORT,
            ).show()
        } catch (_: Throwable) {
            // Ignore toast failures.
        }
    }
}
