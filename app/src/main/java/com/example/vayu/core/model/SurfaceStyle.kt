package com.example.vayu.core.model

enum class SurfaceStyle(
    val storedValue: String,
    val displayName: String,
) {
    GLASS(storedValue = "GLASS", displayName = "Glass"),
    FLAT(storedValue = "FLAT", displayName = "Flat");

    companion object {
        val DEFAULT: SurfaceStyle = GLASS

        fun fromStoredValue(raw: String?): SurfaceStyle =
            entries.firstOrNull { it.storedValue == raw || it.name == raw } ?: DEFAULT
    }
}
