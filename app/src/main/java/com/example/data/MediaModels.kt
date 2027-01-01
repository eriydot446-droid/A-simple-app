package com.example.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class MediaType {
    AUDIO,
    VIDEO
}

enum class RepeatModeState {
    OFF,
    ALL,
    ONE
}

enum class LoopMode(val label: String, val subtitle: String) {
    OFF("Off", "Play through once"),
    ONE("This Song", "Repeat the current track"),
    SELECTED_ORDER("Selected (Order)", "Loop 2+ chosen songs in order"),
    ALL_RANDOM("All Songs (Random)", "Shuffle every song endlessly"),
    SELECTED_RANDOM("Selected (Random)", "Shuffle 2+ chosen songs endlessly");

    val isRandom: Boolean
        get() = this == ALL_RANDOM || this == SELECTED_RANDOM

    val isSelectedLoop: Boolean
        get() = this == SELECTED_ORDER || this == SELECTED_RANDOM
}

enum class HydrogenTab {
    HOME,
    MUSIC,
    VIDEO
}

enum class LibraryFilter {
    ALL,
    FAVORITES
}

enum class MusicBrowseMode {
    ALL,
    FAVORITES,
    PLAYLISTS,
    ARTISTS,
    ALBUMS,
    FOLDERS
}

enum class VideoBrowseMode {
    ALL,
    FAVORITES,
    FOLDERS
}

enum class SmartPlaylistKind(val label: String, val subtitle: String) {
    MOST_PLAYED("Most Played", "Your top tracks by play count"),
    RECENTLY_ADDED("Recently Added", "Newest audio on your device"),
    FAVORITES("Favorites", "Tracks you saved with a heart"),
    RECENTLY_PLAYED("Recently Played", "Songs you listened to recently")
}

enum class VideoAspectMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    STRETCH("Stretch"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3")
}

enum class OrientationLockMode(val label: String) {
    AUTO("Auto"),
    LANDSCAPE("Landscape"),
    PORTRAIT("Portrait")
}

enum class SubtitleSizeOption(val label: String, val sp: Float, val captionFraction: Float) {
    SMALL("Small", 14f, 0.042f),
    MEDIUM("Medium", 18f, 0.056f),
    LARGE("Large", 23f, 0.072f)
}

data class AudioQualityInfo(
    val formatLabel: String,
    val bitrateKbps: Int? = null,
    val sampleRateHz: Int? = null
) {
    val displayText: String
        get() = buildList {
            if (formatLabel.isNotBlank()) add(formatLabel)
            sampleRateHz?.takeIf { it > 0 }?.let { hz ->
                val khz = hz / 1000f
                val text = if (khz % 1f == 0f) "${khz.toInt()} kHz" else "%.1f kHz".format(khz)
                add(text)
            }
            bitrateKbps?.takeIf { it > 0 }?.let { add("$it kbps") }
        }.joinToString(" · ")
}

data class EqBandInfo(
    val index: Int,
    val label: String,
    val levelMb: Int,
    val minMb: Int,
    val maxMb: Int
)

enum class AppThemeMode(val label: String) {
    IVORY("Ivory"),
    OBSIDIAN("Obsidian"),
    OLED("OLED Black"),
    SYSTEM("System")
}

enum class ThemeAccent(val label: String) {
    CHAMPAGNE("Champagne"),
    ROSE_GOLD("Rose Gold"),
    VIOLET("Violet"),
    EMERALD("Emerald"),
    SAPPHIRE("Sapphire"),
    DYNAMIC("Artwork")
}

enum class AppIconStyle(val label: String) {
    OBSIDIAN_GOLD("Obsidian"),
    IVORY_GOLD("Ivory"),
    ELECTRIC_VIOLET("Violet")
}

enum class EdgeLightIntensity(val label: String, val multiplier: Float) {
    SUBTLE("Subtle", 0.55f),
    BALANCED("Balanced", 1.0f),
    VIVID("Vivid", 1.55f)
}

enum class HomeSortMode(val label: String) {
    RECENTLY_PLAYED("Recent"),
    RECENTLY_ADDED("Newest"),
    TITLE("A–Z")
}

enum class LibrarySortMode(val label: String) {
    RECENTLY_ADDED("Newest"),
    TITLE("A–Z"),
    ARTIST("Artist"),
    DURATION("Length"),
    MOST_PLAYED("Most Played")
}

enum class VisualizerColorMode(val label: String) {
    VIOLET("Purple"),
    GOLD("Gold"),
    ROSE("Rose"),
    OCEAN("Ocean"),
    THEME("Theme")
}

enum class EqPreset(val label: String) {
    FLAT("Flat"),
    WARM("Warm"),
    ACOUSTIC("Acoustic"),
    DEEP_BASS("Deep Bass"),
    VOCAL("Vocal")
}

enum class RoomReverbPreset(val code: Int, val label: String) {
    NONE(0, "Off"),
    SMALL_ROOM(1, "Small Room"),
    MEDIUM_ROOM(2, "Room"),
    LARGE_HALL(3, "Hall"),
    PLATE(4, "Studio");

