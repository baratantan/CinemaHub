package com.cinemahub.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.EpisodeInfo
import com.cinemahub.app.data.network.stremio.LiveChannel
import com.cinemahub.app.data.network.stremio.SeasonInfo
import com.cinemahub.app.data.network.stremio.StremioAddonRepository
import com.cinemahub.app.data.network.stremio.StremioSubtitle
import com.cinemahub.app.data.repository.MovieRepositoryImpl
import com.cinemahub.app.ui.localization.AppStrings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EpisodeSwitchResult(
    val streamUrl: String,
    val title: String,
    val posterUrl: String,
    val backdropUrl: String,
    val episodeLabel: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val subtitles: List<StremioSubtitle>,
    val requestHeaders: Map<String, String>,
    val fallbackStreams: List<AddonStream>
)

data class ChannelSwitchResult(
    val streamUrl: String,
    val channelId: String,
    val channelName: String,
    val logoUrl: String,
    val backdropUrl: String,
    val addonName: String,
    val subtitles: List<StremioSubtitle>,
    val requestHeaders: Map<String, String>,
    val fallbackStreams: List<AddonStream>
)

@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val movieRepository: MovieRepositoryImpl,
    private val addonRepository: StremioAddonRepository
) : ViewModel() {

    private val _seasons = MutableStateFlow<List<SeasonInfo>>(emptyList())
    val seasons: StateFlow<List<SeasonInfo>> = _seasons.asStateFlow()

    private val _selectedSeason = MutableStateFlow<Int?>(null)
    val selectedSeason: StateFlow<Int?> = _selectedSeason.asStateFlow()

    private val _allEpisodes = MutableStateFlow<List<EpisodeInfo>>(emptyList())
    val allEpisodes: StateFlow<List<EpisodeInfo>> = _allEpisodes.asStateFlow()

    val filteredEpisodes: StateFlow<List<EpisodeInfo>> = combine(
        _allEpisodes,
        _selectedSeason
    ) { all, season ->
        val items = if (season == null) {
            all.sortedWith(compareBy(EpisodeInfo::seasonNumber, EpisodeInfo::episodeNumber))
        } else {
            all.filter { it.seasonNumber == season }
                .sortedBy { it.episodeNumber }
        }
        items
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _seriesPosterUrl = MutableStateFlow("")
    val seriesPosterUrl: StateFlow<String> = _seriesPosterUrl.asStateFlow()

    private val _seriesBackdropUrl = MutableStateFlow("")
    val seriesBackdropUrl: StateFlow<String> = _seriesBackdropUrl.asStateFlow()

    private val _isLoadingEpisodes = MutableStateFlow(false)
    val isLoadingEpisodes: StateFlow<Boolean> = _isLoadingEpisodes.asStateFlow()

    private val _allChannels = MutableStateFlow<List<LiveChannel>>(emptyList())
    private val _channelSearchQuery = MutableStateFlow("")
    val channelSearchQuery: StateFlow<String> = _channelSearchQuery.asStateFlow()

    val filteredChannels: StateFlow<List<LiveChannel>> = combine(
        _allChannels,
        _channelSearchQuery
    ) { channels, query ->
        val trimmed = query.trim()
        if (trimmed.isBlank()) channels
        else channels.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.addonName.contains(trimmed, ignoreCase = true) ||
                it.genres.any { g -> g.contains(trimmed, ignoreCase = true) }
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _isLoadingChannels = MutableStateFlow(false)
    val isLoadingChannels: StateFlow<Boolean> = _isLoadingChannels.asStateFlow()

    private val _isSwitchingSource = MutableStateFlow(false)
    val isSwitchingSource: StateFlow<Boolean> = _isSwitchingSource.asStateFlow()

    private val _switchError = MutableStateFlow<String?>(null)
    val switchError: StateFlow<String?> = _switchError.asStateFlow()

    private var loadedMediaId: String = ""
    private var resolvedImdbId: String? = null
    private var baseSeriesTitle: String = ""
    private var baseSeriesPoster: String = ""
    private var baseSeriesBackdrop: String = ""
    private var currentItemType: String = "movie"

    private var episodesJob: Job? = null
    private var channelsJob: Job? = null
    private var switchJob: Job? = null

    init {
        viewModelScope.launch {
            addonRepository.addonRemovedEvents.collect { event ->
                _allChannels.value = _allChannels.value.filterNot { it.addonBaseUrl in event.addonKeys }
            }
        }
    }

    fun initSeriesContext(
        movieId: String,
        itemType: String,
        imdbId: String?,
        initialSeason: Int?,
        fallbackTitle: String,
        fallbackPoster: String,
        fallbackBackdrop: String
    ) {
        if (movieId.isBlank() || itemType.equals("movie", ignoreCase = true) || itemType.equals("tv", ignoreCase = true)) {
            return
        }
        if (loadedMediaId == movieId && _seasons.value.isNotEmpty()) {
            return
        }
        loadedMediaId = movieId
        currentItemType = itemType
        resolvedImdbId = imdbId?.takeIf(String::isNotBlank)
        baseSeriesTitle = fallbackTitle.replace(EPISODE_SUFFIX_REGEX, "").trim().ifBlank { fallbackTitle }
        baseSeriesPoster = fallbackPoster
        baseSeriesBackdrop = fallbackBackdrop
        _seriesPosterUrl.value = fallbackPoster
        _seriesBackdropUrl.value = fallbackBackdrop
        _allEpisodes.value = emptyList()

        episodesJob?.cancel()
        episodesJob = viewModelScope.launch {
            _isLoadingEpisodes.value = true
            try {
                val details = movieRepository.getMediaDetails(movieId, itemType)
                if (resolvedImdbId.isNullOrBlank()) {
                    resolvedImdbId = details.imdbId
                }
                details.movie?.let { m ->
                    if (m.title.isNotBlank()) baseSeriesTitle = m.title
                    if (m.posterUrl.isNotBlank()) {
                        baseSeriesPoster = m.posterUrl
                        _seriesPosterUrl.value = m.posterUrl
                    }
                    if (m.backdropUrl.isNotBlank()) {
                        baseSeriesBackdrop = m.backdropUrl
                        _seriesBackdropUrl.value = m.backdropUrl
                    }
                }
                _seasons.value = details.seasons
                val targetSeason = initialSeason?.takeIf { s ->
                    details.seasons.any { it.seasonNumber == s }
                } ?: details.seasons.firstOrNull()?.seasonNumber

                _selectedSeason.value = targetSeason

                val seeded = (details.allEpisodes + details.initialEpisodes)
                    .distinctBy { "${it.seasonNumber}_${it.episodeNumber}" }
                    .sortedWith(compareBy(EpisodeInfo::seasonNumber, EpisodeInfo::episodeNumber))
                if (seeded.isNotEmpty()) {
                    _allEpisodes.value = seeded
                }

                if (targetSeason != null && _allEpisodes.value.none { it.seasonNumber == targetSeason }) {
                    val fetched = movieRepository.getSeasonEpisodes(movieId, targetSeason)
                    mergeEpisodes(fetched)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Keep existing state gracefully
            } finally {
                _isLoadingEpisodes.value = false
            }
        }
    }

    fun selectSeason(seasonNumber: Int) {
        if (_selectedSeason.value == seasonNumber || loadedMediaId.isBlank()) return
        _selectedSeason.value = seasonNumber
        if (_allEpisodes.value.any { it.seasonNumber == seasonNumber }) {
            _isLoadingEpisodes.value = false
            return
        }
        episodesJob?.cancel()
        episodesJob = viewModelScope.launch {
            _isLoadingEpisodes.value = true
            try {
                val fetched = movieRepository.getSeasonEpisodes(loadedMediaId, seasonNumber)
                mergeEpisodes(fetched)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Preserve already cached episodes across other seasons
            } finally {
                _isLoadingEpisodes.value = false
            }
        }
    }

    private fun mergeEpisodes(newEpisodes: List<EpisodeInfo>) {
        if (newEpisodes.isEmpty()) return
        _allEpisodes.value = (_allEpisodes.value + newEpisodes)
            .distinctBy { "${it.seasonNumber}_${it.episodeNumber}" }
            .sortedWith(compareBy(EpisodeInfo::seasonNumber, EpisodeInfo::episodeNumber))
    }

    suspend fun resolveNextEpisode(currentSeason: Int?, currentEpisode: Int?): EpisodeInfo? {
        if (currentSeason == null || currentEpisode == null) return null

        findNextEpisodeInList(_allEpisodes.value, currentSeason, currentEpisode)?.let { return it }

        if (loadedMediaId.isBlank()) return null
        val nextSeason = _seasons.value
            .sortedBy { it.seasonNumber }
            .firstOrNull { it.seasonNumber > currentSeason }
            ?: return null

        if (_allEpisodes.value.none { it.seasonNumber == nextSeason.seasonNumber }) {
            runCatching {
                val fetched = movieRepository.getSeasonEpisodes(loadedMediaId, nextSeason.seasonNumber)
                mergeEpisodes(fetched)
            }.onFailure { err ->
                if (err is CancellationException) throw err
            }
        }

        return findNextEpisodeInList(_allEpisodes.value, currentSeason, currentEpisode)
    }

    fun switchToEpisode(
        episode: EpisodeInfo,
        onSwitched: (EpisodeSwitchResult) -> Unit
    ) {
        val imdb = resolvedImdbId?.takeIf(String::isNotBlank)
            ?: loadedMediaId.takeIf { it.startsWith("tt") }
        val strings = AppStrings.current()
        if (imdb.isNullOrBlank()) {
            _switchError.value = strings.playerNoEpisodeImdbError
            return
        }

        switchJob?.cancel()
        switchJob = viewModelScope.launch {
            _isSwitchingSource.value = true
            _switchError.value = null
            try {
                val res = addonRepository.getStreams(
                    imdbId = imdb,
                    type = currentItemType,
                    season = episode.seasonNumber,
                    episode = episode.episodeNumber
                )
                val playableStreams = res.streams.filter { it.isDirectPlayable && !it.url.isNullOrBlank() }
                val primary = playableStreams.firstOrNull()
                    ?: res.streams.firstOrNull { it.canStreamInApp }
                val primaryTarget = primary?.url ?: primary?.magnetUri
                if (primary != null && !primaryTarget.isNullOrBlank()) {
                    val subs = (primary.subtitles + res.subtitles).distinctBy { it.url }
                    val cleanTitle = baseSeriesTitle.ifBlank { strings.playerFallbackTitle }
                    val formattedCode = "S${episode.seasonNumber.toString().padStart(2, '0')}E${episode.episodeNumber.toString().padStart(2, '0')}"
                    onSwitched(
                        EpisodeSwitchResult(
                            streamUrl = primaryTarget,
                            title = "$cleanTitle • $formattedCode",
                            posterUrl = baseSeriesPoster,
                            backdropUrl = episode.stillUrl.ifBlank { baseSeriesBackdrop }.ifBlank { baseSeriesPoster },
                            episodeLabel = "S${episode.seasonNumber} E${episode.episodeNumber}",
                            seasonNumber = episode.seasonNumber,
                            episodeNumber = episode.episodeNumber,
                            subtitles = subs,
                            requestHeaders = primary.requestHeaders,
                            fallbackStreams = playableStreams
                        )
                    )
                } else {
                    _switchError.value = strings.playerNoEpisodeStreamError
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _switchError.value = e.message ?: strings.playerEpisodeFetchError
            } finally {
                _isSwitchingSource.value = false
            }
        }
    }

    fun initLiveChannelsContext() {
        val cached = addonRepository.liveCatalogState.value.channels
        if (cached.isNotEmpty() && _allChannels.value.isEmpty()) {
            _allChannels.value = cached
        }
        if (_allChannels.value.isNotEmpty()) return

        channelsJob?.cancel()
        channelsJob = viewModelScope.launch {
            _isLoadingChannels.value = true
            try {
                val res = addonRepository.fetchLiveChannels(forceRefresh = false)
                _allChannels.value = res.channels
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Non-fatal
            } finally {
                _isLoadingChannels.value = false
            }
        }
    }

    fun updateChannelSearch(query: String) {
        _channelSearchQuery.value = query
    }

    fun switchToChannel(
        channel: LiveChannel,
        onSwitched: (ChannelSwitchResult) -> Unit
    ) {
        switchJob?.cancel()
        switchJob = viewModelScope.launch {
            _isSwitchingSource.value = true
            _switchError.value = null
            try {
                val res = addonRepository.getLiveChannelStreams(channel)
                val playable = res.streams.filter { it.isDirectPlayable && !it.url.isNullOrBlank() }
                val primary = playable.firstOrNull()
                if (primary?.url != null) {
                    val subs = (primary.subtitles + res.subtitles).distinctBy { it.url }
                    onSwitched(
                        ChannelSwitchResult(
                            streamUrl = primary.url,
                            channelId = channel.id,
                            channelName = channel.name,
                            logoUrl = channel.logoUrl,
                            backdropUrl = channel.backdropUrl.ifBlank { channel.logoUrl },
                            addonName = channel.addonName,
                            subtitles = subs,
                            requestHeaders = primary.requestHeaders,
                            fallbackStreams = playable
                        )
                    )
                } else {
                    _switchError.value = "${AppStrings.current().playerNoChannelStreamError} (${channel.name})"
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _switchError.value = e.message ?: AppStrings.current().playerSwitchChannelError
            } finally {
                _isSwitchingSource.value = false
            }
        }
    }

    fun clearSwitchError() {
        _switchError.value = null
    }

    fun cancelOngoingLoads() {
        episodesJob?.cancel()
        channelsJob?.cancel()
        switchJob?.cancel()
        _isLoadingEpisodes.value = false
        _isLoadingChannels.value = false
        _isSwitchingSource.value = false
    }

    companion object {
        private val EPISODE_SUFFIX_REGEX = Regex("\\s*[•\\-]?\\s*S\\d{1,2}\\s*E\\d{1,3}", RegexOption.IGNORE_CASE)

        internal fun findNextEpisodeInList(
            episodes: List<EpisodeInfo>,
            currentSeason: Int,
            currentEpisode: Int
        ): EpisodeInfo? {
            val sorted = episodes.sortedWith(compareBy(EpisodeInfo::seasonNumber, EpisodeInfo::episodeNumber))
            return sorted.firstOrNull {
                it.seasonNumber == currentSeason && it.episodeNumber > currentEpisode
            } ?: sorted.firstOrNull {
                it.seasonNumber > currentSeason
            }
        }
    }
}
