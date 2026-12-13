package com.cinemahub.app.ui.localization

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.presentation.components.MovieSortOrder
import com.cinemahub.app.presentation.screens.player.SubtitleBackgroundOption
import com.cinemahub.app.presentation.screens.player.SubtitleColorOption
import com.cinemahub.app.presentation.screens.player.SubtitleSizeOption
import com.cinemahub.app.presentation.viewmodel.HomeSortOption
import com.cinemahub.app.presentation.viewmodel.HomeTypeFilter

enum class AppLanguage(val code: String, val nativeLabel: String) {
    AR(CinemaHubPreferences.LANG_AR, "العربية"),
    EN(CinemaHubPreferences.LANG_EN, "English");

    val layoutDirection: LayoutDirection
        get() = if (this == AR) LayoutDirection.Rtl else LayoutDirection.Ltr

    companion object {
        fun fromCode(code: String?): AppLanguage =
            if (code.equals(EN.code, ignoreCase = true)) EN else AR
    }
}

@Immutable
sealed class AppStrings {
    abstract val language: AppLanguage

    // Brand (always CineStream in English)
    open val appName: String = "CineStream"
    abstract val splashLogoDescription: String
    abstract val splashTagline: String

    // Navigation
    abstract val navHome: String
    abstract val navSearch: String
    abstract val navAddons: String
    abstract val navLibrary: String

    // Common Actions / Labels
    abstract val back: String
    abstract val retry: String
    abstract val cancel: String
    abstract val confirm: String
    abstract val save: String
    abstract val close: String
    abstract val reset: String
    abstract val apply: String
    abstract val viewAll: String
    abstract val watchMore: String
    abstract val all: String
    abstract val favorites: String
    abstract val loading: String
    abstract val noResults: String
    abstract val addToFavorites: String
    abstract val removeFromFavorites: String
    abstract val inFavorites: String
    abstract val share: String
    abstract val watchNow: String
    abstract val resume: String
    abstract val playEpisode: String
    abstract val watchSeries: String
    abstract val watchFilm: String
    abstract val cinemaHubTag: String
    abstract val movieTypeLabel: String
    abstract val seriesTypeLabel: String
    abstract val animeTypeLabel: String
    abstract val liveChannelTypeLabel: String

    // Home Screen
    abstract val homeLoadErrorTitle: String
    abstract val homeEmptyTitle: String
    abstract val homeEmptySubtitle: String
    abstract val openAddonsManager: String
    abstract val continueWatching: String
    abstract val liveTvBannerTitle: String
    abstract val liveTvBannerSubtitle: String
    abstract val liveNowBadge: String
    abstract val filterButtonLabel: String
    abstract val filterSheetTitle: String
    abstract val filterContentTypeTitle: String
    abstract val filterSortByTitle: String
    abstract val applyFilterButton: String
    abstract val resetFilterButton: String
    abstract val sectionTrendingMovies: String
    abstract val sectionPopularMovies: String
    abstract val sectionForeignMovies: String
    abstract val sectionArabicMovies: String
    abstract val sectionLatestSeries: String
    abstract val sectionPopularSeries: String
    abstract val sectionForeignSeries: String
    abstract val sectionArabicSeries: String
    abstract val sectionTopRated: String
    abstract val sectionAnime: String

    // Explore / Grid / Category Screens
    abstract val trendingScreenTitle: String
    abstract val trendingSubtitle: String
    abstract val moviesScreenTitle: String
    abstract val moviesSubtitle: String
    abstract val foreignMoviesScreenTitle: String
    abstract val foreignMoviesSubtitle: String
    abstract val arabicMoviesScreenTitle: String
    abstract val arabicMoviesSubtitle: String
    abstract val seriesScreenTitle: String
    abstract val seriesSubtitle: String
    abstract val foreignSeriesScreenTitle: String
    abstract val foreignSeriesSubtitle: String
    abstract val arabicSeriesScreenTitle: String
    abstract val arabicSeriesSubtitle: String
    abstract val animeScreenTitle: String
    abstract val animeSubtitle: String
    abstract val otherCategoriesSheetTitle: String
    abstract val otherCategoriesBrowseAll: String
    abstract val categorySubtitle: String
    abstract val sortMostPopular: String
    abstract val sortTopRated: String
    abstract val sortNewest: String
    abstract val typeFilterAll: String
    abstract val typeFilterMovies: String
    abstract val typeFilterSeries: String
    abstract val gridEmptyDefault: String
    abstract val gridLoadFailed: String

    // MovieFilterPanel
    abstract val filterAndSort: String
    abstract val genreLabel: String
    abstract val sortLabel: String
    abstract val productionYear: String
    abstract val productionYearPlaceholder: String
    abstract val clearFilters: String
    abstract val sortTitleLabel: String

    // Search Screen
    abstract val searchTitle: String
    abstract val searchSubtitle: String
    abstract val searchPlaceholder: String
    abstract val searchAction: String
    abstract val searchEmptyPromptTitle: String
    abstract val searchEmptyPromptSubtitle: String
    abstract val searchNoResultsSubtitle: String
    abstract val searchDefaultError: String
    abstract val clearSearch: String

    // Library, Favorites & Watch History
    abstract val libraryTitle: String
    abstract val librarySubtitle: String
    abstract val libraryFavoritesTitle: String
    abstract val libraryFavoritesSubtitle: String
    abstract val libraryHistoryTitle: String
    abstract val libraryHistorySubtitle: String
    abstract val librarySettingsTitle: String
    abstract val librarySettingsSubtitle: String
    abstract val favoritesEmptyTitle: String
    abstract val favoritesEmptySubtitle: String
    abstract val watchHistoryTitle: String
    abstract val historyEmptyTitle: String
    abstract val historyEmptySubtitle: String
    abstract val completedLabel: String

    // Settings Screen
    abstract val settingsTitle: String
    abstract val settingsSubtitle: String
    abstract val settingsLanguageSection: String
    abstract val settingsLanguageTitle: String
    abstract val settingsLanguageDescription: String
    abstract val settingsAddonsSection: String
    abstract val settingsAddonsManagerTitle: String
    abstract val settingsAddonsManagerDescOpen: String
    abstract val settingsStreamingServerSection: String
    abstract val settingsStreamingServerTitle: String
    abstract val settingsStreamingServerDesc: String
    abstract val settingsStreamingServerSaved: String
    abstract val settingsAppearanceSection: String
    abstract val settingsDarkThemeTitle: String
    abstract val settingsDarkThemeDesc: String
    abstract val settingsPreferencesSection: String
    abstract val settingsNotificationsTitle: String
    abstract val settingsNotificationsDesc: String
    abstract val settingsWifiOnlyTitle: String
    abstract val settingsWifiOnlyDesc: String

    // Addons Manager Screen
    abstract val addonsTitle: String
    abstract val addonsSubtitle: String
    abstract val addonsInstallCardTitle: String
    abstract val addonsInstallHint: String
    abstract val addonsInstallExample: String
    abstract val addonsInstallButton: String
    abstract val addonsQuickSuggestions: String
    abstract val addonsInstalledTitle: String
    abstract val addonsEmpty: String
    abstract val addonsEnableSwitchDesc: String
    abstract val addonsRefreshDesc: String
    abstract val addonsDeleteDesc: String
    abstract val addonsNoDescription: String
    abstract val addonsUrlRequiredError: String
    abstract val addonsManifestError: String
    abstract val addonsRemovedStatus: String
    abstract val addonsRefreshFailedError: String

    // Live TV Screen & Carousel Section
    abstract val liveTvTitle: String
    abstract val liveTvSearchPlaceholder: String
    abstract val liveTvNoAddonsTitle: String
    abstract val liveTvNoAddonsSubtitle: String
    abstract val liveTvNoChannelsTitle: String
    abstract val liveTvNoChannelsSubtitle: String
    abstract val liveTvErrorTitle: String
    abstract val liveTvLoadingStreams: String
    abstract val liveTvDefaultError: String
    abstract val liveSectionEmptyNoAddons: String
    abstract val liveSectionEmptyFiltered: String
    abstract val liveSectionAllChannelsChip: String

    // Detail Screen & Detail Components
    abstract val detailsLoadError: String
    abstract val detailsNoImdbId: String
    abstract val detailsDefaultError: String
    abstract val storyOverviewTitle: String
    abstract val workDetailsTitle: String
    abstract val infoReleaseYear: String
    abstract val infoStatus: String
    abstract val infoOriginalLanguage: String
    abstract val infoSeasonsCount: String
    abstract val infoEpisodesCount: String
    abstract val infoRuntime: String
    abstract val castTitle: String
    abstract val trailersTitle: String
    abstract val recommendationsTitle: String
    abstract val seasonsTitle: String
    abstract val episodesTitle: String
    abstract val streamsAvailableTitle: String
    abstract val streamsLoadingText: String
    abstract val streamsEmptyNoAddonsTitle: String
    abstract val streamsEmptyDefaultTitle: String
    abstract val streamsEmptySubtitle: String
    abstract val streamsOtherQuality: String
    abstract val streamsQualityLabel: String
    abstract val streamsAddonLabel: String
    abstract val streamsNoResultsAfterFilter: String
    abstract val streamsPlayInPlayer: String
    abstract val streamsOpenExternal: String
    abstract val streamsOpenInExternalApp: String
    abstract val streamsNoExternalApp: String
    abstract val trailerLabel: String
    abstract val teaserLabel: String
    abstract val clipLabel: String
    abstract val featuretteLabel: String

    // Streams Screen & Picker Sheet
    abstract val streamsScreenTitle: String
    abstract val streamsReloadDesc: String
    abstract val streamsFetchingSubtitle: String
    abstract val streamsErrorTitle: String
    abstract val streamsEmptyStateTitle: String
    abstract val streamsEmptyStateSubtitle: String
    abstract val streamsDirectChip: String
    abstract val streamsTorrentChip: String
    abstract val streamsSheetTitle: String
    abstract val streamsSheetSubtitle: String
    abstract val streamsSheetCancel: String

