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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.cinemahub.app.data.network.ImageUrlUtils
import com.cinemahub.app.domain.model.WatchHistory
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.GlassBorder
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextPrimary

@Composable
fun ContinueWatchingSection(
    items: List<WatchHistory>,
    onItemClick: (WatchHistory) -> Unit
) {
    if (items.isEmpty()) return
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 8.dp)
    ) {
        SectionHeader(title = strings.continueWatching)

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(items, key = { "continue_${it.itemType}_${it.itemId}" }) { item ->
                ContinueWatchingCard(
                    item = item,
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}

private val ContinueCardShape = RoundedCornerShape(18.dp)
private val ContinueBadgeShape = RoundedCornerShape(50)
private val ContinueEpisodeShape = RoundedCornerShape(6.dp)
private val ContinueScrimBrush = Brush.verticalGradient(
    colorStops = arrayOf(
        0.0f to Color(0x9907080D),
        0.35f to Color(0x1A07080D),
        0.65f to Color(0x8007080D),
        1.0f to Color(0xF207080D)
    )
)

@Composable
private fun ContinueWatchingCard(
    item: WatchHistory,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val imageModel = remember(item.backdropUrl, item.posterUrl) {
        ImageUrlUtils.upgradeThumbnailUrl(item.backdropUrl.ifBlank { item.posterUrl })
    }
    val imageRequest = remember(context, imageModel) {
        ImageRequest.Builder(context)
            .data(imageModel)
            .size(640, 360)
            .precision(Precision.INEXACT)
            .crossfade(true)
            .build()
    }
    val remainingBadge = remember(item.progressInSeconds, item.durationInSeconds, strings) {
        strings.formatContinueRemaining(item.progressInSeconds, item.durationInSeconds)
    }
    val progressFraction = if (item.durationInSeconds > 0) {
        (item.progressInSeconds.toFloat() / item.durationInSeconds.toFloat()).coerceIn(0.06f, 1f)
    } else {
        0.35f
    }

    Surface(
        modifier = Modifier
            .width(276.dp)
            .aspectRatio(16f / 9f)
            .clip(ContinueCardShape)
            .clickable(onClick = onClick)
            .testTag("continue_card_${item.itemId}"),
        shape = ContinueCardShape,
        color = BackgroundSecondary,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 8.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = imageRequest,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter
            )

            // Top + Bottom cinematic gradient scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ContinueScrimBrush)
            )

            // Top remaining-time badge
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                color = Color(0xB30B0D14),
                shape = ContinueBadgeShape,
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = AccentGold,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = remainingBadge,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Play indicator on top-end
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(34.dp),
                color = PrimaryRed.copy(alpha = 0.9f),
                shape = CircleShape
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "${strings.resume} ${item.title}",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Bottom title, episode tag, and progress bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = item.title,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.episodeLabel.isNotBlank()) {
                        Surface(
                            color = PrimaryRed.copy(alpha = 0.25f),
                            shape = ContinueEpisodeShape,
                            border = BorderStroke(0.75.dp, PrimaryRed.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = item.episodeLabel,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                LinearProgressIndicator(
                    progress = progressFraction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = PrimaryRed,
                    trackColor = Color.White.copy(alpha = 0.22f)
                )
            }
        }
    }
}

internal fun formatRemainingTime(progressSeconds: Int, durationSeconds: Int): String {
    if (durationSeconds > 0) {
        val remaining = (durationSeconds - progressSeconds).coerceAtLeast(0)
        val hours = remaining / 3600
        val minutes = (remaining % 3600) / 60
        return when {
            hours > 0 && minutes > 0 -> "متبقي $hours س $minutes د"
            hours > 0 -> "متبقي $hours س"
            minutes > 0 -> "متبقي $minutes د"
            else -> "أوشك على الانتهاء"
        }
    }
    val watchedMinutes = maxOf(1, progressSeconds / 60)
    return "تمت مشاهدة $watchedMinutes د"
}
