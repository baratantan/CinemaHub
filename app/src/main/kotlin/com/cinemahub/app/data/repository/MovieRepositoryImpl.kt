package com.cinemahub.app.data.repository

import com.cinemahub.app.data.local.dao.FavoriteDao
import com.cinemahub.app.data.local.dao.MovieDao
import com.cinemahub.app.data.network.stremio.StremioAddonRepository
import com.cinemahub.app.domain.model.Favorite
import com.cinemahub.app.domain.model.Movie
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

/** App content repository backed by configured Stremio addons. */
class MovieRepositoryImpl @Inject constructor(
    private val movieDao: MovieDao,
    private val favoriteDao: FavoriteDao,
    private val addons: StremioAddonRepository
) {
    /** Do not emit cached catalog content: the home screen reflects successful live addon responses only. */
    fun getAllMovies(): Flow<List<Movie>> = flow {
        val remote = addons.fetchHomeCatalogs()
        remote.forEach { movieDao.insertMovie(it) }
        emit(remote)
    }

    suspend fun fetchTrendingMovies(): List<Movie> = addons.fetchHomeCatalogs().filter { it.type == "movie" }

    suspend fun fetchLatestSeries(): List<Movie> = addons.fetchHomeCatalogs().filter { it.type == "series" }

    suspend fun fetchAnime(): List<Movie> = addons.fetchHomeCatalogs().filter {
        it.type == "anime" || it.type == "series" && it.genre.any { genre -> genre.contains("anime", true) }
    }

    /** Resolve metadata from addons only; a failed network lookup must not surface stale placeholder content. */
    fun getMovie(movieId: String, type: String): Flow<Movie?> = flow {
        val metadata = addons.getMeta(movieId, type)
        if (metadata != null) movieDao.insertMovie(metadata)
        emit(metadata)
    }

    fun searchMovies(query: String): Flow<List<Movie>> = flow {
        val normalized = query.trim()
        if (normalized.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emit(addons.search(normalized).also { list -> list.forEach { movieDao.insertMovie(it) } })
    }

    suspend fun addToFavorites(movie: Movie) =
        favoriteDao.addFavorite(Favorite(movie.id, movie.title, movie.posterUrl, movie.type))

    suspend fun removeFromFavorites(movieId: String, type: String) = favoriteDao.deleteFavoriteById(movieId, type)

    fun isFavorite(movieId: String, type: String): Flow<Boolean> = favoriteDao.isFavorite(movieId, type)

    suspend fun insertMovie(movie: Movie) = movieDao.insertMovie(movie)
}
