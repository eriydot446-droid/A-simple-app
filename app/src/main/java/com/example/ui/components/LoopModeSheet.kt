package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LoopMode
import com.example.data.MediaItemEntity
import com.example.ui.HydrogenUiState
import com.example.ui.theme.AlabasterCard
import com.example.ui.theme.LocalHydrogenPalette

private val RepeatCountOptions = listOf(0, 2, 3, 5)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoopModeSheet(
    state: HydrogenUiState,
    onDismiss: () -> Unit,
    onSelectMode: (LoopMode, List<Long>?, Boolean) -> Unit,
    onSetRepeatLimit: (Int) -> Unit,
    onSaveAsPlaylist: (String, List<Long>) -> Unit
) {
    val palette = LocalHydrogenPalette.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val currentMode = state.settings.activeLoopMode
    val audioTracks = state.audioItems
    val currentTrack = state.activeMedia?.takeIf { !it.isVideo }

    // Inline picker state when configuring Selected (Order) or Selected (Random)
    var pickerMode by remember { mutableStateOf<LoopMode?>(null) }
    var draftIds by remember {
        mutableStateOf(
            state.resolvedLoopTracks.map { it.id }.ifEmpty {
                listOfNotNull(currentTrack?.id)
            }
        )
    }
    var showSaveDialog by remember { mutableStateOf(false) }
    var playlistNameDraft by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.card.copy(alpha = 0.96f),
        contentColor = palette.ink,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        AnimatedContent(
            targetState = pickerMode,
            transitionSpec = {
                if (targetState != null) {
                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 3 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 3 } + fadeOut())
                }
            },
            label = "loop_sheet_step"
        ) { activePickerMode ->
            if (activePickerMode == null) {
                LoopModeChooserContent(
                    currentMode = currentMode,
                    repeatLimit = state.settings.loopRepeatLimit,
                    selectedCount = state.resolvedLoopTracks.size,
                    allAudioCount = audioTracks.size,
                    onSelectOff = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectMode(LoopMode.OFF, null, false)
                        onDismiss()
                    },
                    onSelectOne = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectMode(LoopMode.ONE, null, false)
                    },
                    onSetRepeatLimit = { limit ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetRepeatLimit(limit)
                        if (currentMode != LoopMode.ONE) {
                            onSelectMode(LoopMode.ONE, null, false)
                        }
                    },
                    onSelectAllRandom = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectMode(LoopMode.ALL_RANDOM, null, true)
                        onDismiss()
                    },
                    onOpenPicker = { targetMode ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val existing = state.resolvedLoopTracks.map { it.id }
                        draftIds = existing.ifEmpty { listOfNotNull(currentTrack?.id) }
                        pickerMode = targetMode
                    },
                    onClose = onDismiss
                )
            } else {
                LoopTrackPickerContent(
                    mode = activePickerMode,
                    audioTracks = audioTracks,
                    currentTrack = currentTrack,
                    queueTracks = state.queue.filter { !it.isVideo },
                    selectedIds = draftIds,
                    onSelectedIdsChange = { draftIds = it },
                    onBack = { pickerMode = null },
                    onSavePlaylist = {
                        playlistNameDraft = if (activePickerMode.isRandom) {
                            "Random Loop (${draftIds.size})"
                        } else {
                            "Ordered Loop (${draftIds.size})"
                        }
                        showSaveDialog = true
                    },
                    onStartLoop = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectMode(activePickerMode, draftIds, true)
                        onDismiss()
                    }
                )
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = palette.card,
            title = { Text("Save Loop as Playlist", color = palette.ink) },
            text = {
                OutlinedTextField(
                    value = playlistNameDraft,
                    onValueChange = { playlistNameDraft = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = palette.divider,
                        focusedTextColor = palette.ink,
                        unfocusedTextColor = palette.ink
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAsPlaylist(playlistNameDraft, draftIds)
                        showSaveDialog = false
                    },
                    enabled = playlistNameDraft.isNotBlank() && draftIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = AlabasterCard)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel", color = palette.inkSecondary)
                }
            }
        )
    }
}

