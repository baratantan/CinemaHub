package com.cinemahub.app.data.repository

import com.cinemahub.app.data.local.dao.FavoriteDao
import com.cinemahub.app.data.local.dao.MovieDao
import com.cinemahub.app.data.network.stremio.CastMemberInfo
import com.cinemahub.app.data.network.stremio.EpisodeInfo
import com.cinemahub.app.data.network.stremio.MediaDetailsResult
import com.cinemahub.app.data.network.stremio.SeasonInfo
import com.cinemahub.app.data.network.stremio.StremioAddonRepository
import com.cinemahub.app.data.network.stremio.TrailerInfo
import com.cinemahub.app.data.network.tmdb.TmdbApiService
import com.cinemahub.app.data.network.tmdb.TmdbCastMember
import com.cinemahub.app.data.network.tmdb.TmdbVideoItem
import com.cinemahub.app.data.network.tmdb.toTmdbImageUrl
import com.cinemahub.app.domain.model.Favorite
import com.cinemahub.app.domain.model.Movie
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

data class CatalogFetchResult(
    val trendingMovies: List<Movie> = emptyList(),
    val popularMovies: List<Movie> = emptyList(),
    val topRatedMovies: List<Movie> = emptyList(),
    val trendingSeries: List<Movie> = emptyList(),
    val popularSeries: List<Movie> = emptyList(),
    val topRatedSeries: List<Movie> = emptyList(),
    val anime: List<Movie> = emptyList(),
    val combined: List<Movie> = emptyList()
)

data class PaginatedCatalogResult(
    val items: List<Movie> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 1,
    val hasMore: Boolean = false
)

/**
 * Primary media catalog & metadata repository.
 * Uses TMDB API via Cloudflare Worker proxy for catalog discovery, search, movie/TV details,
 * seasons/episodes, and IMDb ID resolution, with fallback to enabled Stremio catalog addons.
 */
