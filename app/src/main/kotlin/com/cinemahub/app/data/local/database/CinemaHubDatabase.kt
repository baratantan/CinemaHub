package com.cinemahub.app.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.cinemahub.app.data.local.converters.Converters
import com.cinemahub.app.data.local.dao.FavoriteDao
import com.cinemahub.app.data.local.dao.MovieDao
import com.cinemahub.app.data.local.dao.SeriesDao
import com.cinemahub.app.data.local.dao.StremioAddonDao
import com.cinemahub.app.data.local.dao.WatchHistoryDao
import com.cinemahub.app.domain.model.Favorite
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.domain.model.Series
import com.cinemahub.app.domain.model.StremioAddonEntity
import com.cinemahub.app.domain.model.WatchHistory

@Database(
    entities = [
        Movie::class,
        Series::class,
        Favorite::class,
        WatchHistory::class,
        StremioAddonEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class CinemaHubDatabase : RoomDatabase() {
    abstract fun movieDao(): MovieDao
    abstract fun seriesDao(): SeriesDao
    abstract fun watchHistoryDao(): WatchHistoryDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun stremioAddonDao(): StremioAddonDao

    companion object {
        @Volatile private var INSTANCE: CinemaHubDatabase? = null

        fun getDatabase(context: Context): CinemaHubDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                CinemaHubDatabase::class.java,
                "cinemahub_database"
            )
                .fallbackToDestructiveMigration()
                .build()
                .also { INSTANCE = it }
        }
    }
}
