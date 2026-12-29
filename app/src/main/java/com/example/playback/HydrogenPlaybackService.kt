package com.example.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.TeeAudioProcessor
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.MainActivity
import com.example.R
import com.example.data.EqBandInfo
import com.example.data.EqPreset
import com.example.widget.HydrogenMiniWidgetProvider

/**
 * Lightweight in-process bridge exposing ExoPlayer's audio session effects and
 * ExoPlayer-only controls (like skipSilenceEnabled) without leaking Activity contexts.
 */
object PlaybackEngineBridge {
    val effectsManager = AudioEffectsManager()
    @Volatile
    private var skipSilenceApplier: ((Boolean) -> Unit)? = null
    @Volatile
    private var pendingSkipSilence: Boolean = false

    fun attachSkipSilence(applier: (Boolean) -> Unit) {
        skipSilenceApplier = applier
        applier(pendingSkipSilence)
    }

    fun detachSkipSilence() {
        skipSilenceApplier = null
    }

    fun setSkipSilence(enabled: Boolean) {
        pendingSkipSilence = enabled
        skipSilenceApplier?.invoke(enabled)
    }

    fun applyEqPreset(preset: EqPreset) {
        effectsManager.applyPreset(preset)
    }

    fun applyCustomEqBands(levelsMb: List<Int>) {
        effectsManager.applyCustomBands(levelsMb)
    }

    fun applyBassBoost(strength: Int) {
        effectsManager.applyBassBoost(strength)
    }

    fun applyLoudnessGain(gainMb: Int) {
        effectsManager.applyLoudnessGain(gainMb)
    }

    fun getEqBands(): List<EqBandInfo> = effectsManager.getBandMetadata()
}

@OptIn(UnstableApi::class)
class HydrogenPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    private val widgetSyncListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            pushWidgetUpdate()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            pushWidgetUpdate()
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            PlaybackEngineBridge.effectsManager.attach(audioSessionId)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelName(R.string.app_name)
            .build()
        notificationProvider.setSmallIcon(R.drawable.ic_hydrogen_notification)
        setMediaNotificationProvider(notificationProvider)

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean
            ): AudioSink {
                return runCatching {
                    DefaultAudioSink.Builder(context)
                        .setAudioProcessors(arrayOf(TeeAudioProcessor(HydrogenAudioBufferSink())))
                        .setEnableFloatOutput(enableFloatOutput)
                        .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                        .build()
                }.getOrElse {
                    DefaultAudioSink.Builder(context)
                        .setEnableFloatOutput(enableFloatOutput)
                        .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                        .build()
                }
            }
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        player.addListener(widgetSyncListener)
        PlaybackEngineBridge.effectsManager.attach(player.audioSessionId)
        PlaybackEngineBridge.attachSkipSilence { enabled ->
            player.skipSilenceEnabled = enabled
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val sessionActivity = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivity)
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val player = mediaSession?.player
        when (intent?.action) {
            ACTION_TOGGLE_PLAY -> {
                if (player != null) {
                    if (player.isPlaying) player.pause() else player.play()
                    pushWidgetUpdate()
                }
            }
            ACTION_SKIP_NEXT -> {
                if (player != null && player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                    player.play()
                    pushWidgetUpdate()
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun pushWidgetUpdate() {
        val player = mediaSession?.player ?: return
        val metadata = player.currentMediaItem?.mediaMetadata
        HydrogenMiniWidgetProvider.updateAll(
            context = this,
            title = metadata?.title?.toString() ?: "Hydrogen",
            subtitle = metadata?.artist?.toString() ?: "Local Library",
            isPlaying = player.isPlaying
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        BassEnergyBus.reset()
        PlaybackEngineBridge.detachSkipSilence()
        PlaybackEngineBridge.effectsManager.release()
        mediaSession?.run {
            player.removeListener(widgetSyncListener)
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_TOGGLE_PLAY = "com.example.action.TOGGLE_PLAY"
        const val ACTION_SKIP_NEXT = "com.example.action.SKIP_NEXT"
    }
}
