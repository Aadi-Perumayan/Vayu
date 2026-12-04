package com.example.vayu.core.model

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class EqualizerBandSpec(
    val index: Int,
    val centerFreqHz: Int,
)

@Immutable
data class BuiltInEqualizerPreset(
    val index: Int,
    val name: String,
)

@Immutable
data class EqualizerCustomPreset(
    val id: String,
    val name: String,
    val bandLevelsMb: List<Int>,
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
)

enum class EqualizerPresetType {
    FLAT,
    BUILT_IN,
    CUSTOM_UNSAVED,
    SAVED_CUSTOM,
}

@Immutable
data class EqualizerPresetSelection(
    val type: EqualizerPresetType = EqualizerPresetType.FLAT,
    val builtInIndex: Int? = null,
    val savedCustomId: String? = null,
)

@Immutable
data class EqualizerSettingsState(
    val enabled: Boolean = false,
    val bandLevelsMb: List<Int> = emptyList(),
    val presetSelection: EqualizerPresetSelection = EqualizerPresetSelection(),
    val customPresets: List<EqualizerCustomPreset> = emptyList(),
    val bassBoostStrength: Int = 0,
    val virtualizerStrength: Int = 0,
)

@Immutable
data class EqualizerDeviceCapabilities(
    val isAvailable: Boolean = false,
    val isProbing: Boolean = false,
    val unavailableMessage: String? = null,
    val bands: List<EqualizerBandSpec> = emptyList(),
    val minLevelMb: Int = -1500,
    val maxLevelMb: Int = 1500,
    val builtInPresets: List<BuiltInEqualizerPreset> = emptyList(),
    val bassBoostSupported: Boolean = false,
    val virtualizerSupported: Boolean = false,
)

object EqualizerMapper {
    const val MIN_STRENGTH = 0
    const val MAX_STRENGTH = 1000

    fun clampBandLevel(levelMb: Int, minMb: Int, maxMb: Int): Int {
        val low = minOf(minMb, maxMb)
        val high = maxOf(minMb, maxMb)
        return levelMb.coerceIn(low, high)
    }

    fun mapSavedBandsToDevice(
        savedLevelsMb: List<Int>,
        bandCount: Int,
        minMb: Int,
        maxMb: Int,
    ): List<Int> {
        if (bandCount <= 0) return emptyList()
        val zeroClamped = clampBandLevel(0, minMb, maxMb)
        return List(bandCount) { idx ->
            val raw = savedLevelsMb.getOrNull(idx) ?: zeroClamped
            clampBandLevel(raw, minMb, maxMb)
        }
    }

    fun clampStrength(strength: Int): Int = strength.coerceIn(MIN_STRENGTH, MAX_STRENGTH)

    fun formatFrequencyHz(freqHz: Int): String {
        val safe = freqHz.coerceAtLeast(0)
        return if (safe >= 1000) {
            val khz = safe / 1000.0
            val roundedTenth = (khz * 10.0).roundToInt() / 10.0
            if (abs(roundedTenth - roundedTenth.roundToInt()) < 0.05) {
                "${roundedTenth.roundToInt()} kHz"
            } else {
                String.format(Locale.US, "%.1f kHz", roundedTenth)
            }
        } else {
            "$safe Hz"
        }
    }

    fun formatMillibelsAsDb(millibels: Int): String {
        val db = millibels / 100.0
        val roundedTenth = (db * 10.0).roundToInt() / 10.0
        if (abs(roundedTenth) < 0.05) return "0 dB"
        val sign = if (roundedTenth > 0) "+" else "-"
        val absVal = abs(roundedTenth)
        return if (abs(absVal - absVal.roundToInt()) < 0.05) {
            "$sign${absVal.roundToInt()} dB"
        } else {
            String.format(Locale.US, "%s%.1f dB", sign, absVal)
        }
    }

    fun encodeBandLevels(levels: List<Int>): String =
        levels.joinToString(",")

    fun decodeBandLevels(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",")
            .mapNotNull { token -> token.trim().toIntOrNull() }
    }

    fun encodeCustomPresets(presets: List<EqualizerCustomPreset>): String {
        val array = JSONArray()
        presets.forEach { preset ->
            val obj = JSONObject().apply {
                put("id", preset.id)
                put("name", preset.name)
                put("bands", JSONArray(preset.bandLevelsMb))
                put("bass", preset.bassBoostStrength)
                put("virt", preset.virtualizerStrength)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun decodeCustomPresets(raw: String?): List<EqualizerCustomPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val name = obj.optString("name").trim()
                    if (id.isEmpty() || name.isEmpty()) continue
                    val bandsJson = obj.optJSONArray("bands")
                    val bands = if (bandsJson != null) {
                        buildList(bandsJson.length()) {
                            for (b in 0 until bandsJson.length()) {
                                add(bandsJson.optInt(b, 0))
                            }
                        }
                    } else {
                        emptyList()
                    }
                    add(
                        EqualizerCustomPreset(
                            id = id,
                            name = name,
                            bandLevelsMb = bands,
                            bassBoostStrength = clampStrength(obj.optInt("bass", 0)),
                            virtualizerStrength = clampStrength(obj.optInt("virt", 0)),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
