package com.cinemahub.app.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.StremioAddonRepository
import com.cinemahub.app.data.repository.MovieRepositoryImpl
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.domain.model.MovieReview
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MovieDetailViewModel @Inject constructor(
    private val movieRepository: MovieRepositoryImpl,
    private val addonRepository: StremioAddonRepository
) : ViewModel() {
    private val _movie = MutableStateFlow<Movie?>(null)
    val movie: StateFlow<Movie?> = _movie.asStateFlow()
    private val _isFavorite = MutableStateFlow(false)
    val isFavorite: StateFlow<Boolean> = _isFavorite.asStateFlow()
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    private val _videoLinks = MutableStateFlow<List<AddonStream>>(emptyList())
    val videoLinks: StateFlow<List<AddonStream>> = _videoLinks.asStateFlow()
    private val _isLoadingVideo = MutableStateFlow(false)
    val isLoadingVideo: StateFlow<Boolean> = _isLoadingVideo.asStateFlow()
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    private val _selectedVideoLink = MutableStateFlow<AddonStream?>(null)
    val selectedVideoLink: StateFlow<AddonStream?> = _selectedVideoLink.asStateFlow()
    private val _reviews = MutableStateFlow<List<MovieReview>>(emptyList())
    val reviews: StateFlow<List<MovieReview>> = _reviews.asStateFlow()
    private val _reviewRating = MutableStateFlow(0)
    val reviewRating: StateFlow<Int> = _reviewRating.asStateFlow()
    private val _reviewAuthorName = MutableStateFlow("مستخدم")
    val reviewAuthorName: StateFlow<String> = _reviewAuthorName.asStateFlow()
    private val _reviewComment = MutableStateFlow("")
    val reviewComment: StateFlow<String> = _reviewComment.asStateFlow()
    private val _isSubmittingReview = MutableStateFlow(false)
    val isSubmittingReview: StateFlow<Boolean> = _isSubmittingReview.asStateFlow()
    private val _reviewError = MutableStateFlow<String?>(null)
    val reviewError: StateFlow<String?> = _reviewError.asStateFlow()
    private val _reviewSubmitted = MutableStateFlow(false)
    val reviewSubmitted: StateFlow<Boolean> = _reviewSubmitted.asStateFlow()
    private var loadJob: Job? = null
    private var streamsJob: Job? = null
    private var currentId: String = ""
    private var currentType: String = "movie"

    fun loadMovie(movieId: String, type: String = "movie") {
        currentId = movieId
        currentType = type
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _isLoading.value = true
            _movie.value = null
            try {
                movieRepository.getMovie(movieId, type).collect { _movie.value = it }
                movieRepository.isFavorite(movieId, type).collect { _isFavorite.value = it }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (e: Exception) { _errorMessage.value = e.message ?: "تعذر تحميل بيانات العنصر." }
            finally { _isLoading.value = false }
        }
        loadAddonStreams(movieId, type)
    }

    fun retryLoad() {
        if (currentId.isNotBlank()) loadMovie(currentId, currentType)
    }

    fun loadAddonStreams(id: String, type: String) {
        currentId = id
        currentType = type
        streamsJob?.cancel()
        streamsJob = viewModelScope.launch {
            _isLoadingVideo.value = true
            _errorMessage.value = null
            _videoLinks.value = emptyList()
            _selectedVideoLink.value = null
            try {
                _videoLinks.value = addonRepository.getStreams(id, type)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (e: Exception) {
                _videoLinks.value = emptyList()
                _errorMessage.value = e.message ?: "تعذر تحميل المصادر من الإضافات."
            } finally { _isLoadingVideo.value = false }
        }
    }

    fun setReviewRating(value: Int) { if (value in 1..5) _reviewRating.value = value }
    fun setReviewAuthorName(value: String) { if (value.length <= 40) _reviewAuthorName.value = value }
    fun setReviewComment(value: String) { if (value.length <= 1000) _reviewComment.value = value }
    fun submitReview() { _reviewError.value = "مراجعات المستخدمين غير متاحة حالياً." }
    fun selectVideoLink(stream: AddonStream) {
        _selectedVideoLink.value = stream
        Log.d("MovieDetailViewModel", "Selected Stremio stream URL: ${stream.url}")
    }
    fun toggleFavorite() = viewModelScope.launch {
        val current = _movie.value ?: return@launch
        if (_isFavorite.value) movieRepository.removeFromFavorites(current.id, current.type)
        else movieRepository.addToFavorites(current)
        _isFavorite.value = !_isFavorite.value
    }
    fun clearError() { _errorMessage.value = null }
}