@Singleton
class MovieRepositoryImpl @Inject constructor(
    private val movieDao: MovieDao,
    private val favoriteDao: FavoriteDao,
    private val tmdbApi: TmdbApiService,
    private val addons: StremioAddonRepository
) {
    fun getAllMovies(): Flow<List<Movie>> = flow {
        addons.ensureSeeded()
        val items = fetchTmdbHomeCatalog()
        items.forEach { movieDao.insertMovie(it) }
        emit(items)
    }

    private suspend fun fetchTmdbHomeCatalog(): List<Movie> = coroutineScope {
        val trendingDeferred = async {
            runCatching { tmdbApi.getTrendingMovies().results.map { it.toMovie() } }
                .getOrElse { if (it is CancellationException) throw it else emptyList() }
        }
        val popularDeferred = async {
            runCatching { tmdbApi.getPopularMovies().results.map { it.toMovie() } }
                .getOrElse { if (it is CancellationException) throw it else emptyList() }
        }
        val topRatedDeferred = async {
            runCatching { tmdbApi.getTopRatedMovies().results.map { it.toMovie() } }
                .getOrElse { if (it is CancellationException) throw it else emptyList() }
        }
        val seriesDeferred = async {
            runCatching { tmdbApi.getTrendingSeries().results.map { it.toCatalogMovie() } }
                .getOrElse { if (it is CancellationException) throw it else emptyList() }
        }
        val latestSeriesDeferred = async {
            runCatching { tmdbApi.getLatestSeries().results.map { it.toCatalogMovie() } }
                .getOrElse { if (it is CancellationException) throw it else emptyList() }
        }
        val animeDeferred = async {
            runCatching {
                tmdbApi.getAnimeSeries().results.map { it.toCatalogMovie().copy(type = "anime") }
            }.getOrElse { if (it is CancellationException) throw it else emptyList() }
        }

        val combined = (
            trendingDeferred.await() +
                popularDeferred.await() +
                topRatedDeferred.await() +
                seriesDeferred.await() +
                latestSeriesDeferred.await() +
                animeDeferred.await()
            ).distinctBy { "${it.type}:${it.id}" }

        if (combined.isEmpty()) {
            // Fallback to Stremio catalogs if TMDB proxy returned nothing or failed
            addons.fetchHomeCatalogs()
        } else {
            combined
        }
    }

    suspend fun fetchCatalogByCategory(
        category: String,
        includeMovies: Boolean,
        includeSeries: Boolean,
        movieSortBy: String,
        tvSortBy: String
    ): CatalogFetchResult = coroutineScope {
        var lastError: Throwable? = null

        suspend fun <T> safeCall(block: suspend () -> T): T? {
            return try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (t: Throwable) {
                lastError = t
                null
            }
        }

        val isMoviesTab = category == "أفلام" || (category == "الكل" && includeMovies && !includeSeries)
        val isSeriesTab = category == "مسلسلات" || (category == "الكل" && !includeMovies && includeSeries)
        val isAllTab = category == "الكل" && includeMovies && includeSeries
        val isAnimeTab = category == "أنمي"

        val result = when {
            isMoviesTab -> {
                val trendingDef = async {
                    safeCall {
                        if (movieSortBy == "popularity.desc") {
                            tmdbApi.getTrendingMovies().results.map { it.toMovie() }
                        } else {
                            tmdbApi.discoverMovies(
                                sortBy = movieSortBy,
                                minVotes = if (movieSortBy == "vote_average.desc") 50 else null
                            ).results.map { it.toMovie() }
                        }
                    }.orEmpty()
                }
                val popularDef = async {
                    safeCall { tmdbApi.getPopularMovies().results.map { it.toMovie() } }.orEmpty()
                }
                val topRatedDef = async {
                    safeCall { tmdbApi.getTopRatedMovies().results.map { it.toMovie() } }.orEmpty()
                }
                val trending = trendingDef.await()
                val popular = popularDef.await()
                val topRated = topRatedDef.await()
                val combined = (trending + popular + topRated).distinctBy { "${it.type}:${it.id}" }
                CatalogFetchResult(
                    trendingMovies = trending.ifEmpty { popular },
                    popularMovies = popular,
                    topRatedMovies = topRated,
                    combined = combined
                )
            }

            isSeriesTab -> {
                val trendingDef = async {
                    safeCall {
                        if (tvSortBy == "popularity.desc") {
                            tmdbApi.getTrendingSeries().results.map { it.toCatalogMovie() }
                        } else {
                            tmdbApi.discoverSeries(
                                sortBy = tvSortBy,
                                minVotes = if (tvSortBy == "vote_average.desc") 50 else null
                            ).results.map { it.toCatalogMovie() }
                        }
                    }.orEmpty()
                }
                val popularDef = async {
                    safeCall { tmdbApi.getPopularSeries().results.map { it.toCatalogMovie() } }.orEmpty()
                }
                val topRatedDef = async {
                    safeCall { tmdbApi.getTopRatedSeries().results.map { it.toCatalogMovie() } }.orEmpty()
                }
                val trending = trendingDef.await()
                val popular = popularDef.await()
                val topRated = topRatedDef.await()
                val combined = (trending + popular + topRated).distinctBy { "${it.type}:${it.id}" }
                CatalogFetchResult(
                    trendingSeries = trending.ifEmpty { popular },
                    popularSeries = popular,
                    topRatedSeries = topRated,
                    combined = combined
                )
            }

            isAllTab -> {
                val trendingMDef = async { safeCall { tmdbApi.getTrendingMovies().results.map { it.toMovie() } }.orEmpty() }
                val popularMDef = async { safeCall { tmdbApi.getPopularMovies().results.map { it.toMovie() } }.orEmpty() }
                val topRatedMDef = async { safeCall { tmdbApi.getTopRatedMovies().results.map { it.toMovie() } }.orEmpty() }
                val trendingSDef = async { safeCall { tmdbApi.getTrendingSeries().results.map { it.toCatalogMovie() } }.orEmpty() }
                val popularSDef = async { safeCall { tmdbApi.getPopularSeries().results.map { it.toCatalogMovie() } }.orEmpty() }
                val topRatedSDef = async { safeCall { tmdbApi.getTopRatedSeries().results.map { it.toCatalogMovie() } }.orEmpty() }
                val animeDef = async {
                    safeCall {
                        tmdbApi.getAnimeSeries(sortBy = tvSortBy).results.map { it.toCatalogMovie().copy(type = "anime") }
                    }.orEmpty()
                }

                val trendingM = trendingMDef.await()
                val popularM = popularMDef.await()
                val topRatedM = topRatedMDef.await()
                val trendingS = trendingSDef.await()
                val popularS = popularSDef.await()
                val topRatedS = topRatedSDef.await()
                val animeList = animeDef.await()
                val combined = (trendingM + popularM + topRatedM + trendingS + popularS + topRatedS + animeList)
                    .distinctBy { "${it.type}:${it.id}" }
                CatalogFetchResult(
                    trendingMovies = (trendingM + popularM).distinctBy { it.id },
                    popularMovies = popularM,
                    topRatedMovies = topRatedM,
                    trendingSeries = (trendingS + popularS).distinctBy { it.id },
                    popularSeries = popularS,
                    topRatedSeries = topRatedS,
                    anime = animeList,
                    combined = combined
                )
            }

            isAnimeTab -> {
                val animeDef = async {
                    safeCall {
                        tmdbApi.discoverSeries(
                            genreIds = "16",
                            originalLanguage = "ja",
                            sortBy = tvSortBy,
                            minVotes = if (tvSortBy == "vote_average.desc") 30 else null
                        ).results.map { it.toCatalogMovie().copy(type = "anime") }
                    }.orEmpty()
                }
                val animeList = animeDef.await()
                CatalogFetchResult(
                    anime = animeList,
                    combined = animeList
                )
            }

            else -> {
                val movieGenreId = MOVIE_GENRE_MAP[category]
                val tvGenreId = TV_GENRE_MAP[category]
                val movieMinVotes = if (movieSortBy == "vote_average.desc") 50 else null
                val tvMinVotes = if (tvSortBy == "vote_average.desc") 30 else null

                val moviesDef = if (includeMovies && movieGenreId != null) {
                    async {
                        safeCall {
                            tmdbApi.discoverMovies(
                                genreIds = movieGenreId,
                                sortBy = movieSortBy,
                                minVotes = movieMinVotes
                            ).results.map { it.toMovie() }
                        }.orEmpty()
                    }
                } else null

                val seriesDef = if (includeSeries && tvGenreId != null) {
                    async {
                        safeCall {
                            tmdbApi.discoverSeries(
                                genreIds = tvGenreId,
                                sortBy = tvSortBy,
                                minVotes = tvMinVotes
                            ).results.map { it.toCatalogMovie() }
                        }.orEmpty()
                    }
                } else null

                val movies = moviesDef?.await().orEmpty()
                val series = seriesDef?.await().orEmpty()
                val combined = (movies + series).distinctBy { "${it.type}:${it.id}" }
                CatalogFetchResult(
                    trendingMovies = movies,
                    trendingSeries = series,
                    topRatedMovies = movies.filter { it.rating > 0.0 }.sortedByDescending { it.rating },
                    topRatedSeries = series.filter { it.rating > 0.0 }.sortedByDescending { it.rating },
                    combined = combined
                )
            }
        }

        if (result.combined.isNotEmpty()) {
            result.combined.forEach { movieDao.insertMovie(it) }
            return@coroutineScope result
        }

        // Local Room cache fallback if TMDB returned empty or failed
        val cached = movieDao.getAllMovies().firstOrNull().orEmpty()
        val filteredCached = filterCachedCatalog(
            cached = cached,
            category = category,
            includeMovies = includeMovies,
            includeSeries = includeSeries
        )
        if (filteredCached.isNotEmpty()) {
            val cachedMovies = filteredCached.filter { it.type == "movie" }
            val cachedSeries = filteredCached.filter { it.type == "series" || it.type == "anime" }
            val cachedAnime = filteredCached.filter { it.type == "anime" }
            return@coroutineScope CatalogFetchResult(
                trendingMovies = cachedMovies,
                trendingSeries = cachedSeries,
                topRatedMovies = cachedMovies.sortedByDescending { it.rating },
                topRatedSeries = cachedSeries.sortedByDescending { it.rating },
                anime = cachedAnime,
                combined = filteredCached
            )
        }

        if (lastError != null) {
            throw lastError as Throwable
        }
        result
    }

    private fun filterCachedCatalog(
        cached: List<Movie>,
        category: String,
        includeMovies: Boolean,
        includeSeries: Boolean
    ): List<Movie> {
        if (cached.isEmpty()) return emptyList()
        return cached.filter { movie ->
            val typeMatch = when {
                category == "أفلام" -> movie.type == "movie"
                category == "مسلسلات" -> movie.type == "series" || movie.type == "anime"
                category == "أنمي" -> movie.type == "anime" || movie.genre.any { it.contains("أنمي") || it.contains("anime", true) }
                else -> (includeMovies && movie.type == "movie") || (includeSeries && (movie.type == "series" || movie.type == "anime"))
            }
            val genreMatch = when (category) {
                "الكل", "أفلام", "مسلسلات", "أنمي" -> true
                else -> movie.genre.any { it.contains(category, ignoreCase = true) }
            }
            typeMatch && genreMatch
        }
    }

    suspend fun fetchPaginatedCatalog(
        mode: String,
        categoryName: String = "",
        page: Int = 1,
        movieSortBy: String = "popularity.desc",
        tvSortBy: String = "popularity.desc",
        includeMovies: Boolean = true,
        includeSeries: Boolean = true
    ): PaginatedCatalogResult = coroutineScope {
        var lastError: Throwable? = null

        suspend fun <T> safeCall(block: suspend () -> T): T? {
            return try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (t: Throwable) {
                lastError = t
                null
            }
        }

        val result = when (mode) {
            "movies" -> {
                val response = safeCall {
                    when (movieSortBy) {
                        "popularity.desc" -> tmdbApi.getPopularMovies(page = page)
                        "vote_average.desc" -> tmdbApi.getTopRatedMovies(page = page)
                        else -> tmdbApi.discoverMovies(
                            sortBy = movieSortBy,
                            minVotes = 15,
                            page = page
                        )
                    }
                }
                val items = response?.results.orEmpty()
                    .filter { !it.poster_path.isNullOrBlank() || it.title.isNotBlank() }
                    .map { it.toMovie() }
                val totalPages = response?.total_pages ?: 1
                PaginatedCatalogResult(
                    items = items,
                    page = page,
                    totalPages = totalPages,
                    hasMore = page < totalPages && items.isNotEmpty()
                )
            }

            "series" -> {
                val response = safeCall {
                    when (tvSortBy) {
                        "popularity.desc" -> tmdbApi.getPopularSeries(page = page)
                        "vote_average.desc" -> tmdbApi.getTopRatedSeries(page = page)
                        else -> tmdbApi.discoverSeries(
                            sortBy = tvSortBy,
                            minVotes = 10,
                            page = page
                        )
                    }
                }
                val items = response?.results.orEmpty()
                    .filter { !it.poster_path.isNullOrBlank() || it.name.isNotBlank() }
                    .map { it.toCatalogMovie().copy(type = "series") }
                val totalPages = response?.total_pages ?: 1
                PaginatedCatalogResult(
                    items = items,
                    page = page,
                    totalPages = totalPages,
                    hasMore = page < totalPages && items.isNotEmpty()
                )
            }

            "anime" -> {
                val minVotes = when (tvSortBy) {
                    "vote_average.desc" -> 40
                    "first_air_date.desc" -> 5
                    else -> null
                }
                val response = safeCall {
                    tmdbApi.discoverSeries(
                        genreIds = "16",
                        originalLanguage = "ja",
                        sortBy = tvSortBy,
                        minVotes = minVotes,
                        page = page
                    )
                }
                val items = response?.results.orEmpty()
                    .filter { !it.poster_path.isNullOrBlank() || it.name.isNotBlank() }
                    .map { it.toCatalogMovie().copy(type = "anime") }
                val totalPages = response?.total_pages ?: 1
                PaginatedCatalogResult(
                    items = items,
                    page = page,
                    totalPages = totalPages,
                    hasMore = page < totalPages && items.isNotEmpty()
                )
            }

            else -> {
                val movieGenreId = MOVIE_GENRE_MAP[categoryName]
                val tvGenreId = TV_GENRE_MAP[categoryName]
                val movieMinVotes = when (movieSortBy) {
                    "vote_average.desc" -> 50
                    "primary_release_date.desc" -> 10
                    else -> null
                }
                val tvMinVotes = when (tvSortBy) {
                    "vote_average.desc" -> 30
                    "first_air_date.desc" -> 5
                    else -> null
                }

                val moviesDef = if (includeMovies && movieGenreId != null) {
                    async {
                        safeCall {
                            tmdbApi.discoverMovies(
                                genreIds = movieGenreId,
                                sortBy = movieSortBy,
                                minVotes = movieMinVotes,
                                page = page
                            )
                        }
                    }
                } else null

                val seriesDef = if (includeSeries && tvGenreId != null) {
                    async {
                        safeCall {
                            tmdbApi.discoverSeries(
                                genreIds = tvGenreId,
                                sortBy = tvSortBy,
                                minVotes = tvMinVotes,
                                page = page
                            )
                        }
                    }
                } else null

                val moviesRes = moviesDef?.await()
                val seriesRes = seriesDef?.await()

                val movieItems = moviesRes?.results.orEmpty().map { it.toMovie() }
                val seriesItems = seriesRes?.results.orEmpty().map { it.toCatalogMovie() }

                val interleaved = buildList {
                    val maxLen = maxOf(movieItems.size, seriesItems.size)
                    for (i in 0 until maxLen) {
                        movieItems.getOrNull(i)?.let(::add)
                        seriesItems.getOrNull(i)?.let(::add)
                    }
                }.distinctBy { "${it.type}:${it.id}" }

                val maxTotalPages = maxOf(
                    moviesRes?.total_pages ?: 1,
                    seriesRes?.total_pages ?: 1
                )
                val canFetchMoviesMore = moviesRes != null && page < moviesRes.total_pages
                val canFetchSeriesMore = seriesRes != null && page < seriesRes.total_pages

                PaginatedCatalogResult(
                    items = interleaved,
                    page = page,
                    totalPages = maxTotalPages,
                    hasMore = (canFetchMoviesMore || canFetchSeriesMore) && interleaved.isNotEmpty()
                )
            }
        }

        if (result.items.isNotEmpty()) {
            result.items.forEach { movieDao.insertMovie(it) }
            return@coroutineScope result
        }

        if (page == 1) {
            val cached = movieDao.getAllMovies().firstOrNull().orEmpty()
            val mappedCategory = when (mode) {
                "movies" -> "أفلام"
                "series" -> "مسلسلات"
                "anime" -> "أنمي"
                else -> categoryName
            }
            val filtered = filterCachedCatalog(
                cached = cached,
                category = mappedCategory,
                includeMovies = includeMovies,
                includeSeries = includeSeries
            )
            if (filtered.isNotEmpty()) {
                return@coroutineScope PaginatedCatalogResult(
                    items = filtered,
                    page = 1,
                    totalPages = 1,
                    hasMore = false
                )
            }
        }

        if (lastError != null && page == 1) {
            throw lastError as Throwable
        }
        result
    }

    fun searchMovies(query: String): Flow<List<Movie>> = flow {
        val normalized = query.trim()
        if (normalized.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val results = coroutineScope {
            val moviesDef = async {
                runCatching { tmdbApi.searchMovies(normalized).results.map { it.toMovie() } }
                    .getOrElse { if (it is CancellationException) throw it else emptyList() }
            }
            val seriesDef = async {
                runCatching { tmdbApi.searchSeries(normalized).results.map { it.toCatalogMovie() } }
                    .getOrElse { if (it is CancellationException) throw it else emptyList() }
            }
            val tmdbResults = (moviesDef.await() + seriesDef.await()).distinctBy { "${it.type}:${it.id}" }
            if (tmdbResults.isNotEmpty()) tmdbResults else addons.searchCatalogs(normalized)
        }
        results.forEach { movieDao.insertMovie(it) }
        emit(results)
    }

    /**
     * Resolves full movie/series details including IMDb ID (tt...) required by Stremio stream addons,
     * as well as seasons & initial episodes for TV series/anime.
     */
    suspend fun getMediaDetails(itemId: String, itemType: String): MediaDetailsResult {
        val isSeries = !itemType.equals("movie", ignoreCase = true)

        if (!itemId.startsWith("tt")) {
            val tmdbNumericId = itemId.toIntOrNull()
            if (tmdbNumericId != null) {
                if (isSeries) {
                    val tv = runCatching { tmdbApi.getTvDetails(tmdbNumericId, language = "ar") }
                        .getOrElse { if (it is CancellationException) throw it else null }
                    if (tv != null) {
                        val needsEnFallback = tv.overview.isNullOrBlank() ||
                            tv.videos?.results.isNullOrEmpty() ||
                            tv.credits?.cast.isNullOrEmpty() ||
                            (tv.recommendations?.results.isNullOrEmpty() && tv.similar?.results.isNullOrEmpty())
                        val tvEn = if (needsEnFallback) {
                            runCatching { tmdbApi.getTvDetails(tmdbNumericId, language = "en-US") }
                                .getOrElse { if (it is CancellationException) throw it else null }
                        } else null

                        val resolvedDescription = tv.overview?.takeIf(String::isNotBlank)
                            ?: tvEn?.overview.orEmpty()
                        val resolvedTitle = tv.name.takeIf(String::isNotBlank)
                            ?: tvEn?.name.orEmpty()
                        val baseMovie = tv.toMovie().copy(
                            type = itemType,
                            title = resolvedTitle,
                            description = resolvedDescription
                        )
                        val movie = if (baseMovie.imdbId.isNullOrBlank() && !tvEn?.external_ids?.imdb_id.isNullOrBlank()) {
                            baseMovie.copy(imdbId = tvEn?.external_ids?.imdb_id)
                        } else {
                            baseMovie
                        }
                        movieDao.insertMovie(movie)

                        val seasons = tv.seasons
                            .filter { it.season_number > 0 }
                            .sortedBy { it.season_number }
                            .map { season ->
                                val enName = tvEn?.seasons?.firstOrNull { it.season_number == season.season_number }?.name
                                val rawName = season.name.trim()
                                val displayName = when {
                                    rawName.isNotBlank() -> rawName
                                    !enName.isNullOrBlank() -> enName
                                    else -> "الموسم ${season.season_number}"
                                }
                                SeasonInfo(
                                    seasonNumber = season.season_number,
                                    name = displayName,
                                    episodeCount = season.episode_count
                                )
                            }
                        val firstSeason = seasons.firstOrNull()?.seasonNumber
                        val initialEpisodes = if (firstSeason != null) {
                            getSeasonEpisodes(itemId, firstSeason)
                        } else {
                            emptyList()
                        }

                        val cast = mapCast(
                            tv.credits?.cast?.takeIf { it.isNotEmpty() } ?: tvEn?.credits?.cast.orEmpty()
                        )
                        val trailers = mapTrailers(
                            tv.videos?.results.orEmpty() + tvEn?.videos?.results.orEmpty()
                        )
                        val recommendations = (
                            tv.recommendations?.results?.takeIf { it.isNotEmpty() }
                                ?: tv.similar?.results?.takeIf { it.isNotEmpty() }
                                ?: tvEn?.recommendations?.results?.takeIf { it.isNotEmpty() }
                                ?: tvEn?.similar?.results.orEmpty()
                            )
                            .map { it.toCatalogMovie() }
                            .filter { it.id != itemId }
                            .distinctBy { "${it.type}:${it.id}" }
                            .take(15)

                        val releaseFormatted = formatSeriesReleaseInfo(
                            firstAirDate = tv.first_air_date,
                            lastAirDate = tv.last_air_date,
                            inProduction = tv.in_production,
                            status = tv.status
                        )

                        return MediaDetailsResult(
                            movie = movie,
                            imdbId = movie.imdbId,
                            seasons = seasons,
                            initialEpisodes = initialEpisodes,
                            cast = cast,
                            trailers = trailers,
                            recommendations = recommendations,
                            releaseInfoFormatted = releaseFormatted,
                            statusLabel = translateMediaStatus(tv.status, isSeries = true),
                            originalLanguageLabel = translateLanguageCode(tv.original_language),
                            seasonsCount = tv.number_of_seasons.takeIf { it > 0 } ?: seasons.size,
                            episodesCount = tv.number_of_episodes.takeIf { it > 0 }
                                ?: seasons.sumOf { it.episodeCount }
                        )
                    }
                } else {
                    val details = runCatching { tmdbApi.getMovieDetails(tmdbNumericId, language = "ar") }
                        .getOrElse { if (it is CancellationException) throw it else null }
                    if (details != null) {
                        val needsEnFallback = details.overview.isNullOrBlank() ||
                            details.videos?.results.isNullOrEmpty() ||
                            details.credits?.cast.isNullOrEmpty() ||
                            (details.recommendations?.results.isNullOrEmpty() && details.similar?.results.isNullOrEmpty())
                        val detailsEn = if (needsEnFallback) {
                            runCatching { tmdbApi.getMovieDetails(tmdbNumericId, language = "en-US") }
                                .getOrElse { if (it is CancellationException) throw it else null }
                        } else null

                        val resolvedDescription = details.overview?.takeIf(String::isNotBlank)
                            ?: detailsEn?.overview.orEmpty()
                        val resolvedTitle = details.title.takeIf(String::isNotBlank)
                            ?: detailsEn?.title.orEmpty()
                        val baseMovie = details.toMovie().copy(
                            title = resolvedTitle,
                            description = resolvedDescription
                        )
                        val movie = if (baseMovie.imdbId.isNullOrBlank()) {
                            val fallbackImdb = detailsEn?.imdb_id?.takeIf(String::isNotBlank)
                                ?: detailsEn?.external_ids?.imdb_id?.takeIf(String::isNotBlank)
                            if (fallbackImdb != null) baseMovie.copy(imdbId = fallbackImdb) else baseMovie
                        } else {
                            baseMovie
                        }
                        movieDao.insertMovie(movie)

                        val cast = mapCast(
                            details.credits?.cast?.takeIf { it.isNotEmpty() } ?: detailsEn?.credits?.cast.orEmpty()
                        )
                        val trailers = mapTrailers(
                            details.videos?.results.orEmpty() + detailsEn?.videos?.results.orEmpty()
                        )
                        val recommendations = (
                            details.recommendations?.results?.takeIf { it.isNotEmpty() }
                                ?: details.similar?.results?.takeIf { it.isNotEmpty() }
                                ?: detailsEn?.recommendations?.results?.takeIf { it.isNotEmpty() }
                                ?: detailsEn?.similar?.results.orEmpty()
                            )
                            .map { it.toMovie() }
                            .filter { it.id != itemId }
                            .distinctBy { "${it.type}:${it.id}" }
                            .take(15)

                        return MediaDetailsResult(
                            movie = movie,
                            imdbId = movie.imdbId,
                            cast = cast,
                            trailers = trailers,
                            recommendations = recommendations,
                            releaseInfoFormatted = extractFourDigitYear(details.release_date),
                            statusLabel = translateMediaStatus(details.status, isSeries = false),
                            originalLanguageLabel = translateLanguageCode(details.original_language)
                        )
                    }
                }
            }
        }

        // Stremio meta fallback (handles tt... IDs or proxy errors)
        val addonDetails = addons.getMetaWithEpisodes(itemId, itemType)
        if (addonDetails?.movie != null) {
            movieDao.insertMovie(addonDetails.movie)
            return addonDetails.copy(
                releaseInfoFormatted = sanitizeReleaseRange(addonDetails.movie.releaseDate)
            )
        }

        val cached = movieDao.getMovie(itemId, itemType).firstOrNull()
        return MediaDetailsResult(
            movie = cached,
            imdbId = cached?.imdbId ?: itemId.takeIf { it.startsWith("tt") },
            releaseInfoFormatted = sanitizeReleaseRange(cached?.releaseDate.orEmpty())
        )
    }

    suspend fun getSeasonEpisodes(tvId: String, seasonNumber: Int): List<EpisodeInfo> {
        if (!tvId.startsWith("tt")) {
            val tmdbId = tvId.toIntOrNull() ?: return emptyList()
            val seasonAr = runCatching {
                tmdbApi.getTvSeasonDetails(tmdbId, seasonNumber, language = "ar")
            }.getOrElse { if (it is CancellationException) throw it else null }

            if (seasonAr != null) {
                val needsEnFallback = seasonAr.episodes.any { ep ->
                    ep.overview.isNullOrBlank() || isGenericEpisodeTitle(ep.name, ep.episode_number)
                }
                val enEpisodesByNumber = if (needsEnFallback) {
                    runCatching {
                        tmdbApi.getTvSeasonDetails(tmdbId, seasonNumber, language = "en-US")
                    }.getOrElse { if (it is CancellationException) throw it else null }
                        ?.episodes
                        ?.associateBy { it.episode_number }
                        .orEmpty()
                } else {
                    emptyMap()
                }

                return seasonAr.episodes.map { ep ->
                    val enEp = enEpisodesByNumber[ep.episode_number]
                    val resolvedTitle = when {
                        !isGenericEpisodeTitle(ep.name, ep.episode_number) -> ep.name.trim()
                        enEp != null && !isGenericEpisodeTitle(enEp.name, ep.episode_number) -> enEp.name.trim()
                        ep.name.isNotBlank() -> ep.name.trim()
                        !enEp?.name.isNullOrBlank() -> enEp?.name?.trim().orEmpty()
                        else -> "الحلقة ${ep.episode_number}"
                    }
                    val resolvedOverview = ep.overview?.trim()?.takeIf(String::isNotBlank)
                        ?: enEp?.overview?.trim().orEmpty()
                    val resolvedStill = ep.stillUrl().ifBlank { enEp?.stillUrl().orEmpty() }
                    val resolvedAirDate = ep.air_date?.takeIf(String::isNotBlank) ?: enEp?.air_date.orEmpty()

                    EpisodeInfo(
                        seasonNumber = ep.season_number,
                        episodeNumber = ep.episode_number,
                        title = resolvedTitle,
                        overview = resolvedOverview,
                        stillUrl = resolvedStill,
                        airDate = resolvedAirDate
                    )
                }
            }
        }

        val meta = addons.getMetaWithEpisodes(tvId, "series") ?: return emptyList()
        return meta.allEpisodes.filter { it.seasonNumber == seasonNumber }
    }

    private fun mapCast(rawCast: List<TmdbCastMember>): List<CastMemberInfo> = rawCast
        .filter { it.name.isNotBlank() }
        .sortedBy { it.order }
        .distinctBy { it.id }
        .take(15)
        .map { member ->
            CastMemberInfo(
                id = member.id,
                name = member.name.trim(),
                character = member.character.orEmpty().trim(),
                profileUrl = member.profile_path.toTmdbImageUrl("w185")
            )
        }

    private fun mapTrailers(rawVideos: List<TmdbVideoItem>): List<TrailerInfo> = rawVideos
        .filter { it.site.equals("YouTube", ignoreCase = true) && it.key.isNotBlank() }
        .distinctBy { it.key }
        .sortedWith(
            compareByDescending<TmdbVideoItem> { it.type.equals("Trailer", ignoreCase = true) }
                .thenByDescending { it.official }
                .thenByDescending { it.type.equals("Teaser", ignoreCase = true) }
        )
        .take(10)
        .map { video ->
            TrailerInfo(
                id = video.id.ifBlank { video.key },
                name = video.name.ifBlank { "إعلان تشويقي" },
                youtubeKey = video.key,
                type = video.type.ifBlank { "Trailer" }
            )
        }

    private fun isGenericEpisodeTitle(title: String, episodeNumber: Int): Boolean {
        val trimmed = title.trim()
        if (trimmed.isBlank()) return true
        return trimmed.equals("الحلقة $episodeNumber", ignoreCase = true) ||
            trimmed.equals("Episode $episodeNumber", ignoreCase = true) ||
            trimmed.equals("EP $episodeNumber", ignoreCase = true) ||
            trimmed.equals("E$episodeNumber", ignoreCase = true)
    }

    private fun extractFourDigitYear(date: String?): String {
        val match = YEAR_REGEX.find(date.orEmpty()) ?: return ""
        return match.value
    }

    private fun formatSeriesReleaseInfo(
        firstAirDate: String?,
        lastAirDate: String?,
        inProduction: Boolean,
        status: String?
    ): String {
        val startYear = extractFourDigitYear(firstAirDate)
        val endYear = extractFourDigitYear(lastAirDate)
        val ongoing = inProduction || status?.trim()?.lowercase() in setOf(
            "returning series", "in production", "planned", "pilot"
        )
        return when {
            startYear.isBlank() && endYear.isNotBlank() -> endYear
            startYear.isBlank() -> ""
            ongoing -> "$startYear - مستمر"
            endYear.isNotBlank() && endYear != startYear -> "$startYear - $endYear"
            else -> startYear
        }
    }

    private fun sanitizeReleaseRange(raw: String): String {
        val years = YEAR_REGEX.findAll(raw).map { it.value }.toList()
        return when {
            years.isEmpty() -> ""
            years.size >= 2 && years.first() != years.last() -> "${years.first()} - ${years.last()}"
            else -> years.first()
        }
    }

    private fun translateMediaStatus(status: String?, isSeries: Boolean): String {
        return when (status?.trim()?.lowercase()) {
            "returning series" -> "مستمر"
            "ended" -> "منتهي"
            "canceled", "cancelled" -> "ملغى"
            "in production" -> "قيد الإنتاج"
            "post production" -> "ما بعد الإنتاج"
            "planned" -> "مخطط له"
            "released" -> if (isSeries) "منتهي" else "تم الإصدار"
            "rumored" -> "مُشاع"
            else -> ""
        }
    }

    private fun translateLanguageCode(code: String?): String {
        val normalized = code?.trim()?.lowercase().orEmpty()
        if (normalized.isBlank()) return ""
        return LANGUAGE_NAMES_AR[normalized] ?: runCatching {
            java.util.Locale(normalized).getDisplayLanguage(java.util.Locale("ar"))
        }.getOrDefault(normalized.uppercase())
    }

    suspend fun addToFavorites(movie: Movie) =
        favoriteDao.addFavorite(Favorite(movie.id, movie.title, movie.posterUrl, movie.type))

    suspend fun removeFromFavorites(movieId: String, type: String) =
        favoriteDao.deleteFavoriteById(movieId, type)

    fun isFavorite(movieId: String, type: String): Flow<Boolean> =
        favoriteDao.isFavorite(movieId, type)

    fun getFavorites(): Flow<List<Favorite>> =
        favoriteDao.getFavorites()

    suspend fun insertMovie(movie: Movie) = movieDao.insertMovie(movie)

    private companion object {
        val YEAR_REGEX = Regex("""\b\d{4}\b""")
        val LANGUAGE_NAMES_AR = mapOf(
            "en" to "الإنجليزية",
            "ar" to "العربية",
            "ja" to "اليابانية",
            "ko" to "الكورية",
            "es" to "الإسبانية",
            "fr" to "الفرنسية",
            "de" to "الألمانية",
            "tr" to "التركية",
            "hi" to "الهندية",
            "zh" to "الصينية",
            "it" to "الإيطالية",
            "pt" to "البرتغالية",
            "ru" to "الروسية",
            "th" to "التايلاندية"
        )
        val MOVIE_GENRE_MAP = mapOf(
            "أكشن" to "28",
            "دراما" to "18",
            "كوميديا" to "35",
            "إثارة" to "53",
            "رعب" to "27",
            "خيال علمي" to "878",
            "مغامرة" to "12",
            "أنمي" to "16"
        )
        val TV_GENRE_MAP = mapOf(
            "أكشن" to "10759",
            "دراما" to "18",
            "كوميديا" to "35",
            "إثارة" to "9648|80",
            "رعب" to "9648|10765",
            "خيال علمي" to "10765",
            "مغامرة" to "10759",
            "أنمي" to "16"
        )
    }
}
