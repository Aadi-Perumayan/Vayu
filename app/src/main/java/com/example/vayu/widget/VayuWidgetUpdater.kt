package com.example.vayu.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration
import androidx.core.net.toUri
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import com.example.vayu.core.model.AudioFormat
import com.example.vayu.core.model.Track
import com.example.vayu.data.repository.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VayuWidgetUpdater @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val stateStore: WidgetStateStore,
    private val coverCache: WidgetCoverCache,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private var appearanceObserverStarted = false
    private var playbackUpdateJob: Job? = null

    @OptIn(FlowPreview::class)
    fun startObservingAppearance() {
        if (appearanceObserverStarted) return
        appearanceObserverStarted = true
        scope.launch {
            combine(
                preferencesRepository.colorTheme,
                preferencesRepository.coverShape,
                preferencesRepository.themeMode,
                preferencesRepository.amoledBlack,
            ) { colorTheme, coverShape, themeMode, amoledBlack ->
                listOf(colorTheme.storedValue, coverShape.storedValue, themeMode.name, amoledBlack.toString())
            }
                .distinctUntilChanged()
                .debounce(APPEARANCE_DEBOUNCE_MS)
                .collect {
                    onAppearanceChanged()
                }
        }
    }

    fun onPlaybackStateChanged(
        track: Track?,
        isPlaying: Boolean,
        positionMs: Long = 0L,
        durationMs: Long = 0L,
    ) {
        playbackUpdateJob?.cancel()
        playbackUpdateJob = scope.launch {
            delay(PLAYBACK_UPDATE_DEBOUNCE_MS)
            updateInternal(
                trackOverride = track,
                hasTrackOverride = true,
                isPlayingOverride = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
            )
        }
    }

    suspend fun refreshFromPlayback(
        track: Track?,
        isPlaying: Boolean,
        positionMs: Long = 0L,
        durationMs: Long = 0L,
    ) {
        updateInternal(
            trackOverride = track,
            hasTrackOverride = true,
            isPlayingOverride = isPlaying,
            positionMs = positionMs,
            durationMs = durationMs,
        )
    }

    fun onProgressTick(positionMs: Long, durationMs: Long) {
        scope.launch {
            val manager = GlanceAppWidgetManager(context)
            val vayuIds = runCatching { manager.getGlanceIds(VayuWidget::class.java) }.getOrDefault(emptyList())
            val coverIds = runCatching { manager.getGlanceIds(VayuCoverWidget::class.java) }.getOrDefault(emptyList())
            if (vayuIds.isEmpty() && coverIds.isEmpty()) return@launch

            mutex.withLock {
                val prev = stateStore.read()
                val safeDur = durationMs.takeIf { it > 0L } ?: prev.durationMs
                val nextPercent = WidgetProgressLogic.progressBucketPercent(
                    WidgetProgressLogic.computeProgressFraction(
                        positionMs = positionMs,
                        durationMs = safeDur,
                        hasTrack = prev.trackId != null,
                    ),
                )
                val next = prev.copy(
                    progressPercent = nextPercent,
                    positionMs = positionMs.coerceAtLeast(0L),
                    durationMs = safeDur,
                )
                if (!WidgetUpdateLogic.shouldUpdate(prev.toSignature(), next.toSignature())) {
                    return@withLock
                }
                var updatedAny = false
                val vayuWidget = VayuWidget()
                for (id in vayuIds) {
                    val ok = runCatching {
                        updateAppWidgetState(context, id) { prefs ->
                            next.writeToPreferences(prefs)
                        }
                        vayuWidget.update(context, id)
                    }.isSuccess
                    if (ok) updatedAny = true
                }
                val coverWidget = VayuCoverWidget()
                for (id in coverIds) {
                    val ok = runCatching {
                        updateAppWidgetState(context, id) { prefs ->
                            next.writeToPreferences(prefs)
                        }
                        coverWidget.update(context, id)
                    }.isSuccess
                    if (ok) updatedAny = true
                }
                if (updatedAny) {
                    stateStore.write(next)
                }
            }
        }
    }

    suspend fun hasAnyWidgetInstances(): Boolean {
        val manager = GlanceAppWidgetManager(context)
        val vayuIds = runCatching { manager.getGlanceIds(VayuWidget::class.java) }.getOrDefault(emptyList())
        if (vayuIds.isNotEmpty()) return true
        val coverIds = runCatching { manager.getGlanceIds(VayuCoverWidget::class.java) }.getOrDefault(emptyList())
        return coverIds.isNotEmpty()
    }

    fun onServiceStopped() {
        scope.launch {
            updateInternal(
                trackOverride = null,
                hasTrackOverride = false,
                isPlayingOverride = false,
            )
        }
    }

    private suspend fun onAppearanceChanged() {
        updateInternal(
            trackOverride = null,
            hasTrackOverride = false,
            isPlayingOverride = null,
        )
    }

    private suspend fun updateInternal(
        trackOverride: Track?,
        hasTrackOverride: Boolean,
        isPlayingOverride: Boolean?,
        positionMs: Long = 0L,
        durationMs: Long = 0L,
    ) {
        val manager = GlanceAppWidgetManager(context)
        val vayuIds = runCatching { manager.getGlanceIds(VayuWidget::class.java) }.getOrDefault(emptyList())
        val coverIds = runCatching { manager.getGlanceIds(VayuCoverWidget::class.java) }.getOrDefault(emptyList())
        if (vayuIds.isEmpty() && coverIds.isEmpty()) return

        mutex.withLock {
            val prev = stateStore.read()
            val colorTheme = preferencesRepository.colorTheme.first()
            val coverShape = preferencesRepository.coverShape.first()
            val themeMode = preferencesRepository.themeMode.first()
            val amoledBlack = preferencesRepository.amoledBlack.first()
            val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            val isDark = when (themeMode) {
                com.example.vayu.core.model.ThemeMode.LIGHT -> false
                com.example.vayu.core.model.ThemeMode.DARK -> true
                com.example.vayu.core.model.ThemeMode.SYSTEM -> systemDark
            }

            val targetTrackId = if (hasTrackOverride) trackOverride?.mediaStoreId else prev.trackId
            val targetTitle = if (hasTrackOverride) trackOverride?.title else prev.title
            val targetArtist = if (hasTrackOverride) trackOverride?.artist else prev.artist
            val targetAlbum = if (hasTrackOverride) trackOverride?.album else prev.album
            val targetIsPlaying = isPlayingOverride ?: prev.isPlaying
            val targetLastPlayedTrackId = targetTrackId ?: prev.lastPlayedTrackId

            val preparedCover = if (hasTrackOverride && trackOverride != null) {
                coverCache.prepareCover(
                    trackId = trackOverride.mediaStoreId,
                    albumArtUri = trackOverride.albumArtUri?.let { runCatching { it.toUri() }.getOrNull() },
                    trackContentUri = runCatching { trackOverride.contentUri.toUri() }.getOrNull(),
                    format = trackOverride.format,
                    coverShape = coverShape,
                    cachedTrackId = prev.trackId,
                    cachedCoverColorArgb = prev.coverColorArgb,
                    cachedCoverIsNeutral = prev.coverIsNeutral,
                    cachedHasCover = prev.hasCover,
                )
            } else if (hasTrackOverride && trackOverride == null) {
                coverCache.prepareCover(
                    trackId = null,
                    albumArtUri = null,
                    trackContentUri = null,
                    format = AudioFormat.MP3,
                    coverShape = coverShape,
                    cachedTrackId = prev.trackId,
                    cachedCoverColorArgb = prev.coverColorArgb,
                    cachedCoverIsNeutral = prev.coverIsNeutral,
                    cachedHasCover = prev.hasCover,
                )
            } else if (prev.coverShape != coverShape || prev.maskedCoverPath.isNullOrBlank()) {
                coverCache.prepareCover(
                    trackId = prev.trackId,
                    albumArtUri = null,
                    trackContentUri = null,
                    format = AudioFormat.MP3,
                    coverShape = coverShape,
                    cachedTrackId = prev.trackId,
                    cachedCoverColorArgb = prev.coverColorArgb,
                    cachedCoverIsNeutral = prev.coverIsNeutral,
                    cachedHasCover = prev.hasCover,
                )
            } else {
                PreparedWidgetCover(
                    rawCoverPath = prev.rawCoverPath,
                    maskedCoverPath = prev.maskedCoverPath,
                    coverColorArgb = prev.coverColorArgb,
                    coverIsNeutral = prev.coverIsNeutral,
                    hasCover = prev.hasCover,
                )
            }

            val targetDurationMs = if (hasTrackOverride) {
                durationMs.takeIf { it > 0L } ?: (trackOverride?.durationMs ?: 0L)
            } else {
                prev.durationMs
            }
            val targetPositionMs = if (hasTrackOverride) {
                positionMs.coerceAtLeast(0L)
            } else {
                prev.positionMs
            }
            val targetProgressPercent = if (hasTrackOverride) {
                WidgetProgressLogic.progressBucketPercent(
                    WidgetProgressLogic.computeProgressFraction(
                        positionMs = targetPositionMs,
                        durationMs = targetDurationMs,
                        hasTrack = targetTrackId != null,
                    ),
                )
            } else {
                prev.progressPercent
            }

            val next = WidgetDisplayState(
                trackId = targetTrackId,
                title = targetTitle,
                artist = targetArtist,
                album = targetAlbum,
                isPlaying = targetIsPlaying,
                rawCoverPath = preparedCover.rawCoverPath,
                maskedCoverPath = preparedCover.maskedCoverPath,
                coverColorArgb = preparedCover.coverColorArgb,
                coverIsNeutral = preparedCover.coverIsNeutral,
                colorTheme = colorTheme,
                coverShape = coverShape,
                themeMode = themeMode,
                amoledBlack = amoledBlack,
                isDark = isDark,
                hasCover = preparedCover.hasCover,
                progressPercent = targetProgressPercent,
                positionMs = targetPositionMs,
                durationMs = targetDurationMs,
                lastPlayedTrackId = targetLastPlayedTrackId,
            )

            if (!WidgetUpdateLogic.shouldUpdate(prev.toSignature(), next.toSignature())) {
                return
            }

            var updatedAny = false
            val vayuWidget = VayuWidget()
            for (id in vayuIds) {
                val ok = runCatching {
                    updateAppWidgetState(context, id) { prefs ->
                        next.writeToPreferences(prefs)
                    }
                    vayuWidget.update(context, id)
                }.isSuccess
                if (ok) updatedAny = true
            }
            val coverWidget = VayuCoverWidget()
            for (id in coverIds) {
                val ok = runCatching {
                    updateAppWidgetState(context, id) { prefs ->
                        next.writeToPreferences(prefs)
                    }
                    coverWidget.update(context, id)
                }.isSuccess
                if (ok) updatedAny = true
            }
            if (updatedAny) {
                stateStore.write(next)
            }
        }
    }

    companion object {
        private const val APPEARANCE_DEBOUNCE_MS: Long = 200L
        private const val PLAYBACK_UPDATE_DEBOUNCE_MS: Long = 300L
    }
}
