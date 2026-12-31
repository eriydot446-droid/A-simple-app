package com.example.studio

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

enum class StudioToolMode(val label: String) {
    TRIM_EDIT("Trim & Edit"),
    CONVERT("Convert"),
    EXTRACT_AUDIO("Extract Audio")
}

enum class AudioExportFormat(
    val label: String,
    val subtitle: String,
    val extension: String,
    val mimeType: String
) {
    M4A(
        label = "M4A (AAC)",
        subtitle = "Compact & crisp · plays everywhere",
        extension = "m4a",
        mimeType = "audio/mp4"
    ),
    WAV(
        label = "WAV (PCM)",
        subtitle = "Uncompressed lossless audio",
        extension = "wav",
        mimeType = "audio/wav"
    )
}

enum class VideoResolutionPreset(
    val label: String,
    val maxHeight: Int?,
    val subtitle: String
) {
    ORIGINAL("Original", null, "Keep source resolution"),
    P1080("1080p", 1080, "Full HD"),
    P720("720p", 720, "Balanced size"),
    P480("480p", 480, "Smallest for sharing")
}

enum class CropAspectPreset(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    LANDSCAPE_16_9("16:9", 16f / 9f),
    PORTRAIT_9_16("9:16", 9f / 16f),
    SQUARE_1_1("1:1", 1f)
}

data class CropBounds(
    val left: Float,
    val right: Float,
    val bottom: Float,
    val top: Float
)

data class MediaStudioConfig(
    val mode: StudioToolMode = StudioToolMode.TRIM_EDIT,
    val startMs: Long = 0L,
    val endMs: Long = 0L,
    val audioFormat: AudioExportFormat = AudioExportFormat.M4A,
    val videoResolution: VideoResolutionPreset = VideoResolutionPreset.ORIGINAL,
    val rotationDegrees: Int = 0,
    val cropAspect: CropAspectPreset = CropAspectPreset.ORIGINAL,
    val muteAudio: Boolean = false,
    val fadeInSec: Int = 0,
    val fadeOutSec: Int = 0,
    val speed: Float = 1.0f,
    val pitchSemitones: Int = 0
)

sealed interface StudioExportState {
    data object Idle : StudioExportState
    data class Running(val progress: Float, val statusLabel: String) : StudioExportState
    data class Success(
        val displayName: String,
        val uri: String,
        val isVideo: Boolean,
        val sizeBytes: Long
    ) : StudioExportState
    data class Error(val message: String) : StudioExportState
}

object StudioMath {
    /**
     * Converts semitone shift (-12..+12) to a linear pitch multiplier for SonicAudioProcessor.
     */
    fun semitonesToPitchMultiplier(semitones: Int): Float {
        if (semitones == 0) return 1.0f
        return 2.0.pow(semitones.toDouble() / 12.0).toFloat()
    }

    /**
     * Computes sample-accurate gain [0f..1f] for smooth fade-in and fade-out ramps.
     */
    fun computeFadeGain(
        sampleTimeMs: Double,
        clipDurationMs: Double,
        fadeInMs: Double,
        fadeOutMs: Double
    ): Float {
        if (clipDurationMs <= 0.0) return 1f
        var gain = 1.0
        if (fadeInMs > 0.0 && sampleTimeMs < fadeInMs) {
            gain = (sampleTimeMs / fadeInMs).coerceIn(0.0, 1.0)
        }
        if (fadeOutMs > 0.0) {
            val remaining = clipDurationMs - sampleTimeMs
            if (remaining < fadeOutMs) {
                val outGain = (remaining / fadeOutMs).coerceIn(0.0, 1.0)
                gain = minOf(gain, outGain)
            }
        }
        return gain.toFloat()
    }

