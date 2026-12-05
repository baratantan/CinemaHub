package com.cinemahub.app.presentation.screens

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.LiveChannel
import com.cinemahub.app.presentation.components.LiveChannelCard
import com.cinemahub.app.presentation.viewmodel.LiveTvViewModel
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.localization.directionalBackIcon
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.ErrorColor
import com.cinemahub.app.ui.theme.GlassBorder
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF101320), BackgroundPrimary, BackgroundPrimary)
                )
            )
    ) {
        if (isLoading && channels.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = PrimaryRed)
                    Text(
                        text = strings.loading,
                        color = TextSecondary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

            Column(
                modifier = Modifier.fillMaxSize()
            ) {
            // Dedicated Broadcast Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.5f),
                        shape = CircleShape,
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("live_tv_back_button")
                        ) {
                            Icon(
                                imageVector = directionalBackIcon(),
                                contentDescription = strings.back,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.liveTvTitle,
                                color = TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Surface(
                                color = PrimaryRed,
                                shape = RoundedCornerShape(50)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .alpha(liveDotAlpha)
                                            .clip(CircleShape)
                                            .background(Color.White)
                                    )
                                    Text(
                                        text = strings.liveNowBadge,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (channels.isNotEmpty()) {
                                strings.formatLiveChannelsSummary(channels.size, addons.size.coerceAtLeast(1))
                            } else {
                                strings.liveTvBannerSubtitle
                            },
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = BackgroundSecondary,
                        shape = CircleShape,
                        border = BorderStroke(0.75.dp, GlassBorder)
                    ) {
                        IconButton(
                            onClick = { viewModel.refresh(forceRefresh = true) },
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("live_tv_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = strings.refreshChannelsDesc,
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        color = BackgroundSecondary,
                        shape = CircleShape,
                        border = BorderStroke(0.75.dp, GlassBorder)
                    ) {
                        IconButton(
                            onClick = onOpenAddonsManager,
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("live_tv_addons_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Extension,
                                contentDescription = strings.manageAddonsLabel,
                                tint = AccentGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Fast Search Input at Top
            OutlinedTextField(
                value = searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("live_tv_search_input"),
                placeholder = {
                    Text(
                        text = strings.liveTvSearchPlaceholder,
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = strings.clearSearch, tint = TextSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = BackgroundSecondary,
                    unfocusedContainerColor = BackgroundSecondary,
                    focusedBorderColor = PrimaryRed,
                    unfocusedBorderColor = GlassBorder,
                    cursorColor = PrimaryRed
                )
            )

            // Filter by Addon Source
            if (addons.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        val allAddonsSelected = selectedAddon == null
                        FilterChip(
                            selected = allAddonsSelected,
                            onClick = { viewModel.selectAddon(null) },
                            label = {
                                Text(
                                    text = strings.allAddonsChipLabel,
                                    fontSize = 12.sp,
                                    fontWeight = if (allAddonsSelected) FontWeight.Bold else FontWeight.Medium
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
                            )
                        )
                    }
                    items(addons, key = { "addon_$it" }) { addonName ->
                        val isSelected = selectedAddon == addonName
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.selectAddon(if (isSelected) null else addonName) },
                            label = {
                                Text(
                                    text = addonName,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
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
                            )
                        )
                    }
                }
            }

            // Filter by Package / Genre (with Favorites at the very start)
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 6.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "genre_favorites") {
                    val favoritesSelected = selectedGenre == LiveTvViewModel.FAVORITES_FILTER
                    FilterChip(
                        selected = favoritesSelected,
                        onClick = {
                            viewModel.selectGenre(
                                if (favoritesSelected) null else LiveTvViewModel.FAVORITES_FILTER
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (favoritesSelected) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = null,
                                tint = if (favoritesSelected) Color.White else PrimaryRed,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = strings.favorites,
                                fontSize = 12.sp,
                                fontWeight = if (favoritesSelected) FontWeight.Bold else FontWeight.Medium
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
                            borderColor = if (favoriteKeys.isNotEmpty()) PrimaryRed.copy(alpha = 0.45f) else GlassBorder,
                            selectedBorderColor = PrimaryRed
                        ),
                        modifier = Modifier.testTag("live_tv_favorites_chip")
                    )
                }
                item(key = "genre_all") {
                    val allGenresSelected = selectedGenre == null
                    FilterChip(
                        selected = allGenresSelected,
                        onClick = { viewModel.selectGenre(null) },
                        label = {
                            Text(
                                text = if (strings.isRtl) "كل الباقات" else "All Categories",
                                fontSize = 12.sp,
                                fontWeight = if (allGenresSelected) FontWeight.Bold else FontWeight.Medium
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
                        )
                    )
                }
                items(genres, key = { "genre_$it" }) { genre ->
                    val isSelected = selectedGenre == genre
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.selectGenre(if (isSelected) null else genre) },
                        label = {
                            Text(
                                text = strings.translateGenre(genre),
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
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
                        )
                    )
                }
            }

            if (errorMessage != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    color = ErrorColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.75.dp, ErrorColor.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        color = ErrorColor,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            when {
                isLoading && channels.isEmpty() -> Unit

                channels.isEmpty() -> {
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
                                        isFavoritesFilter -> if (strings.isRtl) "لا توجد قنوات مفضلة محفوظة" else "No favorite channels saved"
                                        else -> strings.liveTvNoChannelsTitle
                                    },
                                    color = TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when {
                                        !hasTvAddons -> strings.liveTvNoAddonsSubtitle
                                        isFavoritesFilter -> if (strings.isRtl) {
                                            "اضغط على أيقونة القلب في زاوية أي قناة لإضافتها إلى قائمة المفضلة للوصول السريع."
                                        } else {
                                            "Tap the heart icon on any channel card to save it to your favorites for quick access."
                                        }
                                        else -> strings.liveTvNoChannelsSubtitle
                                    },
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                                Spacer(Modifier.height(4.dp))
                                if (!hasTvAddons) {
                                    Button(
                                        onClick = onOpenAddonsManager,
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Icon(Icons.Filled.Extension, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(strings.openAddonsManager, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = viewModel::clearFilters,
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, GlassBorder)
                                    ) {
                                        Text(strings.liveSectionAllChannelsChip, color = TextPrimary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = channels,
                            key = { "live_${it.addonBaseUrl}_${it.catalogType}_${it.id}" }
                        ) { channel ->
                            LiveChannelCard(
                                channel = channel,
                                isResolving = resolvingChannelId == "${channel.addonBaseUrl}:${channel.id}",
                                onClick = { onOpenChannelStreams(channel) },
                                modifier = Modifier.fillMaxWidth(),
                                isFavorite = viewModel.channelKey(channel) in favoriteKeys,
                                onFavoriteClick = { viewModel.toggleFavorite(channel) }
                            )
                        }

                        item(
                            key = "live_grid_bottom_spacer",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            Spacer(Modifier.navigationBarsPadding().height(12.dp))
                        }
                    }
                }
            }
        }
    }
}
