package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.net.Uri
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.playback.HydrogenPlaybackService
import java.io.File

/**
 * Frosted-ivory home-screen player widget with rounded album artwork
 * and Previous / Play-Pause / Next controls.
 */
class HydrogenMiniWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val views = buildViews(context, lastTitle, lastSubtitle, lastIsPlaying, lastArtworkRef)
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, views)
        }
    }

    companion object {
        @Volatile private var lastTitle: String = "Hydrogen"
        @Volatile private var lastSubtitle: String = "Tap to open player"
        @Volatile private var lastIsPlaying: Boolean = false
        @Volatile private var lastArtworkRef: String? = null
        @Volatile private var cachedBitmapRef: String? = null
        @Volatile private var cachedBitmap: Bitmap? = null

        fun updateAll(
            context: Context,
            title: String,
            subtitle: String,
            isPlaying: Boolean,
            artworkRef: String? = null
        ) {
            lastTitle = title.ifBlank { "Hydrogen" }
            lastSubtitle = subtitle.ifBlank { "Local Library" }
            lastIsPlaying = isPlaying
            lastArtworkRef = artworkRef

            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, HydrogenMiniWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val views = buildViews(context, lastTitle, lastSubtitle, lastIsPlaying, lastArtworkRef)
            for (id in ids) {
                manager.updateAppWidget(id, views)
            }
        }

        private fun buildViews(
            context: Context,
            title: String,
            subtitle: String,
            isPlaying: Boolean,
            artworkRef: String?
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.hydrogen_mini_widget)
            views.setTextViewText(R.id.widget_title, title)
            views.setTextViewText(R.id.widget_subtitle, subtitle)
            views.setImageViewResource(
                R.id.widget_play_pause,
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            )

            val artBitmap = loadRoundedArtworkBitmap(context, artworkRef, sizePx = 128)
            if (artBitmap != null) {
                views.setImageViewBitmap(R.id.widget_emblem, artBitmap)
            } else {
                views.setImageViewResource(R.id.widget_emblem, R.drawable.hydrogen_icon_emblem)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val openPending = PendingIntent.getActivity(
                context,
                100,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)

            val prevIntent = Intent(context, HydrogenPlaybackService::class.java).apply {
                action = HydrogenPlaybackService.ACTION_SKIP_PREVIOUS
            }
            val prevPending = PendingIntent.getService(
                context,
                103,
                prevIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_prev, prevPending)

            val toggleIntent = Intent(context, HydrogenPlaybackService::class.java).apply {
                action = HydrogenPlaybackService.ACTION_TOGGLE_PLAY
            }
            val togglePending = PendingIntent.getService(
                context,
                101,
                toggleIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_play_pause, togglePending)

            val nextIntent = Intent(context, HydrogenPlaybackService::class.java).apply {
                action = HydrogenPlaybackService.ACTION_SKIP_NEXT
            }
            val nextPending = PendingIntent.getService(
                context,
                102,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_next, nextPending)

            return views
        }

        private fun loadRoundedArtworkBitmap(
            context: Context,
            artworkRef: String?,
            sizePx: Int
        ): Bitmap? {
            if (artworkRef.isNullOrBlank()) return null
            val existing = cachedBitmap
            if (artworkRef == cachedBitmapRef && existing != null && !existing.isRecycled) {
                return existing
            }
            val result = runCatching {
                val decoded = when {
                    artworkRef.startsWith("content://") -> {
                        context.contentResolver.openInputStream(Uri.parse(artworkRef))?.use { input ->
                            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                            BitmapFactory.decodeStream(input, null, opts)
                        }
                    }
                    artworkRef.startsWith("file://") -> {
                        val path = Uri.parse(artworkRef).path ?: return null
                        decodeSampledFile(path, sizePx)
                    }
                    else -> decodeSampledFile(artworkRef, sizePx)
                } ?: return null

                val cropped = centerCropSquare(decoded, sizePx)
                if (cropped !== decoded) decoded.recycle()
                val rounded = applyRoundedCorners(cropped, sizePx * 0.22f)
                cropped.recycle()
                rounded
            }.getOrNull()
            if (result != null) {
                cachedBitmapRef = artworkRef
                cachedBitmap = result
            }
            return result
        }

        private fun decodeSampledFile(path: String, targetPx: Int): Bitmap? {
            val file = File(path)
            if (!file.exists() || file.length() == 0L) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > targetPx * 2 && bounds.outHeight / sample > targetPx * 2) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            return BitmapFactory.decodeFile(path, opts)
        }

        private fun centerCropSquare(src: Bitmap, sizePx: Int): Bitmap {
            val minSide = minOf(src.width, src.height).coerceAtLeast(1)
            val x = (src.width - minSide) / 2
            val y = (src.height - minSide) / 2
            val square = Bitmap.createBitmap(src, x, y, minSide, minSide)
            val scaled = Bitmap.createScaledBitmap(square, sizePx, sizePx, true)
            if (scaled !== square) square.recycle()
            return scaled
        }

        private fun applyRoundedCorners(src: Bitmap, radiusPx: Float): Bitmap {
            val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val rect = RectF(0f, 0f, src.width.toFloat(), src.height.toFloat())
            canvas.drawRoundRect(rect, radiusPx, radiusPx, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(src, 0f, 0f, paint)
            return out
        }
    }
}
