package com.cinemahub.app.presentation.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.CastMemberInfo
import com.cinemahub.app.data.network.stremio.EpisodeInfo
import com.cinemahub.app.data.network.stremio.StremioSubtitle
import com.cinemahub.app.data.network.stremio.TrailerInfo
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.ui.localization.AppStrings
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.theme.AccentBlue
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.BackgroundTertiary
import com.cinemahub.app.ui.theme.ErrorColor
import com.cinemahub.app.ui.theme.GlassBorder
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.SuccessColor
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary
import com.cinemahub.app.ui.theme.TextTertiary

const val STREAM_FILTER_ALL = "__ALL__"
const val STREAM_FILTER_OTHER = "__OTHER__"

private val streamQualityFilterKeys = listOf(STREAM_FILTER_ALL, "4K", "1080p", "720p", STREAM_FILTER_OTHER)
private val YEAR_RANGE_REGEX = Regex("""^(\d{4})\s*-\s*([^\d].+)$""")
private val CastPlaceholderBrush = Brush.linearGradient(
    listOf(BackgroundSecondary, BackgroundTertiary)
)
private val TrailerCardShape = RoundedCornerShape(16.dp)
private val TrailerScrimBrush = Brush.verticalGradient(
    listOf(Color(0x22000000), Color(0x9907080D))
)

fun detectTextDirection(text: String): TextDirection {
    var rtlCount = 0
    var ltrCount = 0
    for (ch in text) {
        when (Character.getDirectionality(ch)) {
            Character.DIRECTIONALITY_RIGHT_TO_LEFT,
            Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> rtlCount++
            Character.DIRECTIONALITY_LEFT_TO_RIGHT -> ltrCount++
        }
    }
    return if (rtlCount == 0 && ltrCount > 0) TextDirection.Ltr else TextDirection.Rtl
}

@Composable
fun AutoDirectionalText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = TextPrimary,
    fontSize: TextUnit = 14.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    lineHeight: TextUnit = TextUnit.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    alignLtrLeft: Boolean = true,
    explicitTextAlign: TextAlign? = null
) {
    val direction = detectTextDirection(text)
    val resolvedAlign = explicitTextAlign ?: if (direction == TextDirection.Ltr && alignLtrLeft) {
        TextAlign.Left
    } else {
        TextAlign.Start
    }
    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        lineHeight = lineHeight,
        maxLines = maxLines,
        overflow = overflow,
        textAlign = resolvedAlign,
        style = LocalTextStyle.current.merge(TextStyle(textDirection = direction)),
        modifier = modifier
    )
}

