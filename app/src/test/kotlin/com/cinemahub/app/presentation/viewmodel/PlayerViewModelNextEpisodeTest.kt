package com.cinemahub.app.presentation.viewmodel

import com.cinemahub.app.data.network.stremio.EpisodeInfo
import com.cinemahub.app.ui.localization.ArabicStrings
import com.cinemahub.app.ui.localization.EnglishStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerViewModelNextEpisodeTest {

    @Test
    fun `findNextEpisodeInList returns next episode in same season or first of next season`() {
        val episodes = listOf(
            EpisodeInfo(seasonNumber = 2, episodeNumber = 1, title = "S2E1"),
            EpisodeInfo(seasonNumber = 1, episodeNumber = 1, title = "S1E1"),
            EpisodeInfo(seasonNumber = 1, episodeNumber = 3, title = "S1E3"),
            EpisodeInfo(seasonNumber = 1, episodeNumber = 2, title = "S1E2")
        )

        val afterS1E1 = PlayerViewModel.findNextEpisodeInList(episodes, currentSeason = 1, currentEpisode = 1)
        assertEquals(1, afterS1E1?.seasonNumber)
        assertEquals(2, afterS1E1?.episodeNumber)

        val afterS1E3 = PlayerViewModel.findNextEpisodeInList(episodes, currentSeason = 1, currentEpisode = 3)
        assertEquals(2, afterS1E3?.seasonNumber)
        assertEquals(1, afterS1E3?.episodeNumber)

        val afterS2E1 = PlayerViewModel.findNextEpisodeInList(episodes, currentSeason = 2, currentEpisode = 1)
        assertNull(afterS2E1)
    }

    @Test
    fun `player localization strings expose expected Arabic labels`() {
        assertEquals("تخطي المقدمة", ArabicStrings.playerSkipIntroButton)
        assertEquals("Skip Intro", EnglishStrings.playerSkipIntroButton)
        assertEquals("البدء من جديد", ArabicStrings.playerStartOverButton)
        assertEquals("الحلقة التالية خلال 5...", ArabicStrings.formatPlayerNextEpisodeCountdown(5))
        assertEquals("Next episode in 5...", EnglishStrings.formatPlayerNextEpisodeCountdown(5))
    }
}
