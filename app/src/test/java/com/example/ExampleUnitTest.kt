package com.example

import com.example.data.AppIconStyle
import com.example.data.AppThemeMode
import com.example.data.AudioQualityInfo
import com.example.data.EdgeLightIntensity
import com.example.data.EqPreset
import com.example.data.HomeSortMode
import com.example.data.LyricsParser
import com.example.data.MediaItemEntity
import com.example.data.MediaType
import com.example.data.MetadataExtractor
import com.example.data.PlayerSettingsEntity
import com.example.data.SmartPlaylistKind
import com.example.data.SubtitleSizeOption
import com.example.data.ThemeAccent
import com.example.playback.BassEnergyAnalyzer
import com.example.ui.HydrogenUiState
import com.example.ui.formatCountdown
import com.example.ui.formatDuration
import com.example.ui.theme.RoseGoldPrimary
import com.example.ui.theme.VioletPrimary
import com.example.ui.theme.buildHydrogenPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class ExampleUnitTest {

    @Test
    fun formatDuration_handlesSecondsMinutesAndHours() {
        assertEquals("0:00", formatDuration(0L))
        assertEquals("0:09", formatDuration(9_000L))
        assertEquals("3:45", formatDuration(225_000L))
        assertEquals("1:02:05", formatDuration(3_725_000L))
    }

    @Test
    fun formatCountdown_formatsMinutesAndSeconds() {
        assertEquals("0:00", formatCountdown(-5))
        assertEquals("0:09", formatCountdown(9))
        assertEquals("14:30", formatCountdown(870))
    }

    @Test
    fun cleanFileName_normalizesPathUnderscoresAndExtension() {
        assertEquals("Nocturne in E Flat", MetadataExtractor.cleanFileName("Nocturne_in_E_Flat.flac"))
        assertEquals("Golden Hour", MetadataExtractor.cleanFileName("primary:Music/Golden__Hour.mp3"))
        assertEquals("Untitled", MetadataExtractor.cleanFileName(".mp3"))
    }

    @Test
    fun mediaExtensionDetection_distinguishesAudioAndVideo() {
        assertTrue(MetadataExtractor.isVideoFileName("film.mp4"))
        assertTrue(MetadataExtractor.isVideoFileName("clip.MKV"))
        assertFalse(MetadataExtractor.isVideoFileName("song.flac"))
        assertTrue(MetadataExtractor.isAudioFileName("song.flac"))
        assertTrue(MetadataExtractor.isAudioFileName("track.m4a"))
        assertFalse(MetadataExtractor.isAudioFileName("clip.webm"))
    }

    @Test
    fun lyricsParser_parsesSyncedLrcAndFindsActiveLine() {
        val raw = """
            [ti:Morning]
            [00:12.50]Soft amber light
            [00:04.00]Awake before dawn
            [00:25.00]Champagne sky
        """.trimIndent()

        val lines = LyricsParser.parse(raw)
        assertEquals(3, lines.size)
        assertEquals("Awake before dawn", lines[0].text)
        assertEquals(4_000L, lines[0].timestampMs)
        assertEquals(12_500L, lines[1].timestampMs)
        assertEquals(-1, LyricsParser.activeLineIndex(lines, 1_000L))
        assertEquals(0, LyricsParser.activeLineIndex(lines, 6_000L))
        assertEquals(1, LyricsParser.activeLineIndex(lines, 12_400L))
        assertEquals(2, LyricsParser.activeLineIndex(lines, 30_000L))
    }

    @Test
    fun lyricsParser_parsesPlainTextAsUnsynced() {
        val raw = "First line\nSecond line\n"
        val lines = LyricsParser.parse(raw)
        assertEquals(2, lines.size)
        assertTrue(lines.first().timestampMs < 0L)
        assertEquals(-1, LyricsParser.activeLineIndex(lines, 5_000L))
    }

    @Test
    fun playerSettings_parsesEnumsAndExcludedFoldersSafely() {
        val settings = PlayerSettingsEntity(
            themeMode = "OBSIDIAN",
            edgeLightIntensity = "VIVID",
            eqPreset = "DEEP_BASS",
            homeSortMode = "TITLE",
            excludedFolders = "Recordings | WhatsApp Audio |",
            appIconStyle = "ELECTRIC_VIOLET",
            themeAccent = "ROSE_GOLD"
        )
        assertEquals(AppThemeMode.OBSIDIAN, settings.appThemeMode)
        assertEquals(EdgeLightIntensity.VIVID, settings.edgeIntensity)
        assertEquals(EqPreset.DEEP_BASS, settings.equalizerPreset)
        assertEquals(HomeSortMode.TITLE, settings.sortMode)
        assertEquals(AppIconStyle.ELECTRIC_VIOLET, settings.iconStyle)
        assertEquals(ThemeAccent.ROSE_GOLD, settings.accentTheme)
        assertEquals(setOf("Recordings", "WhatsApp Audio"), settings.excludedFolderSet)
    }

    @Test
    fun buildHydrogenPalette_appliesAccentTripletsForLightAndDark() {
        val roseLight = buildHydrogenPalette(isDark = false, accent = ThemeAccent.ROSE_GOLD)
        assertEquals(RoseGoldPrimary, roseLight.primary)
        assertEquals(ThemeAccent.ROSE_GOLD, roseLight.accent)
        assertFalse(roseLight.isDark)

        val violetDark = buildHydrogenPalette(isDark = true, accent = ThemeAccent.VIOLET)
        assertEquals(VioletPrimary, violetDark.deepAccent)
        assertEquals(ThemeAccent.VIOLET, violetDark.accent)
        assertTrue(violetDark.isDark)
    }

    @Test
    fun uiState_sortsAndLimitsHomeItems() {
        val a = MediaItemEntity(
            id = 1L,
            uri = "u1",
            mediaType = MediaType.AUDIO.name,
            title = "Zebra",
            artist = "A",
            album = "Al",
            durationMs = 1000L,
            addedAt = 100L
        )
        val b = MediaItemEntity(
            id = 2L,
            uri = "u2",
            mediaType = MediaType.AUDIO.name,
            title = "Amber",
            artist = "B",
            album = "Al",
            durationMs = 1000L,
            addedAt = 200L
        )
        val state = HydrogenUiState(
            allMedia = listOf(a, b),
            settings = PlayerSettingsEntity(homeSortMode = HomeSortMode.TITLE.name, homeLimitCount = 1)
        )
        assertEquals(listOf(b, a), state.sortedHomeMediaItems)
        assertEquals(listOf(b), state.homeMediaItems)
        assertEquals(listOf(b, a), state.copy(showAllHomeItems = true).homeMediaItems)
    }

    @Test
    fun bassEnergyAnalyzer_respondsMoreStronglyToBassThanHighFrequency() {
        val sampleRate = 44100
        val count = 1024
        val bassWave = FloatArray(count) { i ->
            0.5f * sin(2.0 * PI * 65.0 * i / sampleRate).toFloat()
        }
        val trebleWave = FloatArray(count) { i ->
            0.5f * sin(2.0 * PI * 6000.0 * i / sampleRate).toFloat()
        }

        val bassAnalyzer = BassEnergyAnalyzer(sampleRate)
        val bassEnergy = bassAnalyzer.processSamples(bassWave)

        val trebleAnalyzer = BassEnergyAnalyzer(sampleRate)
        val trebleEnergy = trebleAnalyzer.processSamples(trebleWave)

        assertTrue("Expected bass ($bassEnergy) > treble ($trebleEnergy)", bassEnergy > trebleEnergy * 3f)
        assertTrue("Energy should stay normalized", bassEnergy in 0f..1f)
    }

    @Test
    fun audioQualityInfo_formatsDisplayTextCleanly() {
        val flac = AudioQualityInfo(formatLabel = "FLAC", bitrateKbps = 2400, sampleRateHz = 96_000)
        assertEquals("FLAC · 96 kHz · 2400 kbps", flac.displayText)

        val aac = AudioQualityInfo(formatLabel = "AAC", bitrateKbps = 320, sampleRateHz = 44_100)
        assertEquals("AAC · 44.1 kHz · 320 kbps", aac.displayText)

        val minimal = AudioQualityInfo(formatLabel = "MP3")
        assertEquals("MP3", minimal.displayText)
    }

    @Test
    fun lyricsParser_appliesTimingOffsetToActiveLine() {
        val raw = "[00:05.00]Line A\n[00:10.00]Line B"
        val lines = LyricsParser.parse(raw)
        assertEquals(-1, LyricsParser.activeLineIndex(lines, 4_500L, offsetMs = 0L))
        assertEquals(0, LyricsParser.activeLineIndex(lines, 4_500L, offsetMs = 1_000L))
        assertEquals(0, LyricsParser.activeLineIndex(lines, 10_200L, offsetMs = -500L))
    }

    @Test
    fun playerSettings_parsesV4AudioAndVideoFields() {
        val settings = PlayerSettingsEntity(
            customEqBands = "200, 100, 0, -100, 300",
            lyricsTextSize = "LARGE",
            subtitleSize = "SMALL",
            skipSilenceEnabled = true,
            bassBoostStrength = 600,
            loudnessGainMb = 450,
            doubleTapSeekSec = 15,
            autoPlayNextVideo = false,
            backgroundVideoAudio = true,
            resumeVideoEnabled = false
        )
        assertEquals(listOf(200, 100, 0, -100, 300), settings.customEqBandLevels)
        assertEquals(SubtitleSizeOption.LARGE, settings.lyricsSizeOption)
        assertEquals(SubtitleSizeOption.SMALL, settings.subtitleSizeOption)
        assertTrue(settings.skipSilenceEnabled)
        assertEquals(600, settings.bassBoostStrength)
        assertEquals(450, settings.loudnessGainMb)
        assertEquals(15, settings.doubleTapSeekSec)
        assertFalse(settings.autoPlayNextVideo)
        assertTrue(settings.backgroundVideoAudio)
        assertFalse(settings.resumeVideoEnabled)
    }

    @Test
    fun uiState_homeSearchMatchesAudioAndVideoAcrossMetadata() {
        val song = MediaItemEntity(
            id = 1L,
            uri = "u1",
            mediaType = MediaType.AUDIO.name,
            title = "Nocturne",
            artist = "Chopin",
            album = "Late Piano",
            durationMs = 180_000L
        )
        val clip = MediaItemEntity(
            id = 2L,
            uri = "u2",
            mediaType = MediaType.VIDEO.name,
            title = "Sunset Drive",
            artist = "Camera",
            album = "Roadtrip",
            folderName = "Nocturne Clips",
            durationMs = 60_000L
        )
        val state = HydrogenUiState(
            allMedia = listOf(song, clip),
            homeSearchQuery = "nocturne"
        )
        assertEquals(listOf(song, clip), state.homeSearchResults)
        assertEquals(listOf(song), state.copy(homeSearchQuery = "chopin").homeSearchResults)
        assertEquals(listOf(clip), state.copy(homeSearchQuery = "roadtrip").homeSearchResults)
        assertTrue(state.copy(homeSearchQuery = "   ").homeSearchResults.isEmpty())
    }

    @Test
    fun uiState_smartPlaylistsFilterAndSortAccurately() {
        val t1 = MediaItemEntity(
            id = 1L,
            uri = "u1",
            mediaType = MediaType.AUDIO.name,
            title = "Track One",
            artist = "A",
            album = "Al",
            durationMs = 120_000L,
            addedAt = 100L,
            playCount = 2,
            isFavorite = false,
            lastPlayedAt = 500L
        )
        val t2 = MediaItemEntity(
            id = 2L,
            uri = "u2",
            mediaType = MediaType.AUDIO.name,
            title = "Track Two",
            artist = "B",
            album = "Al",
            durationMs = 120_000L,
            addedAt = 300L,
            playCount = 9,
            isFavorite = true,
            lastPlayedAt = 100L
        )
        val video = MediaItemEntity(
            id = 3L,
            uri = "u3",
            mediaType = MediaType.VIDEO.name,
            title = "Clip",
            artist = "Cam",
            album = "DCIM",
            durationMs = 45_000L,
            addedAt = 999L,
            playCount = 50,
            isFavorite = true,
            lastPlayedAt = 999L
        )
        val state = HydrogenUiState(allMedia = listOf(t1, t2, video))

        assertEquals(listOf(t2, t1), state.smartPlaylistTracks(SmartPlaylistKind.MOST_PLAYED))
        assertEquals(listOf(t2, t1), state.smartPlaylistTracks(SmartPlaylistKind.RECENTLY_ADDED))
        assertEquals(listOf(t2), state.smartPlaylistTracks(SmartPlaylistKind.FAVORITES))
        assertEquals(listOf(t1, t2), state.smartPlaylistTracks(SmartPlaylistKind.RECENTLY_PLAYED))
    }

    @Test
    fun playerSettings_defaultsAndPersistsSleepFadeOutSec() {
        assertEquals(20, PlayerSettingsEntity().sleepFadeOutSec)
        assertEquals(30, PlayerSettingsEntity(sleepFadeOutSec = 30).sleepFadeOutSec)
    }
}
