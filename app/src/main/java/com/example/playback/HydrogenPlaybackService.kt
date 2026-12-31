package com.example.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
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
import com.example.data.RoomReverbPreset
import com.example.widget.HydrogenMiniWidgetProvider

/**
 * Lightweight in-process bridge exposing ExoPlayer's audio session effects and
 * ExoPlayer-only controls (like skipSilenceEnabled) without leaking Activity contexts.
 */
object PlaybackEngineBridge {
    val effectsManager = AudioEffectsManager()
    val balanceProcessor = StereoBalanceAudioProcessor()
    @Volatile
    private var skipSilenceApplier: ((Boolean) -> Unit)? = null
    @Volatile
    private var pendingSkipSilence: Boolean = false
    @Volatile
    var autoResumeOnHeadset: Boolean = true
    @Volatile
    var lastTitle: String = "Hydrogen"
    @Volatile
    var lastPlaying: Boolean = false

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

    fun applyReverbPreset(preset: RoomReverbPreset) {
        effectsManager.applyReverbPreset(preset)
    }

    fun applyAudioBalance(balance: Float) {
        balanceProcessor.setBalance(balance)
    }

    fun getEqBands(): List<EqBandInfo> = effectsManager.getBandMetadata()
}

@OptIn(UnstableApi::class)
class HydrogenPlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var audioManager: AudioManager? = null
    private var audioDevicesInitialized = false
    private var wasPlayingBeforeDisconnect = false

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            if (!audioDevicesInitialized) {
                audioDevicesInitialized = true
                return
            }
            if (!PlaybackEngineBridge.autoResumeOnHeadset) return
            val hasOutputHeadset = addedDevices?.any { isHeadsetOrBluetoothOutput(it) } == true
            if (!hasOutputHeadset) return
            val player = mediaSession?.player ?: return
            if (player.currentMediaItem != null && !player.isPlaying &&
                (wasPlayingBeforeDisconnect || player.currentPosition > 0L)
            ) {
                wasPlayingBeforeDisconnect = false
                player.play()
                pushWidgetUpdate()
            }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            val lostHeadset = removedDevices?.any { isHeadsetOrBluetoothOutput(it) } == true
            if (lostHeadset && mediaSession?.player?.isPlaying == true) {
                wasPlayingBeforeDisconnect = true
            }
        }
    }

    private val widgetSyncListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) wasPlayingBeforeDisconnect = false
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
                        .setAudioProcessors(
                            arrayOf(
                                PlaybackEngineBridge.balanceProcessor,
                                TeeAudioProcessor(HydrogenAudioBufferSink())
                            )
                        )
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

        audioManager = getSystemService(AudioManager::class.java)
        runCatching {
            audioManager?.registerAudioDeviceCallback(audioDeviceCallback, Handler(Looper.getMainLooper()))
        }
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
            ACTION_SKIP_PREVIOUS -> {
                if (player != null) {
                    if (player.currentPosition > 3000L || !player.hasPreviousMediaItem()) {
                        player.seekTo(0L)
                    } else {
                        player.seekToPreviousMediaItem()
                    }
                    player.play()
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
        val title = metadata?.title?.toString() ?: "Hydrogen"
        PlaybackEngineBridge.lastTitle = title
        PlaybackEngineBridge.lastPlaying = player.isPlaying
        HydrogenMiniWidgetProvider.updateAll(
            context = this,
            title = title,
            subtitle = metadata?.artist?.toString() ?: "Local Library",
            isPlaying = player.isPlaying,
            artworkRef = metadata?.artworkUri?.toString()
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            HydrogenTileService.requestUpdate(this)
        }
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
        runCatching { audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback) }
        audioManager = null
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

    private fun isHeadsetOrBluetoothOutput(device: AudioDeviceInfo): Boolean {
        if (!device.isSink) return false
        return when (device.type) {
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> true
            else -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                (device.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                    device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
        }
    }

    companion object {
        const val ACTION_TOGGLE_PLAY = "com.example.action.TOGGLE_PLAY"
        const val ACTION_SKIP_NEXT = "com.example.action.SKIP_NEXT"
        const val ACTION_SKIP_PREVIOUS = "com.example.action.SKIP_PREVIOUS"
    }
}