    // Video Player, Overlays, Gestures & Subtitle Settings
    abstract val playerFallbackTitle: String
    abstract val playerDirectLiveBadge: String
    abstract val playerLockedBadge: String
    abstract val playerUnlockLabel: String
    abstract val playerUnlockDesc: String
    abstract val playerLockDesc: String
    abstract val playerRewindDesc: String
    abstract val playerForwardDesc: String
    abstract val playerPlayDesc: String
    abstract val playerPauseDesc: String
    abstract val playerSpeedLabel: String
    abstract val playerAudioLabel: String
    abstract val playerSubtitlesLabel: String
    abstract val playerSubtitleSettingsLabel: String
    abstract val playerQualityLabel: String
    abstract val playerPipLabel: String
    abstract val playerEpisodesButton: String
    abstract val playerChannelsButton: String
    abstract val playerAudioSheetTitle: String
    abstract val playerSubtitlesSheetTitle: String
    abstract val playerDisableSubtitles: String
    abstract val playerLocalFileLabel: String
    abstract val playerOpenSubtitleFile: String
    abstract val playerQualitySheetTitle: String
    abstract val playerQualityAutoOption: String
    abstract val playerSwitchFallbackNote: String
    abstract val playerAspectSheetTitle: String
    abstract val playerAspectFit: String
    abstract val playerAspectFill: String
    abstract val playerAspectZoom: String
    abstract val playerErrorTitle: String
    abstract val playerTryBackupLink: String
    abstract val playerSwitchChannelError: String
    abstract val playerNoEpisodeImdbError: String
    abstract val playerNoEpisodeStreamError: String
    abstract val playerNoChannelStreamError: String
    abstract val playerEpisodeFetchError: String

    // Player Drawers (Episodes & Live Channels)
    abstract val drawerSeasonsAndEpisodes: String
    abstract val drawerAllSeasons: String
    abstract val drawerLoadingEpisodes: String
    abstract val drawerNoEpisodesInSeason: String
    abstract val drawerLiveChannelsTitle: String
    abstract val drawerChannelsSearchHint: String
    abstract val drawerLoadingChannels: String
    abstract val drawerNoChannels: String
    abstract val drawerLiveBadge: String

    // Player Gestures
    abstract val gestureBrightness: String
    abstract val gestureVolume: String
    abstract val gestureMuted: String

    // Subtitle Settings Modal
    abstract val subtitleSettingsTitle: String
    abstract val subtitlePreviewText: String
    abstract val subtitleFontSizeTitle: String
    abstract val subtitleColorTitle: String
    abstract val subtitleBgTitle: String
    abstract val subtitleSizeSmall: String
    abstract val subtitleSizeMedium: String
    abstract val subtitleSizeLarge: String
    abstract val subtitleColorWhite: String
    abstract val subtitleColorYellow: String
    abstract val subtitleBgNone: String
    abstract val subtitleBgTranslucent: String
    abstract val subtitleBgBlack: String
    abstract val subtitlePreviewTag: String

    val isRtl: Boolean get() = language == AppLanguage.AR

    fun mediaTypeLabel(type: String): String = when (type.lowercase()) {
        "series" -> seriesTypeLabel
        "anime" -> animeTypeLabel
        "tv", "channel" -> liveChannelTypeLabel
        else -> movieTypeLabel
    }

    fun sortOptionLabel(option: HomeSortOption): String = when (option) {
        HomeSortOption.MOST_POPULAR -> sortMostPopular
        HomeSortOption.TOP_RATED -> sortTopRated
        HomeSortOption.NEWEST -> sortNewest
    }

    fun typeFilterLabel(filter: HomeTypeFilter): String = when (filter) {
        HomeTypeFilter.ALL -> typeFilterAll
        HomeTypeFilter.MOVIES -> typeFilterMovies
        HomeTypeFilter.SERIES -> typeFilterSeries
    }

    fun movieSortOrderLabel(order: MovieSortOrder): String = when (order) {
        MovieSortOrder.NEWEST -> sortNewest
        MovieSortOrder.TOP_RATED -> sortTopRated
        MovieSortOrder.TITLE -> sortTitleLabel
    }

    fun categoryLabel(key: String): String = when (key.trim().lowercase()) {
        "all", "الكل" -> all
        "channels", "live", "قنوات" -> if (isRtl) "قنوات" else "Channels"
        "trending", "الأكثر رواجاً", "الاكثر رواجا", "الاكتر رواجا", "رواجاً", "رواجا" -> if (isRtl) "الأكثر رواجاً" else "Trending"
        "movies", "أفلام" -> if (isRtl) "أفلام" else "Movies"
        "foreign_movies", "أفلام أجنبية", "افلام اجنبية" -> if (isRtl) "أفلام أجنبية" else "Foreign Movies"
        "arabic_movies", "أفلام عربية", "افلام عربية" -> if (isRtl) "أفلام عربية" else "Arabic Movies"
        "series", "مسلسلات" -> if (isRtl) "مسلسلات" else "Series"
        "foreign_series", "مسلسلات أجنبية", "مسلسلات اجنبية" -> if (isRtl) "مسلسلات أجنبية" else "Foreign Series"
        "arabic_series", "مسلسلات عربية" -> if (isRtl) "مسلسلات عربية" else "Arabic Series"
        "anime", "أنمي", "انيمي" -> if (isRtl) "أنمي" else "Anime"
        "other", "أخرى", "اخرى" -> if (isRtl) "أخرى" else "Other"
        "action", "أكشن" -> if (isRtl) "أكشن" else "Action"
        "drama", "دراما" -> if (isRtl) "دراما" else "Drama"
        "comedy", "كوميديا" -> if (isRtl) "كوميديا" else "Comedy"
        "thriller", "إثارة" -> if (isRtl) "إثارة" else "Thriller"
        "horror", "رعب" -> if (isRtl) "رعب" else "Horror"
        "scifi", "sci-fi", "science fiction", "خيال علمي" -> if (isRtl) "خيال علمي" else "Sci-Fi"
        "adventure", "مغامرة" -> if (isRtl) "مغامرة" else "Adventure"
        "crime", "جريمة" -> if (isRtl) "جريمة" else "Crime"
        "romance", "رومانسية" -> if (isRtl) "رومانسية" else "Romance"
        "documentary", "وثائقي" -> if (isRtl) "وثائقي" else "Documentary"
        "family", "عائلي" -> if (isRtl) "عائلي" else "Family"
        else -> translateGenre(key)
    }

    fun translateGenre(raw: String): String {
        val trimmed = raw.trim()
        val key = trimmed.lowercase()
        return if (isRtl) {
            when (key) {
                "action" -> "أكشن"
                "adventure" -> "مغامرة"
                "animation", "anime" -> "أنمي"
                "comedy" -> "كوميديا"
                "crime" -> "جريمة"
                "documentary" -> "وثائقي"
                "drama" -> "دراما"
                "family" -> "عائلي"
                "fantasy" -> "فانتازيا"
                "history" -> "تاريخ"
                "horror" -> "رعب"
                "music" -> "موسيقى"
                "mystery" -> "غموض"
                "romance" -> "رومانسية"
                "science fiction", "sci-fi", "scifi" -> "خيال علمي"
                "thriller" -> "إثارة"
                "war" -> "حرب"
                "western" -> "ويسترن"
                "action & adventure" -> "أكشن ومغامرة"
                "sci-fi & fantasy" -> "خيال علمي وفانتازيا"
                "war & politics" -> "حرب وسياسة"
                "kids" -> "أطفال"
                "news" -> "أخبار"
                "reality" -> "واقعي"
                "soap" -> "مسلسلات طويلة"
                "talk" -> "حواري"
                "tv movie" -> "تلفزيوني"
                "all" -> "الكل"
                else -> trimmed
            }
        } else {
            when (key) {
                "أكشن" -> "Action"
                "مغامرة" -> "Adventure"
                "أنمي" -> "Anime"
                "كوميديا" -> "Comedy"
                "جريمة" -> "Crime"
                "وثائقي" -> "Documentary"
                "دراما" -> "Drama"
                "عائلي" -> "Family"
                "فانتازيا" -> "Fantasy"
                "تاريخ" -> "History"
                "رعب" -> "Horror"
                "موسيقى" -> "Music"
                "غموض" -> "Mystery"
                "رومانسية" -> "Romance"
                "خيال علمي" -> "Sci-Fi"
                "إثارة" -> "Thriller"
                "حرب" -> "War"
                "ويسترن" -> "Western"
                "أكشن ومغامرة" -> "Action & Adventure"
                "خيال علمي وفانتازيا" -> "Sci-Fi & Fantasy"
                "حرب وسياسة" -> "War & Politics"
                "أطفال" -> "Kids"
                "أخبار" -> "News"
                "واقعي" -> "Reality"
                "مسلسلات طويلة" -> "Soap"
                "حواري" -> "Talk"
                "تلفزيوني" -> "TV Movie"
                "الكل" -> "All"
                else -> trimmed
            }
        }
    }

    fun formatDurationMinutes(minutes: Int): String =
        if (isRtl) "$minutes دقيقة" else "${minutes}m"

    fun formatRuntimeDetails(minutes: Int): String =
        if (isRtl) "$minutes دقيقة" else "$minutes min"

    fun formatContinueRemaining(progressSeconds: Int, durationSeconds: Int): String {
        if (durationSeconds > 0) {
            val remaining = (durationSeconds - progressSeconds).coerceAtLeast(0)
            val hours = remaining / 3600
            val minutes = (remaining % 3600) / 60
            return if (isRtl) {
                when {
                    hours > 0 && minutes > 0 -> "متبقي $hours س $minutes د"
                    hours > 0 -> "متبقي $hours س"
                    minutes > 0 -> "متبقي $minutes د"
                    else -> "أوشك على الانتهاء"
                }
            } else {
                when {
                    hours > 0 && minutes > 0 -> "${hours}h ${minutes}m left"
                    hours > 0 -> "${hours}h left"
                    minutes > 0 -> "${minutes}m left"
                    else -> "Almost done"
                }
            }
        }
        val watchedMinutes = maxOf(1, progressSeconds / 60)
        return if (isRtl) "تمت مشاهدة $watchedMinutes د" else "${watchedMinutes}m watched"
    }

    fun formatViewAllWithCount(count: Int): String =
        if (isRtl) "عرض الكل ($count)" else "View All ($count)"

    fun formatLiveChannelsHeaderCount(count: Int): String =
        if (isRtl) "قنوات مباشرة ($count)" else "Live Channels ($count)"

    fun formatLoadingTitle(title: String): String =
        if (isRtl) "جار تحميل $title..." else "Loading $title..."

    fun formatGridSubtitleCount(subtitle: String, count: Int): String =
        if (isRtl) "$subtitle • $count عمل" else "$subtitle • $count titles"

