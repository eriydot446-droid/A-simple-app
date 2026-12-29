package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.playback.HydrogenPlaybackService

/**
 * Lightweight frosted-ivory home-screen mini-player widget for Hydrogen.
 */
class HydrogenMiniWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            appWidgetManager.updateAppWidget(id, buildViews(context, lastTitle, lastSubtitle, lastIsPlaying))
        }
    }

    companion object {
        @Volatile private var lastTitle: String = "Hydrogen"
        @Volatile private var lastSubtitle: String = "Tap to open player"
        @Volatile private var lastIsPlaying: Boolean = false

        fun updateAll(
            context: Context,
            title: String,
            subtitle: String,
            isPlaying: Boolean
        ) {
            lastTitle = title.ifBlank { "Hydrogen" }
            lastSubtitle = subtitle.ifBlank { "Local Library" }
            lastIsPlaying = isPlaying

            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, HydrogenMiniWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            val views = buildViews(context, lastTitle, lastSubtitle, lastIsPlaying)
            for (id in ids) {
                manager.updateAppWidget(id, views)
            }
        }

        private fun buildViews(
            context: Context,
            title: String,
            subtitle: String,
            isPlaying: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.hydrogen_mini_widget)
            views.setTextViewText(R.id.widget_title, title)
            views.setTextViewText(R.id.widget_subtitle, subtitle)
            views.setImageViewResource(
                R.id.widget_play_pause,
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            )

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
    }
}
