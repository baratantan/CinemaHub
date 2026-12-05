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
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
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

    private val _episodes = MutableStateFlow<List<EpisodeInfo>>(emptyList())
    val episodes: StateFlow<List<EpisodeInfo>> = _episodes.asStateFlow()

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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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
                    if (m.posterUrl.isNotBlank()) baseSeriesPoster = m.posterUrl
                    if (m.backdropUrl.isNotBlank()) baseSeriesBackdrop = m.backdropUrl
                }
                _seasons.value = details.seasons
                val targetSeason = initialSeason?.takeIf { s ->
                    details.seasons.any { it.seasonNumber == s }
                } ?: details.seasons.firstOrNull()?.seasonNumber

                _selectedSeason.value = targetSeason
                if (targetSeason != null) {
                    val firstSeasonNum = details.seasons.firstOrNull()?.seasonNumber
                    _episodes.value = if (targetSeason == firstSeasonNum && details.initialEpisodes.isNotEmpty()) {
                        details.initialEpisodes
                    } else {
                        movieRepository.getSeasonEpisodes(movieId, targetSeason)
                    }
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
        episodesJob?.cancel()
        episodesJob = viewModelScope.launch {
            _isLoadingEpisodes.value = true
            try {
                _episodes.value = movieRepository.getSeasonEpisodes(loadedMediaId, seasonNumber)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _episodes.value = emptyList()
            } finally {
                _isLoadingEpisodes.value = false
            }
        }
    }

    fun switchToEpisode(
        episode: EpisodeInfo,
        onSwitched: (EpisodeSwitchResult) -> Unit
    ) {
        val imdb = resolvedImdbId?.takeIf(String::isNotBlank)
            ?: loadedMediaId.takeIf { it.startsWith("tt") }
        if (imdb.isNullOrBlank()) {
            _switchError.value = "لا يتوفر معرّف IMDb ID لجلب روابط هذه الحلقة."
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
                if (primary?.url != null) {
                    val subs = (primary.subtitles + res.subtitles).distinctBy { it.url }
                    val cleanTitle = baseSeriesTitle.ifBlank { "مشغل CineStream" }
                    val formattedCode = "S${episode.seasonNumber.toString().padStart(2, '0')}E${episode.episodeNumber.toString().padStart(2, '0')}"
                    onSwitched(
                        EpisodeSwitchResult(
                            streamUrl = primary.url,
                            title = "$cleanTitle • $formattedCode",
                            posterUrl = baseSeriesPoster,
                            backdropUrl = episode.stillUrl.ifBlank { baseSeriesBackdrop },
                            episodeLabel = "S${episode.seasonNumber} E${episode.episodeNumber}",
                            seasonNumber = episode.seasonNumber,
                            episodeNumber = episode.episodeNumber,
                            subtitles = subs,
                            requestHeaders = primary.requestHeaders,
                            fallbackStreams = playableStreams
                        )
                    )
                } else {
                    _switchError.value = "لم يتم العثور على رابط تشغيل مباشر للحلقة ${episode.episodeNumber}."
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _switchError.value = e.message ?: "تعذر جلب روابط الحلقة."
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
                    _switchError.value = "لم يتم العثور على بث مباشر متاح لقناة ${channel.name}."
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                _switchError.value = e.message ?: "تعذر تبديل القناة."
            } finally {
                _isSwitchingSource.value = false
            }
        }
    }

    fun clearSwitchError() {
        _switchError.value = null
    }

    private companion object {
        val EPISODE_SUFFIX_REGEX = Regex("\\s*[•\\-]?\\s*S\\d{1,2}\\s*E\\d{1,3}", RegexOption.IGNORE_CASE)
    }
}
