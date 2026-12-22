package com.example.vayu.data.local.db

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.vayu.playback.SessionEndReason
import kotlinx.coroutines.flow.first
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
                VayuDatabase.MIGRATION_6_7,
                VayuDatabase.MIGRATION_7_8,
                VayuDatabase.MIGRATION_8_9,
                VayuDatabase.MIGRATION_9_10,
                VayuDatabase.MIGRATION_10_11,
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

    @Test
    fun migrate6To7_preservesExistingDataAndCreatesPlayHistory() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(6) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                createV5Schema(db)
                VayuDatabase.MIGRATION_5_6.migrate(db)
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
                    202, 'content://media/external/audio/media/202', 'Track Two', 'Artist Two', 2,
                    'Album Two', 20, NULL, 'Ambient', 2, 2023, 240000, 234567, 'audio/flac', 'FLAC',
                    'track_two.flac', 'Music/Ambient/', 'Music/Ambient', 1, 2000, 2000, 1, NULL
                )
                """.trimIndent(),
            )
            db.execSQL("INSERT INTO recent_plays (mediaStoreId, playedAtMs, playCount) VALUES (202, 8888, 3)")
            db.execSQL("INSERT INTO playback_history (id, mediaStoreId, playedAtMs) VALUES (1, 202, 8888)")
        }
        helper.close()

        val migratedDb = Room.databaseBuilder(context, VayuDatabase::class.java, dbName)
            .addMigrations(
                VayuDatabase.MIGRATION_1_2,
                VayuDatabase.MIGRATION_2_3,
                VayuDatabase.MIGRATION_3_4,
                VayuDatabase.MIGRATION_4_5,
                VayuDatabase.MIGRATION_5_6,
                VayuDatabase.MIGRATION_6_7,
                VayuDatabase.MIGRATION_7_8,
                VayuDatabase.MIGRATION_8_9,
                VayuDatabase.MIGRATION_9_10,
                VayuDatabase.MIGRATION_10_11,
            )
            .build()

        try {
            val openHelper = migratedDb.openHelper.writableDatabase
            openHelper.query("SELECT title FROM tracks WHERE mediaStoreId = 202").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Track Two", c.getString(0))
            }
            openHelper.query("SELECT playCount FROM recent_plays WHERE mediaStoreId = 202").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(3, c.getInt(0))
            }
            openHelper.query("SELECT mediaStoreId FROM playback_history WHERE id = 1").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(202L, c.getLong(0))
            }

            runBlocking {
                val playHistoryDao = migratedDb.playHistoryDao()
                val insertedId = playHistoryDao.upsertById(
                    PlayHistoryEntity(
                        trackId = 202L,
                        title = "Track Two",
                        artist = "Artist Two",
                        album = "Album Two",
                        genre = "Ambient",
                        trackAddedAt = 2_000_000L,
                        startedAt = 10_000L,
                        utcOffsetMinutes = 330,
                        listenedMs = 15_000L,
                        durationMs = 240_000L,
                        endReason = SessionEndReason.STOPPED,
                        counted = false,
                    ),
                )
                assertTrue(insertedId > 0L)
                assertEquals(0, playHistoryDao.observeCountedPlayCount().first())

                val updatedId = playHistoryDao.upsertById(
                    PlayHistoryEntity(
                        id = insertedId,
                        trackId = 202L,
                        title = "Track Two",
                        artist = "Artist Two",
                        album = "Album Two",
                        genre = "Ambient",
                        trackAddedAt = 2_000_000L,
                        startedAt = 10_000L,
                        utcOffsetMinutes = 330,
                        listenedMs = 45_000L,
                        durationMs = 240_000L,
                        endReason = SessionEndReason.FINISHED,
                        counted = true,
                    ),
                )
                assertEquals(insertedId, updatedId)
                assertEquals(1, playHistoryDao.observeCountedPlayCount().first())

                playHistoryDao.deleteAll()
                assertEquals(0, playHistoryDao.observeCountedPlayCount().first())
            }
        } finally {
            migratedDb.close()
        }
    }

    @Test
    fun migrate7To8_preservesTracksAndSetsBitrateNull() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(7) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                createV5Schema(db)
                VayuDatabase.MIGRATION_5_6.migrate(db)
                VayuDatabase.MIGRATION_6_7.migrate(db)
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
                    303, 'content://media/external/audio/media/303', 'Track Three', 'Artist Three', 3,
                    'Album Three', 30, NULL, 'Electronic', 3, 2024, 300000, 345678, 'audio/flac', 'FLAC',
                    'track_three.flac', 'Music/Electronic/', 'Music/Electronic', 1, 3000, 3000, 1, NULL
                )
                """.trimIndent(),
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
                VayuDatabase.MIGRATION_6_7,
                VayuDatabase.MIGRATION_7_8,
                VayuDatabase.MIGRATION_8_9,
                VayuDatabase.MIGRATION_9_10,
                VayuDatabase.MIGRATION_10_11,
            )
            .build()

        try {
            val openHelper = migratedDb.openHelper.writableDatabase
            openHelper.query("SELECT title, bitrateBps FROM tracks WHERE mediaStoreId = 303").use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Track Three", c.getString(0))
                assertTrue(c.isNull(1))
            }

            runBlocking {
                val snapshots = migratedDb.trackDao().getSyncSnapshots()
                assertEquals(1, snapshots.size)
                assertEquals(null, snapshots[0].bitrateBps)

                migratedDb.trackDao().updateStatsMetadata(
                    mediaStoreId = 303L,
                    year = 2024,
                    sizeBytes = 345678L,
                    bitrateBps = 950_000,
                )
                val updatedSnapshots = migratedDb.trackDao().getSyncSnapshots()
                assertEquals(950_000, updatedSnapshots[0].bitrateBps)
            }
        } finally {
            migratedDb.close()
        }
    }

    @Test
    fun migrate8To9_preservesTracksAndPlaylistsWithAudioInfoDefaults() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(8) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                createV5Schema(db)
                VayuDatabase.MIGRATION_5_6.migrate(db)
                VayuDatabase.MIGRATION_6_7.migrate(db)
                VayuDatabase.MIGRATION_7_8.migrate(db)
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
                    404, 'content://media/external/audio/media/404', 'Track Four', 'Artist Four', 4,
                    'Album Four', 40, NULL, 'Classical', 4, 2024, 320000, 456789, 'audio/flac', 'FLAC',
                    'track_four.flac', 'Music/Classical/', 'Music/Classical', 1, 4000, 4000, 1, NULL, 1411000
                )
                """.trimIndent(),
            )
            db.execSQL(
                "INSERT INTO playlists (id, name, description, customCoverPath, createdAtMs, updatedAtMs) VALUES (2, 'Hi-Res', NULL, NULL, 500, 600)",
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
                VayuDatabase.MIGRATION_6_7,
                VayuDatabase.MIGRATION_7_8,
                VayuDatabase.MIGRATION_8_9,
                VayuDatabase.MIGRATION_9_10,
                VayuDatabase.MIGRATION_10_11,
            )
            .build()

        try {
            val openHelper = migratedDb.openHelper.writableDatabase
            openHelper.query("SELECT sampleRateHz, bitDepth, audioInfoChecked, bitrateBps FROM tracks WHERE mediaStoreId = 404").use { c ->
                assertTrue(c.moveToFirst())
                assertTrue(c.isNull(0))
                assertTrue(c.isNull(1))
                assertEquals(0, c.getInt(2))
                assertEquals(1411000, c.getInt(3))
            }
            openHelper.query("SELECT pinnedAt FROM playlists WHERE id = 2").use { c ->
                assertTrue(c.moveToFirst())
                assertTrue(c.isNull(0))
            }

            runBlocking {
                val unchecked = migratedDb.trackDao().getTracksNeedingAudioInfo(50)
                assertEquals(1, unchecked.size)
                assertEquals(404L, unchecked[0].mediaStoreId)

                migratedDb.trackDao().updateAudioInfo(
                    mediaStoreId = 404L,
                    sampleRateHz = 96_000,
                    bitDepth = 24,
                    bitrateBps = null,
                )
                assertTrue(migratedDb.trackDao().getTracksNeedingAudioInfo(50).isEmpty())
                val updated = migratedDb.trackDao().getTracksByIdsSync(listOf(404L)).first()
                assertEquals(96_000, updated.sampleRateHz)
                assertEquals(24, updated.bitDepth)
                assertEquals(true, updated.audioInfoChecked)
                assertEquals(1411000, updated.bitrateBps)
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