    fun formatSeasonsEpisodesSummary(seasonsCount: Int, episodesCount: Int): String =
        if (isRtl) {
            val epPart = if (episodesCount > 0) " • $episodesCount حلقة" else ""
            "$seasonsCount مواسم$epPart"
        } else {
            val seasonWord = if (seasonsCount == 1) "season" else "seasons"
            val epPart = if (episodesCount > 0) " • $episodesCount episodes" else ""
            "$seasonsCount $seasonWord$epPart"
        }

    fun formatExternalSubtitlesCount(count: Int): String =
        if (isRtl) "تم جلب $count ملف ترجمة خارجي" else "Loaded $count external subtitle(s)"

    fun formatMinRating(rating: Float): String =
        if (isRtl) {
            "الحد الأدنى للتقييم: ${String.format("%.1f", rating)} / 10"
        } else {
            "Minimum rating: ${String.format("%.1f", rating)} / 10"
        }

    fun formatAddonsSummary(enabledCount: Int, streamCount: Int): String =
        if (isRtl) {
            "$enabledCount إضافات مفعّلة ($streamCount للبث) • محفوظة محلياً"
        } else {
            "$enabledCount enabled add-ons ($streamCount for streaming) • Saved locally"
        }

    fun formatAddonsHeaderSummary(totalCount: Int, enabledCount: Int): String =
        if (isRtl) {
            "$totalCount إضافة مثبتة ($enabledCount مفعّلة)"
        } else {
            "$totalCount installed ($enabledCount enabled)"
        }

    fun formatAddonVersionAndResources(version: String, resources: List<String>): String =
        if (isRtl) {
            "v$version • الموارد: ${resources.joinToString(", ")}"
        } else {
            "v$version • Resources: ${resources.joinToString(", ")}"
        }

    fun formatLiveChannelsSummary(shown: Int, addonCount: Int): String =
        if (isRtl) {
            "$shown قناة مباشرة من $addonCount إضافات"
        } else {
            "$shown live channels from $addonCount add-ons"
        }

    fun formatLiveChannelsBadgeCount(count: Int): String =
        if (isRtl) "$count قناة" else "$count ch"

    fun formatRemainingTime(remainingSeconds: Int): String {
        val mins = (remainingSeconds / 60).coerceAtLeast(1)
        return if (isRtl) "متبقي $mins د" else "${mins}m left"
    }

    fun formatHistoryProgress(progressMins: Int, totalMins: Int): String =
        if (isRtl) "التقدم: $progressMins / $totalMins د" else "Progress: $progressMins / $totalMins min"

    fun formatStreamsFoundCount(filtered: Int, total: Int): String =
        if (isRtl) "$filtered رابط" else "$filtered links"

    fun formatStreamsCountLine(filtered: Int, total: Int): String =
        if (isRtl) "$filtered من $total رابط متاح" else "$filtered of $total streams available"

    fun formatStreamsHeaderSubtitle(episodeLabel: String?, count: Int): String = when {
        !episodeLabel.isNullOrBlank() && count > 0 ->
            if (isRtl) "$episodeLabel • $count رابط" else "$episodeLabel • $count streams"
        !episodeLabel.isNullOrBlank() -> episodeLabel
        else -> if (isRtl) "$count رابط متاح" else "$count streams available"
    }

    fun formatSearchResultCount(count: Int): String =
        if (isRtl) "$count نتيجة" else "$count results"

    fun formatEpisodeHeader(seasonNumber: Int, episodeNumber: Int): String =
        if (isRtl) "الموسم $seasonNumber • الحلقة $episodeNumber" else "Season $seasonNumber • Episode $episodeNumber"

    fun formatSeasonNumberLabel(seasonNumber: Int, explicitName: String = ""): String {
        val trimmed = explicitName.trim()
        val isGeneric = trimmed.isBlank() ||
            trimmed.equals("Season $seasonNumber", ignoreCase = true) ||
            trimmed.equals("الموسم $seasonNumber", ignoreCase = true)
        return if (!isGeneric) {
            trimmed
        } else if (isRtl) {
            "الموسم $seasonNumber"
        } else {
            "Season $seasonNumber"
        }
    }

    fun formatEpisodeBadge(episodeNumber: Int): String =
        if (isRtl) "الحلقة $episodeNumber" else "Episode $episodeNumber"

    fun formatEpisodeSheetTitle(seasonNumber: Int, episodeNumber: Int, title: String): String =
        if (isRtl) {
            "الحلقة $seasonNumber×$episodeNumber: $title"
        } else {
            "S${seasonNumber}E$episodeNumber: $title"
        }

    fun formatSubtitleTrackLabel(index: Int, lang: String?): String {
        val suffix = lang?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
        return if (isRtl) "ترجمة ${index + 1}$suffix" else "Subtitle ${index + 1}$suffix"
    }

    fun formatAudioTrackLabel(index: Int, lang: String?): String {
        val suffix = lang?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
        return if (isRtl) "مسار صوتي ${index + 1}$suffix" else "Audio Track ${index + 1}$suffix"
    }

    fun formatLiveSwitchMessage(channelName: String): String =
        if (isRtl) "تم التبديل إلى $channelName" else "Switched to $channelName"

    fun formatAspectSwitchMessage(aspectLabel: String): String =
        if (isRtl) "نمط العرض: $aspectLabel" else "Aspect ratio: $aspectLabel"

    fun formatDoubleTapFeedback(deltaSeconds: Int): String =
        if (isRtl) {
            if (deltaSeconds > 0) "+$deltaSeconds ث" else "$deltaSeconds ث"
        } else {
            if (deltaSeconds > 0) "+${deltaSeconds}s" else "${deltaSeconds}s"
        }

    fun formatSeekGestureTarget(isForward: Boolean, deltaSeconds: Int): String =
        if (isRtl) {
            "${if (isForward) "+" else "-"}${deltaSeconds} ث"
        } else {
            "${if (isForward) "+" else "-"}${deltaSeconds}s"
        }

    fun translateTrailerType(type: String): String = when (type.trim().lowercase()) {
        "trailer" -> trailerLabel
        "teaser" -> teaserLabel
        "clip" -> clipLabel
        "featurette" -> featuretteLabel
        else -> type
    }

    fun subtitleSizeLabel(option: SubtitleSizeOption): String = when (option) {
        SubtitleSizeOption.SMALL -> subtitleSizeSmall
        SubtitleSizeOption.MEDIUM -> subtitleSizeMedium
        SubtitleSizeOption.LARGE -> subtitleSizeLarge
    }

    fun subtitleColorLabel(option: SubtitleColorOption): String = when (option) {
        SubtitleColorOption.WHITE -> subtitleColorWhite
        SubtitleColorOption.YELLOW -> subtitleColorYellow
    }

    fun subtitleBackgroundLabel(option: SubtitleBackgroundOption): String = when (option) {
        SubtitleBackgroundOption.NONE -> subtitleBgNone
        SubtitleBackgroundOption.TRANSLUCENT -> subtitleBgTranslucent
        SubtitleBackgroundOption.BLACK -> subtitleBgBlack
    }

    val loadingMoreText: String
        get() = if (isRtl) "جار تحميل المزيد..." else "Loading more..."

    val gridLoadErrorHeading: String
        get() = if (isRtl) "تعذر تحميل الأعمال" else "Unable to load titles"

    val liveChannelsSectionTitle: String
        get() = if (isRtl) "قنوات مباشرة" else "Live Channels"

    val refreshChannelsDesc: String
        get() = if (isRtl) "تحديث القنوات" else "Refresh channels"

    val manageAddonsLabel: String
        get() = if (isRtl) "إدارة الإضافات" else "Manage Add-ons"

    val savedToListDesc: String
        get() = if (isRtl) "تم الحفظ في قائمتي" else "Saved to my list"

    val addToListDesc: String
        get() = if (isRtl) "إضافة للمكتبة" else "Add to list"

    val allAddonsChipLabel: String
        get() = if (isRtl) "كل الإضافات" else "All Add-ons"

    val liveAllCategoriesLabel: String
        get() = if (isRtl) "كل الباقات" else "All Categories"

    val liveQuickPlayLabel: String
        get() = if (isRtl) "تشغيل مباشر" else "Quick Play"

    val liveNoFavoritesTitle: String
        get() = if (isRtl) "لا توجد قنوات مفضلة محفوظة" else "No favorite channels saved"

    val liveNoFavoritesSubtitle: String
        get() = if (isRtl) {
            "اضغط على أيقونة القلب في بطاقة أي قناة لإضافتها إلى المفضلة للوصول السريع."
        } else {
            "Tap the heart icon on any channel card to save it to favorites for quick access."
        }

    fun formatLiveFilteredCount(shown: Int, total: Int): String =
        if (isRtl) "عرض $shown من $total قناة" else "Showing $shown of $total channels"

    fun formatFavoritesCountLabel(count: Int): String =
        if (count > 0) "${favorites} ($count)" else favorites

    val copyMagnetLabel: String
        get() = if (isRtl) "نسخ Magnet" else "Copy Magnet"

    val openExternallyLabel: String
        get() = if (isRtl) "فتح خارجياً" else "Open Externally"

    val magnetCopiedToast: String
        get() = if (isRtl) "تم نسخ رابط Magnet" else "Magnet link copied"

    val torrentAppMissingToast: String
        get() = if (isRtl) {
            "لا يوجد تطبيق تورنت مثبت لفتح رابط Magnet، يمكنك إعداد خادم بث محلي في الإعدادات."
        } else {
            "No torrent app installed for Magnet links. You can configure a local streaming server in Settings."
        }

    val categoriesHeader: String
        get() = if (isRtl) "التصنيفات" else "Categories"

    val infoTypeTitle: String
        get() = if (isRtl) "النوع" else "Type"

    val infoAvgEpisodeRuntime: String
        get() = if (isRtl) "متوسط مدة الحلقة" else "Episode Runtime"

    val infoGenresTitle: String
        get() = if (isRtl) "التصنيفات" else "Genres"

    val infoImdbIdTitle: String
        get() = if (isRtl) "معرّف IMDb" else "IMDb ID"

    val detailsTableHeader: String
        get() = if (isRtl) "عرض التفاصيل" else "Details"

    val streamsSourcesTitle: String
        get() = if (isRtl) "مصادر البث (Stremio)" else "Stream Sources (Stremio)"

    val streamsFetchingShort: String
        get() = if (isRtl) "جاري البحث عن الروابط في إضافات Stremio..." else "Searching Stremio add-ons for streams..."

