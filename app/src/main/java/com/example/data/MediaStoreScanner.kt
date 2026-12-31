package com.example.data

import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Size
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/**
 * Automatically discovers local audio and video files on the device via Android MediaStore.
 * Uses fast column-only scanning and lazy background thumbnail generation for instant startup.
 */
object MediaStoreScanner {

    fun scanAudio(
        context: Context,
        minDurationMs: Long = 5000L,
        excludedFolders: Set<String> = emptySet()
    ): List<MediaItemEntity> {
        val results = mutableListOf<MediaItemEntity>()
        val resolver = context.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projectionList = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.IS_MUSIC
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projectionList.add(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
            projectionList.add(MediaStore.Audio.Media.RELATIVE_PATH)
        }

        val safeMin = minDurationMs.coerceAtLeast(0L)
        val selectionParts = mutableListOf(
            "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            "COALESCE(${MediaStore.Audio.Media.IS_RINGTONE}, 0) = 0",
            "COALESCE(${MediaStore.Audio.Media.IS_NOTIFICATION}, 0) = 0",
            "COALESCE(${MediaStore.Audio.Media.IS_ALARM}, 0) = 0",
            "COALESCE(${MediaStore.Audio.Media.IS_PODCAST}, 0) = 0"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            selectionParts.add("COALESCE(${MediaStore.Audio.Media.IS_AUDIOBOOK}, 0) = 0")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            selectionParts.add("COALESCE(${MediaStore.Audio.Media.IS_RECORDING}, 0) = 0")
        }
        val selection = selectionParts.joinToString(" AND ")
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
        val excludedLower = excludedFolders.map { it.lowercase() }.toSet()

        runCatching {
            resolver.query(collection, projectionList.toTypedArray(), selection, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val isMusicCol = cursor.getColumnIndex(MediaStore.Audio.Media.IS_MUSIC)
                val bucketCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)
                } else -1
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                } else -1

                while (cursor.moveToNext()) {
                    if (isMusicCol >= 0 && cursor.getInt(isMusicCol) == 0) continue

                    val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)
                    if (safeMin > 0L && durationMs in 1L until safeMin) continue

                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                    val displayNameRaw = cursor.getString(nameCol)?.trim().orEmpty()
                    val folder = (if (bucketCol >= 0) cursor.getString(bucketCol)?.trim().orEmpty() else "")
                        .ifEmpty { relPath.trimEnd('/').substringAfterLast('/').ifEmpty { "Music" } }

                    if (isExcludedFolder(folder, relPath, excludedLower)) continue
                    if (isNonMusicAudio(folder, relPath, displayNameRaw)) continue

                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val rawTitle = cursor.getString(titleCol)?.trim().orEmpty()
                    val displayName = displayNameRaw
                    val rawArtist = cursor.getString(artistCol)?.trim().orEmpty()
                    val rawAlbum = cursor.getString(albumCol)?.trim().orEmpty()
                    val albumId = cursor.getLong(albumIdCol)
                    val sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val addedAtMs = cursor.getLong(dateCol) * 1000L

                    val title = rawTitle.takeIf { it.isNotEmpty() }
                        ?: MetadataExtractor.cleanFileName(displayName.ifEmpty { "Audio $id" })
                    val artist = rawArtist.takeIf { it.isNotEmpty() && !it.equals("<unknown>", true) }
                        ?: "Unknown Artist"
                    val album = rawAlbum.takeIf { it.isNotEmpty() && !it.equals("<unknown>", true) }
                        ?: "Local Audio"

                    val cachedFile = existingThumbnailFile(context, contentUri.toString())
                    val artworkRef = cachedFile?.absolutePath ?: if (albumId > 0L) {
                        ContentUris.withAppendedId(
                            Uri.parse("content://media/external/audio/albumart"),
                            albumId
                        ).toString()
                    } else {
                        null
                    }

