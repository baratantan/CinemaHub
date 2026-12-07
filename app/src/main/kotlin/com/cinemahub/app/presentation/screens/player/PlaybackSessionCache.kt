package com.cinemahub.app.presentation.screens.player

import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.LiveChannel
import com.cinemahub.app.data.network.stremio.StremioSubtitle
import java.util.Collections
import java.util.UUID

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
    val channelId: String? = null,
    val addonBaseUrl: String? = null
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
    val liveChannel: LiveChannel? = null,
    val addonBaseUrl: String? = null
) {
    val isLiveChannel: Boolean
        get() = liveChannel != null || itemType.equals("tv", ignoreCase = true)
}

private const val MAX_SESSION_CACHE_ENTRIES = 24

private fun <K, V> boundedLruMap(): MutableMap<K, V> = Collections.synchronizedMap(
    object : LinkedHashMap<K, V>(MAX_SESSION_CACHE_ENTRIES + 4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean =
            size > MAX_SESSION_CACHE_ENTRIES
    }
)

/**
 * Bounded in-memory handoff for rich playback & stream-selection metadata
 * between screens without exceeding NavController URI size limits or leaking RAM.
 */
object PlaybackSessionCache {
    private val payloads = boundedLruMap<String, PlaybackPayload>()

    fun put(payload: PlaybackPayload) {
        payloads[payload.streamUrl] = payload
    }

    fun get(streamUrl: String): PlaybackPayload? = payloads[streamUrl]

    fun purgeAddon(addonKeys: Set<String>, channelIds: Set<String> = emptySet()) {
        if (addonKeys.isEmpty() && channelIds.isEmpty()) return
        synchronized(payloads) {
            val iterator = payloads.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                val payload = entry.value
                val matchesAddon = payload.addonBaseUrl in addonKeys ||
                    (payload.channelId != null && payload.channelId in channelIds) ||
                    addonKeys.any { key -> payload.streamUrl.startsWith(key, ignoreCase = true) }
                if (matchesAddon) {
                    iterator.remove()
                } else if (payload.fallbackStreams.any { it.addonBaseUrl in addonKeys }) {
                    entry.setValue(
                        payload.copy(
                            fallbackStreams = payload.fallbackStreams.filterNot { it.addonBaseUrl in addonKeys }
                        )
                    )
                }
            }
        }
    }
}

object StreamsSessionCache {
    private val payloads = boundedLruMap<String, StreamsLaunchPayload>()

    fun put(payload: StreamsLaunchPayload): String {
        val key = UUID.randomUUID().toString()
        payloads[key] = payload
        return key
    }

    fun get(key: String): StreamsLaunchPayload? = payloads[key]

    fun purgeAddon(addonKeys: Set<String>, channelIds: Set<String> = emptySet()) {
        if (addonKeys.isEmpty() && channelIds.isEmpty()) return
        synchronized(payloads) {
            val iterator = payloads.entries.iterator()
            while (iterator.hasNext()) {
                val payload = iterator.next().value
                val matchesAddon = payload.addonBaseUrl in addonKeys ||
                    payload.liveChannel?.addonBaseUrl in addonKeys ||
                    (payload.liveChannel?.id != null && payload.liveChannel.id in channelIds)
                if (matchesAddon) {
                    iterator.remove()
                }
            }
        }
    }
}
