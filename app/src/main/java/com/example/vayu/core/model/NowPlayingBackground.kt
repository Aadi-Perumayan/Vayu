package com.example.vayu.core.model

enum class NowPlayingBackground {
    COVER_FILL,
    GRADIENT_MESH,
    PLAIN_BLACK,
    ;

    companion object {
        fun fromStoredValue(raw: String?): NowPlayingBackground {
            if (raw.isNullOrBlank()) return COVER_FILL
            return entries.firstOrNull { it.name == raw.trim() } ?: COVER_FILL
        }
    }
}
