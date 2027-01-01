package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import com.example.R
import com.example.data.AppIconStyle
import com.example.data.AppThemeMode
import com.example.data.EdgeLightIntensity
import com.example.data.EqPreset
import com.example.data.HomeSortMode
import com.example.data.ThemeAccent
import com.example.data.VisualizerColorMode
import com.example.ui.HydrogenUiState
import com.example.ui.components.SpringCheckBadge
import com.example.ui.components.SubtleTagChip
import com.example.ui.components.pressSpring
import com.example.ui.components.rememberReducedMotion
import com.example.ui.theme.AlabasterCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalHydrogenPalette
import com.example.ui.theme.OceanPrimary
import com.example.ui.theme.RoseGoldPrimary
import com.example.ui.theme.SapphirePrimary
import com.example.ui.theme.VioletPrimary

enum class SettingsTab(
    val label: String,
    val subtitle: String,
    val icon: ImageVector
) {
    APPEARANCE(
        label = "Look",
        subtitle = "Theme, custom color, logo, and edge glow.",
        icon = Icons.Rounded.Palette
    ),
    AUDIO(
        label = "Audio",
        subtitle = "Equalizer presets, crossfade, and comfort.",
        icon = Icons.Rounded.GraphicEq
    ),
    LIBRARY(
        label = "Library",
        subtitle = "Video playback, home gallery, and scan filters.",
        icon = Icons.Rounded.FolderOpen
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    state: HydrogenUiState,
    onDismiss: () -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetThemeAccent: (ThemeAccent) -> Unit,
    onSetAppIconStyle: (AppIconStyle) -> Unit,
    onToggleEdgeLighting: () -> Unit,
    onSetEdgeLightIntensity: (EdgeLightIntensity) -> Unit,
    onSetEqPreset: (EqPreset) -> Unit,
    onSetHomeSortMode: (HomeSortMode) -> Unit,
    onSetHomeLimitCount: (Int) -> Unit,
    onSetMinAudioDurationMs: (Long) -> Unit,
    onToggleExcludedFolder: (String) -> Unit,
    onSetCrossfadeMs: (Int) -> Unit,
    onSetDoubleTapSeekSec: (Int) -> Unit = {},
    onToggleResumeVideo: () -> Unit = {},
    onToggleAutoPlayNextVideo: () -> Unit = {},
    onToggleBackgroundVideoAudio: () -> Unit = {},
    onToggleSkipSilence: () -> Unit = {},
    onSetSleepFadeOutSec: (Int) -> Unit = {},
    onSetVisualizerColorMode: (VisualizerColorMode) -> Unit = {},
    onToggleAutoResumeOnHeadset: () -> Unit = {},
    onToggleHaptics: () -> Unit = {},
    onToggleAlbumArtHalo: () -> Unit = {},
    onSetCustomAccentArgb: (Int?) -> Unit = {},
    onToggleMatchAlbumArtColor: () -> Unit = {},
    onToggleLitePerformanceMode: () -> Unit = {},
    initialTab: SettingsTab = SettingsTab.APPEARANCE
) {
    val palette = LocalHydrogenPalette.current
    val settings = state.settings
    val reducedMotion = rememberReducedMotion()
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .navigationBarsPadding()
                .testTag("settings_sheet")
        ) {
            // Fixed header + 4-tab switcher so navigation stays effortless while scrolling
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.ink
                        )
                        Text(
                            text = selectedTab.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close settings",
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                SettingsTabBar(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(
                color = palette.divider.copy(alpha = 0.55f),
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            // Smooth tabbed body with steady sheet height and independent per-tab scroll position
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    if (reducedMotion) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        val forward = targetState.ordinal > initialState.ordinal
                        val easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                        (slideInHorizontally(tween(220, easing = easing)) { w ->
                            if (forward) w / 6 else -w / 6
                        } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(180, easing = easing)) { w ->
                                if (forward) -w / 8 else w / 8
                            } + fadeOut(tween(140)))
                    }
                },
                label = "settings_tab_content",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { tab ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    when (tab) {
                        SettingsTab.APPEARANCE -> {
                            SettingsCard(title = "Theme & Color") {
                                Text(
                                    text = "Appearance mode",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AppThemeMode.entries.forEach { mode ->
                                        SubtleTagChip(
                                            label = mode.label,
                                            selected = settings.appThemeMode == mode,
                                            onClick = { onSetThemeMode(mode) },
                                            testTag = "theme_chip_${mode.name.lowercase()}"
                                        )
                                    }
                                }
                                HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                HydrogenColorPicker(
                                    selectedArgb = if (settings.matchAlbumArtColor && state.artworkAccentArgb != null) {
                                        state.artworkAccentArgb
                                    } else {
                                        settings.customAccentArgb ?: ChampagneGold.toArgb()
                                    },
                                    enabled = !settings.matchAlbumArtColor,
                                    onColorChanged = { argb -> onSetCustomAccentArgb(argb) },
                                    onResetDefault = { onSetCustomAccentArgb(null) }
                                )
                                HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                SettingsToggleRow(
                                    title = "Match album art",
                                    subtitle = "Automatically tint theme and glow from the current cover",
                                    checked = settings.matchAlbumArtColor,
                                    onToggle = onToggleMatchAlbumArtColor,
                                    testTag = "settings_match_artwork_switch"
                                )
                            }

                            SettingsCard(title = "App Icon") {
                                Text(
                                    text = "Launcher icon style; opening logo follows your chosen color.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AppIconStyle.entries.forEach { style ->
                                        val iconRes = when (style) {
                                            AppIconStyle.OBSIDIAN_GOLD -> R.drawable.hydrogen_icon_emblem
                                            AppIconStyle.IVORY_GOLD -> R.drawable.hydrogen_icon_ivory
                                            AppIconStyle.ELECTRIC_VIOLET -> R.drawable.hydrogen_icon_violet
                                        }
                                        AppIconOptionCard(
                                            label = style.label,
                                            iconRes = iconRes,
                                            selected = settings.iconStyle == style,
                                            onClick = { onSetAppIconStyle(style) },
                                            testTag = "app_icon_option_${style.name.lowercase()}",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            SettingsCard(title = "Horizon Edge Glow") {
                                SettingsToggleRow(
                                    title = "Horizon Dual-Pulse",
                                    subtitle = "Blends beneath buttons and dock using your chosen color",
                                    checked = settings.edgeLightingEnabled,
                                    onToggle = onToggleEdgeLighting,
                                    testTag = "settings_edge_switch"
                                )
                                if (settings.edgeLightingEnabled) {
                                    HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                    Text(
                                        text = "Intensity",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkMuted
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        EdgeLightIntensity.entries.forEach { level ->
                                            SubtleTagChip(
                                                label = level.label,
                                                selected = settings.edgeIntensity == level,
                                                onClick = { onSetEdgeLightIntensity(level) },
                                                testTag = "edge_intensity_${level.name.lowercase()}"
                                            )
                                        }
                                    }
                                }
                            }

                            SettingsCard(title = "Feel & Glow") {
                                SettingsToggleRow(
                                    title = "Album-art halo",
                                    subtitle = "Tint the glow behind artwork with the song's colors",
                                    checked = settings.albumArtHaloEnabled,
                                    onToggle = onToggleAlbumArtHalo,
                                    testTag = "settings_album_halo_switch"
                                )
                                HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                SettingsToggleRow(
                                    title = "Haptic feedback",
                                    subtitle = "Subtle vibrations when tapping controls and scrubbing",
                                    checked = settings.hapticsEnabled,
                                    onToggle = onToggleHaptics,
                                    testTag = "settings_haptics_switch"
                                )
                                HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                SettingsToggleRow(
                                    title = "Lite performance mode",
                                    subtitle = "Calms background drift, bubbles, and heavy shadows for smoother playback on older devices",
                                    checked = settings.litePerformanceMode,
                                    onToggle = onToggleLitePerformanceMode,
                                    testTag = "settings_lite_perf_switch"
                                )
                            }
                        }

                        SettingsTab.AUDIO -> {
                            SettingsCard(title = "Equalizer") {
                                Text(
                                    text = "Choose a sound profile for music playback.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    EqPreset.entries.forEach { preset ->
                                        SubtleTagChip(
                                            label = preset.label,
                                            selected = settings.customEqBands.isBlank() && settings.equalizerPreset == preset,
                                            onClick = { onSetEqPreset(preset) },
                                            testTag = "eq_preset_${preset.name.lowercase()}"
                                        )
                                    }
                                }
                            }

                            SettingsCard(title = "Transitions") {
                                Text(
                                    text = "Crossfade between tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0 to "Off", 2000 to "2s", 4000 to "4s").forEach { (ms, label) ->
                                        SubtleTagChip(
                                            label = label,
                                            selected = settings.crossfadeMs == ms,
                                            onClick = { onSetCrossfadeMs(ms) },
                                            testTag = "crossfade_$ms"
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Sleep timer fade-out",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0 to "Off", 10 to "10s", 20 to "20s", 30 to "30s").forEach { (sec, label) ->
                                        SubtleTagChip(
                                            label = label,
                                            selected = settings.sleepFadeOutSec == sec,
                                            onClick = { onSetSleepFadeOutSec(sec) },
                                            testTag = "settings_sleep_fade_$sec"
                                        )
                                    }
                                }
                            }

                            SettingsCard(title = "Listening Comfort") {
                                SettingsToggleRow(
                                    title = "Skip silence",
                                    subtitle = "Shorten quiet pauses in podcasts and talks",
                                    checked = settings.skipSilenceEnabled,
                                    onToggle = onToggleSkipSilence,
                                    testTag = "settings_skip_silence_switch"
                                )
                                HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                SettingsToggleRow(
                                    title = "Auto-resume on headset",
                                    subtitle = "Resume paused playback when headphones or Bluetooth connect",
                                    checked = settings.autoResumeOnHeadset,
                                    onToggle = onToggleAutoResumeOnHeadset,
                                    testTag = "settings_auto_resume_headset_switch"
                                )
                            }
                        }

                        SettingsTab.LIBRARY -> {
                            SettingsCard(title = "Video Playback") {
                                Text(
                                    text = "Double-tap seek distance",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    listOf(5, 10, 15, 30).forEach { sec ->
                                        SubtleTagChip(
                                            label = "${sec}s",
                                            selected = settings.doubleTapSeekSec == sec,
                                            onClick = { onSetDoubleTapSeekSec(sec) },
                                            testTag = "double_tap_seek_$sec"
                                        )
                                    }
                                }
                                HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                SettingsToggleRow(
                                    title = "Resume video position",
                                    subtitle = "Continue videos where you left off",
                                    checked = settings.resumeVideoEnabled,
                                    onToggle = onToggleResumeVideo,
                                    testTag = "settings_resume_video_switch"
                                )
                                HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                SettingsToggleRow(
                                    title = "Auto-play next video",
                                    subtitle = "Advance automatically when a video ends",
                                    checked = settings.autoPlayNextVideo,
                                    onToggle = onToggleAutoPlayNextVideo,
                                    testTag = "settings_autoplay_video_switch"
                                )
                                HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                SettingsToggleRow(
                                    title = "Background video audio",
                                    subtitle = "Keep audio playing instead of entering PiP",
                                    checked = settings.backgroundVideoAudio,
                                    onToggle = onToggleBackgroundVideoAudio,
                                    testTag = "settings_bg_video_audio_switch"
                                )
                            }

                            SettingsCard(title = "Home Gallery") {
                                Text(
                                    text = "Default sort order",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    HomeSortMode.entries.forEach { mode ->
                                        SubtleTagChip(
                                            label = mode.label,
                                            selected = settings.sortMode == mode,
                                            onClick = { onSetHomeSortMode(mode) },
                                            testTag = "home_sort_${mode.name.lowercase()}"
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Items shown on Home",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(4 to "4 items", 8 to "8 items", 0 to "All").forEach { (limit, label) ->
                                        SubtleTagChip(
                                            label = label,
                                            selected = settings.homeLimitCount == limit,
                                            onClick = { onSetHomeLimitCount(limit) },
                                            testTag = "home_limit_$limit"
                                        )
                                    }
                                }
                            }

                            SettingsCard(title = "Skip Short Audio Clips") {
                                Text(
                                    text = "Hide brief sound effects and short clips from scans.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0L to "Off", 5_000L to "5s", 30_000L to "30s", 60_000L to "60s").forEach { (ms, label) ->
                                        SubtleTagChip(
                                            label = label,
                                            selected = settings.minAudioDurationMs == ms,
                                            onClick = { onSetMinAudioDurationMs(ms) },
                                            testTag = "min_dur_$ms"
                                        )
                                    }
                                }
                            }

                            if (state.availableFolders.isNotEmpty()) {
                                SettingsCard(title = "Excluded Folders") {
                                    Text(
                                        text = "Tap a folder to hide its files from Hydrogen scans.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkMuted
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        val excluded = settings.excludedFolderSet
                                        state.availableFolders.forEach { folder ->
                                            SubtleTagChip(
                                                label = folder,
                                                selected = folder in excluded,
                                                onClick = { onToggleExcludedFolder(folder) }
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "Local files are scanned automatically and stay on your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (palette.isDark) palette.highlight.copy(alpha = 0.72f) else palette.inkMuted,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(28.dp))
                }
            }
        }
    }
}

/**
 * Interactive HSV color picker (2D saturation/brightness pad + rainbow hue bar + live hex entry)
 * letting users pick any accent color seamlessly across Light, Dark, and OLED themes.
 */
@Composable
private fun HydrogenColorPicker(
    selectedArgb: Int,
    enabled: Boolean,
    onColorChanged: (Int) -> Unit,
    onResetDefault: () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    val initialHsv = remember(selectedArgb) {
        FloatArray(3).also { android.graphics.Color.colorToHSV(selectedArgb, it) }
    }
    var hue by remember(selectedArgb) { mutableStateOf(initialHsv[0]) }
    var sat by remember(selectedArgb) { mutableStateOf(initialHsv[1]) }
    var value by remember(selectedArgb) { mutableStateOf(initialHsv[2]) }
    val currentHex = remember(hue, sat, value) {
        val rgb = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)) and 0xFFFFFF
        "#%06X".format(rgb)
    }
    var hexInput by remember(currentHex) { mutableStateOf(currentHex) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .testTag("custom_color_picker"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (enabled) "Custom color" else "Custom color (paused while matching album art)",
            style = MaterialTheme.typography.bodySmall,
            color = palette.inkSecondary
        )

        // Interactive 2D Saturation / Value gradient pad
        val huePureColor = remember(hue) { Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f))) }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, palette.glassBorderMid, RoundedCornerShape(18.dp))
                .testTag("color_picker_sv_pad")
                .then(
                    if (enabled) {
                        Modifier
                            .pointerInput(hue) {
                                detectTapGestures { pos ->
                                    val newSat = (pos.x / size.width).coerceIn(0f, 1f)
                                    val newVal = (1f - pos.y / size.height).coerceIn(0.08f, 1f)
                                    sat = newSat
                                    value = newVal
                                    onColorChanged(android.graphics.Color.HSVToColor(floatArrayOf(hue, newSat, newVal)))
                                }
                            }
                            .pointerInput(hue) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val newSat = (change.position.x / size.width).coerceIn(0f, 1f)
                                    val newVal = (1f - change.position.y / size.height).coerceIn(0.08f, 1f)
                                    sat = newSat
                                    value = newVal
                                    onColorChanged(android.graphics.Color.HSVToColor(floatArrayOf(hue, newSat, newVal)))
                                }
                            }
                    } else {
                        Modifier
                    }
                )
        ) {
            drawRect(brush = Brush.horizontalGradient(listOf(Color.White, huePureColor)))
            drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
            val tx = sat * size.width
            val ty = (1f - value) * size.height
            drawCircle(
                color = Color.Black.copy(alpha = 0.4f),
                radius = 10.dp.toPx(),
                center = Offset(tx, ty),
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = Color.White,
                radius = 8.5.dp.toPx(),
                center = Offset(tx, ty),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Interactive Rainbow Hue spectrum bar
        val rainbow = remember {
            listOf(
                Color.Red,
                Color.Yellow,
                Color.Green,
                Color.Cyan,
                Color.Blue,
                Color.Magenta,
                Color.Red
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(50))
                .border(1.dp, palette.glassBorderMid, RoundedCornerShape(50))
                .testTag("color_picker_hue_bar")
                .then(
                    if (enabled) {
                        Modifier
                            .pointerInput(sat, value) {
                                detectTapGestures { pos ->
                                    val newHue = ((pos.x / size.width).coerceIn(0f, 1f) * 360f).coerceIn(0f, 359.9f)
                                    hue = newHue
                                    onColorChanged(android.graphics.Color.HSVToColor(floatArrayOf(newHue, sat, value)))
                                }
                            }
                            .pointerInput(sat, value) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val newHue = ((change.position.x / size.width).coerceIn(0f, 1f) * 360f).coerceIn(0f, 359.9f)
                                    hue = newHue
                                    onColorChanged(android.graphics.Color.HSVToColor(floatArrayOf(newHue, sat, value)))
                                }
                            }
                    } else {
                        Modifier
                    }
                )
        ) {
            drawRect(brush = Brush.horizontalGradient(rainbow))
            val hx = (hue / 360f) * size.width
            drawCircle(
                color = Color.White,
                radius = 10.dp.toPx(),
                center = Offset(hx.coerceIn(10.dp.toPx(), size.width - 10.dp.toPx()), size.height * 0.5f),
                style = Stroke(width = 2.6.dp.toPx())
            )
        }

        // Live preview swatch + HEX input + Reset to Champagne Gold
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))))
                    .border(1.5.dp, palette.glassBorderTop, CircleShape)
            )
            OutlinedTextField(
                value = hexInput,
                onValueChange = { raw ->
                    val cleaned = raw.trim().uppercase().take(7)
                    hexInput = cleaned
                    if (enabled && cleaned.matches(Regex("^#[0-9A-F]{6}$"))) {
                        runCatching { android.graphics.Color.parseColor(cleaned) }.getOrNull()?.let { parsed ->
                            val hsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(parsed, hsv)
                            hue = hsv[0]
                            sat = hsv[1]
                            value = hsv[2]
                            onColorChanged(parsed)
                        }
                    }
                },
                enabled = enabled,
                singleLine = true,
                label = { Text("HEX", style = MaterialTheme.typography.labelSmall) },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primary,
                    unfocusedBorderColor = palette.glassBorderMid,
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("color_picker_hex_input")
            )
            IconButton(
                onClick = onResetDefault,
                modifier = Modifier.testTag("color_picker_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = "Reset to Champagne Gold",
                    tint = palette.inkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsTabBar(
    selectedTab: SettingsTab,
    onSelectTab: (SettingsTab) -> Unit
) {
    val palette = LocalHydrogenPalette.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val tabs = SettingsTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val barShape = RoundedCornerShape(20.dp)

    Surface(
        shape = barShape,
        color = palette.surface.copy(alpha = if (palette.isDark) 0.70f else 0.82f),
        border = BorderStroke(0.9.dp, palette.glassBorderMid),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_tab_bar")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            val spacing = 4.dp
            val tabWidth = ((maxWidth - spacing * (tabs.size - 1)) / tabs.size).coerceAtLeast(1.dp)
            val targetOffset = (tabWidth + spacing) * selectedIndex
            val animatedOffset by animateDpAsState(
                targetValue = targetOffset,
                animationSpec = if (reducedMotion) {
                    tween(0)
                } else {
                    spring(dampingRatio = 0.72f, stiffness = 420f)
                },
                label = "settings_tab_pill_offset"
            )

            // Smooth sliding active pill behind the selected tab
            Box(
                modifier = Modifier
                    .offset { IntOffset(animatedOffset.roundToPx(), 0) }
                    .width(tabWidth)
                    .height(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.primary)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                tabs.forEach { tab ->
                    val isSelected = selectedTab == tab
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            if (palette.isDark) palette.background else AlabasterCard
                        } else {
                            palette.inkSecondary
                        },
                        animationSpec = tween(160),
                        label = "settings_tab_fg"
                    )
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .pressSpring(interactionSource, pressedScale = 0.92f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(color = if (isSelected) Color.White else palette.primary),
                                role = Role.Tab,
                                onClick = {
                                    if (!isSelected) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTab(tab)
                                    }
                                }
                            )
                            .semantics { selected = isSelected }
                            .testTag("settings_tab_${tab.name.lowercase()}")
                            .padding(horizontal = 4.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surface.copy(alpha = if (palette.isDark) 0.52f else 0.72f),
        border = BorderStroke(0.9.dp, palette.glassBorderMid.copy(alpha = if (palette.isDark) 0.6f else 0.85f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = palette.deepAccent
            )
            content()
        }
    }
}

@Composable
private fun AccentSwatchChip(
    label: String,
    swatchColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalHydrogenPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (selected) palette.highlight.copy(alpha = if (palette.isDark) 0.24f else 0.30f) else palette.background.copy(alpha = 0.72f),
        label = "accent_chip_bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) palette.primary else palette.glassBorderMid,
        label = "accent_chip_border"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, border),
        modifier = Modifier
            .height(48.dp)
            .pressSpring(interactionSource, pressedScale = 0.93f)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(swatchColor),
                contentAlignment = Alignment.Center
            ) {
                SpringCheckBadge(
                    visible = selected,
                    containerColor = Color.Transparent,
                    badgeSize = 16.dp,
                    iconSize = 11.dp
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) (if (palette.isDark) palette.highlight else palette.deepAccent) else palette.inkSecondary
            )
        }
    }
}

