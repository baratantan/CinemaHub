package com.cinemahub.app.ui.localization

import androidx.compose.ui.unit.LayoutDirection
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.presentation.screens.player.SubtitleBackgroundOption
import com.cinemahub.app.presentation.screens.player.SubtitleColorOption
import com.cinemahub.app.presentation.screens.player.SubtitleSizeOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppStringsTest {

    @Test
    fun `brand name remains CineStream across both languages`() {
        assertEquals("CineStream", ArabicStrings.appName)
        assertEquals("CineStream", EnglishStrings.appName)
        assertEquals("CineStream", ArabicStrings.cinemaHubTag)
        assertEquals("CineStream", EnglishStrings.cinemaHubTag)
        assertTrue(ArabicStrings.playerFallbackTitle.contains("CineStream"))
        assertTrue(EnglishStrings.playerFallbackTitle.contains("CineStream"))
    }

    @Test
    fun `layout direction matches active language`() {
        assertEquals(LayoutDirection.Rtl, AppLanguage.AR.layoutDirection)
        assertEquals(LayoutDirection.Ltr, AppLanguage.EN.layoutDirection)
        assertTrue(ArabicStrings.isRtl)
        assertFalse(EnglishStrings.isRtl)
    }

    @Test
    fun `language code resolution falls back safely to Arabic`() {
        assertEquals(AppLanguage.AR, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.AR, AppLanguage.fromCode(""))
        assertEquals(AppLanguage.AR, AppLanguage.fromCode("fr"))
        assertEquals(AppLanguage.AR, AppLanguage.fromCode(CinemaHubPreferences.LANG_AR))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode(CinemaHubPreferences.LANG_EN))
        assertEquals(AppLanguage.EN, AppLanguage.fromCode("EN"))

        assertEquals(ArabicStrings, AppStrings.forCode("ar"))
        assertEquals(ArabicStrings, AppStrings.forCode("unknown"))
        assertEquals(EnglishStrings, AppStrings.forCode("en"))
        assertEquals(EnglishStrings, AppStrings.forCode("EN"))
    }

    @Test
    fun `category and genre labels map bidirectionally and preserve unknown names`() {
        assertEquals("الرئيسية", ArabicStrings.navHome)
        assertEquals("Home", EnglishStrings.navHome)

        assertEquals("أفلام", ArabicStrings.categoryLabel("movies"))
        assertEquals("Movies", EnglishStrings.categoryLabel("movies"))
        assertEquals("أفلام", ArabicStrings.categoryLabel("أفلام"))
        assertEquals("Movies", EnglishStrings.categoryLabel("أفلام"))

        assertEquals("الأكثر رواجاً", ArabicStrings.categoryLabel("trending"))
        assertEquals("Trending", EnglishStrings.categoryLabel("trending"))
        assertEquals("أفلام أجنبية", ArabicStrings.categoryLabel("foreign_movies"))
        assertEquals("Foreign Movies", EnglishStrings.categoryLabel("foreign_movies"))
        assertEquals("أفلام عربية", ArabicStrings.categoryLabel("arabic_movies"))
        assertEquals("Arabic Movies", EnglishStrings.categoryLabel("arabic_movies"))
        assertEquals("مسلسلات أجنبية", ArabicStrings.categoryLabel("foreign_series"))
        assertEquals("Foreign Series", EnglishStrings.categoryLabel("foreign_series"))
        assertEquals("مسلسلات عربية", ArabicStrings.categoryLabel("arabic_series"))
        assertEquals("Arabic Series", EnglishStrings.categoryLabel("arabic_series"))
        assertEquals("أخرى", ArabicStrings.categoryLabel("other"))
        assertEquals("Other", EnglishStrings.categoryLabel("other"))
        assertEquals("شاهد المزيد", ArabicStrings.watchMore)
        assertEquals("See More", EnglishStrings.watchMore)

        assertEquals("خيال علمي", ArabicStrings.translateGenre("Science Fiction"))
        assertEquals("Sci-Fi", EnglishStrings.translateGenre("خيال علمي"))
        assertEquals("Indie", EnglishStrings.translateGenre("Indie"))
        assertEquals("Indie", ArabicStrings.translateGenre("Indie"))
    }

    @Test
    fun `subtitle option labels return localized strings for all enum values`() {
        SubtitleSizeOption.entries.forEach { size ->
            assertTrue(ArabicStrings.subtitleSizeLabel(size).isNotBlank())
            assertTrue(EnglishStrings.subtitleSizeLabel(size).isNotBlank())
        }
        SubtitleColorOption.entries.forEach { color ->
            assertTrue(ArabicStrings.subtitleColorLabel(color).isNotBlank())
            assertTrue(EnglishStrings.subtitleColorLabel(color).isNotBlank())
        }
        SubtitleBackgroundOption.entries.forEach { bg ->
            assertTrue(ArabicStrings.subtitleBackgroundLabel(bg).isNotBlank())
            assertTrue(EnglishStrings.subtitleBackgroundLabel(bg).isNotBlank())
        }

        assertEquals("صغير", ArabicStrings.subtitleSizeLabel(SubtitleSizeOption.SMALL))
        assertEquals("Small", EnglishStrings.subtitleSizeLabel(SubtitleSizeOption.SMALL))
        assertEquals("أصفر", ArabicStrings.subtitleColorLabel(SubtitleColorOption.YELLOW))
        assertEquals("Yellow", EnglishStrings.subtitleColorLabel(SubtitleColorOption.YELLOW))
        assertEquals("شفافة", ArabicStrings.subtitleBackgroundLabel(SubtitleBackgroundOption.TRANSLUCENT))
        assertEquals("Translucent", EnglishStrings.subtitleBackgroundLabel(SubtitleBackgroundOption.TRANSLUCENT))
    }

    @Test
    fun `double tap and episode strings format cleanly in both languages`() {
        assertEquals("+10 ث", ArabicStrings.formatDoubleTapFeedback(10))
        assertEquals("+10s", EnglishStrings.formatDoubleTapFeedback(10))
        assertEquals("-10 ث", ArabicStrings.formatDoubleTapFeedback(-10))
        assertEquals("-10s", EnglishStrings.formatDoubleTapFeedback(-10))
        assertEquals("الموسم 2 • الحلقة 5", ArabicStrings.formatEpisodeHeader(2, 5))
        assertEquals("Season 2 • Episode 5", EnglishStrings.formatEpisodeHeader(2, 5))
    }

    @Test
    fun `torrent streaming and wifi strings match expected Arabic and English copy`() {
        assertEquals("التحميل على الواي فاي فقط", ArabicStrings.settingsWifiOnlyTitle)
        assertEquals("Download on Wi-Fi only", EnglishStrings.settingsWifiOnlyTitle)
        assertEquals("جارٍ تجهيز البث", ArabicStrings.torrentPreparingNotificationText)
        assertEquals("Preparing stream", EnglishStrings.torrentPreparingNotificationText)
        assertEquals("تورنت", ArabicStrings.addonsTorrentSourceLabel)
        assertEquals("Torrent", EnglishStrings.addonsTorrentSourceLabel)
        assertFalse(ArabicStrings.formatAddonsSummary(2, 1).contains("Room"))
        assertFalse(EnglishStrings.formatAddonsSummary(2, 1).contains("Room"))
        assertEquals(CinemaHubPreferences.hashPin("2468"), CinemaHubPreferences.hashPin("2468"))
        assertTrue(CinemaHubPreferences.hashPin("2468") != CinemaHubPreferences.hashPin("1357"))
        val expectedTmdb = "This product uses the TMDB API but is not endorsed or certified by TMDB."
        assertEquals(expectedTmdb, ArabicStrings.tmdbAttributionDisclaimer)
        assertEquals(expectedTmdb, EnglishStrings.tmdbAttributionDisclaimer)
    }
}
