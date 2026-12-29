package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.AppIconStyle
import com.example.data.AppThemeMode
import com.example.data.ArtworkPaletteExtractor
import com.example.data.AudioQualityInfo
import com.example.data.EdgeLightIntensity
import com.example.data.EqBandInfo
import com.example.data.EqPreset
import com.example.data.HomeSortMode
import com.example.data.HydrogenDatabase
import com.example.data.HydrogenTab
import com.example.data.LibraryFilter
import com.example.data.LyricsParser
import com.example.data.LyricLine
import com.example.data.MediaItemEntity
import com.example.data.MediaRepository
import com.example.data.MediaTrackInfo
import com.example.data.MusicBrowseMode
import com.example.data.OrientationLockMode
import com.example.data.PlayerSettingsEntity
import com.example.data.PlaylistSummary
import com.example.data.PlaylistTrackCrossRef
import com.example.data.RepeatModeState
import com.example.data.SleepTimerOption
import com.example.data.SmartPlaylistKind
import com.example.data.SubtitleSizeOption
import com.example.data.ThemeAccent
import com.example.data.VideoAspectMode
import com.example.data.VideoBrowseMode
import com.example.playback.BassEnergyBus
import com.example.playback.HydrogenPlaybackService
import com.example.playback.PlaybackEngineBridge
import com.example.util.AppIconSwitcher
import com.example.widget.HydrogenMiniWidgetProvider
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

data class HydrogenUiState(
    val currentTab: HydrogenTab = HydrogenTab.HOME,
    val hasPlayedOpening: Boolean = false,
    val allMedia: List<MediaItemEntity> = emptyList(),
    val settings: PlayerSettingsEntity = PlayerSettingsEntity(),
    val playlists: List<PlaylistSummary> = emptyList(),
    val playlistRefs: List<PlaylistTrackCrossRef> = emptyList(),
    val activePlaylistId: Long? = null,
    val activeSmartPlaylist: SmartPlaylistKind? = null,
    val activeMedia: MediaItemEntity? = null,
    val queue: List<MediaItemEntity> = emptyList(),
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bassEnergy: Float = 0f,
    val isScanning: Boolean = false,
    val hasCompletedInitialScan: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val hasVideoPermission: Boolean = false,
    val hasPartialVisualPermission: Boolean = false,
    val videoAspectMode: VideoAspectMode = VideoAspectMode.FIT,
    val isVideoFullscreen: Boolean = false,
    val isInPipMode: Boolean = false,
    val homeSearchQuery: String = "",
    val musicSearchQuery: String = "",
    val musicFilter: LibraryFilter = LibraryFilter.ALL,
    val musicBrowseMode: MusicBrowseMode = MusicBrowseMode.ALL,
    val selectedMusicGroup: String? = null,
    val videoSearchQuery: String = "",
    val videoFilter: LibraryFilter = LibraryFilter.ALL,
    val videoBrowseMode: VideoBrowseMode = VideoBrowseMode.ALL,
    val selectedVideoFolder: String? = null,
    val availableFolders: List<String> = emptyList(),
    val showAllHomeItems: Boolean = false,
    val artworkAccentArgb: Int? = null,
    val lyrics: List<LyricLine> = emptyList(),
    val showLyricsInline: Boolean = false,
    val showMusicLibrarySheet: Boolean = false,
    val showQueueSheet: Boolean = false,
    val showEqSheet: Boolean = false,
    val showFullLyricsSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showSleepSheet: Boolean = false,
    val showTracksSheet: Boolean = false,
    val editingMetadataItem: MediaItemEntity? = null,
    val pendingMetadataCoverUri: Uri? = null,
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepRemainingSec: Int = 0,
    val isSleepFadingOut: Boolean = false,
    val audioQuality: AudioQualityInfo? = null,
    val eqBands: List<EqBandInfo> = emptyList(),
    val abLoopStartMs: Long? = null,
    val abLoopEndMs: Long? = null,
    val videoOrientationLock: OrientationLockMode = OrientationLockMode.AUTO,
    val isHoldSpeedBoostActive: Boolean = false,
    val availableAudioTracks: List<MediaTrackInfo> = emptyList(),
    val availableSubtitleTracks: List<MediaTrackInfo> = emptyList(),
    val externalSubtitleUri: String? = null,
    val statusNotice: String? = null,
    val errorItem: MediaItemEntity? = null,
    val errorMessage: String? = null
) {
    val hasAnyMediaPermission: Boolean
        get() = hasAudioPermission || hasVideoPermission || hasPartialVisualPermission

    val audioItems: List<MediaItemEntity>
        get() = allMedia.filter { !it.isVideo }

    val videoItems: List<MediaItemEntity>
        get() = allMedia.filter { it.isVideo }

    val continueItem: MediaItemEntity?
        get() = activeMedia
            ?: settings.lastMediaId?.let { id -> allMedia.firstOrNull { it.id == id } }
            ?: allMedia.filter { it.lastPlayedAt != null }.maxByOrNull { it.lastPlayedAt ?: 0L }

    val sortedHomeMediaItems: List<MediaItemEntity>
        get() = when (settings.sortMode) {
            HomeSortMode.RECENTLY_PLAYED -> allMedia.sortedByDescending { it.lastPlayedAt ?: it.addedAt }
            HomeSortMode.RECENTLY_ADDED -> allMedia.sortedByDescending { it.addedAt }
            HomeSortMode.TITLE -> allMedia.sortedBy { it.title.lowercase() }
        }

    val homeMediaItems: List<MediaItemEntity>
        get() {
            val all = sortedHomeMediaItems
            val limit = settings.homeLimitCount
            return if (showAllHomeItems || limit <= 0 || all.size <= limit) all else all.take(limit)
        }

    val homeSearchResults: List<MediaItemEntity>
        get() = if (homeSearchQuery.isBlank()) {
            emptyList()
        } else {
            allMedia.filter { matchesQuery(it, homeSearchQuery) }
                .sortedByDescending { it.lastPlayedAt ?: it.addedAt }
        }

    fun smartPlaylistTracks(kind: SmartPlaylistKind): List<MediaItemEntity> = when (kind) {
        SmartPlaylistKind.MOST_PLAYED -> audioItems
            .filter { it.playCount > 0 }
            .sortedWith(compareByDescending<MediaItemEntity> { it.playCount }.thenByDescending { it.lastPlayedAt ?: 0L })
        SmartPlaylistKind.RECENTLY_ADDED -> audioItems
            .sortedByDescending { it.addedAt }
            .take(40)
        SmartPlaylistKind.FAVORITES -> audioItems
            .filter { it.isFavorite }
            .sortedBy { it.title.lowercase() }
        SmartPlaylistKind.RECENTLY_PLAYED -> audioItems
            .filter { it.lastPlayedAt != null }
            .sortedByDescending { it.lastPlayedAt ?: 0L }
            .take(40)
    }

    val currentPlaybackSpeed: Float
        get() = if (activeMedia?.isVideo == true) settings.videoPlaybackSpeed else settings.musicPlaybackSpeed

    val musicGroups: List<Pair<String, Int>>
        get() = when (musicBrowseMode) {
            MusicBrowseMode.ARTISTS -> audioItems.groupBy { it.artist.ifBlank { "Unknown Artist" } }
                .map { it.key to it.value.size }.sortedBy { it.first.lowercase() }
            MusicBrowseMode.ALBUMS -> audioItems.groupBy { it.album.ifBlank { "Unknown Album" } }
                .map { it.key to it.value.size }.sortedBy { it.first.lowercase() }
            MusicBrowseMode.FOLDERS -> audioItems.groupBy { it.displayFolder }
                .map { it.key to it.value.size }.sortedBy { it.first.lowercase() }
            else -> emptyList()
        }

    val videoFolders: List<Pair<String, Int>>
        get() = videoItems.groupBy { it.displayFolder }
            .map { it.key to it.value.size }
            .sortedBy { it.first.lowercase() }

    val filteredAudioItems: List<MediaItemEntity>
        get() {
            val base = when (musicBrowseMode) {
                MusicBrowseMode.ALL -> audioItems
                MusicBrowseMode.FAVORITES -> audioItems.filter { it.isFavorite }
                MusicBrowseMode.PLAYLISTS -> {
                    val smart = activeSmartPlaylist
                    if (smart != null) {
                        smartPlaylistTracks(smart)
                    } else {
                        val pid = activePlaylistId ?: return emptyList()
                        val orderedIds = playlistRefs.filter { it.playlistId == pid }
                            .sortedBy { it.position }
                            .map { it.mediaId }
                        val byId = audioItems.associateBy { it.id }
                        orderedIds.mapNotNull { byId[it] }
                    }
                }
                MusicBrowseMode.ARTISTS -> {
                    val group = selectedMusicGroup ?: return audioItems
                    audioItems.filter { it.artist.ifBlank { "Unknown Artist" } == group }
                }
                MusicBrowseMode.ALBUMS -> {
                    val group = selectedMusicGroup ?: return audioItems
                    audioItems.filter { it.album.ifBlank { "Unknown Album" } == group }
                }
                MusicBrowseMode.FOLDERS -> {
                    val group = selectedMusicGroup ?: return audioItems
                    audioItems.filter { it.displayFolder == group }
                }
            }
            return base.filter { matchesQuery(it, musicSearchQuery) }
        }

    val filteredVideoItems: List<MediaItemEntity>
        get() {
            val base = when (videoBrowseMode) {
                VideoBrowseMode.ALL -> videoItems
                VideoBrowseMode.FAVORITES -> videoItems.filter { it.isFavorite }
                VideoBrowseMode.FOLDERS -> {
                    val folder = selectedVideoFolder
                    if (folder == null) videoItems else videoItems.filter { it.displayFolder == folder }
                }
            }
            return base.filter { matchesQuery(it, videoSearchQuery) }
        }

    val currentProgress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val activeLyricIndex: Int
        get() = LyricsParser.activeLineIndex(lyrics, positionMs, settings.lyricsOffsetMs)

    val isSleepTimerActive: Boolean
        get() = sleepTimerOption != SleepTimerOption.OFF

    private fun matchesQuery(item: MediaItemEntity, query: String): Boolean {
        if (query.isBlank()) return true
        val q = query.trim().lowercase()
        return item.title.lowercase().contains(q) ||
            item.artist.lowercase().contains(q) ||
            item.album.lowercase().contains(q) ||
            item.displayFolder.lowercase().contains(q)
    }
}

