package com.example

import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.example.data.AppIconStyle
import com.example.data.AppThemeMode
import com.example.data.HydrogenTab
import com.example.data.MediaItemEntity
import com.example.data.MediaType
import com.example.data.ThemeAccent
import com.example.ui.HydrogenUiState
import com.example.ui.components.MagneticDock
import com.example.ui.components.OpeningAnimationOverlay
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.VideoScreen
import com.example.ui.theme.HydrogenTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MainActivityLaunchTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleAudio = MediaItemEntity(
        id = 1L,
        uri = "content://media/external/audio/media/1",
        mediaType = MediaType.AUDIO.name,
        title = "Clair de Lune",
        artist = "Claude Debussy",
        album = "Suite bergamasque",
        durationMs = 302_000L,
        folderName = "Classical"
    )

    private val sampleVideo = MediaItemEntity(
        id = 2L,
        uri = "content://media/external/video/media/2",
        mediaType = MediaType.VIDEO.name,
        title = "Morning Light",
        artist = "Camera",
        album = "Hydrogen Cinema",
        durationMs = 45_000L,
        folderName = "DCIM"
    )

    @Test
    fun openingOverlay_rendersHydrogenWordmark() {
        composeRule.setContent {
            HydrogenTheme {
                OpeningAnimationOverlay(onFinished = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Hydrogen").assertExists()
    }

    @Test
    fun openingOverlay_rendersIvoryAndVioletVariants() {
        composeRule.setContent {
            HydrogenTheme(themeMode = AppThemeMode.OBSIDIAN, themeAccent = ThemeAccent.VIOLET) {
                OpeningAnimationOverlay(
                    onFinished = {},
                    iconStyle = AppIconStyle.ELECTRIC_VIOLET
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Hydrogen").assertExists()
    }

    @Test
    fun homeScreen_rendersDiscoveredAudioAndVideo_inObsidianTheme() {
        val state = HydrogenUiState(
            hasPlayedOpening = true,
            hasAudioPermission = true,
            hasVideoPermission = true,
            hasCompletedInitialScan = true,
            allMedia = listOf(sampleAudio, sampleVideo)
        )
        composeRule.setContent {
            HydrogenTheme(themeMode = AppThemeMode.OBSIDIAN) {
                HomeScreen(
                    state = state,
                    onRequestPermissions = {},
                    onOpenSettings = {},
                    onOpenAppPreferences = {},
                    onOpenSleepTools = {},
                    onRescan = {},
                    onSelectTab = {},
                    onPlayMedia = {},
                    onTogglePlayPause = {},
                    onToggleShowAll = {},
                    permissionPermanentlyDenied = false,
                    contentBottomPadding = 114.dp
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_search_input").assertExists()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Clair de Lune"))
        composeRule.onNodeWithText("Clair de Lune").assertExists()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Morning Light"))
        composeRule.onNodeWithText("Morning Light").assertExists()
    }

    @Test
    fun musicScreen_rendersCleanlyWithToolsCapsule() {
        val state = HydrogenUiState(
            currentTab = HydrogenTab.MUSIC,
            hasPlayedOpening = true,
            hasAudioPermission = true,
            hasVideoPermission = true,
            allMedia = listOf(sampleAudio, sampleVideo)
        )
        composeRule.setContent {
            HydrogenTheme {
                MusicScreen(
                    state = state,
                    onRequestPermissions = {},
                    onRescan = {},
                    onPlayMedia = { _, _ -> },
                    onPlayNext = {},
                    onTogglePlayPause = {},
                    onSeek = {},
                    onSkipNext = {},
                    onSkipPrevious = {},
                    onToggleShuffle = {},
                    onCycleRepeat = {},
                    onToggleFavorite = {},
                    onToggleEdgeLighting = {},
                    onSetMusicSpeed = {},
                    onSetSleepTimer = {},
                    onSetEqPreset = {},
                    onSetBandLevel = { _, _ -> },
                    onSetBassBoost = {},
                    onSetLoudnessGain = {},
                    onToggleSkipSilence = {},
                    onToggleLyricsInline = {},
                    onAdjustLyricsOffset = {},
                    onResetLyricsOffset = {},
                    onSetLyricsTextSize = {},
                    onPickLrcFile = {},
                    onToggleAbLoop = {},
                    onClearAbLoop = {},
                    onMoveQueueItem = { _, _ -> },
                    onRemoveFromQueue = {},
                    onClearQueue = {},
                    onSaveQueueAsPlaylist = {},
                    onSearchChange = {},
                    onBrowseModeChange = {},
                    onSelectGroup = {},
                    onSelectPlaylist = {},
                    onCreatePlaylist = {},
                    onRenamePlaylist = { _, _ -> },
                    onDeletePlaylist = {},
                    onAddTrackToPlaylist = { _, _ -> },
                    onRemoveTrackFromPlaylist = { _, _ -> },
                    onRemoveItem = {},
                    onShowLibrarySheet = {},
                    onShowQueueSheet = {},
                    onShowEqSheet = {},
                    onShowFullLyricsSheet = {},
                    onOpenSettings = {},
                    contentBottomPadding = 114.dp
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Clair de Lune").assertExists()
        composeRule.onNodeWithText("Lyrics").assertExists()
        composeRule.onNodeWithTag("music_ab_loop_button").assertExists()
    }

    @Test
    fun videoLibrary_and_magneticDock_renderCleanly() {
        val state = HydrogenUiState(
            currentTab = HydrogenTab.VIDEO,
            hasPlayedOpening = true,
            hasAudioPermission = true,
            hasVideoPermission = true,
            allMedia = listOf(sampleAudio, sampleVideo)
        )
        composeRule.setContent {
            HydrogenTheme {
                VideoScreen(
                    state = state,
                    player = null,
                    onRequestPermissions = {},
                    onRescan = {},
                    onPlayVideo = { _, _ -> },
                    onTogglePlayPause = {},
                    onSeek = {},
                    onSeekBy = {},
                    onToggleFavorite = {},
                    onToggleEdgeLighting = {},
                    onToggleAspectMode = {},
                    onSetFullscreen = {},
                    onEnterPip = {},
                    onCycleVideoSpeed = {},
                    onShowTracksSheet = {},
                    onSelectTrack = {},
                    onDisableSubtitles = {},
                    onPickSubtitleFile = {},
                    onCloseVideo = {},
                    onSearchChange = {},
                    onBrowseModeChange = {},
                    onSelectFolder = {},
                    onRemoveItem = {},
                    contentBottomPadding = 114.dp
                )
                MagneticDock(selectedTab = HydrogenTab.HOME, onSelectTab = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Morning Light").assertExists()
        composeRule.onNodeWithText("Folders").assertExists()
    }

    @Test
    fun settingsSheet_rendersThemeAccentAppIconAndEqualizerSections() {
        val state = HydrogenUiState(
            hasPlayedOpening = true,
            availableFolders = listOf("Classical", "DCIM"),
            showSettingsSheet = true
        )
        composeRule.setContent {
            HydrogenTheme(themeMode = AppThemeMode.IVORY) {
                SettingsSheet(
                    state = state,
                    onDismiss = {},
                    onSetThemeMode = {},
                    onSetThemeAccent = {},
                    onSetAppIconStyle = {},
                    onReplayOpening = {},
                    onToggleEdgeLighting = {},
                    onSetEdgeLightIntensity = {},
                    onSetEqPreset = {},
                    onSetHomeSortMode = {},
                    onSetHomeLimitCount = {},
                    onSetMinAudioDurationMs = {},
                    onToggleExcludedFolder = {},
                    onSetCrossfadeMs = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Settings").assertExists()
        composeRule.onNodeWithTag("theme_chip_obsidian").assertExists()
        composeRule.onNodeWithTag("accent_chip_rose_gold").assertExists()
        composeRule.onNodeWithTag("app_icon_option_electric_violet").assertExists()
        composeRule.onNodeWithTag("replay_opening_button").assertExists()
        composeRule.onNodeWithTag("double_tap_seek_15").assertExists()
        composeRule.onNodeWithTag("settings_skip_silence_switch").assertExists()
        composeRule.onNodeWithTag("settings_sleep_fade_20").assertExists()
        composeRule.onNodeWithText("Deep Bass").assertExists()
    }
}
