package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.MediaItemEntity
import com.example.data.MediaType
import com.example.studio.CropAspectPreset
import com.example.studio.StudioExportState
import com.example.studio.StudioMath
import com.example.ui.screens.StudioToolsSheet
import com.example.ui.theme.HydrogenTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StudioToolsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun studioMath_computeCropBounds_handlesLandscapePortraitAndRotation() {
        // 1920x1080 already 16:9 -> null
        assertNull(StudioMath.computeCropBounds(1920, 1080, 0, CropAspectPreset.LANDSCAPE_16_9))

        // 1920x1080 cropped to 1:1 -> trims left/right symmetrically
        val square = StudioMath.computeCropBounds(1920, 1080, 0, CropAspectPreset.SQUARE_1_1)
        assertNotNull(square)
        assertEquals(-1f, square!!.bottom, 0.001f)
        assertEquals(1f, square.top, 0.001f)
        assertTrue(square.left > -1f && square.left < 0f)
        assertEquals(-square.left, square.right, 0.001f)

        // 1920x1080 rotated 90° becomes portrait 1080x1920 -> already 9:16
        assertNull(StudioMath.computeCropBounds(1920, 1080, 90, CropAspectPreset.PORTRAIT_9_16))
    }

    @Test
    fun studioMath_computeFadeGain_rampsSmoothlyAtEdges() {
        assertEquals(0f, StudioMath.computeFadeGain(0.0, 10_000.0, 2_000.0, 2_000.0), 0.001f)
        assertEquals(0.5f, StudioMath.computeFadeGain(1_000.0, 10_000.0, 2_000.0, 2_000.0), 0.001f)
        assertEquals(1f, StudioMath.computeFadeGain(5_000.0, 10_000.0, 2_000.0, 2_000.0), 0.001f)
        assertEquals(0.5f, StudioMath.computeFadeGain(9_000.0, 10_000.0, 2_000.0, 2_000.0), 0.001f)
        assertEquals(0f, StudioMath.computeFadeGain(10_000.0, 10_000.0, 2_000.0, 2_000.0), 0.001f)
    }

    @Test
    fun studioMath_buildWavHeader_producesValid44ByteRiffHeader() {
        val header = StudioMath.buildWavHeader(
            pcmDataSizeBytes = 1000L,
            sampleRate = 44_100,
            channelCount = 2,
            bitsPerSample = 16
        )
        assertEquals(44, header.size)
        assertEquals("RIFF", String(header.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("WAVE", String(header.copyOfRange(8, 12), Charsets.US_ASCII))
        assertEquals("fmt ", String(header.copyOfRange(12, 16), Charsets.US_ASCII))
        assertEquals("data", String(header.copyOfRange(36, 40), Charsets.US_ASCII))
    }

    @Test
    fun studioMath_buildExportFileName_sanitizesAndAppendsSuffix() {
        val name = StudioMath.buildExportFileName("My Song: Live!", "clip", "m4a")
        assertEquals("My_Song_Live_clip.m4a", name)
        assertTrue(abs(StudioMath.semitonesToPitchMultiplier(12) - 2.0f) < 0.01f)
    }

    @Test
    fun studioToolsSheet_audioMode_rendersTrimAndConvertModes() {
        val audio = MediaItemEntity(
            id = 1L,
            uri = "content://media/external/audio/media/1",
            mediaType = MediaType.AUDIO.name,
            title = "Clair de Lune",
            artist = "Debussy",
            album = "Suite",
            durationMs = 180_000L,
            folderName = "Music"
        )
        composeRule.setContent {
            HydrogenTheme {
                StudioToolsSheet(
                    item = audio,
                    waveform = listOf(0.2f, 0.6f, 0.9f, 0.4f),
                    exportState = StudioExportState.Idle,
                    onDismiss = {},
                    onExport = {},
                    onCancelExport = {},
                    onPlayExportedCopy = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_tools_sheet").assertExists()
        composeRule.onNodeWithTag("studio_preset_30s").assertExists()
        composeRule.onNodeWithTag("studio_mode_convert").performClick()
        composeRule.onNodeWithTag("studio_format_wav").assertExists()
        composeRule.onNodeWithTag("studio_mode_extract_audio").assertDoesNotExist()
    }

    @Test
    fun studioToolsSheet_videoMode_rendersEditConvertAndExtractAudio() {
        val video = MediaItemEntity(
            id = 2L,
            uri = "content://media/external/video/media/2",
            mediaType = MediaType.VIDEO.name,
            title = "Morning Light",
            artist = "Camera",
            album = "Hydrogen Cinema",
            durationMs = 60_000L,
            folderName = "DCIM"
        )
        composeRule.setContent {
            HydrogenTheme {
                StudioToolsSheet(
                    item = video,
                    waveform = emptyList(),
                    exportState = StudioExportState.Idle,
                    onDismiss = {},
                    onExport = {},
                    onCancelExport = {},
                    onPlayExportedCopy = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("studio_rotate_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("90°", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithTag("studio_mode_convert").performScrollTo().performClick()
        composeRule.onNodeWithTag("studio_res_p720").assertExists()
        composeRule.onNodeWithTag("studio_mode_extract_audio").performScrollTo().performClick()
        composeRule.onNodeWithTag("studio_format_m4a").assertExists()
    }
}
