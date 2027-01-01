package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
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
import androidx.compose.material3.Surface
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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.EqPreset
import com.example.data.LibrarySortMode
import com.example.data.MediaItemEntity
import com.example.data.MusicBrowseMode
import com.example.data.PlaylistSummary
import com.example.data.SleepTimerOption
import com.example.data.SmartPlaylistKind
import com.example.ui.HydrogenUiState
import com.example.ui.components.GlassCapsule
import com.example.ui.components.GlassIconCapsule
import com.example.ui.components.MediaArtwork
import com.example.ui.components.NowPlayingBars
import com.example.ui.components.SubtleTagChip
import com.example.ui.components.pressSpring
import com.example.ui.formatCountdown
import com.example.ui.formatDuration
import com.example.ui.theme.AlabasterCard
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
    onOpenStudioTools: (MediaItemEntity) -> Unit = {},
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddTrackToPlaylist: (Long, MediaItemEntity) -> Unit,
    onRemoveTrackFromPlaylist: (Long, Long) -> Unit,
    onPlayMedia: (MediaItemEntity, List<MediaItemEntity>) -> Unit,
    onPlayNext: (MediaItemEntity) -> Unit,
    onToggleFavorite: (MediaItemEntity) -> Unit,
    onRemoveItem: (MediaItemEntity) -> Unit,
    onImportAudio: () -> Unit = {},
    onSortChange: (LibrarySortMode) -> Unit = {},
    onAddTracksToPlaylist: (Long, List<MediaItemEntity>) -> Unit = { _, _ -> },
    onRemoveItems: (List<MediaItemEntity>) -> Unit = {},
    onExportPlaylistM3u: () -> Unit = {},
    onImportPlaylistM3u: () -> Unit = {},
    onAddTrackToLoop: (MediaItemEntity) -> Unit = {}
) {
    val palette = LocalHydrogenPalette.current
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<PlaylistSummary?>(null) }
    var addToPlaylistTargets by remember { mutableStateOf<List<MediaItemEntity>?>(null) }
    var isMultiSelect by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showBulkRemoveConfirm by remember { mutableStateOf(false) }
    val visibleTracks = state.filteredAudioItems
    val showTrackList = !(state.musicBrowseMode == MusicBrowseMode.PLAYLISTS &&
        state.activePlaylistId == null &&
        state.activeSmartPlaylist == null) &&
        !((state.musicBrowseMode == MusicBrowseMode.ARTISTS ||
            state.musicBrowseMode == MusicBrowseMode.ALBUMS ||
            state.musicBrowseMode == MusicBrowseMode.FOLDERS) && state.selectedMusicGroup == null)
    val inCustomPlaylist = state.musicBrowseMode == MusicBrowseMode.PLAYLISTS && state.activePlaylistId != null

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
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
                        isMultiSelect -> if (selectedIds.isEmpty()) "Select tracks" else "${selectedIds.size} selected"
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
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (isMultiSelect) {
                        GlassIconCapsule(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Exit selection",
                            onClick = {
                                isMultiSelect = false
                                selectedIds = emptySet()
                            },
                            testTag = "music_multiselect_close"
                        )
                    } else {
                        var showLibMenu by remember { mutableStateOf(false) }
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
                        Box {
                            GlassIconCapsule(
                                icon = Icons.Rounded.MoreVert,
                                contentDescription = "Library options",
                                onClick = { showLibMenu = true },
                                testTag = "music_library_more_button"
                            )
                            DropdownMenu(
                                expanded = showLibMenu,
                                onDismissRequest = { showLibMenu = false },
                                containerColor = palette.card
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.import_audio), color = palette.ink) },
                                    leadingIcon = { Icon(Icons.Rounded.LibraryAdd, contentDescription = null, tint = palette.deepAccent) },
                                    onClick = {
                                        showLibMenu = false
                                        onImportAudio()
                                    },
                                    modifier = Modifier.testTag("music_import_audio_button")
                                )
                                if (state.musicBrowseMode == MusicBrowseMode.PLAYLISTS &&
                                    state.activePlaylistId == null &&
                                    state.activeSmartPlaylist == null
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Import .m3u playlist", color = palette.ink) },
                                        leadingIcon = { Icon(Icons.Rounded.FileDownload, contentDescription = null, tint = palette.deepAccent) },
                                        onClick = {
                                            showLibMenu = false
                                            onImportPlaylistM3u()
                                        },
                                        modifier = Modifier.testTag("music_import_m3u_button")
                                    )
                                }
                                if (inCustomPlaylist) {
                                    DropdownMenuItem(
                                        text = { Text("Export .m3u playlist", color = palette.ink) },
                                        leadingIcon = { Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = palette.deepAccent) },
                                        onClick = {
                                            showLibMenu = false
                                            onExportPlaylistM3u()
                                        },
                                        modifier = Modifier.testTag("music_export_m3u_button")
                                    )
                                }
                                if (showTrackList && visibleTracks.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.select_tracks), color = palette.ink) },
                                        leadingIcon = { Icon(Icons.Rounded.Checklist, contentDescription = null, tint = palette.deepAccent) },
                                        onClick = {
                                            showLibMenu = false
                                            isMultiSelect = true
                                            selectedIds = emptySet()
                                        },
                                        modifier = Modifier.testTag("music_multiselect_toggle")
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.rescan_library), color = palette.ink) },
                                    leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.deepAccent) },
                                    onClick = {
                                        showLibMenu = false
                                        if (state.hasAudioPermission) onRescan() else onRequestPermissions()
                                    },
                                    modifier = Modifier.testTag("music_sheet_rescan_button")
                                )
                            }
                        }
                    }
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                            onClick = {
                                isMultiSelect = false
                                selectedIds = emptySet()
                                onBrowseModeChange(mode)
                            },
                            testTag = "music_browse_${mode.name.lowercase()}"
                        )
                    }
                }
                if (!inCustomPlaylist && !(state.musicBrowseMode == MusicBrowseMode.PLAYLISTS &&
                        state.activePlaylistId == null &&
                        state.activeSmartPlaylist == null)
                ) {
                    var showMusicSortMenu by remember { mutableStateOf(false) }
                    Box {
                        GlassIconCapsule(
                            icon = Icons.Rounded.Sort,
                            contentDescription = "Sort tracks",
                            onClick = { showMusicSortMenu = true },
                            testTag = "music_sort_button",
                            iconSize = 20.dp
                        )
                        DropdownMenu(
                            expanded = showMusicSortMenu,
                            onDismissRequest = { showMusicSortMenu = false },
                            containerColor = palette.card
                        ) {
                            LibrarySortMode.entries.forEach { mode ->
                                val selected = state.settings.musicSort == mode
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = mode.label,
                                            color = if (selected) palette.deepAccent else palette.ink
                                        )
                                    },
                                    onClick = {
                                        showMusicSortMenu = false
                                        onSortChange(mode)
                                    },
                                    modifier = Modifier.testTag("music_sort_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            when {
                state.musicBrowseMode == MusicBrowseMode.PLAYLISTS &&
                    state.activePlaylistId == null &&
                    state.activeSmartPlaylist == null -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 28.dp),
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
                            contentPadding = PaddingValues(bottom = 28.dp)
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
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (count == 1) "1 track" else "$count tracks",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.inkSecondary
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
                        text = if (state.audioItems.isEmpty()) "No local audio found yet."
                        else "No tracks match this view.",
                        actionLabel = if (state.audioItems.isEmpty()) stringResource(R.string.import_audio) else null,
                        onAction = if (state.audioItems.isEmpty()) onImportAudio else null
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(visibleTracks, key = { it.id }) { track ->
                            val isSelected = track.id in selectedIds
                            AudioTrackRichRow(
                                track = track,
                                isActive = state.activeMedia?.id == track.id,
                                isPlaying = state.activeMedia?.id == track.id && state.isPlaying,
                                inPlaylist = inCustomPlaylist,
                                isMultiSelect = isMultiSelect,
                                isSelected = isSelected,
                                onToggleSelect = {
                                    selectedIds = if (isSelected) selectedIds - track.id else selectedIds + track.id
                                },
                                onLongPress = {
                                    if (!isMultiSelect) {
                                        isMultiSelect = true
                                        selectedIds = setOf(track.id)
                                    }
                                },
                                onPlay = { onPlayMedia(track, visibleTracks) },
                                onPlayNext = { onPlayNext(track) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                onAddToPlaylist = { addToPlaylistTargets = listOf(track) },
                                onRemoveFromPlaylist = {
                                    state.activePlaylistId?.let { pid -> onRemoveTrackFromPlaylist(pid, track.id) }
                                },
                                onEditMetadata = { onEditMetadata(track) },
                                onOpenStudioTools = { onOpenStudioTools(track) },
                                onAddToLoop = { onAddTrackToLoop(track) },
                                onRemove = { onRemoveItem(track) }
                            )
                        }
                    }

                    if (isMultiSelect) {
                        val allSelected = visibleTracks.isNotEmpty() && selectedIds.containsAll(visibleTracks.map { it.id })
                        Surface(
                            color = palette.card,
                            shape = RoundedCornerShape(22.dp),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp)
                                .testTag("music_multiselect_bar")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = {
                                        selectedIds = if (allSelected) emptySet()
                                        else visibleTracks.map { it.id }.toSet()
                                    },
                                    modifier = Modifier.testTag("music_multiselect_select_all")
                                ) {
                                    Text(
                                        text = if (allSelected) "Clear" else "Select all",
                                        color = palette.ink,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(
                                        enabled = selectedIds.isNotEmpty(),
                                        onClick = {
                                            addToPlaylistTargets = visibleTracks.filter { it.id in selectedIds }
                                        },
                                        modifier = Modifier.testTag("music_multiselect_add_playlist")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                                            contentDescription = "Add selected to playlist",
                                            tint = if (selectedIds.isNotEmpty()) palette.deepAccent else palette.inkMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Playlist",
                                            color = if (selectedIds.isNotEmpty()) palette.deepAccent else palette.inkMuted
                                        )
                                    }
                                    TextButton(
                                        enabled = selectedIds.isNotEmpty(),
                                        onClick = { showBulkRemoveConfirm = true },
                                        modifier = Modifier.testTag("music_multiselect_remove")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Remove selected",
                                            tint = if (selectedIds.isNotEmpty()) palette.ink else palette.inkMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Remove",
                                            color = if (selectedIds.isNotEmpty()) palette.ink else palette.inkMuted
                                        )
                                    }
                                }
                            }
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

    if (showBulkRemoveConfirm) {
        val selectedTracks = visibleTracks.filter { it.id in selectedIds }
        AlertDialog(
            onDismissRequest = { showBulkRemoveConfirm = false },
            containerColor = palette.card,
            title = {
                Text(
                    text = if (inCustomPlaylist) "Remove from playlist?" else "Hide from library?",
                    color = palette.ink
                )
            },
            text = {
                Text(
                    text = if (selectedTracks.size == 1) "Remove 1 selected track?"
                    else "Remove ${selectedTracks.size} selected tracks?",
                    color = palette.inkMuted
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (inCustomPlaylist) {
                            val pid = state.activePlaylistId
                            if (pid != null) {
                                selectedTracks.forEach { onRemoveTrackFromPlaylist(pid, it.id) }
                            }
                        } else {
                            onRemoveItems(selectedTracks)
                        }
                        showBulkRemoveConfirm = false
                        isMultiSelect = false
                        selectedIds = emptySet()
                    },
                    modifier = Modifier.testTag("music_bulk_remove_confirm")
                ) {
                    Text(stringResource(R.string.remove), color = palette.deepAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkRemoveConfirm = false }) {
                    Text("Cancel", color = palette.inkMuted)
                }
            }
        )
    }

    addToPlaylistTargets?.let { targets ->
        AlertDialog(
            onDismissRequest = { addToPlaylistTargets = null },
            containerColor = palette.card,
            title = {
                Text(
                    text = if (targets.size > 1) "Add ${targets.size} tracks to Playlist" else "Add to Playlist",
                    color = palette.ink
                )
            },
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
                                        if (targets.size == 1) {
                                            onAddTrackToPlaylist(pl.playlist.id, targets.first())
                                        } else {
                                            onAddTracksToPlaylist(pl.playlist.id, targets)
                                        }
                                        addToPlaylistTargets = null
                                        if (isMultiSelect) {
                                            isMultiSelect = false
                                            selectedIds = emptySet()
                                        }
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
                        addToPlaylistTargets = null
                        showCreatePlaylistDialog = true
                    }
                ) { Text("New Playlist", color = palette.deepAccent) }
            },
            dismissButton = {
                TextButton(onClick = { addToPlaylistTargets = null }) {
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
    onEditMetadata: (MediaItemEntity) -> Unit = {},
    onOpenStudioTools: (MediaItemEntity) -> Unit = {},
    onOpenStudioEq: () -> Unit = {}
) {
    val palette = LocalHydrogenPalette.current
    val density = LocalDensity.current
    val queueList = state.queue.filter { !it.isVideo }.ifEmpty { state.audioItems }
    var showSaveDialog by remember { mutableStateOf(false) }
    var draggedIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val rowSwapThresholdPx = with(density) { 54.dp.toPx() }

    var activePanel by remember { mutableIntStateOf(0) } // 0 = Up Next, 1 = Tools
    var showQueueMenu by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.84f)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Spacious 2-tab switcher so Queue and Playback Tools never crowd each other
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(palette.surface.copy(alpha = if (palette.isDark) 0.72f else 0.85f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Up Next (${queueList.size})", "Tools & EQ").forEachIndexed { tabIdx, label ->
                    val selected = activePanel == tabIdx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) palette.primary else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { activePanel = tabIdx }
                            .testTag(if (tabIdx == 0) "queue_tab_up_next" else "queue_tab_tools"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                                if (palette.isDark) palette.background else AlabasterCard
                            } else {
                                palette.inkSecondary
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (activePanel == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (queueList.size == 1) "1 track queued" else "${queueList.size} tracks queued",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkSecondary
                    )
                    if (queueList.isNotEmpty()) {
                        Box {
                            IconButton(
                                onClick = { showQueueMenu = true },
                                modifier = Modifier.testTag("queue_more_actions_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Queue options",
                                    tint = palette.inkSecondary
                                )
                            }
                            DropdownMenu(
                                expanded = showQueueMenu,
                                onDismissRequest = { showQueueMenu = false },
                                containerColor = palette.card
                            ) {
                                state.activeMedia?.takeIf { !it.isVideo }?.let { active ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.studio_tools), color = palette.ink) },
                                        leadingIcon = { Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = palette.deepAccent) },
                                        onClick = {
                                            showQueueMenu = false
                                            onOpenStudioTools(active)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.edit_details), color = palette.ink) },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = palette.deepAccent) },
                                        onClick = {
                                            showQueueMenu = false
                                            onEditMetadata(active)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("Save as playlist", color = palette.ink) },
                                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, tint = palette.deepAccent) },
                                    onClick = {
                                        showQueueMenu = false
                                        showSaveDialog = true
                                    }
                                )
                                if (state.queue.isNotEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("Clear queue", color = palette.inkMuted) },
                                        leadingIcon = { Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.inkMuted) },
                                        onClick = {
                                            showQueueMenu = false
                                            onClearQueue()
                                        }
                                    )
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
                        contentPadding = PaddingValues(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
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
                                            tint = if (isDragging) palette.deepAccent else palette.inkSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Box(modifier = Modifier.size(46.dp)) {
                                    MediaArtwork(
                                        artworkPath = item.artworkPath,
                                        contentDescription = item.title,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isActive) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.42f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            NowPlayingBars(
                                                isPlaying = state.isPlaying,
                                                color = palette.highlight,
                                                barWidth = 2.5.dp,
                                                maxBarHeight = 12.dp
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isActive) palette.deepAccent else palette.ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.artist} · ${formatDuration(item.durationMs)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (state.queue.size > 1) {
                                    IconButton(onClick = { onRemoveFromQueue(item) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove from queue",
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Spacious Playback Tools & Equalizer tab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    GlassCapsule(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), elevation = 4.dp) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MusicSpeedOptions.forEach { spd ->
                                    val active = abs(state.settings.musicPlaybackSpeed - spd) < 0.01f
                                    SubtleTagChip(
                                        label = "${spd}x".replace(".0x", "x"),
                                        selected = active,
                                        onClick = { onSetMusicSpeed(spd) }
                                    )
                                }
                            }
                        }
                    }

                    GlassCapsule(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), elevation = 4.dp) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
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
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SleepTimerOption.entries.forEach { opt ->
                                    SubtleTagChip(
                                        label = opt.label,
                                        selected = state.sleepTimerOption == opt,
                                        onClick = { onSetSleepTimer(opt) },
                                        testTag = "sleep_chip_${opt.name.lowercase()}"
                                    )
                                }
                            }
                            Text("Fade-out", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(0 to "Off", 10 to "10s", 20 to "20s", 30 to "30s").forEach { (sec, label) ->
                                    SubtleTagChip(
                                        label = label,
                                        selected = state.settings.sleepFadeOutSec == sec,
                                        onClick = { onSetSleepFadeOutSec(sec) },
                                        testTag = "sleep_fade_$sec"
                                    )
                                }
                            }
                        }
                    }

                    GlassCapsule(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), elevation = 4.dp) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("EQUALIZER", style = MaterialTheme.typography.labelSmall, color = palette.deepAccent)
                                TextButton(
                                    onClick = onOpenStudioEq,
                                    modifier = Modifier.testTag("queue_studio_eq_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = palette.deepAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.studio_eq),
                                        color = palette.deepAccent,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EqPreset.entries.forEach { preset ->
                                    SubtleTagChip(
                                        label = preset.label,
                                        selected = state.settings.customEqBands.isBlank() && state.settings.equalizerPreset == preset,
                                        onClick = { onSetEqPreset(preset) }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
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
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (summary.trackCount == 1) "1 track" else "${summary.trackCount} tracks",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSecondary
            )
        }
        IconButton(onClick = onRename) {
            Icon(Icons.Rounded.Edit, contentDescription = "Rename playlist", tint = palette.inkSecondary, modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete playlist", tint = palette.inkSecondary, modifier = Modifier.size(20.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AudioTrackRichRow(
    track: MediaItemEntity,
    isActive: Boolean,
    isPlaying: Boolean = false,
    inPlaylist: Boolean,
    isMultiSelect: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelect: () -> Unit = {},
    onLongPress: () -> Unit = {},
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRemoveFromPlaylist: () -> Unit,
    onEditMetadata: () -> Unit = {},
    onOpenStudioTools: () -> Unit = {},
    onAddToLoop: () -> Unit = {},
    onRemove: () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var menuExpanded by remember { mutableStateOf(false) }
    val rowInteraction = remember { MutableInteractionSource() }
    val favInteraction = remember { MutableInteractionSource() }
    val swipeOffsetX = remember { Animatable(0f) }
    val thresholdPx = with(LocalDensity.current) { 68.dp.toPx() }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
        ) {
            if (!isMultiSelect && abs(swipeOffsetX.value) > 6f) {
                val isRight = swipeOffsetX.value > 0f
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            if (isRight) palette.primary.copy(alpha = 0.16f)
                            else palette.deepAccent.copy(alpha = 0.16f)
                        )
                        .padding(horizontal = 20.dp),
                    contentAlignment = if (isRight) Alignment.CenterStart else Alignment.CenterEnd
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isRight) Icons.AutoMirrored.Rounded.PlaylistPlay
                            else if (track.isFavorite) Icons.Outlined.FavoriteBorder
                            else Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = palette.deepAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isRight) "Play Next" else if (track.isFavorite) "Unfavorite" else "Favorite",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.deepAccent
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationX = if (isMultiSelect) 0f else swipeOffsetX.value
                    }
                    .then(
                        if (!isMultiSelect) {
                            Modifier.pointerInput(track.id) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        val delta = swipeOffsetX.value
                                        if (delta >= thresholdPx) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPlayNext()
                                        } else if (delta <= -thresholdPx) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleFavorite()
                                        }
                                        scope.launch {
                                            swipeOffsetX.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 400f)
                                            )
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch {
                                            swipeOffsetX.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 400f))
                                        }
                                    },
                                    onHorizontalDrag = { _, dragAmount ->
                                        scope.launch {
                                            val maxDrag = thresholdPx * 1.45f
                                            swipeOffsetX.snapTo((swipeOffsetX.value + dragAmount).coerceIn(-maxDrag, maxDrag))
                                        }
                                    }
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
                    .pressSpring(rowInteraction, pressedScale = 0.98f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        if (isMultiSelect && isSelected) palette.highlight.copy(alpha = if (palette.isDark) 0.18f else 0.24f)
                        else palette.background
                    )
                    .combinedClickable(
                        interactionSource = rowInteraction,
                        indication = ripple(color = palette.primary.copy(alpha = 0.30f)),
                        onClick = { if (isMultiSelect) onToggleSelect() else onPlay() },
                        onLongClick = onLongPress
                    )
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isMultiSelect) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (isSelected) "Selected" else "Not selected",
                        tint = if (isSelected) palette.deepAccent else palette.inkMuted,
                        modifier = Modifier
                            .padding(start = 4.dp, end = 8.dp)
                            .size(22.dp)
                    )
                }
                Box(modifier = Modifier.size(48.dp)) {
                    MediaArtwork(
                        artworkPath = track.artworkPath,
                        contentDescription = track.title,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxSize()
                    )
                    if (isActive) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.42f)),
                            contentAlignment = Alignment.Center
                        ) {
                            NowPlayingBars(
                                isPlaying = isPlaying,
                                color = palette.highlight
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isActive) palette.deepAccent else palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artist} · ${formatDuration(track.durationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isMultiSelect) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleFavorite()
                        },
                        interactionSource = favInteraction,
                        modifier = Modifier.pressSpring(favInteraction, pressedScale = 0.84f)
                    ) {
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
                            text = { Text("Add to Loop", color = palette.ink) },
                            leadingIcon = { Icon(Icons.Rounded.Repeat, contentDescription = null, tint = palette.deepAccent) },
                            onClick = {
                                menuExpanded = false
                                onAddToLoop()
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
                            text = { Text(stringResource(R.string.studio_tools), color = palette.ink) },
                            leadingIcon = { Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = palette.deepAccent) },
                            onClick = {
                                menuExpanded = false
                                onOpenStudioTools()
                            }
                        )
                        val ctx = androidx.compose.ui.platform.LocalContext.current
                        DropdownMenuItem(
                            text = { Text("Share", color = palette.ink) },
                            leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, tint = palette.deepAccent) },
                            onClick = {
                                menuExpanded = false
                                com.example.util.ShareHelper.shareMediaItem(ctx, track)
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
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${kind.subtitle} · ${if (trackCount == 1) "1 track" else "$trackCount tracks"}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptySheetMessage(
    text: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val palette = LocalHydrogenPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 44.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.inkMuted
        )
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.testTag("music_sheet_empty_import_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.LibraryAdd,
                    contentDescription = null,
                    tint = palette.deepAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = actionLabel, color = palette.deepAccent, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
