package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.EqPreset
import com.example.data.SubtitleSizeOption
import com.example.ui.HydrogenUiState
import com.example.ui.components.GlassCapsule
import com.example.ui.components.SubtleTagChip
import com.example.ui.theme.LocalHydrogenPalette
import androidx.compose.material.icons.rounded.Share
import com.example.data.RoomReverbPreset
import com.example.ui.theme.TabularTimestampStyle
import kotlin.math.roundToInt

/**
 * Interactive 5-band Equalizer, independent Bass Boost, Loudness Enhancer (+10 dB),
 * and Skip Silence control sheet.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AudioEqualizerSheet(
    state: HydrogenUiState,
    onDismiss: () -> Unit,
    onSetPreset: (EqPreset) -> Unit,
    onSetBandLevel: (Int, Int) -> Unit,
    onSetBassBoost: (Int) -> Unit,
    onSetLoudnessGain: (Int) -> Unit,
    onToggleSkipSilence: () -> Unit,
    onSetReverbPreset: (RoomReverbPreset) -> Unit = {},
    onSetAudioBalance: (Float) -> Unit = {}
) {
    val palette = LocalHydrogenPalette.current
    val settings = state.settings
    val sliderColors = SliderDefaults.colors(
        thumbColor = palette.primary,
        activeTrackColor = palette.primary,
        inactiveTrackColor = palette.divider
    )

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
                .testTag("eq_advanced_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Sound Studio",
                        style = MaterialTheme.typography.headlineLarge,
                        color = palette.ink
                    )
                    Text(
                        text = "Fine-tune frequencies, bass, and loudness.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted
                    )
                }
                TextButton(onClick = { onSetPreset(EqPreset.FLAT) }) {
                    Text("Reset", color = palette.deepAccent)
                }
            }

            // Presets
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val usingCustom = settings.customEqBands.isNotBlank()
                EqPreset.entries.forEach { preset ->
                    SubtleTagChip(
                        label = preset.label,
                        selected = !usingCustom && settings.equalizerPreset == preset,
                        onClick = { onSetPreset(preset) },
                        testTag = "studio_eq_${preset.name.lowercase()}"
                    )
                }
            }

            // Custom Band Sliders
            if (state.eqBands.isNotEmpty()) {
                GlassCapsule(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    elevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.eqBands.forEach { band ->
                            val db = band.levelMb / 100f
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = band.label,
                                    style = TabularTimestampStyle,
                                    color = palette.inkSecondary,
                                    modifier = Modifier.fillMaxWidth(0.20f)
                                )
                                Slider(
                                    value = band.levelMb.toFloat(),
                                    onValueChange = { onSetBandLevel(band.index, it.roundToInt()) },
                                    valueRange = band.minMb.toFloat()..band.maxMb.toFloat(),
                                    colors = sliderColors,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "%+.0f dB".format(db),
                                    style = TabularTimestampStyle,
                                    color = palette.deepAccent,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.fillMaxWidth(0.18f)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = palette.divider.copy(alpha = 0.6f))

            // Bass Boost Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "BASS BOOST",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.deepAccent
                    )
                    Text(
                        text = "${(settings.bassBoostStrength / 10)}%",
                        style = TabularTimestampStyle,
                        color = palette.inkSecondary
                    )
                }
                Slider(
                    value = settings.bassBoostStrength.toFloat(),
                    onValueChange = { onSetBassBoost(it.roundToInt()) },
                    valueRange = 0f..1000f,
                    colors = sliderColors,
                    modifier = Modifier.testTag("studio_bass_slider")
                )
            }

            // Loudness Enhancer Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "LOUDNESS BOOST",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.deepAccent
                    )
                    Text(
                        text = "+%.1f dB".format(settings.loudnessGainMb / 100f),
                        style = TabularTimestampStyle,
                        color = palette.inkSecondary
                    )
                }
                Slider(
                    value = settings.loudnessGainMb.toFloat(),
                    onValueChange = { onSetLoudnessGain(it.roundToInt()) },
                    valueRange = 0f..1000f,
                    colors = sliderColors,
                    modifier = Modifier.testTag("studio_loudness_slider")
                )
            }

            // Room Ambience (PresetReverb)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ROOM AMBIENCE",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.deepAccent
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RoomReverbPreset.entries.forEach { preset ->
                        SubtleTagChip(
                            label = preset.label,
                            selected = settings.reverbPresetEnum == preset,
                            onClick = { onSetReverbPreset(preset) },
                            testTag = "studio_reverb_${preset.name.lowercase()}"
                        )
                    }
                }
            }

            // Stereo L / R Balance Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val balLabel = when {
                    kotlin.math.abs(settings.audioBalance) < 0.04f -> "Center"
                    settings.audioBalance < 0f -> "L ${(kotlin.math.abs(settings.audioBalance) * 100).roundToInt()}%"
                    else -> "R ${(settings.audioBalance * 100).roundToInt()}%"
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "STEREO BALANCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.deepAccent
                    )
                    Text(
                        text = balLabel,
                        style = TabularTimestampStyle,
                        color = palette.inkSecondary
                    )
                }
                Slider(
                    value = settings.audioBalance,
                    onValueChange = { onSetAudioBalance(it) },
                    valueRange = -1f..1f,
                    colors = sliderColors,
                    modifier = Modifier.testTag("studio_balance_slider")
                )
            }

            HorizontalDivider(color = palette.divider.copy(alpha = 0.6f))

            // Skip Silence
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Skip Silence",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.ink
                    )
                    Text(
                        text = "Ideal for podcasts, lectures, and voice notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted
                    )
                }
                Switch(
                    checked = settings.skipSilenceEnabled,
                    onCheckedChange = { onToggleSkipSilence() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.background,
                        checkedTrackColor = palette.primary,
                        uncheckedThumbColor = palette.inkMuted,
                        uncheckedTrackColor = palette.surface
                    ),
                    modifier = Modifier.testTag("studio_skip_silence_switch")
                )
            }
        }
    }
}

/**
 * Full-screen synced lyrics sheet with tap-to-seek, timing offset adjustment, and font size toggle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenLyricsSheet(
    state: HydrogenUiState,
    onDismiss: () -> Unit,
    onSeek: (Long) -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onSetTextSize: (SubtitleSizeOption) -> Unit,
    onPickLrcFile: () -> Unit,
    onShareLyricCard: (String) -> Unit = {}
) {
    val palette = LocalHydrogenPalette.current
    val listState = rememberLazyListState()
    val activeIdx = state.activeLyricIndex
    val textSize = state.settings.lyricsSizeOption

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0) {
            listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0))
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(600.dp)
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .testTag("full_lyrics_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.activeMedia?.title ?: "Lyrics",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.ink,
                        maxLines = 1
                    )
                    Text(
                        text = state.activeMedia?.artist.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted
                    )
                }
                TextButton(onClick = onPickLrcFile) {
                    Text("Load .lrc", color = palette.deepAccent)
                }
            }

            // Text size + timing sync controls
            GlassCapsule(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                elevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onAdjustOffset(-500L) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Delay lyrics", tint = palette.ink)
                        }
                        Text(
                            text = if (state.settings.lyricsOffsetMs == 0L) "Sync 0.0s"
                            else "Sync %+.1fs".format(state.settings.lyricsOffsetMs / 1000f),
                            style = TabularTimestampStyle,
                            color = palette.deepAccent
                        )
                        IconButton(onClick = { onAdjustOffset(500L) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Advance lyrics", tint = palette.ink)
                        }
                        if (state.settings.lyricsOffsetMs != 0L) {
                            IconButton(onClick = onResetOffset) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset lyrics sync", tint = palette.inkMuted)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        SubtitleSizeOption.entries.forEach { opt ->
                            val short = opt.label.first().toString()
                            TextButton(
                                onClick = { onSetTextSize(opt) },
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = short,
                                    color = if (textSize == opt) palette.deepAccent else palette.inkMuted
                                )
                            }
                        }
                    }
                }
            }

            if (state.lyrics.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = null,
                            tint = palette.deepAccent,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No lyrics loaded for this track.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.inkMuted
                        )
                        Text(
                            text = "Embedded ID3 lyrics and matching .lrc files are read automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(state.lyrics, key = { idx, line -> "fl_${idx}_${line.timestampMs}" }) { idx, line ->
                        val isActive = idx == activeIdx
                        val nextTs = state.lyrics.getOrNull(idx + 1)?.timestampMs ?: (line.timestampMs + 4000L)
                        val spanMs = (nextTs - line.timestampMs).coerceAtLeast(800L)
                        val effPos = state.positionMs - state.settings.lyricsOffsetMs
                        val lineProgress = if (isActive && line.timestampMs >= 0L) {
                            ((effPos - line.timestampMs).toFloat() / spanMs.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = line.timestampMs >= 0L) { onSeek(line.timestampMs) }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            com.example.ui.components.KaraokeLyricLine(
                                text = line.text,
                                isActive = isActive,
                                distanceFromActive = if (activeIdx >= 0) kotlin.math.abs(idx - activeIdx) else 1,
                                progress = lineProgress,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontSize = (if (isActive) textSize.sp + 3f else textSize.sp).sp,
                                    lineHeight = (if (isActive) textSize.sp + 11f else textSize.sp + 8f).sp
                                ),
                                activeColor = palette.deepAccent,
                                highlightColor = palette.primary,
                                inactiveColor = palette.inkMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                            if (line.text.isNotBlank()) {
                                IconButton(
                                    onClick = { onShareLyricCard(line.text) },
                                    modifier = Modifier.testTag("share_lyric_line_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = "Share lyric card",
                                        tint = if (isActive) palette.deepAccent else palette.inkMuted.copy(alpha = 0.55f),
                                        modifier = Modifier.size(18.dp)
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