    val streamsMissingAddonsBody: String
        get() = if (isRtl) {
            "أضف إضافة Stremio تدعم مورد stream من مدير الإضافات لجلب السيرفرات والجودات تلقائياً."
        } else {
            "Add a Stremio add-on supporting the stream resource in the Add-ons Manager to fetch servers and qualities automatically."
        }

    val torrentNotificationChannelName: String
        get() = if (isRtl) "بث التورنت" else "Torrent Streaming"

    val torrentPreparingNotificationText: String
        get() = if (isRtl) "جارٍ تجهيز البث" else "Preparing stream"

    val torrentPreparingTitle: String
        get() = if (isRtl) "جارٍ تجهيز بث التورنت..." else "Preparing torrent stream..."

    val torrentFetchingMetadataStep: String
        get() = if (isRtl) "جاري جلب بيانات الملف وتجهيز القطع المتسلسلة..." else "Fetching magnet metadata and buffering sequential pieces..."

    val torrentWifiOnlyBlockedError: String
        get() = if (isRtl) {
            "تم حظر بث التورنت لأن خيار \"التحميل على الواي فاي فقط\" مفعّل وأنت تستخدم بيانات الهاتف. اتصل بشبكة Wi-Fi أو عطّل الخيار من الإعدادات."
        } else {
            "Torrent streaming is blocked because \"Download on Wi-Fi only\" is enabled while on mobile data. Connect to Wi-Fi or disable this setting."
        }

    val torrentMetadataFailedError: String
        get() = if (isRtl) {
            "تعذر جلب بيانات التورنت من الشبكة. تأكد من صحة رابط Magnet أو توفر مصادر (Seeds)."
        } else {
            "Failed to fetch torrent metadata. Verify the magnet link or peer availability."
        }

    val torrentTimeoutError: String
        get() = if (isRtl) {
            "انتهت مهلة تجهيز بث التورنت دون استجابة كافية من المصادر (Peers)."
        } else {
            "Timed out preparing torrent stream due to insufficient peers."
        }

    val addonsSourceTypeLabel: String
        get() = if (isRtl) "نوع المصدر" else "Source Type"

    val addonsStandardSourceLabel: String
        get() = if (isRtl) "قياسي (Stremio)" else "Standard (Stremio)"

    val addonsTorrentSourceLabel: String
        get() = if (isRtl) "تورنت" else "Torrent"

    val addonsTorrentSourceHint: String
        get() = if (isRtl) {
            "أدخل رابط إضافة تورنت (manifest.json / stremio://) لتصنيفها كمصدر تورنت، أو الصق رابط magnet:? لتشغيله مباشرة داخل التطبيق."
        } else {
            "Enter a torrent add-on manifest URL to tag it as Torrent, or paste a direct magnet:? link to stream in-app."
        }

    val addonsMagnetDirectHint: String
        get() = "https://...manifest.json or magnet:?xt=urn:btih:..."

    val playerResumeConfirmButton: String
        get() = if (isRtl) "متابعة" else "Resume"

    val playerStartOverButton: String
        get() = if (isRtl) "البدء من جديد" else "Start Over"

    fun formatPlayerResumeQuestion(formattedTime: String): String =
        if (isRtl) "متابعة من \u2066$formattedTime\u2069؟" else "Resume from $formattedTime?"

    val playerSkipIntroButton: String
        get() = if (isRtl) "تخطي المقدمة" else "Skip Intro"

    fun formatPlayerNextEpisodeCountdown(seconds: Int): String =
        if (isRtl) "الحلقة التالية خلال $seconds..." else "Next episode in $seconds..."

    fun formatTorrentProgress(percent: Float): String {
        val clamped = percent.coerceIn(0f, 100f)
        return if (isRtl) {
            "تقدم التحميل المؤقت: ${String.format(java.util.Locale.US, "%.1f", clamped)}%"
        } else {
            "Buffer progress: ${String.format(java.util.Locale.US, "%.1f", clamped)}%"
        }
    }

    val playerAdvancedToolsTitle: String
        get() = if (isRtl) "أدوات المشغل المتقدمة" else "Player Tools"

    val playerQualityServersTitle: String
        get() = if (isRtl) "الجودة والسيرفرات" else "Quality & Servers"

    val playerStreamServersTitle: String
        get() = if (isRtl) "سيرفرات البث" else "Stream Servers"

    fun formatServerIndex(index: Int): String =
        if (isRtl) "سيرفر ${index + 1}" else "Server ${index + 1}"

    val playerAudioAutoOption: String
        get() = if (isRtl) "تلقائي" else "Auto"

    val playerAudioBoostLabel: String
        get() = if (isRtl) "تضخيم الصوت" else "Audio Boost"

    val playerSubtitleSyncLabel: String
        get() = if (isRtl) "مزامنة الترجمة" else "Subtitle Sync"

    val playerSleepTimerTitle: String
        get() = if (isRtl) "مؤقت النوم" else "Sleep Timer"

    val playerSleepOff: String
        get() = if (isRtl) "إيقاف المؤقت" else "Off"

    val playerSleepEndOfEpisode: String
        get() = if (isRtl) "نهاية الحلقة / الفيديو" else "End of Video"

    fun formatSleepMinutes(minutes: Int): String =
        if (isRtl) "بعد $minutes دقيقة" else "In $minutes min"

    val playerSleepTimerExpiredToast: String
        get() = if (isRtl) "تم إيقاف التشغيل تلقائياً بواسطة مؤقت النوم" else "Playback paused by Sleep Timer"

    val playerDvrRecordLabel: String
        get() = if (isRtl) "تسجيل DVR" else "Record DVR"

    val playerDvrStopLabel: String
        get() = if (isRtl) "إيقاف التسجيل" else "Stop Recording"

    val playerDvrRecordingsTitle: String
        get() = if (isRtl) "تسجيلات DVR" else "DVR Recordings"

    val playerDvrEmpty: String
        get() = if (isRtl) "لا توجد تسجيلات محفوظة بعد." else "No DVR recordings saved yet."

    fun formatDvrSavedToast(fileName: String): String =
        if (isRtl) "تم حفظ التسجيل: $fileName" else "Recording saved: $fileName"

    val playerDvrPlayLabel: String
        get() = if (isRtl) "تشغيل" else "Play"

    val playerDvrDeleteLabel: String
        get() = if (isRtl) "حذف" else "Delete"

    // Settings Summary & Streaming Server Diagnostics
    fun formatSettingsSummaryAddons(count: Int): String =
        if (isRtl) "$count إضافات مفعّلة" else "$count add-ons active"

    val settingsFamilyBadgeOn: String
        get() = if (isRtl) "الوضع العائلي مفعّل" else "Family Mode On"

    val settingsFamilyBadgeOff: String
        get() = if (isRtl) "الوضع العائلي متوقف" else "Family Mode Off"

    val settingsServerBadgeConnected: String
        get() = if (isRtl) "خادم محلي مضبوط" else "Server Configured"

    val settingsServerBadgeUnset: String
        get() = if (isRtl) "بدون خادم محلي" else "No Local Server"

    val settingsUseDefaultServerButton: String
        get() = if (isRtl) "استخدام الافتراضي" else "Use Default"

    val settingsClearServerDesc: String
        get() = if (isRtl) "مسح عنوان الخادم" else "Clear server URL"

    val settingsTestConnectionButton: String
        get() = if (isRtl) "اختبار الاتصال" else "Test Connection"

    val settingsTestingConnection: String
        get() = if (isRtl) "جارٍ الفحص..." else "Testing..."

    val settingsConnectionInvalidUrl: String
        get() = if (isRtl) {
            "أدخل رابطاً صالحاً يبدأ بـ http:// أو https://"
        } else {
            "Enter a valid URL starting with http:// or https://"
        }

    fun formatServerConnectionSuccess(httpCode: Int): String =
        if (isRtl) "الخادم مستجيب (HTTP $httpCode)" else "Server reachable (HTTP $httpCode)"

    fun formatServerConnectionFailed(detail: String): String =
        if (isRtl) "تعذر الاتصال بالخادم ($detail)" else "Server unreachable ($detail)"

    // Settings Playback & Subtitles Hub (Feature 1)
    val settingsPlaybackSection: String
        get() = if (isRtl) "التشغيل والترجمة" else "Playback & Subtitles"

    val settingsSubtitlesStyleTitle: String
        get() = if (isRtl) "مظهر الترجمة المباشر" else "Subtitle Appearance"

    val settingsSubtitlesStyleDesc: String
        get() = if (isRtl) "الحجم واللون والخلفية مع معاينة فورية" else "Size, color, and background with live preview"

    val settingsAudioLangTitle: String
        get() = if (isRtl) "لغة الصوت المفضلة" else "Preferred Audio Language"

    val settingsSubLangTitle: String
        get() = if (isRtl) "لغة الترجمة المفضلة" else "Preferred Subtitle Language"

    val settingsPrefLangAuto: String
        get() = if (isRtl) "تلقائي" else "Auto"

    val settingsPrefLangArabic: String
        get() = if (isRtl) "العربية" else "Arabic"

    val settingsPrefLangEnglish: String
        get() = if (isRtl) "الإنجليزية" else "English"

    val settingsPrefSubOff: String
        get() = if (isRtl) "إيقاف" else "Off"

    val settingsSeekStepTitle: String
        get() = if (isRtl) "مقدار التقديم والترجيع" else "Fast Seek Step"

    fun formatSeekSecondsOption(seconds: Int): String =
        if (isRtl) "$seconds ث" else "${seconds}s"

    val settingsDefaultAspectTitle: String
        get() = if (isRtl) "أبعاد العرض الافتراضية" else "Default Aspect Ratio"

    val settingsAutoNextEpisodeTitle: String
        get() = if (isRtl) "تشغيل الحلقة التالية تلقائياً" else "Auto-play Next Episode"

    val settingsAutoNextEpisodeDesc: String
        get() = if (isRtl) "العد التنازلي للانتقال للحلقة التالية عند الانتهاء" else "Show countdown and auto-advance at episode end"

    val settingsShowSkipIntroTitle: String
        get() = if (isRtl) "زر تخطي المقدمة" else "Skip Intro Button"

    val settingsShowSkipIntroDesc: String
        get() = if (isRtl) "إظهار زر تخطي المقدمة في بداية الحلقات" else "Display quick skip intro button during episode openings"

    // Settings Parental Controls (Feature 2)
    val settingsParentalSection: String
        get() = if (isRtl) "الرقابة الأبوية والأمان" else "Parental Controls"

