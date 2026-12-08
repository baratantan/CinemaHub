package com.cinemahub.app.presentation.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.runtime.remember
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.presentation.components.DEFAULT_GRID_CATEGORIES
import com.cinemahub.app.presentation.components.MediaGridScreenContent
import com.cinemahub.app.presentation.viewmodel.ExploreGridViewModel
import com.cinemahub.app.ui.localization.LocalAppStrings

@Composable
fun CategoryScreen(
    categoryName: String,
    viewModel: ExploreGridViewModel = hiltViewModel(),
    onBackClick: () -> Unit = {},
    onMovieClick: (Movie) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    LaunchedEffect(categoryName) {
        viewModel.initialize(mode = "category", categoryName = categoryName)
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
    val categories = remember(categoryName) {
        if (categoryName.equals("other", ignoreCase = true) || categoryName == "أخرى") {
            listOf("other") + DEFAULT_GRID_CATEGORIES
        } else {
            DEFAULT_GRID_CATEGORIES
        }
    }

    MediaGridScreenContent(
        title = strings.categoryLabel(selectedGenre.ifBlank { categoryName }),
        subtitle = strings.categorySubtitle,
        items = items,
        favoriteKeys = favoriteKeys,
        selectedSort = sortOption,
        selectedTypeFilter = typeFilter,
        showTypeFilter = true,
        categories = categories,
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
