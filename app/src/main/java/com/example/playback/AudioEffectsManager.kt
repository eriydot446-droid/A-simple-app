package com.example.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import com.example.data.EqBandInfo
import com.example.data.EqPreset
import com.example.data.RoomReverbPreset

/**
 * Safely manages Android Equalizer (presets + custom band levels), BassBoost, and
 * LoudnessEnhancer attached to ExoPlayer's audio session.
 * All calls degrade gracefully on devices/emulators that omit hardware audio effects.
 */
class AudioEffectsManager {
    private var sessionId: Int = 0
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var presetReverb: PresetReverb? = null

    private var currentPreset: EqPreset = EqPreset.FLAT
    private var customBandsMb: List<Int> = emptyList()
    private var bassStrength: Int = 0
    private var loudnessGainMb: Int = 0
    private var currentReverb: RoomReverbPreset = RoomReverbPreset.NONE

    fun attach(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == sessionId) return
        release()
        sessionId = audioSessionId
        runCatching {
            equalizer = Equalizer(0, audioSessionId).apply { enabled = true }
        }
        runCatching {
            bassBoost = BassBoost(0, audioSessionId).apply { enabled = false }
        }
        runCatching {
            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply { enabled = false }
        }
        runCatching {
            presetReverb = PresetReverb(0, audioSessionId).apply { enabled = false }
        }
        if (customBandsMb.isNotEmpty()) {
            applyCustomBands(customBandsMb)
        } else {
            applyPreset(currentPreset)
        }
        applyBassBoost(bassStrength)
        applyLoudnessGain(loudnessGainMb)
        applyReverbPreset(currentReverb)
    }

    fun getBandMetadata(): List<EqBandInfo> {
        val eq = equalizer
        if (eq != null) {
            return runCatching {
                val count = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minLv = range[0].toInt()
                val maxLv = range[1].toInt()
                (0 until count).map { b ->
                    val hz = (eq.getCenterFreq(b.toShort()) / 1000).coerceAtLeast(1)
                    val label = if (hz >= 1000) {
                        val khz = hz / 1000f
                        if (khz % 1f == 0f) "${khz.toInt()} kHz" else "%.1f kHz".format(khz)
                    } else {
                        "$hz Hz"
                    }
                    val level = if (b in customBandsMb.indices) customBandsMb[b] else eq.getBandLevel(b.toShort()).toInt()
                    EqBandInfo(index = b, label = label, levelMb = level.coerceIn(minLv, maxLv), minMb = minLv, maxMb = maxLv)
                }
            }.getOrDefault(defaultBandMetadata())
        }
        return defaultBandMetadata()
    }

    private fun defaultBandMetadata(): List<EqBandInfo> {
        val labels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
        return labels.mapIndexed { idx, label ->
            val level = if (idx in customBandsMb.indices) customBandsMb[idx] else presetLevelForFraction(
                frac = idx.toFloat() / (labels.size - 1).toFloat(),
                preset = currentPreset,
                minLv = -1500,
                maxLv = 1500
            )
            EqBandInfo(index = idx, label = label, levelMb = level, minMb = -1500, maxMb = 1500)
        }
    }

    fun applyPreset(preset: EqPreset) {
        currentPreset = preset
        customBandsMb = emptyList()
        val eq = equalizer ?: return
        runCatching {
            val bands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minLv = range[0].toInt()
            val maxLv = range[1].toInt()
            for (b in 0 until bands) {
                val frac = if (bands > 1) b.toFloat() / (bands - 1).toFloat() else 0.5f
                val level = presetLevelForFraction(frac, preset, minLv, maxLv)
                eq.setBandLevel(b.toShort(), level.toShort())
            }
            eq.enabled = preset != EqPreset.FLAT
        }
        if (bassStrength == 0) {
            runCatching {
                bassBoost?.let { bb ->
                    when (preset) {
                        EqPreset.DEEP_BASS -> {
                            bb.setStrength(580.toShort())
                            bb.enabled = true
                        }
                        EqPreset.WARM -> {
                            bb.setStrength(280.toShort())
                            bb.enabled = true
                        }
                        else -> {
                            bb.setStrength(0.toShort())
                            bb.enabled = false
                        }
                    }
                }
            }
        }
    }

    fun applyCustomBands(levelsMb: List<Int>) {
        customBandsMb = levelsMb
        val eq = equalizer ?: return
        runCatching {
            val bands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minLv = range[0].toInt()
            val maxLv = range[1].toInt()
            var anyNonZero = false
            for (b in 0 until bands) {
                val target = (levelsMb.getOrNull(b) ?: 0).coerceIn(minLv, maxLv)
                if (target != 0) anyNonZero = true
                eq.setBandLevel(b.toShort(), target.toShort())
            }
            eq.enabled = anyNonZero
        }
    }

    fun applyBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        bassStrength = clamped
        runCatching {
            bassBoost?.let { bb ->
                bb.setStrength(clamped.toShort())
                bb.enabled = clamped > 0
            }
        }
    }

    fun applyLoudnessGain(gainMb: Int) {
        val clamped = gainMb.coerceIn(0, 1000)
        loudnessGainMb = clamped
        runCatching {
            loudnessEnhancer?.let { le ->
                le.setTargetGain(clamped)
                le.enabled = clamped > 0
            }
        }
    }

    fun applyReverbPreset(preset: RoomReverbPreset) {
        currentReverb = preset
        val rv = presetReverb ?: return
        runCatching {
            when (preset) {
                RoomReverbPreset.NONE -> {
                    rv.preset = PresetReverb.PRESET_NONE
                    rv.enabled = false
                }
                RoomReverbPreset.SMALL_ROOM -> {
                    rv.preset = PresetReverb.PRESET_SMALLROOM
                    rv.enabled = true
                }
                RoomReverbPreset.MEDIUM_ROOM -> {
                    rv.preset = PresetReverb.PRESET_MEDIUMROOM
                    rv.enabled = true
                }
                RoomReverbPreset.LARGE_HALL -> {
                    rv.preset = PresetReverb.PRESET_LARGEHALL
                    rv.enabled = true
                }
                RoomReverbPreset.PLATE -> {
                    rv.preset = PresetReverb.PRESET_PLATE
                    rv.enabled = true
                }
            }
        }
    }

    private fun presetLevelForFraction(frac: Float, preset: EqPreset, minLv: Int, maxLv: Int): Int {
        val targetRatio = when (preset) {
            EqPreset.FLAT -> 0f
            EqPreset.WARM -> when {
                frac < 0.3f -> 0.42f
                frac < 0.65f -> 0.14f
                else -> -0.18f
            }
            EqPreset.ACOUSTIC -> when {
                frac < 0.25f -> 0.20f
                frac < 0.65f -> 0.26f
                else -> 0.34f
            }
            EqPreset.DEEP_BASS -> when {
                frac < 0.25f -> 0.72f
                frac < 0.5f -> 0.24f
                else -> 0.0f
            }
            EqPreset.VOCAL -> when {
                frac < 0.25f -> -0.18f
                frac < 0.7f -> 0.48f
                else -> 0.16f
            }
        }
        return if (targetRatio >= 0f) {
            (targetRatio * maxLv).toInt()
        } else {
            (-targetRatio * minLv).toInt()
        }.coerceIn(minLv, maxLv)
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudnessEnhancer?.release() }
        runCatching { presetReverb?.release() }
        equalizer = null
        bassBoost = null
        loudnessEnhancer = null
        presetReverb = null
        sessionId = 0
    }
}