    val settingsFamilyModeTitle: String
        get() = if (isRtl) "الوضع العائلي" else "Family Mode"

    val settingsFamilyModeDesc: String
        get() = if (isRtl) {
            "إخفاء محتوى البالغين من TMDB وتطبيق تصنيف عائلي (PG-13)"
        } else {
            "Hide adult TMDB entries and enforce PG-13 family filtering"
        }

    val settingsPinProtectTitle: String
        get() = if (isRtl) "قفل برمز PIN (4 أرقام)" else "4-Digit PIN Lock"

    val settingsPinProtectActiveDesc: String
        get() = if (isRtl) {
            "مفعّل • مطلوب لإيقاف الوضع العائلي أو تعديل الرمز"
        } else {
            "Enabled • Required to turn off Family Mode or edit PIN"
        }

    val settingsPinProtectUnsetDesc: String
        get() = if (isRtl) {
            "اختياري • أنشئ رمز PIN لحماية إعدادات العائلة"
        } else {
            "Optional • Create a PIN to lock Family Mode settings"
        }

    val settingsSetPinButton: String
        get() = if (isRtl) "تعيين رمز" else "Set PIN"

    val settingsChangePinButton: String
        get() = if (isRtl) "تغيير الرمز" else "Change PIN"

    val settingsRemovePinButton: String
        get() = if (isRtl) "إزالة الرمز" else "Remove PIN"

    val pinDialogSetTitle: String
        get() = if (isRtl) "تعيين رمز PIN العائلي" else "Set Family PIN"

    val pinDialogChangeTitle: String
        get() = if (isRtl) "تغيير رمز PIN" else "Change Family PIN"

    val pinDialogVerifyDisableTitle: String
        get() = if (isRtl) "أدخل رمز PIN لإيقاف الوضع العائلي" else "Enter PIN to Disable Family Mode"

    val pinDialogVerifyChangeTitle: String
        get() = if (isRtl) "أدخل رمز PIN الحالي" else "Enter Current PIN"

    val pinDialogVerifyRemoveTitle: String
        get() = if (isRtl) "أدخل رمز PIN لإزالة القفل" else "Enter PIN to Remove Lock"

    val pinDialogInputLabel: String
        get() = if (isRtl) "رمز من 4 أرقام" else "4-digit PIN"

    val pinDialogConfirmLabel: String
        get() = if (isRtl) "تأكيد الرمز" else "Confirm PIN"

    val pinDialogErrorLength: String
        get() = if (isRtl) "يجب أن يتكون الرمز من 4 أرقام" else "PIN must be 4 digits"

    val pinDialogErrorMismatch: String
        get() = if (isRtl) "الرمزان غير متطابقين" else "PINs do not match"

    val pinDialogErrorIncorrect: String
        get() = if (isRtl) "رمز PIN غير صحيح" else "Incorrect PIN"

    val pinSavedMessage: String
        get() = if (isRtl) "تم حفظ رمز PIN" else "PIN saved"

    val pinRemovedMessage: String
        get() = if (isRtl) "تمت إزالة رمز PIN" else "PIN removed"

    // Settings Storage, Cache & DVR Manager (Feature 4)
    val settingsStorageSection: String
        get() = if (isRtl) "التخزين والبيانات والتسجيلات" else "Storage, Cache & DVR"

    val settingsCacheTitle: String
        get() = if (isRtl) "ذاكرة الصور والتخزين المؤقت" else "App & Image Cache"

    val settingsClearCacheButton: String
        get() = if (isRtl) "مسح المؤقت" else "Clear Cache"

    val settingsCacheClearedToast: String
        get() = if (isRtl) "تم مسح ذاكرة التخزين المؤقت والصور" else "Cache cleared"

    val settingsHistoryTitle: String
        get() = if (isRtl) "سجل المشاهدة ومواضع الاستئناف" else "Watch History & Resume Points"

    fun formatHistorySummary(historyCount: Int, resumeCount: Int): String =
        if (isRtl) {
            "$historyCount عمل في السجل • $resumeCount موضع استئناف"
        } else {
            "$historyCount history item(s) • $resumeCount resume point(s)"
        }

    val settingsClearHistoryButton: String
        get() = if (isRtl) "مسح السجل" else "Clear History"

    val settingsClearHistoryConfirmTitle: String
        get() = if (isRtl) "مسح سجل المشاهدة؟" else "Clear Watch History?"

    val settingsClearHistoryConfirmBody: String
        get() = if (isRtl) {
            "سيتم حذف سجل المشاهدة وجميع مواضع الاستئناف المحفوظة نهائياً من الجهاز."
        } else {
            "This will permanently remove your watch history and all saved resume points on this device."
        }

    val settingsHistoryClearedToast: String
        get() = if (isRtl) "تم مسح سجل المشاهدة ومواضع الاستئناف" else "Watch history and resume points cleared"

    val settingsDvrTitle: String
        get() = if (isRtl) "تسجيلات البث المباشر (DVR)" else "Live TV DVR Recordings"

    fun formatDvrSummary(count: Int, formattedSize: String): String =
        if (isRtl) "$count تسجيل محفوظ • $formattedSize" else "$count recording(s) • $formattedSize"

    val settingsManageDvrButton: String
        get() = if (isRtl) "إدارة" else "Manage"

    val settingsClearAllDvrButton: String
        get() = if (isRtl) "حذف الكل" else "Delete All"

    val settingsClearAllDvrConfirmTitle: String
        get() = if (isRtl) "حذف جميع تسجيلات DVR؟" else "Delete All DVR Recordings?"

    val settingsClearAllDvrConfirmBody: String
        get() = if (isRtl) {
            "سيتم حذف جميع تسجيلات البث المحفوظة نهائياً من مساحة التخزين."
        } else {
            "All saved DVR recordings will be permanently deleted from storage."
        }

    val settingsDvrDeletedToast: String
        get() = if (isRtl) "تم حذف التسجيل" else "Recording deleted"

    // Settings About (Feature 5)
    val settingsAboutSection: String
        get() = if (isRtl) "حول التطبيق" else "About"

    val settingsAppVersionTitle: String
        get() = if (isRtl) "إصدار CineStream" else "CineStream Version"

    val settingsAppTagline: String
        get() = if (isRtl) {
            "منصة بث متكاملة مدعومة بكتالوج TMDB وإضافات Stremio"
        } else {
            "Complete streaming experience powered by TMDB & Stremio add-ons"
        }

    val tmdbAttributionDisclaimer: String
        get() = "This product uses the TMDB API but is not endorsed or certified by TMDB."

    companion object {
        fun forLanguage(language: AppLanguage): AppStrings =
            if (language == AppLanguage.EN) EnglishStrings else ArabicStrings

        fun forCode(code: String?): AppStrings =
            forLanguage(AppLanguage.fromCode(code))

        fun current(): AppStrings =
            forCode(CinemaHubPreferences.cachedLanguageCode)
    }
}

