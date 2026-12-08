package com.cinemahub.app.data.preferences

import com.cinemahub.app.ui.localization.ArabicStrings
import com.cinemahub.app.ui.localization.EnglishStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackPositionStoreTest {

    @Test
    fun `buildKey isolates movies and individual episodes`() {
        val movieKey = PlaybackPositionStore.buildKey(
            itemId = "550",
            itemType = "movie",
            title = "Fight Club"
        )
        val ep1Key = PlaybackPositionStore.buildKey(
            itemId = "1399",
            itemType = "series",
            seasonNumber = 1,
            episodeNumber = 1,
            episodeLabel = "S1 E1"
        )
        val ep2Key = PlaybackPositionStore.buildKey(
            itemId = "1399",
            itemType = "series",
            seasonNumber = 1,
            episodeNumber = 2,
            episodeLabel = "S1 E2"
        )
        val parsedFromLabelKey = PlaybackPositionStore.buildKey(
            itemId = "1399",
            itemType = "series",
            episodeLabel = "S1 E2"
        )

        assertEquals("movie:550", movieKey)
        assertEquals("series:1399:s1e1", ep1Key)
        assertEquals("series:1399:s1e2", ep2Key)
        assertEquals(ep2Key, parsedFromLabelKey)
        assertNotEquals(ep1Key, ep2Key)
    }

    @Test
    fun `buildKey returns null for live streams`() {
        assertNull(
            PlaybackPositionStore.buildKey(
                itemId = "ch_1",
                itemType = "tv",
                isLiveStream = true
            )
        )
        assertNull(
            PlaybackPositionStore.buildKey(
                itemId = "ch_2",
                itemType = "movie",
                isLiveStream = true
            )
        )
    }

    @Test
    fun `formatTimestamp formats minutes and hours cleanly`() {
        val twentyThreeTenMs = (23 * 60 + 10) * 1_000L
        val oneHourFiveMinNineSecMs = (1 * 3600 + 5 * 60 + 9) * 1_000L

        assertEquals("23:10", PlaybackPositionStore.formatTimestamp(twentyThreeTenMs))
        assertEquals("1:05:09", PlaybackPositionStore.formatTimestamp(oneHourFiveMinNineSecMs))
        assertEquals("متابعة من \u206623:10\u2069؟", ArabicStrings.formatPlayerResumeQuestion("23:10"))
        assertEquals("Resume from 23:10?", EnglishStrings.formatPlayerResumeQuestion("23:10"))
    }

    @Test
    fun `normalizePositionToStore clears positions under 5s or near video end`() {
        val twoHoursMs = 7_200_000L

        assertEquals(0L, PlaybackPositionStore.normalizePositionToStore(4_999L, twoHoursMs))
        assertEquals(1_390_000L, PlaybackPositionStore.normalizePositionToStore(1_390_000L, twoHoursMs))
        assertEquals(0L, PlaybackPositionStore.normalizePositionToStore(twoHoursMs - 5_000L, twoHoursMs))
        assertEquals(0L, PlaybackPositionStore.normalizePositionToStore(twoHoursMs * 96 / 100, twoHoursMs))
    }
}
