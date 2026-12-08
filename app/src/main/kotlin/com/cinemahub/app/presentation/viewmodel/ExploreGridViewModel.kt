package com.cinemahub.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinemahub.app.data.network.stremio.StremioAddonRepository
import com.cinemahub.app.data.repository.MovieRepositoryImpl
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.ui.localization.AppStrings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ExploreGridViewModel @Inject constructor(
    private val movieRepository: MovieRepositoryImpl,
    private val addonRepository: StremioAddonRepository
) : ViewModel() {

    private val _items = MutableStateFlow<List<Movie>>(emptyList())
    val items: StateFlow<List<Movie>> = _items.asStateFlow()

    private val _sortOption = MutableStateFlow(HomeSortOption.MOST_POPULAR)
    val sortOption: StateFlow<HomeSortOption> = _sortOption.asStateFlow()

    private val _typeFilter = MutableStateFlow(HomeTypeFilter.ALL)
    val typeFilter: StateFlow<HomeTypeFilter> = _typeFilter.asStateFlow()

    private val _selectedGenre = MutableStateFlow("all")
    val selectedGenre: StateFlow<String> = _selectedGenre.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _hasMore = MutableStateFlow(true)
    val hasMore: StateFlow<Boolean> = _hasMore.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val favoriteKeys: StateFlow<Set<String>> = movieRepository.getFavorites()
        .map { list -> list.map { "${it.itemType}:${it.id}" }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private var currentMode: String = ""
    private var currentCategory: String = ""
    private var currentPage: Int = 1
    private var currentTotalPages: Int = 1
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            addonRepository.addonRemovedEvents.collect { event ->
                _items.value = _items.value.filterNot { it.sourceAddonUrl in event.addonKeys }
            }
        }
    }

    fun initialize(mode: String, categoryName: String = "") {
        if (currentMode == mode && currentCategory == categoryName && _items.value.isNotEmpty()) {
            return
        }
        currentMode = mode
        currentCategory = categoryName
        _sortOption.value = HomeSortOption.MOST_POPULAR
        _typeFilter.value = HomeTypeFilter.ALL
        _selectedGenre.value = if (mode == "category" && categoryName.isNotBlank()) {
            normalizeGenreKey(categoryName)
        } else {
            "all"
        }
        loadFirstPage()
    }

    fun setSortOption(option: HomeSortOption) {
        if (_sortOption.value == option) return
        _sortOption.value = option
        loadFirstPage()
    }

    fun setTypeFilter(filter: HomeTypeFilter) {
        if (_typeFilter.value == filter) return
        _typeFilter.value = filter
        loadFirstPage()
    }

    fun setGenreFilter(genreKey: String) {
        val normalized = normalizeGenreKey(genreKey)
        if (_selectedGenre.value == normalized) return
        _selectedGenre.value = normalized
        if (currentMode == "category") {
            currentCategory = normalized
        }
        loadFirstPage()
    }

    private fun normalizeGenreKey(raw: String): String = when (raw.trim().lowercase()) {
        "", "الكل", "all" -> "all"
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
        "أنمي", "انيمي", "anime", "animation" -> "anime"
        "أخرى", "اخرى", "other" -> "other"
        else -> raw.trim().lowercase()
    }

    fun retry() {
        loadFirstPage()
    }

    private fun loadFirstPage() {
        loadJob?.cancel()
        currentPage = 1
        currentTotalPages = 1
        _items.value = emptyList()
        _hasMore.value = true
        _errorMessage.value = null
        _isLoading.value = true
        _isLoadingMore.value = false

        loadJob = viewModelScope.launch {
            try {
                val activeCategory = if (currentMode == "category") {
                    _selectedGenre.value.ifBlank { currentCategory }
                } else {
                    _selectedGenre.value
                }
                val res = movieRepository.fetchPaginatedCatalog(
                    mode = currentMode,
                    categoryName = activeCategory,
                    page = 1,
                    movieSortBy = _sortOption.value.movieSortBy,
                    tvSortBy = _sortOption.value.tvSortBy,
                    includeMovies = _typeFilter.value != HomeTypeFilter.SERIES,
                    includeSeries = _typeFilter.value != HomeTypeFilter.MOVIES
                )
                currentPage = res.page
                currentTotalPages = res.totalPages.coerceAtMost(MovieRepositoryImpl.MAX_TMDB_PAGE)
                _items.value = res.items.distinctBy { "${it.type}:${it.id}" }
                _hasMore.value = res.hasMore &&
                    currentPage < currentTotalPages &&
                    currentPage < MovieRepositoryImpl.MAX_TMDB_PAGE
                if (_items.value.isEmpty()) {
                    _errorMessage.value = AppStrings.current().gridEmptyDefault
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                if (_items.value.isEmpty()) {
                    _errorMessage.value = e.message ?: AppStrings.current().gridLoadFailed
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadNextPage() {
        if (_isLoading.value ||
            _isLoadingMore.value ||
            !_hasMore.value ||
            currentPage >= currentTotalPages ||
            currentPage >= MovieRepositoryImpl.MAX_TMDB_PAGE
        ) return

        val nextPage = currentPage + 1
        _isLoadingMore.value = true

        loadJob = viewModelScope.launch {
            try {
                val activeCategory = if (currentMode == "category") {
                    _selectedGenre.value.ifBlank { currentCategory }
                } else {
                    _selectedGenre.value
                }
                val res = movieRepository.fetchPaginatedCatalog(
                    mode = currentMode,
                    categoryName = activeCategory,
                    page = nextPage,
                    movieSortBy = _sortOption.value.movieSortBy,
                    tvSortBy = _sortOption.value.tvSortBy,
                    includeMovies = _typeFilter.value != HomeTypeFilter.SERIES,
                    includeSeries = _typeFilter.value != HomeTypeFilter.MOVIES
                )
                currentPage = nextPage
                currentTotalPages = res.totalPages.coerceAtMost(MovieRepositoryImpl.MAX_TMDB_PAGE)
                if (res.items.isNotEmpty()) {
                    val merged = (_items.value + res.items).distinctBy { "${it.type}:${it.id}" }
                    _items.value = merged
                }
                _hasMore.value = res.hasMore &&
                    currentPage < currentTotalPages &&
                    currentPage < MovieRepositoryImpl.MAX_TMDB_PAGE
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Keep already loaded items intact when pagination fails
            } finally {
                _isLoadingMore.value = false
            }
        }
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
        loadJob?.cancel()
        _isLoading.value = false
        _isLoadingMore.value = false
    }
}
