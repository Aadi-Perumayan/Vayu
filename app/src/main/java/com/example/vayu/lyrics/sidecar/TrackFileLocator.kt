package com.example.vayu.lyrics.sidecar

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrackFileLocator @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    fun hasAllFilesAccess(): Boolean = Environment.isExternalStorageManager()

    fun resolveAudioFile(
        contentUri: String,
        relativePath: String,
        displayName: String,
    ): File? {
        if (!hasAllFilesAccess()) return null

        val dataPath = queryMediaStoreDataPath(contentUri)
        if (!dataPath.isNullOrBlank()) {
            val file = File(dataPath)
            if (file.exists()) return file
        }

        if (displayName.isNotBlank()) {
            val root = Environment.getExternalStorageDirectory()
            val cleanedRel = relativePath.trim('/', '\\')
            val candidate = if (cleanedRel.isEmpty()) {
                File(root, displayName)
            } else {
                File(File(root, cleanedRel), displayName)
            }
            if (candidate.exists()) return candidate
        }
        return null
    }

    fun resolveParentDirectory(
        contentUri: String,
        relativePath: String,
        displayName: String,
    ): File? {
        if (!hasAllFilesAccess()) return null
        resolveAudioFile(contentUri, relativePath, displayName)?.parentFile?.let { parent ->
            if (parent.isDirectory) return parent
        }
        val cleanedRel = relativePath.trim('/', '\\')
        if (cleanedRel.isNotEmpty()) {
            val dir = File(Environment.getExternalStorageDirectory(), cleanedRel)
            if (dir.isDirectory) return dir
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
}
