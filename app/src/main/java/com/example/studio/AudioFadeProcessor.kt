package com.example.studio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Sample-accurate 16-bit PCM fade-in and fade-out audio processor used during Media3
 * Transformer audio/video exports.
 */
@OptIn(UnstableApi::class)
class AudioFadeProcessor(
    private val expectedDurationMs: Double,
    private val fadeInMs: Double,
    private val fadeOutMs: Double
) : BaseAudioProcessor() {

    private var processedFrames: Long = 0L

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat {
        if (fadeInMs <= 0.0 && fadeOutMs <= 0.0) {
            return AudioFormat.NOT_SET
        }
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT || inputAudioFormat.channelCount <= 0) {
            return AudioFormat.NOT_SET
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val sampleRate = inputAudioFormat.sampleRate.toDouble()
        val channels = inputAudioFormat.channelCount
        val bytesPerFrame = channels * 2
        val frameCount = remaining / bytesPerFrame
        if (frameCount <= 0 || sampleRate <= 0.0) {
            val copy = replaceOutputBuffer(remaining)
            copy.put(inputBuffer)
            copy.flip()
            return
        }

        val out = replaceOutputBuffer(frameCount * bytesPerFrame)
        val inOrder = inputBuffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        out.order(ByteOrder.LITTLE_ENDIAN)

        for (frame in 0 until frameCount) {
            val timeMs = ((processedFrames + frame) * 1000.0) / sampleRate
            val gain = StudioMath.computeFadeGain(
                sampleTimeMs = timeMs,
                clipDurationMs = expectedDurationMs,
                fadeInMs = fadeInMs,
                fadeOutMs = fadeOutMs
            )
            for (ch in 0 until channels) {
                val sample = inOrder.short
                val scaled = (sample * gain).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                out.putShort(scaled.toShort())
            }
        }
        inputBuffer.position(inputBuffer.position() + frameCount * bytesPerFrame)
        processedFrames += frameCount
        out.flip()
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        super.onFlush(streamMetadata)
    }

    override fun onReset() {
        processedFrames = 0L
    }
}
