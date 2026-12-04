package com.example.vayu.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TrackEntity::class,
        QueueItemEntity::class,
        RecentPlayEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        LyricsContentEntity::class,
        TrackLyricsEntity::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class VayuDatabase : RoomDatabase() {
    abstract fun trackDao(): TrackDao
    abstract fun queueDao(): QueueDao
    abstract fun recentPlayDao(): RecentPlayDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun lyricsDao(): LyricsDao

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
    }
}
