package com.example.vayu.core.model

enum class AudioFormat(val label: String) {
    FLAC("FLAC"),
    MP3("MP3"),
    M4A("M4A"),
    OGG("OGG"),
    OPUS("OPUS"),
    WAV("WAV");

    companion object {
        fun fromMediaStore(mimeType: String?, displayName: String?): AudioFormat? {
            val ext = displayName
                ?.substringAfterLast('.', missingDelimiterValue = "")
                ?.lowercase()
                .orEmpty()
            val mime = mimeType?.lowercase().orEmpty()

            return when {
                ext == "flac" || mime == "audio/flac" || mime == "audio/x-flac" || mime == "application/x-flac" -> FLAC
                ext == "opus" || mime == "audio/opus" -> OPUS
                ext == "ogg" || ext == "oga" || mime == "audio/ogg" || mime == "application/ogg" || mime == "audio/vorbis" -> OGG
                ext == "mp3" || mime == "audio/mpeg" || mime == "audio/mp3" -> MP3
                ext == "m4a" || ext == "aac" || mime == "audio/mp4" || mime == "audio/x-m4a" ||
                    mime == "audio/m4a" || mime == "audio/aac" || mime == "audio/mp4a-latm" -> M4A
                ext == "wav" || mime == "audio/wav" || mime == "audio/x-wav" || mime == "audio/vnd.wave" -> WAV
                else -> null
            }
        }
    }
}
