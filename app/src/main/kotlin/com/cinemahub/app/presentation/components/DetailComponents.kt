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
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.CastMemberInfo
import com.cinemahub.app.data.network.stremio.EpisodeInfo
import com.cinemahub.app.data.network.stremio.StremioSubtitle
import com.cinemahub.app.data.network.stremio.TrailerInfo
import com.cinemahub.app.domain.model.Movie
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

private val streamQualityFilters = listOf("الكل", "4K", "1080p", "720p", "أخرى")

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
    Column(modifier = modifier.fillMaxWidth().padding(top = 18.dp)) {
        SectionHeader(title = "طاقم العمل")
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
                            AsyncImage(
                                model = member.profileUrl,
                                contentDescription = member.name,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(BackgroundSecondary, BackgroundTertiary)
                                        )
                                    ),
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
    Column(modifier = modifier.fillMaxWidth().padding(top = 18.dp)) {
        SectionHeader(title = "الإعلانات")
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(trailers, key = { it.id }) { trailer ->
                Surface(
                    modifier = Modifier
                        .width(236.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onTrailerClick(trailer) }
                        .testTag("trailer_card_${trailer.youtubeKey}"),
                    color = BackgroundSecondary,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(0.8.dp, GlassBorder)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        ) {
                            AsyncImage(
                                model = trailer.thumbnailUrl,
                                contentDescription = trailer.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0x22000000),
                                                Color(0x9907080D)
                                            )
                                        )
                                    )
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
                                        contentDescription = "تشغيل الإعلان",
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
                                    text = translateTrailerType(trailer.type),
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

private fun translateTrailerType(type: String): String = when (type.lowercase()) {
    "trailer" -> "إعلان رسمي"
    "teaser" -> "تشويقي"
    "clip" -> "مقطع"
    "featurette" -> "كواليس"
    else -> "فيديو"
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
    val isSeries = !mediaType.equals("movie", ignoreCase = true)
    val typeLabel = when (mediaType.lowercase()) {
        "anime" -> "أنمي"
        "movie" -> "فيلم"
        else -> "مسلسل"
    }
    val rows = buildList {
        add("النوع" to typeLabel)
        if (releaseInfo.isNotBlank()) {
            add("معلومات الإصدار" to releaseInfo)
        }
        if (statusLabel.isNotBlank()) {
            add("الحالة" to statusLabel)
        }
        if (originalLanguageLabel.isNotBlank()) {
            add("اللغة الأصلية" to originalLanguageLabel)
        }
        if (isSeries && seasonsCount > 0) {
            val epPart = if (episodesCount > 0) " • $episodesCount حلقة" else ""
            add("المواسم والحلقات" to "$seasonsCount مواسم$epPart")
        }
        if (runtimeMinutes > 0) {
            val label = if (isSeries) "متوسط مدة الحلقة" else "المدة"
            add(label to "$runtimeMinutes دقيقة")
        }
        if (genres.isNotEmpty()) {
            add("التصنيفات" to genres.joinToString(" • "))
        }
        if (!imdbId.isNullOrBlank()) {
            add("معرّف IMDb" to imdbId)
        }
    }
    if (rows.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth().padding(top = 18.dp)) {
        SectionHeader(title = "عرض التفاصيل")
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
    val regex = Regex("""^(\d{4})\s*-\s*([^\d].+)$""")
    val match = regex.matchEntire(value.trim()) ?: return value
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
    Column(modifier = modifier.fillMaxWidth().padding(top = 18.dp)) {
        SectionHeader(title = "مقترحات مشابهة")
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BackgroundSecondary,
        contentColor = TextPrimary
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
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
                            text = "مصادر البث (Stremio)",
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
                                    text = "تم جلب ${subtitles.size} ملف ترجمة خارجي",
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
                                contentDescription = "تحديث الروابط",
                                tint = PrimaryRed
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق",
                                tint = TextSecondary
                            )
                        }
                    }
                }

                if (allStreams.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(streamQualityFilters) { quality ->
                            val selected = selectedQuality == quality
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectQuality(quality) },
                                label = { Text(quality, fontSize = 12.sp) },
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
                            item {
                                FilterChip(
                                    selected = selectedAddon == "الكل",
                                    onClick = { onSelectAddon("الكل") },
                                    label = { Text("كل الإضافات", fontSize = 12.sp) },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AccentBlue,
                                        selectedLabelColor = Color.White,
                                        containerColor = BackgroundTertiary,
                                        labelColor = TextSecondary
                                    )
                                )
                            }
                            items(availableAddons) { addonName ->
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
                                    text = "جاري البحث عن الروابط في إضافات Stremio...",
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
                                    text = "لا توجد إضافات بث مفعّلة",
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "أضف إضافة Stremio تدعم مورد stream من مدير الإضافات لجلب السيرفرات والجودات تلقائياً.",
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
                                    Text("فتح مدير الإضافات", color = Color.White, fontWeight = FontWeight.Bold)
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
                                        Text("إعادة المحاولة", color = PrimaryRed, fontWeight = FontWeight.Bold)
                                    }
                                    TextButton(
                                        onClick = {
                                            onDismiss()
                                            onOpenAddonsManager()
                                        }
                                    ) {
                                        Text("إدارة الإضافات", color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }

                    filteredStreams.isEmpty() -> {
                        Text(
                            text = "لا توجد روابط مطابقة للتصفية الحالية.",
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
                                        openMagnetUriExternally(context, magnet)
                                    },
                                    onCopyMagnet = {
                                        val magnet = stream.magnetUri ?: return@StreamOptionCard
                                        copyMagnetToClipboard(context, magnet)
                                    }
                                )
                            }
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
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = {
                if (stream.isDirectPlayable) onPlay() else onSelect()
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
                        text = if (stream.isDirectPlayable) "بث مباشر" else "Torrent / Magnet",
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (stream.isDirectPlayable) {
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
                        Text("تشغيل في المشغل", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(
                        onClick = onCopyMagnet,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("نسخ Magnet", color = TextPrimary, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onOpenMagnetExternal,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("فتح خارجياً", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

private fun openMagnetUriExternally(context: Context, magnetUri: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(magnetUri)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(
            context,
            "لا يوجد تطبيق تورنت مثبت لفتح رابط Magnet، يمكنك إعداد خادم بث محلي في الإعدادات.",
            Toast.LENGTH_LONG
        ).show()
    }
}

private fun copyMagnetToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Magnet URI", text))
    Toast.makeText(context, "تم نسخ رابط Magnet", Toast.LENGTH_SHORT).show()
}
