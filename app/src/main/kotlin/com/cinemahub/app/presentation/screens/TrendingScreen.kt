package com.cinemahub.app.presentation.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.presentation.components.MediaGridScreenContent
import com.cinemahub.app.presentation.viewmodel.ExploreGridViewModel
import com.cinemahub.app.ui.localization.LocalAppStrings

@Composable
fun TrendingScreen(
    viewModel: ExploreGridViewModel = hiltViewModel(),
    onBackClick: () -> Unit = {},
    onMovieClick: (Movie) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    LaunchedEffect(Unit) {
        viewModel.initialize(mode = "trending")
    }

    val items by viewModel.items.collectAsState()
    val favoriteKeys by viewModel.favoriteKeys.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val typeFilter by viewModel.typeFilter.collectAsState()
    val selectedGenre by viewModel.selectedGenre.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isLoadingMore by viewModel.isLoadingMore.collectAsState()
    val hasMore by viewModel.hasMore.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    MediaGridScreenContent(
        title = strings.trendingScreenTitle,
        subtitle = strings.trendingSubtitle,
        items = items,
        favoriteKeys = favoriteKeys,
        selectedSort = sortOption,
        selectedTypeFilter = typeFilter,
        showTypeFilter = true,
        selectedCategory = selectedGenre,
        isLoading = isLoading,
        isLoadingMore = isLoadingMore,
        hasMore = hasMore,
        errorMessage = errorMessage,
        onBackClick = onBackClick,
        onSelectSort = viewModel::setSortOption,
        onSelectTypeFilter = viewModel::setTypeFilter,
        onSelectCategory = viewModel::setGenreFilter,
        onMovieClick = onMovieClick,
        onFavoriteClick = viewModel::toggleFavorite,
        onLoadMore = viewModel::loadNextPage,
        onRetry = viewModel::retry,
        onDisposeCancel = viewModel::cancelOngoingLoads
    )
}
