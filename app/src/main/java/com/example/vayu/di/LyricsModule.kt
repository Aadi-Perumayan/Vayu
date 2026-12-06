package com.example.vayu.di

import com.example.vayu.lyrics.embedded.EmbeddedLyricsProvider
import com.example.vayu.lyrics.provider.LrcLibProvider
import com.example.vayu.lyrics.provider.LyricsOvhProvider
import com.example.vayu.lyrics.provider.LyricsProvider
import com.example.vayu.lyrics.provider.NetEaseLyricsProvider
import com.example.vayu.lyrics.repository.LyricsRepository
import com.example.vayu.lyrics.repository.LyricsRepositoryImpl
import com.example.vayu.lyrics.session.AndroidNetworkAvailabilityMonitor
import com.example.vayu.lyrics.session.NetworkAvailabilityMonitor
import com.example.vayu.lyrics.sidecar.SidecarLyricsProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class LyricsModule {

    @Binds
    @Singleton
    abstract fun bindLyricsRepository(impl: LyricsRepositoryImpl): LyricsRepository

    @Binds
    @Singleton
    abstract fun bindNetworkAvailabilityMonitor(
        impl: AndroidNetworkAvailabilityMonitor,
    ): NetworkAvailabilityMonitor

    @Binds
    @IntoSet
    abstract fun bindEmbeddedLyricsProvider(impl: EmbeddedLyricsProvider): LyricsProvider

    @Binds
    @IntoSet
    abstract fun bindSidecarLyricsProvider(impl: SidecarLyricsProvider): LyricsProvider

    @Binds
    @IntoSet
    abstract fun bindLrcLibProvider(impl: LrcLibProvider): LyricsProvider

    @Binds
    @IntoSet
    abstract fun bindNetEaseLyricsProvider(impl: NetEaseLyricsProvider): LyricsProvider

    @Binds
    @IntoSet
    abstract fun bindLyricsOvhProvider(impl: LyricsOvhProvider): LyricsProvider

    companion object {
        @Provides
        @Singleton
        fun provideLyricsOkHttpClient(): OkHttpClient =
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .writeTimeout(10, TimeUnit.SECONDS)
                .callTimeout(15, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()
    }
}
