package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.EqPreset
import com.example.data.MediaItemEntity
import com.example.data.MusicBrowseMode
import com.example.data.PlaylistSummary
import com.example.data.SleepTimerOption
import com.example.data.SmartPlaylistKind
import com.example.ui.HydrogenUiState
import com.example.ui.components.GlassIconCapsule
import com.example.ui.components.MediaArtwork
import com.example.ui.components.SubtleTagChip
import com.example.ui.formatCountdown
import com.example.ui.formatDuration
import com.example.ui.theme.LocalHydrogenPalette
import com.example.ui.theme.TabularTimestampStyle
import kotlin.math.abs
import kotlin.math.roundToInt

private val MusicSpeedOptions = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicLibrarySheet(
    state: HydrogenUiState,
    onDismiss: () -> Unit,
    onRescan: () -> Unit,
    onRequestPermissions: () -> Unit,
    onSearchChange: (String) -> Unit,
    onBrowseModeChange: (MusicBrowseMode) -> Unit,
    onSelectGroup: (String?) -> Unit,
    onSelectPlaylist: (Long?) -> Unit,
    onSelectSmartPlaylist: (SmartPlaylistKind?) -> Unit = {},
    onEditMetadata: (MediaItemEntity) -> Unit = {},
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddTrackToPlaylist: (Long, MediaItemEntity) -> Unit,
    onRemoveTrackFromPlaylist: (Long, Long) -> Unit,
    onPlayMedia: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onPlayNext: (MediaItemEntity) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onRemoveItem: (MediaItemEntity) -> Unit
) {
    val palette = LocalHydrogenPalette.current
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<PlaylistSummary?>(null) }
    var addToPlaylistTrack by remember { mutableStateOf<MediaItemEntity?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(560.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val inDrilldown = (state.musicBrowseMode == MusicBrowseMode.PLAYLISTS &&
                        (state.activePlaylistId != null || state.activeSmartPlaylist != null)) ||
                        state.selectedMusicGroup != null
                    if (inDrilldown) {
                        IconButton(
                            onClick = {
                                if (state.musicBrowseMode == MusicBrowseMode.PLAYLISTS) {
                                    onSelectPlaylist(null)
                                    onSelectSmartPlaylist(null)
                                } else onSelectGroup(null)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = palette.ink
                            )
                        }
                    }
                    val headerText = when {
                        state.musicBrowseMode == MusicBrowseMode.PLAYLISTS && state.activeSmartPlaylist != null ->
                            state.activeSmartPlaylist.label
                        state.musicBrowseMode == MusicBrowseMode.PLAYLISTS && state.activePlaylistId != null ->
                            state.playlists.firstOrNull { it.playlist.id == state.activePlaylistId }?.playlist?.name ?: "Playlist"
                        state.selectedMusicGroup != null -> state.selectedMusicGroup
                        else -> "Audio Library"
                    }
                    Text(
                        text = headerText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.musicBrowseMode == MusicBrowseMode.PLAYLISTS &&
                        state.activePlaylistId == null &&
                        state.activeSmartPlaylist == null
                    ) {
                        GlassIconCapsule(
                            icon = Icons.Rounded.Add,
                            contentDescription = "New playlist",
                            onClick = { showCreatePlaylistDialog = true },
                            testTag = "music_new_playlist_button"
                        )
                    }
                    GlassIconCapsule(
                        icon = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.rescan_library),
                        onClick = { if (state.hasAudioPermission) onRescan() else onRequestPermissions() },
                        testTag = "music_sheet_rescan_button"
                    )
                }
            }

            OutlinedTextField(
                value = state.musicSearchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(stringResource(R.string.search_music_hint), color = palette.inkMuted) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.inkMuted) },
                trailingIcon = {
                    if (state.musicSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = palette.inkMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primary,
                    unfocusedBorderColor = palette.glassBorderMid,
                    focusedContainerColor = palette.glassFillBottom,
                    unfocusedContainerColor = palette.glassFillBottom,
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("music_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val modes = listOf(
                    MusicBrowseMode.ALL to "All",
                    MusicBrowseMode.FAVORITES to "Favorites",
                    MusicBrowseMode.PLAYLISTS to "Playlists",
                    MusicBrowseMode.ARTISTS to "Artists",
                    MusicBrowseMode.ALBUMS to "Albums",
                    MusicBrowseMode.FOLDERS to "Folders"
                )
                items(modes, key = { it.first.name }) { (mode, label) ->
                    SubtleTagChip(
                        label = label,
                        selected = state.musicBrowseMode == mode,
                        onClick = { onBrowseModeChange(mode) },
                        testTag = "music_browse_${mode.name.lowercase()}"
                    )
                }
            }

            when {
                state.musicBrowseMode == MusicBrowseMode.PLAYLISTS &&
                    state.activePlaylistId == null &&
                    state.activeSmartPlaylist == null -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item(key = "smart_playlists_header") {
                            Text(
                                text = stringResource(R.string.auto_playlists).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.deepAccent,
                                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                            )
                        }
                        items(SmartPlaylistKind.entries, key = { "smart_${it.name}" }) { kind ->
                            val tracks = state.smartPlaylistTracks(kind)
                            SmartPlaylistRow(
                                kind = kind,
                                trackCount = tracks.size,
                                coverArtworkPath = tracks.firstOrNull { !it.artworkPath.isNullOrBlank() }?.artworkPath,
                                onOpen = { onSelectSmartPlaylist(kind) }
                            )
                        }
                        item(key = "user_playlists_header") {
                            Column {
                                HorizontalDivider(
                                    color = palette.divider.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                                Text(
                                    text = "YOUR PLAYLISTS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.deepAccent,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                        }
                        if (state.playlists.isEmpty()) {
                            item(key = "no_user_playlists") {
                                Text(
                                    text = "Tap + to create your first playlist.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.inkMuted,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        } else {
                            items(state.playlists, key = { "pl_${it.playlist.id}" }) { summary ->
                                PlaylistRow(
                                    summary = summary,
                                    onOpen = { onSelectPlaylist(summary.playlist.id) },
                                    onRename = { renameTarget = summary },
                                    onDelete = { onDeletePlaylist(summary.playlist.id) }
                                )
                            }
                        }
                    }
                }

                (state.musicBrowseMode == MusicBrowseMode.ARTISTS ||
                    state.musicBrowseMode == MusicBrowseMode.ALBUMS ||
                    state.musicBrowseMode == MusicBrowseMode.FOLDERS) && state.selectedMusicGroup == null -> {
                    val groups = state.musicGroups
                    if (groups.isEmpty()) {
                        EmptySheetMessage("No audio found on your device yet.")
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(groups, key = { "grp_${it.first}" }) { (label, count) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectGroup(label) }
                                        .padding(vertical = 12.dp, horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.surface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Folder,
                                            contentDescription = null,
                                            tint = palette.deepAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (count == 1) "1 track" else "$count tracks",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.inkMuted
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    color = palette.divider.copy(alpha = 0.4f),
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(start = 62.dp)
                                )
                            }
                        }
                    }
                }

                state.filteredAudioItems.isEmpty() -> {
                    EmptySheetMessage(
                        if (state.audioItems.isEmpty()) "No local audio found yet."
                        else "No tracks match this view."
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(state.filteredAudioItems, key = { it.id }) { track ->
                            AudioTrackRichRow(
                                track = track,
                                isActive = state.activeMedia?.id == track.id,
                                inPlaylist = state.musicBrowseMode == MusicBrowseMode.PLAYLISTS && state.activePlaylistId != null,
                                onPlay = { onPlayMedia(track, state.filteredAudioItems) },
                                onPlayNext = { onPlayNext(track) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                onAddToPlaylist = { addToPlaylistTrack = track },
                                onRemoveFromPlaylist = {
                                    state.activePlaylistId?.let { pid -> onRemoveTrackFromPlaylist(pid, track.id) }
                                },
                                onEditMetadata = { onEditMetadata(track) },
                                onRemove = { onRemoveItem(track) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylistDialog) {
        PlaylistNameDialog(
            title = "New Playlist",
            initialName = "",
            onDismiss = { showCreatePlaylistDialog = false },
            onConfirm = { name ->
                onCreatePlaylist(name)
                showCreatePlaylistDialog = false
            }
        )
    }

    renameTarget?.let { target ->
        PlaylistNameDialog(
            title = "Rename Playlist",
            initialName = target.playlist.name,
            onDismiss = { renameTarget = null },
            onConfirm = { name ->
                onRenamePlaylist(target.playlist.id, name)
                renameTarget = null
            }
        )
    }

    addToPlaylistTrack?.let { track ->
        AlertDialog(
            onDismissRequest = { addToPlaylistTrack = null },
            containerColor = palette.card,
            title = { Text("Add to Playlist", color = palette.ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (state.playlists.isEmpty()) {
                        Text("No playlists yet. Create one first.", color = palette.inkMuted)
                    } else {
                        state.playlists.forEach { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onAddTrackToPlaylist(pl.playlist.id, track)
                                        addToPlaylistTrack = null
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(pl.playlist.name, style = MaterialTheme.typography.titleSmall, color = palette.ink)
                                Text("${pl.trackCount}", style = TabularTimestampStyle, color = palette.inkMuted)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        addToPlaylistTrack = null
                        showCreatePlaylistDialog = true
                    }
                ) { Text("New Playlist", color = palette.deepAccent) }
            },
            dismissButton = {
                TextButton(onClick = { addToPlaylistTrack = null }) {
                    Text("Close", color = palette.inkMuted)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QueueAndToolsSheet(
    state: HydrogenUiState,
    onDismiss: () -> Unit,
    onSetMusicSpeed: (Float) -> Unit,
    onSetSleepTimer: (SleepTimerOption) -> Unit,
    onSetSleepFadeOutSec: (Int) -> Unit = {},
    onSetEqPreset: (EqPreset) -> Unit,
    onPlayMedia: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onRemoveFromQueue: (MediaItemEntity) -> Unit,
    onClearQueue: () -> Unit = {},
    onSaveQueueAsPlaylist: (String) -> Unit = {},
    onEditMetadata: (MediaItemEntity) -> Unit = {}
) {
    val palette = LocalHydrogenPalette.current
    val density = LocalDensity.current
    val queueList = state.queue.filter { !it.isVideo }.ifEmpty { state.audioItems }
    var showSaveDialog by remember { mutableStateOf(false) }
    var draggedIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val rowSwapThresholdPx = with(density) { 54.dp.toPx() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(600.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("MUSIC SPEED", style = MaterialTheme.typography.labelSmall, color = palette.deepAccent)
                Text(
                    text = "${"%.2f".format(state.settings.musicPlaybackSpeed).trimEnd('0').trimEnd('.')}×",
                    style = TabularTimestampStyle,
                    color = palette.deepAccent
                )
            }
            Slider(
                value = state.settings.musicPlaybackSpeed.coerceIn(0.5f, 2.5f),
                onValueChange = { raw ->
                    val snapped = (raw * 20f).roundToInt() / 20f
                    onSetMusicSpeed(snapped)
                },
                valueRange = 0.5f..2.5f,
                colors = SliderDefaults.colors(
                    thumbColor = palette.primary,
                    activeTrackColor = palette.primary,
                    inactiveTrackColor = palette.divider
                ),
                modifier = Modifier.testTag("music_speed_slider")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MusicSpeedOptions.forEach { spd ->
                    val active = abs(state.settings.musicPlaybackSpeed - spd) < 0.01f
                    SubtleTagChip(
                        label = "${spd}x".replace(".0x", "x"),
                        selected = active,
                        onClick = { onSetMusicSpeed(spd) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("SLEEP TIMER", style = MaterialTheme.typography.labelSmall, color = palette.deepAccent)
                if (state.isSleepTimerActive) {
                    Text(
                        text = when {
                            state.sleepTimerOption == SleepTimerOption.END_OF_TRACK -> "Track end"
                            state.isSleepFadingOut -> "Fading · ${formatCountdown(state.sleepRemainingSec)}"
                            else -> formatCountdown(state.sleepRemainingSec)
                        },
                        style = TabularTimestampStyle,
                        color = palette.deepAccent
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SleepTimerOption.entries.forEach { opt ->
                    SubtleTagChip(
                        label = opt.label,
                        selected = state.sleepTimerOption == opt,
                        onClick = { onSetSleepTimer(opt) },
                        testTag = "sleep_chip_${opt.name.lowercase()}"
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Fade-out", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                listOf(0 to "Off", 10 to "10s", 20 to "20s", 30 to "30s").forEach { (sec, label) ->
                    SubtleTagChip(
                        label = label,
                        selected = state.settings.sleepFadeOutSec == sec,
                        onClick = { onSetSleepFadeOutSec(sec) },
                        testTag = "sleep_fade_$sec"
                    )
                }
            }

            Text("EQUALIZER", style = MaterialTheme.typography.labelSmall, color = palette.deepAccent)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EqPreset.entries, key = { it.name }) { preset ->
                    SubtleTagChip(
                        label = preset.label,
                        selected = state.settings.customEqBands.isBlank() && state.settings.equalizerPreset == preset,
                        onClick = { onSetEqPreset(preset) }
                    )
                }
            }

            HorizontalDivider(color = palette.divider.copy(alpha = 0.6f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Up Next", style = MaterialTheme.typography.headlineSmall, color = palette.ink)
                if (queueList.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        state.activeMedia?.takeIf { !it.isVideo }?.let { active ->
                            IconButton(
                                onClick = { onEditMetadata(active) },
                                modifier = Modifier.testTag("queue_edit_active_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.edit_details),
                                    tint = palette.deepAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        TextButton(
                            onClick = { showSaveDialog = true },
                            modifier = Modifier.testTag("queue_save_playlist_button")
                        ) {
                            Text("Save", color = palette.deepAccent)
                        }
                        if (state.queue.isNotEmpty()) {
                            TextButton(
                                onClick = onClearQueue,
                                modifier = Modifier.testTag("queue_clear_button")
                            ) {
                                Text("Clear", color = palette.inkMuted)
                            }
                        }
                    }
                }
            }

            if (queueList.isEmpty()) {
                EmptySheetMessage("Your queue is empty.")
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    itemsIndexed(queueList, key = { _, it -> "q_${it.id}" }) { idx, item ->
                        val isActive = state.activeMedia?.id == item.id
                        val isDragging = draggedIndex == idx
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragging) 10f else 0f)
                                .graphicsLayer {
                                    translationY = if (isDragging) dragOffsetY else 0f
                                    scaleX = if (isDragging) 1.02f else 1f
                                    scaleY = if (isDragging) 1.02f else 1f
                                }
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isDragging) palette.surface else androidx.compose.ui.graphics.Color.Transparent)
                                .clickable {
                                    onPlayMedia(item, queueList)
                                    onDismiss()
                                }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (state.queue.size > 1) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .pointerInput(idx, queueList.size) {
                                            detectVerticalDragGestures(
                                                onDragStart = {
                                                    draggedIndex = idx
                                                    dragOffsetY = 0f
                                                },
                                                onDragEnd = {
                                                    draggedIndex = -1
                                                    dragOffsetY = 0f
                                                },
                                                onDragCancel = {
                                                    draggedIndex = -1
                                                    dragOffsetY = 0f
                                                },
                                                onVerticalDrag = { _, deltaY ->
                                                    dragOffsetY += deltaY
                                                    if (dragOffsetY > rowSwapThresholdPx && draggedIndex < queueList.lastIndex) {
                                                        val next = draggedIndex + 1
                                                        onMoveQueueItem(draggedIndex, next)
                                                        draggedIndex = next
                                                        dragOffsetY -= rowSwapThresholdPx
                                                    } else if (dragOffsetY < -rowSwapThresholdPx && draggedIndex > 0) {
                                                        val prev = draggedIndex - 1
                                                        onMoveQueueItem(draggedIndex, prev)
                                                        draggedIndex = prev
                                                        dragOffsetY += rowSwapThresholdPx
                                                    }
                                                }
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = "Reorder track",
                                        tint = if (isDragging) palette.deepAccent else palette.inkMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            MediaArtwork(
                                artworkPath = item.artworkPath,
                                contentDescription = item.title,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(42.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isActive) palette.deepAccent else palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.artist} · ${formatDuration(item.durationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (state.queue.size > 1) {
                                IconButton(
                                    onClick = { onMoveQueueItem(idx, (idx - 1).coerceAtLeast(0)) },
                                    enabled = idx > 0
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = "Move up",
                                        tint = if (idx > 0) palette.inkSecondary else palette.divider,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onMoveQueueItem(idx, (idx + 1).coerceAtMost(queueList.lastIndex)) },
                                    enabled = idx < queueList.lastIndex
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDownward,
                                        contentDescription = "Move down",
                                        tint = if (idx < queueList.lastIndex) palette.inkSecondary else palette.divider,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onRemoveFromQueue(item) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove from queue",
                                        tint = palette.inkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        PlaylistNameDialog(
            title = "Save Queue as Playlist",
            initialName = "",
            onDismiss = { showSaveDialog = false },
            onConfirm = { name ->
                onSaveQueueAsPlaylist(name)
                showSaveDialog = false
            }
        )
    }
}

@Composable
private fun PlaylistRow(
    summary: PlaylistSummary,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MediaArtwork(
            artworkPath = summary.coverArtworkPath,
            contentDescription = summary.playlist.name,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = summary.playlist.name,
                style = MaterialTheme.typography.titleMedium,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (summary.trackCount == 1) "1 track" else "${summary.trackCount} tracks",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted
            )
        }
        IconButton(onClick = onRename) {
            Icon(Icons.Rounded.Edit, contentDescription = "Rename playlist", tint = palette.inkMuted, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", tint = palette.inkMuted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun AudioTrackRichRow(
    track: MediaItemEntity,
    isActive: Boolean,
    inPlaylist: Boolean,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRemoveFromPlaylist: () -> Unit,
    onEditMetadata: () -> Unit = {},
    onRemove: () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    var menuExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onPlay)
                .padding(vertical = 6.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaArtwork(
                artworkPath = track.artworkPath,
                contentDescription = track.title,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isActive) palette.deepAccent else palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.artist} · ${formatDuration(track.durationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (track.isFavorite) palette.deepAccent else palette.inkMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Track options",
                        tint = palette.inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = palette.card
                ) {
                    DropdownMenuItem(
                        text = { Text("Play Next", color = palette.ink) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null, tint = palette.deepAccent) },
                        onClick = {
                            menuExpanded = false
                            onPlayNext()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add to Playlist", color = palette.ink) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = palette.deepAccent) },
                        onClick = {
                            menuExpanded = false
                            onAddToPlaylist()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.edit_details), color = palette.ink) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = palette.deepAccent) },
                        onClick = {
                            menuExpanded = false
                            onEditMetadata()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.edit_details), color = palette.ink) },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = palette.deepAccent) },
                        onClick = {
                            menuExpanded = false
                            onEditMetadata()
                        }
                    )
                    if (inPlaylist) {
                        DropdownMenuItem(
                            text = { Text("Remove from Playlist", color = palette.ink) },
                            leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.inkMuted) },
                            onClick = {
                                menuExpanded = false
                                onRemoveFromPlaylist()
                            }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.remove_from_library), color = palette.ink) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.inkMuted) },
                            onClick = {
                                menuExpanded = false
                                onRemove()
                            }
                        )
                    }
                }
            }
        }
        HorizontalDivider(
            color = palette.divider.copy(alpha = 0.45f),
            thickness = 0.6.dp,
            modifier = Modifier.padding(start = 64.dp)
        )
    }
}

@Composable
private fun PlaylistNameDialog(
    title: String,
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val palette = LocalHydrogenPalette.current
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.card,
        title = { Text(title, color = palette.ink) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text("Playlist name", color = palette.inkMuted) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primary,
                    unfocusedBorderColor = palette.divider,
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink
                )
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim()) },
                enabled = name.isNotBlank()
            ) {
                Text("Save", color = palette.deepAccent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.inkMuted)
            }
        }
    )
}

@Composable
private fun SmartPlaylistRow(
    kind: SmartPlaylistKind,
    trackCount: Int,
    coverArtworkPath: String?,
    onOpen: () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .testTag("smart_playlist_${kind.name.lowercase()}")
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MediaArtwork(
            artworkPath = coverArtworkPath,
            contentDescription = kind.label,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = kind.label,
                style = MaterialTheme.typography.titleMedium,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${kind.subtitle} · ${if (trackCount == 1) "1 track" else "$trackCount tracks"}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SmartPlaylistRow(
    kind: SmartPlaylistKind,
    trackCount: Int,
    coverArtworkPath: String?,
    onOpen: () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpen)
            .testTag("smart_playlist_${kind.name.lowercase()}")
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MediaArtwork(
            artworkPath = coverArtworkPath,
            contentDescription = kind.label,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = kind.label,
                style = MaterialTheme.typography.titleMedium,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${kind.subtitle} · ${if (trackCount == 1) "1 track" else "$trackCount tracks"}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptySheetMessage(text: String) {
    val palette = LocalHydrogenPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.inkMuted
        )
    }
}