    companion object {
        fun fromCode(code: Int): RoomReverbPreset =
            entries.firstOrNull { it.code == code } ?: NONE
    }
}

enum class SleepTimerOption(val label: String, val minutes: Int) {
    OFF("Off", 0),
    MIN_15("15m", 15),
    MIN_30("30m", 30),
    MIN_45("45m", 45),
    MIN_60("60m", 60),
    END_OF_TRACK("Track end", -1)
}

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

data class MediaTrackInfo(
    val id: String,
    val label: String,
    val language: String,
    val isSelected: Boolean,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSubtitle: Boolean
)

@Entity(
    tableName = "media_items",
    indices = [Index(value = ["uri"], unique = true)]
)
data class MediaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uri: String,
    val mediaType: String, // AUDIO or VIDEO
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val artworkPath: String? = null,
    val sizeBytes: Long = 0L,
    val isFavorite: Boolean = false,
    val lastPositionMs: Long = 0L,
    val lastPlayedAt: Long? = null,
    val addedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "") val folderName: String = "",
    @ColumnInfo(defaultValue = "") val relativePath: String = "",
    @ColumnInfo(defaultValue = "0") val playCount: Int = 0,
    @ColumnInfo(defaultValue = "0") val hasCustomMetadata: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isManualImport: Boolean = false
) {
    val type: MediaType
        get() = if (mediaType == MediaType.VIDEO.name) MediaType.VIDEO else MediaType.AUDIO

    val isVideo: Boolean
        get() = type == MediaType.VIDEO

    val displayFolder: String
        get() = folderName.ifBlank { if (isVideo) "Videos" else "Music" }
}

