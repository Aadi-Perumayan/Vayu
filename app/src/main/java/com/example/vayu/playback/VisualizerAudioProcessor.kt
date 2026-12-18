package com.example.vayu.playback

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Pass-through [BaseAudioProcessor] placed last in DefaultAudioSink's chain so it observes
 * the post-ReplayGain, post-speed/pitch, post-skip-silence PCM stream without modifying audio
 * or requiring RECORD_AUDIO permission.
 */
@UnstableApi
class VisualizerAudioProcessor(
    val analyzer: VisualizerAudioAnalyzer = VisualizerAudioAnalyzer(),
) : BaseAudioProcessor() {

    private val collectionEnabled = AtomicBoolean(false)

    fun setCollectionEnabled(enabled: Boolean) {
        val prev = collectionEnabled.getAndSet(enabled)
        if (prev && !enabled) {
            analyzer.clear()
        }
    }

    fun isCollectionEnabled(): Boolean = collectionEnabled.get()

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        analyzer.setSampleRate(inputAudioFormat.sampleRate)
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val out = replaceOutputBuffer(remaining)
        if (collectionEnabled.get()) {
            val tapView = inputBuffer.duplicate().order(inputBuffer.order())
            tapBuffer(tapView)
        }
        out.put(inputBuffer)
        out.flip()
    }

    @Deprecated("Deprecated in Java")
    override fun onFlush() {
        analyzer.clear()
    }

    override fun onReset() {
        analyzer.clear()
    }

    private fun tapBuffer(buffer: ByteBuffer) {
        val channels = inputAudioFormat.channelCount.coerceAtLeast(1)
        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT -> {
                val frameBytes = channels * 2
                val frameCount = buffer.remaining() / frameBytes
                for (frame in 0 until frameCount) {
                    var sum = 0f
                    for (ch in 0 until channels) {
                        sum += buffer.short / 32768f
                    }
                    analyzer.writeMonoSample((sum / channels.toFloat()).coerceIn(-1f, 1f))
                }
            }
            C.ENCODING_PCM_FLOAT -> {
                val frameBytes = channels * 4
                val frameCount = buffer.remaining() / frameBytes
                for (frame in 0 until frameCount) {
                    var sum = 0f
                    for (ch in 0 until channels) {
                        val v = buffer.float
                        sum += if (v.isFinite()) v else 0f
                    }
                    analyzer.writeMonoSample((sum / channels.toFloat()).coerceIn(-1f, 1f))
                }
            }
            else -> Unit
        }
    }
}
