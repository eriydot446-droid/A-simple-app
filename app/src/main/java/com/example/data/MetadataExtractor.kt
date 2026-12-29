package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

object MetadataExtractor {

    fun extract(context: Context, uri: Uri, hintType: MediaType): MediaItemEntity {
        val resolver = context.contentResolver
        var displayName: String? = null
        var sizeBytes = 0L

        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                            displayName = cursor.getString(nameIdx)
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            sizeBytes = cursor.getLong(sizeIdx)
                        }
                    }
                }
        }

        val mime = runCatching { resolver.getType(uri) }.getOrNull().orEmpty()
        val resolvedType = when {
            mime.startsWith("video/") -> MediaType.VIDEO
            mime.startsWith("audio/") -> MediaType.AUDIO
            displayName?.let { isVideoFileName(it) } == true -> MediaType.VIDEO
            displayName?.let { isAudioFileName(it) } == true -> MediaType.AUDIO
            else -> hintType
        }

        var title: String? = null
        var artist: String? = null
        var album: String? = null
        var durationMs = 0L
        var artworkPath: String? = null

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.trim()?.takeIf { it.isNotEmpty() }
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.trim()?.takeIf { it.isNotEmpty() }
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.trim()?.takeIf { it.isNotEmpty() }
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L

            if (resolvedType == MediaType.AUDIO) {
                val picture = retriever.embeddedPicture
                if (picture != null && picture.isNotEmpty()) {
                    artworkPath = saveThumbnailBytes(context, uri.toString(), picture)
                }
            } else {
                val seekUs = if (durationMs > 2500L) 1_500_000L else 0L
                val frame = retriever.getFrameAtTime(seekUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
                if (frame != null) {
                    artworkPath = saveBitmap(context, uri.toString(), frame)
                    frame.recycle()
                }
            }
        } catch (_: Exception) {
            // Fall back to filename metadata when a codec or URI provider doesn't expose tags.
        } finally {
            runCatching { retriever.release() }
        }

        val cleanedName = cleanFileName(displayName ?: uri.lastPathSegment ?: "Untitled")
        val finalTitle = title ?: cleanedName
        val finalArtist = artist ?: if (resolvedType == MediaType.VIDEO) "Local Video" else "Unknown Artist"
        val finalAlbum = album ?: if (resolvedType == MediaType.VIDEO) "Hydrogen Cinema" else "Local Library"

        return MediaItemEntity(
            uri = uri.toString(),
            mediaType = resolvedType.name,
            title = finalTitle,
            artist = finalArtist,
            album = finalAlbum,
            durationMs = durationMs.coerceAtLeast(0L),
            artworkPath = artworkPath,
            sizeBytes = sizeBytes,
            isFavorite = false,
            lastPositionMs = 0L,
            lastPlayedAt = null,
            addedAt = System.currentTimeMillis()
        )
    }

    internal fun cleanFileName(raw: String): String {
        val afterSlash = raw.substringAfterLast('/').substringAfterLast(':')
        val withoutExt = afterSlash.substringBeforeLast('.')
        return withoutExt
            .replace('_', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifEmpty { "Untitled" }
    }

    internal fun isVideoFileName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("mp4", "mkv", "webm", "mov", "avi", "m4v", "3gp", "ts")
    }

    internal fun isAudioFileName(name: String): Boolean {
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("mp3", "flac", "wav", "m4a", "aac", "ogg", "opus", "alac", "wma", "aiff")
    }

    private fun artworkDir(context: Context): File =
        File(context.filesDir, "artwork").apply { if (!exists()) mkdirs() }

    private fun hashKey(uri: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(uri.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    private fun saveThumbnailBytes(context: Context, uriKey: String, bytes: ByteArray): String? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val target = 720
        var sample = 1
        while (bounds.outWidth / sample > target * 2 || bounds.outHeight / sample > target * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val path = saveBitmap(context, uriKey, decoded)
        decoded.recycle()
        path
    }.getOrNull()

    private fun saveBitmap(context: Context, uriKey: String, bitmap: Bitmap): String? = runCatching {
        val file = File(artworkDir(context), "${hashKey(uriKey)}.jpg")
        val maxSide = 720
        val w = bitmap.width
        val h = bitmap.height
        val scaled = if (maxOf(w, h) > maxSide) {
            val scale = maxSide.toFloat() / maxOf(w, h).toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (w * scale).toInt().coerceAtLeast(1),
                (h * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        FileOutputStream(file).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }
        if (scaled !== bitmap) scaled.recycle()
        file.absolutePath
    }.getOrNull()
}
