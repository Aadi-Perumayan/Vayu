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

    fun isExcludedByFolderPath(
        relativePath: String,
        displayName: String = "",
        disabledExclusions: Set<String> = emptySet(),
    ): Boolean {
        val fullPath = "$relativePath/$displayName".replace('\\', '/')
        val segments = fullPath.split('/').filter { it.isNotBlank() }
        val activeExclusions = DEFAULT_EXCLUDED_FOLDER_NAMES.filter { folder ->
            disabledExclusions.none { disabled -> disabled.equals(folder, ignoreCase = true) }
        }
        return segments.any { segment ->
            activeExclusions.any { excluded ->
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
        disabledExclusions: Set<String> = emptySet(),
    ): Boolean {
        val ringtoneExcluded = isRingtone && !isDisabled("Ringtones", disabledExclusions)
        val notificationExcluded = isNotification && !isDisabled("Notifications", disabledExclusions)
        val alarmExcluded = isAlarm && !isDisabled("Alarms", disabledExclusions)
        val recordingExcluded = isRecording &&
            !isDisabled("Recordings", disabledExclusions) &&
            !isDisabled("Voice Recorder", disabledExclusions) &&
            !isDisabled("Call recordings", disabledExclusions)
        return ringtoneExcluded || notificationExcluded || alarmExcluded || isPodcast || recordingExcluded
    }

    fun shouldIncludeAudioTrack(
        relativePath: String,
        displayName: String = "",
        isRingtone: Boolean = false,
        isNotification: Boolean = false,
        isAlarm: Boolean = false,
        isPodcast: Boolean = false,
        isRecording: Boolean = false,
        disabledExclusions: Set<String> = emptySet(),
    ): Boolean {
        if (isExcludedByMediaStoreFlags(
                isRingtone = isRingtone,
                isNotification = isNotification,
                isAlarm = isAlarm,
                isPodcast = isPodcast,
                isRecording = isRecording,
                disabledExclusions = disabledExclusions,
            )
        ) {
            return false
        }
        if (isExcludedByFolderPath(relativePath, displayName, disabledExclusions)) {
            return false
        }
        return true
    }

    private fun isDisabled(name: String, disabledExclusions: Set<String>): Boolean =
        disabledExclusions.any { it.equals(name, ignoreCase = true) }
}