@Entity(tableName = "player_settings")
data class PlayerSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val shuffleEnabled: Boolean = false,
    val repeatMode: String = RepeatModeState.OFF.name,
    val playbackSpeed: Float = 1.0f,
    val edgeLightingEnabled: Boolean = true,
    val lastMediaId: Long? = null,
    @ColumnInfo(defaultValue = "1.0") val musicPlaybackSpeed: Float = 1.0f,
    @ColumnInfo(defaultValue = "1.0") val videoPlaybackSpeed: Float = 1.0f,
    @ColumnInfo(defaultValue = "IVORY") val themeMode: String = AppThemeMode.IVORY.name,
    @ColumnInfo(defaultValue = "BALANCED") val edgeLightIntensity: String = EdgeLightIntensity.BALANCED.name,
    @ColumnInfo(defaultValue = "FLAT") val eqPreset: String = EqPreset.FLAT.name,
    @ColumnInfo(defaultValue = "5000") val minAudioDurationMs: Long = 5000L,
    @ColumnInfo(defaultValue = "") val excludedFolders: String = "",
    @ColumnInfo(defaultValue = "RECENTLY_PLAYED") val homeSortMode: String = HomeSortMode.RECENTLY_PLAYED.name,
    @ColumnInfo(defaultValue = "8") val homeLimitCount: Int = 8,
    @ColumnInfo(defaultValue = "0") val crossfadeMs: Int = 0,
    @ColumnInfo(defaultValue = "OBSIDIAN_GOLD") val appIconStyle: String = AppIconStyle.OBSIDIAN_GOLD.name,
    @ColumnInfo(defaultValue = "CHAMPAGNE") val themeAccent: String = ThemeAccent.CHAMPAGNE.name,
    @ColumnInfo(defaultValue = "0") val skipSilenceEnabled: Boolean = false,
    @ColumnInfo(defaultValue = "0") val bassBoostStrength: Int = 0,
    @ColumnInfo(defaultValue = "0") val loudnessGainMb: Int = 0,
    @ColumnInfo(defaultValue = "") val customEqBands: String = "",
    @ColumnInfo(defaultValue = "0") val lyricsOffsetMs: Long = 0L,
    @ColumnInfo(defaultValue = "MEDIUM") val lyricsTextSize: String = SubtitleSizeOption.MEDIUM.name,
    @ColumnInfo(defaultValue = "10") val doubleTapSeekSec: Int = 10,
    @ColumnInfo(defaultValue = "1") val autoPlayNextVideo: Boolean = true,
    @ColumnInfo(defaultValue = "0") val backgroundVideoAudio: Boolean = false,
    @ColumnInfo(defaultValue = "1") val resumeVideoEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "MEDIUM") val subtitleSize: String = SubtitleSizeOption.MEDIUM.name,
    @ColumnInfo(defaultValue = "0.45") val subtitleBgOpacity: Float = 0.45f,
    @ColumnInfo(defaultValue = "0") val subtitleOffsetMs: Long = 0L,
    @ColumnInfo(defaultValue = "20") val sleepFadeOutSec: Int = 20,
    @ColumnInfo(defaultValue = "VIOLET") val visualizerColorMode: String = VisualizerColorMode.VIOLET.name,
    @ColumnInfo(defaultValue = "RECENTLY_ADDED") val musicSortMode: String = LibrarySortMode.RECENTLY_ADDED.name,
    @ColumnInfo(defaultValue = "RECENTLY_ADDED") val videoSortMode: String = LibrarySortMode.RECENTLY_ADDED.name,
    @ColumnInfo(defaultValue = "1") val autoResumeOnHeadset: Boolean = true,
    @ColumnInfo(defaultValue = "1") val hapticsEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "1") val albumArtHaloEnabled: Boolean = true,
    @ColumnInfo(defaultValue = "0.0") val audioBalance: Float = 0f,
    @ColumnInfo(defaultValue = "0") val reverbPreset: Int = 0,
    @ColumnInfo(defaultValue = "NULL") val customAccentArgb: Int? = null,
    @ColumnInfo(defaultValue = "0") val matchAlbumArtColor: Boolean = false,
    @ColumnInfo(defaultValue = "OFF") val loopMode: String = LoopMode.OFF.name,
    @ColumnInfo(defaultValue = "ONE") val lastActiveLoopMode: String = LoopMode.ONE.name,
    @ColumnInfo(defaultValue = "") val loopTrackIdsCsv: String = "",
    @ColumnInfo(defaultValue = "0") val loopRepeatLimit: Int = 0,
    @ColumnInfo(defaultValue = "0") val litePerformanceMode: Boolean = false
) {
    val activeLoopMode: LoopMode
        get() = runCatching { LoopMode.valueOf(loopMode) }.getOrDefault(LoopMode.OFF)

    val rememberedLoopMode: LoopMode
        get() = runCatching { LoopMode.valueOf(lastActiveLoopMode) }
            .getOrDefault(LoopMode.ONE)
            .let { if (it == LoopMode.OFF) LoopMode.ONE else it }

    val loopTrackIds: List<Long>
        get() = loopTrackIdsCsv.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .distinct()

    val reverbPresetEnum: RoomReverbPreset
        get() = RoomReverbPreset.fromCode(reverbPreset)

    val repeatState: RepeatModeState
        get() = runCatching { RepeatModeState.valueOf(repeatMode) }.getOrDefault(RepeatModeState.OFF)

    val appThemeMode: AppThemeMode
        get() = runCatching { AppThemeMode.valueOf(themeMode) }.getOrDefault(AppThemeMode.IVORY)

    val edgeIntensity: EdgeLightIntensity
        get() = runCatching { EdgeLightIntensity.valueOf(edgeLightIntensity) }.getOrDefault(EdgeLightIntensity.BALANCED)

    val equalizerPreset: EqPreset
        get() = runCatching { EqPreset.valueOf(eqPreset) }.getOrDefault(EqPreset.FLAT)

    val sortMode: HomeSortMode
        get() = runCatching { HomeSortMode.valueOf(homeSortMode) }.getOrDefault(HomeSortMode.RECENTLY_PLAYED)

    val visualizerColor: VisualizerColorMode
        get() = runCatching { VisualizerColorMode.valueOf(visualizerColorMode) }.getOrDefault(VisualizerColorMode.VIOLET)

    val musicSort: LibrarySortMode
        get() = runCatching { LibrarySortMode.valueOf(musicSortMode) }.getOrDefault(LibrarySortMode.RECENTLY_ADDED)

    val videoSort: LibrarySortMode
        get() = runCatching { LibrarySortMode.valueOf(videoSortMode) }.getOrDefault(LibrarySortMode.RECENTLY_ADDED)

    val iconStyle: AppIconStyle
        get() = runCatching { AppIconStyle.valueOf(appIconStyle) }.getOrDefault(AppIconStyle.OBSIDIAN_GOLD)

    val accentTheme: ThemeAccent
        get() = runCatching { ThemeAccent.valueOf(themeAccent) }.getOrDefault(ThemeAccent.CHAMPAGNE)

    val lyricsSizeOption: SubtitleSizeOption
        get() = runCatching { SubtitleSizeOption.valueOf(lyricsTextSize) }.getOrDefault(SubtitleSizeOption.MEDIUM)

    val subtitleSizeOption: SubtitleSizeOption
        get() = runCatching { SubtitleSizeOption.valueOf(subtitleSize) }.getOrDefault(SubtitleSizeOption.MEDIUM)

    val customEqBandLevels: List<Int>
        get() = customEqBands.split(",")
            .mapNotNull { it.trim().toIntOrNull() }

    val excludedFolderSet: Set<String>
        get() = excludedFolders.split("|").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "mediaId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId"), Index("mediaId")]
)
data class PlaylistTrackCrossRef(
    val playlistId: Long,
    val mediaId: Long,
    val position: Int = 0,
    val addedAt: Long = System.currentTimeMillis()
)

data class PlaylistSummary(
    val playlist: PlaylistEntity,
    val trackCount: Int,
    val coverArtworkPath: String?
)

@Entity(
    tableName = "media_bookmarks",
    foreignKeys = [
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["mediaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("mediaId")]
)
data class MediaBookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mediaId: Long,
    val positionMs: Long,
    val label: String,
    val createdAt: Long = System.currentTimeMillis()
)
