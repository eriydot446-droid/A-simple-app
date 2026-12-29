package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppIconStyle
import com.example.data.AppThemeMode
import com.example.data.EdgeLightIntensity
import com.example.data.EqPreset
import com.example.data.HomeSortMode
import com.example.data.ThemeAccent
import com.example.ui.HydrogenUiState
import com.example.ui.components.GlassCapsuleButton
import com.example.ui.components.SubtleTagChip
import com.example.ui.theme.AlabasterCard
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.LocalHydrogenPalette
import com.example.ui.theme.RoseGoldPrimary
import com.example.ui.theme.VioletPrimary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    state: HydrogenUiState,
    onDismiss: () -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetThemeAccent: (ThemeAccent) -> Unit,
    onSetAppIconStyle: (AppIconStyle) -> Unit,
    onReplayOpening: () -> Unit,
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
    onSetSleepFadeOutSec: (Int) -> Unit = {}
) {
    val palette = LocalHydrogenPalette.current
    val settings = state.settings

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
                .testTag("settings_sheet"),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.ink
                )
                Text(
                    text = "Appearance, app icon, audio tuning, and local library rules.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted
                )
            }

            // Theme Mode
            SettingSection(title = "Appearance") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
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
            }

            // Theme Accent Palette
            SettingSection(title = "Accent Color") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThemeAccent.entries.forEach { accent ->
                        val swatchColor = when (accent) {
                            ThemeAccent.CHAMPAGNE -> ChampagneGold
                            ThemeAccent.ROSE_GOLD -> RoseGoldPrimary
                            ThemeAccent.VIOLET -> VioletPrimary
                        }
                        AccentSwatchChip(
                            label = accent.label,
                            swatchColor = swatchColor,
                            selected = settings.accentTheme == accent,
                            onClick = { onSetThemeAccent(accent) },
                            testTag = "accent_chip_${accent.name.lowercase()}"
                        )
                    }
                }
            }

            // Editable Home Screen App Icon
            SettingSection(title = "App Icon") {
                Text(
                    text = "Changes your launcher icon and opening animation style.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                Spacer(modifier = Modifier.height(4.dp))
                GlassCapsuleButton(
                    onClick = onReplayOpening,
                    isPrimary = false,
                    testTag = "replay_opening_button",
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.deepAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Replay opening animation",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.ink
                    )
                }
            }

            HorizontalDivider(color = palette.divider.copy(alpha = 0.6f))

            // Bass-reactive Edge Lighting
            SettingSection(title = "Edge Lighting") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Bass-reactive glow",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.ink
                    )
                    Switch(
                        checked = settings.edgeLightingEnabled,
                        onCheckedChange = { onToggleEdgeLighting() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.background,
                            checkedTrackColor = palette.primary,
                            uncheckedThumbColor = palette.inkMuted,
                            uncheckedTrackColor = palette.surface
                        ),
                        modifier = Modifier.testTag("settings_edge_switch")
                    )
                }
                if (settings.edgeLightingEnabled) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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

            HorizontalDivider(color = palette.divider.copy(alpha = 0.6f))

            // Equalizer & Bass Boost
            SettingSection(title = "Equalizer") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    EqPreset.entries.forEach { preset ->
                        SubtleTagChip(
                            label = preset.label,
                            selected = settings.equalizerPreset == preset,
                            onClick = { onSetEqPreset(preset) },
                            testTag = "eq_preset_${preset.name.lowercase()}"
                        )
                    }
                }
            }

            // Crossfade
            SettingSection(title = "Crossfade") {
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
            }

            HorizontalDivider(color = palette.divider.copy(alpha = 0.6f))

            // Playback controls & video preferences
            SettingSection(title = "Playback") {
                Text(
                    text = "Double-tap seek distance",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 30).forEach { sec ->
                        SubtleTagChip(
                            label = "${sec}s",
                            selected = settings.doubleTapSeekSec == sec,
                            onClick = { onSetDoubleTapSeekSec(sec) },
                            testTag = "double_tap_seek_$sec"
                        )
                    }
                }
                SettingsToggleRow(
                    title = "Resume video position",
                    subtitle = "Continue videos where you left off",
                    checked = settings.resumeVideoEnabled,
                    onToggle = onToggleResumeVideo,
                    testTag = "settings_resume_video_switch"
                )
                SettingsToggleRow(
                    title = "Auto-play next video",
                    subtitle = "Advance automatically when a video ends",
                    checked = settings.autoPlayNextVideo,
                    onToggle = onToggleAutoPlayNextVideo,
                    testTag = "settings_autoplay_video_switch"
                )
                SettingsToggleRow(
                    title = "Background video audio",
                    subtitle = "Keep audio playing instead of entering PiP",
                    checked = settings.backgroundVideoAudio,
                    onToggle = onToggleBackgroundVideoAudio,
                    testTag = "settings_bg_video_audio_switch"
                )
                SettingsToggleRow(
                    title = "Skip silence",
                    subtitle = "Shorten quiet pauses in podcasts and talks",
                    checked = settings.skipSilenceEnabled,
                    onToggle = onToggleSkipSilence,
                    testTag = "settings_skip_silence_switch"
                )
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

            HorizontalDivider(color = palette.divider.copy(alpha = 0.6f))

            // Home Gallery Pacing
            SettingSection(title = "Home Gallery") {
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
                Spacer(modifier = Modifier.height(4.dp))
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

            HorizontalDivider(color = palette.divider.copy(alpha = 0.6f))

            // Audio min duration filter
            SettingSection(title = "Skip Short Audio Clips") {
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

            // Excluded folders
            if (state.availableFolders.isNotEmpty()) {
                HorizontalDivider(color = palette.divider.copy(alpha = 0.6f))
                SettingSection(title = "Excluded Folders") {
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
                modifier = Modifier.padding(top = 4.dp)
            )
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
    val bg by animateColorAsState(
        targetValue = if (selected) palette.highlight.copy(alpha = if (palette.isDark) 0.24f else 0.30f) else palette.glassFillBottom,
        label = "accent_chip_bg"
    )
    val border by animateColorAsState(
        targetValue = if (selected) palette.primary else palette.glassBorderMid,
        label = "accent_chip_border"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, border),
        modifier = Modifier
            .height(48.dp)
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
                if (selected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = AlabasterCard,
                        modifier = Modifier.size(11.dp)
                    )
                }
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
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.primary else palette.glassBorderMid,
        label = "icon_card_border"
    )
    val cardFill by animateColorAsState(
        targetValue = if (selected) palette.highlight.copy(alpha = if (palette.isDark) 0.16f else 0.22f) else palette.surface.copy(alpha = 0.65f),
        label = "icon_card_fill"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardFill,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .testTag(testTag)
            .clickable(onClick = onClick)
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
                        .clip(RoundedCornerShape(16.dp))
                )
                if (selected) {
                    Box(
                        modifier = Modifier
                            .padding(5.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(palette.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = AlabasterCard,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) (if (palette.isDark) palette.highlight else palette.deepAccent) else palette.inkSecondary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SettingSection(
    title: String,
    content: @Composable () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = palette.deepAccent
        )
        content()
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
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
                uncheckedTrackColor = palette.surface
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
