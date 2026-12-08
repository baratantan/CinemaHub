package com.cinemahub.app.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cinemahub.app.R
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.LiveChannel
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.domain.model.WatchHistory
import com.cinemahub.app.presentation.components.CinematicHeroCarousel
import com.cinemahub.app.presentation.components.ContinueWatchingSection
import com.cinemahub.app.presentation.components.LiveChannelsHorizontalSection
import com.cinemahub.app.presentation.components.MovieSection
import com.cinemahub.app.presentation.components.liveChannelsTabItems
import com.cinemahub.app.presentation.viewmodel.HomeSortOption
import com.cinemahub.app.presentation.viewmodel.HomeTypeFilter
import com.cinemahub.app.presentation.viewmodel.HomeViewModel
import com.cinemahub.app.presentation.viewmodel.WatchHistoryViewModel
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.BackgroundTertiary
import com.cinemahub.app.ui.theme.GlassBorder
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary

private val homeCategories = listOf(
    "all",
    "channels",
    "trending",
    "foreign_movies",
    "arabic_movies",
    "foreign_series",
    "arabic_series",
    "anime",
    "other"
)

private val otherSubCategories = listOf(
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
    "family"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    scrollToTopTrigger: Int = 0,
    viewModel: HomeViewModel = hiltViewModel(),
    watchHistoryViewModel: WatchHistoryViewModel = hiltViewModel(),
    onMovieClick: (Movie) -> Unit = {},
    onWatchNowClick: (Movie) -> Unit = onMovieClick,
    onContinueWatching: (WatchHistory) -> Unit = {},
    onPlayLiveChannel: (LiveChannel, AddonStream, List<AddonStream>) -> Unit = { _, _, _ -> },
    onOpenAddonsManager: () -> Unit = {},
    onOpenTrending: () -> Unit = {},
    onOpenMovies: () -> Unit = {},
    onOpenArabicMovies: () -> Unit = {},
    onOpenSeries: () -> Unit = {},
    onOpenArabicSeries: () -> Unit = {},
    onOpenAnime: () -> Unit = {},
    onOpenLiveTv: () -> Unit = {},
    onOpenCategory: (String) -> Unit = {},
    onOpenLiveChannelStreams: (LiveChannel) -> Unit = {}
) {
    val heroMovies by viewModel.heroMovies.collectAsState()
    val trendingMovies by viewModel.trendingMovies.collectAsState()
    val popularMovies by viewModel.popularMovies.collectAsState()
    val arabicMovies by viewModel.arabicMovies.collectAsState()
    val latestSeries by viewModel.latestSeries.collectAsState()
    val popularSeries by viewModel.popularSeries.collectAsState()
    val arabicSeries by viewModel.arabicSeries.collectAsState()
    val topRated by viewModel.topRated.collectAsState()
    val anime by viewModel.anime.collectAsState()
    val watchHistory by watchHistoryViewModel.watchHistory.collectAsState()
    val favoriteKeys by viewModel.favoriteKeys.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val displayedCategory by viewModel.displayedCategory.collectAsState()
    val selectedTypeFilter by viewModel.selectedTypeFilter.collectAsState()
    val selectedSortOption by viewModel.selectedSortOption.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isCategoryLoading by viewModel.isCategoryLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    val liveChannels by viewModel.liveChannels.collectAsState()
    val liveGenres by viewModel.liveGenres.collectAsState()
    val selectedLiveGenre by viewModel.selectedLiveGenre.collectAsState()
    val liveSearchQuery by viewModel.liveSearchQuery.collectAsState()
    val liveSupportsSearch by viewModel.liveSupportsSearch.collectAsState()
    val hasTvAddons by viewModel.hasTvAddons.collectAsState()
    val isLiveLoading by viewModel.isLiveLoading.collectAsState()
    val resolvingChannelId by viewModel.resolvingChannelId.collectAsState()
    val liveErrorMessage by viewModel.liveErrorMessage.collectAsState()

    val strings = LocalAppStrings.current
    val listState = rememberLazyListState()
    var showFilterSheet by remember { mutableStateOf(false) }
    var showOtherCategoriesSheet by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.cancelOngoingLoads()
        }
    }

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val continueItems = remember(watchHistory) {
        watchHistory.filter { it.progressInSeconds > 0 && it.videoUrl.isNotBlank() }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var draftType by remember(selectedTypeFilter) { mutableStateOf(selectedTypeFilter) }
        var draftSort by remember(selectedSortOption) { mutableStateOf(selectedSortOption) }

        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = BackgroundSecondary,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = strings.filterSheetTitle,
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(16.dp))

                Text(
                    text = strings.filterContentTypeTitle,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeTypeFilter.values().forEach { typeOption ->
                        val selected = draftType == typeOption
                        FilterChip(
                            selected = selected,
                            onClick = { draftType = typeOption },
                            label = {
                                Text(
                                    text = strings.typeFilterLabel(typeOption),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryRed,
                                selectedLabelColor = Color.White,
                                containerColor = BackgroundTertiary,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))

                Text(
                    text = strings.filterSortByTitle,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HomeSortOption.values().forEach { sortOption ->
                        val selected = draftSort == sortOption
                        FilterChip(
                            selected = selected,
                            onClick = { draftSort = sortOption },
                            label = {
                                Text(
                                    text = strings.sortOptionLabel(sortOption),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryRed,
                                selectedLabelColor = Color.White,
                                containerColor = BackgroundTertiary,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.resetFilters()
                            showFilterSheet = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        Text(strings.resetFilterButton, color = TextPrimary, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            viewModel.applyFilter(draftType, draftSort)
                            showFilterSheet = false
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("apply_filter_sheet_button"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                    ) {
                        Text(strings.applyFilterButton, color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showOtherCategoriesSheet) {
        val otherSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showOtherCategoriesSheet = false },
            sheetState = otherSheetState,
            containerColor = BackgroundSecondary,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = strings.otherCategoriesSheetTitle,
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    otherSubCategories.forEach { genreKey ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                showOtherCategoriesSheet = false
                                onOpenCategory(genreKey)
                            },
                            label = {
                                Text(
                                    text = strings.categoryLabel(genreKey),
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = BackgroundTertiary,
                                labelColor = TextPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                borderColor = GlassBorder
                            ),
                            modifier = Modifier.testTag("other_genre_chip_$genreKey")
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        showOtherCategoriesSheet = false
                        onOpenCategory("other")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("other_browse_all_button"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                ) {
                    Text(
                        text = strings.otherCategoriesBrowseAll,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    val hasActiveFilter = selectedTypeFilter != HomeTypeFilter.ALL ||
        selectedSortOption != HomeSortOption.MOST_POPULAR

    BackHandler(
        enabled = showFilterSheet || showOtherCategoriesSheet || selectedCategory != "all" || hasActiveFilter
    ) {
        when {
            showFilterSheet -> showFilterSheet = false
            showOtherCategoriesSheet -> showOtherCategoriesSheet = false
            hasActiveFilter -> viewModel.resetFilters()
            selectedCategory != "all" -> viewModel.selectCategory("all")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundPrimary)
    ) {
        if (isLoading && heroMovies.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PrimaryRed, strokeWidth = 3.dp)
            }
            FloatingTopBrandOverlay(
                hasActiveFilter = hasActiveFilter,
                onFilterClick = { showFilterSheet = true },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // 1. Top Hero Carousel (with floating brand bar & filter button)
                item(key = "hero_carousel", contentType = "hero") {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        CinematicHeroCarousel(
                            movies = heroMovies,
                            favoriteKeys = favoriteKeys,
                            onWatchNowClick = onWatchNowClick,
                            onToggleFavorite = viewModel::toggleFavorite
                        )
                        FloatingTopBrandOverlay(
                            hasActiveFilter = hasActiveFilter,
                            onFilterClick = { showFilterSheet = true },
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                }

                // 2. TMDB-connected Categories bar
                item(key = "categories_bar", contentType = "categories") {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 4.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(homeCategories, key = { "cat_$it" }) { category ->
                            val selected = selectedCategory == category
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    when (category) {
                                        "all" -> viewModel.selectCategory("all")
                                        "channels" -> onOpenLiveTv()
                                        "trending" -> onOpenTrending()
                                        "foreign_movies" -> onOpenMovies()
                                        "arabic_movies" -> onOpenArabicMovies()
                                        "foreign_series" -> onOpenSeries()
                                        "arabic_series" -> onOpenArabicSeries()
                                        "anime" -> onOpenAnime()
                                        "other" -> showOtherCategoriesSheet = true
                                        else -> onOpenCategory(category)
                                    }
                                },
                                label = {
                                    Text(
                                        text = strings.categoryLabel(category),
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
                                    selectedBorderColor = PrimaryRed.copy(alpha = 0.8f)
                                ),
                                modifier = Modifier.testTag("category_chip_$category")
                            )
                        }
                    }
                }

                if (isCategoryLoading) {
                    item(key = "category_loading", contentType = "loading") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = PrimaryRed,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.formatLoadingTitle(strings.categoryLabel(selectedCategory)),
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                if (selectedCategory == "channels" || selectedCategory == "قنوات") {
                    liveChannelsTabItems(
                        channels = liveChannels,
                        genres = liveGenres,
                        selectedGenre = selectedLiveGenre,
                        searchQuery = liveSearchQuery,
                        supportsSearch = liveSupportsSearch,
                        hasTvAddons = hasTvAddons,
                        isLoading = isLiveLoading,
                        resolvingChannelId = resolvingChannelId,
                        errorMessage = liveErrorMessage,
                        onSearchChange = viewModel::updateLiveSearchQuery,
                        onSelectGenre = viewModel::selectLiveGenre,
                        onChannelClick = { channel ->
                            viewModel.playLiveChannel(channel, onPlayLiveChannel)
                        },
                        onRefreshClick = { viewModel.refreshLiveChannels(forceRefresh = true) },
                        onOpenAddonsManager = onOpenAddonsManager
                    )
                } else {
                    if (errorMessage != null) {
                        item(key = "home_error_banner", contentType = "error") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 12.dp)
                                    .testTag("home_error_banner"),
                                color = BackgroundSecondary,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CloudOff,
                                            contentDescription = null,
                                            tint = PrimaryRed
                                        )
                                        Text(
                                            text = strings.homeLoadErrorTitle,
                                            color = TextPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = errorMessage.orEmpty(),
                                        color = TextSecondary,
                                        fontSize = 13.sp
                                    )
                                    Button(
                                        onClick = { viewModel.refreshMovies() },
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(strings.retry, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // 3. Continue Watching
                    if (continueItems.isNotEmpty()) {
                        item(key = "continue_watching", contentType = "continue_watching") {
                            ContinueWatchingSection(
                                items = continueItems,
                                onItemClick = onContinueWatching
                            )
                        }
                    }

                    // 4. Live TV Horizontal Section on Home (when TV addon channels are available)
                    if (displayedCategory == "all" && liveChannels.isNotEmpty()) {
                        item(key = "live_channels_row", contentType = "live_channels") {
                            LiveChannelsHorizontalSection(
                                channels = liveChannels,
                                resolvingChannelId = resolvingChannelId,
                                onChannelClick = onOpenLiveChannelStreams,
                                onViewAllClick = onOpenLiveTv
                            )
                        }
                    }

                    // 5. Catalog Sections (capped at 16 per horizontal row, with 'شاهد المزيد' / 'See More')
                    if (trendingMovies.isNotEmpty()) {
                        item(key = "section_trending_movies", contentType = "movie_section") {
                            val title = when (displayedCategory) {
                                "movies", "foreign_movies", "أفلام", "أفلام أجنبية" ->
                                    if (strings.isRtl) "أفلام رائجة هذا الأسبوع" else "Trending Movies This Week"
                                "all", "الكل" -> strings.sectionTrendingMovies
                                else -> if (strings.isRtl) "أفلام ${strings.categoryLabel(displayedCategory)}" else "${strings.categoryLabel(displayedCategory)} Movies"
                            }
                            val rowMovies = remember(trendingMovies) { trendingMovies.take(16) }
                            MovieSection(
                                title = title,
                                movies = rowMovies,
                                favoriteKeys = favoriteKeys,
                                onMovieClick = onMovieClick,
                                onFavoriteClick = viewModel::toggleFavorite,
                                onViewAllClick = onOpenTrending
                            )
                        }
                    }

                    if (popularMovies.isNotEmpty()) {
                        item(key = "section_popular_movies", contentType = "movie_section") {
                            val rowMovies = remember(popularMovies) { popularMovies.take(16) }
                            MovieSection(
                                title = strings.sectionForeignMovies,
                                movies = rowMovies,
                                favoriteKeys = favoriteKeys,
                                onMovieClick = onMovieClick,
                                onFavoriteClick = viewModel::toggleFavorite,
                                onViewAllClick = onOpenMovies
                            )
                        }
                    }

                    if (arabicMovies.isNotEmpty()) {
                        item(key = "section_arabic_movies", contentType = "movie_section") {
                            val rowMovies = remember(arabicMovies) { arabicMovies.take(16) }
                            MovieSection(
                                title = strings.sectionArabicMovies,
                                movies = rowMovies,
                                favoriteKeys = favoriteKeys,
                                onMovieClick = onMovieClick,
                                onFavoriteClick = viewModel::toggleFavorite,
                                onViewAllClick = onOpenArabicMovies
                            )
                        }
                    }

                    if (latestSeries.isNotEmpty()) {
                        item(key = "section_latest_series", contentType = "movie_section") {
                            val title = when (displayedCategory) {
                                "series", "foreign_series", "مسلسلات", "مسلسلات أجنبية" ->
                                    if (strings.isRtl) "مسلسلات رائجة هذا الأسبوع" else "Trending Series This Week"
                                "all", "الكل" -> strings.sectionLatestSeries
                                else -> if (strings.isRtl) "مسلسلات ${strings.categoryLabel(displayedCategory)}" else "${strings.categoryLabel(displayedCategory)} Series"
                            }
                            val rowMovies = remember(latestSeries) { latestSeries.take(16) }
                            MovieSection(
                                title = title,
                                movies = rowMovies,
                                favoriteKeys = favoriteKeys,
                                onMovieClick = onMovieClick,
                                onFavoriteClick = viewModel::toggleFavorite,
                                onViewAllClick = onOpenSeries
                            )
                        }
                    }

                    if (popularSeries.isNotEmpty()) {
                        item(key = "section_popular_series", contentType = "movie_section") {
                            val rowMovies = remember(popularSeries) { popularSeries.take(16) }
                            MovieSection(
                                title = strings.sectionForeignSeries,
                                movies = rowMovies,
                                favoriteKeys = favoriteKeys,
                                onMovieClick = onMovieClick,
                                onFavoriteClick = viewModel::toggleFavorite,
                                onViewAllClick = onOpenSeries
                            )
                        }
                    }

                    if (arabicSeries.isNotEmpty()) {
                        item(key = "section_arabic_series", contentType = "movie_section") {
                            val rowMovies = remember(arabicSeries) { arabicSeries.take(16) }
                            MovieSection(
                                title = strings.sectionArabicSeries,
                                movies = rowMovies,
                                favoriteKeys = favoriteKeys,
                                onMovieClick = onMovieClick,
                                onFavoriteClick = viewModel::toggleFavorite,
                                onViewAllClick = onOpenArabicSeries
                            )
                        }
                    }

                    if (topRated.isNotEmpty()) {
                        item(key = "section_top_rated", contentType = "movie_section") {
                            val title = when (displayedCategory) {
                                "movies", "foreign_movies", "أفلام", "أفلام أجنبية" ->
                                    if (strings.isRtl) "أفلام الأعلى تقييماً" else "Top Rated Movies"
                                "series", "foreign_series", "مسلسلات", "مسلسلات أجنبية" ->
                                    if (strings.isRtl) "مسلسلات الأعلى تقييماً" else "Top Rated Series"
                                else -> strings.sectionTopRated
                            }
                            val rowMovies = remember(topRated) { topRated.take(16) }
                            MovieSection(
                                title = title,
                                movies = rowMovies,
                                favoriteKeys = favoriteKeys,
                                onMovieClick = onMovieClick,
                                onFavoriteClick = viewModel::toggleFavorite,
                                onViewAllClick = onOpenTrending
                            )
                        }
                    }

                    if (anime.isNotEmpty()) {
                        item(key = "section_anime", contentType = "movie_section") {
                            val rowMovies = remember(anime) { anime.take(16) }
                            MovieSection(
                                title = strings.sectionAnime,
                                movies = rowMovies,
                                favoriteKeys = favoriteKeys,
                                onMovieClick = onMovieClick,
                                onFavoriteClick = viewModel::toggleFavorite,
                                onViewAllClick = onOpenAnime
                            )
                        }
                    }
                }

                item(key = "home_bottom_spacer", contentType = "spacer") {
                    Spacer(Modifier.navigationBarsPadding().height(28.dp))
                }
            }
        }
    }
}

private val BrandWordmarkBrush = Brush.linearGradient(
    colors = listOf(Color.White, AccentGold)
)
private val TopPillShape = RoundedCornerShape(50)

@Composable
private fun FloatingTopBrandOverlay(
    hasActiveFilter: Boolean,
    onFilterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            color = Color(0x9907080D),
            shape = TopPillShape,
            border = BorderStroke(0.75.dp, GlassBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.cinestream_icon_fg),
                    contentDescription = strings.splashLogoDescription,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Text(
                    text = strings.appName,
                    style = TextStyle(
                        brush = BrandWordmarkBrush,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
            }
        }

        Surface(
            color = if (hasActiveFilter) PrimaryRed.copy(alpha = 0.85f) else Color(0x9907080D),
            shape = CircleShape,
            border = BorderStroke(0.75.dp, if (hasActiveFilter) PrimaryRed else GlassBorder)
        ) {
            IconButton(
                onClick = onFilterClick,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("home_filter_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.FilterList,
                    contentDescription = strings.filterSheetTitle,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
