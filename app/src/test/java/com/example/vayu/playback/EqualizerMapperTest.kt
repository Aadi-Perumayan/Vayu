package com.example.vayu.playback

import com.example.vayu.core.model.EqualizerCustomPreset
import com.example.vayu.core.model.EqualizerMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EqualizerMapperTest {

    @Test
    fun bandLevelMapping_clampsAndPadsAcrossDifferentDeviceBandCounts() {
        val saved = listOf(-2000, -300, 450, 2500)
        // Device with 5 bands and range -1500..+1500
        val mapped5 = EqualizerMapper.mapSavedBandsToDevice(
            savedLevelsMb = saved,
            bandCount = 5,
            minMb = -1500,
            maxMb = 1500,
        )
        assertEquals(listOf(-1500, -300, 450, 1500, 0), mapped5)

        // Device with 3 bands truncates cleanly
        val mapped3 = EqualizerMapper.mapSavedBandsToDevice(
            savedLevelsMb = saved,
            bandCount = 3,
            minMb = -1200,
            maxMb = 1200,
        )
        assertEquals(listOf(-1200, -300, 450), mapped3)

        // Reversed min/max bounds still clamp safely
        assertEquals(500, EqualizerMapper.clampBandLevel(500, minMb = 1000, maxMb = -1000))
    }

    @Test
    fun formatFrequencyAndDb_formatDeviceLabelsCleanly() {
        assertEquals("60 Hz", EqualizerMapper.formatFrequencyHz(60))
        assertEquals("910 Hz", EqualizerMapper.formatFrequencyHz(910))
        assertEquals("1 kHz", EqualizerMapper.formatFrequencyHz(1_000))
        assertEquals("3.6 kHz", EqualizerMapper.formatFrequencyHz(3_600))
        assertEquals("14 kHz", EqualizerMapper.formatFrequencyHz(14_000))

        assertEquals("0 dB", EqualizerMapper.formatMillibelsAsDb(0))
        assertEquals("+3 dB", EqualizerMapper.formatMillibelsAsDb(300))
        assertEquals("+3.5 dB", EqualizerMapper.formatMillibelsAsDb(350))
        assertEquals("-15 dB", EqualizerMapper.formatMillibelsAsDb(-1500))
        assertEquals("-4.5 dB", EqualizerMapper.formatMillibelsAsDb(-450))
    }

    @Test
    fun customPresetsAndBandLevels_roundTripThroughCodec() {
        val levels = listOf(-400, 0, 250, 600, -150)
        val decodedLevels = EqualizerMapper.decodeBandLevels(EqualizerMapper.encodeBandLevels(levels))
        assertEquals(levels, decodedLevels)

        val presets = listOf(
            EqualizerCustomPreset(
                id = "p1",
                name = "Late Night",
                bandLevelsMb = listOf(-300, -100, 0, 200, 300),
                bassBoostStrength = 400,
                virtualizerStrength = 250,
            ),
            EqualizerCustomPreset(
                id = "p2",
                name = "IEM Warmth",
                bandLevelsMb = listOf(200, 150, 0, -100, 100),
                bassBoostStrength = 1200, // clamped to 1000 on decode
                virtualizerStrength = -50, // clamped to 0 on decode
            ),
        )

        val encoded = EqualizerMapper.encodeCustomPresets(presets)
        val decoded = EqualizerMapper.decodeCustomPresets(encoded)
        assertEquals(2, decoded.size)
        assertEquals("Late Night", decoded[0].name)
        assertEquals(listOf(-300, -100, 0, 200, 300), decoded[0].bandLevelsMb)
        assertEquals(400, decoded[0].bassBoostStrength)
        assertEquals(250, decoded[0].virtualizerStrength)

        assertEquals(1000, decoded[1].bassBoostStrength)
        assertEquals(0, decoded[1].virtualizerStrength)

        assertTrue(EqualizerMapper.decodeCustomPresets("not-json").isEmpty())
    }
}
