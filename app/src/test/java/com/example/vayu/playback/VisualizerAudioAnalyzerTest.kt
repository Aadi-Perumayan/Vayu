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
        // At 60 fps (16.67 ms/frame): very fast attack (>= 0.75) and crisp release (0.25..0.45) for consecutive kicks
        assertTrue(VisualizerAudioAnalyzer.ATTACK_ALPHA in 0.75f..0.95f)
        assertTrue(VisualizerAudioAnalyzer.RELEASE_ALPHA in 0.25f..0.45f)
    }

    @Test
    fun `two bass pulses 100 ms apart produce two distinct peaks with a trough between them`() {
        val analyzer = VisualizerAudioAnalyzer(ringCapacity = 32768)
        val sampleRate = 44100
        analyzer.setSampleRate(sampleRate)
        val samplesPerFrame = sampleRate / 60 // ~735 samples (~16.67 ms)
        val bands = FloatArray(VisualizerAudioAnalyzer.BAND_COUNT)
        val wave = FloatArray(VisualizerAudioAnalyzer.WAVEFORM_POINTS)

        // Pre-fill 100 ms of silence so delayed read window is populated
        repeat(6 * samplesPerFrame) { analyzer.writeMonoSample(0f) }

        val bassTrace = mutableListOf<Float>()
        var sampleIdx = 0
        // 20 frames (~333 ms) to account for the 75 ms (~4.5 frame) output delay window:
        // pulse 1 at frames 0..1, silence 2..5 (~67 ms), pulse 2 at frames 6..7, silence 8..19
        for (frame in 0 until 20) {
            val isKick = frame in 0..1 || frame in 6..7
            repeat(samplesPerFrame) {
                val sample = if (isKick) {
                    (0.9f * sin((2.0 * PI * 80.0 * sampleIdx) / sampleRate)).toFloat()
                } else {
                    0f
                }
                analyzer.writeMonoSample(sample)
                sampleIdx++
            }
            analyzer.sampleFrame(bands, wave, isPlaying = true)
            bassTrace.add(bands[0])
        }

        // Peak 1 (around frames 5..7), trough between kicks, Peak 2 (around frames 11..13)
        val peak1 = bassTrace.subList(0, 10).max()
        val peak1Idx = bassTrace.indexOf(peak1)
        val peak2 = bassTrace.subList(peak1Idx + 2, bassTrace.size).max()
        val peak2Idx = peak1Idx + 2 + bassTrace.subList(peak1Idx + 2, bassTrace.size).indexOf(peak2)
        val trough = bassTrace.subList(peak1Idx + 1, peak2Idx).min()

        assertTrue("First kick should rise strongly, got $peak1", peak1 > 0.6f)
        assertTrue("Second kick should rise strongly, got $peak2", peak2 > 0.6f)
        assertTrue("Trough ($trough) should drop noticeably below both peaks ($peak1, $peak2)", trough < peak1 * 0.7f && trough < peak2 * 0.7f)
    }

    @Test
    fun `silence produces zero bass and no false pulses`() {
        val analyzer = VisualizerAudioAnalyzer(ringCapacity = 32768)
        analyzer.setSampleRate(44100)
        val samplesPerFrame = 44100 / 60
        val bands = FloatArray(VisualizerAudioAnalyzer.BAND_COUNT)
        val wave = FloatArray(VisualizerAudioAnalyzer.WAVEFORM_POINTS)

        repeat(12) {
            repeat(samplesPerFrame) { analyzer.writeMonoSample(0f) }
            analyzer.sampleFrame(bands, wave, isPlaying = true)
            assertEquals(0f, bands[0], 0.0001f)
        }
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
