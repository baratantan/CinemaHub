package com.cinemahub.app.presentation.screens.player

import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.LiveChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackSessionCacheTest {

    @Test
    fun `PlaybackSessionCache purgeAddon removes matching payloads and strips matching fallback streams`() {
        val removedBase = "https://removed-addon.example.com"
        val keptBase = "https://kept-addon.example.com"

        val removedByAddon = PlaybackPayload(
            streamUrl = "https://cdn.example.com/removed/1.m3u8",
            addonBaseUrl = removedBase
        )
        val removedByChannel = PlaybackPayload(
            streamUrl = "https://cdn.example.com/live/ch1.m3u8",
            isLiveStream = true,
            channelId = "ch_removed_1",
            addonBaseUrl = null
        )
        val removedByUrlPrefix = PlaybackPayload(
            streamUrl = "$removedBase/stream/movie/tt123.mp4",
            addonBaseUrl = null
        )
        val keptWithMixedFallbacks = PlaybackPayload(
            streamUrl = "https://cdn.example.com/kept/main.m3u8",
            addonBaseUrl = keptBase,
            fallbackStreams = listOf(
                AddonStream(
                    id = "1",
                    addonName = "Removed",
                    addonBaseUrl = removedBase,
                    title = "Removed Mirror",
                    description = "",
                    url = "https://cdn.example.com/mirror1.m3u8",
                    magnetUri = null,
                    infoHash = null,
                    fileIdx = null,
                    quality = "1080p",
                    fileSize = null,
                    isDirectPlayable = true,
                    isTorrent = false
                ),
                AddonStream(
                    id = "2",
                    addonName = "Kept",
                    addonBaseUrl = keptBase,
                    title = "Kept Mirror",
                    description = "",
                    url = "https://cdn.example.com/mirror2.m3u8",
                    magnetUri = null,
                    infoHash = null,
                    fileIdx = null,
                    quality = "720p",
                    fileSize = null,
                    isDirectPlayable = true,
                    isTorrent = false
                )
            )
        )

        PlaybackSessionCache.put(removedByAddon)
        PlaybackSessionCache.put(removedByChannel)
        PlaybackSessionCache.put(removedByUrlPrefix)
        PlaybackSessionCache.put(keptWithMixedFallbacks)

        PlaybackSessionCache.purgeAddon(
            addonKeys = setOf(removedBase),
            channelIds = setOf("ch_removed_1")
        )

        assertNull(PlaybackSessionCache.get(removedByAddon.streamUrl))
        assertNull(PlaybackSessionCache.get(removedByChannel.streamUrl))
        assertNull(PlaybackSessionCache.get(removedByUrlPrefix.streamUrl))

        val surviving = PlaybackSessionCache.get(keptWithMixedFallbacks.streamUrl)
        assertNotNull(surviving)
        assertEquals(1, surviving?.fallbackStreams?.size)
        assertEquals(keptBase, surviving?.fallbackStreams?.first()?.addonBaseUrl)

        // Cleanup test entry
        PlaybackSessionCache.purgeAddon(addonKeys = setOf(keptBase))
    }

    @Test
    fun `StreamsSessionCache purgeAddon removes matching launch payloads and keeps unrelated entries`() {
        val removedBase = "https://removed-addon.example.com"
        val keptBase = "https://kept-addon.example.com"

        val removedKey = StreamsSessionCache.put(
            StreamsLaunchPayload(
                itemId = "tt111",
                itemType = "movie",
                title = "Removed Movie",
                posterUrl = "",
                backdropUrl = "",
                addonBaseUrl = removedBase
            )
        )
        val removedChannelKey = StreamsSessionCache.put(
            StreamsLaunchPayload(
                itemId = "ch_99",
                itemType = "tv",
                title = "Removed Channel",
                posterUrl = "",
                backdropUrl = "",
                liveChannel = LiveChannel(
                    id = "ch_99",
                    name = "Sports HD",
                    logoUrl = "",
                    backdropUrl = "",
                    description = "",
                    addonName = "TV Addon",
                    addonBaseUrl = removedBase,
                    catalogId = "tv",
                    catalogName = "TV"
                )
            )
        )
        val keptKey = StreamsSessionCache.put(
            StreamsLaunchPayload(
                itemId = "tt222",
                itemType = "movie",
                title = "Kept Movie",
                posterUrl = "",
                backdropUrl = "",
                addonBaseUrl = keptBase
            )
        )

        StreamsSessionCache.purgeAddon(
            addonKeys = setOf(removedBase),
            channelIds = setOf("ch_99")
        )

        assertNull(StreamsSessionCache.get(removedKey))
        assertNull(StreamsSessionCache.get(removedChannelKey))
        assertNotNull(StreamsSessionCache.get(keptKey))

        // Cleanup test entry
        StreamsSessionCache.purgeAddon(addonKeys = setOf(keptBase))
    }
}