    /**
     * Computes centered normalized NDC crop bounds [-1f..1f] after rotation is applied.
     * Returns null when no meaningful crop is needed.
     */
    fun computeCropBounds(
        sourceWidth: Int,
        sourceHeight: Int,
        rotationDegrees: Int,
        targetAspect: CropAspectPreset
    ): CropBounds? {
        val desiredRatio = targetAspect.ratio ?: return null
        if (sourceWidth <= 0 || sourceHeight <= 0) return null

        val normRot = ((rotationDegrees % 360) + 360) % 360
        val effW = if (normRot == 90 || normRot == 270) sourceHeight.toFloat() else sourceWidth.toFloat()
        val effH = if (normRot == 90 || normRot == 270) sourceWidth.toFloat() else sourceHeight.toFloat()
        val currentRatio = effW / effH

        if (abs(currentRatio - desiredRatio) < 0.02f) return null

        return if (currentRatio > desiredRatio) {
            // Source is wider than target: crop left & right
            val halfFraction = (desiredRatio / currentRatio).coerceIn(0.1f, 1f)
            CropBounds(
                left = -halfFraction,
                right = halfFraction,
                bottom = -1f,
                top = 1f
            )
        } else {
            // Source is taller than target: crop top & bottom
            val halfFraction = (currentRatio / desiredRatio).coerceIn(0.1f, 1f)
            CropBounds(
                left = -1f,
                right = 1f,
                bottom = -halfFraction,
                top = halfFraction
            )
        }
    }

    /**
     * Sanitizes a title into a clean, safe export filename without overwriting originals.
     */
    fun buildExportFileName(
        baseTitle: String,
        suffix: String,
        extension: String
    ): String {
        val cleaned = baseTitle
            .replace(Regex("[^A-Za-z0-9 _-]"), "")
            .trim()
            .replace(Regex("\\s+"), "_")
            .take(40)
            .ifBlank { "Hydrogen_Media" }
        val cleanExt = extension.trimStart('.').lowercase()
        val cleanSuffix = suffix.trim().replace(Regex("[^A-Za-z0-9_-]"), "")
        return if (cleanSuffix.isNotEmpty()) {
            "${cleaned}_${cleanSuffix}.$cleanExt"
        } else {
            "${cleaned}.$cleanExt"
        }
    }

    /**
     * Builds a standard 44-byte RIFF/WAVE header for uncompressed PCM audio.
     */
    fun buildWavHeader(
        pcmDataSizeBytes: Long,
        sampleRate: Int,
        channelCount: Int,
        bitsPerSample: Int = 16
    ): ByteArray {
        val totalDataLen = (pcmDataSizeBytes + 36L).coerceAtLeast(36L)
        val byteRate = sampleRate.toLong() * channelCount * (bitsPerSample / 8)
        val blockAlign = channelCount * (bitsPerSample / 8)
        val header = ByteArray(44)

        fun writeAscii(offset: Int, value: String) {
            value.forEachIndexed { idx, c -> header[offset + idx] = c.code.toByte() }
        }
        fun writeIntLE(offset: Int, value: Int) {
            header[offset] = (value and 0xFF).toByte()
            header[offset + 1] = ((value shr 8) and 0xFF).toByte()
            header[offset + 2] = ((value shr 16) and 0xFF).toByte()
            header[offset + 3] = ((value shr 24) and 0xFF).toByte()
        }
        fun writeShortLE(offset: Int, value: Int) {
            header[offset] = (value and 0xFF).toByte()
            header[offset + 1] = ((value shr 8) and 0xFF).toByte()
        }

        writeAscii(0, "RIFF")
        writeIntLE(4, totalDataLen.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
        writeAscii(8, "WAVE")
        writeAscii(12, "fmt ")
        writeIntLE(16, 16) // PCM chunk size
        writeShortLE(20, 1) // PCM format
        writeShortLE(22, channelCount)
        writeIntLE(24, sampleRate)
        writeIntLE(28, byteRate.toInt())
        writeShortLE(32, blockAlign)
        writeShortLE(34, bitsPerSample)
        writeAscii(36, "data")
        writeIntLE(40, pcmDataSizeBytes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
        return header
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            mb >= 1.0 -> "${"%.1f".format(mb)} MB"
            kb >= 1.0 -> "${kb.roundToInt()} KB"
            else -> "$bytes B"
        }
    }
}
