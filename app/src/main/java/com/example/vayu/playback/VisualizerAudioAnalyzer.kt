package com.example.vayu.playback

import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Lock-free audio ring buffer + 1024-point Hann-windowed FFT and 5-band log analyzer.
 * Pure Kotlin so DSP math, ring-buffer reads, and PCM conversions are unit-testable on JVM.
 */
class VisualizerAudioAnalyzer(
    ringCapacity: Int = DEFAULT_RING_CAPACITY,
) {
    init {
        require(ringCapacity > 0 && (ringCapacity and (ringCapacity - 1)) == 0) {
            "ringCapacity must be a power of 2"
        }
    }

    private val ringBuffer = FloatArray(ringCapacity)
    private val ringMask = ringCapacity - 1
    private val writeIndex = AtomicLong(0L)

    @Volatile
    var sampleRateHz: Int = DEFAULT_SAMPLE_RATE_HZ
        private set

    private val hannWindow = FloatArray(FFT_SIZE) { i ->
        (0.5 * (1.0 - cos((2.0 * PI * i) / (FFT_SIZE - 1)))).toFloat()
    }
    private val fftReal = FloatArray(FFT_SIZE)
    private val fftImag = FloatArray(FFT_SIZE)
    private val rawWindow = FloatArray(FFT_SIZE)
    private val spectrumMagnitudes = FloatArray(FFT_SIZE / 2)
    private val rawBands = FloatArray(BAND_COUNT)
    private val smoothedBands = FloatArray(BAND_COUNT)
    private val waveformOut = FloatArray(WAVEFORM_POINTS)
    private var runningPeak: Float = MIN_PEAK_FLOOR

    val features: VisualizerFeatures = VisualizerFeatures(maxBins = FFT_SIZE / 2)

    fun setSampleRate(rateHz: Int) {
        if (rateHz > 0) {
            sampleRateHz = rateHz
        }
    }

    fun writeMonoSample(sample: Float) {
        val idx = writeIndex.get()
        ringBuffer[(idx and ringMask.toLong()).toInt()] = sample.coerceIn(-1f, 1f)
        writeIndex.lazySet(idx + 1L)
    }

    fun clear() {
        writeIndex.set(0L)
        ringBuffer.fill(0f)
        runningPeak = MIN_PEAK_FLOOR
        spectrumMagnitudes.fill(0f)
        smoothedBands.fill(0f)
        waveformOut.fill(0f)
        features.reset()
    }

    /**
     * Reads [outWindow.size] mono samples from the ring buffer, delayed by ~[delayMs]
     * to roughly align with audio output buffering. Returns true if enough audio was present.
     */
    fun readDelayedWindow(
        outWindow: FloatArray,
        delayMs: Int = DEFAULT_OUTPUT_DELAY_MS,
    ): Boolean {
        val totalWritten = writeIndex.get()
        val n = outWindow.size
        if (totalWritten <= 0L) {
            outWindow.fill(0f)
            return false
        }
        val delaySamples = ((sampleRateHz.toLong() * delayMs.coerceAtLeast(0)) / 1000L)
            .coerceAtMost((ringBuffer.size - n).coerceAtLeast(0).toLong())
        val endIndex = (totalWritten - delaySamples).coerceAtLeast(0L)
        val startIndex = endIndex - n
        for (i in 0 until n) {
            val pos = startIndex + i
            outWindow[i] = if (pos < 0L) {
                0f
            } else {
                ringBuffer[(pos and ringMask.toLong()).toInt()]
            }
        }
        return endIndex > 0L
    }

    fun copyFeatures(outFeatures: FloatArray) {
        features.copyTo(outFeatures)
    }

    /**
     * Computes 5 smoothed log-band levels (0..1) and [WAVEFORM_POINTS] waveform samples (-1..1)
     * into caller-provided arrays (zero per-frame heap allocation).
     */
    fun sampleFrame(
        outBands: FloatArray,
        outWaveform: FloatArray,
        isPlaying: Boolean,
    ) {
        sampleFrame(
            outBands = outBands,
            outWaveform = outWaveform,
            outFeatures = null,
            isPlaying = isPlaying,
            dtMs = VisualizerFeatures.Config.DEFAULT_FRAME_DT_MS,
            reducedMotion = false,
        )
    }

    /**
     * Computes 5 smoothed log-band levels (0..1), [WAVEFORM_POINTS] waveform samples (-1..1),
     * and optional [VisualizerFeatures.FEATURE_COUNT] derived audio features (0..1) into
     * caller-provided arrays with zero per-frame heap allocation.
     */
    fun sampleFrame(
        outBands: FloatArray,
        outWaveform: FloatArray,
        outFeatures: FloatArray?,
        isPlaying: Boolean,
        dtMs: Float = VisualizerFeatures.Config.DEFAULT_FRAME_DT_MS,
        reducedMotion: Boolean = false,
    ) {
        if (!isPlaying) {
            for (i in 0 until min(outBands.size, BAND_COUNT)) {
                smoothedBands[i] = smoothBand(smoothedBands[i], 0f)
                outBands[i] = smoothedBands[i]
            }
            for (i in 0 until outWaveform.size) {
                outWaveform[i] = 0f
            }
            features.update(
                magnitudes = spectrumMagnitudes,
                sampleRateHz = sampleRateHz,
                rmsEnergy = 0f,
                dtMs = dtMs,
                isPlaying = false,
                reducedMotion = reducedMotion,
                fftSize = FFT_SIZE,
            )
            if (outFeatures != null) features.copyTo(outFeatures)
            return
        }

        val hasAudio = readDelayedWindow(rawWindow)
        if (!hasAudio) {
            for (i in 0 until min(outBands.size, BAND_COUNT)) {
                smoothedBands[i] = smoothBand(smoothedBands[i], 0f)
                outBands[i] = smoothedBands[i]
            }
            outWaveform.fill(0f)
            features.update(
                magnitudes = spectrumMagnitudes,
                sampleRateHz = sampleRateHz,
                rmsEnergy = 0f,
                dtMs = dtMs,
                isPlaying = true,
                reducedMotion = reducedMotion,
                fftSize = FFT_SIZE,
            )
            if (outFeatures != null) features.copyTo(outFeatures)
            return
        }

        var windowSumSq = 0.0
        for (i in 0 until FFT_SIZE) {
            val s = rawWindow[i]
            windowSumSq += s.toDouble() * s.toDouble()
            fftReal[i] = s * hannWindow[i]
            fftImag[i] = 0f
        }
        val frameRms = sqrt(windowSumSq / FFT_SIZE.toDouble()).toFloat()
        fftRadix2(fftReal, fftImag)

        // Reuse single-sided magnitude buffer (scale accounts for Hann window coherent gain ~0.5)
        val magScale = 2f / FFT_SIZE.toFloat()
        val halfN = FFT_SIZE / 2
        for (bin in 0 until halfN) {
            spectrumMagnitudes[bin] = hypot(fftReal[bin].toDouble(), fftImag[bin].toDouble()).toFloat() * magScale
        }

        features.update(
            magnitudes = spectrumMagnitudes,
            sampleRateHz = sampleRateHz,
            rmsEnergy = frameRms,
            dtMs = dtMs,
            isPlaying = true,
            reducedMotion = reducedMotion,
            fftSize = FFT_SIZE,
        )
        if (outFeatures != null) features.copyTo(outFeatures)

        computeBandMagnitudes(
            fftReal = fftReal,
            fftImag = fftImag,
            sampleRateHz = sampleRateHz,
            outBands = rawBands,
        )

        var frameMax = 0f
        for (b in 0 until BAND_COUNT) {
            if (rawBands[b] > frameMax) frameMax = rawBands[b]
        }
        runningPeak = updateRunningPeak(runningPeak, frameMax)

        for (b in 0 until min(outBands.size, BAND_COUNT)) {
            val normalized = (rawBands[b] / runningPeak).coerceIn(0f, 1f)
            smoothedBands[b] = smoothBand(smoothedBands[b], normalized)
            outBands[b] = smoothedBands[b]
        }

        val waveCount = min(outWaveform.size, WAVEFORM_POINTS)
        val stride = FFT_SIZE / waveCount
        for (i in 0 until waveCount) {
            var sum = 0f
            val base = i * stride
            for (j in 0 until stride) {
                sum += rawWindow[base + j]
            }
            outWaveform[i] = (sum / stride.toFloat()).coerceIn(-1f, 1f)
        }
    }

    companion object {
        const val DEFAULT_RING_CAPACITY = 32768
        const val DEFAULT_SAMPLE_RATE_HZ = 44100
        const val DEFAULT_OUTPUT_DELAY_MS = 75
        const val FFT_SIZE = 1024
        const val FFT_HOP_SAMPLES = 384
        const val BAND_COUNT = 5
        const val WAVEFORM_POINTS = 64

        internal const val MIN_PEAK_FLOOR = 0.015f
        internal const val NOISE_GATE_RMS = 0.002f
        internal const val PEAK_RISE_ALPHA = 0.42f
        internal const val PEAK_DECAY_FACTOR = 0.965f
        internal const val ATTACK_ALPHA = 0.85f
        internal const val RELEASE_ALPHA = 0.32f

        val BAND_RANGES_HZ: Array<Pair<Float, Float>> = arrayOf(
            40f to 120f,
            120f to 400f,
            400f to 1500f,
            1500f to 5000f,
            5000f to 16000f,
        )

        fun mix16BitPcmFrameToMono(
            samples: ShortArray,
            offset: Int,
            channels: Int,
        ): Float {
            if (channels <= 0) return 0f
            var sum = 0f
            for (ch in 0 until channels) {
                sum += samples[offset + ch] / 32768f
            }
            return (sum / channels.toFloat()).coerceIn(-1f, 1f)
        }

        fun mixFloatPcmFrameToMono(
            samples: FloatArray,
            offset: Int,
            channels: Int,
        ): Float {
            if (channels <= 0) return 0f
            var sum = 0f
            for (ch in 0 until channels) {
                val v = samples[offset + ch]
                sum += if (v.isFinite()) v else 0f
            }
            return (sum / channels.toFloat()).coerceIn(-1f, 1f)
        }

        fun computeBandMagnitudes(
            fftReal: FloatArray,
            fftImag: FloatArray,
            sampleRateHz: Int,
            outBands: FloatArray,
        ) {
            val n = fftReal.size
            val halfN = n / 2
            val safeRate = sampleRateHz.coerceAtLeast(8000).toFloat()
            val scale = 2f / n.toFloat()

            for (b in 0 until min(outBands.size, BAND_RANGES_HZ.size)) {
                val (lowHz, highHz) = BAND_RANGES_HZ[b]
                val startBin = ((lowHz * n) / safeRate).roundToInt().coerceIn(1, halfN - 1)
                val endBin = ((highHz * n) / safeRate).roundToInt().coerceIn(startBin, halfN - 1)
                var sumSq = 0.0
                var count = 0
                for (bin in startBin..endBin) {
                    val mag = hypot(fftReal[bin].toDouble(), fftImag[bin].toDouble()) * scale
                    sumSq += mag * mag
                    count++
                }
                val rms = if (count > 0) sqrt(sumSq / count).toFloat() else 0f
                val gatedRms = if (rms <= NOISE_GATE_RMS) 0f else (rms - NOISE_GATE_RMS)
                // Mild log-like compression via sqrt so quiet upper bands remain expressive
                outBands[b] = sqrt(gatedRms.coerceAtLeast(0f))
            }
        }

        fun updateRunningPeak(currentPeak: Float, frameMax: Float): Float {
            return if (frameMax > currentPeak) {
                currentPeak + (frameMax - currentPeak) * PEAK_RISE_ALPHA
            } else {
                max(MIN_PEAK_FLOOR, currentPeak * PEAK_DECAY_FACTOR)
            }
        }

        fun smoothBand(current: Float, target: Float): Float {
            val alpha = if (target > current) ATTACK_ALPHA else RELEASE_ALPHA
            return (current + (target - current) * alpha).coerceIn(0f, 1f)
        }

        /**
         * In-place iterative Cooley-Tukey radix-2 FFT. [real] and [imag] lengths must be a power of 2.
         */
        fun fftRadix2(real: FloatArray, imag: FloatArray) {
            val n = real.size
            var j = 0
            for (i in 1 until n) {
                var bit = n shr 1
                while (j and bit != 0) {
                    j = j xor bit
                    bit = bit shr 1
                }
                j = j xor bit
                if (i < j) {
                    val tr = real[i]
                    real[i] = real[j]
                    real[j] = tr
                    val ti = imag[i]
                    imag[i] = imag[j]
                    imag[j] = ti
                }
            }

            var len = 2
            while (len <= n) {
                val halfLen = len shr 1
                val angle = (-2.0 * PI) / len
                val wStepR = cos(angle).toFloat()
                val wStepI = kotlin.math.sin(angle).toFloat()
                var i = 0
                while (i < n) {
                    var wR = 1f
                    var wI = 0f
                    for (k in 0 until halfLen) {
                        val evenIdx = i + k
                        val oddIdx = evenIdx + halfLen
                        val tR = wR * real[oddIdx] - wI * imag[oddIdx]
                        val tI = wR * imag[oddIdx] + wI * real[oddIdx]
                        real[oddIdx] = real[evenIdx] - tR
                        imag[oddIdx] = imag[evenIdx] - tI
                        real[evenIdx] = real[evenIdx] + tR
                        imag[evenIdx] = imag[evenIdx] + tI
                        val nextWR = wR * wStepR - wI * wStepI
                        wI = wR * wStepI + wI * wStepR
                        wR = nextWR
                    }
                    i += len
                }
                len = len shl 1
            }
        }
    }
}