@Immutable
data object ArabicStrings : AppStrings() {
    override val language = AppLanguage.AR
    override val splashLogoDescription = "شعار CineStream"
    override val splashTagline = "عالم السينما بين يديك"
    override val navHome = "الرئيسية"
    override val navSearch = "بحث"
    override val navAddons = "الإضافات"
    override val navLibrary = "المكتبة"
    override val back = "رجوع"
    override val retry = "إعادة المحاولة"
    override val cancel = "إلغاء"
    override val confirm = "تأكيد"
    override val save = "حفظ"
    override val close = "إغلاق"
    override val reset = "إعادة ضبط"
    override val apply = "تطبيق"
    override val viewAll = "عرض الكل"
    override val watchMore = "شاهد المزيد"
    override val all = "الكل"
    override val favorites = "المفضلة"
    override val loading = "جاري التحميل..."
    override val noResults = "لا توجد نتائج"
    override val addToFavorites = "أضف للمفضلة"
    override val removeFromFavorites = "إزالة من المفضلة"
    override val inFavorites = "في المفضلة"
    override val share = "مشاركة"
    override val watchNow = "شاهد الآن"
    override val resume = "استئناف"
    override val playEpisode = "تشغيل الحلقة"
    override val watchSeries = "مشاهدة المسلسل"
    override val watchFilm = "مشاهدة الفيلم"
    override val cinemaHubTag = "CineStream"
    override val movieTypeLabel = "فيلم"
    override val seriesTypeLabel = "مسلسل"
    override val animeTypeLabel = "أنمي"
    override val liveChannelTypeLabel = "بث مباشر"
    override val homeLoadErrorTitle = "تعذر تحميل كتالوج TMDB"
    override val homeEmptyTitle = "لا توجد بيانات معروضة حالياً"
    override val homeEmptySubtitle = "تحقق من اتصال الإنترنت ثم أعد المحاولة لتحميل كتالوج TMDB."
    override val openAddonsManager = "فتح مدير الإضافات"
    override val continueWatching = "متابعة المشاهدة"
    override val liveTvBannerTitle = "البث المباشر والقنوات"
    override val liveTvBannerSubtitle = "تصفح جميع القنوات والباقات في شاشة مخصصة"
    override val liveNowBadge = "مباشر"
    override val filterButtonLabel = "تصفية"
    override val filterSheetTitle = "تصفية وترتيب المحتوى"
    override val filterContentTypeTitle = "نوع المحتوى"
    override val filterSortByTitle = "الترتيب حسب"
    override val applyFilterButton = "تطبيق الفلتر"
    override val resetFilterButton = "إعادة ضبط"
    override val sectionTrendingMovies = "الأفلام الرائجة"
    override val sectionPopularMovies = "أفلام شائعة"
    override val sectionForeignMovies = "أفلام أجنبية"
    override val sectionArabicMovies = "أفلام عربية"
    override val sectionLatestSeries = "أحدث المسلسلات"
    override val sectionPopularSeries = "مسلسلات شائعة"
    override val sectionForeignSeries = "مسلسلات أجنبية"
    override val sectionArabicSeries = "مسلسلات عربية"
    override val sectionTopRated = "الأعلى تقييماً"
    override val sectionAnime = "الأنمي"
    override val trendingScreenTitle = "الأكثر رواجاً"
    override val trendingSubtitle = "الأعمال الأكثر رواجاً ومشاهدة هذا الأسبوع"
    override val moviesScreenTitle = "الأفلام"
    override val moviesSubtitle = "تصفح مكتبة الأفلام الكاملة مع التصفية"
    override val foreignMoviesScreenTitle = "أفلام أجنبية"
    override val foreignMoviesSubtitle = "تصفح مكتبة الأفلام الأجنبية الكاملة مع التصفية"
    override val arabicMoviesScreenTitle = "أفلام عربية"
    override val arabicMoviesSubtitle = "تصفح مكتبة الأفلام العربية الكاملة مع الترتيب والتصفية"
    override val seriesScreenTitle = "المسلسلات"
    override val seriesSubtitle = "استكشف أحدث وأشهر المسلسلات"
    override val foreignSeriesScreenTitle = "مسلسلات أجنبية"
    override val foreignSeriesSubtitle = "استكشف أحدث وأشهر المسلسلات الأجنبية"
    override val arabicSeriesScreenTitle = "مسلسلات عربية"
    override val arabicSeriesSubtitle = "استكشف أحدث وأشهر المسلسلات العربية الكاملة"
    override val animeScreenTitle = "الأنمي"
    override val animeSubtitle = "مسلسلات الأنمي اليابانية الكاملة"
    override val otherCategoriesSheetTitle = "التصنيفات الأخرى"
    override val otherCategoriesBrowseAll = "تصفح جميع التصنيفات الأخرى"
    override val categorySubtitle = "تصفح جميع الأعمال المصنفة مع الترتيب والتصفية"
    override val sortMostPopular = "الأكثر رواجاً"
    override val sortTopRated = "الأعلى تقييماً"
    override val sortNewest = "الأحدث"
    override val typeFilterAll = "الكل"
    override val typeFilterMovies = "أفلام"
    override val typeFilterSeries = "مسلسلات"
    override val gridEmptyDefault = "لم يتم العثور على أعمال مطابقة حالياً."
    override val gridLoadFailed = "تعذر تحميل القائمة."
    override val filterAndSort = "تصفية وفرز"
    override val genreLabel = "النوع"
    override val sortLabel = "الترتيب"
    override val productionYear = "سنة الإنتاج"
    override val productionYearPlaceholder = "مثال: 2024"
    override val clearFilters = "مسح عوامل التصفية"
    override val sortTitleLabel = "الاسم"
    override val searchTitle = "بحث"
    override val searchSubtitle = "ابحث عن أفلام ومسلسلات في كتالوج TMDB"
    override val searchPlaceholder = "ابحث عن أفلام ومسلسلات..."
    override val searchAction = "بحث"
    override val searchEmptyPromptTitle = "ابدأ بكتابة اسم فيلم أو مسلسل"
    override val searchEmptyPromptSubtitle = "سيتم البحث مباشرة في كتالوج TMDB"
    override val searchNoResultsSubtitle = "جرّب كلمة بحث أخرى أو تأكد من اتصال الإنترنت"
    override val searchDefaultError = "تعذر البحث في كتالوج TMDB."
    override val clearSearch = "مسح البحث"
    override val libraryTitle = "مكتبتي"
    override val librarySubtitle = "الوصول السريع لمفضلتك وسجل المشاهدة والإعدادات"
    override val libraryFavoritesTitle = "المفضلة"
    override val libraryFavoritesSubtitle = "الأفلام والمسلسلات المحفوظة"
    override val libraryHistoryTitle = "سجل المشاهدة"
    override val libraryHistorySubtitle = "استكمل من حيث توقفت"
    override val librarySettingsTitle = "الإعدادات"
    override val librarySettingsSubtitle = "الإضافات واللغة والمظهر وخيارات التطبيق"
    override val favoritesEmptyTitle = "قائمة المفضلة فارغة"
    override val favoritesEmptySubtitle = "اضغط على أيقونة القلب لحفظ الأعمال التي تعجبك"
    override val watchHistoryTitle = "سجل المشاهدة"
    override val historyEmptyTitle = "سجل المشاهدة فارغ"
    override val historyEmptySubtitle = "الأعمال التي تشاهدها ستظهر هنا لسهولة استكمالها"
    override val completedLabel = "مكتمل"
    override val settingsTitle = "الإعدادات"
    override val settingsSubtitle = "اللغة وإضافات Stremio وإعدادات التشغيل"
    override val settingsLanguageSection = "اللغة والاتجاه"
    override val settingsLanguageTitle = "لغة التطبيق"
    override val settingsLanguageDescription = "التبديل الفوري بين العربية (RTL) والإنجليزية (LTR)"
    override val settingsAddonsSection = "إضافات Stremio"
    override val settingsAddonsManagerTitle = "مدير إضافات Stremio"
    override val settingsAddonsManagerDescOpen = "فتح مدير الإضافات"
    override val settingsStreamingServerSection = "خادم بث التورنت / المحلي (اختياري)"
    override val settingsStreamingServerTitle = "عنوان Stremio Streaming Server"
    override val settingsStreamingServerDesc = "لتشغيل روابط Torrent / infoHash مباشرة داخل ExoPlayer عبر خادم محلي (مثل http://127.0.0.1:11470)"
    override val settingsStreamingServerSaved = "تم حفظ عنوان خادم البث."
    override val settingsAppearanceSection = "المظهر والتجربة"
    override val settingsDarkThemeTitle = "المظهر الداكن"
    override val settingsDarkThemeDesc = "استخدم ألواناً مريحة للمشاهدة ليلاً"
    override val settingsPreferencesSection = "التفضيلات"
    override val settingsNotificationsTitle = "التنبيهات"
    override val settingsNotificationsDesc = "التنبيهات عند توفر محتوى جديد"
    override val settingsWifiOnlyTitle = "التحميل على الواي فاي فقط"
    override val settingsWifiOnlyDesc = "منع بث وتحميل التورنت عند استخدام بيانات الهاتف"
    override val addonsTitle = "مدير إضافات Stremio"
    override val addonsSubtitle = "إدارة إضافات البث والترجمة والقنوات المباشرة"
    override val addonsInstallCardTitle = "تثبيت إضافة جديدة (Manifest URL)"
    override val addonsInstallHint = "https://addon.example.com/manifest.json"
    override val addonsInstallExample = "أو الصق رابطاً بصيغة stremio://"
    override val addonsInstallButton = "تثبيت"
    override val addonsQuickSuggestions = "إضافات مقترحة سريعة:"
    override val addonsInstalledTitle = "الإضافات المثبتة"
    override val addonsEmpty = "لا توجد إضافات مثبتة بعد."
    override val addonsEnableSwitchDesc = "تفعيل أو إيقاف الإضافة"
    override val addonsRefreshDesc = "تحديث Manifest الإضافة"
    override val addonsDeleteDesc = "حذف الإضافة"
    override val addonsNoDescription = "لا يوجد وصف متاح لهذه الإضافة."
    override val addonsUrlRequiredError = "أدخل رابط manifest.json الخاص بالإضافة"
    override val addonsManifestError = "تعذر قراءة ملف manifest.json"
    override val addonsRemovedStatus = "تم حذف الإضافة"
    override val addonsRefreshFailedError = "تعذر تحديث بيانات الإضافة"
    override val liveTvTitle = "البث المباشر والقنوات"
    override val liveTvSearchPlaceholder = "ابحث عن قناة أو باقة..."
    override val liveTvNoAddonsTitle = "لا توجد إضافات قنوات مباشرة مفعّلة"
    override val liveTvNoAddonsSubtitle = "أضف أو فعّل إضافة IPTV / TV من مدير الإضافات لعرض القنوات هنا."
    override val liveTvNoChannelsTitle = "لا توجد قنوات مطابقة"
    override val liveTvNoChannelsSubtitle = "جرّب تغيير كلمة البحث أو اختيار باقة أخرى."
    override val liveTvErrorTitle = "تعذر جلب القنوات المباشرة"
    override val liveTvLoadingStreams = "جاري جلب بث القناة..."
    override val liveTvDefaultError = "تعذر جلب القنوات المباشرة."
    override val liveSectionEmptyNoAddons = "أضف إضافة بث مباشر (IPTV / TV) من مدير الإضافات لعرض القنوات هنا."
    override val liveSectionEmptyFiltered = "لا توجد قنوات مطابقة للبحث أو التصنيف المحدد."
    override val liveSectionAllChannelsChip = "جميع القنوات"
    override val detailsLoadError = "تعذر تحميل تفاصيل العمل."
    override val detailsNoImdbId = "لم يتم العثور على معرّف IMDb ID لهذا العمل في TMDB."
    override val detailsDefaultError = "تعذر جلب روابط البث من إضافات Stremio."
    override val storyOverviewTitle = "القصة"
    override val workDetailsTitle = "تفاصيل العمل"
    override val infoReleaseYear = "سنة الإصدار"
    override val infoStatus = "الحالة"
    override val infoOriginalLanguage = "اللغة الأصلية"
    override val infoSeasonsCount = "عدد المواسم"
    override val infoEpisodesCount = "عدد الحلقات"
    override val infoRuntime = "مدة العرض"
    override val castTitle = "طاقم العمل"
    override val trailersTitle = "الإعلانات التشويقية"
    override val recommendationsTitle = "أعمال مشابهة"
    override val seasonsTitle = "المواسم"
    override val episodesTitle = "الحلقات"
    override val streamsAvailableTitle = "روابط البث المتاحة"
    override val streamsLoadingText = "جاري جلب روابط البث من إضافات Stremio..."
    override val streamsEmptyNoAddonsTitle = "لا توجد إضافات بث مفعّلة"
    override val streamsEmptyDefaultTitle = "لم يتم العثور على روابط بث"
    override val streamsEmptySubtitle = "أضف إضافة بث من مدير الإضافات أو جرّب حلقة أخرى."
    override val streamsOtherQuality = "أخرى"
    override val streamsQualityLabel = "الجودة:"
    override val streamsAddonLabel = "الإضافة:"
    override val streamsNoResultsAfterFilter = "لا توجد روابط مطابقة لعوامل التصفية المحددة."
    override val streamsPlayInPlayer = "تشغيل داخل المشغل"
    override val streamsOpenExternal = "فتح رابط خارجي"
    override val streamsOpenInExternalApp = "فتح في تطبيق خارجي"
    override val streamsNoExternalApp = "لا يوجد تطبيق متاح لفتح هذا الرابط."
    override val trailerLabel = "إعلان"
    override val teaserLabel = "تشويقي"
    override val clipLabel = "مقطع"
    override val featuretteLabel = "كواليس"
    override val streamsScreenTitle = "روابط المشاهدة"
    override val streamsReloadDesc = "تحديث الروابط"
    override val streamsFetchingSubtitle = "جاري البحث عن الروابط..."
    override val streamsErrorTitle = "لم يتم العثور على روابط"
    override val streamsEmptyStateTitle = "لا توجد روابط مطابقة"
    override val streamsEmptyStateSubtitle = "جرّب تغيير عوامل التصفية أو تفعيل إضافة بث أخرى."
    override val streamsDirectChip = "تشغيل مباشر"
    override val streamsTorrentChip = "تورنت / خارجي"
    override val streamsSheetTitle = "اختر رابط التشغيل"
    override val streamsSheetSubtitle = "أو اختر رابطاً آخر"
    override val streamsSheetCancel = "إلغاء"
    override val playerFallbackTitle = "مشغل CineStream"
    override val playerDirectLiveBadge = "بث مباشر"
    override val playerLockedBadge = "الشاشة مقفلة"
    override val playerUnlockLabel = "فتح القفل"
    override val playerUnlockDesc = "فتح قفل الشاشة"
    override val playerLockDesc = "قفل اللمس"
    override val playerRewindDesc = "ترجيع 10 ثواني"
    override val playerForwardDesc = "تقديم 10 ثواني"
    override val playerPlayDesc = "تشغيل"
    override val playerPauseDesc = "إيقاف مؤقت"
    override val playerSpeedLabel = "السرعة"
    override val playerAudioLabel = "الصوت"
    override val playerSubtitlesLabel = "الترجمة"
    override val playerSubtitleSettingsLabel = "تخصيص"
    override val playerQualityLabel = "الجودة"
    override val playerPipLabel = "نافذة مصغرة"
    override val playerEpisodesButton = "الحلقات"
    override val playerChannelsButton = "القنوات"
    override val playerAudioSheetTitle = "مسارات الصوت"
    override val playerSubtitlesSheetTitle = "الترجمة"
    override val playerDisableSubtitles = "إيقاف الترجمة"
    override val playerLocalFileLabel = "ملف محلي"
    override val playerOpenSubtitleFile = "فتح ملف ترجمة من الجهاز (.srt / .vtt)"
    override val playerQualitySheetTitle = "جودة الفيديو"
    override val playerQualityAutoOption = "تلقائي (Auto)"
    override val playerSwitchFallbackNote = "سيتم التشغيل بأول رابط مباشر متاح إذا تعذر الرابط المختار"
    override val playerAspectSheetTitle = "أبعاد العرض"
    override val playerAspectFit = "ملاءمة"
    override val playerAspectFill = "ملء"
    override val playerAspectZoom = "تكبير"
    override val playerErrorTitle = "تعذر تشغيل الفيديو"
    override val playerTryBackupLink = "تجربة الرابط التالي"
    override val playerSwitchChannelError = "تعذر تبديل القناة."
    override val playerNoEpisodeImdbError = "لا يتوفر معرّف IMDb ID لجلب روابط هذه الحلقة."
    override val playerNoEpisodeStreamError = "لم يتم العثور على رابط تشغيل مباشر لهذه الحلقة."
    override val playerNoChannelStreamError = "لم يتم العثور على بث مباشر متاح لهذه القناة."
    override val playerEpisodeFetchError = "تعذر جلب روابط الحلقة."
    override val drawerSeasonsAndEpisodes = "المواسم والحلقات"
    override val drawerAllSeasons = "كل المواسم"
    override val drawerLoadingEpisodes = "جاري تحميل الحلقات..."
    override val drawerNoEpisodesInSeason = "لا توجد حلقات في هذا الموسم"
    override val drawerLiveChannelsTitle = "القنوات المباشرة"
    override val drawerChannelsSearchHint = "ابحث عن قناة..."
    override val drawerLoadingChannels = "جاري تحميل القنوات..."
    override val drawerNoChannels = "لا توجد قنوات متاحة"
    override val drawerLiveBadge = "مباشر"
    override val gestureBrightness = "السطوع"
    override val gestureVolume = "الصوت"
    override val gestureMuted = "صامت"
    override val subtitleSettingsTitle = "إعدادات الترجمة"
    override val subtitlePreviewText = "معاينة نص الترجمة المباشرة — Subtitle Preview"
    override val subtitleFontSizeTitle = "حجم الخط"
    override val subtitleColorTitle = "لون النص"
    override val subtitleBgTitle = "خلفية الترجمة"
    override val subtitleSizeSmall = "صغير"
    override val subtitleSizeMedium = "متوسط"
    override val subtitleSizeLarge = "كبير"
    override val subtitleColorWhite = "أبيض"
    override val subtitleColorYellow = "أصفر"
    override val subtitleBgNone = "بدون"
    override val subtitleBgTranslucent = "شفافة"
    override val subtitleBgBlack = "سوداء"
    override val subtitlePreviewTag = "Aa"
}

