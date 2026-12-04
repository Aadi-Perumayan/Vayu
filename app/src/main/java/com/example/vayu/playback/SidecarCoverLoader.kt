package com.example.vayu.playback

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.LruCache
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fallback loader for folder.jpg / cover.jpg next to audio files.
 * Active only when optional All files access is granted and embedded/MediaStore art is absent.
 */
@Singleton
class SidecarCoverLoader @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    // Cache resolved cover file path (or empty string sentinel for miss) per normalized folder path.
    private val folderCoverCache = LruCache<String, String>(64)

    fun loadCoverBytes(
        contentUri: String,
        relativePath: String,
        displayName: String,
    ): ByteArray? {
        if (!Environment.isExternalStorageManager()) return null

        val folderDir = resolveParentDirectory(contentUri, relativePath, displayName) ?: return null
        val cacheKey = folderDir.absolutePath
        val cachedPath = folderCoverCache.get(cacheKey)
        if (cachedPath != null) {
            if (cachedPath.isEmpty()) return null
            val cachedFile = File(cachedPath)
            if (cachedFile.isFile && cachedFile.canRead() && cachedFile.length() in 1..MAX_COVER_BYTES) {
                return runCatching { cachedFile.readBytes() }.getOrNull()
            }
            folderCoverCache.remove(cacheKey)
        }

        val coverFile = findCoverFile(folderDir)
        if (coverFile == null) {
            folderCoverCache.put(cacheKey, "")
            return null
        }

        folderCoverCache.put(cacheKey, coverFile.absolutePath)
        if (coverFile.length() !in 1..MAX_COVER_BYTES) return null
        return runCatching { coverFile.readBytes() }.getOrNull()
    }

    private fun findCoverFile(dir: File): File? {
        for (name in PREFERRED_NAMES) {
            val direct = File(dir, name)
            if (direct.isFile && direct.canRead()) return direct
        }
        val files = dir.listFiles() ?: return null
        for (name in PREFERRED_NAMES) {
            val match = files.firstOrNull { it.isFile && it.canRead() && it.name.equals(name, ignoreCase = true) }
            if (match != null) return match
        }
        return null
    }

    private fun resolveParentDirectory(
        contentUri: String,
        relativePath: String,
        displayName: String,
    ): File? {
        val cleanedRel = relativePath.trim('/', '\\')
        if (cleanedRel.isNotEmpty()) {
            val relDir = File(Environment.getExternalStorageDirectory(), cleanedRel)
            if (relDir.isDirectory) return relDir
        }

        val dataPath = queryMediaStoreDataPath(contentUri)
        if (!dataPath.isNullOrBlank()) {
            val parent = File(dataPath).parentFile
            if (parent != null && parent.isDirectory) return parent
        }

        if (displayName.isNotBlank() && cleanedRel.isEmpty()) {
            val root = Environment.getExternalStorageDirectory()
            if (File(root, displayName).exists()) return root
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun queryMediaStoreDataPath(contentUri: String): String? = runCatching {
        val uri = Uri.parse(contentUri)
        context.contentResolver.query(
            uri,
            arrayOf(MediaStore.MediaColumns.DATA),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        }
    }.getOrNull()

    private companion object {
        val PREFERRED_NAMES = listOf("cover.jpg", "folder.jpg", "cover.jpeg", "folder.jpeg", "cover.png", "folder.png")
        const val MAX_COVER_BYTES = 10L * 1024L * 1024L
    }
}
