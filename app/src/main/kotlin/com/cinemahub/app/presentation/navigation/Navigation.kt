package com.cinemahub.app.presentation.navigation

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cinemahub.app.presentation.components.CinemaHubBottomNavigation
import com.cinemahub.app.presentation.screens.AddonsManagerScreen
import com.cinemahub.app.presentation.screens.AnimeScreen
import com.cinemahub.app.presentation.screens.ArabicMoviesScreen
import com.cinemahub.app.presentation.screens.ArabicSeriesScreen
import com.cinemahub.app.presentation.screens.CategoryScreen
import com.cinemahub.app.presentation.screens.FavoritesScreen
import com.cinemahub.app.presentation.screens.HomeScreen
import com.cinemahub.app.presentation.screens.LibraryScreen
import com.cinemahub.app.presentation.screens.LiveTvScreen
import com.cinemahub.app.presentation.screens.MovieDetailScreen
import com.cinemahub.app.presentation.screens.MoviesScreen
import com.cinemahub.app.presentation.screens.SearchScreen
import com.cinemahub.app.presentation.screens.SeriesScreen
import com.cinemahub.app.presentation.screens.SettingsScreen
import com.cinemahub.app.presentation.screens.StreamsScreen
import com.cinemahub.app.presentation.screens.TrendingScreen
import com.cinemahub.app.presentation.screens.WatchHistoryScreen
import com.cinemahub.app.presentation.screens.player.PlaybackPayload
import com.cinemahub.app.presentation.screens.player.PlaybackSessionCache
import com.cinemahub.app.presentation.screens.player.StreamsLaunchPayload
import com.cinemahub.app.presentation.screens.player.StreamsSessionCache
import com.cinemahub.app.presentation.screens.player.VideoPlayerScreen
import com.cinemahub.app.ui.theme.BackgroundPrimary

private object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val ADDONS_MANAGER = "addons_manager"
    const val LIBRARY = "library"
    const val FAVORITES = "favorites"
    const val WATCH_HISTORY = "watch_history"
    const val SETTINGS = "settings"
    const val TRENDING = "trending"
    const val MOVIES = "movies"
    const val ARABIC_MOVIES = "arabic_movies"
    const val SERIES = "series"
    const val ARABIC_SERIES = "arabic_series"
    const val ANIME = "anime"
    const val LIVE_TV = "live_tv"
    const val CATEGORY = "category/{categoryName}"
    const val MOVIE_DETAIL = "movie_detail/{movieId}?type={type}&focusStreams={focusStreams}"
    const val STREAMS = "streams/{sessionKey}"
    const val VIDEO_PLAYER = "video_player?url={url}&title={title}&movieId={movieId}&type={type}&poster={poster}"
}

private fun categoryRoute(categoryName: String) =
    "category/${Uri.encode(categoryName)}"

private fun detailRoute(id: String, type: String, focusStreams: Boolean = false) =
    "movie_detail/${Uri.encode(id)}?type=${Uri.encode(type)}&focusStreams=$focusStreams"

private fun streamsRoute(key: String) =
    "streams/${Uri.encode(key)}"

private fun playerRoute(url: String, title: String, id: String, type: String, poster: String = "") =
    "video_player?url=${Uri.encode(url)}&title=${Uri.encode(title)}&movieId=${Uri.encode(id)}&type=${Uri.encode(type)}&poster=${Uri.encode(poster)}"