class HydrogenViewModel(application: Application) : AndroidViewModel(application) {

    private val database = HydrogenDatabase.getInstance(application)
    private val repository = MediaRepository(application, database)

    private val _uiState = MutableStateFlow(HydrogenUiState())
    val uiState: StateFlow<HydrogenUiState> = _uiState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var _controller: MediaController? = null
    val playerController: Player?
        get() = _controller

    private val _playerReady = MutableStateFlow<Player?>(null)
    val playerReady: StateFlow<Player?> = _playerReady.asStateFlow()

    private var tickerJob: Job? = null
    private var sleepJob: Job? = null
    private var observerJob: Job? = null
    private var thumbnailWarmJob: Job? = null
    private var noticeJob: Job? = null
    private var crossfadeJob: Job? = null
    private var lastSavedPositionMs = 0L
    private var lastSaveWallMs = 0L
    private var lastPaletteArtworkPath: String? = null
    private var lastLyricsTrackId: Long? = null
    private var pendingPlayRequest: Pair<MediaItemEntity, List<MediaItemEntity>>? = null
    private var autoCrossfadeTriggeredForId: Long? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
            pushWidgetUpdate()
            if (!isPlaying) {
                BassEnergyBus.reset()
                _uiState.update { it.copy(bassEnergy = 0f) }
                persistCurrentPosition()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val state = _uiState.value
            if (
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
                state.sleepTimerOption == SleepTimerOption.END_OF_TRACK
            ) {
                _controller?.pause()
                _controller?.volume = 1f
                _uiState.update {
                    it.copy(
                        sleepTimerOption = SleepTimerOption.OFF,
                        sleepRemainingSec = 0,
                        isPlaying = false
                    )
                }
                showTransientNotice("Sleep timer ended playback")
            }

            val mediaId = mediaItem?.mediaId?.toLongOrNull() ?: return
            val matched = _uiState.value.allMedia.firstOrNull { it.id == mediaId } ?: return
            if (
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
                matched.isVideo &&
                !state.settings.autoPlayNextVideo
            ) {
                _controller?.pause()
                return
            }
            autoCrossfadeTriggeredForId = null
            _uiState.update {
                it.copy(
                    activeMedia = matched,
                    durationMs = matched.durationMs.coerceAtLeast(_controller?.duration?.coerceAtLeast(0L) ?: 0L),
                    positionMs = _controller?.currentPosition?.coerceAtLeast(0L) ?: 0L,
                    abLoopStartMs = null,
                    abLoopEndMs = null,
                    externalSubtitleUri = null
                )
            }
            applySpeedForActive(_uiState.value.settings, matched)
            loadArtworkAccentAndLyrics(matched)
            refreshAvailableTracks()
            pushWidgetUpdate()
            viewModelScope.launch {
                repository.recordPlaybackStart(matched.id, 0L)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val ctrl = _controller ?: return
            val dur = ctrl.duration.takeIf { it > 0L } ?: _uiState.value.activeMedia?.durationMs ?: 0L
            _uiState.update {
                it.copy(
                    durationMs = dur,
                    positionMs = ctrl.currentPosition.coerceAtLeast(0L)
                )
            }
            if (playbackState == Player.STATE_READY) {
                refreshAvailableTracks()
            }
            if (playbackState == Player.STATE_ENDED && _uiState.value.sleepTimerOption == SleepTimerOption.END_OF_TRACK) {
                cancelSleepTimer()
            }
        }

        override fun onTracksChanged(tracks: Tracks) {
            refreshAvailableTracks()
        }

        override fun onPlayerError(error: PlaybackException) {
            val broken = _uiState.value.activeMedia
            _uiState.update {
                it.copy(
                    isPlaying = false,
                    bassEnergy = 0f,
                    errorItem = broken,
                    errorMessage = "This file is no longer accessible on your device."
                )
            }
            BassEnergyBus.reset()
        }
    }

    init {
        connectMediaController()
        observeDatabase()
        startTelemetryLoop()
    }

    private fun connectMediaController() {
        runCatching {
            val context = getApplication<Application>()
            val token = SessionToken(context, ComponentName(context, HydrogenPlaybackService::class.java))
            val future = MediaController.Builder(context, token).buildAsync()
            controllerFuture = future
            future.addListener(
                {
                    runCatching { future.get() }.onSuccess { controller ->
                        _controller = controller
                        _playerReady.value = controller
                        controller.addListener(playerListener)
                        syncFromController(controller)
                        applySettingsToController(_uiState.value.settings)
                        pendingPlayRequest?.let { (item, list) ->
                            pendingPlayRequest = null
                            playItemInternal(controller, item, list)
                        }
                    }
                },
                ContextCompat.getMainExecutor(context)
            )
        }
    }

