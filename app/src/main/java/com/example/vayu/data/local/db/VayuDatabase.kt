package com.example.vayu.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TrackEntity::class,
        QueueItemEntity::class,
        RecentPlayEntity::class,
        FavoriteEntity::class,
        PlaybackHistoryEntity::class,
        PlayHistoryEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        LyricsContentEntity::class,
        TrackLyricsEntity::class,
        SavedPositionEntity::class,
        LyricsOffsetEntity::class,
        TrackFingerprintEntity::class,
    ],
    version = 11,
    exportSchema = true,
)
@TypeConverters(PlayHistoryConverters::class)
abstract class VayuDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun queueDao(): QueueDao
    abstract fun recentPlayDao(): RecentPlayDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playbackHistoryDao(): PlaybackHistoryDao
    abstract fun playHistoryDao(): PlayHistoryDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun lyricsDao(): LyricsDao
    abstract fun savedPositionDao(): SavedPositionDao
    abstract fun lyricsOffsetDao(): LyricsOffsetDao
    abstract fun trackFingerprintDao(): TrackFingerprintDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `queue_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `positionOrder` INTEGER NOT NULL,
                        `mediaStoreId` INTEGER NOT NULL,
                        `contentUri` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `album` TEXT NOT NULL,
                        `albumId` INTEGER NOT NULL,
                        `albumArtist` TEXT,
                        `genre` TEXT,
                        `trackNumber` INTEGER NOT NULL,
                        `year` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `format` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `relativePath` TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_queue_items_positionOrder` ON `queue_items` (`positionOrder`)",
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recent_plays` (
                        `mediaStoreId` INTEGER NOT NULL,
                        `playedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`mediaStoreId`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recent_plays_playedAtMs` ON `recent_plays` (`playedAtMs`)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `playlists` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT,
                        `createdAtMs` INTEGER NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_playlists_updatedAtMs` ON `playlists` (`updatedAtMs`)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `playlist_tracks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `playlistId` INTEGER NOT NULL,
                        `positionOrder` INTEGER NOT NULL,
                        `mediaStoreId` INTEGER NOT NULL,
                        `contentUri` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `album` TEXT NOT NULL,
                        `albumId` INTEGER NOT NULL,
                        `albumArtist` TEXT,
                        `genre` TEXT,
                        `trackNumber` INTEGER NOT NULL,
                        `year` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `mimeType` TEXT NOT NULL,
                        `format` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `relativePath` TEXT NOT NULL,
                        FOREIGN KEY(`playlistId`) REFERENCES `playlists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_playlist_tracks_playlistId_positionOrder` ON `playlist_tracks` (`playlistId`, `positionOrder`)",
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tracks` ADD COLUMN `normalizedPath` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `tracks` ADD COLUMN `isVisible` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("UPDATE `tracks` SET `normalizedPath` = TRIM(REPLACE(`relativePath`, '\\', '/'), '/')")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_normalizedPath` ON `tracks` (`normalizedPath`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_isVisible` ON `tracks` (`isVisible`)")
                db.execSQL("ALTER TABLE `playlists` ADD COLUMN `customCoverPath` TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `lyrics_content` (
                        `contentId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `contentHash` TEXT NOT NULL,
                        `plainText` TEXT,
                        `syncedLrc` TEXT,
                        `isInstrumental` INTEGER NOT NULL DEFAULT 0,
                        `sourceId` TEXT NOT NULL,
                        `sourceLabel` TEXT NOT NULL,
                        `isUserProvided` INTEGER NOT NULL DEFAULT 0,
                        `createdAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_lyrics_content_contentHash` ON `lyrics_content` (`contentHash`)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `track_lyrics` (
                        `mediaStoreId` INTEGER NOT NULL,
                        `contentId` INTEGER,
                        `status` TEXT NOT NULL,
                        `lastCheckedAtMs` INTEGER NOT NULL,
                        `matchQuality` TEXT,
                        PRIMARY KEY(`mediaStoreId`),
                        FOREIGN KEY(`contentId`) REFERENCES `lyrics_content`(`contentId`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_track_lyrics_contentId` ON `track_lyrics` (`contentId`)",
                )
            }
        }

        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tracks` ADD COLUMN `verifiedCodec` TEXT DEFAULT NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_album` ON `tracks` (`album`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_dateAddedSec` ON `tracks` (`dateAddedSec`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_durationMs` ON `tracks` (`durationMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_sizeBytes` ON `tracks` (`sizeBytes`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_format` ON `tracks` (`format`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_genre` ON `tracks` (`genre`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracks_isVisible_dateAddedSec` ON `tracks` (`isVisible`, `dateAddedSec`)")

                db.execSQL("ALTER TABLE `recent_plays` ADD COLUMN `playCount` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recent_plays_playCount` ON `recent_plays` (`playCount`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `favorites` (
                        `mediaStoreId` INTEGER NOT NULL,
                        `normalizedPath` TEXT NOT NULL DEFAULT '',
                        `displayName` TEXT NOT NULL DEFAULT '',
                        `favoritedAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`mediaStoreId`)
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_favorites_favoritedAtMs` ON `favorites` (`favoritedAtMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_favorites_normalizedPath_displayName` ON `favorites` (`normalizedPath`, `displayName`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `playback_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `mediaStoreId` INTEGER NOT NULL,
                        `playedAtMs` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_playback_history_playedAtMs` ON `playback_history` (`playedAtMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_playback_history_mediaStoreId` ON `playback_history` (`mediaStoreId`)")
            }
        }

        val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `play_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `trackId` INTEGER,
                        `title` TEXT,
                        `artist` TEXT,
                        `album` TEXT,
                        `genre` TEXT,
                        `trackAddedAt` INTEGER,
                        `startedAt` INTEGER NOT NULL,
                        `utcOffsetMinutes` INTEGER NOT NULL,
                        `listenedMs` INTEGER NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `endReason` TEXT NOT NULL,
                        `counted` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_play_history_startedAt` ON `play_history` (`startedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_play_history_trackId` ON `play_history` (`trackId`)")
            }
        }

        val MIGRATION_7_8: Migration = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tracks` ADD COLUMN `bitrateBps` INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_8_9: Migration = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tracks` ADD COLUMN `sampleRateHz` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE `tracks` ADD COLUMN `bitDepth` INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE `tracks` ADD COLUMN `audioInfoChecked` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `playlists` ADD COLUMN `pinnedAt` INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_9_10: Migration = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_positions` (
                        `trackId` INTEGER NOT NULL,
                        `positionMs` INTEGER NOT NULL,
                        `savedAt` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        PRIMARY KEY(`trackId`)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_saved_positions_savedAt` ON `saved_positions` (`savedAt`)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `lyrics_offsets` (
                        `trackId` INTEGER NOT NULL,
                        `offsetMs` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `artist` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        PRIMARY KEY(`trackId`)
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_10_11: Migration = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `track_fingerprint` (
                        `trackId` INTEGER NOT NULL,
                        `bassShare` REAL NOT NULL,
                        `midShare` REAL NOT NULL,
                        `trebleShare` REAL NOT NULL,
                        `onsetRate` REAL NOT NULL,
                        `onsetRegularity` REAL NOT NULL,
                        `dynamicRange` REAL NOT NULL,
                        `avgLoudness` REAL NOT NULL,
                        `version` INTEGER NOT NULL,
                        `measuredAt` INTEGER NOT NULL,
                        PRIMARY KEY(`trackId`)
                    )
                    """.trimIndent(),
                )
            }
        }
    }
}
