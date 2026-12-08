package com.cinemahub.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cinemahub.app.data.local.dao.WatchHistoryDao
import com.cinemahub.app.domain.model.WatchHistory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class WatchHistoryViewModel @Inject constructor(private val watchHistoryDao: WatchHistoryDao) : ViewModel() {
    val watchHistory: StateFlow<List<WatchHistory>> = watchHistoryDao.getWatchHistory()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    suspend fun resumePositionMillis(itemId: String, itemType: String = MOVIE_TYPE): Long = withContext(Dispatchers.IO) {
        watchHistoryDao.getHistoryByItemOnce(itemId, itemType)?.progressInSeconds?.coerceAtLeast(0)?.times(1_000L) ?: 0L
    }

    suspend fun resumePositionMillisForEpisode(
        itemId: String,
        itemType: String = MOVIE_TYPE,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null,
        episodeLabel: String = ""
    ): Long = withContext(Dispatchers.IO) {
        val history = watchHistoryDao.getHistoryByItemOnce(itemId, itemType) ?: return@withContext 0L
        val savedMs = history.progressInSeconds.coerceAtLeast(0) * 1_000L
        if (savedMs <= 0L) return@withContext 0L

        val targetEp = when {
            seasonNumber != null && episodeNumber != null -> "S$seasonNumber E$episodeNumber"
            episodeLabel.isNotBlank() -> episodeLabel.trim()
            else -> ""
        }
        val storedEp = history.episodeLabel.trim()
        if (targetEp.isNotBlank() && storedEp.isNotBlank() && !storedEp.equals(targetEp, ignoreCase = true)) {
            return@withContext 0L
        }
        savedMs
    }

    fun saveProgress(
        itemId: String,
        title: String,
        videoUrl: String,
        positionMillis: Long,
        durationMillis: Long,
        posterUrl: String = "",
        itemType: String = MOVIE_TYPE,
        backdropUrl: String = "",
        episodeLabel: String = ""
    ) {
        if (itemId.isBlank() || videoUrl.isBlank()) return
        val durationSeconds = (durationMillis.coerceAtLeast(0L) / 1_000L).toInt()
        val positionSeconds = (positionMillis.coerceAtLeast(0L) / 1_000L).toInt()
        val savedPosition = if (durationSeconds > 0 && positionSeconds >= durationSeconds - 10) 0 else positionSeconds

        val parsedEpisode = episodeLabel.ifBlank { extractEpisodeLabel(title) }
        val cleanTitle = title.replace(EPISODE_SUFFIX_REGEX, "").trim().ifBlank { title }

        viewModelScope.launch(Dispatchers.IO) {
            val previous = watchHistoryDao.getHistoryByItemOnce(itemId, itemType)
            val resolvedDuration = if (durationSeconds > 0) durationSeconds else previous?.durationInSeconds ?: 0
            watchHistoryDao.addHistory(
                WatchHistory(
                    id = previous?.id ?: 0,
                    itemId = itemId,
                    itemType = itemType,
                    title = cleanTitle,
                    posterUrl = posterUrl.ifBlank { previous?.posterUrl.orEmpty() },
                    backdropUrl = backdropUrl.ifBlank { previous?.backdropUrl.orEmpty() },
                    episodeLabel = parsedEpisode.ifBlank { previous?.episodeLabel.orEmpty() },
                    lastWatchedAt = System.currentTimeMillis(),
                    progressInSeconds = savedPosition,
                    durationInSeconds = resolvedDuration,
                    videoUrl = videoUrl
                )
            )
        }
    }

    private fun extractEpisodeLabel(rawTitle: String): String {
        val match = EPISODE_CODE_REGEX.find(rawTitle) ?: return ""
        val s = match.groupValues[1].toIntOrNull() ?: return ""
        val e = match.groupValues[2].toIntOrNull() ?: return ""
        return "S$s E$e"
    }

    companion object {
        const val MOVIE_TYPE = "movie"
        private val EPISODE_CODE_REGEX = Regex("S(\\d{1,2})\\s*E(\\d{1,3})", RegexOption.IGNORE_CASE)
        private val EPISODE_SUFFIX_REGEX = Regex("\\s*[•\\-]?\\s*S\\d{1,2}\\s*E\\d{1,3}", RegexOption.IGNORE_CASE)
    }
}
