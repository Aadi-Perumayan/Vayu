package com.example.vayu.di

import android.content.Context
import androidx.room.Room
import com.example.vayu.data.local.db.FavoriteDao
import com.example.vayu.data.local.db.LyricsDao
import com.example.vayu.data.local.db.LyricsOffsetDao
import com.example.vayu.data.local.db.PlayHistoryDao
import com.example.vayu.data.local.db.PlaybackHistoryDao
import com.example.vayu.data.local.db.PlaylistDao
import com.example.vayu.data.local.db.QueueDao
import com.example.vayu.data.local.db.RecentPlayDao
import com.example.vayu.data.local.db.SavedPositionDao
import com.example.vayu.data.local.db.TrackDao
import com.example.vayu.data.local.db.TrackFingerprintDao
import com.example.vayu.data.local.db.VayuDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideVayuDatabase(
        @ApplicationContext context: Context,
    ): VayuDatabase = Room.databaseBuilder(
        context,
        VayuDatabase::class.java,
        "vayu_library.db",
    )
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

    @Provides
    fun provideTrackDao(database: VayuDatabase): TrackDao = database.trackDao()

    @Provides
    fun provideQueueDao(database: VayuDatabase): QueueDao = database.queueDao()

    @Provides
    fun provideRecentPlayDao(database: VayuDatabase): RecentPlayDao = database.recentPlayDao()

    @Provides
    fun provideFavoriteDao(database: VayuDatabase): FavoriteDao = database.favoriteDao()

    @Provides
    fun providePlaybackHistoryDao(database: VayuDatabase): PlaybackHistoryDao = database.playbackHistoryDao()

    @Provides
    fun providePlayHistoryDao(database: VayuDatabase): PlayHistoryDao = database.playHistoryDao()

    @Provides
    fun providePlaylistDao(database: VayuDatabase): PlaylistDao = database.playlistDao()

    @Provides
    fun provideLyricsDao(database: VayuDatabase): LyricsDao = database.lyricsDao()

    @Provides
    fun provideSavedPositionDao(database: VayuDatabase): SavedPositionDao = database.savedPositionDao()

    @Provides
    fun provideLyricsOffsetDao(database: VayuDatabase): LyricsOffsetDao = database.lyricsOffsetDao()

    @Provides
    fun provideTrackFingerprintDao(database: VayuDatabase): TrackFingerprintDao = database.trackFingerprintDao()
}
