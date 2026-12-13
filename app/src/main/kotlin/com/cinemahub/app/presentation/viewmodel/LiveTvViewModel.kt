package com.cinemahub.app.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.LiveChannel
import com.cinemahub.app.data.network.stremio.StremioAddonRepository
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.ui.localization.AppStrings
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LiveTvViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val addonRepository: StremioAddonRepository
) : ViewModel() {

    companion object {
        const val FAVORITES_FILTER = "__FAVORITES__"
    }

    private val _allChannels = MutableStateFlow<List<LiveChannel>>(emptyList())
    val totalChannelCount: StateFlow<Int> = _allChannels
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _availableGenres = MutableStateFlow<List<String>>(emptyList())
    val availableGenres: StateFlow<List<String>> = _availableGenres.asStateFlow()

    val availableAddons: StateFlow<List<String>> = _allChannels
        .map { list -> list.map(LiveChannel::addonName).filter(String::isNotBlank).distinct() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteChannelKeys: StateFlow<Set<String>> =
        CinemaHubPreferences.observeFavoriteLiveChannelKeys(context)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedGenre = MutableStateFlow<String?>(null)
    val selectedGenre: StateFlow<String?> = _selectedGenre.asStateFlow()

    private val _selectedAddon = MutableStateFlow<String?>(null)
    val selectedAddon: StateFlow<String?> = _selectedAddon.asStateFlow()

    @OptIn(FlowPreview::class)
    val filteredChannels: StateFlow<List<LiveChannel>> = combine(
        _allChannels,
        _searchQuery.debounce(180L),
        _selectedGenre,
        _selectedAddon,
        favoriteChannelKeys
    ) { channels, query, genre, addon, favKeys ->
        val trimmedQuery = query.trim()
        channels.filter { ch ->
            val notBackup = !ch.name.trim().endsWith("(BACKUP)", ignoreCase = true)
            val addonOk = addon == null || ch.addonName.equals(addon, ignoreCase = true)
            val genreOk = when (genre) {
                null -> true
                FAVORITES_FILTER, "المفضلة", "Favorites" -> channelKey(ch) in favKeys
                else -> ch.genres.any { it.equals(genre, ignoreCase = true) } ||
                    ch.catalogName.equals(genre, ignoreCase = true)
            }
            val searchOk = trimmedQuery.isBlank() ||
                ch.name.contains(trimmedQuery, ignoreCase = true) ||
                ch.addonName.contains(trimmedQuery, ignoreCase = true) ||
                ch.catalogName.contains(trimmedQuery, ignoreCase = true) ||
                ch.genres.any { it.contains(trimmedQuery, ignoreCase = true) }
            notBackup && addonOk && genreOk && searchOk
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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
        viewModelScope.launch {
            addonRepository.addonRemovedEvents.collect { event ->
                val remaining = _allChannels.value.filterNot { it.addonBaseUrl in event.addonKeys }
                _allChannels.value = remaining
                if (_selectedAddon.value != null &&
                    event.addonName.isNotBlank() &&
                    _selectedAddon.value.equals(event.addonName, ignoreCase = true)
                ) {
                    _selectedAddon.value = null
                }
                if (_resolvingChannelId.value?.startsWith("${event.baseUrl}:") == true) {
                    _resolvingChannelId.value = null
                }
                refresh(forceRefresh = true)
            }
        }
    }

    fun channelKey(channel: LiveChannel): String =
        "${channel.addonBaseUrl}:${channel.catalogType}:${channel.id}"

    fun toggleFavorite(channel: LiveChannel) {
        val key = channelKey(channel)
        viewModelScope.launch {
            CinemaHubPreferences.toggleFavoriteLiveChannel(context, key)
        }
    }

    fun refresh(forceRefresh: Boolean = true) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                val result = addonRepository.fetchLiveChannels(forceRefresh = forceRefresh)
                val visibleChannels = result.channels
                    .filterNot { it.name.trim().endsWith("(BACKUP)", ignoreCase = true) }
                    .distinctBy { channelKey(it) }
                _allChannels.value = visibleChannels
                _hasTvAddons.value = result.hasTvAddons
                val mergedGenres = (
                    result.genres +
                        visibleChannels.flatMap { ch ->
                            ch.genres.ifEmpty {
                                listOfNotNull(ch.catalogName.takeIf(String::isNotBlank))
                            }
                        }
                    ).map(String::trim)
                    .filter {
                        it.isNotBlank() &&
                            !it.equals(FAVORITES_FILTER, ignoreCase = true) &&
                            !it.equals("المفضلة", ignoreCase = true) &&
                            !it.equals("Favorites", ignoreCase = true)
                    }
                    .distinct()
                _availableGenres.value = mergedGenres
                if (visibleChannels.isEmpty() && result.errors.isNotEmpty()) {
                    _errorMessage.value = result.errors.first()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: AppStrings.current().liveTvDefaultError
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
                    val strings = AppStrings.current()
                    _errorMessage.value = if (!reason.isNullOrBlank()) {
                        "${channel.name}: $reason"
                    } else {
                        "${strings.playerNoChannelStreamError} (${channel.name})"
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _errorMessage.value = e.message ?: AppStrings.current().liveTvDefaultError
            } finally {
                _resolvingChannelId.value = null
            }
        }
    }

    fun cancelOngoingLoads() {
        fetchJob?.cancel()
        playJob?.cancel()
        _isLoading.value = false
        _resolvingChannelId.value = null
    }
}
