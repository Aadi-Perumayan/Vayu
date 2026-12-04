package com.example.vayu.di

import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.LibraryRepositoryImpl
import com.example.vayu.data.repository.PlaylistRepository
import com.example.vayu.data.repository.PlaylistRepositoryImpl
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.data.repository.PreferencesRepositoryImpl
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
}
