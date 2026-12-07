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
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            addonRepository.addonRemovedEvents.collect { event ->
                _searchResults.value = _searchResults.value.filterNot { it.sourceAddonUrl in event.addonKeys }
                if (_searchQuery.value.isNotBlank()) {
                    runSearch(_searchQuery.value)
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        runSearch(query)
    }

    fun retrySearch() = runSearch(_searchQuery.value)

    private fun runSearch(query: String) {
        _errorMessage.value = null
        searchJob?.cancel()
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            _isLoading.value = false
            return
        }
        searchJob = viewModelScope.launch {
            _isLoading.value = true
            try { movieRepository.searchMovies(query.trim()).collect { _searchResults.value = it } }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (e: Exception) { _searchResults.value = emptyList(); _errorMessage.value = e.message ?: AppStrings.current().searchDefaultError }
            finally { _isLoading.value = false }
        }
    }

    fun cancelOngoingLoads() {
        searchJob?.cancel()
        _isLoading.value = false
    }
}
