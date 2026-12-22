package com.example.vayu.core.model

enum class SurfaceStyle(
    val storedValue: String,
    val displayName: String,
) {
    GLASS(storedValue = "GLASS", displayName = "Glass"),
    FLAT(storedValue = "FLAT", displayName = "Flat");

    companion object {
        val DEFAULT: SurfaceStyle = GLASS

        fun fromStoredValue(raw: String?): SurfaceStyle {
            if (raw.isNullOrBlank()) return DEFAULT
            return when (raw.trim().uppercase()) {
                "GLASS", "CLASSIC" -> GLASS
                "FLAT", "WALLPAPER" -> FLAT
                else -> entries.firstOrNull {
                    it.storedValue.equals(raw.trim(), ignoreCase = true) ||
                        it.name.equals(raw.trim(), ignoreCase = true)
                } ?: DEFAULT
            }
        }
    }
}
