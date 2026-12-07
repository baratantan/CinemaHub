package com.cinemahub.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.cinemahub.app.domain.model.Movie
import kotlinx.coroutines.flow.Flow

@Dao
interface MovieDao {
    @Query("SELECT * FROM movies ORDER BY title COLLATE NOCASE") fun getAllMovies(): Flow<List<Movie>>
    @Query("SELECT * FROM movies WHERE id = :movieId AND type = :itemType LIMIT 1") fun getMovie(movieId: String, itemType: String): Flow<Movie?>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertMovie(movie: Movie)
    @Update suspend fun updateMovie(movie: Movie)
    @Query("SELECT * FROM movies WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' ORDER BY title COLLATE NOCASE") fun searchMovies(query: String): Flow<List<Movie>>
    @Query("DELETE FROM movies WHERE sourceAddonUrl IN (:addonKeys) OR (:baseUrlPrefix != '' AND videoUrl IS NOT NULL AND videoUrl LIKE :baseUrlPrefix || '%')")
    suspend fun deleteByAddon(addonKeys: List<String>, baseUrlPrefix: String)
}
