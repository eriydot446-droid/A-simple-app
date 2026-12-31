package com.example.util

import com.example.data.MediaItemEntity

/**
 * Pure Kotlin serializer/parser for portable `.m3u` / `.m3u8` playlists.
 */
object M3uPlaylistHelper {

    data class M3uEntry(
        val uriOrPath: String,
        val titleHint: String? = null
    )

    fun export(playlistName: String, tracks: List<MediaItemEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("#EXTM3U")
        sb.appendLine("#PLAYLIST:$playlistName")
        for (track in tracks) {
            val sec = (track.durationMs / 1000L).coerceAtLeast(0L)
            val label = if (track.artist.isNotBlank() && track.artist != "Unknown Artist") {
                "${track.artist} - ${track.title}"
            } else {
                track.title
            }
            sb.appendLine("#EXTINF:$sec,$label")
            sb.appendLine(track.uri)
        }
        return sb.toString()
    }

    fun parse(content: String): Pair<String?, List<M3uEntry>> {
        var playlistName: String? = null
        var pendingTitle: String? = null
        val entries = mutableListOf<M3uEntry>()

        for (rawLine in content.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            when {
                line.startsWith("#PLAYLIST:") -> {
                    playlistName = line.removePrefix("#PLAYLIST:").trim().takeIf { it.isNotEmpty() }
                }
                line.startsWith("#EXTINF:") -> {
                    pendingTitle = line.substringAfter(',', missingDelimiterValue = "").trim().ifBlank { null }
                }
                line.startsWith("#") -> Unit
                else -> {
                    entries.add(M3uEntry(uriOrPath = line, titleHint = pendingTitle))
                    pendingTitle = null
                }
            }
        }
        return playlistName to entries
    }

    fun matchEntriesToLibrary(
        entries: List<M3uEntry>,
        library: List<MediaItemEntity>
    ): List<MediaItemEntity> {
        val byUri = library.associateBy { it.uri }
        val byTitle = library.associateBy { it.title.trim().lowercase() }
        val matched = mutableListOf<MediaItemEntity>()
        val seenIds = mutableSetOf<Long>()

        for (entry in entries) {
            val exact = byUri[entry.uriOrPath]
            val byFileName = if (exact == null) {
                val baseName = entry.uriOrPath.substringAfterLast('/').substringAfterLast('\\')
                    .substringBeforeLast('.').trim().lowercase()
                if (baseName.isNotEmpty()) byTitle[baseName] else null
            } else null
            val byHint = if (exact == null && byFileName == null && !entry.titleHint.isNullOrBlank()) {
                val hintTitle = entry.titleHint.substringAfter(" - ", entry.titleHint).trim().lowercase()
                byTitle[hintTitle]
            } else null

            val found = exact ?: byFileName ?: byHint
            if (found != null && seenIds.add(found.id)) {
                matched.add(found)
            }
        }
        return matched
    }
}
