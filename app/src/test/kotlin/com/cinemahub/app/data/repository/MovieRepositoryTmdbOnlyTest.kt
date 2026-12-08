package com.cinemahub.app.data.repository

import android.content.ContextWrapper
import com.cinemahub.app.data.local.dao.FavoriteDao
import com.cinemahub.app.data.local.dao.MovieDao
import com.cinemahub.app.data.local.dao.SeriesDao
import com.cinemahub.app.data.local.dao.StremioAddonDao
import com.cinemahub.app.data.local.dao.WatchHistoryDao
import com.cinemahub.app.data.network.stremio.StremioAddonRepository
import com.cinemahub.app.data.network.stremio.StremioApiService
import com.cinemahub.app.data.network.stremio.StremioCatalogResponse
import com.cinemahub.app.data.network.stremio.StremioManifest
import com.cinemahub.app.data.network.stremio.StremioMetaResponse
import com.cinemahub.app.data.network.stremio.StremioStreamResponse
import com.cinemahub.app.data.network.stremio.StremioSubtitlesResponse
import com.cinemahub.app.data.network.tmdb.TmdbApiService
import com.cinemahub.app.data.network.tmdb.TmdbFindResponse
import com.cinemahub.app.data.network.tmdb.TmdbMovieDetailsResponse
import com.cinemahub.app.data.network.tmdb.TmdbMovieResult
import com.cinemahub.app.data.network.tmdb.TmdbPageResponse
import com.cinemahub.app.data.network.tmdb.TmdbSeasonResponse
import com.cinemahub.app.data.network.tmdb.TmdbTvDetailsResponse
import com.cinemahub.app.data.network.tmdb.TmdbTvPageResponse
import com.cinemahub.app.data.network.tmdb.TmdbTvResult
import com.cinemahub.app.domain.model.Favorite
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.domain.model.Series
import com.cinemahub.app.domain.model.StremioAddonEntity
import com.cinemahub.app.domain.model.WatchHistory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class MovieRepositoryTmdbOnlyTest {

    @Test
    fun `getAllMovies succeeds via TMDB even with zero Stremio addons installed`() = runBlocking {
        val stremioApi = TrackingStremioApiService()
        val movieDao = InMemoryMovieDao()
        val repository = buildRepository(
            tmdbApi = FakeTmdbApiService(),
            stremioApi = stremioApi,
            movieDao = movieDao
        )

        val movies = repository.getAllMovies().first()

        assertTrue(movies.isNotEmpty())
        assertTrue(movies.any { it.id == "101" && it.title == "TMDB Movie" })
        assertFalse(stremioApi.catalogCalled)
        assertFalse(stremioApi.metaCalled)
    }

    @Test
    fun `getAllMovies throws TMDB network error rather than falling back to Stremio when cache is empty`() = runBlocking {
        val stremioApi = TrackingStremioApiService()
        val repository = buildRepository(
            tmdbApi = FakeTmdbApiService(failWith = IOException("TMDB proxy unreachable")),
            stremioApi = stremioApi,
            movieDao = InMemoryMovieDao()
        )

        var thrown: Throwable? = null
        try {
            repository.getAllMovies().first()
        } catch (t: Throwable) {
            thrown = t
        }

        assertTrue(thrown is IOException)
        assertEquals("TMDB proxy unreachable", thrown?.message)
        assertFalse(stremioApi.catalogCalled)
    }

    @Test
    fun `searchMovies queries TMDB exclusively and never calls Stremio catalog search`() = runBlocking {
        val stremioApi = TrackingStremioApiService()
        val repository = buildRepository(
            tmdbApi = FakeTmdbApiService(),
            stremioApi = stremioApi,
            movieDao = InMemoryMovieDao()
        )

        val results = repository.searchMovies("TMDB").first()

        assertEquals(2, results.size)
        assertTrue(results.any { it.title == "TMDB Movie" })
        assertTrue(results.any { it.title == "TMDB Series" })
        assertFalse(stremioApi.catalogCalled)
    }

    @Test
    fun `fetchHomeCatalogStructured populates arabicMovies and arabicSeries and excludes ar from foreign lists`() = runBlocking {
        val tmdbApi = FakeTmdbApiService()
        val repository = buildRepository(
            tmdbApi = tmdbApi,
            stremioApi = TrackingStremioApiService(),
            movieDao = InMemoryMovieDao()
        )

        val res = repository.fetchHomeCatalogStructured()

        assertTrue(res.arabicMovies.any { it.id == "303" && it.title == "فيلم عربي" && it.type == "movie" })
        assertTrue(res.arabicSeries.any { it.id == "404" && it.title == "مسلسل عربي" && it.type == "series" })
        assertTrue(res.popularMovies.none { it.id == "303" })
        assertTrue(res.popularSeries.none { it.id == "404" })
    }

    @Test
    fun `fetchPaginatedCatalog filters arabic and foreign content cleanly`() = runBlocking {
        val tmdbApi = FakeTmdbApiService()
        val repository = buildRepository(
            tmdbApi = tmdbApi,
            stremioApi = TrackingStremioApiService(),
            movieDao = InMemoryMovieDao()
        )

        val arabicMovies = repository.fetchPaginatedCatalog(mode = "arabic_movies", page = 1)
        val foreignMovies = repository.fetchPaginatedCatalog(mode = "foreign_movies", page = 1)
        val arabicSeries = repository.fetchPaginatedCatalog(mode = "arabic_series", page = 1)
        val foreignSeries = repository.fetchPaginatedCatalog(mode = "foreign_series", page = 1)

        assertTrue(arabicMovies.items.any { it.id == "303" })
        assertTrue(foreignMovies.items.none { it.id == "303" })
        assertTrue(foreignMovies.items.any { it.id == "101" })
        assertTrue(arabicSeries.items.any { it.id == "404" })
        assertTrue(foreignSeries.items.none { it.id == "404" })
        assertTrue(foreignSeries.items.any { it.id == "202" })
    }

    @Test
    fun `fetchPaginatedCatalog forwards selected category genre across subpage modes`() = runBlocking {
        val tmdbApi = FakeTmdbApiService()
        val repository = buildRepository(
            tmdbApi = tmdbApi,
            stremioApi = TrackingStremioApiService(),
            movieDao = InMemoryMovieDao()
        )

        repository.fetchPaginatedCatalog(mode = "foreign_movies", categoryName = "action", page = 1)
        assertEquals("28", tmdbApi.lastMovieGenreIds)

        repository.fetchPaginatedCatalog(mode = "arabic_movies", categoryName = "drama", page = 1)
        assertEquals("18", tmdbApi.lastMovieGenreIds)

        repository.fetchPaginatedCatalog(mode = "foreign_series", categoryName = "comedy", page = 1)
        assertEquals("35", tmdbApi.lastTvGenreIds)

        repository.fetchPaginatedCatalog(mode = "arabic_series", categoryName = "crime", page = 1)
        assertEquals("80", tmdbApi.lastTvGenreIds)

        repository.fetchPaginatedCatalog(mode = "anime", categoryName = "action", page = 1)
        assertEquals("16,10759", tmdbApi.lastTvGenreIds)
    }

    private fun buildRepository(
        tmdbApi: TmdbApiService,
        stremioApi: StremioApiService,
        movieDao: MovieDao
    ): MovieRepositoryImpl {
        val favoriteDao = InMemoryFavoriteDao()
        val addonsRepo = StremioAddonRepository(
            context = ContextWrapper(null),
            addonDao = EmptyAddonDao(),
            api = stremioApi,
            movieDao = movieDao,
            seriesDao = EmptySeriesDao(),
            favoriteDao = favoriteDao,
            watchHistoryDao = EmptyWatchHistoryDao()
        )
        return MovieRepositoryImpl(
            movieDao = movieDao,
            favoriteDao = favoriteDao,
            tmdbApi = tmdbApi,
            addons = addonsRepo
        )
    }

    private class FakeTmdbApiService(
        private val failWith: Throwable? = null,
        private val reportedTotalPages: Int = 1
    ) : TmdbApiService {
        private fun checkFailure() {
            failWith?.let { throw it }
        }

        private val sampleMovie = TmdbMovieResult(
            id = 101,
            title = "TMDB Movie",
            overview = "Overview",
            release_date = "2025-01-01",
            vote_average = 8.1,
            original_language = "en"
        )
        private val sampleArabicMovie = TmdbMovieResult(
            id = 303,
            title = "فيلم عربي",
            overview = "ملخص",
            release_date = "2025-03-01",
            vote_average = 7.9,
            original_language = "ar"
        )
        private val sampleSeries = TmdbTvResult(
            id = 202,
            name = "TMDB Series",
            overview = "Series Overview",
            first_air_date = "2025-02-01",
            vote_average = 8.4,
            original_language = "en"
        )
        private val sampleArabicSeries = TmdbTvResult(
            id = 404,
            name = "مسلسل عربي",
            overview = "ملخص المسلسل",
            first_air_date = "2025-04-01",
            vote_average = 8.2,
            original_language = "ar"
        )

        override suspend fun getPopularMovies(language: String, page: Int): TmdbPageResponse {
            checkFailure(); return TmdbPageResponse(page = page, results = listOf(sampleMovie, sampleArabicMovie), total_pages = reportedTotalPages)
        }
        override suspend fun getTopRatedMovies(language: String, page: Int): TmdbPageResponse {
            checkFailure(); return TmdbPageResponse(page = page, results = listOf(sampleMovie), total_pages = reportedTotalPages)
        }
        override suspend fun getTrendingMovies(language: String, page: Int): TmdbPageResponse {
            checkFailure(); return TmdbPageResponse(page = page, results = listOf(sampleMovie), total_pages = reportedTotalPages)
        }
        override suspend fun getPopularSeries(language: String, page: Int): TmdbTvPageResponse {
            checkFailure(); return TmdbTvPageResponse(page = page, results = listOf(sampleSeries, sampleArabicSeries), total_pages = reportedTotalPages)
        }
        override suspend fun getTopRatedSeries(language: String, page: Int): TmdbTvPageResponse {
            checkFailure(); return TmdbTvPageResponse(page = page, results = listOf(sampleSeries), total_pages = reportedTotalPages)
        }
        override suspend fun getTrendingSeries(language: String, page: Int): TmdbTvPageResponse {
            checkFailure(); return TmdbTvPageResponse(page = page, results = listOf(sampleSeries), total_pages = reportedTotalPages)
        }
        override suspend fun getLatestSeries(language: String, page: Int): TmdbTvPageResponse {
            checkFailure(); return TmdbTvPageResponse(page = page, results = listOf(sampleSeries), total_pages = reportedTotalPages)
        }
        var lastMovieGenreIds: String? = null
        var lastTvGenreIds: String? = null

        override suspend fun discoverMovies(language: String, genreIds: String?, originalLanguage: String?, sortBy: String, minVotes: Int?, page: Int): TmdbPageResponse {
            checkFailure()
            lastMovieGenreIds = genreIds
            return if (originalLanguage == "ar") {
                TmdbPageResponse(page = page, results = listOf(sampleArabicMovie), total_pages = reportedTotalPages)
            } else {
                TmdbPageResponse(page = page, results = listOf(sampleMovie), total_pages = reportedTotalPages)
            }
        }
        override suspend fun discoverSeries(language: String, genreIds: String?, originalLanguage: String?, sortBy: String, minVotes: Int?, page: Int): TmdbTvPageResponse {
            checkFailure()
            lastTvGenreIds = genreIds
            return if (originalLanguage == "ar") {
                TmdbTvPageResponse(page = page, results = listOf(sampleArabicSeries), total_pages = reportedTotalPages)
            } else {
                TmdbTvPageResponse(page = page, results = listOf(sampleSeries), total_pages = reportedTotalPages)
            }
        }
        override suspend fun getAnimeSeries(language: String, genreId: Int, originalLanguage: String, sortBy: String, page: Int): TmdbTvPageResponse {
            checkFailure(); return TmdbTvPageResponse(page = page, results = emptyList(), total_pages = reportedTotalPages)
        }
        override suspend fun searchMovies(query: String, language: String, page: Int, includeAdult: Boolean): TmdbPageResponse {
            checkFailure(); return TmdbPageResponse(page = page, results = listOf(sampleMovie), total_pages = reportedTotalPages)
        }
        override suspend fun searchSeries(query: String, language: String, page: Int, includeAdult: Boolean): TmdbTvPageResponse {
            checkFailure(); return TmdbTvPageResponse(page = page, results = listOf(sampleSeries), total_pages = reportedTotalPages)
        }
        override suspend fun getMovieDetails(movieId: Int, language: String, appendToResponse: String, includeVideoLanguage: String): TmdbMovieDetailsResponse {
            checkFailure(); return TmdbMovieDetailsResponse(id = movieId, title = "TMDB Movie")
        }
        override suspend fun getTvDetails(tvId: Int, language: String, appendToResponse: String, includeVideoLanguage: String): TmdbTvDetailsResponse {
            checkFailure(); return TmdbTvDetailsResponse(id = tvId, name = "TMDB Series")
        }
        override suspend fun getTvSeasonDetails(tvId: Int, seasonNumber: Int, language: String): TmdbSeasonResponse {
            checkFailure(); return TmdbSeasonResponse(season_number = seasonNumber)
        }
        override suspend fun findByExternalId(externalId: String, externalSource: String, language: String): TmdbFindResponse {
            checkFailure(); return TmdbFindResponse(movie_results = listOf(sampleMovie))
        }
    }

    private class TrackingStremioApiService : StremioApiService {
        var catalogCalled = false
        var metaCalled = false

        override suspend fun getManifest(manifestUrl: String): StremioManifest = StremioManifest()
        override suspend fun getStreams(streamUrl: String): StremioStreamResponse = StremioStreamResponse()
        override suspend fun getSubtitles(subtitlesUrl: String): StremioSubtitlesResponse = StremioSubtitlesResponse()
        override suspend fun getCatalog(catalogUrl: String): StremioCatalogResponse {
            catalogCalled = true
            return StremioCatalogResponse()
        }
        override suspend fun getMeta(metaUrl: String): StremioMetaResponse {
            metaCalled = true
            return StremioMetaResponse()
        }
    }

    private class InMemoryMovieDao : MovieDao {
        private val items = mutableListOf<Movie>()
        private val state = MutableStateFlow<List<Movie>>(emptyList())
        override fun getAllMovies(): Flow<List<Movie>> = state
        override fun getMovie(movieId: String, itemType: String): Flow<Movie?> =
            state.map { list -> list.firstOrNull { it.id == movieId && it.type == itemType } }
        override suspend fun insertMovie(movie: Movie) {
            items.removeAll { it.id == movie.id && it.type == movie.type }
            items.add(movie)
            state.value = items.toList()
        }
        override suspend fun updateMovie(movie: Movie) = insertMovie(movie)
        override fun searchMovies(query: String): Flow<List<Movie>> =
            state.map { list -> list.filter { it.title.contains(query, ignoreCase = true) } }
        override suspend fun deleteByAddon(addonKeys: List<String>, baseUrlPrefix: String) = Unit
    }

    private class InMemoryFavoriteDao : FavoriteDao {
        private val state = MutableStateFlow<List<Favorite>>(emptyList())
        override suspend fun addFavorite(favorite: Favorite) = Unit
        override suspend fun deleteFavoriteById(favoriteId: String, itemType: String) = Unit
        override fun isFavorite(itemId: String, itemType: String): Flow<Boolean> = MutableStateFlow(false)
        override fun getFavorites(): Flow<List<Favorite>> = state
        override suspend fun deleteByAddonKeys(addonKeys: List<String>) = Unit
        override suspend fun deleteChannelsByIds(channelIds: List<String>) = Unit
    }

    private class EmptyAddonDao : StremioAddonDao {
        private val state = MutableStateFlow<List<StremioAddonEntity>>(emptyList())
        override fun observeAllAddons(): Flow<List<StremioAddonEntity>> = state
        override fun observeEnabledAddons(): Flow<List<StremioAddonEntity>> = state
        override suspend fun getEnabledAddons(): List<StremioAddonEntity> = emptyList()
        override suspend fun getAllAddons(): List<StremioAddonEntity> = emptyList()
        override suspend fun getAddonByBaseUrl(baseUrl: String): StremioAddonEntity? = null
        override suspend fun countAddons(): Int = 0
        override suspend fun upsertAddon(addon: StremioAddonEntity) = Unit
        override suspend fun upsertAll(addons: List<StremioAddonEntity>) = Unit
        override suspend fun setAddonEnabled(baseUrl: String, enabled: Boolean) = Unit
        override suspend fun deleteAddon(baseUrl: String) = Unit
    }

    private class EmptySeriesDao : SeriesDao {
        private val state = MutableStateFlow<List<Series>>(emptyList())
        override fun getAllSeries(): Flow<List<Series>> = state
        override fun getSeries(seriesId: String): Flow<Series?> = MutableStateFlow(null)
        override suspend fun insertSeries(series: Series) = Unit
        override fun searchSeries(query: String): Flow<List<Series>> = state
        override suspend fun deleteByAddon(addonKeys: List<String>, baseUrlPrefix: String) = Unit
    }

    private class EmptyWatchHistoryDao : WatchHistoryDao {
        private val state = MutableStateFlow<List<WatchHistory>>(emptyList())
        override fun getWatchHistory(): Flow<List<WatchHistory>> = state
        override suspend fun addHistory(item: WatchHistory) = Unit
        override suspend fun clearHistory() = Unit
        override fun getHistoryByItem(itemId: String, itemType: String): Flow<WatchHistory?> = MutableStateFlow(null)
        override suspend fun getHistoryByItemOnce(itemId: String, itemType: String): WatchHistory? = null
        override suspend fun deleteByAddon(addonKeys: List<String>, baseUrlPrefix: String) = Unit
        override suspend fun deleteChannelsByIds(channelIds: List<String>) = Unit
    }
}
