package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.StateFlow
import com.example.R
import com.example.data.HydrogenTab
import com.example.data.MediaItemEntity
import com.example.data.SleepTimerOption
import com.example.ui.HydrogenUiState
import com.example.ui.components.GlassCapsule
import com.example.ui.components.GlassCapsuleButton
import com.example.ui.components.GlassIconCapsule
import com.example.ui.components.HydrogenTripleSettingsCapsule
import com.example.ui.components.MediaArtwork
import com.example.ui.components.MiniWaveProgressLine
import com.example.ui.components.NowPlayingBars
import com.example.ui.components.PlayPauseMorphIcon
import com.example.ui.components.PlayPulseRingOverlay
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.goldSheenSweep
import com.example.ui.components.pressSpring
import com.example.ui.formatCountdown
import com.example.ui.formatDuration
import com.example.ui.theme.AlabasterCard
import com.example.ui.theme.LocalHydrogenPalette
import com.example.ui.theme.TabularTimestampStyle

/**
 * Calm, uncluttered gallery-style Home screen displaying automatically discovered
 * local audio and video files—with zero manual import buttons.
 */
@Composable
fun HomeScreen(
    state: HydrogenUiState,
    onRequestPermissions: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAppPreferences: () -> Unit,
    onOpenInsights: () -> Unit = {},
    onOpenSleepTools: () -> Unit,
    onRescan: () -> Unit,
    onSelectTab: (HydrogenTab) -> Unit,
    onPlayMedia: (MediaItemEntity) -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleShowAll: () -> Unit,
    onSearchChange: (String) -> Unit = {},
    permissionPermanentlyDenied: Boolean,
    contentBottomPadding: Dp,
    positionFlow: StateFlow<Long>? = null,
    bassEnergyFlow: StateFlow<Float>? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalHydrogenPalette.current
    val listState = rememberLazyListState()
    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 160f).coerceIn(0f, 1f)
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = contentBottomPadding
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Editorial masthead with scroll-linked parallax shrink & fade
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationY = collapseFraction * 26.dp.toPx()
                            alpha = (1f - collapseFraction * 1.15f).coerceIn(0f, 1f)
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayLarge,
                        color = palette.ink,
                        modifier = Modifier.graphicsLayer {
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            val s = 1f - collapseFraction * 0.24f
                            scaleX = s
                            scaleY = s
                        }
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        var showHomeMenu by remember { mutableStateOf(false) }
                        if (state.isScanning) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.primary
                                )
                            }
                        } else {
                            Box {
                                GlassIconCapsule(
                                    icon = Icons.Rounded.MoreVert,
                                    contentDescription = "More options",
                                    onClick = { showHomeMenu = true },
                                    testTag = "home_more_button",
                                    iconSize = 20.dp
                                )
                                DropdownMenu(
                                    expanded = showHomeMenu,
                                    onDismissRequest = { showHomeMenu = false },
                                    containerColor = palette.card
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Listening insights", color = palette.ink) },
                                        leadingIcon = { Icon(Icons.Rounded.Insights, contentDescription = null, tint = palette.deepAccent) },
                                        onClick = {
                                            showHomeMenu = false
                                            onOpenInsights()
                                        },
                                        modifier = Modifier.testTag("home_insights_button")
                                    )
                                    if (state.hasAnyMediaPermission) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.rescan_library), color = palette.ink) },
                                            leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null, tint = palette.deepAccent) },
                                            onClick = {
                                                showHomeMenu = false
                                                onRescan()
                                            },
                                            modifier = Modifier.testTag("home_rescan_button")
                                        )
                                    }
                                }
                            }
                        }
                        HydrogenTripleSettingsCapsule(
                            onClick = onOpenAppPreferences,
                            contentDescription = "Settings",
                            testTag = "home_settings_button"
                        )
                    }
                }
            }

            // Slim partial media access notice on Android 14+
            if (state.hasPartialVisualPermission) {
                item(key = "partial_access_banner") {
                    GlassCapsule(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onRequestPermissions),
                        shape = RoundedCornerShape(20.dp),
                        elevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Showing selected videos only.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Allow all",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.deepAccent
                            )
                        }
                    }
                }
            }

            // Active sleep timer mini capsule
            if (state.isSleepTimerActive) {
                item(key = "sleep_banner") {
                    GlassCapsule(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenSleepTools),
                        shape = RoundedCornerShape(50),
                        elevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = "Sleep timer",
                                tint = palette.deepAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when {
                                    state.sleepTimerOption == SleepTimerOption.END_OF_TRACK ->
                                        "Sleep timer · Pausing at track end"
                                    state.isSleepFadingOut ->
                                        "Sleep timer · Fading out (${formatCountdown(state.sleepRemainingSec)})"
                                    else ->
                                        "Sleep timer · ${formatCountdown(state.sleepRemainingSec)} remaining"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.ink,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.deepAccent
                            )
                        }
                    }
                }
            }

            when {
                !state.hasAnyMediaPermission -> {
                    item(key = "permission_prompt") {
                        PermissionGalleryCard(
                            permanentlyDenied = permissionPermanentlyDenied,
                            onRequestPermissions = onRequestPermissions,
                            onOpenSettings = onOpenSettings
                        )
                    }
                }

                state.allMedia.isEmpty() && state.isScanning -> {
                    item(key = "scanning_state") {
                        ScanningGalleryCard()
                    }
                }

                state.allMedia.isEmpty() -> {
                    item(key = "empty_gallery") {
                        EmptyHomeGallery(onScanAgain = onRescan)
                    }
                }

                else -> {
                    // Global audio & video search pill
                    item(key = "home_global_search") {
                        OutlinedTextField(
                            value = state.homeSearchQuery,
                            onValueChange = onSearchChange,
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.search_home_hint),
                                    color = palette.inkMuted
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search media",
                                    tint = palette.inkMuted
                                )
                            },
                            trailingIcon = {
                                if (state.homeSearchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSearchChange("") },
                                        modifier = Modifier.testTag("home_search_clear")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear search",
                                            tint = palette.inkMuted
                                        )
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
                                .testTag("home_search_input")
                        )
                    }

                    if (state.homeSearchQuery.isNotBlank()) {
                        val results = state.homeSearchResults
                        item(key = "home_search_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Results",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = palette.ink
                                )
                                Text(
                                    text = if (results.size == 1) "1 match" else "${results.size} matches",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkMuted
                                )
                            }
                        }
                        if (results.isEmpty()) {
                            item(key = "home_search_empty") {
                                GlassCapsule(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(24.dp),
                                    elevation = 4.dp
                                ) {
                                    Text(
                                        text = "No audio or video matches \"${state.homeSearchQuery.trim()}\".",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.inkMuted,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = results,
                                key = { _, item -> "hs_${item.id}" }
                            ) { idx, item ->
                                StaggeredEntrance(index = idx, animKey = state.homeSearchQuery) {
                                    DeviceMediaRow(
                                        item = item,
                                        isActive = state.activeMedia?.id == item.id,
                                        isPlaying = state.activeMedia?.id == item.id && state.isPlaying,
                                        onClick = { onPlayMedia(item) }
                                    )
                                }
                            }
                        }
                    } else {
                    // Serene Continue hero Glass Capsule (only after something has been played)
                    state.continueItem?.let { hero ->
                        item(key = "continue_hero") {
                            val isActiveHero = state.activeMedia?.id == hero.id
                            val effectiveDurationMs = if (isActiveHero && state.durationMs > 0L) state.durationMs else hero.durationMs
                            val effectivePosMs = if (isActiveHero) state.positionMs else hero.lastPositionMs
                            val progress = if (effectiveDurationMs > 0L) {
                                (effectivePosMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            StaggeredEntrance(index = 0) {
                                ContinueHeroCapsule(
                                    item = hero,
                                    isActive = isActiveHero,
                                    isPlaying = isActiveHero && state.isPlaying,
                                    progress = progress,
                                    positionMs = effectivePosMs,
                                    durationMs = effectiveDurationMs,
                                    bassEnergy = if (isActiveHero) state.bassEnergy else 0f,
                                    positionFlow = if (isActiveHero) positionFlow else null,
                                    bassEnergyFlow = if (isActiveHero) bassEnergyFlow else null,
                                    onOpen = { onPlayMedia(hero) },
                                    onTogglePlay = {
                                        if (isActiveHero) onTogglePlayPause() else onPlayMedia(hero)
                                    }
                                )
                            }
                        }
                    }

                    // Two quiet side-by-side library gateways
                    item(key = "gateways") {
                        StaggeredEntrance(index = 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                LibraryGatewayCapsule(
                                    title = stringResource(R.string.library_music),
                                    count = state.audioItems.size,
                                    icon = Icons.Rounded.MusicNote,
                                    onClick = { onSelectTab(HydrogenTab.MUSIC) },
                                    testTag = "home_gateway_music",
                                    modifier = Modifier.weight(1f)
                                )
                                LibraryGatewayCapsule(
                                    title = stringResource(R.string.library_video),
                                    count = state.videoItems.size,
                                    icon = Icons.Rounded.VideoLibrary,
                                    onClick = { onSelectTab(HydrogenTab.VIDEO) },
                                    testTag = "home_gateway_video",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Found local audio and video items on the homepage (with calm pacing)
                    item(key = "device_media_header") {
                        StaggeredEntrance(index = 2) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.device_media_heading),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = palette.ink
                                )
                                Text(
                                    text = state.settings.sortMode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkMuted
                                )
                            }
                        }
                    }

                    itemsIndexed(
                        items = state.homeMediaItems,
                        key = { _, item -> "home_${item.id}" }
                    ) { index, item ->
                        StaggeredEntrance(index = (index + 3).coerceAtMost(9), animKey = state.settings.sortMode) {
                            DeviceMediaRow(
                                item = item,
                                isActive = state.activeMedia?.id == item.id,
                                isPlaying = state.activeMedia?.id == item.id && state.isPlaying,
                                onClick = { onPlayMedia(item) }
                            )
                        }
                    }

                    val totalCount = state.sortedHomeMediaItems.size
                    val limit = state.settings.homeLimitCount
                    if (limit > 0 && totalCount > limit) {
                        item(key = "home_expand_toggle") {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                TextButton(
                                    onClick = onToggleShowAll,
                                    modifier = Modifier.testTag("home_show_all_toggle")
                                ) {
                                    Text(
                                        text = if (state.showAllHomeItems) "Show less" else "Show all ($totalCount)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.deepAccent
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }
        }
        // Sleek frosted pinned bar fading in as the large display title collapses
        if (collapseFraction > 0.45f) {
            val barAlpha = ((collapseFraction - 0.45f) / 0.55f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .widthIn(max = 648.dp)
                    .graphicsLayer {
                        alpha = barAlpha
                        translationY = (1f - barAlpha) * -14.dp.toPx()
                    }
            ) {
                GlassCapsule(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                    elevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.ink
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            GlassIconCapsule(
                                icon = Icons.Rounded.Insights,
                                contentDescription = "Listening insights",
                                onClick = onOpenInsights,
                                motionStyle = com.example.ui.components.IconMotionStyle.BAR_WAVE,
                                iconSize = 18.dp
                            )
                            HydrogenTripleSettingsCapsule(
                                onClick = onOpenAppPreferences,
                                contentDescription = "Settings",
                                testTag = "home_pinned_settings_button"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionGalleryCard(
    permanentlyDenied: Boolean,
    onRequestPermissions: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        GlassCapsule(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            elevation = 12.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(R.drawable.img_empty_artwork),
                    contentDescription = stringResource(R.string.permission_home_title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                )
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.permission_home_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.ink
                    )
                    Text(
                        text = stringResource(R.string.permission_home_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.inkSecondary
                    )
                }
            }
        }

        GlassCapsuleButton(
            onClick = if (permanentlyDenied) onOpenSettings else onRequestPermissions,
            isPrimary = true,
            testTag = "home_allow_access_button",
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (permanentlyDenied) {
                    stringResource(R.string.open_settings)
                } else {
                    stringResource(R.string.allow_access)
                },
                style = MaterialTheme.typography.labelLarge,
                color = AlabasterCard
            )
        }
    }
}

@Composable
private fun ScanningGalleryCard() {
    val palette = LocalHydrogenPalette.current
    GlassCapsule(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        shape = RoundedCornerShape(32.dp),
        elevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                strokeWidth = 2.4.dp,
                color = palette.primary
            )
            Text(
                text = stringResource(R.string.scanning_device),
                style = MaterialTheme.typography.bodyLarge,
                color = palette.inkSecondary
            )
        }
    }
}

@Composable
private fun EmptyHomeGallery(
    onScanAgain: () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        GlassCapsule(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            elevation = 12.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Image(
                    painter = painterResource(R.drawable.img_empty_artwork),
                    contentDescription = stringResource(R.string.empty_home_title),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10f)
                )
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.empty_home_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.ink
                    )
                    Text(
                        text = stringResource(R.string.empty_home_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.inkSecondary
                    )
                }
            }
        }

        GlassCapsuleButton(
            onClick = onScanAgain,
            isPrimary = true,
            testTag = "home_scan_again_button",
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                tint = AlabasterCard,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.scan_again),
                style = MaterialTheme.typography.labelLarge,
                color = AlabasterCard
            )
        }
    }
}

