package com.example.ui

import android.app.Application
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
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
import com.example.data.LibrarySortMode
import com.example.data.LoopMode
import com.example.data.LyricsParser
import com.example.data.LyricLine
import com.example.data.MediaBookmarkEntity
import com.example.data.MediaItemEntity
import com.example.data.MediaRepository
import com.example.data.MediaTrackInfo
import com.example.data.MusicBrowseMode
import com.example.data.OrientationLockMode
import com.example.data.PlayerSettingsEntity
import com.example.data.PlaylistSummary
import com.example.data.PlaylistTrackCrossRef
import com.example.data.RepeatModeState
import com.example.data.RoomReverbPreset
import com.example.data.SleepTimerOption
import com.example.data.SmartPlaylistKind
import com.example.data.SubtitleSizeOption
import com.example.data.ThemeAccent
import com.example.data.VideoAspectMode
import com.example.data.VideoBrowseMode
import com.example.data.VisualizerColorMode
import com.example.playback.BassEnergyBus
import com.example.playback.HydrogenPlaybackService
import com.example.playback.PlaybackEngineBridge
import com.example.studio.AudioWaveformExtractor
import com.example.studio.MediaStudioConfig
import com.example.studio.MediaStudioEngine
import com.example.studio.StudioExportState
import com.example.util.AppIconSwitcher
import com.example.widget.HydrogenMiniWidgetProvider
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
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
    val showInsightsSheet: Boolean = false,
    val showBookmarksSheet: Boolean = false,
    val activeBookmarks: List<MediaBookmarkEntity> = emptyList(),
    val editingMetadataItem: MediaItemEntity? = null,
    val pendingMetadataCoverUri: Uri? = null,
    val studioToolItem: MediaItemEntity? = null,
    val studioWaveform: List<Float> = emptyList(),
    val studioExportState: StudioExportState = StudioExportState.Idle,
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepRemainingSec: Int = 0,
    val isSleepFadingOut: Boolean = false,
    val audioQuality: AudioQualityInfo? = null,
    val eqBands: List<EqBandInfo> = emptyList(),
    val showLoopSheet: Boolean = false,
    val loopOneCompletedCount: Int = 0,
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

    val resolvedLoopTracks: List<MediaItemEntity>
        get() {
            val byId = audioItems.associateBy { it.id }
            return settings.loopTrackIds.mapNotNull { byId[it] }
        }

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
            val needle = homeSearchQuery.trim().lowercase()
            allMedia.filter { matchesQuery(it, homeSearchQuery) }
                .sortedWith(
                    compareBy<MediaItemEntity> { item ->
                        val title = item.title.lowercase()
                        val artist = item.artist.lowercase()
                        val album = item.album.lowercase()
                        when {
                            title == needle -> 0
                            title.startsWith(needle) -> 1
                            title.contains(needle) -> 2
                            artist.contains(needle) -> 3
                            album.contains(needle) -> 4
                            else -> 5
                        }
                    }.thenByDescending { it.lastPlayedAt ?: it.addedAt }
                )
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
        get() {
            val grouped = when (musicBrowseMode) {
                MusicBrowseMode.ARTISTS -> audioItems.groupBy { it.artist.ifBlank { "Unknown Artist" } }
                MusicBrowseMode.ALBUMS -> audioItems.groupBy { it.album.ifBlank { "Unknown Album" } }
                MusicBrowseMode.FOLDERS -> audioItems.groupBy { it.displayFolder }
                else -> return emptyList()
            }
            return sortGroups(grouped, settings.musicSort)
        }

    val videoFolders: List<Pair<String, Int>>
        get() = sortGroups(videoItems.groupBy { it.displayFolder }, settings.videoSort)

    val filteredAudioItems: List<MediaItemEntity>
        get() {
            val isCustomPlaylistOrder = musicBrowseMode == MusicBrowseMode.PLAYLISTS && activeSmartPlaylist == null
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
                    val group = selectedMusicGroup ?: return audioItems.sortedByLibraryMode(settings.musicSort)
                    audioItems.filter { it.artist.ifBlank { "Unknown Artist" } == group }
                }
                MusicBrowseMode.ALBUMS -> {
                    val group = selectedMusicGroup ?: return audioItems.sortedByLibraryMode(settings.musicSort)
                    audioItems.filter { it.album.ifBlank { "Unknown Album" } == group }
                }
                MusicBrowseMode.FOLDERS -> {
                    val group = selectedMusicGroup ?: return audioItems.sortedByLibraryMode(settings.musicSort)
                    audioItems.filter { it.displayFolder == group }
                }
            }
            val matched = base.filter { matchesQuery(it, musicSearchQuery) }
            return if (isCustomPlaylistOrder) matched else matched.sortedByLibraryMode(settings.musicSort)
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
                .sortedByLibraryMode(settings.videoSort)
        }

    val currentProgress: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val activeLyricIndex: Int
        get() = LyricsParser.activeLineIndex(lyrics, positionMs, settings.lyricsOffsetMs)

    val isSleepTimerActive: Boolean
        get() = sleepTimerOption != SleepTimerOption.OFF

    private fun sortGroups(
        grouped: Map<String, List<MediaItemEntity>>,
        mode: LibrarySortMode
    ): List<Pair<String, Int>> {
        val entries = grouped.entries.toList()
        val sorted = when (mode) {
            LibrarySortMode.RECENTLY_ADDED -> entries.sortedWith(
                compareByDescending<Map.Entry<String, List<MediaItemEntity>>> { e ->
                    e.value.maxOfOrNull { it.addedAt } ?: 0L
                }.thenBy { it.key.lowercase() }
            )
            LibrarySortMode.TITLE, LibrarySortMode.ARTIST -> entries.sortedBy { it.key.lowercase() }
            LibrarySortMode.DURATION -> entries.sortedWith(
                compareByDescending<Map.Entry<String, List<MediaItemEntity>>> { e ->
                    e.value.sumOf { it.durationMs }
                }.thenBy { it.key.lowercase() }
            )
            LibrarySortMode.MOST_PLAYED -> entries.sortedWith(
                compareByDescending<Map.Entry<String, List<MediaItemEntity>>> { e ->
                    e.value.sumOf { it.playCount }
                }.thenBy { it.key.lowercase() }
            )
        }
        return sorted.map { it.key to it.value.size }
    }

    private fun List<MediaItemEntity>.sortedByLibraryMode(mode: LibrarySortMode): List<MediaItemEntity> = when (mode) {
        LibrarySortMode.RECENTLY_ADDED -> sortedWith(
            compareByDescending<MediaItemEntity> { it.addedAt }.thenBy { it.title.lowercase() }
        )
        LibrarySortMode.TITLE -> sortedBy { it.title.lowercase() }
        LibrarySortMode.ARTIST -> sortedWith(
            compareBy<MediaItemEntity> { it.artist.ifBlank { "Unknown Artist" }.lowercase() }
                .thenBy { it.title.lowercase() }
        )
        LibrarySortMode.DURATION -> sortedWith(
            compareByDescending<MediaItemEntity> { it.durationMs }.thenBy { it.title.lowercase() }
        )
        LibrarySortMode.MOST_PLAYED -> sortedWith(
            compareByDescending<MediaItemEntity> { it.playCount }
                .thenByDescending { it.lastPlayedAt ?: 0L }
                .thenBy { it.title.lowercase() }
        )
    }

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

    // High-frequency telemetry streams read only by leaf animation/progress composables
    // so the root screen does not recompose 31 times per second during playback.
    private val _positionFlow = MutableStateFlow(0L)
    val positionFlow: StateFlow<Long> = _positionFlow.asStateFlow()

    private val _bassEnergyFlow = MutableStateFlow(0f)
    val bassEnergyFlow: StateFlow<Float> = _bassEnergyFlow.asStateFlow()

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
    private val loopRandomBag = mutableListOf<Long>()
    private val loopPreviousStack = mutableListOf<Long>()
    private var lastRandomReshuffleAtMs = 0L
    private var pendingPlayRequest: Pair<MediaItemEntity, List<MediaItemEntity>>? = null
    private var autoCrossfadeTriggeredForId: Long? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
            pushWidgetUpdate()
            if (!isPlaying) {
                BassEnergyBus.reset()
                _bassEnergyFlow.value = 0f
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

            // Enforce repeat-count limit (2x, 3x, 5x) for "This Song" loop mode
            if (
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT &&
                !matched.isVideo &&
                state.settings.activeLoopMode == LoopMode.ONE &&
                state.settings.loopRepeatLimit > 0
            ) {
                val nextCount = state.loopOneCompletedCount + 1
                if (nextCount >= state.settings.loopRepeatLimit) {
                    val limit = state.settings.loopRepeatLimit
                    _uiState.update { it.copy(loopOneCompletedCount = 0) }
                    viewModelScope.launch {
                        repository.updateSettings {
                            it.copy(
                                loopMode = LoopMode.OFF.name,
                                repeatMode = RepeatModeState.OFF.name
                            )
                        }
                    }
                    _controller?.repeatMode = Player.REPEAT_MODE_OFF
                    showTransientNotice("Finished ${limit}× song loop")
                    val ctrl = _controller
                    if (ctrl != null && ctrl.hasNextMediaItem()) {
                        ctrl.seekToNextMediaItem()
                        ctrl.play()
                    }
                    return
                } else {
                    _uiState.update { it.copy(loopOneCompletedCount = nextCount) }
                }
            }

            if (
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
                matched.isVideo &&
                !state.settings.autoPlayNextVideo
            ) {
                _controller?.pause()
                return
            }

            // Reset single-track loop counter when moving to a different track
            val trackChanged = state.activeMedia?.id != matched.id
            if (trackChanged && state.activeMedia != null) {
                loopPreviousStack.add(state.activeMedia.id)
                if (loopPreviousStack.size > 40) loopPreviousStack.removeAt(0)
            }

            autoCrossfadeTriggeredForId = null
            val curPos = _controller?.currentPosition?.coerceAtLeast(0L) ?: 0L
            _positionFlow.value = curPos
            _uiState.update {
                it.copy(
                    activeMedia = matched,
                    durationMs = matched.durationMs.coerceAtLeast(_controller?.duration?.coerceAtLeast(0L) ?: 0L),
                    positionMs = curPos,
                    loopOneCompletedCount = if (trackChanged) 0 else it.loopOneCompletedCount,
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

            // Reshuffle the upcoming bag silently when auto-advancing to the last item in a random loop
            val ctrl = _controller
            val mode = state.settings.activeLoopMode
            val nowMs = System.currentTimeMillis()
            if (
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
                !matched.isVideo &&
                mode.isRandom &&
                ctrl != null &&
                ctrl.mediaItemCount >= 2 &&
                ctrl.currentMediaItemIndex >= ctrl.mediaItemCount - 1 &&
                nowMs - lastRandomReshuffleAtMs > 2000L
            ) {
                lastRandomReshuffleAtMs = nowMs
                reshuffleUpcomingInController(ctrl, matched)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val ctrl = _controller ?: return
            val dur = ctrl.duration.takeIf { it > 0L } ?: _uiState.value.activeMedia?.durationMs ?: 0L
            val curPos = ctrl.currentPosition.coerceAtLeast(0L)
            _positionFlow.value = curPos
            _uiState.update {
                it.copy(
                    durationMs = dur,
                    positionMs = curPos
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
            _bassEnergyFlow.value = 0f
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
                PlaybackEngineBridge.applyReverbPreset(settings.reverbPresetEnum)
                PlaybackEngineBridge.applyAudioBalance(settings.audioBalance)
                PlaybackEngineBridge.setSkipSilence(settings.skipSilenceEnabled)
                PlaybackEngineBridge.autoResumeOnHeadset = settings.autoResumeOnHeadset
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
            var lastUiSecond = -1L
            var lastUiDur = -1L
            while (isActive) {
                val ctrl = _controller
                val playing = ctrl?.isPlaying == true
                if (playing) {
                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    val dur = ctrl.duration.takeIf { it > 0L } ?: _uiState.value.durationMs
                    val rawBass = BassEnergyBus.currentEnergy
                    smoothBass += (rawBass - smoothBass) * 0.45f
                    if (smoothBass < 0.004f && rawBass < 0.004f) smoothBass = 0f

                    // Push smooth 30Hz updates only to the dedicated leaf flows
                    if (pos != lastEmittedPos) {
                        lastEmittedPos = pos
                        _positionFlow.value = pos
                    }
                    if (abs(smoothBass - lastEmittedBass) >= 0.005f) {
                        lastEmittedBass = smoothBass
                        _bassEnergyFlow.value = smoothBass
                    }

                    // Throttle full-state uiState emissions to once per whole second (or duration change)
                    val wholeSecond = pos / 1000L
                    if (wholeSecond != lastUiSecond || dur != lastUiDur) {
                        lastUiSecond = wholeSecond
                        lastUiDur = dur
                        lastEmittedDur = dur
                        _uiState.update {
                            it.copy(
                                positionMs = pos,
                                durationMs = dur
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
                    // Automatic pre-end crossfade for audio tracks
                    val snapState = _uiState.value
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
                        lastEmittedBass = smoothBass
                        _bassEnergyFlow.value = smoothBass
                        delay(32L)
                    } else if (lastEmittedBass != 0f) {
                        smoothBass = 0f
                        lastEmittedBass = 0f
                        _bassEnergyFlow.value = 0f
                        delay(200L)
                    } else {
                        delay(200L)
                    }
                }
            }
        }
    }

    private fun syncFromController(controller: MediaController) {
        val currentId = controller.currentMediaItem?.mediaId?.toLongOrNull()
        val matched = currentId?.let { id -> _uiState.value.allMedia.firstOrNull { it.id == id } }
        val active = matched ?: _uiState.value.activeMedia
        val curPos = controller.currentPosition.coerceAtLeast(0L)
        _positionFlow.value = curPos
        _uiState.update {
            it.copy(
                activeMedia = active,
                isPlaying = controller.isPlaying,
                positionMs = curPos,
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
        val mode = settings.activeLoopMode
        when (mode) {
            LoopMode.ONE -> {
                ctrl.shuffleModeEnabled = false
                ctrl.repeatMode = Player.REPEAT_MODE_ONE
            }
            LoopMode.SELECTED_ORDER, LoopMode.ALL_RANDOM, LoopMode.SELECTED_RANDOM -> {
                ctrl.shuffleModeEnabled = false
                ctrl.repeatMode = Player.REPEAT_MODE_ALL
            }
            LoopMode.OFF -> {
                ctrl.shuffleModeEnabled = settings.shuffleEnabled
                ctrl.repeatMode = when (settings.repeatState) {
                    RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
                    RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
                    RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
                }
            }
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
            isPlaying = state.isPlaying,
            artworkRef = active?.artworkPath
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

    fun dismissMiniPlayer() {
        persistCurrentPosition()
        _controller?.pause()
        _controller?.stop()
        _uiState.update { it.copy(activeMedia = null, isPlaying = false) }
    }

    fun handleShortcutAction(action: String?) {
        when (action) {
            SHORTCUT_RESUME -> {
                val target = _uiState.value.activeMedia ?: _uiState.value.continueItem
                if (target != null) {
                    if (_uiState.value.activeMedia?.id != target.id) {
                        playMedia(target)
                    } else {
                        selectTab(if (target.isVideo) HydrogenTab.VIDEO else HydrogenTab.MUSIC)
                        if (!_uiState.value.isPlaying) togglePlayPause()
                    }
                } else {
                    selectTab(HydrogenTab.MUSIC)
                }
            }
            SHORTCUT_FAVORITES -> {
                _uiState.update {
                    it.copy(
                        currentTab = HydrogenTab.MUSIC,
                        musicBrowseMode = MusicBrowseMode.FAVORITES,
                        showMusicLibrarySheet = true
                    )
                }
            }
            SHORTCUT_VIDEOS -> selectTab(HydrogenTab.VIDEO)
        }
    }

    fun handleExternalMediaIntent(uri: Uri, mimeType: String?) {
        viewModelScope.launch {
            val item = repository.resolveOrImportExternalUri(uri, mimeType)
            if (item != null) {
                playMedia(item)
                showTransientNotice("Opened ${item.title}")
            } else {
                showTransientNotice("Could not open media file")
            }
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

    fun importAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanning = true) }
            try {
                val result = repository.importAudioUris(uris)
                when {
                    result.imported == 1 -> showTransientNotice("Imported 1 audio track")
                    result.imported > 1 -> showTransientNotice("Imported ${result.imported} audio tracks")
                    result.skippedDuplicates > 0 -> showTransientNotice("Selected audio is already in your library")
                    else -> _uiState.update { it.copy(errorMessage = "Could not import selected audio.") }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(errorMessage = "Could not import selected audio.") }
            } finally {
                _uiState.update { it.copy(isScanning = false) }
            }
        }
    }

    fun playMedia(item: MediaItemEntity, customQueue: List<MediaItemEntity>? = null) {
        val pool = customQueue ?: if (item.isVideo) _uiState.value.videoItems else _uiState.value.audioItems
        val queue = if (pool.any { it.id == item.id }) pool else listOf(item)
        val targetTab = if (item.isVideo) HydrogenTab.VIDEO else HydrogenTab.MUSIC
        _positionFlow.value = item.lastPositionMs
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
        _positionFlow.value = clamped
        _uiState.update { it.copy(positionMs = clamped) }
        _controller?.seekTo(clamped)
        _uiState.value.activeMedia?.id?.let { id ->
            viewModelScope.launch { repository.savePosition(id, clamped) }
        }
    }

    fun seekBy(deltaMs: Long) {
        seekTo(_positionFlow.value + deltaMs)
    }

    fun skipNext() {
        val ctrl = _controller ?: return
        val state = _uiState.value
        val active = state.activeMedia
        val mode = state.settings.activeLoopMode
        if (active != null && !active.isVideo && mode != LoopMode.OFF && mode != LoopMode.ONE) {
            val pool = resolveLoopPool(state, mode)
            if (pool.size >= 2) {
                val target = if (mode.isRandom) {
                    val nextId = nextFromRandomBag(pool.map { it.id }, active.id)
                    pool.firstOrNull { it.id == nextId } ?: pool.first()
                } else {
                    val idx = pool.indexOfFirst { it.id == active.id }
                    pool[(idx + 1).coerceAtLeast(0) % pool.size]
                }
                loopPreviousStack.add(active.id)
                if (loopPreviousStack.size > 40) loopPreviousStack.removeAt(0)
                playTrackInsideLoop(ctrl, target, pool, mode.isRandom)
                return
            }
        }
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
            return
        }
        val state = _uiState.value
        val active = state.activeMedia
        val mode = state.settings.activeLoopMode
        if (active != null && !active.isVideo && mode != LoopMode.OFF && mode != LoopMode.ONE) {
            val pool = resolveLoopPool(state, mode)
            if (pool.size >= 2) {
                if (mode.isRandom && loopPreviousStack.isNotEmpty()) {
                    val prevId = loopPreviousStack.removeAt(loopPreviousStack.lastIndex)
                    val prev = pool.firstOrNull { it.id == prevId }
                    if (prev != null && prev.id != active.id) {
                        playTrackInsideLoop(ctrl, prev, pool, isRandom = true)
                        return
                    }
                } else if (mode == LoopMode.SELECTED_ORDER) {
                    val idx = pool.indexOfFirst { it.id == active.id }.coerceAtLeast(0)
                    val prev = pool[(idx - 1 + pool.size) % pool.size]
                    playTrackInsideLoop(ctrl, prev, pool, isRandom = false)
                    return
                }
            }
        }
        if (ctrl.hasPreviousMediaItem()) {
            ctrl.seekToPreviousMediaItem()
            ctrl.volume = 1f
            ctrl.play()
        } else {
            ctrl.seekTo(0L)
        }
    }

    private fun resolveLoopPool(state: HydrogenUiState, mode: LoopMode): List<MediaItemEntity> {
        return when (mode) {
            LoopMode.ALL_RANDOM -> state.audioItems
            LoopMode.SELECTED_ORDER, LoopMode.SELECTED_RANDOM -> state.resolvedLoopTracks
            else -> emptyList()
        }
    }

    private fun nextFromRandomBag(poolIds: List<Long>, excludeId: Long?): Long? {
        if (poolIds.isEmpty()) return null
        if (poolIds.size == 1) return poolIds.first()
        val allowed = poolIds.toSet()
        loopRandomBag.retainAll { it in allowed && it != excludeId }
        if (loopRandomBag.isEmpty()) {
            val fresh = poolIds.shuffled().toMutableList()
            if (fresh.firstOrNull() == excludeId) {
                val swapIdx = fresh.indexOfFirst { it != excludeId }.coerceAtLeast(1)
                val tmp = fresh[0]
                fresh[0] = fresh[swapIdx]
                fresh[swapIdx] = tmp
            }
            loopRandomBag.addAll(fresh)
        }
        return loopRandomBag.removeAt(0)
    }

    private fun playTrackInsideLoop(
        ctrl: MediaController,
        target: MediaItemEntity,
        pool: List<MediaItemEntity>,
        isRandom: Boolean
    ) {
        val currentIdxInCtrl = (0 until ctrl.mediaItemCount).firstOrNull { i ->
            ctrl.getMediaItemAt(i).mediaId.toLongOrNull() == target.id
        }
        val expectedIds = pool.map { it.id }.toSet()
        val ctrlIds = (0 until ctrl.mediaItemCount).mapNotNull { ctrl.getMediaItemAt(it).mediaId.toLongOrNull() }.toSet()
        if (currentIdxInCtrl != null && ctrlIds == expectedIds) {
            ctrl.seekTo(currentIdxInCtrl, 0L)
            ctrl.volume = 1f
            ctrl.play()
            return
        }
        val ordered = if (isRandom) {
            listOf(target) + pool.filter { it.id != target.id }.shuffled()
        } else {
            pool
        }
        applyLoopQueueToController(ctrl, ordered, target.id, keepPosition = false)
    }

    private fun applyLoopQueueToController(
        ctrl: MediaController,
        orderedQueue: List<MediaItemEntity>,
        activeId: Long,
        keepPosition: Boolean
    ) {
        if (orderedQueue.isEmpty()) return
        val startIdx = orderedQueue.indexOfFirst { it.id == activeId }.coerceAtLeast(0)
        val resumePos = if (keepPosition) ctrl.currentPosition.coerceAtLeast(0L) else 0L
        val wasPlaying = ctrl.isPlaying
        val items = orderedQueue.map { it.toMedia3Item() }
        ctrl.setMediaItems(items, startIdx, resumePos)
        ctrl.repeatMode = Player.REPEAT_MODE_ALL
        ctrl.shuffleModeEnabled = false
        ctrl.prepare()
        if (wasPlaying || !keepPosition) {
            ctrl.volume = 1f
            ctrl.play()
        }
        _uiState.update { it.copy(queue = orderedQueue) }
    }

    private fun reshuffleUpcomingInController(ctrl: MediaController, current: MediaItemEntity) {
        val state = _uiState.value
        val mode = state.settings.activeLoopMode
        val pool = resolveLoopPool(state, mode)
        if (pool.size < 2) return
        val currentIdx = ctrl.currentMediaItemIndex
        val freshOrder = pool.filter { it.id != current.id }.shuffled()
        // Remove items before current (so queue stays compact and fresh) and append newly shuffled round
        if (currentIdx > 0) {
            ctrl.removeMediaItems(0, currentIdx)
        }
        if (ctrl.mediaItemCount > 1) {
            ctrl.removeMediaItems(1, ctrl.mediaItemCount)
        }
        ctrl.addMediaItems(freshOrder.map { it.toMedia3Item() })
        _uiState.update { it.copy(queue = listOf(current) + freshOrder) }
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

    fun setShowLoopSheet(show: Boolean) {
        _uiState.update { it.copy(showLoopSheet = show) }
    }

    fun toggleLoopActive() {
        val current = _uiState.value.settings
        val mode = current.activeLoopMode
        if (mode != LoopMode.OFF) {
            setLoopMode(LoopMode.OFF)
        } else {
            val remembered = current.rememberedLoopMode
            if (remembered.isSelectedLoop && _uiState.value.resolvedLoopTracks.size < 2) {
                setShowLoopSheet(true)
                showTransientNotice("Pick at least 2 songs to start looping")
            } else {
                setLoopMode(remembered)
            }
        }
    }

    fun setLoopMode(
        mode: LoopMode,
        trackIds: List<Long>? = null,
        startPlaybackIfNeeded: Boolean = false
    ) {
        val state = _uiState.value
        val validAudioIds = state.audioItems.map { it.id }.toSet()
        val chosenIds = (trackIds ?: state.settings.loopTrackIds)
            .filter { it in validAudioIds }
            .distinct()

        if (mode.isSelectedLoop && chosenIds.size < 2) {
            showTransientNotice("Select at least 2 songs to loop")
            return
        }

        val mappedRepeat = when (mode) {
            LoopMode.OFF -> RepeatModeState.OFF
            LoopMode.ONE -> RepeatModeState.ONE
            LoopMode.SELECTED_ORDER, LoopMode.ALL_RANDOM, LoopMode.SELECTED_RANDOM -> RepeatModeState.ALL
        }

        loopRandomBag.clear()
        loopPreviousStack.clear()
        _uiState.update { it.copy(loopOneCompletedCount = 0) }

        viewModelScope.launch {
            repository.updateSettings { s ->
                s.copy(
                    loopMode = mode.name,
                    lastActiveLoopMode = if (mode != LoopMode.OFF) mode.name else s.lastActiveLoopMode,
                    loopTrackIdsCsv = if (trackIds != null) chosenIds.joinToString(",") else s.loopTrackIdsCsv,
                    repeatMode = mappedRepeat.name,
                    shuffleEnabled = if (mode == LoopMode.OFF) false else mode.isRandom
                )
            }
        }

        val ctrl = _controller
        val active = state.activeMedia
        val byId = state.audioItems.associateBy { it.id }
        val pool = when (mode) {
            LoopMode.ALL_RANDOM -> state.audioItems
            LoopMode.SELECTED_ORDER, LoopMode.SELECTED_RANDOM -> chosenIds.mapNotNull { byId[it] }
            else -> emptyList()
        }

        if (ctrl != null && (mode == LoopMode.ALL_RANDOM || mode.isSelectedLoop) && pool.size >= 2) {
            val activeInPool = active != null && !active.isVideo && pool.any { it.id == active.id }
            val startTrack = if (activeInPool) active!! else pool.let { if (mode.isRandom) it.random() else it.first() }
            if (activeInPool || startPlaybackIfNeeded) {
                val ordered = if (mode.isRandom) {
                    listOf(startTrack) + pool.filter { it.id != startTrack.id }.shuffled()
                } else {
                    pool
                }
                applyLoopQueueToController(
                    ctrl = ctrl,
                    orderedQueue = ordered,
                    activeId = startTrack.id,
                    keepPosition = activeInPool
                )
                if (!activeInPool && startPlaybackIfNeeded) {
                    _uiState.update { it.copy(currentTab = HydrogenTab.MUSIC, activeMedia = startTrack) }
                    loadArtworkAccentAndLyrics(startTrack)
                }
            }
        } else if (ctrl != null) {
            ctrl.repeatMode = when (mappedRepeat) {
                RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
                RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
                RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
            }
            ctrl.shuffleModeEnabled = false
        }

        val notice = when (mode) {
            LoopMode.OFF -> "Loop turned off"
            LoopMode.ONE -> {
                val lim = state.settings.loopRepeatLimit
                if (lim > 0) "Looping this song (${lim}×)" else "Looping this song"
            }
            LoopMode.SELECTED_ORDER -> "Looping ${pool.size} songs in order"
            LoopMode.ALL_RANDOM -> "Looping all ${pool.size} songs randomly"
            LoopMode.SELECTED_RANDOM -> "Looping ${pool.size} songs randomly"
        }
        showTransientNotice(notice)
    }

    fun setLoopTrackIds(trackIds: List<Long>) {
        val valid = _uiState.value.audioItems.map { it.id }.toSet()
        val clean = trackIds.filter { it in valid }.distinct()
        loopRandomBag.clear()
        viewModelScope.launch {
            repository.updateSettings { it.copy(loopTrackIdsCsv = clean.joinToString(",")) }
        }
    }

    fun addTrackToLoop(track: MediaItemEntity) {
        if (track.isVideo) return
        val state = _uiState.value
        val existing = state.settings.loopTrackIds.toMutableList()
        if (existing.isEmpty()) {
            state.activeMedia?.takeIf { !it.isVideo && it.id != track.id }?.let { active ->
                existing.add(active.id)
            }
        }
        if (track.id !in existing) {
            existing.add(track.id)
        }
        val mode = state.settings.activeLoopMode
        if (mode.isSelectedLoop && existing.size >= 2) {
            setLoopMode(mode, existing, startPlaybackIfNeeded = false)
        } else {
            setLoopTrackIds(existing)
            showTransientNotice("Added to Loop (${existing.size} songs)")
        }
    }

    fun setLoopRepeatLimit(limit: Int) {
        val clean = limit.coerceIn(0, 5)
        _uiState.update { it.copy(loopOneCompletedCount = 0) }
        viewModelScope.launch {
            repository.updateSettings { it.copy(loopRepeatLimit = clean) }
        }
        showTransientNotice(if (clean == 0) "Repeat set to endless (∞)" else "Will repeat this song ${clean}×")
    }

    fun saveLoopAsPlaylist(name: String, trackIds: List<Long>) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || trackIds.isEmpty()) return
        val byId = _uiState.value.audioItems.associateBy { it.id }
        val tracks = trackIds.mapNotNull { byId[it] }
        if (tracks.isEmpty()) return
        viewModelScope.launch {
            val pid = repository.createPlaylist(trimmed)
            if (pid > 0L) {
                tracks.forEach { repository.addTrackToPlaylist(pid, it.id) }
                showTransientNotice("Saved \"$trimmed\" (${tracks.size} songs)")
            }
        }
    }

    fun cycleRepeatMode() {
        toggleLoopActive()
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

    fun setVisualizerColorMode(mode: VisualizerColorMode) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(visualizerColorMode = mode.name) }
        }
    }

    fun setMusicSortMode(mode: LibrarySortMode) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(musicSortMode = mode.name) }
        }
    }

    fun setVideoSortMode(mode: LibrarySortMode) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(videoSortMode = mode.name) }
        }
    }

    fun toggleAutoResumeOnHeadset() {
        val next = !_uiState.value.settings.autoResumeOnHeadset
        PlaybackEngineBridge.autoResumeOnHeadset = next
        viewModelScope.launch {
            repository.updateSettings { it.copy(autoResumeOnHeadset = next) }
        }
        showTransientNotice(if (next) "Headset auto-resume on" else "Headset auto-resume off")
    }

    fun toggleHapticsEnabled() {
        val next = !_uiState.value.settings.hapticsEnabled
        viewModelScope.launch {
            repository.updateSettings { it.copy(hapticsEnabled = next) }
        }
        showTransientNotice(if (next) "Haptic feedback on" else "Haptic feedback off")
    }

    fun toggleLitePerformanceMode() {
        val next = !_uiState.value.settings.litePerformanceMode
        viewModelScope.launch {
            repository.updateSettings { it.copy(litePerformanceMode = next) }
        }
        showTransientNotice(if (next) "Lite Performance Mode on" else "Lite Performance Mode off")
    }

    fun toggleAlbumArtHaloEnabled() {
        val next = !_uiState.value.settings.albumArtHaloEnabled
        viewModelScope.launch {
            repository.updateSettings { it.copy(albumArtHaloEnabled = next) }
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

    fun setCustomAccentArgb(argb: Int?) {
        viewModelScope.launch {
            repository.updateSettings {
                it.copy(
                    customAccentArgb = argb,
                    matchAlbumArtColor = false
                )
            }
        }
    }

    fun toggleMatchAlbumArtColor() {
        val next = !_uiState.value.settings.matchAlbumArtColor
        viewModelScope.launch {
            repository.updateSettings { it.copy(matchAlbumArtColor = next) }
        }
    }

    fun setAppIconStyle(style: AppIconStyle) {
        AppIconSwitcher.apply(getApplication(), style)
        viewModelScope.launch {
            repository.updateSettings { it.copy(appIconStyle = style.name) }
        }
        showTransientNotice("App icon updated to ${style.label}")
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

    fun setAudioBalance(balance: Float) {
        val clamped = balance.coerceIn(-1f, 1f)
        val snapped = if (kotlin.math.abs(clamped) < 0.04f) 0f else clamped
        PlaybackEngineBridge.applyAudioBalance(snapped)
        viewModelScope.launch {
            repository.updateSettings { it.copy(audioBalance = snapped) }
        }
    }

    fun setReverbPreset(preset: RoomReverbPreset) {
        PlaybackEngineBridge.applyReverbPreset(preset)
        viewModelScope.launch {
            repository.updateSettings { it.copy(reverbPreset = preset.code) }
        }
    }

    fun setShowInsightsSheet(show: Boolean) {
        _uiState.update { it.copy(showInsightsSheet = show) }
    }

    private var bookmarkObserverJob: Job? = null

    fun setShowBookmarksSheet(show: Boolean) {
        _uiState.update { it.copy(showBookmarksSheet = show) }
        if (show) {
            val mediaId = _uiState.value.activeMedia?.id
            bookmarkObserverJob?.cancel()
            if (mediaId != null) {
                bookmarkObserverJob = viewModelScope.launch {
                    repository.observeBookmarks(mediaId).collect { list ->
                        _uiState.update { it.copy(activeBookmarks = list) }
                    }
                }
            } else {
                _uiState.update { it.copy(activeBookmarks = emptyList()) }
            }
        } else {
            bookmarkObserverJob?.cancel()
        }
    }

    fun addBookmarkAtCurrent(label: String) {
        val active = _uiState.value.activeMedia ?: return
        val posMs = positionFlow.value.coerceAtLeast(_uiState.value.positionMs)
        viewModelScope.launch {
            repository.addBookmark(active.id, posMs, label)
            showTransientNotice("Bookmark saved at ${formatDuration(posMs)}")
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            repository.deleteBookmark(id)
        }
    }

    fun shareLyricQuote(lyricLine: String, isDark: Boolean, accentArgb: Int) {
        val active = _uiState.value.activeMedia ?: return
        viewModelScope.launch {
            val ok = com.example.util.LyricCardExporter.shareLyricCard(
                context = getApplication(),
                lyricLine = lyricLine,
                trackTitle = active.title,
                artist = active.artist,
                isDark = isDark,
                accentArgb = accentArgb
            )
            if (!ok) {
                showTransientNotice("Could not create lyric card")
            }
        }
    }

    fun buildActivePlaylistM3u(): Pair<String, String>? {
        val state = _uiState.value
        val pid = state.activePlaylistId ?: return null
        val summary = state.playlists.firstOrNull { it.playlist.id == pid } ?: return null
        val tracks = state.filteredAudioItems
        val safeName = summary.playlist.name.replace(Regex("[^a-zA-Z0-9._ -]"), "_").ifBlank { "playlist" }
        return "$safeName.m3u" to com.example.util.M3uPlaylistHelper.export(summary.playlist.name, tracks)
    }

    fun exportPlaylistM3uToUri(targetUri: Uri) {
        val payload = buildActivePlaylistM3u() ?: run {
            showTransientNotice("Open a playlist first to export")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val ok = runCatching {
                getApplication<Application>().contentResolver.openOutputStream(targetUri)?.use { out ->
                    out.write(payload.second.toByteArray(Charsets.UTF_8))
                } != null
            }.getOrDefault(false)
            withContext(Dispatchers.Main) {
                showTransientNotice(if (ok) "Exported ${payload.first}" else "Failed to export playlist")
            }
        }
    }

    fun importPlaylistM3uFromUri(sourceUri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val content = runCatching {
                getApplication<Application>().contentResolver.openInputStream(sourceUri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                }
            }.getOrNull()
            if (content.isNullOrBlank()) {
                withContext(Dispatchers.Main) { showTransientNotice("Could not read .m3u file") }
                return@launch
            }
            val (parsedName, entries) = com.example.util.M3uPlaylistHelper.parse(content)
            val fallbackName = sourceUri.lastPathSegment?.substringAfterLast('/')
                ?.substringBeforeLast('.')?.ifBlank { "Imported Playlist" } ?: "Imported Playlist"
            val playlistName = parsedName ?: fallbackName
            val matched = com.example.util.M3uPlaylistHelper.matchEntriesToLibrary(entries, _uiState.value.allMedia)
            if (matched.isEmpty()) {
                withContext(Dispatchers.Main) {
                    showTransientNotice("No matching library tracks found in .m3u")
                }
                return@launch
            }
            val pid = repository.createPlaylist(playlistName)
            if (pid > 0L) {
                repository.addTracksToPlaylist(pid, matched.map { it.id })
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(activePlaylistId = pid, musicBrowseMode = MusicBrowseMode.PLAYLISTS) }
                    showTransientNotice("Imported ${matched.size} tracks to \"$playlistName\"")
                }
            }
        }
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

    fun addTracksToPlaylist(playlistId: Long, items: List<MediaItemEntity>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            repository.addTracksToPlaylist(playlistId, items.map { it.id })
            showTransientNotice(
                if (items.size == 1) "Added 1 track to playlist"
                else "Added ${items.size} tracks to playlist"
            )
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

    // Studio Tools (Convert & Edit — non-destructive new copy)
    private var studioExportJob: Job? = null
    private var studioWaveformJob: Job? = null

    fun openStudioTools(item: MediaItemEntity) {
        studioExportJob?.cancel()
        studioWaveformJob?.cancel()
        _uiState.update {
            it.copy(
                studioToolItem = item,
                studioWaveform = emptyList(),
                studioExportState = StudioExportState.Idle
            )
        }
        if (!item.isVideo) {
            val ctx = getApplication<Application>()
            studioWaveformJob = viewModelScope.launch {
                val bars = AudioWaveformExtractor.extractWaveform(ctx, item.uri, barCount = 56)
                if (_uiState.value.studioToolItem?.id == item.id && bars.isNotEmpty()) {
                    _uiState.update { it.copy(studioWaveform = bars) }
                }
            }
        }
    }

    fun dismissStudioTools() {
        if (_uiState.value.studioExportState is StudioExportState.Running) return
        studioWaveformJob?.cancel()
        _uiState.update {
            it.copy(
                studioToolItem = null,
                studioWaveform = emptyList(),
                studioExportState = StudioExportState.Idle
            )
        }
    }

    fun cancelStudioExport() {
        studioExportJob?.cancel()
        studioExportJob = null
        _uiState.update { it.copy(studioExportState = StudioExportState.Idle) }
        showTransientNotice("Export cancelled")
    }

    fun startStudioExport(config: MediaStudioConfig) {
        val target = _uiState.value.studioToolItem ?: return
        if (_uiState.value.studioExportState is StudioExportState.Running) return
        studioExportJob?.cancel()
        val ctx = getApplication<Application>()
        _uiState.update {
            it.copy(studioExportState = StudioExportState.Running(0.02f, "Preparing export…"))
        }
        studioExportJob = viewModelScope.launch {
            try {
                val result = MediaStudioEngine.exportMedia(
                    context = ctx,
                    source = target,
                    config = config,
                    onProgress = { progress, label ->
                        _uiState.update {
                            if (it.studioExportState is StudioExportState.Running) {
                                it.copy(studioExportState = StudioExportState.Running(progress, label))
                            } else {
                                it
                            }
                        }
                    }
                )
                _uiState.update {
                    it.copy(
                        studioExportState = StudioExportState.Success(
                            displayName = result.displayName,
                            uri = result.uri,
                            isVideo = result.isVideo,
                            sizeBytes = result.sizeBytes
                        )
                    )
                }
                showTransientNotice("Saved ${result.displayName}")
                scanDeviceMedia(scanAudio = !result.isVideo || _uiState.value.hasAudioPermission, scanVideo = result.isVideo || _uiState.value.hasVideoPermission)
            } catch (_: kotlinx.coroutines.CancellationException) {
                _uiState.update { it.copy(studioExportState = StudioExportState.Idle) }
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        studioExportState = StudioExportState.Error(
                            t.message?.takeIf { m -> m.isNotBlank() }
                                ?: "Couldn't export this file with the selected settings."
                        )
                    )
                }
            } finally {
                studioExportJob = null
            }
        }
    }

    fun playStudioExportedCopy(success: StudioExportState.Success) {
        val source = _uiState.value.studioToolItem
        val found = _uiState.value.allMedia.firstOrNull { it.uri == success.uri }
        val playable = found ?: MediaItemEntity(
            id = -(System.currentTimeMillis() and 0x7FFFFFFFL),
            uri = success.uri,
            mediaType = if (success.isVideo) com.example.data.MediaType.VIDEO.name else com.example.data.MediaType.AUDIO.name,
            title = success.displayName.substringBeforeLast('.').replace('_', ' '),
            artist = source?.artist ?: if (success.isVideo) "Hydrogen" else "Exported Audio",
            album = "Hydrogen Studio",
            durationMs = source?.durationMs ?: 0L,
            folderName = "Hydrogen"
        )
        studioWaveformJob?.cancel()
        _uiState.update {
            it.copy(
                studioToolItem = null,
                studioWaveform = emptyList(),
                studioExportState = StudioExportState.Idle
            )
        }
        playMedia(playable)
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
        removeTracksFromLibrary(listOf(item))
    }

    fun removeTracksFromLibrary(items: List<MediaItemEntity>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val ids = items.map { it.id }.toSet()
            val wasActive = _uiState.value.activeMedia?.id in ids
            if (wasActive) {
                _controller?.stop()
                _controller?.clearMediaItems()
                _positionFlow.value = 0L
                _bassEnergyFlow.value = 0f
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
            repository.removeTracksFromLibrary(items)
            dismissError()
            if (items.size > 1) {
                showTransientNotice("Removed ${items.size} tracks from library")
            }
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
            _positionFlow.value = 0L
            _bassEnergyFlow.value = 0f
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
        val pos = _controller?.currentPosition?.coerceAtLeast(0L) ?: _positionFlow.value
        viewModelScope.launch { repository.savePosition(active.id, pos) }
    }

    private val artworkBytesCache = LruCache<String, ByteArray>(8)

    private fun loadArtworkBytesForNotification(path: String): ByteArray? = runCatching {
        artworkBytesCache.get(path)?.let { return it }
        val file = when {
            path.startsWith("file://") -> File(Uri.parse(path).path ?: return null)
            path.startsWith("content://") -> return null
            else -> File(path)
        }
        if (!file.exists() || !file.isFile) return null
        val bytes = if (file.length() in 1L..200_000L) {
            file.readBytes()
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
            bmp.recycle()
            out.toByteArray()
        }
        if (bytes.isNotEmpty() && bytes.size <= 350_000) {
            artworkBytesCache.put(path, bytes)
            bytes
        } else {
            null
        }
    }.getOrNull()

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
                    loadArtworkBytesForNotification(path)?.let { bytes ->
                        setArtworkData(bytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                    }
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
        studioExportJob?.cancel()
        studioWaveformJob?.cancel()
        persistCurrentPosition()
        _controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }

    companion object {
        const val SHORTCUT_RESUME = "com.example.action.SHORTCUT_RESUME"
        const val SHORTCUT_FAVORITES = "com.example.action.SHORTCUT_FAVORITES"
        const val SHORTCUT_VIDEOS = "com.example.action.SHORTCUT_VIDEOS"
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
