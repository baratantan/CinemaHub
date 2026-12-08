package com.cinemahub.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextPrimary

private val SectionAccentShape = RoundedCornerShape(50)
private val SectionAccentBrush = Brush.verticalGradient(
    colors = listOf(PrimaryRed, AccentGold)
)

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(20.dp)
                .clip(SectionAccentShape)
                .background(SectionAccentBrush)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun MovieSection(
    title: String,
    movies: List<Movie>,
    favoriteKeys: Set<String> = emptySet(),
    onMovieClick: (Movie) -> Unit = {},
    onFavoriteClick: (Movie) -> Unit = {},
    onViewAllClick: (() -> Unit)? = null,
    isItemClickable: Boolean = true,
    actionLabel: String? = null
) {
    if (movies.isEmpty()) return
    val strings = LocalAppStrings.current
    val resolvedActionLabel = actionLabel ?: strings.watchMore

    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        if (onViewAllClick != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    SectionHeader(title = title)
                }
                TextButton(
                    onClick = onViewAllClick,
                    modifier = Modifier.testTag("section_watch_more_$title")
                ) {
                    Text(
                        text = resolvedActionLabel,
                        color = AccentGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            SectionHeader(title = title)
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(movies, key = { "${title}_${it.type}_${it.id}" }) { movie ->
                Box(Modifier.width(146.dp)) {
                    MovieCard(
                        title = movie.title,
                        posterUrl = movie.posterUrl,
                        rating = movie.rating,
                        isFavorite = "${movie.type}:${movie.id}" in favoriteKeys,
                        onClick = { if (isItemClickable) onMovieClick(movie) },
                        onFavoriteClick = { onFavoriteClick(movie) },
                        clickEnabled = isItemClickable
                    )
                }
            }
        }
    }
}
