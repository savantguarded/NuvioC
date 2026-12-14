package com.nuvio.tv.core.di

import com.nuvio.tv.data.remote.api.NuvioCActivityTmdbApi
import com.nuvio.tv.data.remote.api.NuvioCActivityTraktApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton
import retrofit2.Retrofit

// [fork] Nuvio C round 84 ACTIVITY: the Activity page's Trakt / TMDB calls, on the app's own Retrofits.
@Module
@InstallIn(SingletonComponent::class)
object NuvioCActivityModule {
    @Provides
    @Singleton
    fun provideActivityTraktApi(@Named("trakt") retrofit: Retrofit): NuvioCActivityTraktApi =
        retrofit.create(NuvioCActivityTraktApi::class.java)

    @Provides
    @Singleton
    fun provideActivityTmdbApi(@Named("tmdb") retrofit: Retrofit): NuvioCActivityTmdbApi =
        retrofit.create(NuvioCActivityTmdbApi::class.java)
}
