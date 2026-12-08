package com.cinemahub.app.data.network.tmdb

import com.cinemahub.app.domain.model.Movie
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** TMDB endpoints routed through Cloudflare Worker proxy (adds api_key server-side). */
interface TmdbApiService {
    @GET("movie/popular")
    suspend fun getPopularMovies(
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPageResponse

    @GET("movie/top_rated")
    suspend fun getTopRatedMovies(
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPageResponse

    @GET("trending/movie/week")
    suspend fun getTrendingMovies(
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbPageResponse

    @GET("tv/popular")
    suspend fun getPopularSeries(
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbTvPageResponse

    @GET("tv/top_rated")
    suspend fun getTopRatedSeries(
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbTvPageResponse

    @GET("trending/tv/week")
    suspend fun getTrendingSeries(
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbTvPageResponse

    @GET("tv/on_the_air")
    suspend fun getLatestSeries(
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1
    ): TmdbTvPageResponse

    @GET("discover/movie")
    suspend fun discoverMovies(
        @Query("language") language: String = "en-US",
        @Query("with_genres") genreIds: String? = null,
        @Query("with_original_language") originalLanguage: String? = null,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("vote_count.gte") minVotes: Int? = null,
        @Query("page") page: Int = 1
    ): TmdbPageResponse

    @GET("discover/tv")
    suspend fun discoverSeries(
        @Query("language") language: String = "en-US",
        @Query("with_genres") genreIds: String? = null,
        @Query("with_original_language") originalLanguage: String? = null,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("vote_count.gte") minVotes: Int? = null,
        @Query("page") page: Int = 1
    ): TmdbTvPageResponse

    @GET("discover/tv")
    suspend fun getAnimeSeries(
        @Query("language") language: String = "en-US",
        @Query("with_genres") genreId: Int = 16,
        @Query("with_original_language") originalLanguage: String = "ja",
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("page") page: Int = 1
    ): TmdbTvPageResponse

    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1,
        @Query("include_adult") includeAdult: Boolean = false
    ): TmdbPageResponse

    @GET("search/tv")
    suspend fun searchSeries(
        @Query("query") query: String,
        @Query("language") language: String = "en-US",
        @Query("page") page: Int = 1,
        @Query("include_adult") includeAdult: Boolean = false
    ): TmdbTvPageResponse

    @GET("movie/{movie_id}")
    suspend fun getMovieDetails(
        @Path("movie_id") movieId: Int,
        @Query("language") language: String = "en-US",
        @Query("append_to_response") appendToResponse: String = "external_ids,credits,videos,recommendations,similar",
        @Query("include_video_language") includeVideoLanguage: String = "en,ar,null"
    ): TmdbMovieDetailsResponse

    @GET("tv/{tv_id}")
    suspend fun getTvDetails(
        @Path("tv_id") tvId: Int,
        @Query("language") language: String = "en-US",
        @Query("append_to_response") appendToResponse: String = "external_ids,credits,videos,recommendations,similar",
        @Query("include_video_language") includeVideoLanguage: String = "en,ar,null"
    ): TmdbTvDetailsResponse

    @GET("tv/{tv_id}/season/{season_number}")
    suspend fun getTvSeasonDetails(
        @Path("tv_id") tvId: Int,
        @Path("season_number") seasonNumber: Int,
        @Query("language") language: String = "en-US"
    ): TmdbSeasonResponse

    @GET("find/{external_id}")
    suspend fun findByExternalId(
        @Path("external_id") externalId: String,
        @Query("external_source") externalSource: String = "imdb_id",
        @Query("language") language: String = "en-US"
    ): TmdbFindResponse
}

data class TmdbFindResponse(
    val movie_results: List<TmdbMovieResult> = emptyList(),
    val tv_results: List<TmdbTvResult> = emptyList()
)

data class TmdbPageResponse(
    val page: Int = 1,
    val results: List<TmdbMovieResult> = emptyList(),
    val total_pages: Int = 1,
    val total_results: Int = 0
)

data class TmdbTvPageResponse(
    val page: Int = 1,
    val results: List<TmdbTvResult> = emptyList(),
    val total_pages: Int = 1,
    val total_results: Int = 0
)

data class TmdbGenre(
    val id: Int = 0,
    val name: String = ""
)

data class TmdbExternalIds(
    val imdb_id: String? = null,
    val tvdb_id: Int? = null
)

data class TmdbCastMember(
    val id: Int = 0,
    val name: String = "",
    val character: String? = null,
    val profile_path: String? = null,
    val order: Int = 0
)

data class TmdbCreditsResponse(
    val cast: List<TmdbCastMember> = emptyList()
)

data class TmdbVideoItem(
    val id: String = "",
    val key: String = "",
    val name: String = "",
    val site: String = "",
    val type: String = "",
    val official: Boolean = false
)

data class TmdbVideosResponse(
    val results: List<TmdbVideoItem> = emptyList()
)

data class TmdbMovieDetailsResponse(
    val id: Int = 0,
    val title: String = "",
    val overview: String? = null,
    val poster_path: String? = null,
    val backdrop_path: String? = null,
    val release_date: String? = null,
    val vote_average: Double = 0.0,
    val runtime: Int? = null,
    val status: String? = null,
    val original_language: String? = null,
    val imdb_id: String? = null,
    val genres: List<TmdbGenre> = emptyList(),
    val external_ids: TmdbExternalIds? = null,
    val credits: TmdbCreditsResponse? = null,
    val videos: TmdbVideosResponse? = null,
    val recommendations: TmdbPageResponse? = null,
    val similar: TmdbPageResponse? = null
) {
    fun toMovie(): Movie = Movie(
        id = id.toString(),
        title = title,
        type = "movie",
        description = overview.orEmpty(),
        posterUrl = poster_path.toTmdbImageUrl("w500"),
        backdropUrl = backdrop_path.toTmdbImageUrl("original"),
        releaseDate = release_date.orEmpty(),
        rating = vote_average,
        duration = runtime ?: 0,
        genre = genres.map(TmdbGenre::name).filter(String::isNotBlank),
        imdbId = imdb_id?.takeIf(String::isNotBlank) ?: external_ids?.imdb_id?.takeIf(String::isNotBlank),
        runtimeMinutes = runtime ?: 0
    )
}

data class TmdbSeasonSummary(
    val id: Int = 0,
    val name: String = "",
    val season_number: Int = 0,
    val episode_count: Int = 0,
    val poster_path: String? = null,
    val air_date: String? = null
)

data class TmdbTvDetailsResponse(
    val id: Int = 0,
    val name: String = "",
    val overview: String? = null,
    val poster_path: String? = null,
    val backdrop_path: String? = null,
    val first_air_date: String? = null,
    val last_air_date: String? = null,
    val in_production: Boolean = false,
    val status: String? = null,
    val original_language: String? = null,
    val vote_average: Double = 0.0,
    val number_of_seasons: Int = 0,
    val number_of_episodes: Int = 0,
    val episode_run_time: List<Int> = emptyList(),
    val genres: List<TmdbGenre> = emptyList(),
    val seasons: List<TmdbSeasonSummary> = emptyList(),
    val external_ids: TmdbExternalIds? = null,
    val credits: TmdbCreditsResponse? = null,
    val videos: TmdbVideosResponse? = null,
    val recommendations: TmdbTvPageResponse? = null,
    val similar: TmdbTvPageResponse? = null
) {
    fun toMovie(): Movie = Movie(
        id = id.toString(),
        title = name,
        type = "series",
        description = overview.orEmpty(),
        posterUrl = poster_path.toTmdbImageUrl("w500"),
        backdropUrl = backdrop_path.toTmdbImageUrl("original"),
        releaseDate = first_air_date.orEmpty(),
        rating = vote_average,
        duration = number_of_episodes,
        genre = genres.map(TmdbGenre::name).filter(String::isNotBlank),
        imdbId = external_ids?.imdb_id?.takeIf(String::isNotBlank),
        runtimeMinutes = episode_run_time.firstOrNull() ?: 0
    )
}

data class TmdbSeasonResponse(
    val id: Int = 0,
    val name: String = "",
    val season_number: Int = 1,
    val episodes: List<TmdbEpisode> = emptyList()
)

data class TmdbEpisode(
    val id: Int = 0,
    val name: String = "",
    val overview: String? = null,
    val episode_number: Int = 1,
    val season_number: Int = 1,
    val still_path: String? = null,
    val air_date: String? = null,
    val runtime: Int? = null
) {
    fun stillUrl(): String = still_path.toTmdbImageUrl("w780")
}

data class TmdbMovieResult(
    val id: Int = 0,
    val title: String = "",
    val overview: String? = null,
    val poster_path: String? = null,
    val backdrop_path: String? = null,
    val release_date: String? = null,
    val vote_average: Double = 0.0,
    val original_language: String? = null,
    val genre_ids: List<Int> = emptyList()
) {
    fun toMovie(): Movie = Movie(
        id = id.toString(),
        title = title,
        type = "movie",
        description = overview.orEmpty(),
        posterUrl = poster_path.toTmdbImageUrl("w500"),
        backdropUrl = backdrop_path.toTmdbImageUrl("original"),
        releaseDate = release_date.orEmpty(),
        rating = vote_average,
        genre = genre_ids.mapNotNull(TMDB_GENRES::get)
    )

    private companion object {
        val TMDB_GENRES = mapOf(
            12 to "مغامرة", 14 to "فانتازيا", 16 to "أنمي", 18 to "دراما",
            27 to "رعب", 28 to "أكشن", 35 to "كوميديا", 36 to "تاريخ",
            37 to "ويسترن", 53 to "إثارة", 80 to "جريمة", 99 to "وثائقي",
            10402 to "موسيقى", 10749 to "رومانسية", 878 to "خيال علمي",
            9648 to "غموض", 10751 to "عائلي", 10752 to "حرب"
        )
    }
}

data class TmdbTvResult(
    val id: Int = 0,
    val name: String = "",
    val overview: String? = null,
    val poster_path: String? = null,
    val backdrop_path: String? = null,
    val first_air_date: String? = null,
    val vote_average: Double = 0.0,
    val original_language: String? = null,
    val genre_ids: List<Int> = emptyList()
) {
    fun toCatalogMovie(): Movie = Movie(
        id = id.toString(),
        title = name,
        type = if (16 in genre_ids) "anime" else "series",
        description = overview.orEmpty(),
        posterUrl = poster_path.toTmdbImageUrl("w500"),
        backdropUrl = backdrop_path.toTmdbImageUrl("original"),
        releaseDate = first_air_date.orEmpty(),
        rating = vote_average,
        genre = genre_ids.mapNotNull(TV_GENRES::get)
    )

    private companion object {
        val TV_GENRES = mapOf(
            16 to "أنمي", 18 to "دراما", 35 to "كوميديا", 37 to "ويسترن",
            80 to "جريمة", 99 to "وثائقي", 10759 to "أكشن ومغامرة",
            10762 to "أطفال", 10763 to "أخبار", 10764 to "واقعي",
            10765 to "خيال علمي وفانتازيا", 10766 to "مسلسلات طويلة",
            10767 to "حواري", 10768 to "حرب وسياسة", 10770 to "تلفزيوني"
        )
    }
}

internal fun String?.toTmdbImageUrl(size: String): String =
    this?.trim()?.takeIf(String::isNotBlank)?.let { raw ->
        if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) {
            raw
        } else {
            val normalizedPath = if (raw.startsWith("/")) raw else "/$raw"
            "https://image.tmdb.org/t/p/$size$normalizedPath"
        }
    }.orEmpty()
