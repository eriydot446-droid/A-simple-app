package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MediaItemEntity
import com.example.studio.AudioExportFormat
import com.example.studio.CropAspectPreset
import com.example.studio.MediaStudioConfig
import com.example.studio.StudioExportState
import com.example.studio.StudioMath
import com.example.studio.StudioToolMode
import com.example.studio.VideoResolutionPreset
import com.example.ui.components.GlassCapsule
import com.example.ui.components.GlassCapsuleButton
import com.example.ui.components.MediaArtwork
import com.example.ui.components.SubtleTagChip
import com.example.ui.formatDuration
import com.example.ui.theme.AlabasterCard
import com.example.ui.theme.LocalHydrogenPalette
import com.example.ui.theme.TabularTimestampStyle
import kotlin.math.abs

/**
 * Calm luxury Studio Tools bottom sheet for non-destructive converting and editing:
 * - Audio: Trim & Edit (waveform range, ringtone 30s preset, fade-in/out, speed, pitch) & Convert (M4A/WAV)
 * - Video: Trim & Edit (range, rotate 90°, crop aspect, mute, speed), Convert (1080p/720p/480p MP4), & Extract Audio
 * Always saves a new copy into MediaStore without modifying the original file.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudioToolsSheet(
    item: MediaItemEntity,
    waveform: List<Float>,
    exportState: StudioExportState,
    onDismiss: () -> Unit,
    onExport: (MediaStudioConfig) -> Unit,
    onCancelExport: () -> Unit,
    onPlayExportedCopy: (StudioExportState.Success) -> Unit
) {
    val palette = LocalHydrogenPalette.current
    val haptic = LocalHapticFeedback.current
    val isVideo = item.isVideo
    val durationMs = item.durationMs.coerceAtLeast(1_000L)

    val availableModes = remember(isVideo) {
        if (isVideo) {
            listOf(StudioToolMode.TRIM_EDIT, StudioToolMode.CONVERT, StudioToolMode.EXTRACT_AUDIO)
        } else {
            listOf(StudioToolMode.TRIM_EDIT, StudioToolMode.CONVERT)
        }
    }

    var mode by remember(item.id) { mutableStateOf(StudioToolMode.TRIM_EDIT) }
    var startFrac by remember(item.id) { mutableFloatStateOf(0f) }
    var endFrac by remember(item.id) { mutableFloatStateOf(1f) }
    var audioFormat by remember(item.id) { mutableStateOf(AudioExportFormat.M4A) }
    var videoResolution by remember(item.id) { mutableStateOf(VideoResolutionPreset.ORIGINAL) }
    var rotationDegrees by remember(item.id) { mutableIntStateOf(0) }
    var cropAspect by remember(item.id) { mutableStateOf(CropAspectPreset.ORIGINAL) }
    var muteAudio by remember(item.id) { mutableStateOf(false) }
    var fadeInSec by remember(item.id) { mutableIntStateOf(0) }
    var fadeOutSec by remember(item.id) { mutableIntStateOf(0) }
    var speed by remember(item.id) { mutableFloatStateOf(1.0f) }
    var pitchSemitones by remember(item.id) { mutableIntStateOf(0) }

    val startMs = (startFrac * durationMs).toLong().coerceIn(0L, durationMs)
    val endMs = (endFrac * durationMs).toLong().coerceIn((startMs + 500L).coerceAtMost(durationMs), durationMs)
    val clipMs = (endMs - startMs).coerceAtLeast(0L)
    val isRunning = exportState is StudioExportState.Running

    val outputIsAudio = !isVideo || mode == StudioToolMode.EXTRACT_AUDIO

    ModalBottomSheet(
        onDismissRequest = { if (!isRunning) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 6.dp)
                .testTag("studio_tools_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    MediaArtwork(
                        artworkPath = item.artworkPath,
                        contentDescription = item.title,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(48.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Studio Tools",
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.ink
                        )
                        Text(
                            text = "${item.title} · ${formatDuration(durationMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = { if (isRunning) onCancelExport() else onDismiss() },
                    modifier = Modifier.testTag("studio_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = palette.inkMuted
                    )
                }
            }

            // Mode selector chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                availableModes.forEach { tab ->
                    SubtleTagChip(
                        label = tab.label,
                        selected = mode == tab,
                        onClick = {
                            if (!isRunning) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                mode = tab
                            }
                        },
                        testTag = "studio_mode_${tab.name.lowercase()}"
                    )
                }
            }

            // Export status feedback card
            when (exportState) {
                is StudioExportState.Running -> {
                    GlassCapsule(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        elevation = 4.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = exportState.statusLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.ink
                                )
                                Text(
                                    text = "${(exportState.progress * 100).toInt()}%",
                                    style = TabularTimestampStyle,
                                    color = palette.deepAccent
                                )
                            }
                            LinearProgressIndicator(
                                progress = { exportState.progress.coerceIn(0f, 1f) },
                                color = palette.primary,
                                trackColor = palette.mist,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                            TextButton(
                                onClick = onCancelExport,
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("studio_cancel_export_button")
                            ) {
                                Text("Cancel", color = palette.inkMuted)
                            }
                        }
                    }
                }

                is StudioExportState.Success -> {
                    GlassCapsule(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_success_banner"),
                        shape = RoundedCornerShape(22.dp),
                        elevation = 4.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = palette.deepAccent
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Saved new copy",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.ink
                                    )
                                    val sizeLabel = StudioMath.formatFileSize(exportState.sizeBytes)
                                    Text(
                                        text = if (sizeLabel.isNotBlank()) "${exportState.displayName} · $sizeLabel" else exportState.displayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlassCapsuleButton(
                                    onClick = { onPlayExportedCopy(exportState) },
                                    isPrimary = true,
                                    testTag = "studio_play_copy_button",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = AlabasterCard,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("Play Copy", color = AlabasterCard)
                                }
                                GlassCapsuleButton(
                                    onClick = onDismiss,
                                    isPrimary = false,
                                    testTag = "studio_done_button",
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Done", color = palette.ink)
                                }
                            }
                        }
                    }
                }

                is StudioExportState.Error -> {
                    Surface(
                        color = palette.mist.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = exportState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.ink,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                StudioExportState.Idle -> Unit
            }

            // Trim Range Section (always available across modes so user can clip while converting/extracting!)
            StudioSectionCard(title = "Trim Range") {
                if (!isVideo) {
                    TrimWaveformStrip(
                        waveform = waveform,
                        startFrac = startFrac,
                        endFrac = endFrac,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    )
                }
                RangeSlider(
                    value = startFrac..endFrac,
                    onValueChange = { range ->
                        if (!isRunning) {
                            val minGap = (500f / durationMs.toFloat()).coerceIn(0.01f, 0.25f)
                            val newStart = range.start.coerceIn(0f, 1f - minGap)
                            val newEnd = range.endInclusive.coerceIn(newStart + minGap, 1f)
                            startFrac = newStart
                            endFrac = newEnd
                        }
                    },
                    enabled = !isRunning,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.deepAccent,
                        activeTrackColor = palette.primary,
                        inactiveTrackColor = palette.mist
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_trim_slider")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${formatDuration(startMs)} – ${formatDuration(endMs)}",
                        style = TabularTimestampStyle,
                        color = palette.ink
                    )
                    Text(
                        text = "${formatDuration(clipMs)} clip",
                        style = TabularTimestampStyle,
                        color = palette.deepAccent
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SubtleTagChip(
                        label = "Full",
                        selected = startFrac < 0.01f && endFrac > 0.99f,
                        onClick = {
                            if (!isRunning) {
                                startFrac = 0f
                                endFrac = 1f
                            }
                        }
                    )
                    if (durationMs > 30_000L) {
                        val thirtyFrac = (30_000f / durationMs.toFloat()).coerceAtMost(1f)
                        SubtleTagChip(
                            label = if (!isVideo) "Ringtone 30s" else "First 30s",
                            selected = startFrac < 0.01f && abs(endFrac - thirtyFrac) < 0.02f,
                            onClick = {
                                if (!isRunning) {
                                    startFrac = 0f
                                    endFrac = thirtyFrac
                                }
                            },
                            testTag = "studio_preset_30s"
                        )
                    }
                    SubtleTagChip(
                        label = "First Half",
                        selected = startFrac < 0.01f && abs(endFrac - 0.5f) < 0.02f,
                        onClick = {
                            if (!isRunning) {
                                startFrac = 0f
                                endFrac = 0.5f
                            }
                        }
                    )
                    SubtleTagChip(
                        label = "Second Half",
                        selected = abs(startFrac - 0.5f) < 0.02f && endFrac > 0.99f,
                        onClick = {
                            if (!isRunning) {
                                startFrac = 0.5f
                                endFrac = 1f
                            }
                        }
                    )
                }
            }

            // Mode-specific Controls
            AnimatedContent(
                targetState = mode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "studio_mode_content"
            ) { activeMode ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when {
                        // AUDIO: Trim & Edit
                        !isVideo && activeMode == StudioToolMode.TRIM_EDIT -> {
                            StudioSectionCard(title = "Fade & Feel") {
                                Text(
                                    text = "Fade In",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0, 1, 2, 3, 5).forEach { sec ->
                                        SubtleTagChip(
                                            label = if (sec == 0) "Off" else "${sec}s",
                                            selected = fadeInSec == sec,
                                            onClick = { if (!isRunning) fadeInSec = sec },
                                            testTag = "studio_fade_in_$sec"
                                        )
                                    }
                                }
                                Text(
                                    text = "Fade Out",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0, 1, 2, 3, 5).forEach { sec ->
                                        SubtleTagChip(
                                            label = if (sec == 0) "Off" else "${sec}s",
                                            selected = fadeOutSec == sec,
                                            onClick = { if (!isRunning) fadeOutSec = sec },
                                            testTag = "studio_fade_out_$sec"
                                        )
                                    }
                                }
                                HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                Text(
                                    text = "Speed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                        SubtleTagChip(
                                            label = "${"%.2f".format(spd).trimEnd('0').trimEnd('.')}x",
                                            selected = abs(speed - spd) < 0.01f,
                                            onClick = { if (!isRunning) speed = spd }
                                        )
                                    }
                                }
                                Text(
                                    text = "Pitch",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(-4, -2, 0, 2, 4).forEach { st ->
                                        SubtleTagChip(
                                            label = when {
                                                st > 0 -> "+${st} st"
                                                st == 0 -> "Normal"
                                                else -> "$st st"
                                            },
                                            selected = pitchSemitones == st,
                                            onClick = { if (!isRunning) pitchSemitones = st }
                                        )
                                    }
                                }
                            }
                        }

                        // AUDIO: Convert OR VIDEO: Extract Audio
                        outputIsAudio -> {
                            StudioSectionCard(
                                title = if (activeMode == StudioToolMode.EXTRACT_AUDIO) "Extracted Audio Format" else "Output Format"
                            ) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    AudioExportFormat.entries.forEach { fmt ->
                                        SubtleTagChip(
                                            label = fmt.label,
                                            selected = audioFormat == fmt,
                                            onClick = { if (!isRunning) audioFormat = fmt },
                                            testTag = "studio_format_${fmt.name.lowercase()}"
                                        )
                                    }
                                }
                                Text(
                                    text = audioFormat.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                Text(
                                    text = "Fade In / Out",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0, 1, 2, 3).forEach { sec ->
                                        SubtleTagChip(
                                            label = if (sec == 0) "No Fade" else "${sec}s Edges",
                                            selected = fadeInSec == sec && fadeOutSec == sec,
                                            onClick = {
                                                if (!isRunning) {
                                                    fadeInSec = sec
                                                    fadeOutSec = sec
                                                }
                                            }
                                        )
                                    }
                                }
                                Text(
                                    text = "Saves directly to Music/Hydrogen as a new audio track.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.deepAccent
                                )
                            }
                        }

                        // VIDEO: Trim & Edit
                        activeMode == StudioToolMode.TRIM_EDIT -> {
                            StudioSectionCard(title = "Frame & Orientation") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "Rotation",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.ink
                                        )
                                        Text(
                                            text = if (rotationDegrees == 0) "Original orientation" else "Rotated $rotationDegrees° clockwise",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.inkMuted
                                        )
                                    }
                                    GlassCapsuleButton(
                                        onClick = {
                                            if (!isRunning) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                rotationDegrees = (rotationDegrees + 90) % 360
                                            }
                                        },
                                        isPrimary = false,
                                        testTag = "studio_rotate_button"
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                                            contentDescription = "Rotate 90 degrees",
                                            tint = palette.deepAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text("${rotationDegrees}°", color = palette.ink)
                                    }
                                }
                                HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                Text(
                                    text = "Crop Aspect Ratio",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CropAspectPreset.entries.forEach { preset ->
                                        SubtleTagChip(
                                            label = preset.label,
                                            selected = cropAspect == preset,
                                            onClick = { if (!isRunning) cropAspect = preset },
                                            testTag = "studio_crop_${preset.name.lowercase()}"
                                        )
                                    }
                                }
                            }

                            StudioSectionCard(title = "Audio & Speed") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (muteAudio) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                            contentDescription = null,
                                            tint = if (muteAudio) palette.inkMuted else palette.deepAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Mute video audio",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = palette.ink
                                            )
                                            Text(
                                                text = if (muteAudio) "Exported clip will be silent" else "Keep original sound",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.inkMuted
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = muteAudio,
                                        onCheckedChange = { if (!isRunning) muteAudio = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = AlabasterCard,
                                            checkedTrackColor = palette.primary,
                                            uncheckedThumbColor = palette.inkMuted,
                                            uncheckedTrackColor = palette.mist
                                        ),
                                        modifier = Modifier.testTag("studio_mute_switch")
                                    )
                                }
                                HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                Text(
                                    text = "Playback Speed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                        SubtleTagChip(
                                            label = "${"%.2f".format(spd).trimEnd('0').trimEnd('.')}x",
                                            selected = abs(speed - spd) < 0.01f,
                                            onClick = { if (!isRunning) speed = spd }
                                        )
                                    }
                                }
                            }
                        }

                        // VIDEO: Convert / Compress MP4
                        else -> {
                            StudioSectionCard(title = "MP4 Resolution & Size") {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    VideoResolutionPreset.entries.forEach { preset ->
                                        SubtleTagChip(
                                            label = preset.label,
                                            selected = videoResolution == preset,
                                            onClick = { if (!isRunning) videoResolution = preset },
                                            testTag = "studio_res_${preset.name.lowercase()}"
                                        )
                                    }
                                }
                                Text(
                                    text = videoResolution.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted
                                )
                                HorizontalDivider(color = palette.divider.copy(alpha = 0.45f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Remove audio track",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.ink
                                    )
                                    Switch(
                                        checked = muteAudio,
                                        onCheckedChange = { if (!isRunning) muteAudio = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = AlabasterCard,
                                            checkedTrackColor = palette.primary,
                                            uncheckedThumbColor = palette.inkMuted,
                                            uncheckedTrackColor = palette.mist
                                        )
                                    )
                                }
                                Text(
                                    text = "Exports an H.264/AAC MP4 copy to Movies/Hydrogen.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.deepAccent
                                )
                            }
                        }
                    }
                }
            }

            // Primary Export Action
            val ctaLabel = when (mode) {
                StudioToolMode.TRIM_EDIT -> "Save Edited Copy"
                StudioToolMode.CONVERT -> if (outputIsAudio) "Convert to ${audioFormat.extension.uppercase()}" else "Export ${videoResolution.label} MP4"
                StudioToolMode.EXTRACT_AUDIO -> "Extract ${audioFormat.extension.uppercase()} Audio"
            }
            val ctaIcon = when (mode) {
                StudioToolMode.TRIM_EDIT -> Icons.Rounded.ContentCut
                StudioToolMode.CONVERT -> Icons.Rounded.Transform
                StudioToolMode.EXTRACT_AUDIO -> Icons.Rounded.Audiotrack
            }

            GlassCapsuleButton(
                onClick = {
                    if (!isRunning) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onExport(
                            MediaStudioConfig(
                                mode = mode,
                                startMs = startMs,
                                endMs = endMs,
                                audioFormat = audioFormat,
                                videoResolution = videoResolution,
                                rotationDegrees = rotationDegrees,
                                cropAspect = cropAspect,
                                muteAudio = muteAudio,
                                fadeInSec = fadeInSec,
                                fadeOutSec = fadeOutSec,
                                speed = speed,
                                pitchSemitones = pitchSemitones
                            )
                        )
                    }
                },
                isPrimary = true,
                testTag = "studio_export_button",
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = ctaIcon,
                    contentDescription = null,
                    tint = AlabasterCard,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isRunning) "Exporting…" else ctaLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = AlabasterCard
                )
            }

            Text(
                text = "Your original file is never modified.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 10.dp)
            )
        }
    }
}

@Composable
private fun StudioSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val palette = LocalHydrogenPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(palette.card)
            .border(1.dp, palette.divider.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = palette.deepAccent
        )
        content()
    }
}

@Composable
private fun TrimWaveformStrip(
    waveform: List<Float>,
    startFrac: Float,
    endFrac: Float,
    modifier: Modifier = Modifier
) {
    val palette = LocalHydrogenPalette.current
    val bars = remember(waveform) {
        if (waveform.isNotEmpty()) {
            waveform
        } else {
            // Calm neutral placeholder cadence while the real audio envelope loads
            List(48) { idx ->
                val phase = idx / 47f
                0.28f + 0.34f * kotlin.math.sin(phase * Math.PI).toFloat()
            }
        }
    }

    Canvas(modifier = modifier) {
        if (size.width <= 1f || size.height <= 1f || bars.isEmpty()) return@Canvas
        val barSpacing = size.width / bars.size.toFloat()
        val barW = (barSpacing * 0.58f).coerceAtLeast(2f)
        val cy = size.height / 2f

        bars.forEachIndexed { idx, amp ->
            val xFrac = (idx + 0.5f) / bars.size.toFloat()
            val inside = xFrac in startFrac..endFrac
            val barH = (size.height * 0.88f * amp.coerceIn(0.12f, 1f)).coerceAtLeast(4f)
            val color = if (inside) palette.primary else palette.divider.copy(alpha = 0.55f)
            drawRoundRect(
                color = color,
                topLeft = Offset(idx * barSpacing + (barSpacing - barW) / 2f, cy - barH / 2f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}
