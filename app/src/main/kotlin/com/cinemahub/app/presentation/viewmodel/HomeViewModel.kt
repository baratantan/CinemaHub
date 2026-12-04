package com.cinemahub.app.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.data.repository.MovieRepositoryImpl
import com.cinemahub.app.domain.model.Movie
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val movieRepository: MovieRepositoryImpl,
    @ApplicationContext context: Context
) : ViewModel() {
    private val _allMovies = MutableStateFlow<List<Movie>>(emptyList())
    val allMovies: StateFlow<List<Movie>> = _allMovies.asStateFlow()
    private val _trendingMovies = MutableStateFlow<List<Movie>>(emptyList())
    val trendingMovies: StateFlow<List<Movie>> = _trendingMovies.asStateFlow()
    private val _latestSeries = MutableStateFlow<List<Movie>>(emptyList())
    val latestSeries: StateFlow<List<Movie>> = _latestSeries.asStateFlow()
    private val _anime = MutableStateFlow<List<Movie>>(emptyList())
    val anime: StateFlow<List<Movie>> = _anime.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            CinemaHubPreferences.observeAddonUrls(context).distinctUntilChanged().collect {
                refreshMovies()
            }
        }
    }

    fun refreshMovies() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                movieRepository.getAllMovies().collect { movies ->
                    _allMovies.value = movies
                    _trendingMovies.value = movies.filter { it.type == "movie" }
                    _latestSeries.value = movies.filter { it.type == "series" }
                    _anime.value = movies.filter { it.type == "anime" || (it.type == "series" && it.genre.any { genre -> genre.contains("anime", true) }) }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "تعذر تحميل الكتالوج. أضف روابط إضافات Stremio من الإعدادات."
            } finally {
                if (currentCoroutineContext().isActive) _isLoading.value = false
            }
        }
    }

    fun clearError() { _errorMessage.value = null }
}
