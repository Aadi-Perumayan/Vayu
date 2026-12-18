package com.example.vayu.core.model

enum class ColorTheme(
    val storedValue: String,
    val displayName: String,
    val seedArgb: Int?,
) {
    WALLPAPER(
        storedValue = "WALLPAPER",
        displayName = "Wallpaper",
        seedArgb = null,
    ),
    CLASSIC(
        storedValue = "CLASSIC",
        displayName = "Classic",
        seedArgb = null,
    ),
    ACCENT_BLUE(
        storedValue = "ACCENT_BLUE",
        displayName = "Blue",
        seedArgb = 0xFF3B82F6.toInt(),
    ),
    ACCENT_GREEN(
        storedValue = "ACCENT_GREEN",
        displayName = "Green",
        seedArgb = 0xFF2E9E5B.toInt(),
    ),
    ACCENT_PURPLE(
        storedValue = "ACCENT_PURPLE",
        displayName = "Purple",
        seedArgb = 0xFF8B5CF6.toInt(),
    ),
    ACCENT_RED(
        storedValue = "ACCENT_RED",
        displayName = "Red",
        seedArgb = 0xFFDC3545.toInt(),
    ),
    ACCENT_ORANGE(
        storedValue = "ACCENT_ORANGE",
        displayName = "Orange",
        seedArgb = 0xFFE07A22.toInt(),
    ),
    ACCENT_TEAL(
        storedValue = "ACCENT_TEAL",
        displayName = "Teal",
        seedArgb = 0xFF0D9488.toInt(),
    );

    companion object {
        val DEFAULT: ColorTheme = WALLPAPER

        val ACCENT_SWATCHES: List<ColorTheme> = listOf(
            ACCENT_BLUE,
            ACCENT_GREEN,
            ACCENT_PURPLE,
            ACCENT_RED,
            ACCENT_ORANGE,
            ACCENT_TEAL,
        )

        fun fromStoredValue(raw: String?): ColorTheme =
            entries.firstOrNull { it.storedValue == raw || it.name == raw } ?: DEFAULT
    }
}

fun isTintCoversWithThemeEnabled(colorTheme: ColorTheme): Boolean =
    colorTheme == ColorTheme.WALLPAPER
