package com.cinemahub.app.presentation.screens.player

import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.LiveChannel
import com.cinemahub.app.data.network.stremio.StremioSubtitle
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class PlaybackPayload(
    val streamUrl: String,
    val subtitles: List<StremioSubtitle> = emptyList(),
    val requestHeaders: Map<String, String> = emptyMap(),
    val magnetUri: String? = null,
    val backdropUrl: String = "",
    val episodeLabel: String = "",
    val isLiveStream: Boolean = false,
    val fallbackStreams: List<AddonStream> = emptyList(),
    val imdbId: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val channelId: String? = null
)

data class StreamsLaunchPayload(
    val itemId: String,
    val itemType: String,
    val title: String,
    val posterUrl: String,
    val backdropUrl: String,
    val imdbId: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val episodeLabel: String = "",
    val liveChannel: LiveChannel? = null
) {
    val isLiveChannel: Boolean
        get() = liveChannel != null || itemType.equals("tv", ignoreCase = true)
}

/**
 * In-memory handoff for rich playback & stream-selection metadata
 * between screens without exceeding NavController URI size limits.
 */
object PlaybackSessionCache {
    private val payloads = ConcurrentHashMap<String, PlaybackPayload>()

    fun put(payload: PlaybackPayload) {
        payloads[payload.streamUrl] = payload
    }

    fun get(streamUrl: String): PlaybackPayload? = payloads[streamUrl]
}

object StreamsSessionCache {
    private val payloads = ConcurrentHashMap<String, StreamsLaunchPayload>()

    fun put(payload: StreamsLaunchPayload): String {
        val key = UUID.randomUUID().toString()
        payloads[key] = payload
        return key
    }

    fun get(key: String): StreamsLaunchPayload? = payloads[key]
}
