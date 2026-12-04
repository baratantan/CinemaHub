package com.cinemahub.app.presentation.navigation

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cinemahub.app.presentation.components.CinemaHubBottomNavigation
import com.cinemahub.app.presentation.screens.FavoritesScreen
import com.cinemahub.app.presentation.screens.HomeScreen
import com.cinemahub.app.presentation.screens.MovieDetailScreen
import com.cinemahub.app.presentation.screens.SearchScreen
import com.cinemahub.app.presentation.screens.SettingsScreen
import com.cinemahub.app.presentation.screens.WatchHistoryScreen
import com.cinemahub.app.presentation.screens.player.VideoPlayerScreen

private object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val FAVORITES = "favorites"
    const val WATCH_HISTORY = "watch_history"
    const val SETTINGS = "settings"
    const val MOVIE_DETAIL = "movie_detail/{movieId}?type={type}"
    const val VIDEO_PLAYER = "video_player?url={url}&title={title}&movieId={movieId}&type={type}&poster={poster}"
}

private fun detailRoute(id: String, type: String) =
    "movie_detail/${Uri.encode(id)}?type=${Uri.encode(type)}"

private fun playerRoute(url: String, title: String, id: String, type: String, poster: String = "") =
    "video_player?url=${Uri.encode(url)}&title=${Uri.encode(title)}&movieId=${Uri.encode(id)}&type=${Uri.encode(type)}&poster=${Uri.encode(poster)}"

@Composable
fun CinemaHubApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val topLevelRoutes = setOf(Routes.HOME, Routes.SEARCH, Routes.FAVORITES, Routes.WATCH_HISTORY, Routes.SETTINGS)

    Scaffold(bottomBar = {
        if (currentRoute in topLevelRoutes) {
            CinemaHubBottomNavigation(currentRoute ?: Routes.HOME) { route ->
                if (route == Routes.HOME) {
                    // Pop directly to Home when it is already on the stack; this avoids
                    // restoring a saved top-level state instead of showing the Home route.
                    val returnedToHome = navController.popBackStack(Routes.HOME, inclusive = false)
                    if (!returnedToHome) {
                        navController.navigate(Routes.HOME) {
                            popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                } else {
                    navController.navigate(route) {
                        popUpTo(Routes.HOME) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        }
    }) { padding ->
        NavHost(navController, startDestination = Routes.HOME, modifier = Modifier.padding(padding)) {
            composable(Routes.HOME) {
                HomeScreen(
                    onMovieClick = { movieId -> navController.navigate(detailRoute(movieId, "movie")) },
                    onContinueWatching = { item ->
                        navController.navigate(playerRoute(item.videoUrl, item.title, item.itemId, item.itemType, item.posterUrl))
                    },
                    onSearchClick = { navController.navigate(Routes.SEARCH) },
                    onSettingsClick = { navController.navigate(Routes.SETTINGS) }
                )
            }
            composable(Routes.SEARCH) {
                SearchScreen(onMovieClick = { navController.navigate(detailRoute(it.id, it.type)) })
            }
            composable(Routes.FAVORITES) {
                FavoritesScreen { id, type -> navController.navigate(detailRoute(id, type)) }
            }
            composable(Routes.WATCH_HISTORY) {
                WatchHistoryScreen { item ->
                    if (item.videoUrl.isNotBlank()) {
                        navController.navigate(playerRoute(item.videoUrl, item.title, item.itemId, item.itemType, item.posterUrl))
                    } else {
                        navController.navigate(detailRoute(item.itemId, item.itemType))
                    }
                }
            }
            composable(Routes.SETTINGS) { SettingsScreen() }
            composable(
                Routes.MOVIE_DETAIL,
                arguments = listOf(
                    navArgument("movieId") { type = NavType.StringType },
                    navArgument("type") { type = NavType.StringType; defaultValue = "movie" }
                )
            ) { entry ->
                val id = entry.arguments?.getString("movieId") ?: return@composable
                val type = entry.arguments?.getString("type") ?: "movie"
                MovieDetailScreen(
                    movieId = id,
                    itemType = type,
                    onBackClick = { navController.popBackStack() },
                    onPlayClick = { url, title -> navController.navigate(playerRoute(url, title, id, type)) }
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
                VideoPlayerScreen(
                    videoUrl = entry.arguments?.getString("url").orEmpty(),
                    movieTitle = entry.arguments?.getString("title").orEmpty(),
                    movieId = entry.arguments?.getString("movieId").orEmpty(),
                    itemType = entry.arguments?.getString("type") ?: "movie",
                    posterUrl = entry.arguments?.getString("poster").orEmpty(),
                    onBackClick = { navController.popBackStack() }
                )
            }
        }
    }
}