@Composable
private fun AppIconOptionCard(
    label: String,
    iconRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalHydrogenPalette.current
    val interactionSource = remember { MutableInteractionSource() }
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.primary else palette.glassBorderMid,
        label = "icon_card_border"
    )
    val cardFill by animateColorAsState(
        targetValue = if (selected) palette.highlight.copy(alpha = if (palette.isDark) 0.16f else 0.22f) else palette.background.copy(alpha = 0.65f),
        label = "icon_card_fill"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardFill,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .pressSpring(interactionSource, pressedScale = 0.94f)
            .testTag(testTag)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = palette.primary),
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                contentAlignment = Alignment.TopEnd
            ) {
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = "$label app icon",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(14.dp))
                )
                SpringCheckBadge(
                    visible = selected,
                    containerColor = palette.primary,
                    modifier = Modifier.padding(5.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) (if (palette.isDark) palette.highlight else palette.deepAccent) else palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String
) {
    val palette = LocalHydrogenPalette.current
    val reducedMotion = rememberReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val switchStretchX = remember { Animatable(1f) }
    val switchStretchY = remember { Animatable(1f) }

    LaunchedEffect(checked) {
        if (!reducedMotion) {
            switchStretchX.snapTo(1.10f)
            switchStretchY.snapTo(0.92f)
            switchStretchX.animateTo(1f, spring(dampingRatio = 0.50f, stiffness = 460f))
            switchStretchY.animateTo(1f, spring(dampingRatio = 0.50f, stiffness = 460f))
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pressSpring(interactionSource, pressedScale = 0.985f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = palette.primary.copy(alpha = 0.35f)),
                role = Role.Switch,
                onClick = onToggle
            )
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.ink
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.background,
                checkedTrackColor = palette.primary,
                uncheckedThumbColor = palette.inkMuted,
                uncheckedTrackColor = palette.background
            ),
            modifier = Modifier
                .graphicsLayer {
                    scaleX = switchStretchX.value
                    scaleY = switchStretchY.value
                }
                .testTag(testTag)
        )
    }
}
