package com.example.studio

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Crop
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.data.MediaItemEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.resume
import kotlin.math.abs

data class StudioExportResult(
    val uri: String,
    val displayName: String,
    val mimeType: String,
    val isVideo: Boolean,
    val sizeBytes: Long
)

data class VideoSourceDimensions(
    val width: Int,
    val height: Int,
    val rotationDegrees: Int
)

/**
 * Hardware-accelerated local media editing & conversion engine built on Media3 Transformer
 * (for M4A/MP4 trim, fade, speed, pitch, rotate, crop, mute, resize, and audio extraction)
 * plus a native MediaExtractor/MediaCodec PCM pipeline for lossless WAV export.
 * Always writes a new copy into MediaStore and never modifies the original file.
 */
@OptIn(UnstableApi::class)
object MediaStudioEngine {

    private const val CACHE_SUBDIR = "studio_exports"

    fun readVideoDimensions(context: Context, uriString: String): VideoSourceDimensions {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, Uri.parse(uriString))
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            VideoSourceDimensions(width = w, height = h, rotationDegrees = rot)
        } catch (_: Throwable) {
            VideoSourceDimensions(0, 0, 0)
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun exportMedia(
        context: Context,
        source: MediaItemEntity,
        config: MediaStudioConfig,
        onProgress: (Float, String) -> Unit
    ): StudioExportResult {
        val appContext = context.applicationContext
        val exportDir = File(appContext.cacheDir, CACHE_SUBDIR).apply { mkdirs() }

        val outputIsAudio = !source.isVideo || config.mode == StudioToolMode.EXTRACT_AUDIO
        val wantsWav = outputIsAudio && config.audioFormat == AudioExportFormat.WAV
        val safeDuration = source.durationMs.coerceAtLeast(1_000L)
        val startMs = config.startMs.coerceIn(0L, safeDuration)
        val endMs = config.endMs.coerceIn(startMs + 250L, safeDuration.coerceAtLeast(startMs + 250L))
        val isTrimmed = startMs > 200L || (safeDuration - endMs) > 250L

        val suffix = buildString {
            when {
                config.mode == StudioToolMode.EXTRACT_AUDIO -> append("audio")
                config.mode == StudioToolMode.CONVERT -> {
                    if (outputIsAudio) append(config.audioFormat.extension)
                    else append(config.videoResolution.label.lowercase().replace(" ", ""))
                }
                isTrimmed -> append("clip")
                else -> append("edit")
            }
        }
        val extension = if (outputIsAudio) config.audioFormat.extension else "mp4"
        val mimeType = if (outputIsAudio) config.audioFormat.mimeType else "video/mp4"
        val displayName = StudioMath.buildExportFileName(source.title, suffix, extension)
        val tempFile = File(exportDir, "tmp_${System.currentTimeMillis()}.$extension")

        try {
            if (wantsWav) {
                onProgress(0.05f, "Decoding to WAV…")
                exportToWav(
                    context = appContext,
                    sourceUri = Uri.parse(source.uri),
                    outputFile = tempFile,
                    startMs = startMs,
                    endMs = endMs,
                    fadeInMs = config.fadeInSec * 1000.0,
                    fadeOutMs = config.fadeOutSec * 1000.0,
                    onProgress = { p -> onProgress(p.coerceIn(0f, 0.96f), "Converting to WAV…") }
                )
            } else {
                onProgress(0.04f, if (outputIsAudio) "Exporting audio…" else "Exporting video…")
                exportWithTransformer(
                    context = appContext,
                    source = source,
                    config = config,
                    outputIsAudio = outputIsAudio,
                    startMs = startMs,
                    endMs = endMs,
                    isTrimmed = isTrimmed,
                    outputFile = tempFile,
                    onProgress = { p ->
                        val label = when {
                            config.mode == StudioToolMode.EXTRACT_AUDIO -> "Extracting audio…"
                            config.mode == StudioToolMode.CONVERT -> "Converting…"
                            else -> "Saving edited copy…"
                        }
                        onProgress(p.coerceIn(0f, 0.96f), label)
                    }
                )
            }

            if (!tempFile.exists() || tempFile.length() <= 0L) {
                throw IllegalStateException("Export produced an empty file.")
            }

            onProgress(0.98f, "Saving to library…")
            val publishedUri = publishToMediaStore(
                context = appContext,
                tempFile = tempFile,
                displayName = displayName,
                mimeType = mimeType,
                isVideo = !outputIsAudio
            )
            return StudioExportResult(
                uri = publishedUri.toString(),
                displayName = displayName,
                mimeType = mimeType,
                isVideo = !outputIsAudio,
                sizeBytes = tempFile.length()
            )
        } finally {
            runCatching { if (tempFile.exists()) tempFile.delete() }
        }
    }

    private suspend fun exportWithTransformer(
        context: Context,
        source: MediaItemEntity,
        config: MediaStudioConfig,
        outputIsAudio: Boolean,
        startMs: Long,
        endMs: Long,
        isTrimmed: Boolean,
        outputFile: File,
        onProgress: (Float) -> Unit
    ) {
        val speed = config.speed.coerceIn(0.5f, 2.0f)
        val hasSpeedChange = abs(speed - 1.0f) > 0.01f
        val hasPitchChange = outputIsAudio && config.pitchSemitones != 0
        val hasFades = outputIsAudio && (config.fadeInSec > 0 || config.fadeOutSec > 0)
        val clipDurationMs = (endMs - startMs).coerceAtLeast(250L).toDouble()
        val effectiveDurationMs = clipDurationMs / speed.toDouble()

        val mediaItemBuilder = MediaItem.Builder().setUri(Uri.parse(source.uri))
        if (isTrimmed) {
            mediaItemBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs)
                    .setEndPositionMs(endMs)
                    .build()
            )
        }
        val mediaItem = mediaItemBuilder.build()

        val audioProcessors = mutableListOf<AudioProcessor>()
        val videoEffects = mutableListOf<Effect>()

        if (!config.muteAudio || outputIsAudio) {
            if (hasSpeedChange || hasPitchChange) {
                val sonic = SonicAudioProcessor().apply {
                    setSpeed(speed)
                    if (hasPitchChange) {
                        setPitch(StudioMath.semitonesToPitchMultiplier(config.pitchSemitones))
                    }
                }
                audioProcessors.add(sonic)
            }
            if (hasFades) {
                audioProcessors.add(
                    AudioFadeProcessor(
                        expectedDurationMs = effectiveDurationMs,
                        fadeInMs = config.fadeInSec * 1000.0,
                        fadeOutMs = config.fadeOutSec * 1000.0
                    )
                )
            }
        }

        if (!outputIsAudio) {
            val userRotation = ((config.rotationDegrees % 360) + 360) % 360
            if (userRotation != 0) {
                videoEffects.add(
                    ScaleAndRotateTransformation.Builder()
                        .setRotationDegrees(userRotation.toFloat())
                        .build()
                )
            }
            if (config.cropAspect != CropAspectPreset.ORIGINAL) {
                val dims = withContext(Dispatchers.IO) {
                    readVideoDimensions(context, source.uri)
                }
                val totalRotation = (dims.rotationDegrees + userRotation) % 360
                val bounds = StudioMath.computeCropBounds(
                    sourceWidth = dims.width,
                    sourceHeight = dims.height,
                    rotationDegrees = totalRotation,
                    targetAspect = config.cropAspect
                )
                if (bounds != null) {
                    videoEffects.add(Crop(bounds.left, bounds.right, bounds.bottom, bounds.top))
                }
            }
            config.videoResolution.maxHeight?.let { targetH ->
                videoEffects.add(Presentation.createForHeight(targetH))
            }
            if (hasSpeedChange) {
                videoEffects.add(SpeedChangeEffect(speed))
            }
        }

        val editedItem = EditedMediaItem.Builder(mediaItem)
            .setRemoveVideo(outputIsAudio)
            .setRemoveAudio(!outputIsAudio && config.muteAudio)
            .setEffects(Effects(audioProcessors, videoEffects))
            .build()

        coroutineScope {
            var transformer: Transformer? = null
            val progressJob = launch(Dispatchers.Main) {
                val holder = ProgressHolder()
                while (true) {
                    delay(120)
                    val active = transformer ?: continue
                    val state = active.getProgress(holder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress(holder.progress / 100f)
                    }
                }
            }

            try {
                withContext(Dispatchers.Main) {
                    suspendCancellableCoroutine<Unit> { cont ->
                        val listener = object : Transformer.Listener {
                            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                                if (cont.isActive) cont.resume(Unit)
                            }

                            override fun onError(
                                composition: Composition,
                                exportResult: ExportResult,
                                exportException: ExportException
                            ) {
                                if (cont.isActive) {
                                    cont.cancel(
                                        IllegalStateException(
                                            exportException.message ?: "Export failed on this device codec.",
                                            exportException
                                        )
                                    )
                                }
                            }
                        }

                        val builder = Transformer.Builder(context)
                            .setAudioMimeType(MimeTypes.AUDIO_AAC)
                            .addListener(listener)
                        if (!outputIsAudio) {
                            builder.setVideoMimeType(MimeTypes.VIDEO_H264)
                        }
                        val active = builder.build()
                        transformer = active

                        cont.invokeOnCancellation {
                            runCatching { active.cancel() }
                        }

                        active.start(editedItem, outputFile.absolutePath)
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } finally {
                progressJob.cancel()
                withContext(Dispatchers.Main) {
                    runCatching { transformer?.cancel() }
                }
            }
        }
    }

    /**
     * Real MediaExtractor + MediaCodec PCM decoder that trims, applies fade-in/fade-out,
     * and writes a valid uncompressed 16-bit RIFF/WAVE file.
     */
    private suspend fun exportToWav(
        context: Context,
        sourceUri: Uri,
        outputFile: File,
        startMs: Long,
        endMs: Long,
        fadeInMs: Double,
        fadeOutMs: Double,
        onProgress: (Float) -> Unit
    ) = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        var fos: FileOutputStream? = null
        try {
            extractor.setDataSource(context, sourceUri, null)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = f
                    break
                }
            }
            if (trackIndex < 0 || format == null) {
                throw IllegalStateException("No audio track found in this file.")
            }
            val mime = format.getString(MediaFormat.KEY_MIME)
                ?: throw IllegalStateException("Unsupported audio format.")

            extractor.selectTrack(trackIndex)
            val startUs = startMs * 1000L
            val endUs = endMs * 1000L
            val clipDurationMs = (endMs - startMs).coerceAtLeast(1L).toDouble()
            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            fos = FileOutputStream(outputFile)
            fos.write(ByteArray(44)) // Placeholder for 44-byte RIFF header

            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            var pcmBytesWritten = 0L
            var sawInputEos = false
            var sawOutputEos = false
            val info = MediaCodec.BufferInfo()
            var lastReported = 0f

            while (!sawOutputEos) {
                if (!sawInputEos) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx) ?: continue
                        val sampleTimeUs = extractor.sampleTime
                        if (sampleTimeUs > endUs && endUs > 0L) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            val size = extractor.readSampleData(inBuf, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                sawInputEos = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, size, sampleTimeUs, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }

                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        val ptsUs = info.presentationTimeUs
                        if (outBuf != null && info.size > 0 && ptsUs >= startUs) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val chunkBytes = ByteArray(info.size)
                            outBuf.get(chunkBytes)

                            if (fadeInMs > 0.0 || fadeOutMs > 0.0) {
                                val bytesPerFrame = (channelCount * 2).coerceAtLeast(2)
                                val bb = ByteBuffer.wrap(chunkBytes).order(ByteOrder.LITTLE_ENDIAN)
                                val frames = chunkBytes.size / bytesPerFrame
                                val baseTimeMs = (ptsUs - startUs) / 1000.0
                                for (fIdx in 0 until frames) {
                                    val tMs = baseTimeMs + (fIdx * 1000.0 / sampleRate.coerceAtLeast(1))
                                    val gain = StudioMath.computeFadeGain(
                                        sampleTimeMs = tMs,
                                        clipDurationMs = clipDurationMs,
                                        fadeInMs = fadeInMs,
                                        fadeOutMs = fadeOutMs
                                    )
                                    for (ch in 0 until channelCount) {
                                        val pos = fIdx * bytesPerFrame + ch * 2
                                        if (pos + 1 < chunkBytes.size) {
                                            val sample = bb.getShort(pos)
                                            val scaled = (sample * gain).toInt()
                                                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                                            bb.putShort(pos, scaled.toShort())
                                        }
                                    }
                                }
                            }

                            fos.write(chunkBytes)
                            pcmBytesWritten += chunkBytes.size

                            val frac = ((ptsUs - startUs).toFloat() / (endUs - startUs).coerceAtLeast(1L).toFloat())
                                .coerceIn(0f, 0.96f)
                            if (frac - lastReported >= 0.03f) {
                                lastReported = frac
                                onProgress(frac)
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0 || (endUs > 0L && ptsUs >= endUs)) {
                            sawOutputEos = true
                        }
                    }
                }
            }

            fos.flush()
            fos.close()
            fos = null

            // Patch RIFF header with actual PCM byte length and format
            val header = StudioMath.buildWavHeader(
                pcmDataSizeBytes = pcmBytesWritten,
                sampleRate = sampleRate,
                channelCount = channelCount,
                bitsPerSample = 16
            )
            RandomAccessFile(outputFile, "rw").use { raf ->
                raf.seek(0L)
                raf.write(header)
            }
        } finally {
            runCatching { fos?.close() }
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private suspend fun publishToMediaStore(
        context: Context,
        tempFile: File,
        displayName: String,
        mimeType: String,
        isVideo: Boolean
    ): Uri = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val collection = if (isVideo) {
                MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            }
            val relDir = if (isVideo) {
                "${Environment.DIRECTORY_MOVIES}/Hydrogen"
            } else {
                "${Environment.DIRECTORY_MUSIC}/Hydrogen"
            }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relDir)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(collection, values)
                ?: throw IllegalStateException("Could not create output file in library.")
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(tempFile).use { input -> input.copyTo(out) }
                } ?: throw IllegalStateException("Could not open output stream.")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } catch (t: Throwable) {
                runCatching { resolver.delete(uri, null, null) }
                throw t
            }
        } else {
            @Suppress("DEPRECATION")
            val baseDir = Environment.getExternalStoragePublicDirectory(
                if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_MUSIC
            )
            val targetDir = File(baseDir, "Hydrogen").apply { mkdirs() }
            val outFile = File(targetDir, displayName)
            tempFile.copyTo(outFile, overwrite = true)
            MediaScannerConnection.scanFile(
                context,
                arrayOf(outFile.absolutePath),
                arrayOf(mimeType),
                null
            )
            Uri.fromFile(outFile)
        }
    }
}