@Composable
fun CastSection(
    cast: List<CastMemberInfo>,
    modifier: Modifier = Modifier
) {
    if (cast.isEmpty()) return
    val strings = LocalAppStrings.current
    Column(modifier = modifier.fillMaxWidth().padding(top = 18.dp)) {
        SectionHeader(title = strings.castTitle)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(cast, key = { it.id }) { member ->
                Column(
                    modifier = Modifier.width(96.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        modifier = Modifier.size(76.dp),
                        shape = CircleShape,
                        color = BackgroundSecondary,
                        border = BorderStroke(1.dp, GlassBorder)
                    ) {
                        if (member.profileUrl.isNotBlank()) {
                            val context = LocalContext.current
                            val profileRequest = remember(context, member.profileUrl) {
                                ImageRequest.Builder(context)
                                    .data(member.profileUrl)
                                    .size(200, 200)
                                    .precision(Precision.INEXACT)
                                    .crossfade(true)
                                    .build()
                            }
                            AsyncImage(
                                model = profileRequest,
                                contentDescription = member.name,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(CastPlaceholderBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = member.name,
                                    tint = TextTertiary,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    AutoDirectionalText(
                        text = member.name,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        alignLtrLeft = false,
                        explicitTextAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (member.character.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        AutoDirectionalText(
                            text = member.character,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            alignLtrLeft = false,
                            explicitTextAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TrailersSection(
    trailers: List<TrailerInfo>,
    onTrailerClick: (TrailerInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    if (trailers.isEmpty()) return
    val strings = LocalAppStrings.current
    Column(modifier = modifier.fillMaxWidth().padding(top = 18.dp)) {
        SectionHeader(title = strings.trailersTitle)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(trailers, key = { it.id }) { trailer ->
                val context = LocalContext.current
                val thumbRequest = remember(context, trailer.thumbnailUrl) {
                    ImageRequest.Builder(context)
                        .data(trailer.thumbnailUrl)
                        .size(560, 320)
                        .precision(Precision.INEXACT)
                        .crossfade(true)
                        .build()
                }
                Surface(
                    modifier = Modifier
                        .width(236.dp)
                        .clip(TrailerCardShape)
                        .clickable { onTrailerClick(trailer) }
                        .testTag("trailer_card_${trailer.youtubeKey}"),
                    color = BackgroundSecondary,
                    shape = TrailerCardShape,
                    border = BorderStroke(0.8.dp, GlassBorder)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        ) {
                            AsyncImage(
                                model = thumbRequest,
                                contentDescription = trailer.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(TrailerScrimBrush)
                            )
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(46.dp),
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = strings.watchNow,
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp),
                                color = PrimaryRed.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = strings.translateTrailerType(trailer.type),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        AutoDirectionalText(
                            text = trailer.name,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 18.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DetailsInfoTable(
    mediaType: String,
    releaseInfo: String,
    statusLabel: String,
    originalLanguageLabel: String,
    runtimeMinutes: Int,
    seasonsCount: Int,
    episodesCount: Int,
    genres: List<String>,
    imdbId: String?,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isSeries = !mediaType.equals("movie", ignoreCase = true)
    val typeLabel = strings.mediaTypeLabel(mediaType)
    val rows = buildList {
        add(strings.infoTypeTitle to typeLabel)
        if (releaseInfo.isNotBlank()) {
            add(strings.infoReleaseYear to releaseInfo)
        }
        if (statusLabel.isNotBlank()) {
            add(strings.infoStatus to statusLabel)
        }
        if (originalLanguageLabel.isNotBlank()) {
            add(strings.infoOriginalLanguage to originalLanguageLabel)
        }
        if (isSeries && seasonsCount > 0) {
            val seasonTitle = "${strings.infoSeasonsCount} & ${strings.infoEpisodesCount}".let {
                if (strings.isRtl) "المواسم والحلقات" else "Seasons & Episodes"
            }
            add(seasonTitle to strings.formatSeasonsEpisodesSummary(seasonsCount, episodesCount))
        }
        if (runtimeMinutes > 0) {
            val label = if (isSeries) strings.infoAvgEpisodeRuntime else strings.infoRuntime
            add(label to strings.formatRuntimeDetails(runtimeMinutes))
        }
        if (genres.isNotEmpty()) {
            val localizedGenres = genres.joinToString(" • ") { strings.translateGenre(it) }
            add(strings.infoGenresTitle to localizedGenres)
        }
        if (!imdbId.isNullOrBlank()) {
            add(strings.infoImdbIdTitle to imdbId)
        }
    }
    if (rows.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth().padding(top = 18.dp)) {
        SectionHeader(title = strings.detailsTableHeader)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            color = BackgroundSecondary,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(0.8.dp, GlassBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                rows.forEachIndexed { index, (label, value) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            color = TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(0.42f)
                        )
                        val containsArabic = value.any { it in '\u0600'..'\u06FF' }
                        val valueStyle = TextStyle(
                            textDirection = if (containsArabic) TextDirection.Rtl else TextDirection.Ltr
                        )
                        Text(
                            text = formatBidirectionalReleaseValue(value),
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.End,
                            style = valueStyle,
                            modifier = Modifier.weight(0.58f)
                        )
                    }
                    if (index < rows.lastIndex) {
                        Divider(
                            color = GlassBorder,
                            thickness = 0.6.dp,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatBidirectionalReleaseValue(value: String): String {
    // Isolate leading 4-digit year in mixed strings like "2023 - مستمر" so RTL BiDi never flips the dash
    val match = YEAR_RANGE_REGEX.matchEntire(value.trim()) ?: return value
    val year = match.groupValues[1]
    val suffix = match.groupValues[2]
    return "\u2066$year\u2069 - $suffix"
}

@Composable
fun RecommendationsSection(
    recommendations: List<Movie>,
    favoriteKeys: Set<String>,
    onMovieClick: (Movie) -> Unit,
    onFavoriteClick: (Movie) -> Unit,
    modifier: Modifier = Modifier
) {
    if (recommendations.isEmpty()) return
    val strings = LocalAppStrings.current
    Column(modifier = modifier.fillMaxWidth().padding(top = 18.dp)) {
        SectionHeader(title = strings.recommendationsTitle)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(recommendations, key = { "rec_${it.type}_${it.id}" }) { rec ->
                Box(Modifier.width(146.dp)) {
                    MovieCard(
                        title = rec.title,
                        posterUrl = rec.posterUrl,
                        rating = rec.rating,
                        isFavorite = "${rec.type}:${rec.id}" in favoriteKeys,
                        onClick = { onMovieClick(rec) },
                        onFavoriteClick = { onFavoriteClick(rec) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamsModalBottomSheet(
    title: String,
    selectedEpisode: EpisodeInfo?,
    isSeries: Boolean,
    isLoadingStreams: Boolean,
    enabledStreamAddonsCount: Int,
    allStreams: List<AddonStream>,
    filteredStreams: List<AddonStream>,
    subtitles: List<StremioSubtitle>,
    selectedQuality: String,
    selectedAddon: String,
    availableAddons: List<String>,
    selectedStream: AddonStream?,
    streamError: String?,
    onSelectQuality: (String) -> Unit,
    onSelectAddon: (String) -> Unit,
    onRefreshStreams: () -> Unit,
    onSelectStream: (AddonStream) -> Unit,
    onPlayStream: (AddonStream) -> Unit,
    onOpenAddonsManager: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BackgroundSecondary,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = strings.streamsSourcesTitle,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    val subtitleLine = buildString {
                        append(title)
                        if (isSeries && selectedEpisode != null) {
                            append(" • S${selectedEpisode.seasonNumber} E${selectedEpisode.episodeNumber}")
                        }
                    }
                    if (subtitleLine.isNotBlank()) {
                        AutoDirectionalText(
                            text = subtitleLine,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    if (subtitles.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Subtitles,
                                contentDescription = null,
                                tint = AccentBlue,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = strings.formatExternalSubtitlesCount(subtitles.size),
                                color = AccentBlue,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRefreshStreams,
                        modifier = Modifier.testTag("sheet_refresh_streams_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = strings.streamsReloadDesc,
                            tint = PrimaryRed
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = strings.close,
                            tint = TextSecondary
                        )
                    }
                }
            }

            if (allStreams.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(streamQualityFilterKeys, key = { "sheet_q_$it" }) { qualityKey ->
                        val selected = selectedQuality == qualityKey ||
                            (qualityKey == STREAM_FILTER_ALL && (selectedQuality == "الكل" || selectedQuality == "All")) ||
                            (qualityKey == STREAM_FILTER_OTHER && (selectedQuality == "أخرى" || selectedQuality == "Other"))
                        val chipLabel = when (qualityKey) {
                            STREAM_FILTER_ALL -> strings.all
                            STREAM_FILTER_OTHER -> strings.streamsOtherQuality
                            else -> qualityKey
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectQuality(qualityKey) },
                            label = { Text(chipLabel, fontSize = 12.sp) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryRed,
                                selectedLabelColor = Color.White,
                                containerColor = BackgroundTertiary,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                borderColor = GlassBorder,
                                selectedBorderColor = PrimaryRed
                            )
                        )
                    }
                }
                if (availableAddons.size > 1) {
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item(key = "sheet_addon_all") {
                            val allAddonsSelected = selectedAddon == STREAM_FILTER_ALL ||
                                selectedAddon == "الكل" ||
                                selectedAddon == "All"
                            FilterChip(
                                selected = allAddonsSelected,
                                onClick = { onSelectAddon(STREAM_FILTER_ALL) },
                                label = { Text(strings.allAddonsChipLabel, fontSize = 12.sp) },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AccentBlue,
                                    selectedLabelColor = Color.White,
                                    containerColor = BackgroundTertiary,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                        items(availableAddons, key = { "sheet_addon_$it" }) { addonName ->
                            FilterChip(
                                selected = selectedAddon == addonName,
                                onClick = { onSelectAddon(addonName) },
                                label = { Text(addonName, fontSize = 12.sp) },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AccentBlue,
                                    selectedLabelColor = Color.White,
                                    containerColor = BackgroundTertiary,
                                    labelColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            when {
                isLoadingStreams -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = BackgroundTertiary,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = PrimaryRed,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = strings.streamsFetchingShort,
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                enabledStreamAddonsCount == 0 && allStreams.isEmpty() -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = BackgroundTertiary,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                text = strings.streamsEmptyNoAddonsTitle,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = strings.streamsMissingAddonsBody,
                                color = TextSecondary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenAddonsManager()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("open_addons_from_sheet_button")
                            ) {
                                Icon(Icons.Filled.Extension, contentDescription = null, tint = Color.White)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.openAddonsManager, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                streamError != null && allStreams.isEmpty() -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = BackgroundTertiary,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Text(streamError, color = ErrorColor, fontSize = 13.sp)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = onRefreshStreams) {
                                    Text(strings.retry, color = PrimaryRed, fontWeight = FontWeight.Bold)
                                }
                                TextButton(
                                    onClick = {
                                        onDismiss()
                                        onOpenAddonsManager()
                                    }
                                ) {
                                    Text(strings.manageAddonsLabel, color = TextPrimary)
                                }
                            }
                        }
                    }
                }

                filteredStreams.isEmpty() -> {
                    Text(
                        text = strings.streamsNoResultsAfterFilter,
                        color = TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredStreams, key = { it.id }) { stream ->
                            StreamOptionCard(
                                stream = stream,
                                selected = selectedStream?.id == stream.id,
                                onSelect = { onSelectStream(stream) },
                                onPlay = {
                                    onSelectStream(stream)
                                    onDismiss()
                                    onPlayStream(stream)
                                },
                                onOpenMagnetExternal = {
                                    val magnet = stream.magnetUri ?: return@StreamOptionCard
                                    openMagnetUriExternally(context, strings, magnet)
                                },
                                onCopyMagnet = {
                                    val magnet = stream.magnetUri ?: return@StreamOptionCard
                                    copyMagnetToClipboard(context, strings, magnet)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StreamOptionCard(
    stream: AddonStream,
    selected: Boolean,
    onSelect: () -> Unit,
    onPlay: () -> Unit,
    onOpenMagnetExternal: () -> Unit,
    onCopyMagnet: () -> Unit
) {
    val strings = LocalAppStrings.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = {
                if (stream.canStreamInApp) onPlay() else onSelect()
            })
            .testTag("stream_card_${stream.addonName}"),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) BackgroundTertiary else BackgroundPrimary.copy(alpha = 0.72f)
        ),
        border = BorderStroke(
            width = if (selected) 1.dp else 0.75.dp,
            color = if (selected) PrimaryRed.copy(alpha = 0.7f) else GlassBorder
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(color = PrimaryRed.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = stream.addonName,
                        color = PrimaryRed,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                val qualityColor = when (stream.quality) {
                    "4K", "HDR" -> AccentGold
                    "1080p" -> SuccessColor
                    "720p" -> AccentBlue
                    else -> TextSecondary
                }
                Surface(color = qualityColor.copy(alpha = 0.18f), shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = stream.quality,
                        color = qualityColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (!stream.fileSize.isNullOrBlank()) {
                    Surface(color = BackgroundSecondary, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = stream.fileSize,
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Surface(
                    color = if (stream.isDirectPlayable) SuccessColor.copy(alpha = 0.14f) else AccentGold.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (stream.isDirectPlayable) strings.streamsDirectChip else strings.addonsTorrentSourceLabel,
                        color = if (stream.isDirectPlayable) SuccessColor else AccentGold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            AutoDirectionalText(
                text = stream.title,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            if (stream.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                AutoDirectionalText(
                    text = stream.description,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(10.dp))
            if (stream.canStreamInApp) {
                Button(
                    onClick = onPlay,
                    modifier = Modifier.fillMaxWidth().height(42.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (stream.isDirectPlayable) strings.streamsPlayInPlayer else strings.watchNow,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (!stream.magnetUri.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCopyMagnet,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.copyMagnetLabel, color = TextPrimary, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onOpenMagnetExternal,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.openExternallyLabel, color = TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onCopyMagnet,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.copyMagnetLabel, color = TextPrimary, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onOpenMagnetExternal,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.openExternallyLabel, color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

private fun openMagnetUriExternally(context: Context, strings: AppStrings, magnetUri: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(magnetUri)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(
            context,
            strings.torrentAppMissingToast,
            Toast.LENGTH_LONG
        ).show()
    }
}

private fun copyMagnetToClipboard(context: Context, strings: AppStrings, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Magnet URI", text))
    Toast.makeText(context, strings.magnetCopiedToast, Toast.LENGTH_SHORT).show()
}
