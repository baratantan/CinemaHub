package com.cinemahub.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.cinemahub.app.data.network.stremio.LiveChannel
import com.cinemahub.app.presentation.viewmodel.LiveTvViewModel
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.localization.directionalBackIcon
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.BackgroundTertiary
import com.cinemahub.app.ui.theme.GlassBorder
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary

private val GridCardShape = RoundedCornerShape(20.dp)
private val LogoStageShape = RoundedCornerShape(14.dp)
private val GridCardGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF171B29), Color(0xFF0F121C))
)
private val LogoStageBrush = Brush.radialGradient(
    colors = listOf(Color(0xFF23293D), Color(0xFF0B0E17))
)

@Composable
fun LiveTvHeader(
    channelCount: Int,
    addons: List<String>,
    isLoading: Boolean,
    liveDotAlpha: Float,
    onBackClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onOpenAddonsManager: () -> Unit
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = BackgroundSecondary.copy(alpha = 0.85f),
            shape = CircleShape,
            border = BorderStroke(0.75.dp, GlassBorder)
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("live_tv_back_button")
            ) {
                Icon(
                    imageVector = directionalBackIcon(),
                    contentDescription = strings.back,
                    tint = TextPrimary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = strings.liveTvTitle,
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Surface(
                    color = PrimaryRed,
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                            fontWeight = FontWeight.ExtraBold,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (channelCount > 0) {
                        strings.formatLiveChannelsSummary(channelCount, addons.size.coerceAtLeast(1))
                    } else {
                        strings.liveTvBannerSubtitle
                    },
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (addons.size == 1) {
                    Surface(
                        color = AccentGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.5.dp, AccentGold.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = addons.first(),
                            color = AccentGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = BackgroundSecondary,
                shape = CircleShape,
                border = BorderStroke(0.75.dp, GlassBorder)
            ) {
                IconButton(
                    onClick = onRefreshClick,
                    enabled = !isLoading,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("live_tv_refresh_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = PrimaryRed,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = strings.refreshChannelsDesc,
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Surface(
                color = BackgroundSecondary,
                shape = CircleShape,
                border = BorderStroke(0.75.dp, AccentGold.copy(alpha = 0.35f))
            ) {
                IconButton(
                    onClick = onOpenAddonsManager,
                    modifier = Modifier
                        .size(48.dp)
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveTvSearchAndFilterBar(
    searchQuery: String,
    addons: List<String>,
    selectedAddon: String?,
    genres: List<String>,
    selectedGenre: String?,
    favoriteCount: Int,
    shownCount: Int,
    totalCount: Int,
    onSearchChange: (String) -> Unit,
    onSelectAddon: (String?) -> Unit,
    onSelectGenre: (String?) -> Unit,
    onClearFilters: () -> Unit
) {
    val strings = LocalAppStrings.current
    val hasActiveFilter = searchQuery.isNotBlank() || selectedGenre != null || selectedAddon != null

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("live_tv_search_input"),
            placeholder = {
                Text(
                    text = strings.liveTvSearchPlaceholder,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.Filled.Clear,
                            contentDescription = strings.clearSearch,
                            tint = TextSecondary
                        )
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

        if (addons.size > 1) {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "addon_all") {
                    val allAddonsSelected = selectedAddon == null
                    FilterChip(
                        selected = allAddonsSelected,
                        onClick = { onSelectAddon(null) },
                        label = {
                            Text(
                                text = strings.allAddonsChipLabel,
                                fontSize = 12.sp,
                                fontWeight = if (allAddonsSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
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
                        onClick = { onSelectAddon(if (isSelected) null else addonName) },
                        label = {
                            Text(
                                text = addonName,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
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

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "genre_favorites") {
                val favoritesSelected = selectedGenre == LiveTvViewModel.FAVORITES_FILTER
                FilterChip(
                    selected = favoritesSelected,
                    onClick = {
                        onSelectGenre(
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
                            text = strings.formatFavoritesCountLabel(favoriteCount),
                            fontSize = 12.sp,
                            fontWeight = if (favoritesSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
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
                        borderColor = if (favoriteCount > 0) PrimaryRed.copy(alpha = 0.45f) else GlassBorder,
                        selectedBorderColor = PrimaryRed
                    ),
                    modifier = Modifier.testTag("live_tv_favorites_chip")
                )
            }
            item(key = "genre_all") {
                val allGenresSelected = selectedGenre == null
                FilterChip(
                    selected = allGenresSelected,
                    onClick = { onSelectGenre(null) },
                    label = {
                        Text(
                            text = strings.liveAllCategoriesLabel,
                            fontSize = 12.sp,
                            fontWeight = if (allGenresSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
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
                    onClick = { onSelectGenre(if (isSelected) null else genre) },
                    label = {
                        Text(
                            text = strings.translateGenre(genre),
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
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

        if (hasActiveFilter && totalCount > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.formatLiveFilteredCount(shownCount, totalCount),
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    color = BackgroundSecondary,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.75.dp, GlassBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onClearFilters)
                        .testTag("live_tv_clear_filters_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = null,
                            tint = AccentGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = strings.clearFilters,
                            color = AccentGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiveTvGridChannelCard(
    channel: LiveChannel,
    isResolving: Boolean,
    isFavorite: Boolean,
    liveDotAlpha: Float,
    onOpenStreams: () -> Unit,
    onQuickPlay: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val logoRequest = remember(context, channel.logoUrl) {
        if (channel.logoUrl.isBlank()) null
        else ImageRequest.Builder(context)
            .data(channel.logoUrl)
            .size(300, 180)
            .precision(Precision.INEXACT)
            .crossfade(true)
            .build()
    }

    val footerLabel = remember(channel.genres, channel.addonName, strings) {
        channel.genres.firstOrNull()?.takeIf { it.isNotBlank() }?.let { strings.translateGenre(it) }
            ?: channel.addonName.ifBlank { strings.liveChannelTypeLabel }
    }

    Surface(
        modifier = modifier
            .height(240.dp)
            .clip(GridCardShape)
            .clickable(enabled = !isResolving, onClick = onOpenStreams)
            .testTag("live_channel_card_${channel.id}"),
        color = BackgroundSecondary,
        shape = GridCardShape,
        border = BorderStroke(
            width = 1.dp,
            color = if (isFavorite) PrimaryRed.copy(alpha = 0.5f) else GlassBorder
        ),
        tonalElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(GridCardGradient)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Top Bar: Live status pill + Favorite toggle (48dp touch target, never overlaps logo)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(start = 10.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = PrimaryRed.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.75.dp, PrimaryRed.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .alpha(liveDotAlpha)
                                    .clip(CircleShape)
                                    .background(PrimaryRed)
                            )
                            Text(
                                text = strings.liveNowBadge,
                                color = Color.White,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    IconButton(
                        onClick = onFavoriteClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("live_channel_favorite_${channel.id}")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = if (isFavorite) {
                                "${strings.removeFromFavorites}: ${channel.name}"
                            } else {
                                "${strings.addToFavorites}: ${channel.name}"
                            },
                            tint = if (isFavorite) PrimaryRed else TextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // Studio Logo Stage: clean, centered, zero overlays
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                        .padding(horizontal = 10.dp),
                    shape = LogoStageShape,
                    color = Color.Transparent,
                    border = BorderStroke(0.75.dp, GlassBorder.copy(alpha = 0.45f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(LogoStageBrush)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (logoRequest != null) {
                            AsyncImage(
                                model = logoRequest,
                                contentDescription = channel.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.LiveTv,
                                contentDescription = channel.name,
                                tint = AccentGold.copy(alpha = 0.85f),
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Channel Title: locked 2-line height for strict row symmetry
                Text(
                    text = channel.name,
                    color = TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 18.sp,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .padding(horizontal = 10.dp)
                )

                Spacer(Modifier.weight(1f))

                // Footer Bar: Category tag + 1-tap Quick Play button (48dp touch target)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(start = 10.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = BackgroundTertiary.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.5.dp, GlassBorder.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = footerLabel,
                            color = TextSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isResolving, onClick = onQuickPlay)
                            .testTag("live_channel_play_${channel.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = PrimaryRed,
                            shape = CircleShape,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "${strings.liveQuickPlayLabel}: ${channel.name}",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isResolving) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            color = PrimaryRed,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = strings.liveTvLoadingStreams,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
