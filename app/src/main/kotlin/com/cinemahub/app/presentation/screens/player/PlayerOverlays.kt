package com.cinemahub.app.presentation.screens.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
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
import com.cinemahub.app.data.network.ImageUrlUtils
import com.cinemahub.app.data.network.stremio.EpisodeInfo
import com.cinemahub.app.data.network.stremio.LiveChannel
import com.cinemahub.app.data.network.stremio.SeasonInfo
import com.cinemahub.app.presentation.components.AutoDirectionalText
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

private val PlayerBackdropScrimBrush = Brush.verticalGradient(
    colorStops = arrayOf(
        0f to Color(0xBD07080D),
        0.5f to Color(0x9E07080D),
        1f to Color(0xEB07080D)
    )
)
private val DrawerChannelLogoBrush = Brush.radialGradient(
    listOf(BackgroundTertiary, BackgroundPrimary)
)

@Composable
fun PlayerLoadingBackdrop(
    visible: Boolean,
    title: String,
    posterUrl: String,
    backdropUrl: String,
    episodeLabel: String,
    isLiveMode: Boolean
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        val strings = LocalAppStrings.current
        val fullBgArt = backdropUrl.ifBlank { posterUrl }
        val centerCardArt = posterUrl.ifBlank { backdropUrl }

        val context = LocalContext.current
        val bgRequest = remember(context, fullBgArt) {
            if (fullBgArt.isBlank()) null
            else ImageRequest.Builder(context)
                .data(ImageUrlUtils.upgradeHeroImageUrl(fullBgArt))
                .size(1080, 1920)
                .precision(Precision.INEXACT)
                .crossfade(true)
                .build()
        }
        val centerRequest = remember(context, centerCardArt, isLiveMode) {
            if (centerCardArt.isBlank()) null
            else {
                val centerArtUrl = if (isLiveMode) centerCardArt else ImageUrlUtils.upgradePosterCardUrl(centerCardArt)
                ImageRequest.Builder(context)
                    .data(centerArtUrl)
                    .size(320, 440)
                    .precision(Precision.INEXACT)
                    .crossfade(true)
                    .build()
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundPrimary)
                .testTag("player_loading_backdrop")
        ) {
            if (bgRequest != null) {
                AsyncImage(
                    model = bgRequest,
                    contentDescription = title,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(20.dp),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PlayerBackdropScrimBrush)
            )

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (centerRequest != null) {
                    Surface(
                        modifier = Modifier.size(
                            width = if (isLiveMode) 112.dp else 102.dp,
                            height = if (isLiveMode) 112.dp else 148.dp
                        ),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xAA0C101B),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        AsyncImage(
                            model = centerRequest,
                            contentDescription = title,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (isLiveMode) 12.dp else 0.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = if (isLiveMode) ContentScale.Fit else ContentScale.Crop,
                            alignment = if (isLiveMode) Alignment.Center else Alignment.TopCenter
                        )
                    }
                }

                if (title.isNotBlank()) {
                    AutoDirectionalText(
                        text = title,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        alignLtrLeft = false
                    )
                }

                if (episodeLabel.isNotBlank()) {
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = episodeLabel,
                            color = AccentGold,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                CircularProgressIndicator(
                    color = PrimaryRed,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(34.dp)
                )

                Text(
                    text = if (isLiveMode) strings.liveTvLoadingStreams else strings.loading,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalAnimationApi::class)
@Composable
fun EpisodesPlayerDrawer(
    visible: Boolean,
    seasons: List<SeasonInfo>,
    selectedSeason: Int?,
    episodes: List<EpisodeInfo>,
    currentSeasonNumber: Int?,
    currentEpisodeNumber: Int?,
    seriesBackdropUrl: String = "",
    seriesPosterUrl: String = "",
    isLoadingEpisodes: Boolean,
    isSwitching: Boolean,
    switchError: String?,
    onSelectSeason: (Int) -> Unit,
    onSelectEpisode: (EpisodeInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val fallbackArtworkUrl = seriesBackdropUrl.trim().ifBlank { seriesPosterUrl.trim() }
    val drawerShape = if (strings.isRtl) {
        RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 22.dp, bottomEnd = 22.dp)
    } else {
        RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 0.dp, bottomEnd = 0.dp)
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            Surface(
                modifier = Modifier
                    .align(AbsoluteAlignment.CenterRight)
                    .animateEnterExit(
                        enter = slideInHorizontally(initialOffsetX = { it }),
                        exit = slideOutHorizontally(targetOffsetX = { it })
                    )
                    .fillMaxHeight()
                    .widthIn(max = 380.dp)
                    .fillMaxWidth(0.86f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("player_episodes_drawer"),
                color = Color(0xED0B0E19),
                shape = drawerShape,
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.drawerSeasonsAndEpisodes,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = strings.close, tint = Color.White)
                        }
                    }

                    if (seasons.isNotEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            items(seasons, key = { it.seasonNumber }) { season ->
                                val selected = selectedSeason == season.seasonNumber
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectSeason(season.seasonNumber) },
                                    label = {
                                        AutoDirectionalText(
                                            text = strings.formatSeasonNumberLabel(season.seasonNumber, season.name),
                                            color = if (selected) Color.White else TextSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            alignLtrLeft = false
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
                    }

                    if (isSwitching) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = PrimaryRed,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.streamsLoadingText,
                                color = AccentGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (!switchError.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            color = ErrorColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = switchError,
                                color = ErrorColor,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    when {
                        isLoadingEpisodes -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = PrimaryRed)
                            }
                        }

                        episodes.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.drawerNoEpisodesInSeason,
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }

                            else -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(episodes, key = { "${it.seasonNumber}_${it.episodeNumber}" }) { ep ->
                                        val isCurrent = currentSeasonNumber == ep.seasonNumber &&
                                            currentEpisodeNumber == ep.episodeNumber
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable(enabled = !isSwitching) { onSelectEpisode(ep) }
                                                .testTag("drawer_episode_s${ep.seasonNumber}_e${ep.episodeNumber}"),
                                            color = if (isCurrent) PrimaryRed.copy(alpha = 0.2f) else BackgroundSecondary,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(
                                                width = if (isCurrent) 1.dp else 0.7.dp,
                                                color = if (isCurrent) PrimaryRed else GlassBorder
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 96.dp, height = 58.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(BackgroundPrimary),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    val episodeThumbUrl = ep.stillUrl.trim().ifBlank { fallbackArtworkUrl }
                                                    if (episodeThumbUrl.isNotBlank()) {
                                                        val context = LocalContext.current
                                                        val epThumbRequest = remember(context, episodeThumbUrl) {
                                                            ImageRequest.Builder(context)
                                                                .data(ImageUrlUtils.upgradeThumbnailUrl(episodeThumbUrl))
                                                                .size(280, 170)
                                                                .precision(Precision.INEXACT)
                                                                .crossfade(true)
                                                                .build()
                                                        }
                                                        AsyncImage(
                                                            model = epThumbRequest,
                                                            contentDescription = ep.title.ifBlank { strings.formatEpisodeBadge(ep.episodeNumber) },
                                                            modifier = Modifier.fillMaxSize(),
                                                            contentScale = ContentScale.Crop,
                                                            alignment = Alignment.TopCenter
                                                        )
                                                    }
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = Color.Black.copy(alpha = 0.6f),
                                                        modifier = Modifier.size(26.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Filled.PlayArrow,
                                                                contentDescription = null,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                val hasDistinctTitle = !isDuplicateOrGenericEpisodeTitle(
                                                    title = ep.title,
                                                    episodeNumber = ep.episodeNumber
                                                )
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = strings.formatEpisodeBadge(ep.episodeNumber),
                                                            color = if (isCurrent) PrimaryRed else if (hasDistinctTitle) AccentGold else TextPrimary,
                                                            fontSize = if (hasDistinctTitle) 11.sp else 13.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        if (isCurrent) {
                                                            Text(
                                                                text = if (strings.isRtl) "• يعرض الآن" else "• Playing",
                                                                color = Color.White,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                    if (hasDistinctTitle) {
                                                        AutoDirectionalText(
                                                            text = ep.title.trim(),
                                                            color = TextPrimary,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ChannelsPlayerDrawer(
    visible: Boolean,
    channels: List<LiveChannel>,
    searchQuery: String,
    currentChannelId: String?,
    currentTitle: String,
    isLoadingChannels: Boolean,
    isSwitching: Boolean,
    switchError: String?,
    onSearchChange: (String) -> Unit,
    onSelectChannel: (LiveChannel) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val drawerShape = if (strings.isRtl) {
        RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 22.dp, bottomEnd = 22.dp)
    } else {
        RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp, topEnd = 0.dp, bottomEnd = 0.dp)
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            Surface(
                modifier = Modifier
                    .align(AbsoluteAlignment.CenterRight)
                    .animateEnterExit(
                        enter = slideInHorizontally(initialOffsetX = { it }),
                        exit = slideOutHorizontally(targetOffsetX = { it })
                    )
                    .fillMaxHeight()
                    .widthIn(max = 380.dp)
                    .fillMaxWidth(0.86f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("player_channels_drawer"),
                color = Color(0xED0B0E19),
                shape = drawerShape,
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.drawerLiveChannelsTitle,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Surface(
                                color = PrimaryRed,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = strings.drawerLiveBadge,
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = strings.close, tint = Color.White)
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        placeholder = {
                            Text(strings.drawerChannelsSearchHint, color = TextSecondary, fontSize = 12.sp)
                        },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Filled.Clear, contentDescription = strings.clearSearch, tint = TextSecondary, modifier = Modifier.size(18.dp))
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

                    if (isSwitching) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = PrimaryRed,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.liveTvLoadingStreams,
                                color = AccentGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    if (!switchError.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            color = ErrorColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = switchError,
                                color = ErrorColor,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    when {
                        isLoadingChannels && channels.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = PrimaryRed)
                            }
                        }

                        channels.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.drawerNoChannels,
                                    color = TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }

                            else -> {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(
                                        items = channels,
                                        key = { "drawer_ch_${it.addonBaseUrl}_${it.catalogType}_${it.id}" }
                                    ) { ch ->
                                        val isCurrent = (currentChannelId != null && ch.id == currentChannelId) ||
                                            ch.name.equals(currentTitle, ignoreCase = true)
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable(enabled = !isSwitching) { onSelectChannel(ch) }
                                                .testTag("drawer_channel_${ch.id}"),
                                            color = if (isCurrent) PrimaryRed.copy(alpha = 0.2f) else BackgroundSecondary,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(
                                                width = if (isCurrent) 1.dp else 0.7.dp,
                                                color = if (isCurrent) PrimaryRed else GlassBorder
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 58.dp, height = 42.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(DrawerChannelLogoBrush),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (ch.logoUrl.isNotBlank()) {
                                                        val context = LocalContext.current
                                                        val logoRequest = remember(context, ch.logoUrl) {
                                                            ImageRequest.Builder(context)
                                                                .data(ch.logoUrl)
                                                                .size(160, 120)
                                                                .precision(Precision.INEXACT)
                                                                .crossfade(true)
                                                                .build()
                                                        }
                                                        AsyncImage(
                                                            model = logoRequest,
                                                            contentDescription = ch.name,
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .padding(5.dp),
                                                            contentScale = ContentScale.Fit
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Filled.LiveTv,
                                                            contentDescription = ch.name,
                                                            tint = AccentGold,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                }

                                                Column(modifier = Modifier.weight(1f)) {
                                                    AutoDirectionalText(
                                                        text = ch.name,
                                                        color = Color.White,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = ch.addonName,
                                                            color = AccentGold,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (isCurrent) {
                                                            Text(
                                                                text = if (strings.isRtl) "• يعرض الآن" else "• Live Now",
                                                                color = PrimaryRed,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
}

private fun isDuplicateOrGenericEpisodeTitle(title: String, episodeNumber: Int): Boolean {
    val trimmed = title.trim().trimEnd(':', '-', '.', '•').trim()
    if (trimmed.isBlank()) return true
    val normalized = trimmed.replace(Regex("\\s+"), " ")
    if (normalized == episodeNumber.toString() || normalized == episodeNumber.toString().padStart(2, '0')) {
        return true
    }
    val genericPattern = Regex(
        "^(?:الحلقة|حلقة|episode|ep\\.?|e)\\s*0*$episodeNumber$",
        RegexOption.IGNORE_CASE
    )
    return genericPattern.matches(normalized)
}
