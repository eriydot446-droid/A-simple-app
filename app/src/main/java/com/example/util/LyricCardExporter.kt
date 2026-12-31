package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Generates a minimal, luxury cream-and-gold editorial lyric quote card PNG
 * and shares it through Android's system share sheet using FileProvider.
 */
object LyricCardExporter {

    suspend fun shareLyricCard(
        context: Context,
        lyricLine: String,
        trackTitle: String,
        artist: String,
        isDark: Boolean,
        accentArgb: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val file = runCatching {
            val bitmap = renderCardBitmap(
                lyricLine = lyricLine.trim(),
                trackTitle = trackTitle.trim().ifBlank { "Untitled" },
                artist = artist.trim().ifBlank { "Unknown Artist" },
                isDark = isDark,
                accentArgb = accentArgb
            )
            val dir = File(context.cacheDir, "lyric_cards").apply { mkdirs() }
            dir.listFiles()?.forEach { old ->
                if (System.currentTimeMillis() - old.lastModified() > 24L * 60 * 60 * 1000) {
                    old.delete()
                }
            }
            val out = File(dir, "hydrogen_lyric_${System.currentTimeMillis()}.png")
            out.outputStream().use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
            }
            bitmap.recycle()
            out
        }.getOrNull() ?: return@withContext false

        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }.getOrNull() ?: return@withContext false

        withContext(Dispatchers.Main) {
            runCatching {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "“$lyricLine” — $trackTitle · $artist")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(intent, "Share lyric card")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }.isSuccess
        }
    }

    private fun renderCardBitmap(
        lyricLine: String,
        trackTitle: String,
        artist: String,
        isDark: Boolean,
        accentArgb: Int
    ): Bitmap {
        val size = 1080
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgTop = if (isDark) 0xFF131110.toInt() else 0xFFFAF6F0.toInt()
        val bgBottom = if (isDark) 0xFF1D1916.toInt() else 0xFFF1E9DE.toInt()
        val inkColor = if (isDark) 0xFFF7F2EA.toInt() else 0xFF1C1917.toInt()
        val mutedColor = if (isDark) 0xFFA89F94.toInt() else 0xFF78716C.toInt()
        val cardColor = if (isDark) 0xFF221E1B.toInt() else 0xFFFFFCF7.toInt()

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, size.toFloat(), size.toFloat(), bgTop, bgBottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), bgPaint)

        // Subtle inner corner frame
        val cardRect = RectF(72f, 72f, size - 72f, size - 72f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardColor }
        canvas.drawRoundRect(cardRect, 56f, 56f, cardPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (accentArgb and 0x00FFFFFF) or 0x55000000
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, 56f, 56f, borderPaint)

        // Subtle top brand label
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
            textSize = 28f
            letterSpacing = 0.22f
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        canvas.drawText("HYDROGEN", 140f, 178f, brandPaint)

        // Ornamental opening quote mark
        val quoteMarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (accentArgb and 0x00FFFFFF) or 0x66000000
            textSize = 160f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText("“", 128f, 340f, quoteMarkPaint)

        // Lyric quote body
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = when {
                lyricLine.length > 110 -> 44f
                lyricLine.length > 70 -> 54f
                else -> 64f
            }
            typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        }
        val maxTextWidth = size - 280
        val layout = StaticLayout.Builder.obtain(lyricLine, 0, lyricLine.length, textPaint, maxTextWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(16f, 1.0f)
            .build()

        val textTop = ((size - layout.height) / 2f).coerceIn(300f, 440f)
        canvas.save()
        canvas.translate(140f, textTop)
        layout.draw(canvas)
        canvas.restore()

        // Hairline divider
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (accentArgb and 0x00FFFFFF) or 0x66000000
            strokeWidth = 2.5f
        }
        canvas.drawLine(140f, 845f, 320f, 845f, divPaint)

        // Track metadata footer
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 36f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(trackTitle.take(36), 140f, 905f, titlePaint)
        canvas.drawText(artist.take(42), 140f, 950f, artistPaint)

        return bitmap
    }
}
