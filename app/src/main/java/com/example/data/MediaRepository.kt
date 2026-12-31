package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

class MediaRepository(
    private val context: Context,
    private val database: HydrogenDatabase
) {
    private val mediaDao = database.mediaDao()
    private val settingsDao = database.settingsDao()
    private val playlistDao = database.playlistDao()
    private val bookmarkDao = database.bookmarkDao()

    val allMedia: Flow<List<MediaItemEntity>> = mediaDao.observeAll()

    val settings: Flow<PlayerSettingsEntity> = settingsDao.observeSettings()
        .map { it ?: PlayerSettingsEntity() }

    val playlists: Flow<List<PlaylistEntity>> = playlistDao.observePlaylists()
    val playlistCrossRefs: Flow<List<PlaylistTrackCrossRef>> = playlistDao.observeAllCrossRefs()

    val playlistSummaries: Flow<List<PlaylistSummary>> = combine(
        playlists,
        playlistCrossRefs,
        allMedia
    ) { list, refs, media ->
        val mediaById = media.associateBy { it.id }
        list.map { pl ->
            val items = refs.filter { it.playlistId == pl.id }.mapNotNull { mediaById[it.mediaId] }
            PlaylistSummary(
                playlist = pl,
                trackCount = items.size,
                coverArtworkPath = items.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath
            )
        }
    }

    fun observeMediaStoreChanges(): Flow<Unit> = MediaStoreScanner.observeChanges(context)

    /**
     * Automatically scans local device storage via MediaStore and reconciles the Room cache
     * while preserving favorites, resume positions, play timestamps, and playlist memberships.
     */
    suspend fun syncDeviceMedia(scanAudio: Boolean, scanVideo: Boolean): List<MediaItemEntity> =
        withContext(Dispatchers.IO) {
            val currentSettings = settingsDao.getSettings() ?: PlayerSettingsEntity()
            val excluded = currentSettings.excludedFolderSet
            val updated = mutableListOf<MediaItemEntity>()
            if (scanAudio) {
                val foundAudio = MediaStoreScanner.scanAudio(
                    context = context,
                    minDurationMs = currentSettings.minAudioDurationMs,
                    excludedFolders = excluded
                )
                reconcileType(MediaType.AUDIO, foundAudio)
                updated.addAll(foundAudio)
            }
            if (scanVideo) {
                val foundVideo = MediaStoreScanner.scanVideo(
                    context = context,
                    excludedFolders = excluded
                )
                reconcileType(MediaType.VIDEO, foundVideo)
                updated.addAll(foundVideo)
            }
            updated
        }

    /**
     * Lazily generates and caches thumbnails for video items lacking a cached image,
     * keeping initial scans near-instant on large device libraries.
     */
    suspend fun warmMissingVideoThumbnails() = withContext(Dispatchers.IO) {
        val videos = mediaDao.getAllByType(MediaType.VIDEO.name)
        for (video in videos) {
            if (!video.artworkPath.isNullOrBlank() && File(video.artworkPath).exists()) continue
            val thumb = MediaStoreScanner.cacheThumbnailIfAvailable(
                context = context,
                uri = Uri.parse(video.uri),
                isVideo = true
            )
            if (!thumb.isNullOrBlank()) {
                mediaDao.updateArtworkPath(video.id, thumb)
            }
        }
    }

    private suspend fun reconcileType(type: MediaType, scanned: List<MediaItemEntity>) {
        val existingByUri = mediaDao.getAllByType(type.name).associateBy { it.uri }
        val seenUris = HashSet<String>(scanned.size)

        for (item in scanned) {
            seenUris.add(item.uri)
            val existing = existingByUri[item.uri]
            if (existing == null) {
                mediaDao.insert(item)
            } else {
                val keepCustom = existing.hasCustomMetadata
                val nextTitle = if (keepCustom) existing.title else item.title
                val nextArtist = if (keepCustom) existing.artist else item.artist
                val nextAlbum = if (keepCustom) existing.album else item.album
                val art = if (keepCustom) existing.artworkPath ?: item.artworkPath else (item.artworkPath ?: existing.artworkPath)
                if (
                    existing.title != nextTitle ||
                    existing.artist != nextArtist ||
                    existing.album != nextAlbum ||
                    existing.durationMs != item.durationMs ||
                    existing.artworkPath != art ||
                    existing.sizeBytes != item.sizeBytes ||
                    existing.folderName != item.folderName ||
                    existing.relativePath != item.relativePath
                ) {
                    mediaDao.updateMetadata(
                        id = existing.id,
                        title = nextTitle,
                        artist = nextArtist,
                        album = nextAlbum,
                        durationMs = item.durationMs,
                        artworkPath = art,
                        sizeBytes = item.sizeBytes,
                        folderName = item.folderName,
                        relativePath = item.relativePath
                    )
                }
            }
        }

        val currentSettings = settingsDao.getSettings()
        var clearLastId = false
        for (existing in existingByUri.values) {
            if (existing.uri !in seenUris && !existing.isManualImport) {
                mediaDao.deleteById(existing.id)
                existing.artworkPath?.let { path ->
                    if (!path.startsWith("content://")) {
                        runCatching { File(path).delete() }
                    }
                }
                if (currentSettings?.lastMediaId == existing.id) {
                    clearLastId = true
                }
            }
        }
        if (clearLastId && currentSettings != null) {
            settingsDao.upsert(currentSettings.copy(lastMediaId = null))
        }
    }

    data class ImportAudioResult(
        val imported: Int,
        val skippedDuplicates: Int,
        val failed: Int
    )

    suspend fun importAudioUris(uris: List<Uri>): ImportAudioResult = withContext(Dispatchers.IO) {
        var imported = 0
        var skipped = 0
        var failed = 0
        val resolver = context.contentResolver
        for (uri in uris) {
            runCatching {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val uriString = uri.toString()
            if (mediaDao.getByUri(uriString) != null) {
                skipped++
                continue
            }
            val extracted = runCatching {
                MetadataExtractor.extract(context, uri, MediaType.AUDIO)
            }.getOrNull()
            if (extracted == null || extracted.type != MediaType.AUDIO) {
                failed++
                continue
            }
            val entity = extracted.copy(
                folderName = extracted.folderName.ifBlank { "Imported" },
                isManualImport = true
            )
            val insertedId = mediaDao.insert(entity)
            if (insertedId > 0L) imported++ else skipped++
        }
        ImportAudioResult(imported = imported, skippedDuplicates = skipped, failed = failed)
    }

    suspend fun resolveOrImportExternalUri(uri: Uri, mimeType: String?): MediaItemEntity? =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val uriString = uri.toString()
            mediaDao.getByUri(uriString)?.let { return@withContext it }
            val resolvedMime = mimeType ?: runCatching { context.contentResolver.getType(uri) }.getOrNull()
            val guessedType = if (resolvedMime?.startsWith("video/") == true) MediaType.VIDEO else MediaType.AUDIO
            val extracted = runCatching {
                MetadataExtractor.extract(context, uri, guessedType)
            }.getOrNull() ?: MediaItemEntity(
                uri = uriString,
                mediaType = guessedType.name,
                title = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Opened Media",
                artist = if (guessedType == MediaType.VIDEO) "External Video" else "External Audio",
                album = "Opened With Hydrogen",
                durationMs = 0L,
                folderName = "Opened",
                isManualImport = true
            )
            val entity = extracted.copy(
                folderName = extracted.folderName.ifBlank { "Opened" },
                isManualImport = true
            )
            val insertedId = mediaDao.insert(entity)
            if (insertedId > 0L) entity.copy(id = insertedId) else mediaDao.getByUri(uriString)
        }

    suspend fun toggleFavorite(item: MediaItemEntity) = withContext(Dispatchers.IO) {
        mediaDao.updateFavorite(item.id, !item.isFavorite)
    }

    suspend fun recordPlaybackStart(id: Long, positionMs: Long) = withContext(Dispatchers.IO) {
        mediaDao.updatePlaybackProgress(id, positionMs.coerceAtLeast(0L), System.currentTimeMillis())
        val current = settingsDao.getSettings() ?: PlayerSettingsEntity()
        settingsDao.upsert(current.copy(lastMediaId = id))
    }

    suspend fun savePosition(id: Long, positionMs: Long) = withContext(Dispatchers.IO) {
        mediaDao.updatePosition(id, positionMs.coerceAtLeast(0L))
    }

    suspend fun updateCustomMetadata(
        item: MediaItemEntity,
        title: String,
        artist: String,
        album: String,
        newCoverUri: Uri?
    ): String? = withContext(Dispatchers.IO) {
        var resolvedArtwork = item.artworkPath
        if (newCoverUri != null) {
            val savedPath = persistCustomCoverArt(item.id, newCoverUri)
            if (savedPath != null) {
                resolvedArtwork = savedPath
            }
        }
        mediaDao.updateEditableMetadata(
            id = item.id,
            title = title.trim().ifBlank { item.title },
            artist = artist.trim().ifBlank { item.artist },
            album = album.trim().ifBlank { item.album },
            artworkPath = resolvedArtwork
        )
        resolvedArtwork
    }

    private fun persistCustomCoverArt(mediaId: Long, sourceUri: Uri): String? {
        return runCatching {
            val dir = File(context.filesDir, "custom_art").apply { mkdirs() }
            val target = File(dir, "cover_${mediaId}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            if (target.length() > 0L) target.absolutePath else {
                target.delete()
                null
            }
        }.getOrNull()
    }

    suspend fun removeFromLibrary(item: MediaItemEntity) = withContext(Dispatchers.IO) {
        mediaDao.deleteById(item.id)
        item.artworkPath?.let { path ->
            if (!path.startsWith("content://")) {
                runCatching { File(path).delete() }
            }
        }
        val current = settingsDao.getSettings()
        if (current?.lastMediaId == item.id) {
            settingsDao.upsert(current.copy(lastMediaId = null))
        }
    }

    suspend fun updateSettings(transform: (PlayerSettingsEntity) -> PlayerSettingsEntity) =
        withContext(Dispatchers.IO) {
            val current = settingsDao.getSettings() ?: PlayerSettingsEntity()
            settingsDao.upsert(transform(current))
        }

    // Playlist operations
    suspend fun createPlaylist(name: String): Long = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isEmpty()) return@withContext -1L
        playlistDao.insertPlaylist(PlaylistEntity(name = clean))
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) = withContext(Dispatchers.IO) {
        val clean = newName.trim()
        if (clean.isNotEmpty()) {
            playlistDao.renamePlaylist(playlistId, clean)
        }
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, mediaId: Long) = withContext(Dispatchers.IO) {
        val pos = playlistDao.nextPosition(playlistId)
        playlistDao.addTrack(
            PlaylistTrackCrossRef(playlistId = playlistId, mediaId = mediaId, position = pos)
        )
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, mediaId: Long) = withContext(Dispatchers.IO) {
        playlistDao.removeTrack(playlistId, mediaId)
    }

    suspend fun addTracksToPlaylist(playlistId: Long, mediaIds: List<Long>) = withContext(Dispatchers.IO) {
        var pos = playlistDao.nextPosition(playlistId)
        for (mediaId in mediaIds.distinct()) {
            playlistDao.addTrack(
                PlaylistTrackCrossRef(playlistId = playlistId, mediaId = mediaId, position = pos++)
            )
        }
    }

    suspend fun removeTracksFromLibrary(items: List<MediaItemEntity>) = withContext(Dispatchers.IO) {
        val current = settingsDao.getSettings()
        var clearLastId = false
        for (item in items) {
            mediaDao.deleteById(item.id)
            item.artworkPath?.let { path ->
                if (!path.startsWith("content://")) {
                    runCatching { File(path).delete() }
                }
            }
            if (current?.lastMediaId == item.id) {
                clearLastId = true
            }
        }
        if (clearLastId && current != null) {
            settingsDao.upsert(current.copy(lastMediaId = null))
        }
    }

    // Timestamp bookmarks for videos, podcasts, and long mixes
    fun observeBookmarks(mediaId: Long): Flow<List<MediaBookmarkEntity>> =
        bookmarkDao.observeForMedia(mediaId)

    suspend fun addBookmark(mediaId: Long, positionMs: Long, label: String): Long =
        withContext(Dispatchers.IO) {
            val clean = label.trim().ifBlank { "Bookmark" }
            bookmarkDao.insert(
                MediaBookmarkEntity(
                    mediaId = mediaId,
                    positionMs = positionMs.coerceAtLeast(0L),
                    label = clean
                )
            )
        }

    suspend fun deleteBookmark(id: Long) = withContext(Dispatchers.IO) {
        bookmarkDao.deleteById(id)
    }
}
