package com.example.vayu.playback

import android.os.Bundle
import com.example.vayu.BuildConfig
import com.example.vayu.core.model.EqualizerDeviceCapabilities
import com.example.vayu.core.model.SleepTimerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaybackAudioToolsBridge @Inject constructor() {

    private val _sleepTimerState = MutableStateFlow(SleepTimerState())
    val sleepTimerState: StateFlow<SleepTimerState> = _sleepTimerState.asStateFlow()

    private val _equalizerCapabilities = MutableStateFlow(EqualizerDeviceCapabilities())
    val equalizerCapabilities: StateFlow<EqualizerDeviceCapabilities> = _equalizerCapabilities.asStateFlow()

    private val _isEqualizerSheetOpen = MutableStateFlow(false)
    val isEqualizerSheetOpen: StateFlow<Boolean> = _isEqualizerSheetOpen.asStateFlow()

    private val _lastPlaybackError = MutableStateFlow<String?>(null)
    val lastPlaybackError: StateFlow<String?> = _lastPlaybackError.asStateFlow()

    fun recordPlaybackError(errorCodeName: String, timestampIso: String) {
        _lastPlaybackError.value = "$errorCodeName @ $timestampIso"
    }

    @Volatile
    private var readBuiltInPresetHandler: ((Int) -> List<Int>?)? = null

    @Volatile
    private var visualizerAnalyzer: VisualizerAudioAnalyzer? = null

    @Volatile
    private var visualizerTapToggle: ((Boolean) -> Unit)? = null

    @Volatile
    private var isVisualizerSurfaceActive: Boolean = false

    @Volatile
    private var isPlayerPlaying: Boolean = false

    fun updateSleepTimerState(state: SleepTimerState) {
        _sleepTimerState.value = state
    }

    fun updateEqualizerCapabilities(capabilities: EqualizerDeviceCapabilities) {
        _equalizerCapabilities.value = capabilities
    }

    fun setEqualizerSheetOpen(open: Boolean) {
        _isEqualizerSheetOpen.value = open
    }

    fun registerPresetReader(handler: ((Int) -> List<Int>?)?) {
        readBuiltInPresetHandler = handler
    }

    fun readBuiltInPresetLevels(presetIndex: Int): List<Int>? =
        readBuiltInPresetHandler?.invoke(presetIndex)

    fun registerVisualizerTap(
        analyzer: VisualizerAudioAnalyzer,
        setCollectionEnabled: (Boolean) -> Unit,
    ) {
        visualizerAnalyzer = analyzer
        visualizerTapToggle = setCollectionEnabled
        setCollectionEnabled(isVisualizerSurfaceActive && isPlayerPlaying)
    }

    fun unregisterVisualizerTap() {
        visualizerTapToggle?.invoke(false)
        visualizerTapToggle = null
        visualizerAnalyzer = null
    }

    fun setVisualizerSurfaceActive(active: Boolean) {
        isVisualizerSurfaceActive = active
        visualizerTapToggle?.invoke(active && isPlayerPlaying)
    }

    fun setVisualizerPlayerPlaying(playing: Boolean) {
        isPlayerPlaying = playing
        visualizerTapToggle?.invoke(isVisualizerSurfaceActive && playing)
    }

    fun sampleVisualizerFrame(
        outBands: FloatArray,
        outWaveform: FloatArray,
        isPlaying: Boolean,
    ) {
        sampleVisualizerFrame(
            outBands = outBands,
            outWaveform = outWaveform,
            outFeatures = null,
            isPlaying = isPlaying,
            dtMs = VisualizerFeatures.Config.DEFAULT_FRAME_DT_MS,
            reducedMotion = false,
        )
    }

    fun sampleVisualizerFrame(
        outBands: FloatArray,
        outWaveform: FloatArray,
        outFeatures: FloatArray?,
        isPlaying: Boolean,
        dtMs: Float,
        reducedMotion: Boolean,
    ) {
        val analyzer = visualizerAnalyzer
        if (analyzer == null || !isPlaying || !isVisualizerSurfaceActive) {
            outBands.fill(0f)
            outWaveform.fill(0f)
            outFeatures?.fill(0f)
            return
        }
        analyzer.sampleFrame(
            outBands = outBands,
            outWaveform = outWaveform,
            outFeatures = outFeatures,
            isPlaying = true,
            dtMs = dtMs,
            reducedMotion = reducedMotion,
        )
    }

    companion object {
        val ACTION_START_TIMED_SLEEP_TIMER = "${BuildConfig.APPLICATION_ID}.action.START_TIMED_SLEEP_TIMER"
        val ACTION_START_END_OF_TRACK_SLEEP_TIMER = "${BuildConfig.APPLICATION_ID}.action.START_END_OF_TRACK_SLEEP_TIMER"
        val ACTION_EXTEND_SLEEP_TIMER = "${BuildConfig.APPLICATION_ID}.action.EXTEND_SLEEP_TIMER"
        val ACTION_CANCEL_SLEEP_TIMER = "${BuildConfig.APPLICATION_ID}.action.CANCEL_SLEEP_TIMER"
        val ACTION_SET_SLEEP_TIMER_FADE = "${BuildConfig.APPLICATION_ID}.action.SET_SLEEP_TIMER_FADE"
        val ACTION_SYNC_EQUALIZER = "${BuildConfig.APPLICATION_ID}.action.SYNC_EQUALIZER"
        val ACTION_RESHUFFLE_QUEUE = "${BuildConfig.APPLICATION_ID}.action.RESHUFFLE_QUEUE"

        const val EXTRA_DURATION_MS = "duration_ms"
        const val EXTRA_ADD_MS = "add_ms"
        const val EXTRA_FADE_ENABLED = "fade_enabled"
        const val EXTRA_FADE_DURATION_SEC = "fade_duration_sec"

        fun timedTimerBundle(
            durationMs: Long,
            fadeEnabled: Boolean,
            fadeDurationSec: Int,
        ): Bundle = Bundle().apply {
            putLong(EXTRA_DURATION_MS, durationMs)
            putBoolean(EXTRA_FADE_ENABLED, fadeEnabled)
            putInt(EXTRA_FADE_DURATION_SEC, fadeDurationSec)
        }

        fun endOfTrackBundle(
            fadeEnabled: Boolean,
            fadeDurationSec: Int,
        ): Bundle = Bundle().apply {
            putBoolean(EXTRA_FADE_ENABLED, fadeEnabled)
            putInt(EXTRA_FADE_DURATION_SEC, fadeDurationSec)
        }

        fun extendTimerBundle(addMs: Long): Bundle = Bundle().apply {
            putLong(EXTRA_ADD_MS, addMs)
        }

        fun fadeBundle(
            fadeEnabled: Boolean,
            fadeDurationSec: Int,
        ): Bundle = Bundle().apply {
            putBoolean(EXTRA_FADE_ENABLED, fadeEnabled)
            putInt(EXTRA_FADE_DURATION_SEC, fadeDurationSec)
        }
    }
}
