package com.example.vayu.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class VisualizerAudioAnalyzerTest {

    @Test
    fun `16-bit and float pcm mono mixing averages channels and clamps`() {
        val pcm16 = shortArrayOf(16384, -16384, Short.MAX_VALUE, Short.MAX_VALUE)
        assertEquals(0f, VisualizerAudioAnalyzer.mix16BitPcmFrameToMono(pcm16, 0, 2), 0.001f)
        assertEquals(1f, VisualizerAudioAnalyzer.mix16BitPcmFrameToMono(pcm16, 2, 2), 0.001f)

        val pcmFloat = floatArrayOf(0.5f, 0.3f, 2.0f, 1.5f, Float.NaN, 0.4f)
        assertEquals(0.4f, VisualizerAudioAnalyzer.mixFloatPcmFrameToMono(pcmFloat, 0, 2), 0.001f)
        assertEquals(1f, VisualizerAudioAnalyzer.mixFloatPcmFrameToMono(pcmFloat, 2, 2), 0.001f)
        assertEquals(0.2f, VisualizerAudioAnalyzer.mixFloatPcmFrameToMono(pcmFloat, 4, 2), 0.001f)
    }

    @Test
    fun `ring buffer delayed read handles wrap-around and empty state`() {
        val analyzer = VisualizerAudioAnalyzer(ringCapacity = 64)
        val out = FloatArray(8)
        assertFalse(analyzer.readDelayedWindow(out, delayMs = 0))
        assertTrue(out.all { it == 0f })

        analyzer.setSampleRate(1000) // 10 ms = 10 samples
        for (i in 1..80) {
            analyzer.writeMonoSample((i / 100f).coerceIn(-1f, 1f))
        }
        assertTrue(analyzer.readDelayedWindow(out, delayMs = 10))
        // totalWritten = 80, delay = 10 -> endIndex = 70 -> samples 63..70
        assertEquals(0.63f, out[0], 0.001f)
        assertEquals(0.70f, out[7], 0.001f)
    }

    @Test
    fun `fft and band mapping isolates low mid and high sine frequencies`() {
        val sampleRate = 44100
        val bandsLow = computeBandsForSine(freqHz = 80f, sampleRate = sampleRate)
        assertEquals(0, bandsLow.indices.maxBy { bandsLow[it] })

        val bandsMid = computeBandsForSine(freqHz = 1000f, sampleRate = sampleRate)
        assertEquals(2, bandsMid.indices.maxBy { bandsMid[it] })

        val bandsHigh = computeBandsForSine(freqHz = 8000f, sampleRate = sampleRate)
        assertEquals(4, bandsHigh.indices.maxBy { bandsHigh[it] })
    }

    @Test
    fun `normalization peak rises quickly and decays slowly with floor`() {
        val risen = VisualizerAudioAnalyzer.updateRunningPeak(currentPeak = 0.2f, frameMax = 1.0f)
        assertTrue(risen > 0.2f && risen < 1.0f)

        val decayed = VisualizerAudioAnalyzer.updateRunningPeak(currentPeak = 0.5f, frameMax = 0.1f)
        assertTrue(decayed < 0.5f && decayed > 0.45f)

        val floored = VisualizerAudioAnalyzer.updateRunningPeak(currentPeak = 0.01f, frameMax = 0.0f)
        assertEquals(VisualizerAudioAnalyzer.MIN_PEAK_FLOOR, floored, 0.0001f)
    }

    @Test
    fun `smoothing uses faster attack than release`() {
        val attacked = VisualizerAudioAnalyzer.smoothBand(current = 0f, target = 1f)
        val released = VisualizerAudioAnalyzer.smoothBand(current = 1f, target = 0f)
        val attackDelta = attacked - 0f
        val releaseDelta = 1f - released
        assertTrue(attackDelta > releaseDelta)
    }

    private fun computeBandsForSine(freqHz: Float, sampleRate: Int): FloatArray {
        val n = VisualizerAudioAnalyzer.FFT_SIZE
        val real = FloatArray(n) { i ->
            val hann = (0.5 * (1.0 - kotlin.math.cos((2.0 * PI * i) / (n - 1)))).toFloat()
            sin((2.0 * PI * freqHz * i) / sampleRate).toFloat() * hann
        }
        val imag = FloatArray(n)
        VisualizerAudioAnalyzer.fftRadix2(real, imag)
        val out = FloatArray(VisualizerAudioAnalyzer.BAND_COUNT)
        VisualizerAudioAnalyzer.computeBandMagnitudes(real, imag, sampleRate, out)
        return out
    }
}
