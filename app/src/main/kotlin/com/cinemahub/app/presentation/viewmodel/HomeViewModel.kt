package com.cinemahub.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.LiveChannel
import com.cinemahub.app.data.network.stremio.StremioAddonRepository
import com.cinemahub.app.data.repository.CatalogFetchResult
import com.cinemahub.app.data.repository.MovieRepositoryImpl
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.ui.localization.AppStrings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class HomeSortOption(
    val label: String,
    val movieSortBy: String,
    val tvSortBy: String
) {
    MOST_POPULAR("الأكثر رواجاً", "popularity.desc", "popularity.desc"),
    TOP_RATED("الأعلى تقييماً", "vote_average.desc", "vote_average.desc"),
    NEWEST("الأحدث", "primary_release_date.desc", "first_air_date.desc")
}

enum class HomeTypeFilter(val label: String) {
    ALL("الكل"),
    MOVIES("أفلام"),
    SERIES("مسلسلات")
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val movieRepository: MovieRepositoryImpl,
    private val addonRepository: StremioAddonRepository
) : ViewModel() {

    private val _heroMovies = MutableStateFlow<List<Movie>>(emptyList())
    val heroMovies: StateFlow<List<Movie>> = _heroMovies.asStateFlow()

    private val _trendingMovies = MutableStateFlow<List<Movie>>(emptyList())
    val trendingMovies: StateFlow<List<Movie>> = _trendingMovies.asStateFlow()

    private val _popularMovies = MutableStateFlow<List<Movie>>(emptyList())
    val popularMovies: StateFlow<List<Movie>> = _popularMovies.asStateFlow()

    private val _arabicMovies = MutableStateFlow<List<Movie>>(emptyList())
    val arabicMovies: StateFlow<List<Movie>> = _arabicMovies.asStateFlow()

    private val _latestSeries = MutableStateFlow<List<Movie>>(emptyList())
    val latestSeries: StateFlow<List<Movie>> = _latestSeries.asStateFlow()

    private val _popularSeries = MutableStateFlow<List<Movie>>(emptyList())
    val popularSeries: StateFlow<List<Movie>> = _popularSeries.asStateFlow()

    private val _arabicSeries = MutableStateFlow<List<Movie>>(emptyList())
    val arabicSeries: StateFlow<List<Movie>> = _arabicSeries.asStateFlow()

    private val _topRated = MutableStateFlow<List<Movie>>(emptyList())
    val topRated: StateFlow<List<Movie>> = _topRated.asStateFlow()

    private val _anime = MutableStateFlow<List<Movie>>(emptyList())
    val anime: StateFlow<List<Movie>> = _anime.asStateFlow()

    private val _selectedCategory = MutableStateFlow("all")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _displayedCategory = MutableStateFlow("all")
    val displayedCategory: StateFlow<String> = _displayedCategory.asStateFlow()

    private val _selectedTypeFilter = MutableStateFlow(HomeTypeFilter.ALL)
    val selectedTypeFilter: StateFlow<HomeTypeFilter> = _selectedTypeFilter.asStateFlow()

    private val _selectedSortOption = MutableStateFlow(HomeSortOption.MOST_POPULAR)
    val selectedSortOption: StateFlow<HomeSortOption> = _selectedSortOption.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isCategoryLoading = MutableStateFlow(false)
    val isCategoryLoading: StateFlow<Boolean> = _isCategoryLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // Live TV inline state
    private val _liveChannels = MutableStateFlow<List<LiveChannel>>(emptyList())
    val liveChannels: StateFlow<List<LiveChannel>> = _liveChannels.asStateFlow()

    private val _liveGenres = MutableStateFlow<List<String>>(emptyList())
    val liveGenres: StateFlow<List<String>> = _liveGenres.asStateFlow()

    private val _selectedLiveGenre = MutableStateFlow<String?>(null)
    val selectedLiveGenre: StateFlow<String?> = _selectedLiveGenre.asStateFlow()

    private val _liveSearchQuery = MutableStateFlow("")
    val liveSearchQuery: StateFlow<String> = _liveSearchQuery.asStateFlow()

    private val _liveSupportsSearch = MutableStateFlow(true)
    val liveSupportsSearch: StateFlow<Boolean> = _liveSupportsSearch.asStateFlow()

    private val _hasTvAddons = MutableStateFlow(false)
    val hasTvAddons: StateFlow<Boolean> = _hasTvAddons.asStateFlow()

    private val _isLiveLoading = MutableStateFlow(false)
    val isLiveLoading: StateFlow<Boolean> = _isLiveLoading.asStateFlow()

    private val _resolvingChannelId = MutableStateFlow<String?>(null)
    val resolvingChannelId: StateFlow<String?> = _resolvingChannelId.asStateFlow()

    private val _liveErrorMessage = MutableStateFlow<String?>(null)
    val liveErrorMessage: StateFlow<String?> = _liveErrorMessage.asStateFlow()

    val favoriteKeys: StateFlow<Set<String>> = movieRepository.getFavorites()
        .map { list -> list.map { "${it.itemType}:${it.id}" }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private var catalogJob: Job? = null
    private var liveCatalogJob: Job? = null
    private var liveStreamJob: Job? = null

    init {
        refreshMovies()
        refreshLiveChannels(forceRefresh = false)
        viewModelScope.launch {
            addonRepository.observeEnabledAddons()
                .drop(1)
                .collect {
                    refreshLiveChannels(forceRefresh = false)
                }
        }
        viewModelScope.launch {
            addonRepository.addonRemovedEvents.collect { event ->
                val keys = event.addonKeys
                _heroMovies.value = _heroMovies.value.filterNot { it.sourceAddonUrl in keys }
                _trendingMovies.value = _trendingMovies.value.filterNot { it.sourceAddonUrl in keys }
                _popularMovies.value = _popularMovies.value.filterNot { it.sourceAddonUrl in keys }
                _arabicMovies.value = _arabicMovies.value.filterNot { it.sourceAddonUrl in keys }
                _latestSeries.value = _latestSeries.value.filterNot { it.sourceAddonUrl in keys }
                _popularSeries.value = _popularSeries.value.filterNot { it.sourceAddonUrl in keys }
                _arabicSeries.value = _arabicSeries.value.filterNot { it.sourceAddonUrl in keys }
                _topRated.value = _topRated.value.filterNot { it.sourceAddonUrl in keys }
                _anime.value = _anime.value.filterNot { it.sourceAddonUrl in keys }

                val remainingChannels = _liveChannels.value.filterNot { it.addonBaseUrl in keys }
                _liveChannels.value = remainingChannels
                _liveGenres.value = remainingChannels.flatMap { it.genres }.distinct()
                if (_resolvingChannelId.value?.startsWith("${event.baseUrl}:") == true) {
                    _resolvingChannelId.value = null
                }
                refreshMovies()
                refreshLiveChannels(forceRefresh = true)
            }
        }
    }

    private fun canonicalCategory(category: String): String = when (category.trim().lowercase()) {
        "الكل", "all" -> "all"
        "قنوات", "channels", "live" -> "channels"
        "الأكثر رواجاً", "الاكثر رواجا", "الاكتر رواجا", "رواجاً", "رواجا", "trending" -> "trending"
        "أفلام", "movies" -> "movies"
        "أفلام أجنبية", "افلام اجنبية", "foreign_movies" -> "foreign_movies"
        "أفلام عربية", "افلام عربية", "arabic_movies" -> "arabic_movies"
        "مسلسلات", "series" -> "series"
        "مسلسلات أجنبية", "مسلسلات اجنبية", "foreign_series" -> "foreign_series"
        "مسلسلات عربية", "arabic_series" -> "arabic_series"
        "أنمي", "انيمي", "anime", "animation" -> "anime"
        "أخرى", "اخرى", "other" -> "other"
        "أكشن", "action" -> "action"
        "دراما", "drama" -> "drama"
        "كوميديا", "comedy" -> "comedy"
        "إثارة", "thriller" -> "thriller"
        "رعب", "horror" -> "horror"
        "خيال علمي", "sci-fi", "scifi", "science fiction" -> "scifi"
        "مغامرة", "adventure" -> "adventure"
        "جريمة", "crime" -> "crime"
        "رومانسية", "romance" -> "romance"
        "وثائقي", "documentary" -> "documentary"
        "عائلي", "family" -> "family"
        else -> category.trim().lowercase()
    }

    fun refreshMovies() {
        val cat = canonicalCategory(_selectedCategory.value)
        if (cat == "channels") {
            refreshLiveChannels(forceRefresh = true)
            return
        }
        val hasCustomFilters = cat != "all" ||
            _selectedTypeFilter.value != HomeTypeFilter.ALL ||
            _selectedSortOption.value != HomeSortOption.MOST_POPULAR
        if (hasCustomFilters) {
            loadFilteredCatalog()
            return
        }

        catalogJob?.cancel()
        catalogJob = viewModelScope.launch {
            _isLoading.value = _heroMovies.value.isEmpty()
            _errorMessage.value = null
            try {
                val res = movieRepository.fetchHomeCatalogStructured()
                _displayedCategory.value = "all"
                applyStructuredCatalog(res)
                _errorMessage.value = if (res.combined.isEmpty()) {
                    AppStrings.current().homeEmptyTitle
                } else {
                    null
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _errorMessage.value = error.message ?: AppStrings.current().homeLoadErrorTitle
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun selectCategory(category: String) {
        val normalized = canonicalCategory(category)
        if (canonicalCategory(_selectedCategory.value) == normalized) return
        _selectedCategory.value = normalized
        if (normalized == "channels") {
            refreshLiveChannels(forceRefresh = false)
            return
        }
        when (normalized) {
            "movies", "foreign_movies", "arabic_movies" -> _selectedTypeFilter.value = HomeTypeFilter.MOVIES
            "series", "foreign_series", "arabic_series" -> _selectedTypeFilter.value = HomeTypeFilter.SERIES
            "all" -> _selectedTypeFilter.value = HomeTypeFilter.ALL
        }
        loadFilteredCatalog()
    }

    fun applyFilter(typeFilter: HomeTypeFilter, sortOption: HomeSortOption) {
        _selectedTypeFilter.value = typeFilter
        _selectedSortOption.value = sortOption
        val cat = canonicalCategory(_selectedCategory.value)
        if (typeFilter == HomeTypeFilter.MOVIES && cat == "series") {
            _selectedCategory.value = "movies"
        } else if (typeFilter == HomeTypeFilter.SERIES && cat == "movies") {
            _selectedCategory.value = "series"
        } else if (typeFilter == HomeTypeFilter.ALL && (cat == "movies" || cat == "series")) {
            _selectedCategory.value = "all"
        }
        loadFilteredCatalog()
    }

    fun resetFilters() {
        _selectedCategory.value = "all"
        _selectedTypeFilter.value = HomeTypeFilter.ALL
        _selectedSortOption.value = HomeSortOption.MOST_POPULAR
        refreshMovies()
    }

    private fun loadFilteredCatalog() {
        catalogJob?.cancel()
        catalogJob = viewModelScope.launch {
            val category = canonicalCategory(_selectedCategory.value)
            val typeFilter = _selectedTypeFilter.value
            val sortOption = _selectedSortOption.value
            val includeMovies = typeFilter != HomeTypeFilter.SERIES &&
                category != "series" && category != "foreign_series" && category != "arabic_series"
            val includeSeries = typeFilter != HomeTypeFilter.MOVIES &&
                category != "movies" && category != "foreign_movies" && category != "arabic_movies"

            _isCategoryLoading.value = true
            _errorMessage.value = null
            try {
                val res = movieRepository.fetchCatalogByCategory(
                    category = category,
                    includeMovies = includeMovies,
                    includeSeries = includeSeries,
                    movieSortBy = sortOption.movieSortBy,
                    tvSortBy = sortOption.tvSortBy
                )
                _displayedCategory.value = category
                applyStructuredCatalog(res)
                if (res.combined.isEmpty()) {
                    _errorMessage.value = AppStrings.current().gridEmptyDefault
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: AppStrings.current().homeLoadErrorTitle
            } finally {
                _isLoading.value = false
                _isCategoryLoading.value = false
            }
        }
    }

    private suspend fun applyStructuredCatalog(res: CatalogFetchResult) = withContext(Dispatchers.Default) {
        val all = res.combined
        val heroCandidates = all.filter { it.backdropUrl.isNotBlank() }
        val heroPool = (if (heroCandidates.size >= 6) heroCandidates else heroCandidates + all.filter { it.posterUrl.isNotBlank() })
            .distinctBy { "${it.type}:${it.id}" }
            .take(6)

        val nextHero = if (heroPool.isNotEmpty()) heroPool else all.take(6)
        val nextTrendingMovies = res.trendingMovies.take(16)
        val nextPopularMovies = res.popularMovies.take(16)
        val nextArabicMovies = res.arabicMovies.take(16)
        val nextLatestSeries = res.trendingSeries.take(16)
        val nextPopularSeries = res.popularSeries.take(16)
        val nextArabicSeries = res.arabicSeries.take(16)
        val nextTopRated = (res.topRatedMovies + res.topRatedSeries)
            .filter { it.rating >= 1.0 && it.rating < 9.95 }
            .sortedByDescending { it.rating }
            .distinctBy { "${it.type}:${it.id}" }
            .take(16)
        val nextAnime = res.anime.take(16)

        _heroMovies.value = nextHero
        _trendingMovies.value = nextTrendingMovies
        _popularMovies.value = nextPopularMovies
        _arabicMovies.value = nextArabicMovies
        _latestSeries.value = nextLatestSeries
        _popularSeries.value = nextPopularSeries
        _arabicSeries.value = nextArabicSeries
        _topRated.value = nextTopRated
        _anime.value = nextAnime
    }

    private suspend fun updateCatalogLists(movies: List<Movie>) = withContext(Dispatchers.Default) {
        val moviesOnly = movies.filter { it.type == "movie" }
        val seriesOnly = movies.filter { it.type == "series" }
        val animeOnly = movies.filter {
            it.type == "anime" || it.genre.any { g ->
                g.equals("Animation", ignoreCase = true) || g.equals("أنمي", ignoreCase = true)
            }
        }
        val withBackdrop = movies.filter { it.backdropUrl.isNotBlank() }
        val heroPool = (if (withBackdrop.size >= 6) withBackdrop else withBackdrop + movies.filter { it.posterUrl.isNotBlank() })
            .distinctBy { "${it.type}:${it.id}" }
            .take(6)

        _heroMovies.value = if (heroPool.isNotEmpty()) heroPool else movies.take(6)
        _trendingMovies.value = moviesOnly.take(16)
        _popularMovies.value = moviesOnly.drop(16).ifEmpty { moviesOnly }.take(16)
        _latestSeries.value = seriesOnly.take(16)
        _popularSeries.value = seriesOnly.drop(16).ifEmpty { seriesOnly }.take(16)
        _topRated.value = movies
            .filter { it.rating >= 1.0 && it.rating < 9.95 }
            .sortedByDescending { it.rating }
            .take(16)
        _anime.value = animeOnly.take(16)
    }

    fun refreshLiveChannels(forceRefresh: Boolean = false) {
        liveCatalogJob?.cancel()
        liveCatalogJob = viewModelScope.launch {
            _isLiveLoading.value = true
            _liveErrorMessage.value = null
            try {
                val res = addonRepository.fetchLiveChannels(
                    genre = _selectedLiveGenre.value,
                    searchQuery = _liveSearchQuery.value.takeIf(String::isNotBlank),
                    forceRefresh = forceRefresh
                )
                _liveChannels.value = res.channels
                if (res.genres.isNotEmpty() || !res.hasTvAddons) {
                    _liveGenres.value = res.genres
                }
                _liveSupportsSearch.value = res.supportsSearch
                _hasTvAddons.value = res.hasTvAddons
                if (res.channels.isEmpty() && res.errors.isNotEmpty()) {
                    _liveErrorMessage.value = res.errors.first()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _liveErrorMessage.value = e.message ?: AppStrings.current().liveTvDefaultError
            } finally {
                _isLiveLoading.value = false
            }
        }
    }

    fun selectLiveGenre(genre: String?) {
        _selectedLiveGenre.value = genre
        refreshLiveChannels(forceRefresh = false)
    }

    fun updateLiveSearchQuery(query: String) {
        _liveSearchQuery.value = query
        liveCatalogJob?.cancel()
        liveCatalogJob = viewModelScope.launch {
            delay(320L)
            refreshLiveChannels(forceRefresh = false)
        }
    }

    fun playLiveChannel(
        channel: LiveChannel,
        onStreamsReady: (LiveChannel, AddonStream, List<AddonStream>) -> Unit
    ) {
        val channelKey = "${channel.addonBaseUrl}:${channel.id}"
        liveStreamJob?.cancel()
        liveStreamJob = viewModelScope.launch {
            _resolvingChannelId.value = channelKey
            _liveErrorMessage.value = null
            try {
                val result = addonRepository.getLiveChannelStreams(channel)
                val playable = result.streams.firstOrNull { it.isDirectPlayable && !it.url.isNullOrBlank() }
                if (playable != null) {
                    onStreamsReady(channel, playable, result.streams.filter { it.isDirectPlayable })
                } else {
                    val reason = result.errors.firstOrNull()
                    val strings = AppStrings.current()
                    _liveErrorMessage.value = if (!reason.isNullOrBlank()) {
                        "${channel.name}: $reason"
                    } else {
                        "${strings.playerNoChannelStreamError} (${channel.name})"
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _liveErrorMessage.value = e.message ?: AppStrings.current().liveTvDefaultError
            } finally {
                _resolvingChannelId.value = null
            }
        }
    }

    fun clearLiveError() {
        _liveErrorMessage.value = null
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun toggleFavorite(movie: Movie) {
        viewModelScope.launch {
            val exists = movieRepository.isFavorite(movie.id, movie.type).first()
            if (exists) {
                movieRepository.removeFromFavorites(movie.id, movie.type)
            } else {
                movieRepository.addToFavorites(movie)
            }
        }
    }

    fun cancelOngoingLoads() {
        catalogJob?.cancel()
        liveCatalogJob?.cancel()
        liveStreamJob?.cancel()
        _isLoading.value = false
        _isCategoryLoading.value = false
        _isLiveLoading.value = false
        _resolvingChannelId.value = null
    }
}
