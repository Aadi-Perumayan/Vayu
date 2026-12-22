package com.example.vayu.core.model

/**
 * Single source of truth for where Vayu's colour scheme comes from.
 *
 * - [WALLPAPER]: system dynamic (Material You) colour scheme (or Classic when [ColorTheme.CLASSIC] is selected).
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
    TRACK(
        storedValue = "TRACK",
        displayName = "Track colours",
        description = "Adapts to the current song's cover artwork",
    );

    companion object {
        val DEFAULT: ColourSource = WALLPAPER

        fun fromStoredValue(raw: String?): ColourSource? {
            if (raw.isNullOrBlank()) return null
            return when (raw.trim().uppercase()) {
                WALLPAPER.storedValue -> WALLPAPER
                TRACK.storedValue -> TRACK
                else -> WALLPAPER
            }
        }
    }
}

/**
 * One-time migration mapping from legacy appearance settings to [ColourSource].
 *
 * Rules:
 * 1. If the new `colour_source` key is already stored with a valid value, use it
 *    (removed/unknown values such as `THEME` map to [ColourSource.WALLPAPER]).
 * 2. Else if legacy `track_colours` / `theme_engine_dynamic_artwork` was explicitly enabled -> [ColourSource.TRACK].
 * 3. Else -> [ColourSource.WALLPAPER].
 */
fun migrateColourSource(
    storedColourSource: String?,
    legacyDynamicArtworkEnabled: Boolean?,
    @Suppress("UNUSED_PARAMETER") legacyColorTheme: String? = null,
): ColourSource {
    ColourSource.fromStoredValue(storedColourSource)?.let { return it }
    if (legacyDynamicArtworkEnabled == true) return ColourSource.TRACK
    return ColourSource.WALLPAPER
}

/**
 * Pure resolution descriptor returned by [resolveColourSchemeSource].
 */
enum class ResolvedSchemeKind {
    WALLPAPER,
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
 * - [ColourSource.TRACK]: returns [trackScheme] when non-null; otherwise falls back to [wallpaperScheme].
 *
 * [amoled] always passes through unchanged so AMOLED black mode layers on top of any source.
 */
fun <T> resolveColourSchemeSource(
    colourSource: ColourSource,
    wallpaperScheme: T,
    trackScheme: T?,
    amoled: Boolean,
): ResolvedColourSource<T> = when (colourSource) {
    ColourSource.WALLPAPER -> ResolvedColourSource(
        kind = ResolvedSchemeKind.WALLPAPER,
        value = wallpaperScheme,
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
