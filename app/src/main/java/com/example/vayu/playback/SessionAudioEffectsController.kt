package com.example.vayu.playback

import android.content.Context
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import com.example.vayu.core.model.BuiltInEqualizerPreset
import com.example.vayu.core.model.EqualizerBandSpec
import com.example.vayu.core.model.EqualizerDeviceCapabilities
import com.example.vayu.core.model.EqualizerMapper
import com.example.vayu.core.model.EqualizerSettingsState

/**
 * Manages system AudioEffects ([Equalizer], [BassBoost], [Virtualizer]) attached to ExoPlayer's
 * audio session. Coexists with [android.media.audiofx.LoudnessEnhancer] (distinct effect UUIDs)
 * by sharing only valid non-zero session IDs and releasing immediately when idle and closed.
 */
@OptIn(UnstableApi::class)
class SessionAudioEffectsController(
    context: Context,
) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    private var attachedSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var isUsingProbeSession: Boolean = false
    private var currentCapabilities: EqualizerDeviceCapabilities = EqualizerDeviceCapabilities()

    fun sync(
        playerSessionId: Int,
        settings: EqualizerSettingsState,
        isSheetOpen: Boolean,
    ): EqualizerDeviceCapabilities {
        val needsEffects = settings.enabled || isSheetOpen
        if (!needsEffects) {
            release()
            return currentCapabilities
        }

        val hasRealPlayerSession = playerSessionId != C.AUDIO_SESSION_ID_UNSET && playerSessionId > 0
        val targetSessionId: Int
        val targetIsProbe: Boolean

        if (hasRealPlayerSession) {
            targetSessionId = playerSessionId
            targetIsProbe = false
        } else {
            // Keep existing probe session while the sheet stays open and player has no audio session yet.
            if (isUsingProbeSession && equalizer != null && attachedSessionId > 0) {
                targetSessionId = attachedSessionId
                targetIsProbe = true
            } else {
                val generated = audioManager?.generateAudioSessionId() ?: AudioManager.ERROR
                if (generated == AudioManager.ERROR || generated <= 0) {
                    releaseEffectsOnly()
                    currentCapabilities = EqualizerDeviceCapabilities(
                        isAvailable = false,
                        unavailableMessage = UNAVAILABLE_MESSAGE,
                    )
                    return currentCapabilities
                }
                targetSessionId = generated
                targetIsProbe = true
            }
        }

        if (attachedSessionId != targetSessionId || isUsingProbeSession != targetIsProbe || equalizer == null) {
            val attached = attachToSession(targetSessionId, targetIsProbe)
            if (!attached) {
                return currentCapabilities
            }
        }

        applySettings(settings, targetIsProbe)
        return currentCapabilities
    }

    fun readBuiltInPresetLevels(presetIndex: Int): List<Int>? {
        val eq = equalizer ?: return null
        val capabilities = currentCapabilities
        if (!capabilities.isAvailable || presetIndex !in capabilities.builtInPresets.indices) {
            return null
        }
        return runCatching {
            if (!eq.hasControl()) return null
            eq.usePreset(presetIndex.toShort())
            List(capabilities.bands.size) { band ->
                eq.getBandLevel(band.toShort()).toInt()
            }
        }.getOrNull()
    }

    fun release() {
        releaseEffectsOnly()
    }

    private fun attachToSession(sessionId: Int, isProbe: Boolean): Boolean {
        releaseEffectsOnly()
        val eq = runCatching { Equalizer(0, sessionId) }.getOrNull()
        if (eq == null) {
            currentCapabilities = EqualizerDeviceCapabilities(
                isAvailable = false,
                unavailableMessage = UNAVAILABLE_MESSAGE,
            )
            return false
        }

        var pendingBb: BassBoost? = null
        var pendingVirt: Virtualizer? = null
        val parsedCapabilities = runCatching {
            val bandCount = eq.numberOfBands.toInt().coerceAtLeast(0)
            if (bandCount <= 0) {
                error("No equalizer bands reported")
            }
            val range = eq.bandLevelRange
            val rawMin = range.getOrNull(0)?.toInt() ?: -1500
            val rawMax = range.getOrNull(1)?.toInt() ?: 1500
            val minMb = minOf(rawMin, rawMax)
            val maxMb = maxOf(rawMin, rawMax)

            val bands = (0 until bandCount).map { idx ->
                val centerFreqHz = (eq.getCenterFreq(idx.toShort()) / 1000).coerceAtLeast(0)
                EqualizerBandSpec(
                    index = idx,
                    centerFreqHz = centerFreqHz,
                )
            }

            val presetCount = eq.numberOfPresets.toInt().coerceAtLeast(0)
            val presets = (0 until presetCount).map { idx ->
                val name = eq.getPresetName(idx.toShort())?.trim().orEmpty()
                    .ifBlank { "Preset ${idx + 1}" }
                BuiltInEqualizerPreset(index = idx, name = name)
            }

            val bb = runCatching { BassBoost(0, sessionId) }.getOrNull()
            pendingBb = bb
            val bbSupported = bb != null && runCatching { bb.strengthSupported }.getOrDefault(false)
            if (!bbSupported) {
                runCatching { bb?.release() }
                pendingBb = null
            }

            val virt = runCatching { Virtualizer(0, sessionId) }.getOrNull()
            pendingVirt = virt
            val virtSupported = virt != null && runCatching { virt.strengthSupported }.getOrDefault(false)
            if (!virtSupported) {
                runCatching { virt?.release() }
                pendingVirt = null
            }

            equalizer = eq
            bassBoost = if (bbSupported) bb else null
            virtualizer = if (virtSupported) virt else null
            pendingBb = null
            pendingVirt = null
            attachedSessionId = sessionId
            isUsingProbeSession = isProbe

            EqualizerDeviceCapabilities(
                isAvailable = true,
                isProbing = isProbe,
                unavailableMessage = null,
                bands = bands,
                minLevelMb = minMb,
                maxLevelMb = maxMb,
                builtInPresets = presets,
                bassBoostSupported = bbSupported,
                virtualizerSupported = virtSupported,
            )
        }.getOrNull()

        if (parsedCapabilities == null) {
            runCatching { pendingBb?.release() }
            runCatching { pendingVirt?.release() }
            runCatching { eq.release() }
            releaseEffectsOnly()
            currentCapabilities = EqualizerDeviceCapabilities(
                isAvailable = false,
                unavailableMessage = UNAVAILABLE_MESSAGE,
            )
            return false
        }

        currentCapabilities = parsedCapabilities
        return true
    }

    private fun applySettings(
        settings: EqualizerSettingsState,
        isProbe: Boolean,
    ) {
        val eq = equalizer ?: return
        val caps = currentCapabilities
        if (!caps.isAvailable) return

        val mappedBands = EqualizerMapper.mapSavedBandsToDevice(
            savedLevelsMb = settings.bandLevelsMb,
            bandCount = caps.bands.size,
            minMb = caps.minLevelMb,
            maxMb = caps.maxLevelMb,
        )

        val eqApplied = runCatching {
            if (!eq.hasControl()) {
                return@runCatching false
            }
            mappedBands.forEachIndexed { index, levelMb ->
                eq.setBandLevel(index.toShort(), levelMb.toShort())
            }
            val shouldEnable = settings.enabled && !isProbe
            val status = eq.setEnabled(shouldEnable)
            status == android.media.audiofx.AudioEffect.SUCCESS
        }.getOrDefault(false)

        if (!eqApplied && settings.enabled && !isProbe) {
            releaseEffectsOnly()
            currentCapabilities = caps.copy(
                isAvailable = false,
                unavailableMessage = UNAVAILABLE_MESSAGE,
            )
            return
        }

        bassBoost?.let { bb ->
            runCatching {
                val strength = EqualizerMapper.clampStrength(settings.bassBoostStrength)
                bb.setStrength(strength.toShort())
                bb.enabled = settings.enabled && !isProbe && strength > 0
            }
        }

        virtualizer?.let { virt ->
            runCatching {
                val strength = EqualizerMapper.clampStrength(settings.virtualizerStrength)
                virt.setStrength(strength.toShort())
                virt.enabled = settings.enabled && !isProbe && strength > 0
            }
        }
    }

    private fun releaseEffectsOnly() {
        runCatching {
            equalizer?.enabled = false
            equalizer?.release()
        }
        equalizer = null

        runCatching {
            bassBoost?.enabled = false
            bassBoost?.release()
        }
        bassBoost = null

        runCatching {
            virtualizer?.enabled = false
            virtualizer?.release()
        }
        virtualizer = null

        attachedSessionId = C.AUDIO_SESSION_ID_UNSET
        isUsingProbeSession = false
    }

    companion object {
        const val UNAVAILABLE_MESSAGE = "Equalizer unavailable on this device/output"
    }
}
