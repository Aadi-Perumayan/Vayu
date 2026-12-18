package com.example.vayu.widget

import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PreferencesRepository
import com.example.vayu.playback.PlaybackPersistenceManager
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun libraryRepository(): LibraryRepository
    fun preferencesRepository(): PreferencesRepository
    fun playbackPersistenceManager(): PlaybackPersistenceManager
    fun widgetStateStore(): WidgetStateStore
    fun widgetCoverCache(): WidgetCoverCache
    fun widgetUpdater(): VayuWidgetUpdater
}
