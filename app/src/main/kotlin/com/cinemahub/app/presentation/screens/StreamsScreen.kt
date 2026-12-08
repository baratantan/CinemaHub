package com.cinemahub.app.presentation.screens

import android.content.ClipData
import android.content.ClipboardManager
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.cinemahub.app.data.network.ImageUrlUtils
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.StremioSubtitle
import com.cinemahub.app.presentation.components.AutoDirectionalText
import com.cinemahub.app.presentation.components.STREAM_FILTER_ALL
import com.cinemahub.app.presentation.components.STREAM_FILTER_OTHER
import com.cinemahub.app.presentation.screens.player.StreamsLaunchPayload
import com.cinemahub.app.presentation.viewmodel.StreamsViewModel
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.localization.directionalBackIcon
import com.cinemahub.app.ui.theme.AccentBlue
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.ErrorColor
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.SuccessColor
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary

private val fullScreenQualityFilters = listOf(STREAM_FILTER_ALL, "4K", "1080p", "720p", STREAM_FILTER_OTHER)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamsScreen(
    payload: StreamsLaunchPayload,
    viewModel: StreamsViewModel = hiltViewModel(),
    onBackClick: () -> Unit = {},
    onOpenAddonsManager: () -> Unit = {},
    onPlayStream: (
        stream: AddonStream,
        allPlayableStreams: List<AddonStream>,
        subtitles: List<StremioSubtitle>,
        resolvedImdbId: String?
    ) -> Unit = { _, _, _, _ -> }
) {
    LaunchedEffect(payload) {
        viewModel.loadStreams(payload)
    }

    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val allStreams by viewModel.allStreams.collectAsState()
    val filteredStreams by viewModel.filteredStreams.collectAsState()
    val subtitles by viewModel.subtitles.collectAsState()
    val selectedQuality by viewModel.selectedQuality.collectAsState()
    val selectedAddon by viewModel.selectedAddon.collectAsState()
    val availableAddons by viewModel.availableAddons.collectAsState()
    val enabledStreamAddonsCount by viewModel.enabledStreamAddonsCount.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val resolvedImdbId by viewModel.resolvedImdbId.collectAsState()

    val backgroundArt = payload.backdropUrl.ifBlank { payload.posterUrl }
    val cardArt = payload.posterUrl.ifBlank { payload.backdropUrl }
    val playableList = remember(allStreams) { allStreams.filter { it.isDirectPlayable } }
    val bgImageRequest = remember(context, backgroundArt) {
        if (backgroundArt.isBlank()) null
        else ImageRequest.Builder(context)
            .data(ImageUrlUtils.upgradeHeroImageUrl(backgroundArt))
            .size(1080, 1920)
            .precision(Precision.INEXACT)
            .crossfade(true)
            .build()
    }
    val cardImageRequest = remember(context, cardArt, payload.isLiveChannel) {
        if (cardArt.isBlank()) null
        else ImageRequest.Builder(context)
            .data(if (payload.isLiveChannel) cardArt else ImageUrlUtils.upgradePosterCardUrl(cardArt))
            .size(240, 340)
            .precision(Precision.INEXACT)
            .crossfade(true)
            .build()
    }
    val streamsScrimBrush = remember {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0f to Color(0xBB07080D),
                0.25f to Color(0x7807080D),
                0.58f to Color(0xB807080D),
                1f to Color(0xF507080D)
            )
        )
    }

    val handleBack: () -> Unit = {
        viewModel.cancelOngoingLoads()
        onBackClick()
    }
    BackHandler { handleBack() }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.cancelOngoingLoads()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundPrimary)
    ) {
            // 1. Full-Screen Poster / Backdrop / Channel Logo Artwork
            if (bgImageRequest != null) {
                AsyncImage(
                    model = bgImageRequest,
                    contentDescription = payload.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter
                )
            }

            // 2. Multi-stop Dark Gradient Overlay for Crisp Contrast
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(streamsScrimBrush)
            )

            // 3. Full-Screen Centered Loading Container when fetching streams
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = Color(0x8A101420),
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = PrimaryRed)
                            Text(
                                text = strings.streamsFetchingShort,
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            // 4. Foreground Glassmorphic Content
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Bar with Glass Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.5f),
                        shape = CircleShape,
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        IconButton(
                            onClick = handleBack,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("streams_back_button")
                        ) {
                            Icon(
                                imageVector = directionalBackIcon(),
                                contentDescription = strings.back,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.5f),
                            shape = CircleShape,
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            IconButton(
                                onClick = viewModel::refresh,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("streams_refresh_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = strings.streamsReloadDesc,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.5f),
                            shape = CircleShape,
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            IconButton(
                                onClick = onOpenAddonsManager,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("streams_addons_button")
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

                // Header Summary Card (Poster/Logo + Title + Episode/Live Status)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(
                            width = if (payload.isLiveChannel) 74.dp else 64.dp,
                            height = if (payload.isLiveChannel) 74.dp else 92.dp
                        ),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0x990D111C),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        if (cardImageRequest != null) {
                            AsyncImage(
                                model = cardImageRequest,
                                contentDescription = payload.title,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = if (payload.isLiveChannel) ContentScale.Fit else ContentScale.Crop,
                                alignment = if (payload.isLiveChannel) Alignment.Center else Alignment.TopCenter
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.LiveTv,
                                    contentDescription = null,
                                    tint = AccentGold,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (payload.isLiveChannel) {
                                if (strings.isRtl) "سيرفرات البث المباشر" else "Live TV Streams"
                            } else {
                                strings.streamsSheetTitle
                            },
                            color = AccentGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        AutoDirectionalText(
                            text = payload.title,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (payload.isLiveChannel) {
                                Surface(
                                    color = PrimaryRed,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = strings.liveNowBadge,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                payload.liveChannel?.addonName?.takeIf(String::isNotBlank)?.let { addon ->
                                    Text(
                                        text = addon,
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            } else if (payload.episodeLabel.isNotBlank()) {
                                Surface(
                                    color = Color(0x88181D2E),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f))
                                ) {
                                    Text(
                                        text = payload.episodeLabel,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            if (subtitles.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Subtitles,
                                        contentDescription = null,
                                        tint = AccentBlue,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (strings.isRtl) "${subtitles.size} ترجمة" else "${subtitles.size} subs",
                                        color = AccentBlue,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Quality & Addon Filter Chips
                if (allStreams.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(fullScreenQualityFilters, key = { "quality_$it" }) { quality ->
                            val selected = selectedQuality == quality
                            val displayQuality = when (quality) {
                                STREAM_FILTER_ALL -> strings.all
                                STREAM_FILTER_OTHER -> strings.streamsOtherQuality
                                else -> quality
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setQualityFilter(quality) },
                                label = {
                                    Text(
                                        text = displayQuality,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryRed,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color(0x7A121624),
                                    labelColor = Color.White.copy(alpha = 0.85f)
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    borderColor = Color.White.copy(alpha = 0.24f),
                                    selectedBorderColor = PrimaryRed
                                )
                            )
                        }
                    }

                    if (availableAddons.size > 1) {
                        Spacer(Modifier.height(4.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "addon_all") {
                                FilterChip(
                                    selected = selectedAddon == STREAM_FILTER_ALL || selectedAddon == "الكل",
                                    onClick = { viewModel.setAddonFilter(STREAM_FILTER_ALL) },
                                    label = { Text(strings.allAddonsChipLabel, fontSize = 12.sp) },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AccentBlue,
                                        selectedLabelColor = Color.White,
                                        containerColor = Color(0x7A121624),
                                        labelColor = Color.White.copy(alpha = 0.85f)
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        borderColor = Color.White.copy(alpha = 0.22f),
                                        selectedBorderColor = AccentBlue
                                    )
                                )
                            }
                            items(availableAddons, key = { "addon_$it" }) { addonName ->
                                FilterChip(
                                    selected = selectedAddon == addonName,
                                    onClick = { viewModel.setAddonFilter(addonName) },
                                    label = { Text(addonName, fontSize = 12.sp) },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AccentBlue,
                                        selectedLabelColor = Color.White,
                                        containerColor = Color(0x7A121624),
                                        labelColor = Color.White.copy(alpha = 0.85f)
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        borderColor = Color.White.copy(alpha = 0.22f),
                                        selectedBorderColor = AccentBlue
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Streams List / Loading / Error States inside Glassmorphic Surfaces
                when {
                    isLoading -> Unit

                    enabledStreamAddonsCount == 0 && allStreams.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = Color(0x99101420),
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = strings.streamsEmptyNoAddonsTitle,
                                        color = TextPrimary,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.streamsMissingAddonsBody,
                                        color = TextSecondary,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp
                                    )
                                    Button(
                                        onClick = onOpenAddonsManager,
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Icon(Icons.Filled.Extension, contentDescription = null, tint = Color.White)
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.openAddonsManager, color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    errorMessage != null && allStreams.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = Color(0x99101420),
                                shape = RoundedCornerShape(22.dp),
                                border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.22f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = errorMessage.orEmpty(),
                                        color = ErrorColor,
                                        fontSize = 14.sp
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = viewModel::refresh,
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(strings.retry, color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                        TextButton(onClick = onOpenAddonsManager) {
                                            Text(strings.manageAddonsLabel, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    filteredStreams.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.streamsNoResultsAfterFilter,
                                color = TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 32.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredStreams, key = { it.id }) { stream ->
                                GlassmorphicStreamCard(
                                    stream = stream,
                                    onPlay = {
                                        val mergedSubs = (stream.subtitles + subtitles).distinctBy { it.url }
                                        val imdbOut = resolvedImdbId ?: payload.imdbId
                                        onPlayStream(stream, playableList, mergedSubs, imdbOut)
                                    },
                                    onOpenMagnetExternal = {
                                        val magnet = stream.magnetUri ?: return@GlassmorphicStreamCard
                                        openMagnetExternally(context, magnet, strings.torrentAppMissingToast)
                                    },
                                    onCopyMagnet = {
                                        val magnet = stream.magnetUri ?: return@GlassmorphicStreamCard
                                        copyMagnet(context, magnet, strings.magnetCopiedToast)
                                    }
                                )
                            }

                            item(key = "streams_bottom_spacer", contentType = "spacer") {
                                Spacer(Modifier.navigationBarsPadding().height(8.dp))
                            }
                        }
                    }
                }
            }
        }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlassmorphicStreamCard(
    stream: AddonStream,
    onPlay: () -> Unit,
    onOpenMagnetExternal: () -> Unit,
    onCopyMagnet: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = {
                if (stream.canStreamInApp) onPlay() else onOpenMagnetExternal()
            })
            .testTag("glass_stream_card_${stream.addonName}"),
        color = Color(0x8A101422),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.95.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = PrimaryRed.copy(alpha = 0.26f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.6.dp, PrimaryRed.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = stream.addonName,
                        color = Color.White,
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
                Surface(
                    color = qualityColor.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.6.dp, qualityColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = stream.quality,
                        color = qualityColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                if (!stream.fileSize.isNullOrBlank()) {
                    Surface(
                        color = Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = stream.fileSize,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Surface(
                    color = if (stream.isDirectPlayable) SuccessColor.copy(alpha = 0.18f) else AccentGold.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (stream.isDirectPlayable) strings.streamsDirectChip else strings.addonsTorrentSourceLabel,
                        color = if (stream.isDirectPlayable) SuccessColor else AccentGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            AutoDirectionalText(
                text = stream.title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            if (stream.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                AutoDirectionalText(
                    text = stream.description,
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 12.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(12.dp))
            if (stream.canStreamInApp) {
                Button(
                    onClick = onPlay,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag(if (stream.isTorrent) "watch_torrent_now_button" else "watch_stream_now_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.watchNow,
                        color = Color.Black,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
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
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.3f))
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.copyMagnetLabel, color = Color.White, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = onOpenMagnetExternal,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.3f))
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.openExternallyLabel, color = Color.White, fontSize = 12.sp)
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
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.3f))
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.copyMagnetLabel, color = Color.White, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onOpenMagnetExternal,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.openExternallyLabel, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun openMagnetExternally(context: Context, magnetUri: String, errorToast: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(magnetUri)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(
            context,
            errorToast,
            Toast.LENGTH_LONG
        ).show()
    }
}

private fun copyMagnet(context: Context, text: String, copiedToast: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Magnet URI", text))
    Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
}
