package com.cinemahub.app.presentation.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.cinemahub.app.data.network.ImageUrlUtils
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.EpisodeInfo
import com.cinemahub.app.data.network.stremio.StremioSubtitle
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.presentation.components.AutoDirectionalText
import com.cinemahub.app.presentation.components.CastSection
import com.cinemahub.app.presentation.components.DetailsInfoTable
import com.cinemahub.app.presentation.components.RecommendationsSection
import com.cinemahub.app.presentation.components.SectionHeader
import com.cinemahub.app.presentation.components.TrailersSection
import com.cinemahub.app.presentation.screens.player.StreamsLaunchPayload
import com.cinemahub.app.presentation.viewmodel.MovieDetailViewModel
import com.cinemahub.app.ui.localization.LocalAppLanguage
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.localization.directionalBackIcon
import com.cinemahub.app.ui.theme.AccentBlue
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.ErrorColor
import com.cinemahub.app.ui.theme.GlassBorder
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary
import java.util.Locale

private val DetailBackdropScrimBrush = Brush.verticalGradient(
    colorStops = arrayOf(
        0f to Color(0x9907080D),
        0.45f to Color(0x2207080D),
        0.8f to Color(0xCC07080D),
        1f to BackgroundPrimary
    )
)
private val EpisodeThumbScrimBrush = Brush.verticalGradient(
    listOf(Color.Transparent, Color(0x9907080D))
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MovieDetailScreen(
    movieId: String,
    itemType: String = "movie",
    focusStreams: Boolean = false,
    viewModel: MovieDetailViewModel = hiltViewModel(),
    onBackClick: () -> Unit = {},
    onOpenAddonsManager: () -> Unit = {},
    onOpenMovie: (Movie) -> Unit = {},
    onOpenStreams: (StreamsLaunchPayload) -> Unit = {},
    onPlayStream: (
        streamUrl: String,
        title: String,
        posterUrl: String,
        backdropUrl: String,
        episodeLabel: String,
        subtitles: List<StremioSubtitle>,
        headers: Map<String, String>,
        magnetUri: String?
    ) -> Unit = { _, _, _, _, _, _, _, _ -> }
) {
    val language = LocalAppLanguage.current
    val strings = LocalAppStrings.current
    LaunchedEffect(movieId, itemType, language.code) { viewModel.loadMovie(movieId, itemType) }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.cancelOngoingLoads()
        }
    }

    val handleBack: () -> Unit = {
        viewModel.cancelOngoingLoads()
        onBackClick()
    }
    BackHandler { handleBack() }

    val context = LocalContext.current
    val listState = rememberLazyListState()
    var autoOpenedStreams by rememberSaveable(movieId, itemType) { mutableStateOf(false) }

    val isLoading by viewModel.isLoading.collectAsState()
    val isLoadingStreams by viewModel.isLoadingStreams.collectAsState()
    val isLoadingEpisodes by viewModel.isLoadingEpisodes.collectAsState()
    val movie by viewModel.movie.collectAsState()
    val imdbId by viewModel.imdbId.collectAsState()
    val isFavorite by viewModel.isFavorite.collectAsState()
    val favoriteKeys by viewModel.favoriteKeys.collectAsState()
    val seasons by viewModel.seasons.collectAsState()
    val selectedSeason by viewModel.selectedSeason.collectAsState()
    val episodes by viewModel.episodes.collectAsState()
    val selectedEpisode by viewModel.selectedEpisode.collectAsState()
    val cast by viewModel.cast.collectAsState()
    val trailers by viewModel.trailers.collectAsState()
    val recommendations by viewModel.recommendations.collectAsState()
    val releaseInfoFormatted by viewModel.releaseInfoFormatted.collectAsState()
    val statusLabel by viewModel.statusLabel.collectAsState()
    val originalLanguageLabel by viewModel.originalLanguageLabel.collectAsState()
    val seasonsCount by viewModel.seasonsCount.collectAsState()
    val episodesCount by viewModel.episodesCount.collectAsState()
    val allStreams by viewModel.allStreams.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()

    val isSeries = !itemType.equals("movie", ignoreCase = true)

    fun openStreamsFor(ep: EpisodeInfo? = selectedEpisode) {
        val currentMovie = movie ?: return
        val seasonNum = if (isSeries) (ep?.seasonNumber ?: selectedSeason ?: 1) else null
        val epNum = if (isSeries) (ep?.episodeNumber ?: 1) else null
        val epLabel = if (isSeries && seasonNum != null && epNum != null) "S$seasonNum E$epNum" else ""
        onOpenStreams(
            StreamsLaunchPayload(
                itemId = currentMovie.id,
                itemType = currentMovie.type.ifBlank { itemType },
                title = currentMovie.title,
                posterUrl = currentMovie.posterUrl,
                backdropUrl = ep?.stillUrl?.takeIf(String::isNotBlank)
                    ?: currentMovie.backdropUrl.ifBlank { currentMovie.posterUrl },
                imdbId = imdbId ?: currentMovie.imdbId,
                seasonNumber = seasonNum,
                episodeNumber = epNum,
                episodeLabel = epLabel
            )
        )
    }

    LaunchedEffect(focusStreams, movie?.id, imdbId, isLoading) {
        if (focusStreams && !autoOpenedStreams && movie != null && !isLoading) {
            autoOpenedStreams = true
            openStreamsFor(selectedEpisode)
        }
    }

    when {
        isLoading && movie == null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BackgroundPrimary)
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Start
                ) {
                    GlassCircleIconButton(
                        onClick = handleBack,
                        testTag = "detail_back_button"
                    ) {
                        Icon(
                            imageVector = directionalBackIcon(),
                            contentDescription = strings.back,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        movie != null -> {
            val currentMovie = movie!!
            val displayReleaseBadge = releaseInfoFormatted.ifBlank {
                currentMovie.releaseDate.take(4).takeIf { it.length == 4 && it.all(Char::isDigit) }.orEmpty()
            }
            val activeEp = selectedEpisode
            val primaryPlayLabel = if (isSeries) {
                val s = activeEp?.seasonNumber ?: selectedSeason ?: 1
                val e = activeEp?.episodeNumber ?: 1
                if (strings.isRtl) "تشغيل S$s E$e" else "Play S$s E$e"
            } else {
                strings.watchNow
            }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BackgroundPrimary),
                    contentPadding = PaddingValues(bottom = 40.dp)
                ) {
                    // 1. Cinematic Hero Backdrop with RTL Glass Top Bar
                    item(key = "detail_hero", contentType = "hero") {
                        val heroArtUrl = remember(currentMovie.backdropUrl, currentMovie.posterUrl) {
                            ImageUrlUtils.upgradeHeroImageUrl(
                                currentMovie.backdropUrl.ifBlank { currentMovie.posterUrl }
                            )
                        }
                        val heroRequest = remember(context, heroArtUrl) {
                            ImageRequest.Builder(context)
                                .data(heroArtUrl)
                                .size(1080, 720)
                                .precision(Precision.INEXACT)
                                .crossfade(true)
                                .build()
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                        ) {
                            AsyncImage(
                                model = heroRequest,
                                contentDescription = currentMovie.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter
                            )
                            Box(
                                Modifier
                                    .matchParentSize()
                                    .background(DetailBackdropScrimBrush)
                            )

                            // Top Bar: Back button at Top-Right (Start in RTL), + / Addons at Top-Left (End in RTL)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassCircleIconButton(
                                    onClick = handleBack,
                                    testTag = "detail_back_button"
                                ) {
                                    Icon(
                                        imageVector = directionalBackIcon(),
                                        contentDescription = strings.back,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    GlassCircleIconButton(
                                        onClick = onOpenAddonsManager,
                                        testTag = "detail_addons_button"
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Extension,
                                            contentDescription = strings.manageAddonsLabel,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    GlassCircleIconButton(
                                        onClick = viewModel::toggleFavorite,
                                        testTag = "detail_favorite_button"
                                    ) {
                                        Icon(
                                            imageVector = if (isFavorite) Icons.Filled.Check else Icons.Filled.Add,
                                            contentDescription = if (isFavorite) strings.savedToListDesc else strings.addToListDesc,
                                            tint = if (isFavorite) AccentGold else Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Title, Metadata Badges, Primary White Play CTA, & Overview
                    item(key = "detail_info_overview", contentType = "overview") {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            AutoDirectionalText(
                                text = currentMovie.title,
                                color = TextPrimary,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 32.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (displayReleaseBadge.isNotBlank()) {
                                    MetadataBadge(text = displayReleaseBadge)
                                }
                                if (currentMovie.rating >= 1.0 && currentMovie.rating < 9.95) {
                                    Surface(
                                        color = AccentGold.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(0.6.dp, AccentGold.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Star,
                                                contentDescription = null,
                                                tint = AccentGold,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = String.format(Locale.US, "%.1f", currentMovie.rating),
                                                color = AccentGold,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                if (currentMovie.runtimeMinutes > 0) {
                                    MetadataBadge(text = strings.formatDurationMinutes(currentMovie.runtimeMinutes))
                                }
                                if (!imdbId.isNullOrBlank()) {
                                    Surface(
                                        color = AccentBlue.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "IMDb: $imdbId",
                                            color = AccentBlue,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            style = TextStyle(textDirection = TextDirection.Ltr),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            if (currentMovie.genre.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = currentMovie.genre.joinToString(" • ") { strings.translateGenre(it) },
                                    color = TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Spacer(Modifier.height(18.dp))

                            // High-contrast White Primary Play Button (Color.Black bold text & icon)
                            Button(
                                onClick = { openStreamsFor(selectedEpisode) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("primary_watch_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color.Black
                                ),
                                shape = RoundedCornerShape(50),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.Black,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = primaryPlayLabel,
                                    color = Color.Black,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }

                            // Subtle live stream availability indicator below button
                            if (isLoadingStreams) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        color = PrimaryRed,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.streamsLoadingText,
                                        color = TextSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            } else if (allStreams.isNotEmpty()) {
                                Text(
                                    text = if (strings.isRtl) {
                                        "متوفر ${allStreams.size} مصدر بث • اضغط للمشاهدة أو تغيير الجودة"
                                    } else {
                                        "${allStreams.size} stream source(s) available • Tap to watch or change quality"
                                    },
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .padding(top = 8.dp)
                                )
                            }

                            if (currentMovie.description.isNotBlank()) {
                                Spacer(Modifier.height(18.dp))
                                Divider(color = GlassBorder, thickness = 0.7.dp)
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = strings.storyOverviewTitle,
                                    color = TextPrimary,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(Modifier.height(8.dp))
                                AutoDirectionalText(
                                    text = currentMovie.description,
                                    color = TextSecondary,
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // 3. Seasons & Episodes Section (Series & Anime)
                    if (isSeries && seasons.isNotEmpty()) {
                        item(key = "detail_seasons_episodes", contentType = "seasons") {
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(top = 20.dp)
                            ) {
                                SectionHeader(title = strings.drawerSeasonsAndEpisodes)
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(seasons, key = { it.seasonNumber }) { season ->
                                        val selected = selectedSeason == season.seasonNumber
                                        FilterChip(
                                            selected = selected,
                                            onClick = { viewModel.selectSeason(season.seasonNumber) },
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

                                if (isLoadingEpisodes) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(20.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = PrimaryRed,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                } else if (episodes.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 20.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        items(episodes, key = { "${it.seasonNumber}_${it.episodeNumber}" }) { ep ->
                                            EpisodeCard(
                                                episode = ep,
                                                selected = selectedEpisode?.episodeNumber == ep.episodeNumber &&
                                                    selectedEpisode?.seasonNumber == ep.seasonNumber,
                                                onClick = {
                                                    viewModel.selectEpisode(ep)
                                                    openStreamsFor(ep)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Unified Cast Section (Movies, Series, Anime)
                    if (cast.isNotEmpty()) {
                        item(key = "detail_cast", contentType = "cast") {
                            CastSection(cast = cast)
                        }
                    }

                    // 5. Unified Trailers Section (Movies, Series, Anime)
                    if (trailers.isNotEmpty()) {
                        item(key = "detail_trailers", contentType = "trailers") {
                            TrailersSection(
                                trailers = trailers,
                                onTrailerClick = { trailer ->
                                    openYoutubeTrailer(context, trailer.youtubeUrl, strings.streamsNoExternalApp)
                                }
                            )
                        }
                    }

                    // 6. Unified Details Info Table
                    item(key = "detail_info_table", contentType = "info_table") {
                        DetailsInfoTable(
                            mediaType = currentMovie.type,
                            releaseInfo = displayReleaseBadge,
                            statusLabel = statusLabel,
                            originalLanguageLabel = originalLanguageLabel,
                            runtimeMinutes = currentMovie.runtimeMinutes,
                            seasonsCount = seasonsCount,
                            episodesCount = episodesCount,
                            genres = currentMovie.genre,
                            imdbId = imdbId
                        )
                    }

                    // 7. Unified Similar / Recommendations Section
                    if (recommendations.isNotEmpty()) {
                        item(key = "detail_recommendations", contentType = "recommendations") {
                            RecommendationsSection(
                                recommendations = recommendations,
                                favoriteKeys = favoriteKeys,
                                onMovieClick = onOpenMovie,
                                onFavoriteClick = viewModel::toggleFavoriteFor
                            )
                        }
                    }

                    item(key = "detail_bottom_spacer", contentType = "spacer") {
                        Spacer(Modifier.navigationBarsPadding().height(12.dp))
                    }
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BackgroundPrimary)
                ) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = errorMessage ?: strings.detailsLoadError,
                            color = if (errorMessage != null) ErrorColor else TextSecondary
                        )
                        TextButton(onClick = viewModel::retryLoad) {
                            Text(strings.retry, color = PrimaryRed, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        GlassCircleIconButton(
                            onClick = handleBack,
                            testTag = "detail_back_button"
                        ) {
                            Icon(
                                imageVector = directionalBackIcon(),
                                contentDescription = strings.back,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
}

@Composable
private fun GlassCircleIconButton(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = Color.Black.copy(alpha = 0.5f),
        shape = CircleShape,
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f))
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(44.dp)
                .testTag(testTag)
        ) {
            content()
        }
    }
}

@Composable
private fun MetadataBadge(text: String) {
    Surface(
        color = BackgroundSecondary,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.6.dp, GlassBorder)
    ) {
        val containsArabic = text.any { it in '\u0600'..'\u06FF' }
        Text(
            text = text,
            color = TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            style = TextStyle(textDirection = if (containsArabic) TextDirection.Rtl else TextDirection.Ltr),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EpisodeCard(
    episode: EpisodeInfo,
    selected: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier
            .width(214.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("episode_card_s${episode.seasonNumber}_e${episode.episodeNumber}"),
        color = if (selected) PrimaryRed.copy(alpha = 0.18f) else BackgroundSecondary,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (selected) 1.dp else 0.75.dp,
            color = if (selected) PrimaryRed.copy(alpha = 0.75f) else GlassBorder
        )
    ) {
        Column(Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BackgroundPrimary)
            ) {
                if (episode.stillUrl.isNotBlank()) {
                    val epContext = LocalContext.current
                    val stillUrl = remember(episode.stillUrl) {
                        ImageUrlUtils.upgradeThumbnailUrl(episode.stillUrl)
                    }
                    val stillRequest = remember(epContext, stillUrl) {
                        ImageRequest.Builder(epContext)
                            .data(stillUrl)
                            .size(440, 240)
                            .precision(Precision.INEXACT)
                            .crossfade(true)
                            .build()
                    }
                    AsyncImage(
                        model = stillRequest,
                        contentDescription = episode.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter
                    )
                }
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(EpisodeThumbScrimBrush)
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(34.dp),
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.58f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.4f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = strings.playEpisode,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                    color = Color.Black.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = strings.formatEpisodeBadge(episode.episodeNumber),
                        color = if (selected) PrimaryRed else AccentGold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            AutoDirectionalText(
                text = episode.title,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            if (episode.overview.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                AutoDirectionalText(
                    text = episode.overview,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun openYoutubeTrailer(context: Context, youtubeUrl: String, fallbackError: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(youtubeUrl)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, fallbackError, Toast.LENGTH_SHORT).show()
    }
}
