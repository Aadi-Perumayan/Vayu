package com.example.vayu.widget

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.vayu.core.model.ColorTheme
import com.example.vayu.core.model.CoverShape
import com.example.vayu.core.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

private val Context.widgetStateDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vayu_widget_state",
)

data class WidgetDisplayState(
    val trackId: Long? = null,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val isPlaying: Boolean = false,
    val rawCoverPath: String? = null,
    val maskedCoverPath: String? = null,
    val coverColorArgb: Int? = null,
    val coverIsNeutral: Boolean = true,
    val colorTheme: ColorTheme = ColorTheme.DEFAULT,
    val coverShape: CoverShape = CoverShape.DEFAULT,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoledBlack: Boolean = false,
    val isDark: Boolean = false,
    val hasCover: Boolean = false,
    val progressPercent: Int? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val lastPlayedTrackId: Long? = null,
) {
    fun toSignature(): WidgetUpdateSignature = WidgetUpdateSignature(
        trackId = trackId,
        isPlaying = isPlaying,
        colorTheme = colorTheme.storedValue,
        coverShape = coverShape.storedValue,
        themeMode = themeMode.name,
        amoledBlack = amoledBlack,
        isDark = isDark,
        hasCover = hasCover,
        progressPercent = progressPercent,
        elapsedSeconds = WidgetProgressLogic.elapsedSecondBucket(
            positionMs = positionMs,
            durationMs = durationMs,
            hasTrack = trackId != null,
        ),
    )

    fun writeToPreferences(prefs: MutablePreferences) {
        if (trackId != null) prefs[Keys.TRACK_ID] = trackId else prefs.remove(Keys.TRACK_ID)
        if (title != null) prefs[Keys.TITLE] = title else prefs.remove(Keys.TITLE)
        if (artist != null) prefs[Keys.ARTIST] = artist else prefs.remove(Keys.ARTIST)
        if (album != null) prefs[Keys.ALBUM] = album else prefs.remove(Keys.ALBUM)
        prefs[Keys.IS_PLAYING] = isPlaying
        if (rawCoverPath != null) prefs[Keys.RAW_COVER_PATH] = rawCoverPath else prefs.remove(Keys.RAW_COVER_PATH)
        if (maskedCoverPath != null) prefs[Keys.MASKED_COVER_PATH] = maskedCoverPath else prefs.remove(Keys.MASKED_COVER_PATH)
        if (coverColorArgb != null) prefs[Keys.COVER_COLOR_ARGB] = coverColorArgb else prefs.remove(Keys.COVER_COLOR_ARGB)
        prefs[Keys.COVER_IS_NEUTRAL] = coverIsNeutral
        prefs[Keys.COLOR_THEME] = colorTheme.storedValue
        prefs[Keys.COVER_SHAPE] = coverShape.storedValue
        prefs[Keys.THEME_MODE] = themeMode.name
        prefs[Keys.AMOLED_BLACK] = amoledBlack
        prefs[Keys.IS_DARK] = isDark
        prefs[Keys.HAS_COVER] = hasCover
        if (progressPercent != null) prefs[Keys.PROGRESS_PERCENT] = progressPercent else prefs.remove(Keys.PROGRESS_PERCENT)
        prefs[Keys.POSITION_MS] = positionMs
        prefs[Keys.DURATION_MS] = durationMs
        if (lastPlayedTrackId != null) prefs[Keys.LAST_PLAYED_TRACK_ID] = lastPlayedTrackId else prefs.remove(Keys.LAST_PLAYED_TRACK_ID)
    }

    private object Keys {
        val TRACK_ID = longPreferencesKey("track_id")
        val TITLE = stringPreferencesKey("title")
        val ARTIST = stringPreferencesKey("artist")
        val ALBUM = stringPreferencesKey("album")
        val IS_PLAYING = booleanPreferencesKey("is_playing")
        val RAW_COVER_PATH = stringPreferencesKey("raw_cover_path")
        val MASKED_COVER_PATH = stringPreferencesKey("masked_cover_path")
        val COVER_COLOR_ARGB = intPreferencesKey("cover_color_argb")
        val COVER_IS_NEUTRAL = booleanPreferencesKey("cover_is_neutral")
        val COLOR_THEME = stringPreferencesKey("color_theme")
        val COVER_SHAPE = stringPreferencesKey("cover_shape")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val IS_DARK = booleanPreferencesKey("is_dark")
        val HAS_COVER = booleanPreferencesKey("has_cover")
        val PROGRESS_PERCENT = intPreferencesKey("progress_percent")
        val POSITION_MS = longPreferencesKey("position_ms")
        val DURATION_MS = longPreferencesKey("duration_ms")
        val LAST_PLAYED_TRACK_ID = longPreferencesKey("last_played_track_id")
    }

    companion object {
        fun fromPreferences(prefs: Preferences): WidgetDisplayState = WidgetDisplayState(
            trackId = prefs[Keys.TRACK_ID],
            title = prefs[Keys.TITLE],
            artist = prefs[Keys.ARTIST],
            album = prefs[Keys.ALBUM],
            isPlaying = prefs[Keys.IS_PLAYING] ?: false,
            rawCoverPath = prefs[Keys.RAW_COVER_PATH],
            maskedCoverPath = prefs[Keys.MASKED_COVER_PATH],
            coverColorArgb = prefs[Keys.COVER_COLOR_ARGB],
            coverIsNeutral = prefs[Keys.COVER_IS_NEUTRAL] ?: true,
            colorTheme = ColorTheme.fromStoredValue(prefs[Keys.COLOR_THEME]),
            coverShape = CoverShape.fromStoredValue(prefs[Keys.COVER_SHAPE]),
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: ThemeMode.SYSTEM,
            amoledBlack = prefs[Keys.AMOLED_BLACK] ?: false,
            isDark = prefs[Keys.IS_DARK] ?: false,
            hasCover = prefs[Keys.HAS_COVER] ?: false,
            progressPercent = prefs[Keys.PROGRESS_PERCENT],
            positionMs = prefs[Keys.POSITION_MS] ?: 0L,
            durationMs = prefs[Keys.DURATION_MS] ?: 0L,
            lastPlayedTrackId = prefs[Keys.LAST_PLAYED_TRACK_ID],
        )
    }
}

@Singleton
class WidgetStateStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    suspend fun read(): WidgetDisplayState {
        val prefs = context.widgetStateDataStore.data.first()
        return WidgetDisplayState.fromPreferences(prefs)
    }

    suspend fun write(state: WidgetDisplayState) {
        context.widgetStateDataStore.edit { prefs ->
            state.writeToPreferences(prefs)
        }
    }
}