    private fun observeDatabase() {
        viewModelScope.launch {
            repository.allMedia.collect { list ->
                val folders = list.map { it.displayFolder }.distinct().sortedBy { it.lowercase() }
                _uiState.update { state ->
                    val updatedActive = state.activeMedia?.let { active ->
                        list.firstOrNull { it.id == active.id }
                    }
                    val updatedQueue = if (state.queue.isNotEmpty()) {
                        state.queue.mapNotNull { q -> list.firstOrNull { it.id == q.id } }
                    } else {
                        state.queue
                    }
                    val excluded = state.settings.excludedFolderSet
                    state.copy(
                        allMedia = list,
                        availableFolders = (folders + excluded).distinct().sortedBy { it.lowercase() },
                        activeMedia = updatedActive,
                        queue = updatedQueue
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.settings.collect { settings ->
                _uiState.update { state ->
                    val mergedFolders = (state.availableFolders + settings.excludedFolderSet)
                        .distinct()
                        .sortedBy { it.lowercase() }
                    state.copy(settings = settings, availableFolders = mergedFolders)
                }
                applySettingsToController(settings)
                val customLevels = settings.customEqBandLevels
                if (customLevels.isNotEmpty()) {
                    PlaybackEngineBridge.applyCustomEqBands(customLevels)
                } else {
                    PlaybackEngineBridge.applyEqPreset(settings.equalizerPreset)
                }
                PlaybackEngineBridge.applyBassBoost(settings.bassBoostStrength)
                PlaybackEngineBridge.applyLoudnessGain(settings.loudnessGainMb)
                PlaybackEngineBridge.setSkipSilence(settings.skipSilenceEnabled)
                _uiState.update { it.copy(eqBands = PlaybackEngineBridge.getEqBands()) }
            }
        }
        viewModelScope.launch {
            repository.playlistSummaries.collect { summaries ->
                _uiState.update { state ->
                    val validActive = state.activePlaylistId?.takeIf { id ->
                        summaries.any { it.playlist.id == id }
                    }
                    state.copy(playlists = summaries, activePlaylistId = validActive)
                }
            }
        }
        viewModelScope.launch {
            repository.playlistCrossRefs.collect { refs ->
                _uiState.update { it.copy(playlistRefs = refs) }
            }
        }
    }

    private fun startMediaStoreObserver() {
        if (observerJob?.isActive == true) return
        observerJob = viewModelScope.launch {
            repository.observeMediaStoreChanges().collectLatest {
                delay(800L)
                val state = _uiState.value
                if (state.hasAudioPermission || state.hasVideoPermission || state.hasPartialVisualPermission) {
                    scanDeviceMedia(
                        scanAudio = state.hasAudioPermission,
                        scanVideo = state.hasVideoPermission || state.hasPartialVisualPermission,
                        quiet = true
                    )
                }
            }
        }
    }

    private fun startTelemetryLoop() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            var smoothBass = 0f
            var lastEmittedPos = -1L
            var lastEmittedDur = -1L
            var lastEmittedBass = -1f
            while (isActive) {
                val ctrl = _controller
                val playing = ctrl?.isPlaying == true
                if (playing) {
                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    val dur = ctrl.duration.takeIf { it > 0L } ?: _uiState.value.durationMs
                    val rawBass = BassEnergyBus.currentEnergy
                    smoothBass += (rawBass - smoothBass) * 0.45f
                    if (smoothBass < 0.004f && rawBass < 0.004f) smoothBass = 0f
                    if (pos != lastEmittedPos || dur != lastEmittedDur || abs(smoothBass - lastEmittedBass) >= 0.004f) {
                        lastEmittedPos = pos
                        lastEmittedDur = dur
                        lastEmittedBass = smoothBass
                        _uiState.update {
                            it.copy(
                                positionMs = pos,
                                durationMs = dur,
                                bassEnergy = smoothBass
                            )
                        }
                    }
                    val now = System.currentTimeMillis()
                    if (now - lastSaveWallMs > 3000L && abs(pos - lastSavedPositionMs) > 1500L) {
                        lastSaveWallMs = now
                        lastSavedPositionMs = pos
                        _uiState.value.activeMedia?.id?.let { id ->
                            repository.savePosition(id, pos)
                        }
                    }
                    // A-B loop enforcement
                    val snapState = _uiState.value
                    val loopA = snapState.abLoopStartMs
                    val loopB = snapState.abLoopEndMs
                    if (loopA != null && loopB != null && loopB > loopA + 300L && pos >= loopB) {
                        ctrl.seekTo(loopA)
                        lastEmittedPos = loopA
                        _uiState.update { it.copy(positionMs = loopA) }
                    }
                    // Automatic pre-end crossfade for audio tracks
                    val active = snapState.activeMedia
                    val xfade = snapState.settings.crossfadeMs
                    if (
                        xfade > 0 &&
                        active != null &&
                        !active.isVideo &&
                        snapState.sleepTimerOption != SleepTimerOption.END_OF_TRACK &&
                        !snapState.isSleepFadingOut &&
                        ctrl.hasNextMediaItem() &&
                        dur > xfade + 1500L &&
                        autoCrossfadeTriggeredForId != active.id
                    ) {
                        val remaining = dur - pos
                        val fadeHalf = (xfade / 2).coerceAtLeast(300)
                        if (remaining in 150L..fadeHalf.toLong()) {
                            autoCrossfadeTriggeredForId = active.id
                            crossfadeJob?.cancel()
                            crossfadeJob = viewModelScope.launch {
                                val steps = 10
                                val stepDelay = (fadeHalf / steps).toLong().coerceAtLeast(25L)
                                for (i in steps downTo 0) {
                                    if (!ctrl.isPlaying || _uiState.value.isSleepFadingOut) {
                                        if (!_uiState.value.isSleepFadingOut) ctrl.volume = 1f
                                        return@launch
                                    }
                                    ctrl.volume = (i.toFloat() / steps.toFloat()).coerceIn(0f, 1f)
                                    delay(stepDelay)
                                }
                                if (ctrl.isPlaying && !_uiState.value.isSleepFadingOut && ctrl.hasNextMediaItem()) {
                                    ctrl.seekToNextMediaItem()
                                    ctrl.play()
                                    runVolumeFade(ctrl, 0f, 1f, fadeHalf)
                                } else if (!_uiState.value.isSleepFadingOut) {
                                    ctrl.volume = 1f
                                }
                            }
                        }
                    }
                    delay(32L)
                } else {
                    if (smoothBass > 0.005f) {
                        smoothBass *= 0.8f
                        _uiState.update { it.copy(bassEnergy = smoothBass) }
                        delay(32L)
                    } else {
                        smoothBass = 0f
                        delay(180L)
                    }
                }
            }
        }
    }

    private fun syncFromController(controller: MediaController) {
        val currentId = controller.currentMediaItem?.mediaId?.toLongOrNull()
        val matched = currentId?.let { id -> _uiState.value.allMedia.firstOrNull { it.id == id } }
        val active = matched ?: _uiState.value.activeMedia
        _uiState.update {
            it.copy(
                activeMedia = active,
                isPlaying = controller.isPlaying,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = controller.duration.takeIf { d -> d > 0L } ?: it.durationMs
            )
        }
        if (active != null) {
            loadArtworkAccentAndLyrics(active)
        }
        refreshAvailableTracks()
    }

    private fun applySettingsToController(settings: PlayerSettingsEntity) {
        val ctrl = _controller ?: return
        ctrl.shuffleModeEnabled = settings.shuffleEnabled
        ctrl.repeatMode = when (settings.repeatState) {
            RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
        }
        applySpeedForActive(settings, _uiState.value.activeMedia)
    }

    private fun applySpeedForActive(settings: PlayerSettingsEntity, active: MediaItemEntity?) {
        val ctrl = _controller ?: return
        val target = if (active?.isVideo == true) settings.videoPlaybackSpeed else settings.musicPlaybackSpeed
        ctrl.setPlaybackSpeed(target.coerceIn(0.5f, 3.0f))
    }

    private fun loadArtworkAccentAndLyrics(item: MediaItemEntity) {
        val context = getApplication<Application>()
        if (item.artworkPath != lastPaletteArtworkPath) {
            lastPaletteArtworkPath = item.artworkPath
            viewModelScope.launch {
                val accent = ArtworkPaletteExtractor.extractWarmAccentArgb(context, item.artworkPath)
                if (_uiState.value.activeMedia?.id == item.id) {
                    _uiState.update { it.copy(artworkAccentArgb = accent) }
                }
            }
        }
        if (!item.isVideo && item.id != lastLyricsTrackId) {
            lastLyricsTrackId = item.id
            viewModelScope.launch {
                val loaded = LyricsParser.loadForTrack(context, item)
                if (_uiState.value.activeMedia?.id == item.id) {
                    _uiState.update { it.copy(lyrics = loaded) }
                }
            }
        } else if (item.isVideo) {
            lastLyricsTrackId = null
            _uiState.update { it.copy(lyrics = emptyList(), showLyricsInline = false) }
        }
    }

    private fun pushWidgetUpdate() {
        val state = _uiState.value
        val active = state.activeMedia
        HydrogenMiniWidgetProvider.updateAll(
            context = getApplication(),
            title = active?.title ?: "Hydrogen",
            subtitle = active?.artist ?: "Local Library",
            isPlaying = state.isPlaying
        )
    }

    private fun showTransientNotice(message: String) {
        noticeJob?.cancel()
        _uiState.update { it.copy(statusNotice = message) }
        noticeJob = viewModelScope.launch {
            delay(2800L)
            _uiState.update { it.copy(statusNotice = null) }
        }
    }

    fun dismissNotice() {
        noticeJob?.cancel()
        _uiState.update { it.copy(statusNotice = null) }
    }

    fun markOpeningPlayed() {
        _uiState.update { it.copy(hasPlayedOpening = true) }
    }

    fun selectTab(tab: HydrogenTab) {
        _uiState.update {
            it.copy(
                currentTab = tab,
                isVideoFullscreen = if (tab != HydrogenTab.VIDEO) false else it.isVideoFullscreen
            )
        }
    }

    fun openActiveMediaPlayer() {
        val active = _uiState.value.activeMedia ?: _uiState.value.continueItem ?: return
        if (_uiState.value.activeMedia?.id != active.id) {
            playMedia(active)
        } else {
            selectTab(if (active.isVideo) HydrogenTab.VIDEO else HydrogenTab.MUSIC)
        }
    }

    fun updateMediaPermissionsAndScan(
        hasAudio: Boolean,
        hasVideo: Boolean,
        hasPartialVisual: Boolean = false,
        forceScan: Boolean = false
    ) {
        val prev = _uiState.value
        val newlyGranted = (hasAudio && !prev.hasAudioPermission) ||
            (hasVideo && !prev.hasVideoPermission) ||
            (hasPartialVisual && !prev.hasPartialVisualPermission)
        _uiState.update {
            it.copy(
                hasAudioPermission = hasAudio,
                hasVideoPermission = hasVideo,
                hasPartialVisualPermission = hasPartialVisual && !hasVideo
            )
        }
        if (hasAudio || hasVideo || hasPartialVisual) {
            startMediaStoreObserver()
            if (forceScan || newlyGranted || !prev.hasCompletedInitialScan) {
                scanDeviceMedia(hasAudio, hasVideo || hasPartialVisual)
            }
        }
    }

    fun scanDeviceMedia(
        scanAudio: Boolean = _uiState.value.hasAudioPermission,
        scanVideo: Boolean = _uiState.value.hasVideoPermission || _uiState.value.hasPartialVisualPermission,
        quiet: Boolean = false
    ) {
        if ((!scanAudio && !scanVideo) || _uiState.value.isScanning) return
        viewModelScope.launch {
            if (!quiet) _uiState.update { it.copy(isScanning = true) }
            try {
                repository.syncDeviceMedia(scanAudio = scanAudio, scanVideo = scanVideo)
                if (scanVideo) {
                    thumbnailWarmJob?.cancel()
                    thumbnailWarmJob = viewModelScope.launch {
                        repository.warmMissingVideoThumbnails()
                    }
                }
            } catch (_: Exception) {
                if (!quiet) {
                    _uiState.update { it.copy(errorMessage = "Could not scan local device media.") }
                }
            } finally {
                _uiState.update { it.copy(isScanning = false, hasCompletedInitialScan = true) }
            }
        }
    }

    fun playMedia(item: MediaItemEntity, customQueue: List<MediaItemEntity>? = null) {
        val pool = customQueue ?: if (item.isVideo) _uiState.value.videoItems else _uiState.value.audioItems
        val queue = if (pool.any { it.id == item.id }) pool else listOf(item)
        val targetTab = if (item.isVideo) HydrogenTab.VIDEO else HydrogenTab.MUSIC
        _uiState.update {
            it.copy(
                currentTab = targetTab,
                activeMedia = item,
                queue = queue,
                durationMs = item.durationMs,
                positionMs = item.lastPositionMs,
                showMusicLibrarySheet = false,
                showQueueSheet = false,
                externalSubtitleUri = null,
                errorItem = null,
                errorMessage = null
            )
        }
        loadArtworkAccentAndLyrics(item)
        val ctrl = _controller
        if (ctrl == null) {
            pendingPlayRequest = item to queue
            return
        }
        playItemInternal(ctrl, item, queue)
    }

    private fun playItemInternal(
        controller: MediaController,
        item: MediaItemEntity,
        queue: List<MediaItemEntity>
    ) {
        val settings = _uiState.value.settings
        val crossfadeMs = settings.crossfadeMs
        autoCrossfadeTriggeredForId = null
        val startPlay: () -> Unit = {
            val sidecarSubUri = if (item.isVideo) {
                runCatching { LyricsParser.findSidecarSubtitle(getApplication(), Uri.parse(item.uri)) }.getOrNull()
            } else {
                null
            }
            val subConfigs = sidecarSubUri?.let { sUri ->
                val mime = when {
                    sUri.toString().endsWith(".vtt", true) -> MimeTypes.TEXT_VTT
                    sUri.toString().endsWith(".ass", true) -> MimeTypes.TEXT_SSA
                    else -> MimeTypes.APPLICATION_SUBRIP
                }
                listOf(
                    MediaItem.SubtitleConfiguration.Builder(sUri)
                        .setMimeType(mime)
                        .setLanguage("und")
                        .setLabel("Auto Subtitles")
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                        .build()
                )
            }.orEmpty()
            val mediaItems = queue.map { qItem ->
                if (qItem.id == item.id && subConfigs.isNotEmpty()) qItem.toMedia3Item(subConfigs)
                else qItem.toMedia3Item()
            }
            val startIdx = queue.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
            val allowResume = !item.isVideo || settings.resumeVideoEnabled
            val resumePos = if (allowResume && item.lastPositionMs in 1000L..(item.durationMs - 2000L)) {
                item.lastPositionMs
            } else {
                0L
            }
            controller.setMediaItems(mediaItems, startIdx, resumePos)
            if (subConfigs.isNotEmpty()) {
                controller.trackSelectionParameters = controller.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .build()
                _uiState.update { it.copy(externalSubtitleUri = sidecarSubUri?.toString()) }
            }
            applySpeedForActive(settings, item)
            controller.prepare()
            controller.play()
            if (crossfadeMs > 0 && !item.isVideo) {
                runVolumeFade(controller, 0f, 1f, (crossfadeMs / 2).coerceAtLeast(250))
            } else {
                controller.volume = 1f
            }
            pushWidgetUpdate()
            viewModelScope.launch {
                repository.recordPlaybackStart(item.id, resumePos)
            }
        }

        crossfadeJob?.cancel()
        if (crossfadeMs > 0 && !item.isVideo && controller.isPlaying) {
            crossfadeJob = viewModelScope.launch {
                val half = (crossfadeMs / 2).coerceAtLeast(250)
                val steps = 10
                val stepDelay = (half / steps).toLong().coerceAtLeast(20L)
                for (i in steps downTo 0) {
                    if (!_uiState.value.isSleepFadingOut) {
                        controller.volume = (i.toFloat() / steps.toFloat()).coerceIn(0f, 1f)
                    }
                    delay(stepDelay)
                }
                startPlay()
            }
        } else {
            startPlay()
        }
    }

    private fun runVolumeFade(controller: MediaController, from: Float, to: Float, durationMs: Int) {
        crossfadeJob?.cancel()
        crossfadeJob = viewModelScope.launch {
            val steps = 12
            val stepDelay = (durationMs / steps).toLong().coerceAtLeast(20L)
            for (i in 0..steps) {
                val frac = i.toFloat() / steps.toFloat()
                controller.volume = (from + (to - from) * frac).coerceIn(0f, 1f)
                delay(stepDelay)
            }
        }
    }

    fun playNext(item: MediaItemEntity) {
        val currentQueue = _uiState.value.queue.filter { it.isVideo == item.isVideo }.toMutableList()
        val active = _uiState.value.activeMedia
        if (active == null || active.isVideo != item.isVideo || currentQueue.isEmpty()) {
            playMedia(item)
            return
        }
        val activeIdx = currentQueue.indexOfFirst { it.id == active.id }.coerceAtLeast(0)
        val existingIdx = currentQueue.indexOfFirst { it.id == item.id }
        if (existingIdx == activeIdx) {
            showTransientNotice("Already playing")
            return
        }
        if (existingIdx >= 0) currentQueue.removeAt(existingIdx)
        val adjustedActive = currentQueue.indexOfFirst { it.id == active.id }.coerceAtLeast(0)
        val insertIdx = (adjustedActive + 1).coerceAtMost(currentQueue.size)
        currentQueue.add(insertIdx, item)
        _uiState.update { it.copy(queue = currentQueue) }

        _controller?.let { ctrl ->
            val mediaIdx = (0 until ctrl.mediaItemCount).firstOrNull {
                ctrl.getMediaItemAt(it).mediaId == item.id.toString()
            }
            val currentCtrlIdx = ctrl.currentMediaItemIndex.coerceAtLeast(0)
            val targetIdx = (currentCtrlIdx + 1).coerceAtMost(ctrl.mediaItemCount)
            if (mediaIdx != null) {
                ctrl.moveMediaItem(mediaIdx, if (mediaIdx < targetIdx) targetIdx - 1 else targetIdx)
            } else {
                ctrl.addMediaItem(targetIdx, item.toMedia3Item())
            }
        }
        showTransientNotice("Playing next: ${item.title}")
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        val current = _uiState.value.queue.toMutableList()
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return
        val moved = current.removeAt(fromIndex)
        current.add(toIndex, moved)
        _uiState.update { it.copy(queue = current) }
        _controller?.let { ctrl ->
            if (fromIndex < ctrl.mediaItemCount && toIndex < ctrl.mediaItemCount) {
                ctrl.moveMediaItem(fromIndex, toIndex)
            }
        }
    }

    fun removeFromQueue(item: MediaItemEntity) {
        val current = _uiState.value.queue.toMutableList()
        val idx = current.indexOfFirst { it.id == item.id }
        if (idx < 0) return
        if (_uiState.value.activeMedia?.id == item.id && current.size == 1) {
            showTransientNotice("Keep at least one item in queue")
            return
        }
        current.removeAt(idx)
        _uiState.update { it.copy(queue = current) }
        _controller?.let { ctrl ->
            val ctrlIdx = (0 until ctrl.mediaItemCount).firstOrNull {
                ctrl.getMediaItemAt(it).mediaId == item.id.toString()
            }
            if (ctrlIdx != null) ctrl.removeMediaItem(ctrlIdx)
        }
    }

    fun clearQueue() {
        val active = _uiState.value.activeMedia
        if (active == null) {
            _uiState.update { it.copy(queue = emptyList()) }
            return
        }
        _uiState.update { it.copy(queue = listOf(active)) }
        _controller?.let { ctrl ->
            val activeIdx = ctrl.currentMediaItemIndex
            for (i in ctrl.mediaItemCount - 1 downTo 0) {
                if (i != activeIdx) ctrl.removeMediaItem(i)
            }
        }
        showTransientNotice("Queue cleared")
    }

    fun saveQueueAsPlaylist(name: String) {
        val items = _uiState.value.queue.filter { !it.isVideo }.ifEmpty { _uiState.value.audioItems }
        if (items.isEmpty()) return
        viewModelScope.launch {
            val id = repository.createPlaylist(name)
            if (id > 0L) {
                items.forEach { repository.addTrackToPlaylist(id, it.id) }
                showTransientNotice("Saved ${items.size} tracks to \"$name\"")
            }
        }
    }

    fun togglePlayPause() {
        val ctrl = _controller
        if (ctrl == null || ctrl.mediaItemCount == 0) {
            val fallback = _uiState.value.continueItem ?: _uiState.value.audioItems.firstOrNull()
            if (fallback != null) playMedia(fallback)
            return
        }
        if (ctrl.isPlaying) {
            ctrl.pause()
            persistCurrentPosition()
        } else {
            ctrl.volume = 1f
            ctrl.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val dur = _uiState.value.durationMs.coerceAtLeast(0L)
        val clamped = positionMs.coerceIn(0L, dur)
        val fadeHalf = (_uiState.value.settings.crossfadeMs / 2).coerceAtLeast(300)
        if (dur - clamped > fadeHalf + 500L) {
            autoCrossfadeTriggeredForId = null
        }
        _uiState.update { it.copy(positionMs = clamped) }
        _controller?.seekTo(clamped)
        _uiState.value.activeMedia?.id?.let { id ->
            viewModelScope.launch { repository.savePosition(id, clamped) }
        }
    }

    fun seekBy(deltaMs: Long) {
        seekTo(_uiState.value.positionMs + deltaMs)
    }

    fun skipNext() {
        val ctrl = _controller ?: return
        if (ctrl.hasNextMediaItem()) {
            ctrl.seekToNextMediaItem()
            ctrl.volume = 1f
            ctrl.play()
        }
    }

    fun skipPrevious() {
        val ctrl = _controller ?: return
        if (ctrl.currentPosition > 3500L) {
            ctrl.seekTo(0L)
        } else if (ctrl.hasPreviousMediaItem()) {
            ctrl.seekToPreviousMediaItem()
            ctrl.volume = 1f
            ctrl.play()
        } else {
            ctrl.seekTo(0L)
        }
    }

    // Sleep timer with configurable gentle smoothstep volume fade-out
    fun setSleepTimer(option: SleepTimerOption) {
        sleepJob?.cancel()
        _controller?.volume = 1f
        if (option == SleepTimerOption.OFF) {
            _uiState.update {
                it.copy(
                    sleepTimerOption = SleepTimerOption.OFF,
                    sleepRemainingSec = 0,
                    isSleepFadingOut = false
                )
            }
            showTransientNotice("Sleep timer turned off")
            return
        }
        if (option == SleepTimerOption.END_OF_TRACK) {
            _uiState.update {
                it.copy(
                    sleepTimerOption = option,
                    sleepRemainingSec = 0,
                    isSleepFadingOut = false
                )
            }
            showTransientNotice("Will pause at end of track")
            return
        }
        val totalSeconds = option.minutes * 60
        _uiState.update {
            it.copy(
                sleepTimerOption = option,
                sleepRemainingSec = totalSeconds,
                isSleepFadingOut = false
            )
        }
        showTransientNotice("Sleep timer set for ${option.minutes}m")
        sleepJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0 && isActive) {
                delay(1000L)
                remaining -= 1
                val fadeWindow = _uiState.value.settings.sleepFadeOutSec.coerceIn(0, 60)
                val fading = fadeWindow > 0 && remaining in 1..fadeWindow
                _uiState.update {
                    it.copy(sleepRemainingSec = remaining, isSleepFadingOut = fading)
                }
                if (fading) {
                    crossfadeJob?.cancel()
                    val linear = (remaining.toFloat() / fadeWindow.toFloat()).coerceIn(0f, 1f)
                    // Smooth quadratic/perceptual volume taper
                    val curved = linear * linear
                    _controller?.volume = curved.coerceIn(0.02f, 1f)
                }
            }
            if (remaining <= 0) {
                _controller?.pause()
                _controller?.volume = 1f
                persistCurrentPosition()
                _uiState.update {
                    it.copy(
                        sleepTimerOption = SleepTimerOption.OFF,
                        sleepRemainingSec = 0,
                        isSleepFadingOut = false,
                        isPlaying = false
                    )
                }
                showTransientNotice("Sleep timer paused playback")
            }
        }
    }