@Composable
private fun LoopModeChooserContent(
    currentMode: LoopMode,
    repeatLimit: Int,
    selectedCount: Int,
    allAudioCount: Int,
    onSelectOff: () -> Unit,
    onSelectOne: () -> Unit,
    onSetRepeatLimit: (Int) -> Unit,
    onSelectAllRandom: () -> Unit,
    onOpenPicker: (LoopMode) -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalHydrogenPalette.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Loop Mode",
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink
                )
                Text(
                    text = "Tap Loop to toggle on/off · long-press to switch",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("loop_sheet_close")) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = palette.inkSecondary)
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // 1. This Song (+ repeat count pills)
        LoopModeCard(
            icon = Icons.Rounded.RepeatOne,
            title = "This Song",
            subtitle = if (repeatLimit == 0) "Repeat the current track endlessly" else "Repeat the current track ${repeatLimit}×",
            selected = currentMode == LoopMode.ONE,
            testTag = "loop_mode_one",
            onClick = onSelectOne
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RepeatCountOptions.forEach { limit ->
                    val active = repeatLimit == limit
                    val label = if (limit == 0) "∞" else "${limit}×"
                    Surface(
                        onClick = { onSetRepeatLimit(limit) },
                        shape = RoundedCornerShape(50),
                        color = if (active) palette.primary else palette.surface,
                        border = BorderStroke(1.dp, if (active) palette.primary else palette.divider),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .testTag("loop_count_$limit")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (active) AlabasterCard else palette.ink
                            )
                        }
                    }
                }
            }
        }

        // 2. Selected (Order)
        LoopModeCard(
            icon = Icons.Rounded.Repeat,
            title = "Selected Songs (Order)",
            subtitle = if (selectedCount >= 2) "$selectedCount songs queued in exact order" else "Pick 2 or more songs to loop in order",
            selected = currentMode == LoopMode.SELECTED_ORDER,
            badgeText = if (selectedCount >= 2) "Edit ($selectedCount)" else "Pick 2+",
            badgeIcon = Icons.Rounded.Edit,
            testTag = "loop_mode_selected_order",
            onClick = { onOpenPicker(LoopMode.SELECTED_ORDER) }
        )

        // 3. All Songs (Random)
        LoopModeCard(
            icon = Icons.Rounded.AllInclusive,
            title = "All Songs (Random)",
            subtitle = "Shuffle all $allAudioCount device songs with no repeats",
            selected = currentMode == LoopMode.ALL_RANDOM,
            testTag = "loop_mode_all_random",
            onClick = onSelectAllRandom
        )

        // 4. Selected (Random)
        LoopModeCard(
            icon = Icons.Rounded.Shuffle,
            title = "Selected Songs (Random)",
            subtitle = if (selectedCount >= 2) "$selectedCount songs in a no-repeat shuffle" else "Pick 2 or more songs to shuffle endlessly",
            selected = currentMode == LoopMode.SELECTED_RANDOM,
            badgeText = if (selectedCount >= 2) "Edit ($selectedCount)" else "Pick 2+",
            badgeIcon = Icons.Rounded.Edit,
            testTag = "loop_mode_selected_random",
            onClick = { onOpenPicker(LoopMode.SELECTED_RANDOM) }
        )

        // 0. Off
        LoopModeCard(
            icon = Icons.Rounded.Block,
            title = "Off",
            subtitle = "Play through normally once",
            selected = currentMode == LoopMode.OFF,
            testTag = "loop_mode_off",
            onClick = onSelectOff
        )
    }
}

@Composable
private fun LoopModeCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    badgeText: String? = null,
    badgeIcon: ImageVector? = null,
    extraContent: @Composable (() -> Unit)? = null
) {
    val palette = LocalHydrogenPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) palette.primary.copy(alpha = if (palette.isDark) 0.18f else 0.12f) else palette.surface.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) palette.primary else palette.divider.copy(alpha = 0.65f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (selected) palette.primary else palette.card),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) AlabasterCard else palette.deepAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (badgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) palette.primary else palette.card,
                        border = BorderStroke(1.dp, if (selected) palette.primary else palette.divider)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (badgeIcon != null) {
                                Icon(
                                    imageVector = badgeIcon,
                                    contentDescription = null,
                                    tint = if (selected) AlabasterCard else palette.deepAccent,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) AlabasterCard else palette.ink
                            )
                        }
                    }
                } else if (selected) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(palette.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Active",
                            tint = AlabasterCard,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            if (extraContent != null) {
                extraContent()
            }
        }
    }
}

