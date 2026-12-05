package com.cinemahub.app.di

import android.content.Context
import com.cinemahub.app.data.local.dao.FavoriteDao
import com.cinemahub.app.data.local.dao.MovieDao
import com.cinemahub.app.data.local.dao.SeriesDao
import com.cinemahub.app.data.local.dao.StremioAddonDao
import com.cinemahub.app.data.local.dao.WatchHistoryDao
import com.cinemahub.app.data.local.database.CinemaHubDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Singleton
    @Provides
    fun provideCinemaHubDatabase(
        @ApplicationContext context: Context
    ): CinemaHubDatabase = CinemaHubDatabase.getDatabase(context)

    @Provides
    @Singleton
    fun provideMovieDao(database: CinemaHubDatabase): MovieDao = database.movieDao()

    @Provides
    @Singleton
    fun provideSeriesDao(database: CinemaHubDatabase): SeriesDao = database.seriesDao()

    @Provides
    @Singleton
    fun provideWatchHistoryDao(database: CinemaHubDatabase): WatchHistoryDao = database.watchHistoryDao()

    @Provides
    @Singleton
    fun provideFavoriteDao(database: CinemaHubDatabase): FavoriteDao = database.favoriteDao()

    @Provides
    @Singleton
    fun provideStremioAddonDao(database: CinemaHubDatabase): StremioAddonDao = database.stremioAddonDao()
}