private fun navigateBackSafely(
    navController: NavHostController,
    ownerEntry: NavBackStackEntry
) {
    if (navController.currentBackStackEntry?.id != ownerEntry.id) return
    if (!ownerEntry.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
    if (!navController.popBackStack()) {
        navController.navigate(Routes.HOME) {
            popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
            launchSingleTop = true
        }
    }
}

private fun NavHostController.navigateSingleTop(route: String) {
    if (currentBackStackEntry?.destination?.route == route) return
    navigate(route) {
        launchSingleTop = true
    }
}

@Composable
fun CinemaHubApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    var homeScrollToTopTick by remember { mutableIntStateOf(0) }

    val topLevelRoutes = remember {
        setOf(
            Routes.HOME,
            Routes.SEARCH,
            Routes.ADDONS_MANAGER,
            Routes.LIBRARY,
            Routes.FAVORITES,
            Routes.WATCH_HISTORY,
            Routes.SETTINGS
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundPrimary)
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            enterTransition = { fadeIn(animationSpec = tween(180)) },
            exitTransition = { fadeOut(animationSpec = tween(140)) },
            popEnterTransition = { fadeIn(animationSpec = tween(180)) },
            popExitTransition = { fadeOut(animationSpec = tween(140)) },
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    scrollToTopTrigger = homeScrollToTopTick,
                    onMovieClick = { movie ->
                        navController.navigate(detailRoute(movie.id, movie.type, focusStreams = false))
                    },
                    onWatchNowClick = { movie ->
                        navController.navigate(detailRoute(movie.id, movie.type, focusStreams = true))
                    },
                    onContinueWatching = { item ->
                        PlaybackSessionCache.put(
                            PlaybackPayload(
                                streamUrl = item.videoUrl,
                                magnetUri = item.videoUrl.takeIf { it.startsWith("magnet:", ignoreCase = true) },
                                backdropUrl = item.backdropUrl,
                                episodeLabel = item.episodeLabel
                            )
                        )
                        navController.navigate(
                            playerRoute(item.videoUrl, item.title, item.itemId, item.itemType, item.posterUrl)
                        )
                    },
                    onPlayLiveChannel = { channel, stream, allStreams ->
                        val url = stream.url.orEmpty()
                        PlaybackSessionCache.put(
                            PlaybackPayload(
                                streamUrl = url,
                                subtitles = stream.subtitles,
                                requestHeaders = stream.requestHeaders,
                                backdropUrl = channel.backdropUrl.ifBlank { channel.logoUrl },
                                episodeLabel = channel.addonName,
                                isLiveStream = true,
                                fallbackStreams = allStreams,
                                channelId = channel.id,
                                addonBaseUrl = stream.addonBaseUrl.ifBlank { channel.addonBaseUrl }
                            )
                        )
                        navController.navigate(
                            playerRoute(url, channel.name, channel.id, "tv", channel.logoUrl)
                        )
                    },
                    onOpenAddonsManager = {
                        navController.navigateSingleTop(Routes.ADDONS_MANAGER)
                    },
                    onOpenTrending = {
                        navController.navigateSingleTop(Routes.TRENDING)
                    },
                    onOpenMovies = {
                        navController.navigateSingleTop(Routes.MOVIES)
                    },
                    onOpenArabicMovies = {
                        navController.navigateSingleTop(Routes.ARABIC_MOVIES)
                    },
                    onOpenSeries = {
                        navController.navigateSingleTop(Routes.SERIES)
                    },
                    onOpenArabicSeries = {
                        navController.navigateSingleTop(Routes.ARABIC_SERIES)
                    },
                    onOpenAnime = {
                        navController.navigateSingleTop(Routes.ANIME)
                    },
                    onOpenLiveTv = {
                        navController.navigateSingleTop(Routes.LIVE_TV)
                    },
                    onOpenCategory = { categoryName ->
                        navController.navigate(categoryRoute(categoryName)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenLiveChannelStreams = { channel ->
                        val key = StreamsSessionCache.put(
                            StreamsLaunchPayload(
                                itemId = channel.id,
                                itemType = channel.catalogType.ifBlank { "tv" },
                                title = channel.name,
                                posterUrl = channel.logoUrl,
                                backdropUrl = channel.backdropUrl.ifBlank { channel.logoUrl },
                                liveChannel = channel,
                                addonBaseUrl = channel.addonBaseUrl
                            )
                        )
                        navController.navigate(streamsRoute(key)) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(Routes.TRENDING) { entry ->
                TrendingScreen(
                    onBackClick = { navigateBackSafely(navController, entry) },
                    onMovieClick = { movie ->
                        navController.navigate(detailRoute(movie.id, movie.type))
                    }
                )
            }
            composable(Routes.MOVIES) { entry ->
                MoviesScreen(
                    onBackClick = { navigateBackSafely(navController, entry) },
                    onMovieClick = { movie ->
                        navController.navigate(detailRoute(movie.id, movie.type))
                    }
                )
            }
            composable(Routes.ARABIC_MOVIES) { entry ->
                ArabicMoviesScreen(
                    onBackClick = { navigateBackSafely(navController, entry) },
                    onMovieClick = { movie ->
                        navController.navigate(detailRoute(movie.id, movie.type))
                    }
                )
            }
            composable(Routes.SERIES) { entry ->
                SeriesScreen(
                    onBackClick = { navigateBackSafely(navController, entry) },
                    onMovieClick = { movie ->
                        navController.navigate(detailRoute(movie.id, movie.type))
                    }
                )
            }
            composable(Routes.ARABIC_SERIES) { entry ->
                ArabicSeriesScreen(
                    onBackClick = { navigateBackSafely(navController, entry) },
                    onMovieClick = { movie ->
                        navController.navigate(detailRoute(movie.id, movie.type))
                    }
                )
            }
            composable(Routes.ANIME) { entry ->
                AnimeScreen(
                    onBackClick = { navigateBackSafely(navController, entry) },
                    onMovieClick = { movie ->
                        navController.navigate(detailRoute(movie.id, movie.type))
                    }
                )
            }
            composable(Routes.LIVE_TV) { entry ->
                LiveTvScreen(
                    onBackClick = { navigateBackSafely(navController, entry) },
                    onOpenAddonsManager = {
                        navController.navigateSingleTop(Routes.ADDONS_MANAGER)
                    },
                    onOpenChannelStreams = { channel ->
                        val key = StreamsSessionCache.put(
                            StreamsLaunchPayload(
                                itemId = channel.id,
                                itemType = channel.catalogType.ifBlank { "tv" },
                                title = channel.name,
                                posterUrl = channel.logoUrl,
                                backdropUrl = channel.backdropUrl.ifBlank { channel.logoUrl },
                                liveChannel = channel,
                                addonBaseUrl = channel.addonBaseUrl
                            )
                        )
                        navController.navigate(streamsRoute(key)) {
                            launchSingleTop = true
                        }
                    },
                    onPlayLiveChannel = { channel, stream, allStreams ->
                        val url = stream.url.orEmpty()
                        PlaybackSessionCache.put(
                            PlaybackPayload(
                                streamUrl = url,
                                subtitles = stream.subtitles,
                                requestHeaders = stream.requestHeaders,
                                backdropUrl = channel.backdropUrl.ifBlank { channel.logoUrl },
                                episodeLabel = channel.addonName,
                                isLiveStream = true,
                                fallbackStreams = allStreams,
                                channelId = channel.id,
                                addonBaseUrl = stream.addonBaseUrl.ifBlank { channel.addonBaseUrl }
                            )
                        )
                        navController.navigate(
                            playerRoute(url, channel.name, channel.id, "tv", channel.logoUrl)
                        )
                    }
                )
            }
            composable(
                Routes.CATEGORY,
                arguments = listOf(
                    navArgument("categoryName") { type = NavType.StringType }
                )
            ) { entry ->
                val categoryName = Uri.decode(entry.arguments?.getString("categoryName").orEmpty())
                CategoryScreen(
                    categoryName = categoryName,
                    onBackClick = { navigateBackSafely(navController, entry) },
                    onMovieClick = { movie ->
                        navController.navigate(detailRoute(movie.id, movie.type))
                    }
                )
            }
            composable(Routes.SEARCH) { entry ->
                SearchScreen(
                    onMovieClick = { navController.navigate(detailRoute(it.id, it.type)) },
                    onBackClick = { navigateBackSafely(navController, entry) }
                )
            }
            composable(Routes.ADDONS_MANAGER) { entry ->
                AddonsManagerScreen(
                    onBackClick = { navigateBackSafely(navController, entry) },
                    onPlayMagnet = { magnet ->
                        val displayName = Uri.parse(magnet).getQueryParameter("dn")
                            ?.takeIf(String::isNotBlank)
                            ?: "Torrent"
                        PlaybackSessionCache.put(
                            PlaybackPayload(
                                streamUrl = magnet,
                                magnetUri = magnet
                            )
                        )
                        navController.navigate(
                            playerRoute(
                                url = magnet,
                                title = displayName,
                                id = "torrent_${magnet.hashCode()}",
                                type = "movie"
                            )
                        )
                    }
                )
            }
            composable(Routes.LIBRARY) {
                LibraryScreen(
                    onOpenMovie = { id, type -> navController.navigate(detailRoute(id, type)) },
                    onContinueWatching = { item ->
                        if (item.videoUrl.isNotBlank()) {
                            PlaybackSessionCache.put(
                                PlaybackPayload(
                                    streamUrl = item.videoUrl,
                                    magnetUri = item.videoUrl.takeIf { it.startsWith("magnet:", ignoreCase = true) },
                                    backdropUrl = item.backdropUrl,
                                    episodeLabel = item.episodeLabel
                                )
                            )
                            navController.navigate(
                                playerRoute(item.videoUrl, item.title, item.itemId, item.itemType, item.posterUrl)
                            )
                        } else {
                            navController.navigate(detailRoute(item.itemId, item.itemType))
                        }
                    },
                    onOpenSettings = { navController.navigateSingleTop(Routes.SETTINGS) }
                )
            }
            composable(Routes.FAVORITES) {
                FavoritesScreen { id, type -> navController.navigate(detailRoute(id, type)) }
            }
            composable(Routes.WATCH_HISTORY) {
                WatchHistoryScreen { item ->
                    if (item.videoUrl.isNotBlank()) {
                        navController.navigate(
                            playerRoute(item.videoUrl, item.title, item.itemId, item.itemType, item.posterUrl)
                        )
                    } else {
                        navController.navigate(detailRoute(item.itemId, item.itemType))
                    }
                }
            }
            composable(Routes.SETTINGS) { entry ->
                SettingsScreen(
                    onOpenAddonsManager = { navController.navigateSingleTop(Routes.ADDONS_MANAGER) },
                    onBackClick = { navigateBackSafely(navController, entry) }
                )
            }
            composable(
                Routes.MOVIE_DETAIL,
                arguments = listOf(
                    navArgument("movieId") { type = NavType.StringType },
                    navArgument("type") { type = NavType.StringType; defaultValue = "movie" },
                    navArgument("focusStreams") { type = NavType.BoolType; defaultValue = false }
                )
            ) { entry ->
                val id = entry.arguments?.getString("movieId") ?: return@composable
                val type = entry.arguments?.getString("type") ?: "movie"
                val focusStreams = entry.arguments?.getBoolean("focusStreams") ?: false
                MovieDetailScreen(
                    movieId = id,
                    itemType = type,
                    focusStreams = focusStreams,
                    onBackClick = { navigateBackSafely(navController, entry) },
                    onOpenAddonsManager = { navController.navigateSingleTop(Routes.ADDONS_MANAGER) },
                    onOpenMovie = { rec ->
                        navController.navigate(detailRoute(rec.id, rec.type, focusStreams = false))
                    },
                    onOpenStreams = { payload ->
                        val key = StreamsSessionCache.put(payload)
                        navController.navigate(streamsRoute(key)) {
                            launchSingleTop = true
                        }
                    },
                    onPlayStream = { streamUrl, title, poster, backdrop, episodeLabel, subtitles, headers, magnetUri ->
                        PlaybackSessionCache.put(
                            PlaybackPayload(
                                streamUrl = streamUrl,
                                subtitles = subtitles,
                                requestHeaders = headers,
                                magnetUri = magnetUri,
                                backdropUrl = backdrop,
                                episodeLabel = episodeLabel
                            )
                        )
                        navController.navigate(playerRoute(streamUrl, title, id, type, poster))
                    }
                )
            }
            composable(
                Routes.STREAMS,
                arguments = listOf(
                    navArgument("sessionKey") { type = NavType.StringType }
                )
            ) { entry ->
                val sessionKey = Uri.decode(entry.arguments?.getString("sessionKey").orEmpty())
                val payload = remember(sessionKey) { StreamsSessionCache.get(sessionKey) }
                if (payload == null) {
                    LaunchedEffect(sessionKey) {
                        navigateBackSafely(navController, entry)
                    }
                    return@composable
                }
                StreamsScreen(
                    payload = payload,
                    onBackClick = { navigateBackSafely(navController, entry) },
                    onOpenAddonsManager = { navController.navigateSingleTop(Routes.ADDONS_MANAGER) },
                    onPlayStream = { stream, allPlayable, subs, resolvedImdb ->
                        val targetUrl = stream.url ?: stream.magnetUri ?: return@StreamsScreen
                        val playTitle = if (!payload.isLiveChannel &&
                            payload.seasonNumber != null &&
                            payload.episodeNumber != null
                        ) {
                            "${payload.title} • S${payload.seasonNumber.toString().padStart(2, '0')}E${payload.episodeNumber.toString().padStart(2, '0')}"
                        } else {
                            payload.title
                        }
                        val epLabel = if (payload.isLiveChannel) {
                            payload.liveChannel?.addonName.orEmpty()
                        } else {
                            payload.episodeLabel
                        }
                        val resolvedType = if (payload.isLiveChannel) "tv" else payload.itemType
                        PlaybackSessionCache.put(
                            PlaybackPayload(
                                streamUrl = targetUrl,
                                subtitles = subs,
                                requestHeaders = stream.requestHeaders,
                                magnetUri = stream.magnetUri,
                                backdropUrl = payload.backdropUrl.ifBlank { payload.posterUrl },
                                episodeLabel = epLabel,
                                isLiveStream = payload.isLiveChannel,
                                fallbackStreams = allPlayable,
                                imdbId = resolvedImdb,
                                seasonNumber = payload.seasonNumber,
                                episodeNumber = payload.episodeNumber,
                                channelId = payload.liveChannel?.id,
                                addonBaseUrl = stream.addonBaseUrl.ifBlank { payload.addonBaseUrl.orEmpty() }
                            )
                        )
                        navController.navigate(
                            playerRoute(
                                url = targetUrl,
                                title = playTitle,
                                id = payload.itemId,
                                type = resolvedType,
                                poster = payload.posterUrl
                            )
                        )
                    }
                )
            }
            composable(
                Routes.VIDEO_PLAYER,
                arguments = listOf(
                    navArgument("url") { type = NavType.StringType; defaultValue = "" },
                    navArgument("title") { type = NavType.StringType; defaultValue = "" },
                    navArgument("movieId") { type = NavType.StringType; defaultValue = "" },
                    navArgument("type") { type = NavType.StringType; defaultValue = "movie" },
                    navArgument("poster") { type = NavType.StringType; defaultValue = "" }
                )
            ) { entry ->
                val videoUrl = entry.arguments?.getString("url").orEmpty()
                val itemType = entry.arguments?.getString("type") ?: "movie"
                val payload = PlaybackSessionCache.get(videoUrl)
                VideoPlayerScreen(
                    videoUrl = videoUrl,
                    movieTitle = entry.arguments?.getString("title").orEmpty(),
                    movieId = entry.arguments?.getString("movieId").orEmpty(),
                    itemType = itemType,
                    posterUrl = entry.arguments?.getString("poster").orEmpty(),
                    initialSubtitles = payload?.subtitles.orEmpty(),
                    requestHeaders = payload?.requestHeaders.orEmpty(),
                    magnetUri = payload?.magnetUri,
                    backdropUrl = payload?.backdropUrl.orEmpty(),
                    episodeLabel = payload?.episodeLabel.orEmpty(),
                    isLiveStream = payload?.isLiveStream ?: itemType.equals("tv", ignoreCase = true),
                    fallbackStreams = payload?.fallbackStreams.orEmpty(),
                    imdbId = payload?.imdbId,
                    initialSeasonNumber = payload?.seasonNumber,
                    initialEpisodeNumber = payload?.episodeNumber,
                    initialChannelId = payload?.channelId,
                    onBackClick = { navigateBackSafely(navController, entry) }
                )
            }
        }

        if (currentRoute in topLevelRoutes) {
            CinemaHubBottomNavigation(
                currentRoute = currentRoute ?: Routes.HOME,
                onNavigate = { route ->
                    if (route == Routes.HOME) {
                        if (currentRoute == Routes.HOME) {
                            homeScrollToTopTick++
                        } else {
                            val returnedToHome = navController.popBackStack(Routes.HOME, inclusive = false)
                            if (!returnedToHome) {
                                navController.navigate(Routes.HOME) {
                                    popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                    } else {
                        navController.navigate(route) {
                            popUpTo(Routes.HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
