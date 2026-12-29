package com.example.playback

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Lock-free live bass energy bus fed directly by ExoPlayer's decoded PCM audio frames.
 * Requires zero microphone or RECORD_AUDIO permissions.
 */
object BassEnergyBus {
    private val energyBits = AtomicInteger(0f.toBits())

    val currentEnergy: Float
        get() = Float.fromBits(energyBits.get()).coerceIn(0f, 1f)

    internal fun publish(value: Float) {
        energyBits.set(value.coerceIn(0f, 1f).toBits())
    }

    fun reset() {
        energyBits.set(0f.toBits())
    }
}

/**
 * Pure Kotlin low-pass RMS bass detector so both playback and unit tests can validate
 * envelope smoothing and normalization deterministically.
 */
class BassEnergyAnalyzer(private var sampleRateHz: Int = 44100) {
    private var lpState = 0f
    private var alpha = computeAlpha(sampleRateHz, cutoffHz = 145f)
    private var smoothedEnergy = 0f

    fun configure(sampleRateHz: Int) {
        if (sampleRateHz > 0) {
            this.sampleRateHz = sampleRateHz
            this.alpha = computeAlpha(sampleRateHz, cutoffHz = 145f)
        }
        lpState = 0f
        smoothedEnergy = 0f
    }

    fun processSamples(samples: FloatArray, count: Int = samples.size): Float {
        if (count <= 0) return smoothedEnergy
        var sumSq = 0.0
        for (i in 0 until count) {
            val s = samples[i]
            lpState += alpha * (s - lpState)
            sumSq += (lpState * lpState).toDouble()
        }
        val rms = sqrt(sumSq / count.toDouble()).toFloat()
        // Gently boost low-frequency RMS into an expressive, organic [0, 1] range.
        val target = (rms * 3.8f).coerceIn(0f, 1f)
        val coeff = if (target > smoothedEnergy) 0.36f else 0.14f
        smoothedEnergy += (target - smoothedEnergy) * coeff
        return smoothedEnergy
    }

    private fun computeAlpha(sampleRate: Int, cutoffHz: Float): Float {
        val dt = 1f / sampleRate.toFloat()
        val rc = 1f / (2f * PI.toFloat() * cutoffHz)
        return (dt / (rc + dt)).coerceIn(0.001f, 0.99f)
    }
}

@OptIn(UnstableApi::class)
class HydrogenAudioBufferSink : TeeAudioProcessor.AudioBufferSink {
    private var channelCount = 2
    private var encoding = C.ENCODING_PCM_16BIT
    private val analyzer = BassEnergyAnalyzer(44100)
    private var monoScratch = FloatArray(1024)

    override fun flush(sampleRateHz: Int, channelCount: Int, encoding: Int) {
        this.channelCount = channelCount.coerceAtLeast(1)
        this.encoding = encoding
        analyzer.configure(sampleRateHz)
        BassEnergyBus.reset()
    }

    override fun handleBuffer(buffer: ByteBuffer) {
        if (!buffer.hasRemaining()) return
        val dup = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        val ch = channelCount
        var sampleCount = 0

        when (encoding) {
            C.ENCODING_PCM_16BIT -> {
                val frameBytes = ch * 2
                val frames = min(dup.remaining() / frameBytes, 1024)
                ensureScratch(frames)
                val basePos = dup.position()
                for (f in 0 until frames) {
                    var sum = 0f
                    for (c in 0 until ch) {
                        val s = dup.getShort(basePos + f * frameBytes + c * 2)
                        sum += s / 32768f
                    }
                    monoScratch[f] = sum / ch
                }
                sampleCount = frames
            }
            C.ENCODING_PCM_FLOAT -> {
                val frameBytes = ch * 4
                val frames = min(dup.remaining() / frameBytes, 1024)
                ensureScratch(frames)
                val basePos = dup.position()
                for (f in 0 until frames) {
                    var sum = 0f
                    for (c in 0 until ch) {
                        sum += dup.getFloat(basePos + f * frameBytes + c * 4)
                    }
                    monoScratch[f] = sum / ch
                }
                sampleCount = frames
            }
            else -> return
        }

        if (sampleCount > 0) {
            BassEnergyBus.publish(analyzer.processSamples(monoScratch, sampleCount))
        }
    }

    private fun ensureScratch(size: Int) {
        if (monoScratch.size < size) {
            monoScratch = FloatArray(size)
        }
    }
}
