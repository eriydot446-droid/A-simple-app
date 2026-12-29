package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.nio.charset.Charset

/**
 * Parses synced .lrc lyric files, best-effort embedded ID3v2 USLT lyrics,
 * and auto-discovers sidecar .srt/.vtt/.ass subtitles for local videos.
 */
object LyricsParser {
    private val timeRegex = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")

    fun parse(raw: String): List<LyricLine> {
        if (raw.isBlank()) return emptyList()
        val lines = mutableListOf<LyricLine>()
        var hasTimestamp = false

        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val matches = timeRegex.findAll(trimmed).toList()
            if (matches.isNotEmpty()) {
                hasTimestamp = true
                val text = trimmed.replace(timeRegex, "").trim()
                if (text.isNotEmpty()) {
                    for (m in matches) {
                        val min = m.groupValues[1].toLongOrNull() ?: 0L
                        val sec = m.groupValues[2].toLongOrNull() ?: 0L
                        val fracRaw = m.groupValues.getOrNull(3).orEmpty()
                        val fracMs = when (fracRaw.length) {
                            0 -> 0L
                            1 -> fracRaw.toLong() * 100L
                            2 -> fracRaw.toLong() * 10L
                            else -> fracRaw.take(3).toLong()
                        }
                        lines.add(LyricLine(min * 60_000L + sec * 1_000L + fracMs, text))
                    }
                }
            }
        }

        return if (hasTimestamp) {
            lines.sortedBy { it.timestampMs }
        } else {
            raw.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("[") }
                .mapIndexed { idx, txt -> LyricLine(idx * -1L - 1L, txt) }
                .toList()
        }
    }

    fun activeLineIndex(
        lines: List<LyricLine>,
        positionMs: Long,
        offsetMs: Long = 0L
    ): Int {
        if (lines.isEmpty() || lines.first().timestampMs < 0L) return -1
        val adjusted = positionMs + offsetMs
        var idx = -1
        for (i in lines.indices) {
            if (lines[i].timestampMs <= adjusted + 150L) {
                idx = i
            } else {
                break
            }
        }
        return idx
    }

    fun loadForTrack(context: Context, item: MediaItemEntity): List<LyricLine> {
        if (item.isVideo) return emptyList()
        val uri = runCatching { Uri.parse(item.uri) }.getOrNull() ?: return emptyList()

        // 1. Check for a sidecar .lrc file alongside the audio file when path is accessible.
        val sidecar = findSidecarFile(context, uri, listOf("lrc"))
        if (sidecar != null) {
            val text = runCatching { sidecar.readText() }.getOrNull()
            if (!text.isNullOrBlank()) {
                val parsed = parse(text)
                if (parsed.isNotEmpty()) return parsed
            }
        }

        // 2. Best-effort embedded ID3v2 USLT lyric frame extraction (MP3 files).
        val embedded = readEmbeddedId3Lyrics(context, uri)
        if (!embedded.isNullOrBlank()) {
            val parsed = parse(embedded)
            if (parsed.isNotEmpty()) return parsed
        }

        return emptyList()
    }

    fun findSidecarSubtitle(context: Context, videoUri: Uri): Uri? {
        val file = findSidecarFile(context, videoUri, listOf("srt", "vtt", "ass")) ?: return null
        return Uri.fromFile(file)
    }

    fun loadFromUri(context: Context, uri: Uri): List<LyricLine> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BufferedReader(InputStreamReader(stream)).use { reader ->
                parse(reader.readText())
            }
        }.orEmpty()
    }.getOrDefault(emptyList())

    /**
     * Lightweight ID3v2 USLT frame scanner for embedded unsynced/LRC-formatted lyrics.
     * Reads only the ID3 header tag bytes without buffering the full media file.
     */
    private fun readEmbeddedId3Lyrics(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val header = ByteArray(10)
            if (stream.read(header) < 10) return null
            if (header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) {
                return null
            }
            val versionMajor = header[3].toInt() and 0xFF
            val tagSize = ((header[6].toInt() and 0x7F) shl 21) or
                ((header[7].toInt() and 0x7F) shl 14) or
                ((header[8].toInt() and 0x7F) shl 7) or
                (header[9].toInt() and 0x7F)
            val safeSize = tagSize.coerceIn(0, 512 * 1024)
            if (safeSize <= 10) return null
            val data = ByteArray(safeSize)
            var readTotal = 0
            while (readTotal < safeSize) {
                val n = stream.read(data, readTotal, safeSize - readTotal)
                if (n <= 0) break
                readTotal += n
            }
            var pos = 0
            while (pos + 10 <= readTotal) {
                val frameId = String(data, pos, 4, Charsets.ISO_8859_1)
                if (frameId.all { it == '\u0000' }) break
                val frameSize = if (versionMajor >= 4) {
                    ((data[pos + 4].toInt() and 0x7F) shl 21) or
                        ((data[pos + 5].toInt() and 0x7F) shl 14) or
                        ((data[pos + 6].toInt() and 0x7F) shl 7) or
                        (data[pos + 7].toInt() and 0x7F)
                } else {
                    ((data[pos + 4].toInt() and 0xFF) shl 24) or
                        ((data[pos + 5].toInt() and 0xFF) shl 16) or
                        ((data[pos + 6].toInt() and 0xFF) shl 8) or
                        (data[pos + 7].toInt() and 0xFF)
                }
                val contentStart = pos + 10
                if (frameSize <= 0 || contentStart + frameSize > readTotal) break
                if (frameId == "USLT" && frameSize > 4) {
                    return decodeUsltFrame(data, contentStart, frameSize)
                }
                pos = contentStart + frameSize
            }
            null
        }
    }.getOrNull()

    private fun decodeUsltFrame(data: ByteArray, start: Int, length: Int): String? {
        val encodingByte = data[start].toInt() and 0xFF
        val charset: Charset = when (encodingByte) {
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            3 -> Charsets.UTF_8
            else -> Charsets.ISO_8859_1
        }
        val bodyStart = start + 4 // skip encoding (1) + language (3)
        val end = start + length
        if (bodyStart >= end) return null
        val isDoubleByteNull = encodingByte == 1 || encodingByte == 2
        var textStart = bodyStart
        if (isDoubleByteNull) {
            var i = bodyStart
            while (i + 1 < end) {
                if (data[i] == 0.toByte() && data[i + 1] == 0.toByte()) {
                    textStart = i + 2
                    break
                }
                i += 2
            }
        } else {
            var i = bodyStart
            while (i < end) {
                if (data[i] == 0.toByte()) {
                    textStart = i + 1
                    break
                }
                i++
            }
        }
        if (textStart >= end) return null
        return String(data, textStart, end - textStart, charset).trim().takeIf { it.isNotEmpty() }
    }

    @Suppress("DEPRECATION")
    private fun findSidecarFile(context: Context, uri: Uri, extensions: List<String>): File? = runCatching {
        val projection = arrayOf(MediaStore.MediaColumns.DATA)
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val path = cursor.getString(0) ?: return null
                val dot = path.lastIndexOf('.')
                if (dot > 0) {
                    val base = path.substring(0, dot)
                    for (ext in extensions) {
                        val candidate = File("$base.$ext")
                        if (candidate.exists() && candidate.canRead()) return candidate
                    }
                }
            }
        }
        null
    }.getOrNull()
}
