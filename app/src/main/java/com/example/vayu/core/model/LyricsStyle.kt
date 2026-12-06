package com.example.vayu.core.model

enum class LyricsStyle {
    FANCY,
    CLASSIC,
    ;

    companion object {
        fun fromStoredValue(raw: String?): LyricsStyle {
            if (raw.isNullOrBlank()) return FANCY
            return entries.firstOrNull { it.name == raw.trim() } ?: FANCY
        }
    }
}
