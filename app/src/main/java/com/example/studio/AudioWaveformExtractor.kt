package com.example.studio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Lightweight background amplitude envelope extractor for the audio trimmer waveform preview.
 * Samples a modest number of peaks across the track and safely falls back on unsupported codecs.
 */
object AudioWaveformExtractor {
    suspend fun extractWaveform(
        context: Context,
        uriString: String,
        barCount: Int = 56
    ): List<Float> = withContext(Dispatchers.IO) {
        val count = barCount.coerceIn(16, 96)
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, Uri.parse(uriString), null)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = f
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return@withContext emptyList()
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withContext emptyList()
            val durationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else {
                0L
            }
            if (durationUs <= 0L) return@withContext emptyList()

            extractor.selectTrack(audioTrackIndex)
            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val peaks = FloatArray(count)
            val bufferInfo = MediaCodec.BufferInfo()
            val stepUs = (durationUs / count).coerceAtLeast(10_000L)

            // Sample up to ~2 frames per bucket via quick keyframe seeks for instant UI response
            for (bucket in 0 until count) {
                val targetUs = (bucket * stepUs).coerceIn(0L, durationUs - 1L)
                extractor.seekTo(targetUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                codec.flush()

                var bucketSumSq = 0.0
                var bucketSamples = 0
                var loops = 0
                while (loops < 6 && bucketSamples < 2048) {
                    loops++
                    val inIdx = codec.dequeueInputBuffer(8_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx) ?: continue
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, 8_000L)
                    if (outIdx >= 0) {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size >= 2) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val shorts = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val n = shorts.remaining()
                            val stride = (n / 256).coerceAtLeast(1)
                            var idx = 0
                            while (idx < n) {
                                val s = shorts.get(idx) / 32768.0
                                bucketSumSq += s * s
                                bucketSamples++
                                idx += stride
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }

                if (bucketSamples > 0) {
                    val rms = sqrt(bucketSumSq / bucketSamples).toFloat()
                    peaks[bucket] = abs(rms)
                }
            }

            val maxPeak = peaks.maxOrNull()?.takeIf { it > 0.001f } ?: return@withContext emptyList()
            peaks.map { (it / maxPeak).coerceIn(0.12f, 1.0f) }
        } catch (_: Throwable) {
            emptyList()
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