@Immutable
data object EnglishStrings : AppStrings() {
    override val language = AppLanguage.EN
    override val splashLogoDescription = "CineStream Logo"
    override val splashTagline = "Your World of Cinema"
    override val navHome = "Home"
    override val navSearch = "Search"
    override val navAddons = "Add-ons"
    override val navLibrary = "Library"
    override val back = "Back"
    override val retry = "Retry"
    override val cancel = "Cancel"
    override val confirm = "Confirm"
    override val save = "Save"
    override val close = "Close"
    override val reset = "Reset"
    override val apply = "Apply"
    override val viewAll = "View All"
    override val watchMore = "See More"
    override val all = "All"
    override val favorites = "Favorites"
    override val loading = "Loading..."
    override val noResults = "No results found"
    override val addToFavorites = "Add to Favorites"
    override val removeFromFavorites = "Remove from Favorites"
    override val inFavorites = "In Favorites"
    override val share = "Share"
    override val watchNow = "Watch Now"
    override val resume = "Resume"
    override val playEpisode = "Play Episode"
    override val watchSeries = "Watch Series"
    override val watchFilm = "Watch Movie"
    override val cinemaHubTag = "CineStream"
    override val movieTypeLabel = "Movie"
    override val seriesTypeLabel = "Series"
    override val animeTypeLabel = "Anime"
    override val liveChannelTypeLabel = "Live TV"
    override val homeLoadErrorTitle = "Unable to load TMDB catalog"
    override val homeEmptyTitle = "No titles available right now"
    override val homeEmptySubtitle = "Check your internet connection and retry loading the TMDB catalog."
    override val openAddonsManager = "Open Add-ons Manager"
    override val continueWatching = "Continue Watching"
    override val liveTvBannerTitle = "Live TV & Channels"
    override val liveTvBannerSubtitle = "Browse all live channels and categories in a dedicated view"
    override val liveNowBadge = "LIVE"
    override val filterButtonLabel = "Filter"
    override val filterSheetTitle = "Filter & Sort Content"
    override val filterContentTypeTitle = "Content Type"
    override val filterSortByTitle = "Sort By"
    override val applyFilterButton = "Apply Filter"
    override val resetFilterButton = "Reset"
    override val sectionTrendingMovies = "Trending Movies"
    override val sectionPopularMovies = "Popular Movies"
    override val sectionForeignMovies = "Foreign Movies"
    override val sectionArabicMovies = "Arabic Movies"
    override val sectionLatestSeries = "Latest Series"
    override val sectionPopularSeries = "Popular Series"
    override val sectionForeignSeries = "Foreign Series"
    override val sectionArabicSeries = "Arabic Series"
    override val sectionTopRated = "Top Rated"
    override val sectionAnime = "Anime"
    override val trendingScreenTitle = "Trending Now"
    override val trendingSubtitle = "Most popular movies & series trending this week"
    override val moviesScreenTitle = "Movies"
    override val moviesSubtitle = "Browse the full movie library with filters"
    override val foreignMoviesScreenTitle = "Foreign Movies"
    override val foreignMoviesSubtitle = "Browse the complete foreign movies library"
    override val arabicMoviesScreenTitle = "Arabic Movies"
    override val arabicMoviesSubtitle = "Browse the complete Arabic movies library"
    override val seriesScreenTitle = "Series"
    override val seriesSubtitle = "Explore trending and popular series"
    override val foreignSeriesScreenTitle = "Foreign Series"
    override val foreignSeriesSubtitle = "Explore trending and popular foreign series"
    override val arabicSeriesScreenTitle = "Arabic Series"
    override val arabicSeriesSubtitle = "Explore trending and popular Arabic series"
    override val animeScreenTitle = "Anime"
    override val animeSubtitle = "Complete Japanese anime series"
    override val otherCategoriesSheetTitle = "Other Categories"
    override val otherCategoriesBrowseAll = "Browse all other categories"
    override val categorySubtitle = "Browse all titles in this category with sort & filter"
    override val sortMostPopular = "Most Popular"
    override val sortTopRated = "Top Rated"
    override val sortNewest = "Newest"
    override val typeFilterAll = "All"
    override val typeFilterMovies = "Movies"
    override val typeFilterSeries = "Series"
    override val gridEmptyDefault = "No matching titles found right now."
    override val gridLoadFailed = "Failed to load catalog list."
    override val filterAndSort = "Filter & Sort"
    override val genreLabel = "Genre"
    override val sortLabel = "Sort"
    override val productionYear = "Release Year"
    override val productionYearPlaceholder = "e.g. 2024"
    override val clearFilters = "Clear Filters"
    override val sortTitleLabel = "Title"
    override val searchTitle = "Search"
    override val searchSubtitle = "Search movies & series on TMDB"
    override val searchPlaceholder = "Search movies and series..."
    override val searchAction = "Search"
    override val searchEmptyPromptTitle = "Start typing a movie or series name"
    override val searchEmptyPromptSubtitle = "Searches directly across the TMDB catalog"
    override val searchNoResultsSubtitle = "Try a different search term or check your internet connection"
    override val searchDefaultError = "Failed to search the TMDB catalog."
    override val clearSearch = "Clear search"
    override val libraryTitle = "My Library"
    override val librarySubtitle = "Quick access to your favorites, watch history, and settings"
    override val libraryFavoritesTitle = "Favorites"
    override val libraryFavoritesSubtitle = "Saved movies and series"
    override val libraryHistoryTitle = "Watch History"
    override val libraryHistorySubtitle = "Resume where you left off"
    override val librarySettingsTitle = "Settings"
    override val librarySettingsSubtitle = "Add-ons, language, theme, and app preferences"
    override val favoritesEmptyTitle = "Your favorites list is empty"
    override val favoritesEmptySubtitle = "Tap the heart icon to save movies and series you like"
    override val watchHistoryTitle = "Watch History"
    override val historyEmptyTitle = "Watch history is empty"
    override val historyEmptySubtitle = "Titles you watch will appear here so you can resume anytime"
    override val completedLabel = "Completed"
    override val settingsTitle = "Settings"
    override val settingsSubtitle = "Language, Stremio add-ons, and playback options"
    override val settingsLanguageSection = "Language & Layout"
    override val settingsLanguageTitle = "App Language"
    override val settingsLanguageDescription = "Instant switching between Arabic (RTL) and English (LTR)"
    override val settingsAddonsSection = "Stremio Add-ons"
    override val settingsAddonsManagerTitle = "Stremio Add-ons Manager"
    override val settingsAddonsManagerDescOpen = "Open Add-ons Manager"
    override val settingsStreamingServerSection = "Torrent / Local Streaming Server (Optional)"
    override val settingsStreamingServerTitle = "Stremio Streaming Server URL"
    override val settingsStreamingServerDesc = "Play Torrent / infoHash links directly in ExoPlayer via a local server (e.g. http://127.0.0.1:11470)"
    override val settingsStreamingServerSaved = "Streaming server URL saved."
    override val settingsAppearanceSection = "Appearance & Experience"
    override val settingsDarkThemeTitle = "Dark Theme"
    override val settingsDarkThemeDesc = "Use comfortable colors for night viewing"
    override val settingsPreferencesSection = "Preferences"
    override val settingsNotificationsTitle = "Notifications"
    override val settingsNotificationsDesc = "Get notified when new content is available"
    override val settingsWifiOnlyTitle = "Download on Wi-Fi only"
    override val settingsWifiOnlyDesc = "Block torrent streaming and downloads on mobile data"
    override val addonsTitle = "Stremio Add-ons Manager"
    override val addonsSubtitle = "Manage streaming, Live TV, and subtitle add-ons"
    override val addonsInstallCardTitle = "Install New Add-on (Manifest URL)"
    override val addonsInstallHint = "https://addon.example.com/manifest.json"
    override val addonsInstallExample = "Or paste a stremio:// link"
    override val addonsInstallButton = "Install"
    override val addonsQuickSuggestions = "Quick Suggested Add-ons:"
    override val addonsInstalledTitle = "Installed Add-ons"
    override val addonsEmpty = "No add-ons installed yet."
    override val addonsEnableSwitchDesc = "Enable or disable add-on"
    override val addonsRefreshDesc = "Refresh add-on manifest"
    override val addonsDeleteDesc = "Remove add-on"
    override val addonsNoDescription = "No description available for this add-on."
    override val addonsUrlRequiredError = "Enter the add-on's manifest.json URL"
    override val addonsManifestError = "Unable to read manifest.json"
    override val addonsRemovedStatus = "Add-on removed"
    override val addonsRefreshFailedError = "Failed to refresh add-on manifest"
    override val liveTvTitle = "Live TV & Channels"
    override val liveTvSearchPlaceholder = "Search channels or categories..."
    override val liveTvNoAddonsTitle = "No Live TV add-ons enabled"
    override val liveTvNoAddonsSubtitle = "Add or enable an IPTV / TV add-on in the Add-ons Manager to see channels here."
    override val liveTvNoChannelsTitle = "No matching channels"
    override val liveTvNoChannelsSubtitle = "Try changing your search query or selecting another category."
    override val liveTvErrorTitle = "Failed to load live channels"
    override val liveTvLoadingStreams = "Fetching channel streams..."
    override val liveTvDefaultError = "Unable to load live channels."
    override val liveSectionEmptyNoAddons = "Add a Live TV (IPTV / TV) add-on in the Add-ons Manager to view channels here."
    override val liveSectionEmptyFiltered = "No channels match your search or selected category."
    override val liveSectionAllChannelsChip = "All Channels"
    override val detailsLoadError = "Failed to load media details."
    override val detailsNoImdbId = "IMDb ID was not found for this title on TMDB."
    override val detailsDefaultError = "Unable to fetch streams from Stremio add-ons."
    override val storyOverviewTitle = "Story"
    override val workDetailsTitle = "Details"
    override val infoReleaseYear = "Release Year"
    override val infoStatus = "Status"
    override val infoOriginalLanguage = "Original Language"
    override val infoSeasonsCount = "Seasons"
    override val infoEpisodesCount = "Episodes"
    override val infoRuntime = "Runtime"
    override val castTitle = "Cast"
    override val trailersTitle = "Trailers"
    override val recommendationsTitle = "More Like This"
    override val seasonsTitle = "Seasons"
    override val episodesTitle = "Episodes"
    override val streamsAvailableTitle = "Available Streams"
    override val streamsLoadingText = "Fetching streams from Stremio add-ons..."
    override val streamsEmptyNoAddonsTitle = "No stream add-ons enabled"
    override val streamsEmptyDefaultTitle = "No streams found"
    override val streamsEmptySubtitle = "Enable a stream add-on in the Add-ons Manager or try another episode."
    override val streamsOtherQuality = "Other"
    override val streamsQualityLabel = "Quality:"
    override val streamsAddonLabel = "Add-on:"
    override val streamsNoResultsAfterFilter = "No streams match the selected filters."
    override val streamsPlayInPlayer = "Play in Player"
    override val streamsOpenExternal = "Open External Link"
    override val streamsOpenInExternalApp = "Open in External App"
    override val streamsNoExternalApp = "No app available to open this link."
    override val trailerLabel = "Trailer"
    override val teaserLabel = "Teaser"
    override val clipLabel = "Clip"
    override val featuretteLabel = "Featurette"
    override val streamsScreenTitle = "Watch Links"
    override val streamsReloadDesc = "Refresh streams"
    override val streamsFetchingSubtitle = "Searching for streams..."
    override val streamsErrorTitle = "No streams found"
    override val streamsEmptyStateTitle = "No matching streams"
    override val streamsEmptyStateSubtitle = "Try changing your filters or enabling another stream add-on."
    override val streamsDirectChip = "Direct Play"
    override val streamsTorrentChip = "Torrent / External"
    override val streamsSheetTitle = "Choose Stream Source"
    override val streamsSheetSubtitle = "Or choose another link"
    override val streamsSheetCancel = "Cancel"
    override val playerFallbackTitle = "CineStream Player"
    override val playerDirectLiveBadge = "LIVE"
    override val playerLockedBadge = "Screen Locked"
    override val playerUnlockLabel = "Unlock"
    override val playerUnlockDesc = "Unlock screen controls"
    override val playerLockDesc = "Lock touch controls"
    override val playerRewindDesc = "Rewind 10s"
    override val playerForwardDesc = "Forward 10s"
    override val playerPlayDesc = "Play"
    override val playerPauseDesc = "Pause"
    override val playerSpeedLabel = "Speed"
    override val playerAudioLabel = "Audio"
    override val playerSubtitlesLabel = "Subtitles"
    override val playerSubtitleSettingsLabel = "Customize"
    override val playerQualityLabel = "Quality"
    override val playerPipLabel = "PiP"
    override val playerEpisodesButton = "Episodes"
    override val playerChannelsButton = "Channels"
    override val playerAudioSheetTitle = "Audio Tracks"
    override val playerSubtitlesSheetTitle = "Subtitles"
    override val playerDisableSubtitles = "Turn Off Subtitles"
    override val playerLocalFileLabel = "Local File"
    override val playerOpenSubtitleFile = "Load local subtitle file (.srt / .vtt)"
    override val playerQualitySheetTitle = "Video Quality"
    override val playerQualityAutoOption = "Auto"
    override val playerSwitchFallbackNote = "Falls back to the first playable stream if the selected one fails"
    override val playerAspectSheetTitle = "Aspect Ratio"
    override val playerAspectFit = "Fit"
    override val playerAspectFill = "Fill"
    override val playerAspectZoom = "Zoom"
    override val playerErrorTitle = "Playback Error"
    override val playerTryBackupLink = "Try Next Link"
    override val playerSwitchChannelError = "Failed to switch channel."
    override val playerNoEpisodeImdbError = "IMDb ID is unavailable for fetching episode streams."
    override val playerNoEpisodeStreamError = "No direct stream found for this episode."
    override val playerNoChannelStreamError = "No available live stream found for this channel."
    override val playerEpisodeFetchError = "Failed to load episode streams."
    override val drawerSeasonsAndEpisodes = "Seasons & Episodes"
    override val drawerAllSeasons = "All Seasons"
    override val drawerLoadingEpisodes = "Loading episodes..."
    override val drawerNoEpisodesInSeason = "No episodes in this season"
    override val drawerLiveChannelsTitle = "Live Channels"
    override val drawerChannelsSearchHint = "Search channels..."
    override val drawerLoadingChannels = "Loading channels..."
    override val drawerNoChannels = "No channels available"
    override val drawerLiveBadge = "LIVE"
    override val gestureBrightness = "Brightness"
    override val gestureVolume = "Volume"
    override val gestureMuted = "Muted"
    override val subtitleSettingsTitle = "Subtitle Settings"
    override val subtitlePreviewText = "Live Subtitle Preview — معاينة نص الترجمة"
    override val subtitleFontSizeTitle = "Font Size"
    override val subtitleColorTitle = "Text Color"
    override val subtitleBgTitle = "Background"
    override val subtitleSizeSmall = "Small"
    override val subtitleSizeMedium = "Medium"
    override val subtitleSizeLarge = "Large"
    override val subtitleColorWhite = "White"
    override val subtitleColorYellow = "Yellow"
    override val subtitleBgNone = "None"
    override val subtitleBgTranslucent = "Translucent"
    override val subtitleBgBlack = "Black"
    override val subtitlePreviewTag = "Aa"
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.AR }
val LocalAppStrings = staticCompositionLocalOf<AppStrings> { ArabicStrings }

@Composable
fun CinemaHubLocalizedRoot(
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val strings = AppStrings.forLanguage(language)
    CompositionLocalProvider(
        LocalAppLanguage provides language,
        LocalAppStrings provides strings,
        LocalLayoutDirection provides language.layoutDirection,
        content = content
    )
}

@Composable
@ReadOnlyComposable
fun directionalBackIcon(): ImageVector =
    if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        Icons.Filled.ArrowForward
    } else {
        Icons.Filled.ArrowBack
    }

@Composable
@ReadOnlyComposable
fun directionalChevronIcon(): ImageVector =
    if (LocalLayoutDirection.current == LayoutDirection.Rtl) {
        Icons.Filled.KeyboardArrowLeft
    } else {
        Icons.Filled.KeyboardArrowRight
    }
