package com.example.vayu.data.mediastore

object NonMusicAudioFilter {
    val DEFAULT_EXCLUDED_FOLDER_NAMES = listOf(
        "WhatsApp",
        "WhatsApp Voice Notes",
        "WhatsApp Audio",
        "Telegram",
        "Signal",
        "Voice Recorder",
        "Recordings",
        "Call recordings",
        "Sounds",
        "Notifications",
        "Ringtones",
        "Alarms",
    )

    fun isExcludedByFolderPath(relativePath: String, displayName: String = ""): Boolean {
        val fullPath = "$relativePath/$displayName".replace('\\', '/')
        val segments = fullPath.split('/').filter { it.isNotBlank() }
        return segments.any { segment ->
            DEFAULT_EXCLUDED_FOLDER_NAMES.any { excluded ->
                segment.equals(excluded, ignoreCase = true)
            }
        }
    }

    fun isExcludedByMediaStoreFlags(
        isRingtone: Boolean,
        isNotification: Boolean,
        isAlarm: Boolean,
        isPodcast: Boolean,
        isRecording: Boolean,
    ): Boolean {
        return isRingtone || isNotification || isAlarm || isPodcast || isRecording
    }

    fun shouldIncludeAudioTrack(
        relativePath: String,
        displayName: String = "",
        isRingtone: Boolean = false,
        isNotification: Boolean = false,
        isAlarm: Boolean = false,
        isPodcast: Boolean = false,
        isRecording: Boolean = false,
    ): Boolean {
        if (isExcludedByMediaStoreFlags(isRingtone, isNotification, isAlarm, isPodcast, isRecording)) {
            return false
        }
        if (isExcludedByFolderPath(relativePath, displayName)) {
            return false
        }
        return true
    }
}
