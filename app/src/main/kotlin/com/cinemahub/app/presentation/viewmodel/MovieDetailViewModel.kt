package com.cinemahub.app.presentation.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.CastMemberInfo
import com.cinemahub.app.data.network.stremio.EpisodeInfo
import com.cinemahub.app.data.network.stremio.SeasonInfo
import com.cinemahub.app.data.network.stremio.StremioAddonRepository
import com.cinemahub.app.data.network.stremio.StremioSubtitle
import com.cinemahub.app.data.network.stremio.TrailerInfo
import com.cinemahub.app.data.repository.MovieRepositoryImpl
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.presentation.components.STREAM_FILTER_ALL
import com.cinemahub.app.presentation.components.STREAM_FILTER_OTHER
import com.cinemahub.app.ui.localization.AppStrings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MovieDetailViewModel @Inject constructor(
    private val movieRepository: MovieRepositoryImpl,
    private val addonRepository: StremioAddonRepository
) : ViewModel() {

    private val _movie = MutableStateFlow<Movie?>(null)
    val movie: StateFlow<Movie?> = _movie.asStateFlow()

    private val _imdbId = MutableStateFlow<String?>(null)
    val imdbId: StateFlow<String?> = _imdbId.asStateFlow()

    private val _isFavorite = MutableStateFlow(false)
    val isFavorite: StateFlow<Boolean> = _isFavorite.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _seasons = MutableStateFlow<List<SeasonInfo>>(emptyList())
    val seasons: StateFlow<List<SeasonInfo>> = _seasons.asStateFlow()

    private val _selectedSeason = MutableStateFlow<Int?>(null)
    val selectedSeason: StateFlow<Int?> = _selectedSeason.asStateFlow()

    private val _episodes = MutableStateFlow<List<EpisodeInfo>>(emptyList())
    val episodes: StateFlow<List<EpisodeInfo>> = _episodes.asStateFlow()

    private val _selectedEpisode = MutableStateFlow<EpisodeInfo?>(null)
    val selectedEpisode: StateFlow<EpisodeInfo?> = _selectedEpisode.asStateFlow()

    private val _isLoadingEpisodes = MutableStateFlow(false)
    val isLoadingEpisodes: StateFlow<Boolean> = _isLoadingEpisodes.asStateFlow()

    private val _cast = MutableStateFlow<List<CastMemberInfo>>(emptyList())
    val cast: StateFlow<List<CastMemberInfo>> = _cast.asStateFlow()

    private val _trailers = MutableStateFlow<List<TrailerInfo>>(emptyList())
    val trailers: StateFlow<List<TrailerInfo>> = _trailers.asStateFlow()

    private val _recommendations = MutableStateFlow<List<Movie>>(emptyList())
    val recommendations: StateFlow<List<Movie>> = _recommendations.asStateFlow()

    private val _releaseInfoFormatted = MutableStateFlow("")
    val releaseInfoFormatted: StateFlow<String> = _releaseInfoFormatted.asStateFlow()

    private val _statusLabel = MutableStateFlow("")
    val statusLabel: StateFlow<String> = _statusLabel.asStateFlow()

    private val _originalLanguageLabel = MutableStateFlow("")
    val originalLanguageLabel: StateFlow<String> = _originalLanguageLabel.asStateFlow()

    private val _seasonsCount = MutableStateFlow(0)
    val seasonsCount: StateFlow<Int> = _seasonsCount.asStateFlow()

    private val _episodesCount = MutableStateFlow(0)
    val episodesCount: StateFlow<Int> = _episodesCount.asStateFlow()

    private val _allStreams = MutableStateFlow<List<AddonStream>>(emptyList())
    val allStreams: StateFlow<List<AddonStream>> = _allStreams.asStateFlow()

    private val _subtitles = MutableStateFlow<List<StremioSubtitle>>(emptyList())
    val subtitles: StateFlow<List<StremioSubtitle>> = _subtitles.asStateFlow()

    private val _selectedQualityFilter = MutableStateFlow(STREAM_FILTER_ALL)
    val selectedQualityFilter: StateFlow<String> = _selectedQualityFilter.asStateFlow()

    private val _selectedAddonFilter = MutableStateFlow(STREAM_FILTER_ALL)
    val selectedAddonFilter: StateFlow<String> = _selectedAddonFilter.asStateFlow()

    val filteredStreams: StateFlow<List<AddonStream>> = combine(
        _allStreams,
        _selectedQualityFilter,
        _selectedAddonFilter
    ) { streams, qualityFilter, addonFilter ->
        streams.filter { stream ->
            val qualityOk = when (qualityFilter) {
                STREAM_FILTER_ALL, "الكل", "All" -> true
                STREAM_FILTER_OTHER, "أخرى", "Other" -> stream.quality !in setOf("4K", "1080p", "720p")
                else -> stream.quality == qualityFilter
            }
            val addonOk = addonFilter in setOf(STREAM_FILTER_ALL, "الكل", "All") || stream.addonName == addonFilter
            qualityOk && addonOk
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val availableAddonsInResults: StateFlow<List<String>> = _allStreams
        .map { list -> list.map(AddonStream::addonName).distinct() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val enabledStreamAddonsCount: StateFlow<Int> = addonRepository.observeEnabledAddons()
        .map { list ->
            list.count {
                "stream" in it.resources || StremioAddonRepository.TORRENT_SOURCE_TYPE in it.resources
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val favoriteKeys: StateFlow<Set<String>> = movieRepository.getFavorites()
        .map { list -> list.map { "${it.itemType}:${it.id}" }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _isLoadingStreams = MutableStateFlow(false)
    val isLoadingStreams: StateFlow<Boolean> = _isLoadingStreams.asStateFlow()

    private val _queriedStreamAddons = MutableStateFlow(0)
    val queriedStreamAddons: StateFlow<Int> = _queriedStreamAddons.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _streamError = MutableStateFlow<String?>(null)
    val streamError: StateFlow<String?> = _streamError.asStateFlow()

    private val _selectedStream = MutableStateFlow<AddonStream?>(null)
    val selectedStream: StateFlow<AddonStream?> = _selectedStream.asStateFlow()

    private var loadJob: Job? = null
    private var episodesJob: Job? = null
    private var streamsJob: Job? = null
    private var favoriteJob: Job? = null
    private var currentId: String = ""
    private var currentType: String = "movie"

    init {
        viewModelScope.launch {
            addonRepository.addonRemovedEvents.collect { event ->
                val remainingStreams = _allStreams.value.filterNot { it.addonBaseUrl in event.addonKeys }
                _allStreams.value = remainingStreams
                if (_selectedStream.value?.addonBaseUrl in event.addonKeys) {
                    _selectedStream.value = remainingStreams.firstOrNull { it.isDirectPlayable }
                        ?: remainingStreams.firstOrNull()
                }
                if (event.addonName.isNotBlank()) {
                    _subtitles.value = _subtitles.value.filterNot {
                        it.addonName.equals(event.addonName, ignoreCase = true)
                    }
                    if (_selectedAddonFilter.value.equals(event.addonName, ignoreCase = true)) {
                        _selectedAddonFilter.value = STREAM_FILTER_ALL
                    }
                }
            }
        }
    }

    fun loadMovie(movieId: String, type: String = "movie") {
        currentId = movieId
        currentType = type
        loadJob?.cancel()
        favoriteJob?.cancel()

        favoriteJob = viewModelScope.launch {
            movieRepository.isFavorite(movieId, type).collect {
                _isFavorite.value = it
            }
        }

        loadJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            _movie.value = null
            _imdbId.value = null
            _seasons.value = emptyList()
            _episodes.value = emptyList()
            _selectedSeason.value = null
            _selectedEpisode.value = null
            _allStreams.value = emptyList()
            _subtitles.value = emptyList()
            _cast.value = emptyList()
            _trailers.value = emptyList()
            _recommendations.value = emptyList()
            _releaseInfoFormatted.value = ""
            _statusLabel.value = ""
            _originalLanguageLabel.value = ""
            _seasonsCount.value = 0
            _episodesCount.value = 0

            try {
                val details = movieRepository.getMediaDetails(movieId, type)
                _movie.value = details.movie
                _imdbId.value = details.imdbId
                _seasons.value = details.seasons
                _episodes.value = details.initialEpisodes
                _cast.value = details.cast
                _trailers.value = details.trailers
                _recommendations.value = details.recommendations
                _releaseInfoFormatted.value = details.releaseInfoFormatted
                _statusLabel.value = details.statusLabel
                _originalLanguageLabel.value = details.originalLanguageLabel
                _seasonsCount.value = details.seasonsCount
                _episodesCount.value = details.episodesCount

                val firstSeason = details.seasons.firstOrNull()?.seasonNumber
                _selectedSeason.value = firstSeason
                val firstEpisode = details.initialEpisodes.firstOrNull()
                _selectedEpisode.value = firstEpisode

                val resolvedImdb = details.imdbId
                if (!resolvedImdb.isNullOrBlank()) {
                    fetchStreamsInternal(
                        imdbId = resolvedImdb,
                        type = type,
                        season = firstEpisode?.seasonNumber,
                        episode = firstEpisode?.episodeNumber
                    )
                } else {
                    _streamError.value = AppStrings.current().detailsNoImdbId
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: AppStrings.current().detailsLoadError
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun selectSeason(seasonNumber: Int) {
        if (_selectedSeason.value == seasonNumber) return
        _selectedSeason.value = seasonNumber
        episodesJob?.cancel()
        episodesJob = viewModelScope.launch {
            _isLoadingEpisodes.value = true
            try {
                val eps = movieRepository.getSeasonEpisodes(currentId, seasonNumber)
                _episodes.value = eps
                val firstEp = eps.firstOrNull()
                _selectedEpisode.value = firstEp
                val imdb = _imdbId.value
                if (!imdb.isNullOrBlank() && firstEp != null) {
                    fetchStreamsInternal(imdb, currentType, firstEp.seasonNumber, firstEp.episodeNumber)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _episodes.value = emptyList()
            } finally {
                _isLoadingEpisodes.value = false
            }
        }
    }

    fun selectEpisode(episode: EpisodeInfo) {
        _selectedEpisode.value = episode
        val imdb = _imdbId.value ?: return
        fetchStreamsInternal(imdb, currentType, episode.seasonNumber, episode.episodeNumber)
    }

    fun refreshStreams() {
        val imdb = _imdbId.value ?: return
        val ep = _selectedEpisode.value
        fetchStreamsInternal(imdb, currentType, ep?.seasonNumber, ep?.episodeNumber)
    }

    fun retryLoad() {
        if (currentId.isNotBlank()) loadMovie(currentId, currentType)
    }

    private fun fetchStreamsInternal(
        imdbId: String,
        type: String,
        season: Int? = null,
        episode: Int? = null
    ) {
        streamsJob?.cancel()
        streamsJob = viewModelScope.launch {
            _isLoadingStreams.value = true
            _streamError.value = null
            _allStreams.value = emptyList()
            _selectedStream.value = null
            try {
                val result = addonRepository.getStreams(
                    imdbId = imdbId,
                    type = type,
                    season = season,
                    episode = episode
                )
                _allStreams.value = result.streams
                _subtitles.value = result.subtitles
                _queriedStreamAddons.value = result.queriedStreamAddons
                _selectedStream.value = result.streams.firstOrNull { it.isDirectPlayable }
                    ?: result.streams.firstOrNull { it.canStreamInApp }
                    ?: result.streams.firstOrNull()
                if (result.streams.isEmpty()) {
                    val strings = AppStrings.current()
                    _streamError.value = when {
                        result.queriedStreamAddons == 0 ->
                            strings.streamsEmptyNoAddonsTitle
                        result.errors.isNotEmpty() ->
                            result.errors.joinToString(" | ")
                        else ->
                            strings.streamsEmptyDefaultTitle
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _streamError.value = e.message ?: AppStrings.current().detailsDefaultError
            } finally {
                _isLoadingStreams.value = false
            }
        }
    }

    fun setQualityFilter(quality: String) {
        _selectedQualityFilter.value = quality
    }

    fun setAddonFilter(addonName: String) {
        _selectedAddonFilter.value = addonName
    }

    fun selectStream(stream: AddonStream) {
        _selectedStream.value = stream
        Log.d("MovieDetailViewModel", "Selected Stremio stream: ${stream.addonName} - ${stream.quality}")
    }

    fun toggleFavorite() = viewModelScope.launch {
        val current = _movie.value ?: return@launch
        toggleFavoriteFor(current)
    }

    fun toggleFavoriteFor(target: Movie) = viewModelScope.launch {
        val currentlyFav = movieRepository.isFavorite(target.id, target.type).first()
        if (currentlyFav) {
            movieRepository.removeFromFavorites(target.id, target.type)
        } else {
            movieRepository.addToFavorites(target)
        }
    }

    fun cancelOngoingLoads() {
        loadJob?.cancel()
        episodesJob?.cancel()
        streamsJob?.cancel()
        favoriteJob?.cancel()
        _isLoading.value = false
        _isLoadingEpisodes.value = false
        _isLoadingStreams.value = false
    }
}