@Composable
private fun ContinueHeroCapsule(
    item: MediaItemEntity,
    isActive: Boolean,
    isPlaying: Boolean,
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    bassEnergy: Float,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    positionFlow: StateFlow<Long>? = null,
    bassEnergyFlow: StateFlow<Float>? = null
) {
    val palette = LocalHydrogenPalette.current
    val remainingMs = (durationMs - positionMs).coerceAtLeast(0L)
    val badgeText = when {
        isPlaying -> "NOW PLAYING"
        isActive && remainingMs > 1_000L -> "PAUSED · ${formatDuration(remainingMs)} LEFT"
        positionMs > 2_000L && remainingMs > 1_000L -> "RESUME · ${formatDuration(remainingMs)} LEFT"
        item.isVideo -> stringResource(R.string.continue_watching).uppercase()
        else -> stringResource(R.string.continue_listening).uppercase()
    }
    val cardInteraction = remember { MutableInteractionSource() }
    val playInteraction = remember { MutableInteractionSource() }
    var playPulse by remember { mutableIntStateOf(0) }
    GlassCapsule(
        modifier = Modifier
            .fillMaxWidth()
            .pressSpring(cardInteraction, pressedScale = 0.975f)
            .testTag("home_continue_card")
            .clickable(
                interactionSource = cardInteraction,
                indication = ripple(color = palette.primary.copy(alpha = 0.4f)),
                onClick = onOpen
            ),
        shape = RoundedCornerShape(30.dp),
        elevation = 12.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaArtwork(
                    artworkPath = item.artworkPath,
                    contentDescription = item.title,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.size(72.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.deepAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("home_continue_badge")
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier.size(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PlayPulseRingOverlay(
                        trigger = playPulse,
                        color = palette.primary,
                        size = 56.dp
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .pressSpring(playInteraction, pressedScale = 0.90f)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(palette.highlight, palette.primary, palette.deepAccent)
                                )
                            )
                            .goldSheenSweep(trigger = playPulse)
                            .testTag("home_continue_play_button")
                            .clickable(
                                interactionSource = playInteraction,
                                indication = ripple(color = androidx.compose.ui.graphics.Color.White)
                            ) {
                                playPulse++
                                onTogglePlay()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        PlayPauseMorphIcon(
                            isPlaying = isPlaying,
                            tint = AlabasterCard,
                            size = 24.dp
                        )
                    }
                }
            }
            MiniWaveProgressLine(
                progress = progress,
                isPlaying = isPlaying,
                bassEnergy = bassEnergy,
                positionFlow = positionFlow,
                durationMs = durationMs,
                bassEnergyFlow = bassEnergyFlow,
                modifier = Modifier.fillMaxWidth()
            )
            if (durationMs > 0L) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(positionMs),
                        style = TabularTimestampStyle,
                        color = palette.inkMuted
                    )
                    Text(
                        text = formatDuration(durationMs),
                        style = TabularTimestampStyle,
                        color = palette.inkMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun LibraryGatewayCapsule(
    title: String,
    count: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalHydrogenPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    GlassCapsule(
        modifier = modifier
            .pressSpring(interactionSource, pressedScale = 0.96f)
            .testTag(testTag)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = palette.primary.copy(alpha = 0.4f)),
                onClick = onClick
            ),
        shape = RoundedCornerShape(26.dp),
        elevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(palette.highlight.copy(alpha = if (palette.isDark) 0.22f else 0.30f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = palette.deepAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = palette.inkMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.ink
                )
                Text(
                    text = if (count == 1) "1 item" else "$count items",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted
                )
            }
        }
    }
}

@Composable
private fun DeviceMediaRow(
    item: MediaItemEntity,
    isActive: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .pressSpring(interactionSource, pressedScale = 0.975f)
                .clip(RoundedCornerShape(18.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = palette.primary.copy(alpha = 0.35f)),
                    onClick = onClick
                )
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(52.dp)) {
                MediaArtwork(
                    artworkPath = item.artworkPath,
                    contentDescription = item.title,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxSize()
                )
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.42f)),
                        contentAlignment = Alignment.Center
                    ) {
                        NowPlayingBars(
                            isPlaying = isPlaying,
                            color = palette.highlight
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.dp)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(palette.card.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (item.isVideo) Icons.Rounded.Videocam else Icons.Rounded.MusicNote,
                            contentDescription = if (item.isVideo) "Video" else "Audio",
                            tint = palette.deepAccent,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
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
                    text = "${if (item.isVideo) "Video" else "Audio"} · ${item.artist}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formatDuration(item.durationMs),
                style = TabularTimestampStyle,
                color = palette.inkMuted
            )
        }
        HorizontalDivider(
            color = palette.divider.copy(alpha = 0.5f),
            thickness = 0.7.dp,
            modifier = Modifier.padding(start = 70.dp)
        )
    }
}
