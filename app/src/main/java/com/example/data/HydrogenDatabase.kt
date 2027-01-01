package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {
    @Query("SELECT * FROM media_items ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE mediaType = :mediaType")
    suspend fun getAllByType(mediaType: String): List<MediaItemEntity>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE uri = :uri LIMIT 1")
    suspend fun getByUri(uri: String): MediaItemEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: MediaItemEntity): Long

    @Query(
        "UPDATE media_items SET title = :title, artist = :artist, album = :album, " +
            "durationMs = :durationMs, artworkPath = :artworkPath, sizeBytes = :sizeBytes, " +
            "folderName = :folderName, relativePath = :relativePath WHERE id = :id"
    )
    suspend fun updateMetadata(
        id: Long,
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        artworkPath: String?,
        sizeBytes: Long,
        folderName: String,
        relativePath: String
    )

    @Query("UPDATE media_items SET artworkPath = :artworkPath WHERE id = :id")
    suspend fun updateArtworkPath(id: Long, artworkPath: String)

    @Query(
        "UPDATE media_items SET title = :title, artist = :artist, album = :album, " +
            "artworkPath = :artworkPath, hasCustomMetadata = 1 WHERE id = :id"
    )
    suspend fun updateEditableMetadata(
        id: Long,
        title: String,
        artist: String,
        album: String,
        artworkPath: String?
    )

    @Query("UPDATE media_items SET isFavorite = :favorite WHERE id = :id")
    suspend fun updateFavorite(id: Long, favorite: Boolean)

    @Query(
        "UPDATE media_items SET lastPositionMs = :positionMs, lastPlayedAt = :playedAt, " +
            "playCount = playCount + 1 WHERE id = :id"
    )
    suspend fun updatePlaybackProgress(id: Long, positionMs: Long, playedAt: Long)

    @Query("UPDATE media_items SET lastPositionMs = :positionMs WHERE id = :id")
    suspend fun updatePosition(id: Long, positionMs: Long)

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM player_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<PlayerSettingsEntity?>

    @Query("SELECT * FROM player_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): PlayerSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: PlayerSettingsEntity)
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_tracks ORDER BY position ASC, addedAt ASC")
    fun observeAllCrossRefs(): Flow<List<PlaylistTrackCrossRef>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTrack(crossRef: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun removeTrack(playlistId: Long, mediaId: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun nextPosition(playlistId: Long): Int
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM media_bookmarks WHERE mediaId = :mediaId ORDER BY positionMs ASC")
    fun observeForMedia(mediaId: Long): Flow<List<MediaBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: MediaBookmarkEntity): Long

    @Query("DELETE FROM media_bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Database(
    entities = [
        MediaItemEntity::class,
        PlayerSettingsEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class,
        MediaBookmarkEntity::class
    ],
    version = 12,
    exportSchema = false
)
abstract class HydrogenDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun settingsDao(): SettingsDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun bookmarkDao(): BookmarkDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE media_items ADD COLUMN folderName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE media_items ADD COLUMN relativePath TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE player_settings ADD COLUMN musicPlaybackSpeed REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN videoPlaybackSpeed REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN themeMode TEXT NOT NULL DEFAULT 'IVORY'")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN edgeLightIntensity TEXT NOT NULL DEFAULT 'BALANCED'")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN eqPreset TEXT NOT NULL DEFAULT 'FLAT'")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN minAudioDurationMs INTEGER NOT NULL DEFAULT 5000")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN excludedFolders TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN homeSortMode TEXT NOT NULL DEFAULT 'RECENTLY_PLAYED'")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN homeLimitCount INTEGER NOT NULL DEFAULT 8")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN crossfadeMs INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS playlists (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS playlist_tracks (
                        playlistId INTEGER NOT NULL,
                        mediaId INTEGER NOT NULL,
                        position INTEGER NOT NULL,
                        addedAt INTEGER NOT NULL,
                        PRIMARY KEY(playlistId, mediaId),
                        FOREIGN KEY(playlistId) REFERENCES playlists(id) ON DELETE CASCADE,
                        FOREIGN KEY(mediaId) REFERENCES media_items(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_playlist_tracks_playlistId ON playlist_tracks(playlistId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_playlist_tracks_mediaId ON playlist_tracks(mediaId)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_settings ADD COLUMN appIconStyle TEXT NOT NULL DEFAULT 'OBSIDIAN_GOLD'")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN themeAccent TEXT NOT NULL DEFAULT 'CHAMPAGNE'")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_settings ADD COLUMN skipSilenceEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN bassBoostStrength INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN loudnessGainMb INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN customEqBands TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN lyricsOffsetMs INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN lyricsTextSize TEXT NOT NULL DEFAULT 'MEDIUM'")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN doubleTapSeekSec INTEGER NOT NULL DEFAULT 10")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN autoPlayNextVideo INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN backgroundVideoAudio INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN resumeVideoEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN subtitleSize TEXT NOT NULL DEFAULT 'MEDIUM'")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN subtitleBgOpacity REAL NOT NULL DEFAULT 0.45")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN subtitleOffsetMs INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE media_items ADD COLUMN playCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE media_items ADD COLUMN hasCustomMetadata INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN sleepFadeOutSec INTEGER NOT NULL DEFAULT 20")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE media_items ADD COLUMN isManualImport INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_settings ADD COLUMN visualizerColorMode TEXT NOT NULL DEFAULT 'VIOLET'")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN musicSortMode TEXT NOT NULL DEFAULT 'RECENTLY_ADDED'")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN videoSortMode TEXT NOT NULL DEFAULT 'RECENTLY_ADDED'")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN autoResumeOnHeadset INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_settings ADD COLUMN hapticsEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN albumArtHaloEnabled INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_settings ADD COLUMN audioBalance REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN reverbPreset INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS media_bookmarks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        mediaId INTEGER NOT NULL,
                        positionMs INTEGER NOT NULL,
                        label TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(mediaId) REFERENCES media_items(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_bookmarks_mediaId ON media_bookmarks(mediaId)")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_settings ADD COLUMN customAccentArgb INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN matchAlbumArtColor INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_settings ADD COLUMN loopMode TEXT NOT NULL DEFAULT 'OFF'")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN lastActiveLoopMode TEXT NOT NULL DEFAULT 'ONE'")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN loopTrackIdsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE player_settings ADD COLUMN loopRepeatLimit INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_settings ADD COLUMN litePerformanceMode INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: HydrogenDatabase? = null

        fun getInstance(context: Context): HydrogenDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HydrogenDatabase::class.java,
                    "hydrogen_media.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12
                    )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
