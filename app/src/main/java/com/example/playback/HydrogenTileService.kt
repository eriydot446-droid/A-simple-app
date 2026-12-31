package com.example.playback

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.example.MainActivity

/**
 * Android Quick Settings tile letting listeners toggle Hydrogen playback
 * straight from the notification shade.
 */
@RequiresApi(Build.VERSION_CODES.N)
class HydrogenTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        refreshTile()
    }

    override fun onClick() {
        super.onClick()
        val hasActive = PlaybackEngineBridge.lastTitle.isNotBlank() && PlaybackEngineBridge.lastTitle != "Hydrogen"
        if (hasActive) {
            val intent = Intent(this, HydrogenPlaybackService::class.java).apply {
                action = HydrogenPlaybackService.ACTION_TOGGLE_PLAY
            }
            runCatching {
                ContextCompat.startForegroundService(this, intent)
            }.onFailure {
                runCatching { startService(intent) }
            }
            val nextPlaying = !PlaybackEngineBridge.lastPlaying
            PlaybackEngineBridge.lastPlaying = nextPlaying
            refreshTile()
        } else {
            val openIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startActivityAndCollapse(
                    android.app.PendingIntent.getActivity(
                        this,
                        42,
                        openIntent,
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(openIntent)
            }
        }
    }

    private fun refreshTile() {
        val tile = qsTile ?: return
        val playing = PlaybackEngineBridge.lastPlaying
        tile.label = "Hydrogen"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (playing) "Playing · ${PlaybackEngineBridge.lastTitle}" else "Paused"
        }
        tile.state = if (playing) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    companion object {
        fun requestUpdate(context: Context) {
            runCatching {
                requestListeningState(context, ComponentName(context, HydrogenTileService::class.java))
            }
        }
    }
}
