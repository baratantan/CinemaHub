package com.cinemahub.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinemahub.app.data.network.stremio.StremioAddonRepository
import com.cinemahub.app.data.repository.MovieRepositoryImpl
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.presentation.components.MovieSortOrder
import com.cinemahub.app.ui.localization.AppStrings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val movieRepository: MovieRepositoryImpl,
    private val addonRepository: StremioAddonRepository
) : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Movie>>(emptyList())
    val searchResults: StateFlow<List<Movie>> = _searchResults.asStateFlow()

    private val _selectedGenre = MutableStateFlow("الكل")
    val selectedGenre: StateFlow<String> = _selectedGenre.asStateFlow()

    private val _yearFilter = MutableStateFlow("")
    val yearFilter: StateFlow<String> = _yearFilter.asStateFlow()

    private val _minimumRating = MutableStateFlow(0f)
    val minimumRating: StateFlow<Float> = _minimumRating.asStateFlow()

    private val _sortOrder = MutableStateFlow(MovieSortOrder.NEWEST)
    val sortOrder: StateFlow<MovieSortOrder> = _sortOrder.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _hasMore = MutableStateFlow(false)
    val hasMore: StateFlow<Boolean> = _hasMore.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var currentPage: Int = 1
    private var currentTotalPages: Int = 1
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            addonRepository.addonRemovedEvents.collect { event ->
                _searchResults.value = _searchResults.value.filterNot { it.sourceAddonUrl in event.addonKeys }
                if (_searchQuery.value.isNotBlank()) {
                    loadFirstPage(debounceMs = 0L)
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        if (_searchQuery.value == query) return
        _searchQuery.value = query
        loadFirstPage(debounceMs = 260L)
    }

    fun updateGenre(genre: String) {
        if (_selectedGenre.value == genre) return
        _selectedGenre.value = genre
        if (_searchQuery.value.isNotBlank()) {
            loadFirstPage(debounceMs = 0L)
        }
    }

    fun updateYear(year: String) {
        val sanitized = year.filter(Char::isDigit).take(4)
        if (_yearFilter.value == sanitized) return
        _yearFilter.value = sanitized
        if (_searchQuery.value.isNotBlank() && (sanitized.isEmpty() || sanitized.length == 4)) {
            loadFirstPage(debounceMs = 0L)
        }
    }

    fun updateMinimumRating(rating: Float) {
        _minimumRating.value = rating
    }

    fun updateSortOrder(order: MovieSortOrder) {
        if (_sortOrder.value == order) return
        _sortOrder.value = order
        if (_searchQuery.value.isNotBlank()) {
            loadFirstPage(debounceMs = 0L)
        }
    }

    fun resetFilters() {
        _selectedGenre.value = "الكل"
        _yearFilter.value = ""
        _minimumRating.value = 0f
        _sortOrder.value = MovieSortOrder.NEWEST
        if (_searchQuery.value.isNotBlank()) {
            loadFirstPage(debounceMs = 0L)
        }
    }

    fun retrySearch() {
        if (_searchQuery.value.isNotBlank()) {
            loadFirstPage(debounceMs = 0L)
        }
    }

    private fun loadFirstPage(debounceMs: Long) {
        searchJob?.cancel()
        currentPage = 1
        currentTotalPages = 1
        _searchResults.value = emptyList()
        _errorMessage.value = null
        _isLoadingMore.value = false

        val normalized = _searchQuery.value.trim()
        if (normalized.isBlank()) {
            _isLoading.value = false
            _hasMore.value = false
            return
        }

        _hasMore.value = true
        _isLoading.value = true

        searchJob = viewModelScope.launch {
            try {
                if (debounceMs > 0L) {
                    delay(debounceMs)
                }
                val res = movieRepository.searchMoviesPaginated(query = normalized, page = 1)
                currentPage = res.page
                currentTotalPages = res.totalPages.coerceAtMost(MovieRepositoryImpl.MAX_TMDB_PAGE)
                _searchResults.value = res.items.distinctBy { "${it.type}:${it.id}" }
                _hasMore.value = res.hasMore &&
                    currentPage < currentTotalPages &&
                    currentPage < MovieRepositoryImpl.MAX_TMDB_PAGE
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _searchResults.value = emptyList()
                _hasMore.value = false
                _errorMessage.value = e.message ?: AppStrings.current().searchDefaultError
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadNextPage() {
        val normalized = _searchQuery.value.trim()
        if (normalized.isBlank() ||
            _isLoading.value ||
            _isLoadingMore.value ||
            !_hasMore.value ||
            currentPage >= currentTotalPages ||
            currentPage >= MovieRepositoryImpl.MAX_TMDB_PAGE
        ) return

        val nextPage = currentPage + 1
        _isLoadingMore.value = true

        searchJob = viewModelScope.launch {
            try {
                val res = movieRepository.searchMoviesPaginated(query = normalized, page = nextPage)
                currentPage = nextPage
                currentTotalPages = res.totalPages.coerceAtMost(MovieRepositoryImpl.MAX_TMDB_PAGE)
                if (res.items.isNotEmpty()) {
                    _searchResults.value = (_searchResults.value + res.items)
                        .distinctBy { "${it.type}:${it.id}" }
                }
                _hasMore.value = res.hasMore &&
                    currentPage < currentTotalPages &&
                    currentPage < MovieRepositoryImpl.MAX_TMDB_PAGE
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Keep loaded results intact when pagination fails
            } finally {
                _isLoadingMore.value = false
            }
        }
    }

    fun cancelOngoingLoads() {
        searchJob?.cancel()
        _isLoading.value = false
        _isLoadingMore.value = false
    }
}
