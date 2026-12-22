package com.example.vayu.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class VisualizerFeaturesTest {

    private val sampleRate = 44100
    private val fftSize = 1024
    private val binCount = fftSize / 2
    private val dtMs = 1000f / 60f

    @Test
    fun `silence produces all zeros and decays cleanly to rest`() {
        val features = VisualizerFeatures(maxBins = binCount)
        val silentSpec = FloatArray(binCount)

        repeat(30) {
            features.update(silentSpec, sampleRate, rmsEnergy = 0f, dtMs = dtMs)
            assertEquals(0f, features.kick, 0.0001f)
            assertEquals(0f, features.mids, 0.0001f)
            assertEquals(0f, features.treble, 0.0001f)
            assertEquals(0f, features.onset, 0.0001f)
            assertEquals(0f, features.kickOnset, 0.0001f)
            assertEquals(0f, features.brightness, 0.0001f)
            assertEquals(0f, features.loudness, 0.0001f)
        }

        // First energize with a loud burst, then feed silence past hold + decay
        val loudSpec = spectrumForSine(freqHz = 80f, amplitude = 0.8f)
        repeat(6) {
            features.update(loudSpec, sampleRate, rmsEnergy = 0.56f, dtMs = dtMs)
        }
        assertTrue("Expected kick > 0.4 before silence", features.kick > 0.4f)

        // Feed ~1.4 s of silence (well past 300 ms hold + decay tau)
        repeat(85) {
            features.update(silentSpec, sampleRate, rmsEnergy = 0f, dtMs = dtMs)
        }
        assertEquals(0f, features.kick, 0.01f)
        assertEquals(0f, features.mids, 0.01f)
        assertEquals(0f, features.treble, 0.01f)
        assertEquals(0f, features.onset, 0.01f)
        assertEquals(0f, features.kickOnset, 0.01f)
        assertEquals(0f, features.brightness, 0.01f)
        assertEquals(0f, features.loudness, 0.01f)
    }

    @Test
    fun `bass only input mainly raises kick and high frequency only mainly raises treble`() {
        val bassFeatures = VisualizerFeatures(maxBins = binCount)
        val bassSpec = spectrumForSine(freqHz = 80f, amplitude = 0.7f)
        repeat(12) {
            bassFeatures.update(bassSpec, sampleRate, rmsEnergy = 0.5f, dtMs = dtMs)
        }
        assertTrue("Bass kick should be strong, got ${bassFeatures.kick}", bassFeatures.kick > 0.6f)
        assertTrue(
            "Bass should dominate mids (${bassFeatures.mids}) and treble (${bassFeatures.treble})",
            bassFeatures.kick > bassFeatures.mids * 3f && bassFeatures.kick > bassFeatures.treble * 3f,
        )
        assertTrue("Bass brightness should stay dull/low, got ${bassFeatures.brightness}", bassFeatures.brightness < 0.25f)

        val trebleFeatures = VisualizerFeatures(maxBins = binCount)
        val trebleSpec = spectrumForSine(freqHz = 9000f, amplitude = 0.7f)
        repeat(12) {
            trebleFeatures.update(trebleSpec, sampleRate, rmsEnergy = 0.5f, dtMs = dtMs)
        }
        assertTrue("Treble should be strong, got ${trebleFeatures.treble}", trebleFeatures.treble > 0.6f)
        assertTrue(
            "Treble should dominate kick (${trebleFeatures.kick}) and mids (${trebleFeatures.mids})",
            trebleFeatures.treble > trebleFeatures.kick * 3f && trebleFeatures.treble > trebleFeatures.mids * 3f,
        )
        assertTrue("Treble brightness should be high, got ${trebleFeatures.brightness}", trebleFeatures.brightness > 0.75f)
    }

    @Test
    fun `sudden energy jump triggers onset once then refractory suppresses retriggering while steady tone triggers none`() {
        val features = VisualizerFeatures(maxBins = binCount)
        val quietSpec = spectrumForSine(freqHz = 1000f, amplitude = 0.1f)

        // Settle onto a steady quiet tone (consume initial silent->tone edge)
        repeat(20) {
            features.update(quietSpec, sampleRate, rmsEnergy = 0.07f, dtMs = dtMs)
        }
        assertTrue("Steady tone should settle onset near 0, got ${features.onset}", features.onset < 0.1f)

        // Continue steady tone and verify no false triggers
        var steadyPeakOnset = 0f
        repeat(25) {
            features.update(quietSpec, sampleRate, rmsEnergy = 0.07f, dtMs = dtMs)
            if (features.onset > steadyPeakOnset) steadyPeakOnset = features.onset
        }
        assertTrue("Steady tone must not trigger onset, got $steadyPeakOnset", steadyPeakOnset < 0.15f)

        // Sudden drum-like kick jump triggers both onset and kickOnset once
        val hitSpec = spectrumForSine(freqHz = 80f, amplitude = 0.9f)
        features.update(hitSpec, sampleRate, rmsEnergy = 0.63f, dtMs = dtMs)
        assertEquals("Sudden energy jump should trigger onset", 1f, features.onset, 0.001f)
        assertEquals("Sudden kick jump should trigger kickOnset", 1f, features.kickOnset, 0.001f)

        // Drop briefly and jump again within refractory window (~50 ms < 100 ms): must stay suppressed
        val midSpec = spectrumForSine(freqHz = 80f, amplitude = 0.05f)
        features.update(midSpec, sampleRate, rmsEnergy = 0.03f, dtMs = dtMs)
        features.update(midSpec, sampleRate, rmsEnergy = 0.03f, dtMs = dtMs)
        val afterDropOnset = features.onset
        features.update(hitSpec, sampleRate, rmsEnergy = 0.63f, dtMs = dtMs)
        assertTrue(
            "Refractory period should suppress retriggering (${features.onset} vs $afterDropOnset)",
            features.onset < afterDropOnset,
        )
    }

    @Test
    fun `loud input stays clamped within 0 to 1 and quiet input stays visible`() {
        val loudFeatures = VisualizerFeatures(maxBins = binCount)
        val extremeSpec = FloatArray(binCount) { if (it in 2..300) 20f else 0f }
        repeat(15) {
            loudFeatures.update(extremeSpec, sampleRate, rmsEnergy = 25f, dtMs = dtMs)
            assertTrue(loudFeatures.kick in 0f..1f)
            assertTrue(loudFeatures.mids in 0f..1f)
            assertTrue(loudFeatures.treble in 0f..1f)
            assertTrue(loudFeatures.onset in 0f..1f)
            assertTrue(loudFeatures.kickOnset in 0f..1f)
            assertTrue(loudFeatures.brightness in 0f..1f)
            assertTrue(loudFeatures.loudness in 0f..1f)
        }
        assertTrue("Soft limiter should keep loudness <= 1f", loudFeatures.loudness <= 1f)

        val quietFeatures = VisualizerFeatures(maxBins = binCount)
        val quietSpec = spectrumForSine(freqHz = 500f, amplitude = 0.04f)
        repeat(15) {
            quietFeatures.update(quietSpec, sampleRate, rmsEnergy = 0.028f, dtMs = dtMs)
        }
        assertTrue("Quiet input should still produce visible loudness, got ${quietFeatures.loudness}", quietFeatures.loudness > 0.25f)
        assertTrue("Quiet input should still produce visible mids, got ${quietFeatures.mids}", quietFeatures.mids > 0.25f)
    }

    @Test
    fun `reduced motion suppresses onsets and smooths more slowly`() {
        val normal = VisualizerFeatures(maxBins = binCount)
        val reduced = VisualizerFeatures(maxBins = binCount)
        val hitSpec = spectrumForSine(freqHz = 80f, amplitude = 0.9f)

        normal.update(hitSpec, sampleRate, rmsEnergy = 0.63f, dtMs = dtMs, reducedMotion = false)
        reduced.update(hitSpec, sampleRate, rmsEnergy = 0.63f, dtMs = dtMs, reducedMotion = true)

        assertEquals(1f, normal.onset, 0.001f)
        assertEquals(0f, reduced.onset, 0.001f)
        assertEquals(0f, reduced.kickOnset, 0.001f)
        assertTrue("Reduced motion should rise more slowly (${reduced.kick} < ${normal.kick})", reduced.kick < normal.kick)
    }

    private fun spectrumForSine(freqHz: Float, amplitude: Float): FloatArray {
        val real = FloatArray(fftSize) { i ->
            val hann = (0.5 * (1.0 - cos((2.0 * PI * i) / (fftSize - 1)))).toFloat()
            amplitude * sin((2.0 * PI * freqHz * i) / sampleRate).toFloat() * hann
        }
        val imag = FloatArray(fftSize)
        VisualizerAudioAnalyzer.fftRadix2(real, imag)
        val scale = 2f / fftSize.toFloat()
        return FloatArray(binCount) { bin ->
            hypot(real[bin].toDouble(), imag[bin].toDouble()).toFloat() * scale
        }
    }
}
