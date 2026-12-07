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
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.domain.model.Favorite
import com.cinemahub.app.domain.model.Movie
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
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
    }.flowOn(Dispatchers.IO)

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
    ): CatalogFetchResult = withContext(Dispatchers.IO) {
        coroutineScope {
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

        val normalizedCategory = normalizeCategoryKey(category)
        val isMoviesTab = normalizedCategory == "movies" || (normalizedCategory == "all" && includeMovies && !includeSeries)
        val isSeriesTab = normalizedCategory == "series" || (normalizedCategory == "all" && !includeMovies && includeSeries)
        val isAllTab = normalizedCategory == "all" && includeMovies && includeSeries
        val isAnimeTab = normalizedCategory == "anime"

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
                val movieGenreId = MOVIE_GENRE_MAP[normalizedCategory] ?: MOVIE_GENRE_MAP[category.trim()]
                val tvGenreId = TV_GENRE_MAP[normalizedCategory] ?: TV_GENRE_MAP[category.trim()]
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
                    topRatedMovies = movies.filter { it.rating >= 1.0 && it.rating < 9.95 }.sortedByDescending { it.rating },
                    topRatedSeries = series.filter { it.rating >= 1.0 && it.rating < 9.95 }.sortedByDescending { it.rating },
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
    }

    private fun filterCachedCatalog(
        cached: List<Movie>,
        category: String,
        includeMovies: Boolean,
        includeSeries: Boolean
    ): List<Movie> {
        if (cached.isEmpty()) return emptyList()
        val normalized = normalizeCategoryKey(category)
        return cached.filter { movie ->
            val typeMatch = when {
                normalized == "movies" -> movie.type == "movie"
                normalized == "series" -> movie.type == "series" || movie.type == "anime"
                normalized == "anime" -> movie.type == "anime" || movie.genre.any { it.contains("أنمي") || it.contains("anime", true) }
                else -> (includeMovies && movie.type == "movie") || (includeSeries && (movie.type == "series" || movie.type == "anime"))
            }
            val genreMatch = when (normalized) {
                "all", "movies", "series", "anime" -> true
                else -> {
                    val aliases = GENRE_ALIASES[normalized].orEmpty()
                    movie.genre.any { g ->
                        g.contains(category, ignoreCase = true) ||
                            aliases.any { alias -> g.contains(alias, ignoreCase = true) }
                    }
                }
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
    ): PaginatedCatalogResult = withContext(Dispatchers.IO) {
        coroutineScope {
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
                val totalPages = response?.total_pages ?: page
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
                val totalPages = response?.total_pages ?: page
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
                val totalPages = response?.total_pages ?: page
                PaginatedCatalogResult(
                    items = items,
                    page = page,
                    totalPages = totalPages,
                    hasMore = page < totalPages && items.isNotEmpty()
                )
            }

            else -> {
                val normalizedCategory = normalizeCategoryKey(categoryName)
                val movieGenreId = MOVIE_GENRE_MAP[normalizedCategory] ?: MOVIE_GENRE_MAP[categoryName.trim()]
                val tvGenreId = TV_GENRE_MAP[normalizedCategory] ?: TV_GENRE_MAP[categoryName.trim()]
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
                PaginatedCatalogResult(
                    items = interleaved,
                    page = page,
                    totalPages = maxTotalPages,
                    hasMore = page < maxTotalPages && interleaved.isNotEmpty()
                )
            }
        }

        if (result.items.isNotEmpty()) {
            result.items.forEach { movieDao.insertMovie(it) }
            return@coroutineScope result
        }

        // Local Room fallback only on first page when network returns empty/failed
        if (page == 1) {
            val cached = movieDao.getAllMovies().firstOrNull().orEmpty()
            val fallbackCategory = when (mode) {
                "movies" -> "movies"
                "series" -> "series"
                "anime" -> "anime"
                else -> categoryName
            }
            val filtered = filterCachedCatalog(
                cached = cached,
                category = fallbackCategory,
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
            if (lastError != null) {
                throw lastError as Throwable
            }
        }

        result
        }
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
    }.flowOn(Dispatchers.IO)

    /**
     * Resolves full movie/series details including IMDb ID (tt...) required by Stremio stream addons,
     * as well as seasons & initial episodes for TV series/anime.
     * Media, episode, and recommendation titles ALWAYS remain in English per UI localization policy.
     */
    suspend fun getMediaDetails(
        itemId: String,
        itemType: String,
        uiLanguageCode: String = CinemaHubPreferences.cachedLanguageCode
    ): MediaDetailsResult = withContext(Dispatchers.IO) {
        coroutineScope {
        val isSeries = !itemType.equals("movie", ignoreCase = true)
        val isArabicUi = uiLanguageCode.equals(CinemaHubPreferences.LANG_AR, ignoreCase = true)

        if (!itemId.startsWith("tt")) {
            val tmdbNumericId = itemId.toIntOrNull()
            if (tmdbNumericId != null) {
                if (isSeries) {
                    val tvEnDef = async {
                        runCatching { tmdbApi.getTvDetails(tmdbNumericId, language = "en-US") }
                            .getOrElse { if (it is CancellationException) throw it else null }
                    }
                    val tvArDef = if (isArabicUi) {
                        async {
                            runCatching { tmdbApi.getTvDetails(tmdbNumericId, language = "ar") }
                                .getOrElse { if (it is CancellationException) throw it else null }
                        }
                    } else null

                    val tvEn = tvEnDef.await()
                    val tvAr = tvArDef?.await()
                    val primaryMeta = tvEn ?: tvAr

                    if (primaryMeta != null) {
                        // Rule 5: Keep media titles in English
                        val resolvedTitle = tvEn?.name?.takeIf(String::isNotBlank)
                            ?: tvAr?.name?.takeIf(String::isNotBlank)
                            ?: primaryMeta.name
                        val resolvedDescription = if (isArabicUi) {
                            tvAr?.overview?.takeIf(String::isNotBlank) ?: tvEn?.overview.orEmpty()
                        } else {
                            tvEn?.overview?.takeIf(String::isNotBlank) ?: tvAr?.overview.orEmpty()
                        }
                        val baseMovie = (tvEn ?: primaryMeta).toMovie().copy(
                            type = itemType,
                            title = resolvedTitle,
                            description = resolvedDescription
                        )
                        val resolvedImdbId = baseMovie.imdbId?.takeIf(String::isNotBlank)
                            ?: tvEn?.external_ids?.imdb_id?.takeIf(String::isNotBlank)
                            ?: tvAr?.external_ids?.imdb_id?.takeIf(String::isNotBlank)
                        val movie = if (resolvedImdbId != null && baseMovie.imdbId != resolvedImdbId) {
                            baseMovie.copy(imdbId = resolvedImdbId)
                        } else {
                            baseMovie
                        }
                        movieDao.insertMovie(movie)

                        val seasonSource = primaryMeta.seasons
                            .filter { it.season_number > 0 }
                            .sortedBy { it.season_number }
                        val seasons = seasonSource.map { season ->
                            val enName = tvEn?.seasons?.firstOrNull { it.season_number == season.season_number }?.name?.trim()
                            val arName = tvAr?.seasons?.firstOrNull { it.season_number == season.season_number }?.name?.trim()
                            val fallbackLabel = if (isArabicUi) "الموسم ${season.season_number}" else "Season ${season.season_number}"
                            val displayName = when {
                                isArabicUi && !arName.isNullOrBlank() -> arName
                                !enName.isNullOrBlank() -> enName
                                !arName.isNullOrBlank() -> arName
                                else -> fallbackLabel
                            }
                            SeasonInfo(
                                seasonNumber = season.season_number,
                                name = displayName,
                                episodeCount = season.episode_count
                            )
                        }
                        val firstSeason = seasons.firstOrNull()?.seasonNumber
                        val initialEpisodes = if (firstSeason != null) {
                            getSeasonEpisodes(itemId, firstSeason, uiLanguageCode)
                        } else {
                            emptyList()
                        }

                        val cast = mapCast(
                            tvEn?.credits?.cast?.takeIf { it.isNotEmpty() }
                                ?: tvAr?.credits?.cast.orEmpty()
                        )
                        val trailers = mapTrailers(
                            tvEn?.videos?.results.orEmpty() + tvAr?.videos?.results.orEmpty(),
                            isArabicUi = isArabicUi
                        )
                        val recommendations = (
                            tvEn?.recommendations?.results?.takeIf { it.isNotEmpty() }
                                ?: tvEn?.similar?.results?.takeIf { it.isNotEmpty() }
                                ?: tvAr?.recommendations?.results?.takeIf { it.isNotEmpty() }
                                ?: tvAr?.similar?.results.orEmpty()
                            )
                            .map { it.toCatalogMovie() }
                            .filter { it.id != itemId }
                            .distinctBy { "${it.type}:${it.id}" }
                            .take(15)

                        val releaseFormatted = formatSeriesReleaseInfo(
                            firstAirDate = primaryMeta.first_air_date,
                            lastAirDate = primaryMeta.last_air_date,
                            inProduction = primaryMeta.in_production,
                            status = primaryMeta.status,
                            isArabicUi = isArabicUi
                        )

                        return@coroutineScope MediaDetailsResult(
                            movie = movie,
                            imdbId = movie.imdbId,
                            seasons = seasons,
                            initialEpisodes = initialEpisodes,
                            allEpisodes = initialEpisodes,
                            cast = cast,
                            trailers = trailers,
                            recommendations = recommendations,
                            releaseInfoFormatted = releaseFormatted,
                            statusLabel = translateMediaStatus(primaryMeta.status, isSeries = true, isArabicUi = isArabicUi),
                            originalLanguageLabel = translateLanguageCode(primaryMeta.original_language, isArabicUi = isArabicUi),
                            seasonsCount = primaryMeta.number_of_seasons.takeIf { it > 0 } ?: seasons.size,
                            episodesCount = primaryMeta.number_of_episodes.takeIf { it > 0 }
                                ?: seasons.sumOf { it.episodeCount }
                        )
                    }
                } else {
                    val detailsEnDef = async {
                        runCatching { tmdbApi.getMovieDetails(tmdbNumericId, language = "en-US") }
                            .getOrElse { if (it is CancellationException) throw it else null }
                    }
                    val detailsArDef = if (isArabicUi) {
                        async {
                            runCatching { tmdbApi.getMovieDetails(tmdbNumericId, language = "ar") }
                                .getOrElse { if (it is CancellationException) throw it else null }
                        }
                    } else null

                    val detailsEn = detailsEnDef.await()
                    val detailsAr = detailsArDef?.await()
                    val primaryMeta = detailsEn ?: detailsAr

                    if (primaryMeta != null) {
                        // Rule 5: Keep media titles in English
                        val resolvedTitle = detailsEn?.title?.takeIf(String::isNotBlank)
                            ?: detailsAr?.title?.takeIf(String::isNotBlank)
                            ?: primaryMeta.title
                        val resolvedDescription = if (isArabicUi) {
                            detailsAr?.overview?.takeIf(String::isNotBlank) ?: detailsEn?.overview.orEmpty()
                        } else {
                            detailsEn?.overview?.takeIf(String::isNotBlank) ?: detailsAr?.overview.orEmpty()
                        }
                        val baseMovie = (detailsEn ?: primaryMeta).toMovie().copy(
                            title = resolvedTitle,
                            description = resolvedDescription
                        )
                        val resolvedImdb = baseMovie.imdbId?.takeIf(String::isNotBlank)
                            ?: detailsEn?.imdb_id?.takeIf(String::isNotBlank)
                            ?: detailsEn?.external_ids?.imdb_id?.takeIf(String::isNotBlank)
                            ?: detailsAr?.imdb_id?.takeIf(String::isNotBlank)
                            ?: detailsAr?.external_ids?.imdb_id?.takeIf(String::isNotBlank)
                        val movie = if (resolvedImdb != null && baseMovie.imdbId != resolvedImdb) {
                            baseMovie.copy(imdbId = resolvedImdb)
                        } else {
                            baseMovie
                        }
                        movieDao.insertMovie(movie)

                        val cast = mapCast(
                            detailsEn?.credits?.cast?.takeIf { it.isNotEmpty() }
                                ?: detailsAr?.credits?.cast.orEmpty()
                        )
                        val trailers = mapTrailers(
                            detailsEn?.videos?.results.orEmpty() + detailsAr?.videos?.results.orEmpty(),
                            isArabicUi = isArabicUi
                        )
                        val recommendations = (
                            detailsEn?.recommendations?.results?.takeIf { it.isNotEmpty() }
                                ?: detailsEn?.similar?.results?.takeIf { it.isNotEmpty() }
                                ?: detailsAr?.recommendations?.results?.takeIf { it.isNotEmpty() }
                                ?: detailsAr?.similar?.results.orEmpty()
                            )
                            .map { it.toMovie() }
                            .filter { it.id != itemId }
                            .distinctBy { "${it.type}:${it.id}" }
                            .take(15)

                        return@coroutineScope MediaDetailsResult(
                            movie = movie,
                            imdbId = movie.imdbId,
                            cast = cast,
                            trailers = trailers,
                            recommendations = recommendations,
                            releaseInfoFormatted = extractFourDigitYear(primaryMeta.release_date),
                            statusLabel = translateMediaStatus(primaryMeta.status, isSeries = false, isArabicUi = isArabicUi),
                            originalLanguageLabel = translateLanguageCode(primaryMeta.original_language, isArabicUi = isArabicUi)
                        )
                    }
                }
            }
        }

        // Stremio meta fallback (handles tt... IDs or proxy errors)
        val addonDetails = addons.getMetaWithEpisodes(itemId, itemType)
        if (addonDetails?.movie != null) {
            movieDao.insertMovie(addonDetails.movie)
            return@coroutineScope addonDetails.copy(
                releaseInfoFormatted = sanitizeReleaseRange(addonDetails.movie.releaseDate)
            )
        }

        val cached = movieDao.getMovie(itemId, itemType).firstOrNull()
        MediaDetailsResult(
            movie = cached,
            imdbId = cached?.imdbId ?: itemId.takeIf { it.startsWith("tt") },
            releaseInfoFormatted = sanitizeReleaseRange(cached?.releaseDate.orEmpty())
        )
        }
    }

    suspend fun getSeasonEpisodes(
        tvId: String,
        seasonNumber: Int,
        uiLanguageCode: String = CinemaHubPreferences.cachedLanguageCode
    ): List<EpisodeInfo> = withContext(Dispatchers.IO) {
        coroutineScope {
        val isArabicUi = uiLanguageCode.equals(CinemaHubPreferences.LANG_AR, ignoreCase = true)
        if (!tvId.startsWith("tt")) {
            val tmdbId = tvId.toIntOrNull() ?: return@coroutineScope emptyList()
            val seasonEnDef = async {
                runCatching {
                    tmdbApi.getTvSeasonDetails(tmdbId, seasonNumber, language = "en-US")
                }.getOrElse { if (it is CancellationException) throw it else null }
            }
            val seasonArDef = if (isArabicUi) {
                async {
                    runCatching {
                        tmdbApi.getTvSeasonDetails(tmdbId, seasonNumber, language = "ar")
                    }.getOrElse { if (it is CancellationException) throw it else null }
                }
            } else null

            val seasonEn = seasonEnDef.await()
            val seasonAr = seasonArDef?.await()
            val baseEpisodes = seasonEn?.episodes ?: seasonAr?.episodes

            if (baseEpisodes != null) {
                val enByNum = seasonEn?.episodes?.associateBy { it.episode_number }.orEmpty()
                val arByNum = seasonAr?.episodes?.associateBy { it.episode_number }.orEmpty()
                return@coroutineScope baseEpisodes.map { baseEp ->
                    val enEp = enByNum[baseEp.episode_number] ?: baseEp
                    val arEp = arByNum[baseEp.episode_number]
                    // Rule 5: Always keep episode title in English when available
                    val resolvedTitle = when {
                        !isGenericEpisodeTitle(enEp.name, baseEp.episode_number) -> enEp.name.trim()
                        arEp != null && !isGenericEpisodeTitle(arEp.name, baseEp.episode_number) -> arEp.name.trim()
                        enEp.name.isNotBlank() -> enEp.name.trim()
                        !arEp?.name.isNullOrBlank() -> arEp?.name?.trim().orEmpty()
                        else -> if (isArabicUi) "الحلقة ${baseEp.episode_number}" else "Episode ${baseEp.episode_number}"
                    }
                    val resolvedOverview = if (isArabicUi) {
                        arEp?.overview?.trim()?.takeIf(String::isNotBlank)
                            ?: enEp.overview?.trim().orEmpty()
                    } else {
                        enEp.overview?.trim()?.takeIf(String::isNotBlank)
                            ?: arEp?.overview?.trim().orEmpty()
                    }
                    val resolvedStill = enEp.stillUrl().ifBlank { arEp?.stillUrl().orEmpty() }
                    val resolvedAirDate = enEp.air_date?.takeIf(String::isNotBlank) ?: arEp?.air_date.orEmpty()

                    EpisodeInfo(
                        seasonNumber = baseEp.season_number,
                        episodeNumber = baseEp.episode_number,
                        title = resolvedTitle,
                        overview = resolvedOverview,
                        stillUrl = resolvedStill,
                        airDate = resolvedAirDate
                    )
                }
            }
        }

        val meta = addons.getMetaWithEpisodes(tvId, "series") ?: return@coroutineScope emptyList()
        meta.allEpisodes.filter { it.seasonNumber == seasonNumber }
        }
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
                profileUrl = member.profile_path.toTmdbImageUrl("h632")
            )
        }

    private fun mapTrailers(rawVideos: List<TmdbVideoItem>, isArabicUi: Boolean): List<TrailerInfo> = rawVideos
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
                name = video.name.ifBlank { if (isArabicUi) "إعلان تشويقي" else "Official Trailer" },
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
        status: String?,
        isArabicUi: Boolean
    ): String {
        val startYear = extractFourDigitYear(firstAirDate)
        val endYear = extractFourDigitYear(lastAirDate)
        val ongoing = inProduction || status?.trim()?.lowercase() in setOf(
            "returning series", "in production", "planned", "pilot"
        )
        return when {
            startYear.isBlank() && endYear.isNotBlank() -> endYear
            startYear.isBlank() -> ""
            ongoing -> "$startYear - ${if (isArabicUi) "مستمر" else "Ongoing"}"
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

    private fun translateMediaStatus(status: String?, isSeries: Boolean, isArabicUi: Boolean): String {
        val normalized = status?.trim()?.lowercase().orEmpty()
        return if (isArabicUi) {
            when (normalized) {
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
        } else {
            when (normalized) {
                "returning series" -> "Ongoing"
                "ended" -> "Ended"
                "canceled", "cancelled" -> "Canceled"
                "in production" -> "In Production"
                "post production" -> "Post Production"
                "planned" -> "Planned"
                "released" -> if (isSeries) "Ended" else "Released"
                "rumored" -> "Rumored"
                else -> status?.trim().orEmpty()
            }
        }
    }

    private fun translateLanguageCode(code: String?, isArabicUi: Boolean): String {
        val normalized = code?.trim()?.lowercase().orEmpty()
        if (normalized.isBlank()) return ""
        val localeTag = if (isArabicUi) "ar" else "en"
        if (isArabicUi) {
            LANGUAGE_NAMES_AR[normalized]?.let { return it }
        } else {
            LANGUAGE_NAMES_EN[normalized]?.let { return it }
        }
        return runCatching {
            java.util.Locale(normalized).getDisplayLanguage(java.util.Locale(localeTag))
                .replaceFirstChar { it.uppercase() }
        }.getOrDefault(normalized.uppercase())
    }

    private fun normalizeCategoryKey(category: String): String = when (category.trim().lowercase()) {
        "الكل", "all" -> "all"
        "قنوات", "channels", "live" -> "channels"
        "أفلام", "movies" -> "movies"
        "مسلسلات", "series" -> "series"
        "أنمي", "anime", "animation" -> "anime"
        "أكشن", "action" -> "action"
        "دراما", "drama" -> "drama"
        "كوميديا", "comedy" -> "comedy"
        "إثارة", "thriller" -> "thriller"
        "رعب", "horror" -> "horror"
        "خيال علمي", "sci-fi", "scifi", "science fiction" -> "scifi"
        "مغامرة", "adventure" -> "adventure"
        else -> category.trim().lowercase()
    }

    suspend fun addToFavorites(movie: Movie) = withContext(Dispatchers.IO) {
        favoriteDao.addFavorite(
            Favorite(
                id = movie.id,
                title = movie.title,
                posterUrl = movie.posterUrl,
                itemType = movie.type,
                sourceAddonUrl = movie.sourceAddonUrl
            )
        )
    }

    suspend fun removeFromFavorites(movieId: String, type: String) = withContext(Dispatchers.IO) {
        favoriteDao.deleteFavoriteById(movieId, type)
    }

    fun isFavorite(movieId: String, type: String): Flow<Boolean> =
        favoriteDao.isFavorite(movieId, type).flowOn(Dispatchers.IO)

    fun getFavorites(): Flow<List<Favorite>> =
        favoriteDao.getFavorites().flowOn(Dispatchers.IO)

    suspend fun insertMovie(movie: Movie) = withContext(Dispatchers.IO) {
        movieDao.insertMovie(movie)
    }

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
        val LANGUAGE_NAMES_EN = mapOf(
            "en" to "English",
            "ar" to "Arabic",
            "ja" to "Japanese",
            "ko" to "Korean",
            "es" to "Spanish",
            "fr" to "French",
            "de" to "German",
            "tr" to "Turkish",
            "hi" to "Hindi",
            "zh" to "Chinese",
            "it" to "Italian",
            "pt" to "Portuguese",
            "ru" to "Russian",
            "th" to "Thai"
        )
        val MOVIE_GENRE_MAP = mapOf(
            "action" to "28", "أكشن" to "28",
            "drama" to "18", "دراما" to "18",
            "comedy" to "35", "كوميديا" to "35",
            "thriller" to "53", "إثارة" to "53",
            "horror" to "27", "رعب" to "27",
            "scifi" to "878", "sci-fi" to "878", "خيال علمي" to "878",
            "adventure" to "12", "مغامرة" to "12",
            "anime" to "16", "أنمي" to "16"
        )
        val TV_GENRE_MAP = mapOf(
            "action" to "10759", "أكشن" to "10759",
            "drama" to "18", "دراما" to "18",
            "comedy" to "35", "كوميديا" to "35",
            "thriller" to "9648|80", "إثارة" to "9648|80",
            "horror" to "9648|10765", "رعب" to "9648|10765",
            "scifi" to "10765", "sci-fi" to "10765", "خيال علمي" to "10765",
            "adventure" to "10759", "مغامرة" to "10759",
            "anime" to "16", "أنمي" to "16"
        )
        val GENRE_ALIASES = mapOf(
            "action" to listOf("action", "أكشن"),
            "drama" to listOf("drama", "دراما"),
            "comedy" to listOf("comedy", "كوميديا"),
            "thriller" to listOf("thriller", "إثارة"),
            "horror" to listOf("horror", "رعب"),
            "scifi" to listOf("sci-fi", "science fiction", "خيال علمي"),
            "adventure" to listOf("adventure", "مغامرة"),
            "anime" to listOf("anime", "animation", "أنمي")
        )
    }
}
