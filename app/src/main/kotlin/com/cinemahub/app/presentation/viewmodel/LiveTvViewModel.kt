package com.cinemahub.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.LiveChannel
import com.cinemahub.app.data.network.stremio.StremioAddonRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LiveTvViewModel @Inject constructor(
    private val addonRepository: StremioAddonRepository
) : ViewModel() {

    private val _allChannels = MutableStateFlow<List<LiveChannel>>(emptyList())
    private val _availableGenres = MutableStateFlow<List<String>>(emptyList())
    val availableGenres: StateFlow<List<String>> = _availableGenres.asStateFlow()

    val availableAddons: StateFlow<List<String>> = _allChannels
        .map { list -> list.map(LiveChannel::addonName).filter(String::isNotBlank).distinct() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedGenre = MutableStateFlow<String?>(null)
    val selectedGenre: StateFlow<String?> = _selectedGenre.asStateFlow()

    private val _selectedAddon = MutableStateFlow<String?>(null)
    val selectedAddon: StateFlow<String?> = _selectedAddon.asStateFlow()

    val filteredChannels: StateFlow<List<LiveChannel>> = combine(
        _allChannels,
        _searchQuery,
        _selectedGenre,
        _selectedAddon
    ) { channels, query, genre, addon ->
        val trimmedQuery = query.trim()
        channels.filter { ch ->
            val addonOk = addon == null || ch.addonName.equals(addon, ignoreCase = true)
            val genreOk = genre == null ||
                ch.genres.any { it.equals(genre, ignoreCase = true) } ||
                ch.catalogName.equals(genre, ignoreCase = true)
            val searchOk = trimmedQuery.isBlank() ||
                ch.name.contains(trimmedQuery, ignoreCase = true) ||
                ch.addonName.contains(trimmedQuery, ignoreCase = true) ||
                ch.catalogName.contains(trimmedQuery, ignoreCase = true) ||
                ch.genres.any { it.contains(trimmedQuery, ignoreCase = true) }
            addonOk && genreOk && searchOk
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _hasTvAddons = MutableStateFlow(false)
    val hasTvAddons: StateFlow<Boolean> = _hasTvAddons.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _resolvingChannelId = MutableStateFlow<String?>(null)
    val resolvingChannelId: StateFlow<String?> = _resolvingChannelId.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var fetchJob: Job? = null
    private var playJob: Job? = null

    init {
        refresh(forceRefresh = false)
        viewModelScope.launch {
            addonRepository.observeEnabledAddons()
                .drop(1)
                .collect { refresh(forceRefresh = false) }
        }
    }

    fun refresh(forceRefresh: Boolean = true) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val result = addonRepository.fetchLiveChannels(forceRefresh = forceRefresh)
                _allChannels.value = result.channels
                _hasTvAddons.value = result.hasTvAddons
                val mergedGenres = (
                    result.genres +
                        result.channels.flatMap { ch ->
                            ch.genres.ifEmpty {
                                listOfNotNull(ch.catalogName.takeIf(String::isNotBlank))
                            }
                        }
                    ).map(String::trim).filter(String::isNotBlank).distinct()
                _availableGenres.value = mergedGenres
                if (result.channels.isEmpty() && result.errors.isNotEmpty()) {
                    _errorMessage.value = result.errors.first()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "تعذر جلب القنوات المباشرة."
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectGenre(genre: String?) {
        _selectedGenre.value = genre
    }

    fun selectAddon(addonName: String?) {
        _selectedAddon.value = addonName
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _selectedGenre.value = null
        _selectedAddon.value = null
    }

    fun playChannel(
        channel: LiveChannel,
        onStreamsReady: (LiveChannel, AddonStream, List<AddonStream>) -> Unit
    ) {
        val channelKey = "${channel.addonBaseUrl}:${channel.id}"
        playJob?.cancel()
        playJob = viewModelScope.launch {
            _resolvingChannelId.value = channelKey
            _errorMessage.value = null
            try {
                val result = addonRepository.getLiveChannelStreams(channel)
                val playable = result.streams.firstOrNull { it.isDirectPlayable && !it.url.isNullOrBlank() }
                if (playable != null) {
                    onStreamsReady(channel, playable, result.streams.filter { it.isDirectPlayable })
                } else {
                    val reason = result.errors.firstOrNull()
                    _errorMessage.value = if (!reason.isNullOrBlank()) {
                        "تعذر تشغيل قناة ${channel.name}: $reason"
                    } else {
                        "لم يتم العثور على رابط بث مباشر متوافق لقناة ${channel.name}."
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: "تعذر جلب رابط البث المباشر."
            } finally {
                _resolvingChannelId.value = null
            }
        }
    }
}