                    results.add(
                        MediaItemEntity(
                            uri = contentUri.toString(),
                            mediaType = MediaType.AUDIO.name,
                            title = title,
                            artist = artist,
                            album = album,
                            durationMs = durationMs,
                            artworkPath = artworkRef,
                            sizeBytes = sizeBytes,
                            addedAt = if (addedAtMs > 0L) addedAtMs else System.currentTimeMillis(),
                            folderName = folder,
                            relativePath = relPath
                        )
                    )
                }
            }
        }
        return results
    }

    fun scanVideo(
        context: Context,
        excludedFolders: Set<String> = emptySet()
    ): List<MediaItemEntity> {
        val results = mutableListOf<MediaItemEntity>()
        val resolver = context.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val projectionList = mutableListOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.ARTIST,
            MediaStore.Video.Media.ALBUM,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projectionList.add(MediaStore.Video.Media.RELATIVE_PATH)
        }

        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        val excludedLower = excludedFolders.map { it.lowercase() }.toSet()

        runCatching {
            resolver.query(collection, projectionList.toTypedArray(), null, null, sortOrder)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.ALBUM)
                val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
                } else -1

                while (cursor.moveToNext()) {
                    val relPath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                    val bucket = cursor.getString(bucketCol)?.trim().orEmpty()
                        .ifEmpty { relPath.trimEnd('/').substringAfterLast('/').ifEmpty { "Videos" } }

                    if (isExcludedFolder(bucket, relPath, excludedLower)) continue

                    val id = cursor.getLong(idCol)
                    val contentUri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id
                    )
                    val rawTitle = cursor.getString(titleCol)?.trim().orEmpty()
                    val displayName = cursor.getString(nameCol)?.trim().orEmpty()
                    val rawArtist = cursor.getString(artistCol)?.trim().orEmpty()
                    val rawAlbum = cursor.getString(albumCol)?.trim().orEmpty()
                    val durationMs = cursor.getLong(durationCol).coerceAtLeast(0L)
                    val sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(0L)
                    val addedAtMs = cursor.getLong(dateCol) * 1000L

                    val title = rawTitle.takeIf { it.isNotEmpty() }
                        ?: MetadataExtractor.cleanFileName(displayName.ifEmpty { "Video $id" })
                    val artist = rawArtist.takeIf { it.isNotEmpty() && !it.equals("<unknown>", true) }
                        ?: bucket
                    val album = rawAlbum.takeIf { it.isNotEmpty() && !it.equals("<unknown>", true) }
                        ?: "Hydrogen Cinema"

                    // Fast scan: reuse existing cached thumbnail only; generate missing ones lazily!
                    val existingThumb = existingThumbnailFile(context, contentUri.toString())?.absolutePath

                    results.add(
                        MediaItemEntity(
                            uri = contentUri.toString(),
                            mediaType = MediaType.VIDEO.name,
                            title = title,
                            artist = artist,
                            album = album,
                            durationMs = durationMs,
                            artworkPath = existingThumb,
                            sizeBytes = sizeBytes,
                            addedAt = if (addedAtMs > 0L) addedAtMs else System.currentTimeMillis(),
                            folderName = bucket,
                            relativePath = relPath
                        )
                    )
                }
            }
        }
        return results
    }

    internal fun isExcludedFolder(folderName: String, relativePath: String, excludedLower: Set<String>): Boolean {
        if (excludedLower.isEmpty()) return false
        val f = folderName.lowercase()
        val rel = relativePath.lowercase()
        return excludedLower.any { ex -> f == ex || rel.contains("/$ex/") || rel.startsWith("$ex/") }
    }

    private val NON_MUSIC_FOLDER_TOKENS = setOf(
        "recordings",
        "recording",
        "call recordings",
        "call_recordings",
        "callrecording",
        "call records",
        "voice recorder",
        "voicerecorder",
        "voice memos",
        "voicememos",
        "sound_recorder",
        "sound recorder",
        "soundrecorder",
        "dictaphone",
        "audio notes",
        "notifications",
        "notification",
        "ringtones",
        "ringtone",
        "alarms",
        "alarm",
        "whatsapp audio",
        "whatsapp voice notes",
        "telegram audio",
        "telegram voice",
        "viber",
        "signal",
        "podcasts",
        "podcast",
        "audiobooks",
        "audiobook"
    )

    private val NON_MUSIC_PATH_SUBSTRINGS = listOf(
        "media/audio/notifications",
        "media/audio/ringtones",
        "media/audio/alarms",
        "media/audio/ui",
        "miui/sound_recorder",
        "whatsapp/media/whatsapp voice notes",
        "whatsapp/media/whatsapp audio",
        "android/media/com.whatsapp",
        "telegram/telegram audio",
        "record/call",
        "recordings/call",
        "recordings/voice"
    )

    internal fun isNonMusicAudio(folderName: String, relativePath: String, displayName: String): Boolean {
        val folderLower = folderName.trim().lowercase()
        val relLower = relativePath.trim().lowercase().replace('\\', '/')
        val fileLower = displayName.trim().lowercase()

        if (folderLower in NON_MUSIC_FOLDER_TOKENS) return true
        val segments = relLower.split('/').filter { it.isNotEmpty() }
        if (segments.any { it in NON_MUSIC_FOLDER_TOKENS }) return true
        if (NON_MUSIC_PATH_SUBSTRINGS.any { relLower.contains(it) }) return true

        // Messaging voice note & call recorder filename patterns
        if (fileLower.startsWith("ptt-") || fileLower.startsWith("call_rec") || fileLower.startsWith("callrec")) {
            return true
        }
        if (fileLower.startsWith("aud-") && fileLower.contains("-wa")) {
            return true
        }
        if (fileLower.startsWith("voice_memo") || fileLower.startsWith("recording_")) {
            return true
        }
        return false
    }

    /**
     * Observes MediaStore changes in real time while Hydrogen is active.
     */
    fun observeChanges(context: Context): Flow<Unit> = callbackFlow {
        val resolver = context.contentResolver
        val handler = Handler(Looper.getMainLooper())
        val observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        runCatching {
            resolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer)
            resolver.registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, observer)
        }
        awaitClose {
            runCatching { resolver.unregisterContentObserver(observer) }
        }
    }

    fun cacheThumbnailIfAvailable(context: Context, uri: Uri, isVideo: Boolean): String? {
        val existing = existingThumbnailFile(context, uri.toString())
        if (existing != null) return existing.absolutePath

        val dir = File(context.filesDir, "artwork").apply { if (!exists()) mkdirs() }
        val file = File(dir, "${hashKey(uri.toString())}.jpg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val bmp = context.contentResolver.loadThumbnail(uri, Size(512, 512), null)
                FileOutputStream(file).use { out ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 84, out)
                }
                bmp.recycle()
                return file.absolutePath
            }
        } else if (isVideo) {
            val extracted = MetadataExtractor.extract(context, uri, MediaType.VIDEO)
            return extracted.artworkPath
        }
        return null
    }

    private fun existingThumbnailFile(context: Context, uriKey: String): File? {
        val file = File(File(context.filesDir, "artwork"), "${hashKey(uriKey)}.jpg")
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    private fun hashKey(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
