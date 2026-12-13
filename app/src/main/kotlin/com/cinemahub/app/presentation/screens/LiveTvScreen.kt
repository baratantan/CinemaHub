package com.cinemahub.app.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.LiveChannel
import com.cinemahub.app.presentation.components.LiveTvGridChannelCard
import com.cinemahub.app.presentation.components.LiveTvHeader
import com.cinemahub.app.presentation.components.LiveTvSearchAndFilterBar
import com.cinemahub.app.presentation.viewmodel.LiveTvViewModel
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.ErrorColor
import com.cinemahub.app.ui.theme.GlassBorder
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary

@Composable
fun LiveTvScreen(
    viewModel: LiveTvViewModel = hiltViewModel(),
    onBackClick: () -> Unit = {},
    onOpenAddonsManager: () -> Unit = {},
    onOpenChannelStreams: (LiveChannel) -> Unit = {},
    onPlayLiveChannel: (LiveChannel, AddonStream, List<AddonStream>) -> Unit = { _, _, _ -> }
) {
    val strings = LocalAppStrings.current
    val channels by viewModel.filteredChannels.collectAsState()
    val totalChannelCount by viewModel.totalChannelCount.collectAsState()
    val genres by viewModel.availableGenres.collectAsState()
    val addons by viewModel.availableAddons.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedGenre by viewModel.selectedGenre.collectAsState()
    val selectedAddon by viewModel.selectedAddon.collectAsState()
    val hasTvAddons by viewModel.hasTvAddons.collectAsState()
    val favoriteKeys by viewModel.favoriteChannelKeys.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val resolvingChannelId by viewModel.resolvingChannelId.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    val handleBack: () -> Unit = {
        viewModel.cancelOngoingLoads()
        onBackClick()
    }
    BackHandler { handleBack() }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.cancelOngoingLoads()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "liveHeaderPulse")
    val liveDotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liveHeaderDotAlpha"
    )

    val liveTvBgBrush = remember {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF170B12), Color(0xFF0E121D), BackgroundPrimary)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(liveTvBgBrush)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            LiveTvHeader(
                channelCount = channels.size,
                addons = addons,
                isLoading = isLoading,
                liveDotAlpha = liveDotAlpha,
                onBackClick = handleBack,
                onRefreshClick = { viewModel.refresh(forceRefresh = true) },
                onOpenAddonsManager = onOpenAddonsManager
            )

            LiveTvSearchAndFilterBar(
                searchQuery = searchQuery,
                addons = addons,
                selectedAddon = selectedAddon,
                genres = genres,
                selectedGenre = selectedGenre,
                favoriteCount = favoriteKeys.size,
                shownCount = channels.size,
                totalCount = totalChannelCount,
                onSearchChange = viewModel::updateSearchQuery,
                onSelectAddon = viewModel::selectAddon,
                onSelectGenre = viewModel::selectGenre,
                onClearFilters = viewModel::clearFilters
            )

            Spacer(Modifier.height(6.dp))

            if (errorMessage != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    color = ErrorColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.75.dp, ErrorColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = ErrorColor,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            when {
                isLoading && channels.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = PrimaryRed, strokeWidth = 3.dp)
                            Text(
                                text = strings.drawerLoadingChannels,
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                channels.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier.widthIn(max = 420.dp),
                            color = BackgroundSecondary,
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val isFavoritesFilter = selectedGenre == LiveTvViewModel.FAVORITES_FILTER
                                Icon(
                                    imageVector = if (isFavoritesFilter) Icons.Filled.FavoriteBorder else Icons.Filled.LiveTv,
                                    contentDescription = null,
                                    tint = if (isFavoritesFilter) PrimaryRed else AccentGold,
                                    modifier = Modifier.size(46.dp)
                                )
                                Text(
                                    text = when {
                                        !hasTvAddons -> strings.liveTvNoAddonsTitle
                                        isFavoritesFilter -> strings.liveNoFavoritesTitle
                                        else -> strings.liveTvNoChannelsTitle
                                    },
                                    color = TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = when {
                                        !hasTvAddons -> strings.liveTvNoAddonsSubtitle
                                        isFavoritesFilter -> strings.liveNoFavoritesSubtitle
                                        else -> strings.liveTvNoChannelsSubtitle
                                    },
                                    color = TextSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                if (!hasTvAddons) {
                                    Button(
                                        onClick = onOpenAddonsManager,
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.testTag("live_tv_empty_addons_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.Extension,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            strings.openAddonsManager,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = viewModel::clearFilters,
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, GlassBorder),
                                        modifier = Modifier.testTag("live_tv_empty_reset_button")
                                    ) {
                                        Text(
                                            strings.liveSectionAllChannelsChip,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 160.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("live_tv_channels_grid"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = channels,
                            key = { "live_${it.addonBaseUrl}_${it.catalogType}_${it.id}" }
                        ) { channel ->
                            LiveTvGridChannelCard(
                                channel = channel,
                                isResolving = resolvingChannelId == "${channel.addonBaseUrl}:${channel.id}",
                                isFavorite = viewModel.channelKey(channel) in favoriteKeys,
                                liveDotAlpha = liveDotAlpha,
                                onOpenStreams = { onOpenChannelStreams(channel) },
                                onQuickPlay = { viewModel.playChannel(channel, onPlayLiveChannel) },
                                onFavoriteClick = { viewModel.toggleFavorite(channel) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        item(
                            key = "live_grid_bottom_spacer",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            Spacer(
                                Modifier
                                    .navigationBarsPadding()
                                    .height(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