@Composable
private fun LoopTrackPickerContent(
    mode: LoopMode,
    audioTracks: List<MediaItemEntity>,
    currentTrack: MediaItemEntity?,
    queueTracks: List<MediaItemEntity>,
    selectedIds: List<Long>,
    onSelectedIdsChange: (List<Long>) -> Unit,
    onBack: () -> Unit,
    onSavePlaylist: () -> Unit,
    onStartLoop: () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    var query by remember { mutableStateOf("") }
    val selectedSet = remember(selectedIds) { selectedIds.toSet() }
    val byId = remember(audioTracks) { audioTracks.associateBy { it.id } }

    val filtered = remember(audioTracks, query) {
        if (query.isBlank()) audioTracks
        else {
            val q = query.trim().lowercase()
            audioTracks.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 620.dp)
            .padding(bottom = 20.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("loop_picker_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.ink)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (mode.isRandom) "Selected Loop · Random" else "Selected Loop · Order",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.ink
                )
                Text(
                    text = if (selectedIds.size < 2) "Pick at least 2 songs" else "${selectedIds.size} songs selected",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selectedIds.size < 2) palette.deepAccent else palette.inkMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Search box
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Filter songs…", color = palette.inkMuted) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.inkMuted) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = palette.inkMuted)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.primary,
                unfocusedBorderColor = palette.divider,
                focusedContainerColor = palette.surface.copy(alpha = 0.72f),
                unfocusedContainerColor = palette.surface.copy(alpha = 0.56f),
                focusedTextColor = palette.ink,
                unfocusedTextColor = palette.ink
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("loop_picker_search")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Quick-pick shortcuts
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickPickChip("Current queue", testTag = "loop_quick_queue") {
                onSelectedIdsChange(queueTracks.map { it.id }.distinct())
            }
            QuickPickChip("Favorites", testTag = "loop_quick_favorites") {
                onSelectedIdsChange(audioTracks.filter { it.isFavorite }.map { it.id }.distinct())
            }
            if (currentTrack != null && currentTrack.album.isNotBlank()) {
                QuickPickChip("This album", testTag = "loop_quick_album") {
                    onSelectedIdsChange(audioTracks.filter { it.album == currentTrack.album }.map { it.id }.distinct())
                }
            }
            if (selectedIds.isNotEmpty()) {
                QuickPickChip("Clear", testTag = "loop_quick_clear") {
                    onSelectedIdsChange(emptyList())
                }
            }
        }

        // Ordered selection reorder strip (when order mode has picks)
        if (!mode.isRandom && selectedIds.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 128.dp)
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.surface.copy(alpha = 0.55f))
                    .border(1.dp, palette.divider.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                itemsIndexed(selectedIds, key = { _, id -> "order_$id" }) { index, id ->
                    val item = byId[id] ?: return@itemsIndexed
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${index + 1}.",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.deepAccent,
                            modifier = Modifier.width(22.dp)
                        )
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (index > 0) {
                                    val copy = selectedIds.toMutableList()
                                    val tmp = copy[index - 1]
                                    copy[index - 1] = copy[index]
                                    copy[index] = tmp
                                    onSelectedIdsChange(copy)
                                }
                            },
                            enabled = index > 0
                        ) {
                            Icon(
                                Icons.Rounded.ArrowUpward,
                                contentDescription = "Move up",
                                tint = if (index > 0) palette.inkSecondary else palette.inkMuted.copy(alpha = 0.35f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (index < selectedIds.lastIndex) {
                                    val copy = selectedIds.toMutableList()
                                    val tmp = copy[index + 1]
                                    copy[index + 1] = copy[index]
                                    copy[index] = tmp
                                    onSelectedIdsChange(copy)
                                }
                            },
                            enabled = index < selectedIds.lastIndex
                        ) {
                            Icon(
                                Icons.Rounded.ArrowDownward,
                                contentDescription = "Move down",
                                tint = if (index < selectedIds.lastIndex) palette.inkSecondary else palette.inkMuted.copy(alpha = 0.35f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = { onSelectedIdsChange(selectedIds.filterNot { it == id }) }
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Remove from loop",
                                tint = palette.inkMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))

        // Device song list
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(filtered, key = { it.id }) { track ->
                val isSelected = track.id in selectedSet
                val orderNumber = if (!mode.isRandom && isSelected) selectedIds.indexOf(track.id) + 1 else 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) palette.primary.copy(alpha = 0.12f) else Color.Transparent)
                        .clickable {
                            onSelectedIdsChange(
                                if (isSelected) selectedIds.filterNot { it == track.id }
                                else selectedIds + track.id
                            )
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("loop_picker_track_${track.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MediaArtwork(
                        artworkPath = track.artworkPath,
                        contentDescription = track.title,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(42.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) palette.primary else Color.Transparent)
                            .border(
                                width = 1.5.dp,
                                color = if (isSelected) palette.primary else palette.divider,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            if (orderNumber > 0) {
                                Text(
                                    text = orderNumber.toString(),
                                    color = AlabasterCard,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = AlabasterCard,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Bottom actions: Save as playlist + Start Loop
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onSavePlaylist,
                enabled = selectedIds.size >= 2,
                shape = RoundedCornerShape(50),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.divider),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("loop_save_playlist_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.PlaylistAdd,
                        contentDescription = "Save as playlist",
                        tint = if (selectedIds.size >= 2) palette.deepAccent else palette.inkMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selectedIds.size >= 2) palette.ink else palette.inkMuted
                    )
                }
            }
            Button(
                onClick = onStartLoop,
                enabled = selectedIds.size >= 2,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = AlabasterCard
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("loop_start_button")
            ) {
                Text(
                    text = if (selectedIds.size >= 2) "Start Loop (${selectedIds.size})" else "Select 2+ songs",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
private fun QuickPickChip(
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.divider),
        modifier = Modifier
            .heightIn(min = 40.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = palette.ink
            )
        }
    }
}
