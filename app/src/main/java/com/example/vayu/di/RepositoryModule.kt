package com.example.vayu.di

import com.example.vayu.core.model.StatsClock
import com.example.vayu.core.model.SystemStatsClock
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.LibraryRepositoryImpl
import com.example.vayu.data.repository.PlaylistRepository
import com.example.vayu.data.repository.PlaylistRepositoryImpl
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.data.repository.PreferencesRepositoryImpl
import com.example.vayu.ui.components.DefaultHeroTrackArtworkChecker
import com.example.vayu.ui.components.HeroTrackArtworkChecker
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindLibraryRepository(impl: LibraryRepositoryImpl): LibraryRepository

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: PreferencesRepositoryImpl): PreferencesRepository

    @Binds
    @Singleton
    abstract fun bindPlaylistRepository(impl: PlaylistRepositoryImpl): PlaylistRepository

    @Binds
    @Singleton
    abstract fun bindHeroTrackArtworkChecker(impl: DefaultHeroTrackArtworkChecker): HeroTrackArtworkChecker

    @Binds
    @Singleton
    abstract fun bindStatsClock(impl: SystemStatsClock): StatsClock
}
