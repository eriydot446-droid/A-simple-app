package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MediaBookmarkEntity
import com.example.data.MediaItemEntity
import com.example.ui.HydrogenUiState
import com.example.ui.components.GlassCapsule
import com.example.ui.components.GlassCapsuleButton
import com.example.ui.components.MediaArtwork
import com.example.ui.components.pressSpring
import com.example.ui.formatDuration
import com.example.ui.theme.LocalHydrogenPalette
import com.example.ui.theme.TabularTimestampStyle

/**
 * Minimal, serene summary sheet showcasing top tracks, artists, and folders
 * derived from Hydrogen's existing play counts and history.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListeningInsightsSheet(
    state: HydrogenUiState,
    onDismiss: () -> Unit,
    onPlayMedia: (MediaItemEntity) -> Unit
) {
    val palette = LocalHydrogenPalette.current
    val playedItems = remember(state.allMedia) { state.allMedia.filter { it.playCount > 0 } }
    val totalPlays = remember(playedItems) { playedItems.sumOf { it.playCount } }
    val topTracks = remember(playedItems) {
        playedItems.sortedByDescending { it.playCount }.take(5)
    }
    val topArtists = remember(playedItems) {
        playedItems
            .filter { !it.isVideo && it.artist.isNotBlank() }
            .groupBy { it.artist }
            .map { (artist, items) -> artist to items.sumOf { it.playCount } }
            .sortedByDescending { it.second }
            .take(5)
    }
    val topFolders = remember(playedItems) {
        playedItems
            .groupBy { it.displayFolder }
            .map { (folder, items) -> folder to items.sumOf { it.playCount } }
            .sortedByDescending { it.second }
            .take(4)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .padding(horizontal = 24.dp)
                .testTag("listening_insights_sheet"),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "insights_header") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Listening Insights",
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.ink
                    )
                    Text(
                        text = "Your most-played tracks, artists, and folders on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted
                    )
                }
            }

            item(key = "insights_metrics") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InsightMetricCard(
                        label = "TOTAL PLAYS",
                        value = totalPlays.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    InsightMetricCard(
                        label = "TRACKS PLAYED",
                        value = playedItems.size.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    InsightMetricCard(
                        label = "FAVORITES",
                        value = state.allMedia.count { it.isFavorite }.toString(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (topTracks.isEmpty()) {
                item(key = "insights_empty") {
                    GlassCapsule(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        elevation = 4.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Insights,
                                contentDescription = null,
                                tint = palette.deepAccent,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Play a few songs or videos to unlock your summary.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted
                            )
                        }
                    }
                }
            } else {
                item(key = "top_tracks_title") {
                    Text(
                        text = "TOP PLAYED",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.deepAccent
                    )
                }
                items(topTracks, key = { "ins_track_${it.id}" }) { item ->
                    val interaction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressSpring(interaction, pressedScale = 0.98f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(color = palette.primary.copy(alpha = 0.30f)),
                                onClick = {
                                    onDismiss()
                                    onPlayMedia(item)
                                }
                            )
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MediaArtwork(
                            artworkPath = item.artworkPath,
                            contentDescription = item.title,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(46.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (item.playCount == 1) "1 play" else "${item.playCount} plays",
                            style = TabularTimestampStyle,
                            color = palette.deepAccent
                        )
                    }
                }

                if (topArtists.isNotEmpty()) {
                    item(key = "top_artists_card") {
                        GlassCapsule(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            elevation = 4.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "TOP ARTISTS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.deepAccent
                                )
                                topArtists.forEachIndexed { idx, (artist, count) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.primary.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Person,
                                                    contentDescription = null,
                                                    tint = palette.deepAccent,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Text(
                                                text = artist,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "$count",
                                            style = TabularTimestampStyle,
                                            color = palette.inkSecondary
                                        )
                                    }
                                    if (idx < topArtists.lastIndex) {
                                        HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                    }
                                }
                            }
                        }
                    }
                }

                if (topFolders.isNotEmpty()) {
                    item(key = "top_folders_card") {
                        GlassCapsule(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            elevation = 4.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "MOST-PLAYED FOLDERS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.deepAccent
                                )
                                topFolders.forEachIndexed { idx, (folder, count) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Folder,
                                                contentDescription = null,
                                                tint = palette.deepAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = folder,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = if (count == 1) "1 play" else "$count plays",
                                            style = TabularTimestampStyle,
                                            color = palette.inkSecondary
                                        )
                                    }
                                    if (idx < topFolders.lastIndex) {
                                        HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalHydrogenPalette.current
    GlassCapsule(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        elevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.deepAccent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Timestamp bookmarks sheet for jumping back to favorite moments inside
 * videos, lectures, podcasts, and long mixes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksSheet(
    title: String,
    currentPositionMs: Long,
    bookmarks: List<MediaBookmarkEntity>,
    onDismiss: () -> Unit,
    onAddBookmark: (String) -> Unit,
    onJumpTo: (Long) -> Unit,
    onDelete: (Long) -> Unit
) {
    val palette = LocalHydrogenPalette.current
    var labelInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .testTag("bookmarks_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Bookmarks",
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.ink
                )
                Text(
                    text = "$title · Now at ${formatDuration(currentPositionMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { labelInput = it.take(40) },
                    placeholder = { Text("Marker note (optional)", color = palette.inkMuted) },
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
                        .weight(1f)
                        .testTag("bookmark_label_input")
                )
                GlassCapsuleButton(
                    onClick = {
                        onAddBookmark(labelInput.ifBlank { "Marker at ${formatDuration(currentPositionMs)}" })
                        labelInput = ""
                    },
                    isPrimary = true,
                    testTag = "bookmark_add_button"
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = "Add bookmark",
                        tint = palette.background,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.background
                    )
                }
            }

            if (bookmarks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmarks,
                            contentDescription = null,
                            tint = palette.deepAccent,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = "No bookmarks yet. Save the current moment above.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(bookmarks, key = { it.id }) { bm ->
                        val interaction = remember { MutableInteractionSource() }
                        GlassCapsule(
                            shape = RoundedCornerShape(18.dp),
                            elevation = 3.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressSpring(interaction, pressedScale = 0.98f)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = ripple(color = palette.primary.copy(alpha = 0.30f)),
                                    onClick = {
                                        onJumpTo(bm.positionMs)
                                        onDismiss()
                                    }
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = palette.deepAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bm.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = formatDuration(bm.positionMs),
                                        style = TabularTimestampStyle,
                                        color = palette.deepAccent
                                    )
                                }
                                IconButton(onClick = { onDelete(bm.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete bookmark",
                                        tint = palette.inkMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
