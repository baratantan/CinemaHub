package com.cinemahub.app.presentation.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.cinemahub.app.data.network.ImageUrlUtils
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.presentation.viewmodel.HomeSortOption
import com.cinemahub.app.presentation.viewmodel.HomeTypeFilter
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.localization.directionalBackIcon
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.GlassBorder
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary
import kotlinx.coroutines.flow.distinctUntilChanged
import java.util.Locale

val DEFAULT_GRID_CATEGORIES = listOf(
    "all",
    "action",
    "drama",
    "comedy",
    "thriller",
    "horror",
    "scifi",
    "adventure",
    "crime",
    "romance",
    "documentary",
    "family",
    "anime"
)

val ARABIC_GRID_CATEGORIES = listOf(
    "all",
    "drama",
    "comedy",
    "action",
    "thriller",
    "romance",
    "crime",
    "horror",
    "adventure",
    "family",
    "documentary"
)

val ANIME_GRID_CATEGORIES = listOf(
    "all",
    "action",
    "adventure",
    "comedy",
    "drama",
    "scifi",
    "thriller",
    "horror",
    "romance"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaGridScreenContent(
    title: String,
    subtitle: String,
    items: List<Movie>,
    favoriteKeys: Set<String>,
    selectedSort: HomeSortOption,
    selectedTypeFilter: HomeTypeFilter = HomeTypeFilter.ALL,
    showTypeFilter: Boolean = false,
    categories: List<String> = DEFAULT_GRID_CATEGORIES,
    selectedCategory: String = "all",
    showCategoryFilter: Boolean = true,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    errorMessage: String?,
    onBackClick: () -> Unit,
    onSelectSort: (HomeSortOption) -> Unit,
    onSelectTypeFilter: (HomeTypeFilter) -> Unit = {},
    onSelectCategory: (String) -> Unit = {},
    onMovieClick: (Movie) -> Unit,
    onFavoriteClick: (Movie) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onDisposeCancel: () -> Unit = {}
) {
    val gridState = rememberLazyGridState()
    val strings = LocalAppStrings.current
    val handleBack: () -> Unit = {
        onDisposeCancel()
        onBackClick()
    }
    BackHandler { handleBack() }

    DisposableEffect(Unit) {
        onDispose {
            onDisposeCancel()
        }
    }

    LaunchedEffect(selectedCategory, selectedSort, selectedTypeFilter) {
        if (gridState.firstVisibleItemIndex > 0) {
            gridState.scrollToItem(0)
        }
    }

    LaunchedEffect(gridState, items.size, hasMore, isLoading, isLoadingMore) {
        snapshotFlow {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible to info.totalItemsCount
        }
            .distinctUntilChanged()
            .collect { (lastVisible, totalCount) ->
                if (hasMore && !isLoading && !isLoadingMore && totalCount > 0 && lastVisible >= totalCount - 6) {
                    onLoadMore()
                }
            }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundPrimary)
    ) {

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
        // Cinematic Header with Directional Glass Back Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.5f),
                shape = CircleShape,
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f))
            ) {
                IconButton(
                    onClick = handleBack,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("grid_screen_back_button")
                ) {
                    Icon(
                        imageVector = directionalBackIcon(),
                        contentDescription = strings.back,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaLine = if (items.isNotEmpty()) {
                    strings.formatGridSubtitleCount(subtitle, items.size)
                } else {
                    subtitle
                }
                Text(
                    text = metaLine,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Quick Sort Bar (+ optional Type Filter)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = if (showCategoryFilter && categories.isNotEmpty()) 4.dp else 8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(HomeSortOption.values().toList(), key = { "sort_${it.name}" }) { sortOption ->
                val selected = selectedSort == sortOption
                FilterChip(
                    selected = selected,
                    onClick = { onSelectSort(sortOption) },
                    label = {
                        Text(
                            text = strings.sortOptionLabel(sortOption),
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PrimaryRed,
                        selectedLabelColor = Color.White,
                        containerColor = BackgroundSecondary,
                        labelColor = TextSecondary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        borderColor = GlassBorder,
                        selectedBorderColor = PrimaryRed
                    ),
                    modifier = Modifier.testTag("grid_sort_${sortOption.name}")
                )
            }

            if (showTypeFilter) {
                item(key = "type_divider") {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(20.dp)
                            .background(GlassBorder)
                    )
                }
                items(HomeTypeFilter.values().toList(), key = { "type_${it.name}" }) { typeOption ->
                    val selected = selectedTypeFilter == typeOption
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectTypeFilter(typeOption) },
                        label = {
                            Text(
                                text = strings.typeFilterLabel(typeOption),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentGold.copy(alpha = 0.22f),
                            selectedLabelColor = AccentGold,
                            containerColor = BackgroundSecondary,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = GlassBorder,
                            selectedBorderColor = AccentGold.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.testTag("grid_type_${typeOption.name}")
                    )
                }
            }
        }

        // Categories / Genres Filter Bar
        if (showCategoryFilter && categories.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(categories, key = { "grid_cat_$it" }) { categoryKey ->
                    val selected = selectedCategory.equals(categoryKey, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(categoryKey) },
                        label = {
                            Text(
                                text = strings.categoryLabel(categoryKey),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PrimaryRed.copy(alpha = 0.24f),
                            selectedLabelColor = Color.White,
                            containerColor = BackgroundSecondary,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            borderColor = GlassBorder,
                            selectedBorderColor = PrimaryRed
                        ),
                        modifier = Modifier.testTag("grid_category_$categoryKey")
                    )
                }
            }
        }

            when {
                isLoading && items.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = PrimaryRed, strokeWidth = 3.dp)
                    }
                }

                errorMessage != null && items.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = BackgroundSecondary,
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudOff,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Text(
                                    text = strings.gridLoadErrorHeading,
                                    color = TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = errorMessage,
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                                Button(
                                    onClick = onRetry,
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.retry, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 32.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(
                            items = items,
                            key = { "${it.type}_${it.id}" }
                        ) { movie ->
                            GridPosterCard(
                                movie = movie,
                                isFavorite = "${movie.type}:${movie.id}" in favoriteKeys,
                                onClick = { onMovieClick(movie) },
                                onFavoriteClick = { onFavoriteClick(movie) }
                            )
                        }

                        if (isLoadingMore) {
                            item(
                                key = "grid_loading_more",
                                span = { GridItemSpan(maxLineSpan) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 18.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        color = PrimaryRed,
                                        strokeWidth = 2.4.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = strings.loadingMoreText,
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        item(
                            key = "grid_bottom_spacer",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            Spacer(Modifier.navigationBarsPadding().height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

private val GridPosterShape = RoundedCornerShape(14.dp)
private val GridRatingBadgeShape = RoundedCornerShape(50)
private val GridPosterScrimBrush = Brush.verticalGradient(
    colorStops = arrayOf(
        0f to Color(0x33000000),
        0.5f to Color.Transparent,
        1f to Color(0xBF07080D)
    )
)

@Composable
private fun GridPosterCard(
    movie: Movie,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = 500f),
        label = "gridPosterScale"
    )
    val context = LocalContext.current
    val resolvedPosterUrl = remember(movie.posterUrl, movie.backdropUrl) {
        ImageUrlUtils.upgradePosterCardUrl(movie.posterUrl.ifBlank { movie.backdropUrl })
    }
    val imageRequest = remember(context, resolvedPosterUrl) {
        ImageRequest.Builder(context)
            .data(resolvedPosterUrl)
            .size(320, 480)
            .precision(Precision.INEXACT)
            .crossfade(true)
            .build()
    }
    val ratingText = remember(movie.rating) { String.format(Locale.US, "%.1f", movie.rating) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(
                interactionSource = interactions,
                indication = null,
                onClick = onClick
            )
            .testTag("grid_movie_card_${movie.type}_${movie.id}")
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.67f),
            shape = GridPosterShape,
            color = BackgroundSecondary,
            border = BorderStroke(0.75.dp, GlassBorder)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = movie.title,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(GridPosterShape),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(GridPosterScrimBrush)
                )

                if (movie.rating >= 1.0 && movie.rating < 9.95) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                        color = Color(0xB807080D),
                        shape = GridRatingBadgeShape,
                        border = BorderStroke(0.6.dp, AccentGold.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = AccentGold,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = ratingText,
                                color = AccentGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                val strings = LocalAppStrings.current
                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(32.dp)
                        .background(Color(0x6607080D), CircleShape)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavorite) strings.removeFromFavorites else strings.addToFavorites,
                        tint = if (isFavorite) PrimaryRed else Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        AutoDirectionalText(
            text = movie.title,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
        )
    }
}
