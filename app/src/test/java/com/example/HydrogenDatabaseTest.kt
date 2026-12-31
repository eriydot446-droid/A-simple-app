package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.HydrogenDatabase
import com.example.data.MediaItemEntity
import com.example.data.MediaType
import com.example.data.PlayerSettingsEntity
import com.example.data.PlaylistEntity
import com.example.data.PlaylistTrackCrossRef
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class HydrogenDatabaseTest {

    private lateinit var database: HydrogenDatabase

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            HydrogenDatabase::class.java
        ).allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun metadataUpdate_preservesFavoriteAndResumePosition() = runTest {
        val mediaDao = database.mediaDao()
        val id = mediaDao.insert(
            MediaItemEntity(
                uri = "content://media/external/audio/media/42",
                mediaType = MediaType.AUDIO.name,
                title = "Old Title",
                artist = "Artist",
                album = "Album",
                durationMs = 200_000L,
                folderName = "Music"
            )
        )
        mediaDao.updateFavorite(id, true)
        mediaDao.updatePlaybackProgress(id, 48_000L, 1_700_000_000L)

        mediaDao.updateMetadata(
            id = id,
            title = "Updated Title",
            artist = "Artist",
            album = "Deluxe Album",
            durationMs = 205_000L,
            artworkPath = "/cache/art.jpg",
            sizeBytes = 5_000_000L,
            folderName = "HiRes",
            relativePath = "Music/HiRes/"
        )

        val updated = mediaDao.getById(id)
        assertNotNull(updated)
        assertEquals("Updated Title", updated?.title)
        assertEquals("HiRes", updated?.folderName)
        assertTrue(updated?.isFavorite == true)
        assertEquals(48_000L, updated?.lastPositionMs)
    }

    @Test
    fun playlists_addAndCascadeDeleteTrackCrossRefs() = runTest {
        val mediaDao = database.mediaDao()
        val playlistDao = database.playlistDao()

        val trackId = mediaDao.insert(
            MediaItemEntity(
                uri = "content://media/external/audio/media/99",
                mediaType = MediaType.AUDIO.name,
                title = "Gymnopedie",
                artist = "Erik Satie",
                album = "Piano Works",
                durationMs = 190_000L
            )
        )
        val plId = playlistDao.insertPlaylist(PlaylistEntity(name = "Evening Calm"))
        playlistDao.addTrack(
            PlaylistTrackCrossRef(
                playlistId = plId,
                mediaId = trackId,
                position = playlistDao.nextPosition(plId)
            )
        )
        assertEquals(1, playlistDao.observeAllCrossRefs().first().size)

        playlistDao.deletePlaylist(plId)
        assertTrue(playlistDao.observeAllCrossRefs().first().isEmpty())
    }

    @Test
    fun settings_persistThemeIconAccentAndSeparateSpeeds() = runTest {
        val settingsDao = database.settingsDao()
        settingsDao.upsert(
            PlayerSettingsEntity(
                themeMode = "OBSIDIAN",
                musicPlaybackSpeed = 1.0f,
                videoPlaybackSpeed = 1.5f,
                eqPreset = "WARM",
                crossfadeMs = 2000,
                appIconStyle = "IVORY_GOLD",
                themeAccent = "ROSE_GOLD",
                skipSilenceEnabled = true,
                bassBoostStrength = 450,
                loudnessGainMb = 300,
                customEqBands = "100,0,-50,50,200",
                lyricsOffsetMs = -500L,
                lyricsTextSize = "LARGE",
                doubleTapSeekSec = 15,
                autoPlayNextVideo = false,
                backgroundVideoAudio = true,
                resumeVideoEnabled = false,
                subtitleSize = "SMALL",
                subtitleBgOpacity = 0.7f,
                subtitleOffsetMs = 500L,
                sleepFadeOutSec = 30,
                visualizerColorMode = "GOLD",
                musicSortMode = "TITLE",
                videoSortMode = "DURATION",
                autoResumeOnHeadset = false
            )
        )
        val loaded = settingsDao.getSettings()
        assertEquals("OBSIDIAN", loaded?.themeMode)
        assertEquals(1.0f, loaded?.musicPlaybackSpeed)
        assertEquals(1.5f, loaded?.videoPlaybackSpeed)
        assertEquals("WARM", loaded?.eqPreset)
        assertEquals(2000, loaded?.crossfadeMs)
        assertEquals("IVORY_GOLD", loaded?.appIconStyle)
        assertEquals("ROSE_GOLD", loaded?.themeAccent)
        assertEquals(true, loaded?.skipSilenceEnabled)
        assertEquals(450, loaded?.bassBoostStrength)
        assertEquals(300, loaded?.loudnessGainMb)
        assertEquals("100,0,-50,50,200", loaded?.customEqBands)
        assertEquals(-500L, loaded?.lyricsOffsetMs)
        assertEquals("LARGE", loaded?.lyricsTextSize)
        assertEquals(15, loaded?.doubleTapSeekSec)
        assertEquals(false, loaded?.autoPlayNextVideo)
        assertEquals(true, loaded?.backgroundVideoAudio)
        assertEquals(false, loaded?.resumeVideoEnabled)
        assertEquals("SMALL", loaded?.subtitleSize)
        assertEquals(0.7f, loaded?.subtitleBgOpacity)
        assertEquals(500L, loaded?.subtitleOffsetMs)
        assertEquals(30, loaded?.sleepFadeOutSec)
        assertEquals("GOLD", loaded?.visualizerColorMode)
        assertEquals("TITLE", loaded?.musicSortMode)
        assertEquals("DURATION", loaded?.videoSortMode)
        assertEquals(false, loaded?.autoResumeOnHeadset)
    }

    @Test
    fun editableMetadata_setsCustomFlagAndPlayCountIncrements() = runTest {
        val mediaDao = database.mediaDao()
        val id = mediaDao.insert(
            MediaItemEntity(
                uri = "content://media/external/audio/media/77",
                mediaType = MediaType.AUDIO.name,
                title = "Original Track",
                artist = "Unknown Artist",
                album = "Singles",
                durationMs = 210_000L
            )
        )

        mediaDao.updatePlaybackProgress(id, 30_000L, 1_700_000_001L)
        mediaDao.updatePlaybackProgress(id, 60_000L, 1_700_000_002L)
        mediaDao.updateEditableMetadata(
            id = id,
            title = "Edited Track",
            artist = "Featured Artist",
            album = "Custom Album",
            artworkPath = "/data/user/0/custom_art/cover_77.jpg"
        )

        val updated = mediaDao.getById(id)
        assertNotNull(updated)
        assertEquals(2, updated?.playCount)
        assertEquals("Edited Track", updated?.title)
        assertEquals("Featured Artist", updated?.artist)
        assertEquals("Custom Album", updated?.album)
        assertEquals("/data/user/0/custom_art/cover_77.jpg", updated?.artworkPath)
        assertTrue(updated?.hasCustomMetadata == true)
    }

    @Test
    fun manualImport_flagPersistsAcrossQueries() = runTest {
        val mediaDao = database.mediaDao()
        val id = mediaDao.insert(
            MediaItemEntity(
                uri = "content://com.android.providers.downloads.documents/document/88",
                mediaType = MediaType.AUDIO.name,
                title = "Imported Demo",
                artist = "Studio",
                album = "Local Library",
                durationMs = 155_000L,
                folderName = "Imported",
                isManualImport = true
            )
        )
        val loaded = mediaDao.getById(id)
        assertNotNull(loaded)
        assertTrue(loaded?.isManualImport == true)
        assertEquals("Imported", loaded?.folderName)
    }
}
