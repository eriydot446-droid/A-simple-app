package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import androidx.core.graphics.ColorUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Extracts a refined, muted warm tint from the active album artwork so the listening room
 * and bass-reactive edge lighting harmonize with the music without garish saturation.
 */
object ArtworkPaletteExtractor {

    private val champagneFallback = Color.parseColor("#DEC48E")

    suspend fun extractWarmAccentArgb(context: Context, artworkPath: String?): Int? =
        withContext(Dispatchers.IO) {
            if (artworkPath.isNullOrBlank()) return@withContext null
            val bitmap = decodeSmallBitmap(context, artworkPath) ?: return@withContext null
            try {
                var rSum = 0L
                var gSum = 0L
                var bSum = 0L
                var count = 0L
                val stepX = (bitmap.width / 12).coerceAtLeast(1)
                val stepY = (bitmap.height / 12).coerceAtLeast(1)
                var x = 0
                while (x < bitmap.width) {
                    var y = 0
                    while (y < bitmap.height) {
                        val px = bitmap.getPixel(x, y)
                        val r = Color.red(px)
                        val g = Color.green(px)
                        val b = Color.blue(px)
                        val lum = (r * 0.299 + g * 0.587 + b * 0.114)
                        if (lum in 32.0..228.0) {
                            rSum += r
                            gSum += g
                            bSum += b
                            count++
                        }
                        y += stepY
                    }
                    x += stepX
                }
                if (count == 0L) return@withContext null
                val avg = Color.rgb((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt())
                // Gently harmonize toward luminous champagne so hues always remain quiet and luxurious.
                val hsl = FloatArray(3)
                ColorUtils.colorToHSL(avg, hsl)
                hsl[1] = hsl[1].coerceIn(0.18f, 0.44f)
                hsl[2] = hsl[2].coerceIn(0.56f, 0.78f)
                val softened = ColorUtils.HSLToColor(hsl)
                ColorUtils.blendARGB(softened, champagneFallback, 0.35f)
            } finally {
                bitmap.recycle()
            }
        }

    private fun decodeSmallBitmap(context: Context, artworkPath: String): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
        when {
            artworkPath.startsWith("content://") || artworkPath.startsWith("file://") -> {
                context.contentResolver.openInputStream(Uri.parse(artworkPath))?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                }
            }
            else -> {
                val file = File(artworkPath)
                if (file.exists()) BitmapFactory.decodeFile(file.absolutePath, opts) else null
            }
        }
    }.getOrNull()
}