    fun setSleepFadeOutSec(seconds: Int) {
        val clean = seconds.coerceIn(0, 60)
        viewModelScope.launch {
            repository.updateSettings { it.copy(sleepFadeOutSec = clean) }
        }
    }

    fun cancelSleepTimer() {
        sleepJob?.cancel()
        _controller?.volume = 1f
        _uiState.update {
            it.copy(
                sleepTimerOption = SleepTimerOption.OFF,
                sleepRemainingSec = 0,
                isSleepFadingOut = false
            )
        }
    }

    // Settings mutators
    fun toggleShuffle() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(shuffleEnabled = !it.shuffleEnabled) }
        }
    }

    fun cycleRepeatMode() {
        viewModelScope.launch {
            repository.updateSettings { current ->
                val next = when (current.repeatState) {
                    RepeatModeState.OFF -> RepeatModeState.ALL
                    RepeatModeState.ALL -> RepeatModeState.ONE
                    RepeatModeState.ONE -> RepeatModeState.OFF
                }
                current.copy(repeatMode = next.name)
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val isVideo = _uiState.value.activeMedia?.isVideo == true
        setPlaybackSpeedForType(isVideo = isVideo, speed = speed)
    }

    fun setPlaybackSpeedForType(isVideo: Boolean, speed: Float) {
        val clean = speed.coerceIn(0.5f, 3.0f)
        viewModelScope.launch {
            repository.updateSettings { current ->
                if (isVideo) {
                    current.copy(videoPlaybackSpeed = clean, playbackSpeed = clean)
                } else {
                    current.copy(musicPlaybackSpeed = clean, playbackSpeed = clean)
                }
            }
        }
    }

    fun toggleEdgeLighting() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(edgeLightingEnabled = !it.edgeLightingEnabled) }
        }
    }

    fun setEdgeLightIntensity(intensity: EdgeLightIntensity) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(edgeLightIntensity = intensity.name) }
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(themeMode = mode.name) }
        }
    }

    fun setThemeAccent(accent: ThemeAccent) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(themeAccent = accent.name) }
        }
    }

    fun setAppIconStyle(style: AppIconStyle) {
        AppIconSwitcher.apply(getApplication(), style)
        viewModelScope.launch {
            repository.updateSettings { it.copy(appIconStyle = style.name) }
        }
        showTransientNotice("App icon updated to ${style.label}")
    }

    fun replayOpeningAnimation() {
        _uiState.update { it.copy(showSettingsSheet = false, hasPlayedOpening = false) }
    }

    fun setEqPreset(preset: EqPreset) {
        PlaybackEngineBridge.applyEqPreset(preset)
        viewModelScope.launch {
            repository.updateSettings { it.copy(eqPreset = preset.name, customEqBands = "") }
        }
        _uiState.update { it.copy(eqBands = PlaybackEngineBridge.getEqBands()) }
    }

    fun setCustomEqBand(bandIndex: Int, levelMb: Int) {
        val current = _uiState.value.eqBands.ifEmpty { PlaybackEngineBridge.getEqBands() }
        val updated = current.map { b ->
            if (b.index == bandIndex) b.copy(levelMb = levelMb.coerceIn(b.minMb, b.maxMb)) else b
        }
        val levels = updated.map { it.levelMb }
        PlaybackEngineBridge.applyCustomEqBands(levels)
        _uiState.update { it.copy(eqBands = updated) }
        viewModelScope.launch {
            repository.updateSettings { it.copy(customEqBands = levels.joinToString(",")) }
        }
    }

    fun setBassBoostStrength(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        PlaybackEngineBridge.applyBassBoost(clamped)
        viewModelScope.launch {
            repository.updateSettings { it.copy(bassBoostStrength = clamped) }
        }
    }

    fun setLoudnessGainMb(gainMb: Int) {
        val clamped = gainMb.coerceIn(0, 1000)
        PlaybackEngineBridge.applyLoudnessGain(clamped)
        viewModelScope.launch {
            repository.updateSettings { it.copy(loudnessGainMb = clamped) }
        }
    }

    fun toggleSkipSilence() {
        val next = !_uiState.value.settings.skipSilenceEnabled
        PlaybackEngineBridge.setSkipSilence(next)
        viewModelScope.launch {
            repository.updateSettings { it.copy(skipSilenceEnabled = next) }
        }
        showTransientNotice(if (next) "Skip silence enabled" else "Skip silence off")
    }

    fun adjustLyricsOffset(deltaMs: Long) {
        viewModelScope.launch {
            repository.updateSettings { current ->
                current.copy(lyricsOffsetMs = (current.lyricsOffsetMs + deltaMs).coerceIn(-10_000L, 10_000L))
            }
        }
    }

    fun resetLyricsOffset() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(lyricsOffsetMs = 0L) }
        }
    }

    fun setLyricsTextSize(size: SubtitleSizeOption) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(lyricsTextSize = size.name) }
        }
    }

    fun setDoubleTapSeekSec(sec: Int) {
        val clamped = sec.coerceIn(5, 30)
        viewModelScope.launch {
            repository.updateSettings { it.copy(doubleTapSeekSec = clamped) }
        }
    }

    fun toggleAutoPlayNextVideo() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(autoPlayNextVideo = !it.autoPlayNextVideo) }
        }
    }

    fun toggleBackgroundVideoAudio() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(backgroundVideoAudio = !it.backgroundVideoAudio) }
        }
    }

    fun toggleResumeVideoEnabled() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(resumeVideoEnabled = !it.resumeVideoEnabled) }
        }
    }

    fun setSubtitleSize(size: SubtitleSizeOption) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(subtitleSize = size.name) }
        }
    }

    fun setSubtitleBgOpacity(opacity: Float) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(subtitleBgOpacity = opacity.coerceIn(0f, 1f)) }
        }
    }

    fun adjustSubtitleOffset(deltaMs: Long) {
        viewModelScope.launch {
            repository.updateSettings { current ->
                current.copy(subtitleOffsetMs = (current.subtitleOffsetMs + deltaMs).coerceIn(-10_000L, 10_000L))
            }
        }
    }

    fun resetSubtitleOffset() {
        viewModelScope.launch {
            repository.updateSettings { it.copy(subtitleOffsetMs = 0L) }
        }
    }

    fun toggleAbLoopPoint() {
        val pos = _uiState.value.positionMs
        val a = _uiState.value.abLoopStartMs
        val b = _uiState.value.abLoopEndMs
        when {
            a == null -> {
                _uiState.update { it.copy(abLoopStartMs = pos, abLoopEndMs = null) }
                showTransientNotice("Loop A set at ${formatDuration(pos)}")
            }
            b == null -> {
                if (pos > a + 500L) {
                    _uiState.update { it.copy(abLoopEndMs = pos) }
                    showTransientNotice("Looping ${formatDuration(a)} – ${formatDuration(pos)}")
                } else {
                    showTransientNotice("Move further ahead to set point B")
                }
            }
            else -> {
                clearAbLoop()
            }
        }
    }

    fun clearAbLoop() {
        _uiState.update { it.copy(abLoopStartMs = null, abLoopEndMs = null) }
        showTransientNotice("A–B loop cleared")
    }

    fun setMinAudioDurationMs(durationMs: Long) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(minAudioDurationMs = durationMs) }
            delay(80L)
            scanDeviceMedia(scanAudio = _uiState.value.hasAudioPermission, scanVideo = false, quiet = true)
        }
    }

    fun toggleExcludedFolder(folder: String) {
        viewModelScope.launch {
            repository.updateSettings { current ->
                val set = current.excludedFolderSet.toMutableSet()
                if (!set.add(folder)) set.remove(folder)
                current.copy(excludedFolders = set.joinToString("|"))
            }
            delay(80L)
            scanDeviceMedia(quiet = true)
        }
    }

    fun setHomeSortMode(mode: HomeSortMode) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(homeSortMode = mode.name) }
        }
    }

    fun setHomeLimitCount(limit: Int) {
        _uiState.update { it.copy(showAllHomeItems = false) }
        viewModelScope.launch {
            repository.updateSettings { it.copy(homeLimitCount = limit) }
        }
    }

    fun toggleShowAllHome() {
        _uiState.update { it.copy(showAllHomeItems = !it.showAllHomeItems) }
    }

    fun setCrossfadeMs(ms: Int) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(crossfadeMs = ms.coerceIn(0, 6000)) }
        }
    }

    // Playlist actions
    fun createPlaylist(name: String) {
        viewModelScope.launch {
            val id = repository.createPlaylist(name)
            if (id > 0L) {
                _uiState.update { it.copy(activePlaylistId = id, musicBrowseMode = MusicBrowseMode.PLAYLISTS) }
                showTransientNotice("Created playlist \"$name\"")
            }
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            showTransientNotice("Playlist deleted")
        }
    }

    fun addTrackToPlaylist(playlistId: Long, item: MediaItemEntity) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, item.id)
            showTransientNotice("Added to playlist")
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, mediaId: Long) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, mediaId)
        }
    }

    fun selectActivePlaylist(playlistId: Long?) {
        _uiState.update { it.copy(activePlaylistId = playlistId, activeSmartPlaylist = null) }
    }

    fun selectSmartPlaylist(kind: SmartPlaylistKind?) {
        _uiState.update { it.copy(activeSmartPlaylist = kind, activePlaylistId = null) }
    }

    fun updateHomeSearch(query: String) {
        _uiState.update { it.copy(homeSearchQuery = query) }
    }

    fun openMetadataEditor(item: MediaItemEntity) {
        _uiState.update { it.copy(editingMetadataItem = item, pendingMetadataCoverUri = null) }
    }

    fun setPendingMetadataCover(uri: Uri?) {
        _uiState.update { it.copy(pendingMetadataCoverUri = uri) }
    }

    fun dismissMetadataEditor() {
        _uiState.update { it.copy(editingMetadataItem = null, pendingMetadataCoverUri = null) }
    }

    fun saveMetadataEdits(title: String, artist: String, album: String) {
        val target = _uiState.value.editingMetadataItem ?: return
        val pendingCover = _uiState.value.pendingMetadataCoverUri
        viewModelScope.launch {
            val savedArtPath = repository.updateCustomMetadata(
                item = target,
                title = title,
                artist = artist,
                album = album,
                newCoverUri = pendingCover
            )
            if (_uiState.value.activeMedia?.id == target.id && savedArtPath != target.artworkPath) {
                lastPaletteArtworkPath = null
                loadArtworkAccentAndLyrics(
                    target.copy(
                        title = title.trim().ifBlank { target.title },
                        artist = artist.trim().ifBlank { target.artist },
                        album = album.trim().ifBlank { target.album },
                        artworkPath = savedArtPath,
                        hasCustomMetadata = true
                    )
                )
            }
            pushWidgetUpdate()
            _uiState.update { it.copy(editingMetadataItem = null, pendingMetadataCoverUri = null) }
            showTransientNotice("Details updated")
        }
    }

    // Lyrics
    fun toggleLyricsInline() {
        _uiState.update { it.copy(showLyricsInline = !it.showLyricsInline) }
    }

    fun loadLyricsFromUri(uri: Uri) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            val parsed = LyricsParser.loadFromUri(context, uri)
            if (parsed.isNotEmpty()) {
                _uiState.update { it.copy(lyrics = parsed, showLyricsInline = true) }
                showTransientNotice("Loaded ${parsed.size} lyric lines")
            } else {
                showTransientNotice("No readable lyrics found in file")
            }
        }
    }

    // Video audio & subtitle tracks
    @OptIn(UnstableApi::class)
    fun refreshAvailableTracks() {
        val ctrl = _controller ?: return
        val audioList = mutableListOf<MediaTrackInfo>()
        val subList = mutableListOf<MediaTrackInfo>()
        var quality: AudioQualityInfo? = null
        ctrl.currentTracks.groups.forEachIndexed { gIdx, group ->
            if (group.type == C.TRACK_TYPE_AUDIO || group.type == C.TRACK_TYPE_TEXT) {
                for (tIdx in 0 until group.length) {
                    if (!group.isTrackSupported(tIdx)) continue
                    val fmt = group.getTrackFormat(tIdx)
                    if (group.type == C.TRACK_TYPE_AUDIO && group.isTrackSelected(tIdx) && quality == null) {
                        val mime = fmt.sampleMimeType.orEmpty().lowercase()
                        val codecLabel = when {
                            mime.contains("flac") -> "FLAC"
                            mime.contains("opus") -> "OPUS"
                            mime.contains("vorbis") -> "OGG"
                            mime.contains("alac") -> "ALAC"
                            mime.contains("raw") || mime.contains("pcm") -> "WAV"
                            mime.contains("mp4a") || mime.contains("aac") -> "AAC"
                            mime.contains("mpeg") -> "MP3"
                            else -> mime.substringAfterLast('/').uppercase().ifBlank { "AUDIO" }
                        }
                        val kbps = if (fmt.bitrate > 0) (fmt.bitrate / 1000) else null
                        val hz = fmt.sampleRate.takeIf { it > 0 }
                        quality = AudioQualityInfo(codecLabel, kbps, hz)
                    }
                    val lang = fmt.language?.uppercase() ?: "UND"
                    val label = fmt.label?.takeIf { it.isNotBlank() }
                        ?: if (group.type == C.TRACK_TYPE_AUDIO) "Audio ${audioList.size + 1} ($lang)"
                        else "Subtitle ${subList.size + 1} ($lang)"
                    val info = MediaTrackInfo(
                        id = "${group.type}_${gIdx}_${tIdx}",
                        label = label,
                        language = lang,
                        isSelected = group.isTrackSelected(tIdx),
                        groupIndex = gIdx,
                        trackIndex = tIdx,
                        isSubtitle = group.type == C.TRACK_TYPE_TEXT
                    )
                    if (group.type == C.TRACK_TYPE_AUDIO) audioList.add(info) else subList.add(info)
                }
            }
        }
        _uiState.update {
            it.copy(
                availableAudioTracks = audioList,
                availableSubtitleTracks = subList,
                audioQuality = if (it.activeMedia?.isVideo == true) null else quality
            )
        }
    }

    fun selectTrack(info: MediaTrackInfo) {
        val ctrl = _controller ?: return
        val groups = ctrl.currentTracks.groups
        val group = groups.getOrNull(info.groupIndex) ?: return
        val trackType = if (info.isSubtitle) C.TRACK_TYPE_TEXT else C.TRACK_TYPE_AUDIO
        val override = TrackSelectionOverride(group.mediaTrackGroup, info.trackIndex)
        ctrl.trackSelectionParameters = ctrl.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(trackType)
            .setTrackTypeDisabled(trackType, false)
            .addOverride(override)
            .build()
        refreshAvailableTracks()
    }

    fun disableSubtitles() {
        val ctrl = _controller ?: return
        ctrl.trackSelectionParameters = ctrl.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .build()
        refreshAvailableTracks()
    }

    fun attachExternalSubtitle(uri: Uri) {
        val active = _uiState.value.activeMedia ?: return
        val ctrl = _controller ?: return
        val context = getApplication<Application>()
        val mime = context.contentResolver.getType(uri).orEmpty().let { raw ->
            when {
                raw.contains("vtt", ignoreCase = true) || uri.toString().endsWith(".vtt", true) -> MimeTypes.TEXT_VTT
                raw.contains("ass", ignoreCase = true) || uri.toString().endsWith(".ass", true) -> MimeTypes.TEXT_SSA
                else -> MimeTypes.APPLICATION_SUBRIP
            }
        }
        val wasPlaying = ctrl.isPlaying
        val pos = ctrl.currentPosition.coerceAtLeast(0L)
        val subConfig = MediaItem.SubtitleConfiguration.Builder(uri)
            .setMimeType(mime)
            .setLanguage("und")
            .setLabel("External Subtitles")
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()
        val rebuilt = active.toMedia3Item(listOf(subConfig))
        val idx = ctrl.currentMediaItemIndex.coerceAtLeast(0)
        ctrl.replaceMediaItem(idx, rebuilt)
        ctrl.trackSelectionParameters = ctrl.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .build()
        ctrl.seekTo(pos)
        ctrl.prepare()
        if (wasPlaying) ctrl.play()
        _uiState.update { it.copy(externalSubtitleUri = uri.toString()) }
        showTransientNotice("External subtitles attached")
    }

    fun toggleFavorite(item: MediaItemEntity) {
        viewModelScope.launch { repository.toggleFavorite(item) }
    }

    fun removeFromLibrary(item: MediaItemEntity) {
        viewModelScope.launch {
            val wasActive = _uiState.value.activeMedia?.id == item.id
            if (wasActive) {
                _controller?.stop()
                _controller?.clearMediaItems()
                _uiState.update {
                    it.copy(
                        activeMedia = null,
                        isPlaying = false,
                        positionMs = 0L,
                        durationMs = 0L,
                        bassEnergy = 0f,
                        lyrics = emptyList()
                    )
                }
                pushWidgetUpdate()
            }
            repository.removeFromLibrary(item)
            dismissError()
        }
    }

    fun toggleVideoAspectMode() {
        val all = VideoAspectMode.entries
        _uiState.update { state ->
            val next = all[(state.videoAspectMode.ordinal + 1) % all.size]
            showTransientNotice("Aspect: ${next.label}")
            state.copy(videoAspectMode = next)
        }
    }

    fun cycleOrientationLock() {
        val all = OrientationLockMode.entries
        _uiState.update { state ->
            val next = all[(state.videoOrientationLock.ordinal + 1) % all.size]
            showTransientNotice("Orientation: ${next.label}")
            state.copy(videoOrientationLock = next)
        }
    }

    fun setHoldSpeedBoost(active: Boolean) {
        if (_uiState.value.isHoldSpeedBoostActive == active) return
        _uiState.update { it.copy(isHoldSpeedBoostActive = active) }
        val ctrl = _controller ?: return
        if (active) {
            ctrl.setPlaybackSpeed(2.0f)
        } else {
            applySpeedForActive(_uiState.value.settings, _uiState.value.activeMedia)
        }
    }

    fun setVideoFullscreen(fullscreen: Boolean) {
        _uiState.update {
            it.copy(
                isVideoFullscreen = fullscreen,
                videoOrientationLock = if (fullscreen) OrientationLockMode.LANDSCAPE else OrientationLockMode.AUTO
            )
        }
    }

    fun setInPipMode(inPip: Boolean) {
        _uiState.update { it.copy(isInPipMode = inPip) }
    }

    fun updateMusicSearch(query: String) {
        _uiState.update { it.copy(musicSearchQuery = query) }
    }

    fun setMusicFilter(filter: LibraryFilter) {
        _uiState.update {
            it.copy(
                musicFilter = filter,
                musicBrowseMode = if (filter == LibraryFilter.FAVORITES) MusicBrowseMode.FAVORITES else MusicBrowseMode.ALL,
                selectedMusicGroup = null
            )
        }
    }

    fun setMusicBrowseMode(mode: MusicBrowseMode) {
        _uiState.update {
            it.copy(
                musicBrowseMode = mode,
                musicFilter = if (mode == MusicBrowseMode.FAVORITES) LibraryFilter.FAVORITES else LibraryFilter.ALL,
                selectedMusicGroup = null,
                activePlaylistId = if (mode == MusicBrowseMode.PLAYLISTS) it.activePlaylistId else null,
                activeSmartPlaylist = if (mode == MusicBrowseMode.PLAYLISTS) it.activeSmartPlaylist else null
            )
        }
    }

    fun selectMusicGroup(group: String?) {
        _uiState.update { it.copy(selectedMusicGroup = group) }
    }

    fun updateVideoSearch(query: String) {
        _uiState.update { it.copy(videoSearchQuery = query) }
    }

    fun setVideoFilter(filter: LibraryFilter) {
        _uiState.update {
            it.copy(
                videoFilter = filter,
                videoBrowseMode = if (filter == LibraryFilter.FAVORITES) VideoBrowseMode.FAVORITES else VideoBrowseMode.ALL,
                selectedVideoFolder = null
            )
        }
    }

    fun setVideoBrowseMode(mode: VideoBrowseMode) {
        _uiState.update {
            it.copy(
                videoBrowseMode = mode,
                videoFilter = if (mode == VideoBrowseMode.FAVORITES) LibraryFilter.FAVORITES else LibraryFilter.ALL,
                selectedVideoFolder = null
            )
        }
    }

    fun selectVideoFolder(folder: String?) {
        _uiState.update { it.copy(selectedVideoFolder = folder) }
    }

    fun setShowMusicLibrarySheet(show: Boolean) {
        _uiState.update { it.copy(showMusicLibrarySheet = show) }
    }

    fun setShowQueueSheet(show: Boolean) {
        _uiState.update { it.copy(showQueueSheet = show) }
    }

    fun setShowEqSheet(show: Boolean) {
        if (show) _uiState.update { it.copy(eqBands = PlaybackEngineBridge.getEqBands()) }
        _uiState.update { it.copy(showEqSheet = show) }
    }

    fun setShowFullLyricsSheet(show: Boolean) {
        _uiState.update { it.copy(showFullLyricsSheet = show) }
    }

    fun setShowSettingsSheet(show: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = show) }
    }

    fun setShowSleepSheet(show: Boolean) {
        _uiState.update { it.copy(showSleepSheet = show) }
    }

    fun setShowTracksSheet(show: Boolean) {
        if (show) refreshAvailableTracks()
        _uiState.update { it.copy(showTracksSheet = show) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null, errorItem = null) }
    }

    fun closeVideoPlaybackToLibrary() {
        val active = _uiState.value.activeMedia
        if (active?.isVideo == true) {
            _controller?.pause()
            persistCurrentPosition()
            _uiState.update {
                it.copy(
                    isVideoFullscreen = false,
                    isInPipMode = false,
                    activeMedia = null,
                    isPlaying = false,
                    showTracksSheet = false
                )
            }
            pushWidgetUpdate()
        } else {
            _uiState.update { it.copy(isVideoFullscreen = false, isInPipMode = false) }
        }
    }

    private fun persistCurrentPosition() {
        val active = _uiState.value.activeMedia ?: return
        val pos = _controller?.currentPosition?.coerceAtLeast(0L) ?: _uiState.value.positionMs
        viewModelScope.launch { repository.savePosition(active.id, pos) }
    }

    private fun MediaItemEntity.toMedia3Item(
        subtitles: List<MediaItem.SubtitleConfiguration> = emptyList()
    ): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .apply {
                artworkPath?.let { path ->
                    val artUri = if (path.startsWith("content://") || path.startsWith("file://")) {
                        Uri.parse(path)
                    } else {
                        Uri.fromFile(File(path))
                    }
                    setArtworkUri(artUri)
                }
            }
            .build()
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(Uri.parse(uri))
            .setMediaMetadata(metadata)
            .apply {
                if (subtitles.isNotEmpty()) setSubtitleConfigurations(subtitles)
            }
            .build()
    }

    override fun onCleared() {
        sleepJob?.cancel()
        observerJob?.cancel()
        thumbnailWarmJob?.cancel()
        crossfadeJob?.cancel()
        persistCurrentPosition()
        _controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

fun formatCountdown(totalSec: Int): String {
    val safe = totalSec.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%d:%02d".format(mins, secs)
}
