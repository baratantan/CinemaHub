package com.cinemahub.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.StremioAddonRepository
import com.cinemahub.app.data.network.stremio.StremioSubtitle
import com.cinemahub.app.data.repository.MovieRepositoryImpl
import com.cinemahub.app.presentation.components.STREAM_FILTER_ALL
import com.cinemahub.app.presentation.components.STREAM_FILTER_OTHER
import com.cinemahub.app.presentation.screens.player.StreamsLaunchPayload
import com.cinemahub.app.ui.localization.AppStrings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StreamsViewModel @Inject constructor(
    private val addonRepository: StremioAddonRepository,
    private val movieRepository: MovieRepositoryImpl
) : ViewModel() {

    private val _allStreams = MutableStateFlow<List<AddonStream>>(emptyList())
    val allStreams: StateFlow<List<AddonStream>> = _allStreams.asStateFlow()

    private val _subtitles = MutableStateFlow<List<StremioSubtitle>>(emptyList())
    val subtitles: StateFlow<List<StremioSubtitle>> = _subtitles.asStateFlow()

    private val _selectedQuality = MutableStateFlow(STREAM_FILTER_ALL)
    val selectedQuality: StateFlow<String> = _selectedQuality.asStateFlow()

    private val _selectedAddon = MutableStateFlow(STREAM_FILTER_ALL)
    val selectedAddon: StateFlow<String> = _selectedAddon.asStateFlow()

    val filteredStreams: StateFlow<List<AddonStream>> = combine(
        _allStreams,
        _selectedQuality,
        _selectedAddon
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

    val availableAddons: StateFlow<List<String>> = _allStreams
        .map { list -> list.map(AddonStream::addonName).distinct() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val enabledStreamAddonsCount: StateFlow<Int> = addonRepository.observeEnabledAddons()
        .map { list ->
            list.count {
                "stream" in it.resources || StremioAddonRepository.TORRENT_SOURCE_TYPE in it.resources
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _resolvedImdbId = MutableStateFlow<String?>(null)
    val resolvedImdbId: StateFlow<String?> = _resolvedImdbId.asStateFlow()

    private var currentPayload: StreamsLaunchPayload? = null
    private var fetchJob: Job? = null

    init {
        viewModelScope.launch {
            addonRepository.addonRemovedEvents.collect { event ->
                _allStreams.value = _allStreams.value.filterNot { it.addonBaseUrl in event.addonKeys }
                if (event.addonName.isNotBlank()) {
                    _subtitles.value = _subtitles.value.filterNot {
                        it.addonName.equals(event.addonName, ignoreCase = true)
                    }
                    if (_selectedAddon.value.equals(event.addonName, ignoreCase = true)) {
                        _selectedAddon.value = STREAM_FILTER_ALL
                    }
                }
            }
        }
    }

    fun loadStreams(payload: StreamsLaunchPayload, forceReload: Boolean = false) {
        if (!forceReload && currentPayload == payload && (_allStreams.value.isNotEmpty() || _isLoading.value)) {
            return
        }
        currentPayload = payload
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            _allStreams.value = emptyList()
            _subtitles.value = emptyList()
            _selectedQuality.value = STREAM_FILTER_ALL
            _selectedAddon.value = STREAM_FILTER_ALL

            try {
                val strings = AppStrings.current()
                if (payload.liveChannel != null) {
                    val result = addonRepository.getLiveChannelStreams(payload.liveChannel)
                    _allStreams.value = result.streams.distinctBy { it.id }
                    _subtitles.value = result.subtitles
                    if (result.streams.isEmpty()) {
                        _errorMessage.value = when {
                            result.queriedStreamAddons == 0 ->
                                strings.liveTvNoAddonsTitle
                            result.errors.isNotEmpty() ->
                                result.errors.joinToString(" | ")
                            else ->
                                strings.playerNoChannelStreamError
                        }
                    }
                } else {
                    var imdb = payload.imdbId?.takeIf(String::isNotBlank)
                    if (imdb == null) {
                        val details = movieRepository.getMediaDetails(payload.itemId, payload.itemType)
                        imdb = details.imdbId
                    }
                    _resolvedImdbId.value = imdb

                    if (imdb.isNullOrBlank()) {
                        _errorMessage.value = strings.detailsNoImdbId
                    } else {
                        val result = addonRepository.getStreams(
                            imdbId = imdb,
                            type = payload.itemType,
                            season = payload.seasonNumber,
                            episode = payload.episodeNumber
                        )
                        _allStreams.value = result.streams.distinctBy { it.id }
                        _subtitles.value = result.subtitles
                        if (result.streams.isEmpty()) {
                            _errorMessage.value = when {
                                result.queriedStreamAddons == 0 ->
                                    strings.streamsEmptyNoAddonsTitle
                                result.errors.isNotEmpty() ->
                                    result.errors.joinToString(" | ")
                                else ->
                                    strings.streamsEmptyDefaultTitle
                            }
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: AppStrings.current().detailsDefaultError
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun refresh() {
        currentPayload?.let { loadStreams(it, forceReload = true) }
    }

    fun setQualityFilter(quality: String) {
        _selectedQuality.value = quality
    }

    fun setAddonFilter(addon: String) {
        _selectedAddon.value = addon
    }

    fun cancelOngoingLoads() {
        fetchJob?.cancel()
        _isLoading.value = false
    }
}
