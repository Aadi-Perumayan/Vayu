package com.example.vayu.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs

/**
 * Applies ReplayGain linear gain in ExoPlayer's PCM audio pipeline so both attenuation
 * and clipping-protected positive gain work without rebuilding the player or changing
 * the audio session ID. Smoothly ramps gain over ~15 ms to avoid clicks on transitions.
 */
@UnstableApi
class ReplayGainAudioProcessor : BaseAudioProcessor() {

    @Volatile
    private var targetLinearGain: Float = 1f
    private var currentLinearGain: Float = 1f

    fun setTargetLinearGain(linearGain: Float) {
        targetLinearGain = if (linearGain.isFinite() && linearGain >= 0f) linearGain else 1f
    }

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        return when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT,
            C.ENCODING_PCM_24BIT,
            C.ENCODING_PCM_32BIT,
            C.ENCODING_PCM_FLOAT,
            -> inputAudioFormat
            else -> AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val target = targetLinearGain
        val current = currentLinearGain
        if (abs(current - 1f) < EPSILON && abs(target - 1f) < EPSILON) {
            val out = replaceOutputBuffer(remaining)
            out.put(inputBuffer)
            out.flip()
            currentLinearGain = 1f
            return
        }

        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        val bytesPerSample = when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> 2
            C.ENCODING_PCM_24BIT -> 3
            C.ENCODING_PCM_32BIT, C.ENCODING_PCM_FLOAT -> 4
            else -> return
        }
        val frameBytes = channels * bytesPerSample
        val frameCount = remaining / frameBytes
        if (frameCount <= 0) return

        val rampFrames = ((inputAudioFormat.sampleRate * RAMP_MS) / 1000).coerceAtLeast(1)
        val maxStep = abs(target - current) / rampFrames.toFloat()

        val out = replaceOutputBuffer(frameCount * frameBytes)
        var gain = current

        for (frame in 0 until frameCount) {
            if (abs(target - gain) <= maxStep) {
                gain = target
            } else if (gain < target) {
                gain += maxStep
            } else {
                gain -= maxStep
            }

            for (ch in 0 until channels) {
                when (inputAudioFormat.encoding) {
                    C.ENCODING_PCM_16BIT -> {
                        val sample = inputBuffer.short
                        val scaled = (sample * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        out.putShort(scaled.toShort())
                    }
                    C.ENCODING_PCM_24BIT -> {
                        val b0 = inputBuffer.get().toInt() and 0xFF
                        val b1 = inputBuffer.get().toInt() and 0xFF
                        val b2 = inputBuffer.get().toInt() // signed high byte
                        val sample = (b2 shl 16) or (b1 shl 8) or b0
                        val scaled = (sample * gain).toInt().coerceIn(INT24_MIN, INT24_MAX)
                        out.put((scaled and 0xFF).toByte())
                        out.put(((scaled ushr 8) and 0xFF).toByte())
                        out.put(((scaled ushr 16) and 0xFF).toByte())
                    }
                    C.ENCODING_PCM_32BIT -> {
                        val sample = inputBuffer.int
                        val scaled = (sample.toDouble() * gain.toDouble())
                            .coerceIn(Int.MIN_VALUE.toDouble(), Int.MAX_VALUE.toDouble())
                            .toInt()
                        out.putInt(scaled)
                    }
                    C.ENCODING_PCM_FLOAT -> {
                        val sample = inputBuffer.float
                        val scaled = (sample * gain).coerceIn(-1f, 1f)
                        out.putFloat(scaled)
                    }
                }
            }
        }

        currentLinearGain = gain
        out.flip()
    }

    override fun onFlush() {
        currentLinearGain = targetLinearGain
    }

    override fun onReset() {
        currentLinearGain = 1f
        targetLinearGain = 1f
    }

    private companion object {
        const val EPSILON = 1e-5f
        const val RAMP_MS = 15
        const val INT24_MIN = -8_388_608
        const val INT24_MAX = 8_388_607
    }
}
