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

@Database(
    entities = [
        MediaItemEntity::class,
        PlayerSettingsEntity::class,
        PlaylistEntity::class,
        PlaylistTrackCrossRef::class
    ],
    version = 5,
    exportSchema = false
)
abstract class HydrogenDatabase : RoomDatabase() {
    abstract fun mediaDao(): MediaDao
    abstract fun settingsDao(): SettingsDao
    abstract fun playlistDao(): PlaylistDao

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

        @Volatile
        private var INSTANCE: HydrogenDatabase? = null

        fun getInstance(context: Context): HydrogenDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HydrogenDatabase::class.java,
                    "hydrogen_media.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
