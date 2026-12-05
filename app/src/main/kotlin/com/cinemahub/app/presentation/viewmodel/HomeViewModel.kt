package com.cinemahub.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.LiveChannel
import com.cinemahub.app.data.network.stremio.StremioAddonRepository
import com.cinemahub.app.data.repository.MovieRepositoryImpl
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.ui.localization.AppStrings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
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

    private val _latestSeries = MutableStateFlow<List<Movie>>(emptyList())
    val latestSeries: StateFlow<List<Movie>> = _latestSeries.asStateFlow()

    private val _popularSeries = MutableStateFlow<List<Movie>>(emptyList())
    val popularSeries: StateFlow<List<Movie>> = _popularSeries.asStateFlow()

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

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isCategoryLoading = MutableStateFlow(false)
    val isCategoryLoading: StateFlow<Boolean> = _isCategoryLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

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

    private var refreshJob: Job? = null
    private var categoryJob: Job? = null
    private var liveCatalogJob: Job? = null
    private var liveStreamJob: Job? = null

    init {
        refreshMovies()
        refreshLiveChannels()
        viewModelScope.launch {
            addonRepository.observeEnabledAddons()
                .drop(1)
                .collect {
                    refreshLiveChannels(forceRefresh = false)
                }
        }
    }

    private fun canonicalCategory(category: String): String = when (category.trim().lowercase()) {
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

    fun refreshMovies() {
        val cat = canonicalCategory(_selectedCategory.value)
        if (cat == "channels") {
            refreshLiveChannels(forceRefresh = true)
            return
        }
        if (cat != "all" ||
            _selectedTypeFilter.value != HomeTypeFilter.ALL ||
            _selectedSortOption.value != HomeSortOption.MOST_POPULAR
        ) {
            loadFilteredCatalog()
            return
        }
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                movieRepository.getAllMovies().collect { movies ->
                    if (movies.isNotEmpty()) {
                        updateCatalogLists(movies, updateHero = true)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: AppStrings.current().homeLoadErrorTitle
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun selectCategory(category: String) {
        val normalized = canonicalCategory(category)
        if (canonicalCategory(_selectedCategory.value) == normalized && _errorMessage.value == null) return
        _selectedCategory.value = normalized
        if (normalized == "channels") {
            _errorMessage.value = null
            refreshLiveChannels(forceRefresh = false)
            return
        }
        when (normalized) {
            "movies" -> _selectedTypeFilter.value = HomeTypeFilter.MOVIES
            "series" -> _selectedTypeFilter.value = HomeTypeFilter.SERIES
            "all" -> _selectedTypeFilter.value = HomeTypeFilter.ALL
        }
        loadFilteredCatalog()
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
        val category = canonicalCategory(_selectedCategory.value)
        val typeFilter = _selectedTypeFilter.value
        val sortOption = _selectedSortOption.value

        if (category == "all" &&
            typeFilter == HomeTypeFilter.ALL &&
            sortOption == HomeSortOption.MOST_POPULAR
        ) {
            categoryJob?.cancel()
            _isCategoryLoading.value = false
            refreshMovies()
            return
        }

        categoryJob?.cancel()
        categoryJob = viewModelScope.launch {
            _isCategoryLoading.value = true
            _errorMessage.value = null
            try {
                val includeMovies = typeFilter != HomeTypeFilter.SERIES && category != "series"
                val includeSeries = typeFilter != HomeTypeFilter.MOVIES && category != "movies"
                val fetched = movieRepository.fetchCatalogByCategory(
                    category = category,
                    includeMovies = includeMovies,
                    includeSeries = includeSeries,
                    movieSortBy = sortOption.movieSortBy,
                    tvSortBy = sortOption.tvSortBy
                )
                if (fetched.combined.isNotEmpty()) {
                    applyStructuredCatalog(
                        category = category,
                        includeMovies = includeMovies,
                        includeSeries = includeSeries,
                        result = fetched
                    )
                } else {
                    // Keep existing lists intact when no items are returned
                    _errorMessage.value = AppStrings.current().gridEmptyDefault
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                // Preserve previously loaded lists on failure
                _errorMessage.value = e.message ?: AppStrings.current().homeLoadErrorTitle
            } finally {
                _isCategoryLoading.value = false
            }
        }
    }

    private fun applyStructuredCatalog(
        category: String,
        includeMovies: Boolean,
        includeSeries: Boolean,
        result: com.cinemahub.app.data.repository.CatalogFetchResult
    ) {
        _displayedCategory.value = category
        if (_heroMovies.value.isEmpty()) {
            val withBackdrop = result.combined.filter { it.backdropUrl.isNotBlank() }
            val heroPool = (if (withBackdrop.size >= 6) withBackdrop else withBackdrop + result.combined.filter { it.posterUrl.isNotBlank() })
                .distinctBy { "${it.type}:${it.id}" }
                .take(6)
            _heroMovies.value = if (heroPool.isNotEmpty()) heroPool else result.combined.take(6)
        }

        val isMoviesTab = category == "movies" || (category == "all" && includeMovies && !includeSeries)
        val isSeriesTab = category == "series" || (category == "all" && !includeMovies && includeSeries)

        when {
            isMoviesTab -> {
                _trendingMovies.value = result.trendingMovies
                _popularMovies.value = result.popularMovies
                _latestSeries.value = emptyList()
                _popularSeries.value = emptyList()
                _topRated.value = result.topRatedMovies
                _anime.value = emptyList()
            }

            isSeriesTab -> {
                _trendingMovies.value = emptyList()
                _popularMovies.value = emptyList()
                _latestSeries.value = result.trendingSeries
                _popularSeries.value = result.popularSeries
                _topRated.value = result.topRatedSeries
                _anime.value = emptyList()
            }

            category == "anime" -> {
                _trendingMovies.value = emptyList()
                _popularMovies.value = emptyList()
                _latestSeries.value = emptyList()
                _popularSeries.value = emptyList()
                _topRated.value = result.anime.filter { it.rating >= 1.0 && it.rating < 9.95 }.sortedByDescending { it.rating }.take(16)
                _anime.value = result.anime
            }

            else -> {
                _trendingMovies.value = result.trendingMovies
                _popularMovies.value = emptyList()
                _latestSeries.value = result.trendingSeries
                _popularSeries.value = emptyList()
                _topRated.value = (result.topRatedMovies + result.topRatedSeries)
                    .distinctBy { "${it.type}:${it.id}" }
                    .sortedByDescending { it.rating }
                    .take(16)
                _anime.value = result.anime
            }
        }
    }

    private fun updateCatalogLists(movies: List<Movie>, updateHero: Boolean) {
        if (movies.isEmpty()) return
        _displayedCategory.value = "all"
        val movieList = movies.filter { it.type == "movie" }
        val seriesList = movies.filter { it.type == "series" }
        val animeList = movies.filter {
            it.type == "anime" || (it.type == "series" && it.genre.any { genre -> genre.contains("anime", true) || genre == "أنمي" })
        }

        if (updateHero) {
            val heroPool = buildList {
                val topM = movieList.sortedByDescending { it.backdropUrl.isNotBlank() }
                    .filter { it.backdropUrl.isNotBlank() || it.posterUrl.isNotBlank() }
                    .take(4)
                val topS = seriesList.sortedByDescending { it.backdropUrl.isNotBlank() }
                    .filter { it.backdropUrl.isNotBlank() || it.posterUrl.isNotBlank() }
                    .take(3)
                for (i in 0 until maxOf(topM.size, topS.size)) {
                    topM.getOrNull(i)?.let(::add)
                    topS.getOrNull(i)?.let(::add)
                }
            }.distinctBy { "${it.type}:${it.id}" }.take(6)
            _heroMovies.value = if (heroPool.isNotEmpty()) heroPool else movies.take(6)
        }

        _trendingMovies.value = movieList
        _popularMovies.value = emptyList()
        _latestSeries.value = seriesList
        _popularSeries.value = emptyList()
        _topRated.value = movies
            .filter { it.rating >= 1.0 && it.rating < 9.95 }
            .sortedByDescending { it.rating }
            .take(16)
        _anime.value = animeList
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

    fun clearError() {
        _errorMessage.value = null
    }

    fun cancelOngoingLoads() {
        refreshJob?.cancel()
        categoryJob?.cancel()
        liveCatalogJob?.cancel()
        liveStreamJob?.cancel()
        _isLoading.value = false
        _isCategoryLoading.value = false
        _isLiveLoading.value = false
        _resolvingChannelId.value = null
    }
}
