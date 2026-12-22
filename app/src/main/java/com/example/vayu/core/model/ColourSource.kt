package com.example.vayu.core.model

/**
 * Single source of truth for where Vayu's colour scheme comes from.
 *
 * - [WALLPAPER]: system dynamic (Material You) colour scheme.
 * - [THEME]: the user's selected preset [ColorTheme] (remembered separately).
 * - [TRACK]: colours derived from the current track's artwork, falling back to [WALLPAPER]
 *   when no track is loaded or no artwork is available.
 */
enum class ColourSource(
    val storedValue: String,
    val displayName: String,
    val description: String,
) {
    WALLPAPER(
        storedValue = "WALLPAPER",
        displayName = "Wallpaper colours",
        description = "Uses your device wallpaper palette (Material You)",
    ),
    THEME(
        storedValue = "THEME",
        displayName = "Colour themes",
        description = "Uses a preset theme or accent swatch below",
    ),
    TRACK(
        storedValue = "TRACK",
        displayName = "Track colours",
        description = "Adapts to the current song's cover artwork",
    );

    companion object {
        val DEFAULT: ColourSource = WALLPAPER

        fun fromStoredValue(raw: String?): ColourSource? {
            if (raw.isNullOrBlank()) return null
            val normalized = raw.trim().uppercase()
            return entries.firstOrNull { it.storedValue == normalized || it.name == normalized }
        }
    }
}

/**
 * One-time migration mapping from legacy appearance settings to [ColourSource].
 *
 * Rules:
 * 1. If the new `colour_source` key is already stored with a valid value, use it.
 * 2. Else if legacy `track_colours` / `theme_engine_dynamic_artwork` was explicitly enabled -> [ColourSource.TRACK].
 * 3. Else if a non-default preset (`CLASSIC` or an accent swatch) was selected -> [ColourSource.THEME].
 * 4. Else -> [ColourSource.WALLPAPER].
 */
fun migrateColourSource(
    storedColourSource: String?,
    legacyDynamicArtworkEnabled: Boolean?,
    legacyColorTheme: String?,
): ColourSource {
    ColourSource.fromStoredValue(storedColourSource)?.let { return it }
    if (legacyDynamicArtworkEnabled == true) return ColourSource.TRACK
    val parsedLegacyTheme = ColorTheme.fromStoredValue(legacyColorTheme)
    if (parsedLegacyTheme != ColorTheme.WALLPAPER) return ColourSource.THEME
    return ColourSource.WALLPAPER
}

/**
 * Pure resolution descriptor returned by [resolveColourSchemeSource].
 */
enum class ResolvedSchemeKind {
    WALLPAPER,
    THEME,
    TRACK,
}

data class ResolvedColourSource<T>(
    val kind: ResolvedSchemeKind,
    val value: T,
    val amoled: Boolean,
)

/**
 * Pure colour-source resolver used by `VayuTheme`.
 *
 * - [ColourSource.WALLPAPER]: returns [wallpaperScheme].
 * - [ColourSource.THEME]: returns [presetScheme] (built from `selectedPreset`).
 * - [ColourSource.TRACK]: returns [trackScheme] when non-null; otherwise falls back to [wallpaperScheme].
 *
 * [amoled] always passes through unchanged so AMOLED black mode layers on top of any source.
 */
fun <T> resolveColourSchemeSource(
    colourSource: ColourSource,
    selectedPreset: ColorTheme,
    wallpaperScheme: T,
    presetScheme: T,
    trackScheme: T?,
    amoled: Boolean,
): ResolvedColourSource<T> = when (colourSource) {
    ColourSource.WALLPAPER -> ResolvedColourSource(
        kind = ResolvedSchemeKind.WALLPAPER,
        value = wallpaperScheme,
        amoled = amoled,
    )
    ColourSource.THEME -> ResolvedColourSource(
        kind = ResolvedSchemeKind.THEME,
        value = presetScheme,
        amoled = amoled,
    )
    ColourSource.TRACK -> if (trackScheme != null) {
        ResolvedColourSource(
            kind = ResolvedSchemeKind.TRACK,
            value = trackScheme,
            amoled = amoled,
        )
    } else {
        ResolvedColourSource(
            kind = ResolvedSchemeKind.WALLPAPER,
            value = wallpaperScheme,
            amoled = amoled,
        )
    }
}
