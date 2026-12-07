package com.cinemahub.app.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.cinemahub.app.data.network.ImageUrlUtils
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.SuccessColor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import java.util.Locale

private val HERO_YEAR_REGEX = Regex("\\d{4}")
private val HeroTopScrimBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xB307080D),
        Color(0x4007080D),
        Color.Transparent
    )
)
private val HeroBottomScrimBrush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.0f to Color.Transparent,
        0.38f to Color(0x1807080D),
        0.64f to Color(0x9907080D),
        0.84f to Color(0xE607080D),
        1.0f to BackgroundPrimary
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CinematicHeroCarousel(
    movies: List<Movie>,
    favoriteKeys: Set<String> = emptySet(),
    onWatchNowClick: (Movie) -> Unit,
    onToggleFavorite: (Movie) -> Unit,
    modifier: Modifier = Modifier
) {
    val heroItems = remember(movies) { movies.take(6) }
    if (heroItems.isEmpty()) return

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { heroItems.size })
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    val currentIsDragged by rememberUpdatedState(isDragged)

    LaunchedEffect(heroItems.size, pagerState) {
        if (heroItems.size <= 1) return@LaunchedEffect
        while (currentCoroutineContext().isActive) {
            delay(4_000L)
            if (pagerState.isScrollInProgress || currentIsDragged) {
                snapshotFlow { !pagerState.isScrollInProgress && !currentIsDragged }.first { it }
                continue
            }
            val nextPage = (pagerState.currentPage + 1) % heroItems.size
            try {
                pagerState.animateScrollToPage(
                    page = nextPage,
                    animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
                )
            } catch (_: CancellationException) {
                currentCoroutineContext().ensureActive()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(485.dp)
                .background(BackgroundPrimary)
                .testTag("hero_carousel")
        ) {
            HorizontalPager(
                state = pagerState,
                beyondBoundsPageCount = 1,
                key = { page ->
                    val item = heroItems[page]
                    "${item.type}_${item.id}_$page"
                },
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val movie = heroItems[page]
                val isSaved = "${movie.type}:${movie.id}" in favoriteKeys
                HeroSlide(
                    movie = movie,
                    isSaved = isSaved,
                    onWatchNowClick = { onWatchNowClick(movie) },
                    onToggleFavorite = { onToggleFavorite(movie) }
                )
            }

            // Pagination dots centered at the very bottom of the hero (RTL aligned)
            if (heroItems.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(heroItems.size) { index ->
                        val isSelected = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (isSelected) 24.dp else 7.dp,
                            animationSpec = spring(stiffness = 400f),
                            label = "dotWidth"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (isSelected) PrimaryRed else Color.White.copy(alpha = 0.35f),
                            label = "dotColor"
                        )
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }
            }
        }
}

@Composable
private fun HeroSlide(
    movie: Movie,
    isSaved: Boolean,
    onWatchNowClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val strings = LocalAppStrings.current
    val rawImageUrl = movie.backdropUrl.ifBlank { movie.posterUrl }
    val imageUrl = remember(rawImageUrl) { ImageUrlUtils.upgradeHeroImageUrl(rawImageUrl) }
    val context = LocalContext.current
    val heroImageRequest = remember(context, imageUrl) {
        ImageRequest.Builder(context)
            .data(imageUrl)
            .size(1080, 1280)
            .precision(Precision.INEXACT)
            .crossfade(true)
            .build()
    }
    val metaParts = remember(movie.type, movie.releaseDate, movie.genre, strings) {
        val typeLabel = when (movie.type.lowercase(Locale.ROOT)) {
            "series" -> strings.categoryLabel("series")
            "anime" -> strings.categoryLabel("anime")
            else -> strings.categoryLabel("movies")
        }
        val year = HERO_YEAR_REGEX.find(movie.releaseDate)?.value.orEmpty()
        val primaryGenre = movie.genre.firstOrNull()?.let(strings::translateGenre).orEmpty()
        listOf(typeLabel, primaryGenre, year).filter { it.isNotBlank() }.joinToString(" • ")
    }
    val imdbText = remember(movie.rating) { String.format(Locale.US, "%.1f IMDb", movie.rating) }

    val favBgColor by animateColorAsState(
        targetValue = if (isSaved) SuccessColor.copy(alpha = 0.24f) else Color(0x88141826),
        label = "heroFavBg"
    )
    val favBorderColor by animateColorAsState(
        targetValue = if (isSaved) SuccessColor.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.32f),
        label = "heroFavBorder"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onWatchNowClick)
    ) {
            AsyncImage(
                model = heroImageRequest,
                contentDescription = movie.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter
            )

            // Top subtle scrim for status bar icons and floating brand header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.TopCenter)
                    .background(HeroTopScrimBrush)
            )

            // Smooth bottom cinema gradient blending seamlessly into BackgroundPrimary
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(HeroBottomScrimBrush)
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, bottom = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = movie.title,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 28.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.75f),
                            offset = Offset(0f, 3f),
                            blurRadius = 10f
                        )
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (metaParts.isNotBlank()) {
                        Text(
                            text = metaParts,
                            color = Color(0xFFD6DCE8),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (movie.rating >= 1.0 && movie.rating < 9.95) {
                        if (metaParts.isNotBlank()) {
                            Text(
                                text = "  •  ",
                                color = Color(0xFF7D8599),
                                fontSize = 13.sp
                            )
                        }
                        Surface(
                            color = AccentGold.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = AccentGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = imdbText,
                                    color = AccentGold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Uniform Action Row: Center-aligned white "شاهد الآن" pill + Circular Glass "+ / ✓" button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onWatchNowClick,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .widthIn(min = 196.dp)
                            .height(48.dp)
                            .testTag("hero_watch_now_button"),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF07080D)
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = null,
                                    tint = Color(0xFF07080D),
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = strings.watchNow,
                                    color = Color(0xFF07080D),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = favBgColor,
                        border = BorderStroke(1.dp, favBorderColor),
                        shadowElevation = 6.dp
                    ) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("hero_favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Check else Icons.Filled.Add,
                                contentDescription = if (isSaved) strings.savedToListDesc else strings.addToListDesc,
                                tint = if (isSaved) SuccessColor else Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
}
