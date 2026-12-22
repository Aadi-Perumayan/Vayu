package com.example.vayu.core.model

enum class ColorTheme(
    val storedValue: String,
    val displayName: String,
) {
    WALLPAPER(
        storedValue = "WALLPAPER",
        displayName = "Wallpaper",
    ),
    CLASSIC(
        storedValue = "CLASSIC",
        displayName = "Classic",
    );

    companion object {
        val DEFAULT: ColorTheme = WALLPAPER

        fun fromStoredValue(raw: String?): ColorTheme =
            when (raw?.trim()?.uppercase()) {
                CLASSIC.storedValue -> CLASSIC
                WALLPAPER.storedValue -> WALLPAPER
                null, "" -> DEFAULT
                else -> WALLPAPER
            }
    }
}
