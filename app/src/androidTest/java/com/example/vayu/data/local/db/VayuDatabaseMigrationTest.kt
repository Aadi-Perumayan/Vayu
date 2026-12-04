package com.example.vayu.data.local.db

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VayuDatabaseMigrationTest {

    private val dbName = "vayu_migration_test.db"

    @After
    fun tearDown() {
        InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(dbName)
    }

    @Test
    fun migrate5To6_preservesPlaylistsQueueRecentPlaysAndLyricsCache() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(5) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                createV5Schema(db)
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build(),
        )

        helper.writableDatabase.use { db ->
            db.execSQL(
                """
                INSERT INTO tracks VALUES (
                    101, 'content://media/external/audio/media/101', 'Track One', 'Artist One', 1,
                    'Album One', 10, NULL, 'Jazz', 1, 2022, 180000, 123456, 'audio/flac', 'FLAC',
                    'track_one.flac', 'Music/Jazz/', 'Music/Jazz', 1, 1000, 1000, 1
                )
                """.trimIndent(),
            )
            db.execSQL(
                "INSERT INTO playlists (id, name, description, customCoverPath, createdAtMs, updatedAtMs) VALUES (1, 'My Mix', 'Chill', NULL, 100, 200)",
            )
            db.execSQL(
                """
                INSERT INTO playlist_tracks VALUES (
                    1, 1, 0, 101, 'content://media/external/audio/media/101', 'Track One', 'Artist One',
                    'Album One', 10, NULL, 'Jazz', 1, 2022, 180000, 123456, 'audio/flac', 'FLAC',
                    'track_one.flac', 'Music/Jazz/'
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO queue_items VALUES (
                    1, 0, 101, 'content://media/external/audio/media/101', 'Track One', 'Artist One',
                    'Album One', 10, NULL, 'Jazz', 1, 2022, 180000, 123456, 'audio/flac', 'FLAC',
                    'track_one.flac', 'Music/Jazz/'
                )
                """.trimIndent(),
            )
            db.execSQL("INSERT INTO recent_plays (mediaStoreId, playedAtMs) VALUES (101, 9999)")
            db.execSQL(
                "INSERT INTO lyrics_content (contentId, contentHash, plainText, syncedLrc, isInstrumental, sourceId, sourceLabel, isUserProvided, createdAtMs) VALUES (1, 'hash1', 'Hello lyrics', NULL, 0, 'lrclib', 'LRCLIB', 0, 500)",
            )
            db.execSQL(
                "INSERT INTO track_lyrics (mediaStoreId, contentId, status, lastCheckedAtMs, matchQuality) VALUES (101, 1, 'FOUND', 500, 'EXACT')",
            )
        }
        helper.close()

        val migratedDb = Room.databaseBuilder(context, VayuDatabase::class.java, dbName)
            .addMigrations(
                VayuDatabase.MIGRATION_1_2,
                VayuDatabase.MIGRATION_2_3,
                VayuDatabase.MIGRATION_3_4,
                VayuDatabase.MIGRATION_4_5,
                VayuDatabase.MIGRATION_5_6,
            )
            .build()

        try {
            val openHelper = migratedDb.openHelper.writableDatabase
            openHelper.query("SELECT name FROM playlists WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("My Mix", c.getString(0))
            }
            openHelper.query("SELECT mediaStoreId FROM playlist_tracks WHERE playlistId = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(101L, c.getLong(0))
            }
            openHelper.query("SELECT mediaStoreId FROM queue_items").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(101L, c.getLong(0))
            }
            openHelper.query("SELECT playCount, playedAtMs FROM recent_plays WHERE mediaStoreId = 101").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1, c.getInt(0))
                assertEquals(9999L, c.getLong(1))
            }
            openHelper.query("SELECT plainText FROM lyrics_content WHERE contentId = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Hello lyrics", c.getString(0))
            }
            openHelper.query("SELECT contentId FROM track_lyrics WHERE mediaStoreId = 101").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(1L, c.getLong(0))
            }

            runBlocking {
                val historyDao = migratedDb.playbackHistoryDao()
                for (i in 1..505) {
                    historyDao.recordAndTrim(mediaStoreId = 101L, playedAtMs = i.toLong(), maxEntries = 500)
                }
                assertEquals(500, historyDao.countSync())
                assertEquals(505L, historyDao.getAllSync().first().playedAtMs)
                assertEquals(6L, historyDao.getAllSync().last().playedAtMs)
            }
        } finally {
            migratedDb.close()
        }
    }

    private fun createV5Schema(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `tracks` (
                `mediaStoreId` INTEGER NOT NULL, `contentUri` TEXT NOT NULL, `title` TEXT NOT NULL,
                `artist` TEXT NOT NULL, `artistId` INTEGER NOT NULL, `album` TEXT NOT NULL,
                `albumId` INTEGER NOT NULL, `albumArtist` TEXT, `genre` TEXT, `trackNumber` INTEGER NOT NULL,
                `year` INTEGER NOT NULL, `durationMs` INTEGER NOT NULL, `sizeBytes` INTEGER NOT NULL,
                `mimeType` TEXT NOT NULL, `format` TEXT NOT NULL, `displayName` TEXT NOT NULL,
                `relativePath` TEXT NOT NULL, `normalizedPath` TEXT NOT NULL DEFAULT '',
                `isVisible` INTEGER NOT NULL DEFAULT 1, `dateAddedSec` INTEGER NOT NULL,
                `dateModifiedSec` INTEGER NOT NULL, `isTagFallbackChecked` INTEGER NOT NULL,
                PRIMARY KEY(`mediaStoreId`)
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `queue_items` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `positionOrder` INTEGER NOT NULL,
                `mediaStoreId` INTEGER NOT NULL, `contentUri` TEXT NOT NULL, `title` TEXT NOT NULL,
                `artist` TEXT NOT NULL, `album` TEXT NOT NULL, `albumId` INTEGER NOT NULL,
                `albumArtist` TEXT, `genre` TEXT, `trackNumber` INTEGER NOT NULL, `year` INTEGER NOT NULL,
                `durationMs` INTEGER NOT NULL, `sizeBytes` INTEGER NOT NULL, `mimeType` TEXT NOT NULL,
                `format` TEXT NOT NULL, `displayName` TEXT NOT NULL, `relativePath` TEXT NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `recent_plays` (`mediaStoreId` INTEGER NOT NULL, `playedAtMs` INTEGER NOT NULL, PRIMARY KEY(`mediaStoreId`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `playlists` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `description` TEXT, `customCoverPath` TEXT, `createdAtMs` INTEGER NOT NULL, `updatedAtMs` INTEGER NOT NULL)",
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `playlist_tracks` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `playlistId` INTEGER NOT NULL,
                `positionOrder` INTEGER NOT NULL, `mediaStoreId` INTEGER NOT NULL, `contentUri` TEXT NOT NULL,
                `title` TEXT NOT NULL, `artist` TEXT NOT NULL, `album` TEXT NOT NULL, `albumId` INTEGER NOT NULL,
                `albumArtist` TEXT, `genre` TEXT, `trackNumber` INTEGER NOT NULL, `year` INTEGER NOT NULL,
                `durationMs` INTEGER NOT NULL, `sizeBytes` INTEGER NOT NULL, `mimeType` TEXT NOT NULL,
                `format` TEXT NOT NULL, `displayName` TEXT NOT NULL, `relativePath` TEXT NOT NULL,
                FOREIGN KEY(`playlistId`) REFERENCES `playlists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `lyrics_content` (
                `contentId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `contentHash` TEXT NOT NULL,
                `plainText` TEXT, `syncedLrc` TEXT, `isInstrumental` INTEGER NOT NULL DEFAULT 0,
                `sourceId` TEXT NOT NULL, `sourceLabel` TEXT NOT NULL,
                `isUserProvided` INTEGER NOT NULL DEFAULT 0, `createdAtMs` INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `track_lyrics` (
                `mediaStoreId` INTEGER NOT NULL, `contentId` INTEGER, `status` TEXT NOT NULL,
                `lastCheckedAtMs` INTEGER NOT NULL, `matchQuality` TEXT,
                PRIMARY KEY(`mediaStoreId`),
                FOREIGN KEY(`contentId`) REFERENCES `lyrics_content`(`contentId`) ON UPDATE NO ACTION ON DELETE SET NULL
            )
            """.trimIndent(),
        )
    }
}
