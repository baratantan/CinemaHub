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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.cinemahub.app.data.network.stremio.LiveChannel
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.BackgroundTertiary
import com.cinemahub.app.ui.theme.ErrorColor
import com.cinemahub.app.ui.theme.GlassBorder
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary

private val LiveChannelCardShape = RoundedCornerShape(18.dp)
private val LiveChannelLogoShape = RoundedCornerShape(13.dp)
private val LiveChannelLogoBrush = Brush.radialGradient(
    colors = listOf(BackgroundTertiary, BackgroundPrimary)
)

@Composable
fun LiveChannelCard(
    channel: LiveChannel,
    isResolving: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFavorite: Boolean = false,
    onFavoriteClick: (() -> Unit)? = null
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val logoRequest = remember(context, channel.logoUrl) {
        if (channel.logoUrl.isBlank()) null
        else ImageRequest.Builder(context)
            .data(channel.logoUrl)
            .size(280, 190)
            .precision(Precision.INEXACT)
            .crossfade(true)
            .build()
    }
    Surface(
        modifier = modifier
            .clip(LiveChannelCardShape)
            .clickable(enabled = !isResolving, onClick = onClick)
            .testTag("live_channel_card_${channel.id}"),
        color = BackgroundSecondary,
        shape = LiveChannelCardShape,
        border = BorderStroke(1.dp, GlassBorder),
        tonalElevation = 4.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(LiveChannelLogoShape)
                        .background(LiveChannelLogoBrush),
                    contentAlignment = Alignment.Center
                ) {
                    if (logoRequest != null) {
                        AsyncImage(
                            model = logoRequest,
                            contentDescription = channel.name,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.LiveTv,
                            contentDescription = channel.name,
                            tint = AccentGold.copy(alpha = 0.85f),
                            modifier = Modifier.size(36.dp)
                        )
                    }

                    Surface(
                        color = PrimaryRed,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Text(
                                text = strings.liveNowBadge,
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    if (onFavoriteClick != null) {
                        Surface(
                            color = if (isFavorite) PrimaryRed.copy(alpha = 0.24f) else Color(0x9907080D),
                            shape = CircleShape,
                            border = BorderStroke(
                                0.75.dp,
                                if (isFavorite) PrimaryRed.copy(alpha = 0.75f) else GlassBorder
                            ),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                        ) {
                            IconButton(
                                onClick = onFavoriteClick,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("live_channel_favorite_${channel.id}")
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = if (isFavorite) {
                                        "${strings.removeFromFavorites}: ${channel.name}"
                                    } else {
                                        "${strings.addToFavorites}: ${channel.name}"
                                    },
                                    tint = if (isFavorite) PrimaryRed else Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        color = Color(0x9907080D),
                        shape = CircleShape,
                        border = BorderStroke(0.75.dp, GlassBorder),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "${strings.watchNow}: ${channel.name}",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                Text(
                    text = channel.name,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = AccentGold.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Text(
                            text = channel.addonName,
                            color = AccentGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    val firstGenre = channel.genres.firstOrNull()
                    if (!firstGenre.isNullOrBlank()) {
                        Text(
                            text = firstGenre,
                            color = TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (isResolving) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = PrimaryRed,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LiveChannelsHorizontalSection(
    channels: List<LiveChannel>,
    resolvingChannelId: String?,
    onChannelClick: (LiveChannel) -> Unit,
    onViewAllClick: () -> Unit
) {
    if (channels.isEmpty()) return
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.weight(1f)) {
                SectionHeader(title = strings.liveChannelsSectionTitle)
            }
            TextButton(onClick = onViewAllClick) {
                Text(
                    text = strings.formatViewAllWithCount(channels.size),
                    color = AccentGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        val rowChannels = remember(channels) { channels.take(20) }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = rowChannels,
                key = { "live_row_${it.addonBaseUrl}_${it.catalogType}_${it.id}" }
            ) { channel ->
                LiveChannelCard(
                    channel = channel,
                    isResolving = resolvingChannelId == "${channel.addonBaseUrl}:${channel.id}",
                    onClick = { onChannelClick(channel) },
                    modifier = Modifier.width(172.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
fun LazyListScope.liveChannelsTabItems(
    channels: List<LiveChannel>,
    genres: List<String>,
    selectedGenre: String?,
    searchQuery: String,
    supportsSearch: Boolean,
    hasTvAddons: Boolean,
    isLoading: Boolean,
    resolvingChannelId: String?,
    errorMessage: String?,
    onSearchChange: (String) -> Unit,
    onSelectGenre: (String?) -> Unit,
    onChannelClick: (LiveChannel) -> Unit,
    onRefreshClick: () -> Unit,
    onOpenAddonsManager: () -> Unit
) {
    item(key = "live_tab_header", contentType = "header") {
        val strings = LocalAppStrings.current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SectionHeader(
                title = strings.formatLiveChannelsHeaderCount(channels.size),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onRefreshClick) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = strings.refreshChannelsDesc,
                    tint = TextSecondary
                )
            }
        }
    }

    if (supportsSearch || channels.isNotEmpty() || searchQuery.isNotBlank()) {
        item(key = "live_tab_search", contentType = "search") {
            val strings = LocalAppStrings.current
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .testTag("live_channels_search_input"),
                placeholder = { Text(strings.liveTvSearchPlaceholder, color = TextSecondary, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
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
        }
    }

    if (genres.isNotEmpty()) {
        item(key = "live_tab_genres", contentType = "genres") {
            val strings = LocalAppStrings.current
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "live_genre_all") {
                    val allSelected = selectedGenre == null
                    FilterChip(
                        selected = allSelected,
                        onClick = { onSelectGenre(null) },
                        label = {
                            Text(
                                text = strings.all,
                                fontSize = 12.sp,
                                fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium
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
                        )
                    )
                }
                items(genres, key = { "live_genre_$it" }) { genre ->
                    val isSelected = selectedGenre == genre
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectGenre(if (isSelected) null else genre) },
                        label = {
                            Text(
                                text = genre,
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
                            selectedBorderColor = PrimaryRed.copy(alpha = 0.8f)
                        )
                    )
                }
            }
        }
    }

    if (isLoading) {
        item(key = "live_tab_loading", contentType = "loading") {
            Box(
                modifier = if (channels.isEmpty()) {
                    Modifier
                        .fillParentMaxSize()
                        .padding(24.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val strings = LocalAppStrings.current
                    CircularProgressIndicator(
                        color = PrimaryRed,
                        strokeWidth = 2.6.dp,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(strings.drawerLoadingChannels, color = TextSecondary, fontSize = 13.sp)
                }
            }
        }
    }

    if (errorMessage != null) {
        item(key = "live_tab_error", contentType = "error") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                color = ErrorColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.75.dp, ErrorColor.copy(alpha = 0.45f))
            ) {
                Text(
                    text = errorMessage,
                    color = ErrorColor,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }

    if (channels.isEmpty() && !isLoading) {
        item(key = "live_tab_empty", contentType = "empty") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                color = BackgroundSecondary,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                val strings = LocalAppStrings.current
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LiveTv,
                        contentDescription = null,
                        tint = AccentGold,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = if (!hasTvAddons) {
                            strings.liveTvNoAddonsTitle
                        } else {
                            strings.liveTvNoChannelsTitle
                        },
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (!hasTvAddons) {
                            strings.liveSectionEmptyNoAddons
                        } else {
                            strings.liveSectionEmptyFiltered
                        },
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onOpenAddonsManager,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("live_open_addons_button")
                    ) {
                        Icon(Icons.Filled.Extension, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.manageAddonsLabel, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    } else {
        val rowCount = (channels.size + 1) / 2
        items(
            count = rowCount,
            key = { rowIndex ->
                val first = channels[rowIndex * 2]
                val second = channels.getOrNull(rowIndex * 2 + 1)
                "live_pair_${first.addonBaseUrl}_${first.catalogType}_${first.id}_${second?.id.orEmpty()}"
            }
        ) { rowIndex ->
            val first = channels[rowIndex * 2]
            val second = channels.getOrNull(rowIndex * 2 + 1)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiveChannelCard(
                    channel = first,
                    isResolving = resolvingChannelId == "${first.addonBaseUrl}:${first.id}",
                    onClick = { onChannelClick(first) },
                    modifier = Modifier.weight(1f)
                )
                if (second != null) {
                    LiveChannelCard(
                        channel = second,
                        isResolving = resolvingChannelId == "${second.addonBaseUrl}:${second.id}",
                        onClick = { onChannelClick(second) },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
