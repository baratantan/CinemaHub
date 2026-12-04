package com.cinemahub.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.cinemahub.app.domain.model.Series
import kotlinx.coroutines.flow.Flow

@Dao
interface SeriesDao {
    @Query("SELECT * FROM series ORDER BY title COLLATE NOCASE") fun getAllSeries(): Flow<List<Series>>
    @Query("SELECT * FROM series WHERE id = :seriesId") fun getSeries(seriesId: String): Flow<Series?>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertSeries(series: Series)
    @Query("SELECT * FROM series WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' ORDER BY title COLLATE NOCASE") fun searchSeries(query: String): Flow<List<Series>>
}
