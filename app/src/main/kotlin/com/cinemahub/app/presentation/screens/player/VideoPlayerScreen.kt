package com.cinemahub.app.presentation.screens.player

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.StremioSubtitle
import com.cinemahub.app.presentation.viewmodel.PlayerViewModel
import com.cinemahub.app.presentation.viewmodel.WatchHistoryViewModel
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.BackgroundTertiary
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale

private data class SubtitleTrackOption(
    val id: String,
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSelected: Boolean
)

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    videoUrl: String,
    movieTitle: String = "",
    movieId: String = "",
    itemType: String = "movie",
    posterUrl: String = "",
    initialSubtitles: List<StremioSubtitle> = emptyList(),
    requestHeaders: Map<String, String> = emptyMap(),
    magnetUri: String? = null,
    backdropUrl: String = "",
    episodeLabel: String = "",
    isLiveStream: Boolean = false,
    fallbackStreams: List<AddonStream> = emptyList(),
    imdbId: String? = null,
    initialSeasonNumber: Int? = null,
    initialEpisodeNumber: Int? = null,
    initialChannelId: String? = null,
    onBackClick: () -> Unit = {},
    historyViewModel: WatchHistoryViewModel = hiltViewModel(),
    playerViewModel: PlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity

    // In-place mutable session state so users can switch episodes or live channels without leaving the player
    var currentVideoUrl by remember(videoUrl) { mutableStateOf(videoUrl) }
    var currentTitle by remember(videoUrl) { mutableStateOf(movieTitle) }
    var currentPosterUrl by remember(videoUrl) { mutableStateOf(posterUrl) }
    var currentBackdropUrl by remember(videoUrl) { mutableStateOf(backdropUrl) }
    var currentEpisodeLabel by remember(videoUrl) { mutableStateOf(episodeLabel) }
    var currentHeaders by remember(videoUrl) { mutableStateOf(requestHeaders) }
    var currentFallbackStreams by remember(videoUrl) { mutableStateOf(fallbackStreams) }
    var currentInitialSubtitles by remember(videoUrl) { mutableStateOf(initialSubtitles) }

    val parsedInitialPair = remember(movieTitle, episodeLabel) {
        parseSeasonEpisodePair(episodeLabel.ifBlank { movieTitle })
    }
    var currentSeasonNumber by remember(videoUrl) {
        mutableStateOf(initialSeasonNumber ?: parsedInitialPair?.first)
    }
    var currentEpisodeNumber by remember(videoUrl) {
        mutableStateOf(initialEpisodeNumber ?: parsedInitialPair?.second)
    }
    var currentChannelId by remember(videoUrl) { mutableStateOf(initialChannelId) }
    var skipInitialResume by remember(videoUrl) { mutableStateOf(false) }

    val playableCandidates = remember(currentVideoUrl, currentFallbackStreams, currentHeaders) {
        val primary = currentVideoUrl.takeIf(String::isNotBlank)?.let {
            listOf(it to currentHeaders)
        }.orEmpty()
        val extras = currentFallbackStreams.mapNotNull { stream ->
            val u = stream.url?.takeIf(String::isNotBlank) ?: return@mapNotNull null
            u to stream.requestHeaders
        }
        (primary + extras).distinctBy { it.first }
    }
    var activeCandidateIndex by remember(currentVideoUrl) { mutableIntStateOf(0) }
    val activeStreamUrl = playableCandidates.getOrNull(activeCandidateIndex)?.first ?: currentVideoUrl
    val activeRequestHeaders = playableCandidates.getOrNull(activeCandidateIndex)?.second ?: currentHeaders

    val isMagnetOnly = activeStreamUrl.startsWith("magnet:", ignoreCase = true)
    val isUrlAllowed = remember(activeStreamUrl) { isSafeVideoUrl(activeStreamUrl) }
    var forceHlsMime by remember(activeStreamUrl) { mutableStateOf(false) }
    var detectedLiveWindow by remember(activeStreamUrl) { mutableStateOf(false) }
    val isLiveMode = isLiveStream || itemType.equals("tv", ignoreCase = true) || detectedLiveWindow
    val isSeriesOrAnime = !isLiveMode && (
        itemType.equals("series", ignoreCase = true) ||
            itemType.equals("anime", ignoreCase = true) ||
            currentSeasonNumber != null
        )

    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var hasRenderedFirstFrame by remember(activeStreamUrl) { mutableStateOf(false) }
    var playbackError by remember(activeStreamUrl) { mutableStateOf<String?>(null) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var resizeModeIndex by remember { mutableIntStateOf(0) }

    var localSubtitles by remember(currentVideoUrl) { mutableStateOf<List<StremioSubtitle>>(emptyList()) }
    val allSubtitles = remember(currentInitialSubtitles, localSubtitles) {
        (currentInitialSubtitles + localSubtitles).distinctBy { it.url }
    }
    var subtitleTrackOptions by remember { mutableStateOf<List<SubtitleTrackOption>>(emptyList()) }
    var subtitlesDisabled by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showEpisodesDrawer by remember { mutableStateOf(false) }
    var showChannelsDrawer by remember { mutableStateOf(false) }
    var resumeApplied by remember(currentVideoUrl) { mutableStateOf(false) }

    val seasons by playerViewModel.seasons.collectAsState()
    val selectedSeason by playerViewModel.selectedSeason.collectAsState()
    val episodes by playerViewModel.episodes.collectAsState()
    val isLoadingEpisodes by playerViewModel.isLoadingEpisodes.collectAsState()
    val liveChannels by playerViewModel.filteredChannels.collectAsState()
    val channelSearchQuery by playerViewModel.channelSearchQuery.collectAsState()
    val isLoadingChannels by playerViewModel.isLoadingChannels.collectAsState()
    val isSwitchingSource by playerViewModel.isSwitchingSource.collectAsState()
    val switchError by playerViewModel.switchError.collectAsState()

    LaunchedEffect(movieId, itemType, isSeriesOrAnime, isLiveMode) {
        if (isLiveMode) {
            playerViewModel.initLiveChannelsContext()
        } else if (isSeriesOrAnime && movieId.isNotBlank()) {
            playerViewModel.initSeriesContext(
                movieId = movieId,
                itemType = itemType,
                imdbId = imdbId,
                initialSeason = currentSeasonNumber,
                fallbackTitle = movieTitle,
                fallbackPoster = posterUrl,
                fallbackBackdrop = backdropUrl
            )
        }
    }

    val resizeModes = remember {
        listOf(
            AspectRatioFrameLayout.RESIZE_MODE_FIT to "ملاءمة",
            AspectRatioFrameLayout.RESIZE_MODE_FILL to "ملء",
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "تكبير"
        )
    }

    val subtitleFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            localSubtitles = localSubtitles + StremioSubtitle(
                id = "local_${System.currentTimeMillis()}",
                url = uri.toString(),
                lang = "ملف محلي",
                addonName = "ملف خارجي"
            )
            subtitlesDisabled = false
        }
    }

    val player = remember(activeStreamUrl, isUrlAllowed, activeRequestHeaders) {
        if (!isUrlAllowed) {
            null
        } else {
            val defaultUa = activeRequestHeaders["User-Agent"]
                ?: activeRequestHeaders["user-agent"]
                ?: "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
            val httpFactory = DefaultHttpDataSource.Factory()
                .setUserAgent(defaultUa)
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(15_000)
                .setReadTimeoutMs(25_000)
                .apply {
                    if (activeRequestHeaders.isNotEmpty()) {
                        setDefaultRequestProperties(activeRequestHeaders)
                    }
                }
            val dataSourceFactory = DefaultDataSource.Factory(context, httpFactory)
            val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(mediaSourceFactory)
                .build()
        }
    }

    DisposableEffect(player, activity) {
        if (player == null) {
            onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
        } else {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }

                override fun onRenderedFirstFrame() {
                    hasRenderedFirstFrame = true
                }

                override fun onPlaybackStateChanged(state: Int) {
                    isBuffering = state == Player.STATE_BUFFERING
                    if (state == Player.STATE_READY || state == Player.STATE_ENDED) {
                        duration = player.duration.coerceAtLeast(0L)
                        detectedLiveWindow = player.isCurrentMediaItemLive
                    }
                }

                override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                    detectedLiveWindow = player.isCurrentMediaItemLive
                }

                override fun onTracksChanged(tracks: Tracks) {
                    subtitleTrackOptions = extractSubtitleTracks(tracks)
                }

                override fun onPlayerError(error: PlaybackException) {
                    if (isLiveMode && !forceHlsMime && (
                            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
                                error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED
                            )
                    ) {
                        forceHlsMime = true
                        playbackError = null
                        return
                    }
                    if (activeCandidateIndex + 1 < playableCandidates.size) {
                        activeCandidateIndex += 1
                        playbackError = null
                        return
                    }
                    isPlaying = false
                    isBuffering = false
                    playbackError = "تعذر تشغيل هذا البث (${error.errorCodeName}). تحقق من الرابط أو جرّب مصدراً آخر."
                }
            }
            player.addListener(listener)
            onDispose {
                if (!isLiveMode && movieId.isNotBlank() && activeStreamUrl.isNotBlank() && !isMagnetOnly) {
                    historyViewModel.saveProgress(
                        movieId,
                        currentTitle,
                        activeStreamUrl,
                        player.currentPosition,
                        player.duration,
                        currentPosterUrl,
                        itemType,
                        currentBackdropUrl,
                        currentEpisodeLabel
                    )
                }
                player.removeListener(listener)
                player.release()
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    LaunchedEffect(player, activeStreamUrl, allSubtitles, forceHlsMime, isLiveMode) {
        if (player == null) return@LaunchedEffect
        try {
            val savedPos = if (isLiveMode || skipInitialResume) {
                0L
            } else if (resumeApplied) {
                player.currentPosition.coerceAtLeast(0L)
            } else if (movieId.isNotBlank()) {
                historyViewModel.resumePositionMillis(movieId, itemType)
            } else {
                0L
            }

            val subtitleConfigs = allSubtitles.mapNotNull { sub ->
                val subUrl = sub.url?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                val mimeType = inferSubtitleMimeType(subUrl)
                val label = listOfNotNull(
                    sub.lang?.takeIf(String::isNotBlank),
                    sub.addonName?.takeIf(String::isNotBlank)
                ).joinToString(" • ").ifBlank { "ترجمة" }

                MediaItem.SubtitleConfiguration.Builder(Uri.parse(subUrl))
                    .setMimeType(mimeType)
                    .setLanguage(sub.lang?.take(12) ?: "ar")
                    .setLabel(label)
                    .setSelectionFlags(
                        if (sub.lang?.contains("ar", ignoreCase = true) == true) C.SELECTION_FLAG_DEFAULT else 0
                    )
                    .build()
            }

            val mediaItemBuilder = MediaItem.Builder()
                .setUri(Uri.parse(activeStreamUrl))
                .setSubtitleConfigurations(subtitleConfigs)

            val lowerUrl = activeStreamUrl.lowercase(Locale.ROOT)
            when {
                forceHlsMime || ".m3u8" in lowerUrl || "m3u8" in lowerUrl -> {
                    mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
                }
                ".mpd" in lowerUrl -> {
                    mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_MPD)
                }
            }
            if (isLiveMode) {
                mediaItemBuilder.setLiveConfiguration(
                    MediaItem.LiveConfiguration.Builder()
                        .setMaxPlaybackSpeed(1.02f)
                        .build()
                )
            }

            player.setMediaItem(mediaItemBuilder.build())
            player.prepare()
            if (savedPos > 0L && !isLiveMode) {
                player.seekTo(savedPos)
            }
            resumeApplied = true
            player.playWhenReady = true
        } catch (_: Exception) {
            playbackError = "تعذر تهيئة مشغل الوسائط."
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, showEpisodesDrawer, showChannelsDrawer) {
        if (controlsVisible && isPlaying && !showEpisodesDrawer && !showChannelsDrawer) {
            delay(4_000L)
            controlsVisible = false
        }
    }

    LaunchedEffect(player, movieId, activeStreamUrl, isLiveMode, currentTitle, currentEpisodeLabel) {
        val activePlayer = player ?: return@LaunchedEffect
        while (true) {
            currentPosition = activePlayer.currentPosition.coerceAtLeast(0L)
            duration = activePlayer.duration.coerceAtLeast(0L)
            if (!isLiveMode && activePlayer.isPlaying && movieId.isNotBlank() && activeStreamUrl.isNotBlank()) {
                historyViewModel.saveProgress(
                    movieId,
                    currentTitle,
                    activeStreamUrl,
                    currentPosition,
                    duration,
                    currentPosterUrl,
                    itemType,
                    currentBackdropUrl,
                    currentEpisodeLabel
                )
            }
            delay(5_000L)
        }
    }

    if (showSubtitleDialog && player != null) {
        AlertDialog(
            onDismissRequest = { showSubtitleDialog = false },
            containerColor = BackgroundSecondary,
            title = { Text("الترجمة (Subtitles)", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(240.dp)) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        subtitlesDisabled = true
                                        player.trackSelectionParameters = player.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                            .build()
                                        showSubtitleDialog = false
                                    }
                                    .padding(vertical = 10.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("إيقاف الترجمة", color = TextPrimary, modifier = Modifier.weight(1f))
                                if (subtitlesDisabled) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = PrimaryRed)
                                }
                            }
                        }
                        if (subtitleTrackOptions.isEmpty()) {
                            item {
                                Text(
                                    text = "لا توجد مسارات ترجمة محملة حالياً. يمكنك اختيار ملف ترجمة من جهازك أدناه.",
                                    color = TextSecondary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        } else {
                            items(subtitleTrackOptions, key = { it.id }) { option ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            subtitlesDisabled = false
                                            val group = player.currentTracks.groups.getOrNull(option.groupIndex)
                                            if (group != null) {
                                                player.trackSelectionParameters = player.trackSelectionParameters
                                                    .buildUpon()
                                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                                    .setOverrideForType(
                                                        TrackSelectionOverride(
                                                            group.mediaTrackGroup,
                                                            listOf(option.trackIndex)
                                                        )
                                                    )
                                                    .build()
                                            }
                                            showSubtitleDialog = false
                                        }
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(option.label, color = TextPrimary, modifier = Modifier.weight(1f))
                                    if (!subtitlesDisabled && option.isSelected) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = PrimaryRed)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            subtitleFileLauncher.launch(arrayOf("*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = PrimaryRed)
                        Spacer(Modifier.width(6.dp))
                        Text("اختيار ملف ترجمة (.srt / .vtt)", color = TextPrimary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSubtitleDialog = false }) {
                    Text("إغلاق", color = PrimaryRed)
                }
            }
        )
    }

    if (showSpeedDialog && player != null) {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = BackgroundSecondary,
            title = { Text("سرعة التشغيل", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    speeds.forEach { speed ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    playbackSpeed = speed
                                    player.setPlaybackSpeed(speed)
                                    showSpeedDialog = false
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${speed}x", color = TextPrimary, modifier = Modifier.weight(1f))
                            if (playbackSpeed == speed) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = PrimaryRed)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpeedDialog = false }) {
                    Text("إغلاق", color = PrimaryRed)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { controlsVisible = !controlsVisible }
    ) {
        if (player != null) {
            val activeResizeMode = resizeModes[resizeModeIndex].first
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        useController = false
                        resizeMode = activeResizeMode
                        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                        layoutParams = ViewGroup.LayoutParams(-1, -1)
                    }
                },
                update = {
                    it.player = player
                    it.resizeMode = activeResizeMode
                }
            )
        }

        // Blurred Poster / Channel Logo Backdrop while video loads before first frame
        PlayerLoadingBackdrop(
            visible = isUrlAllowed && !isMagnetOnly && playbackError == null && !hasRenderedFirstFrame,
            title = currentTitle,
            posterUrl = currentPosterUrl,
            backdropUrl = currentBackdropUrl,
            episodeLabel = currentEpisodeLabel,
            isLiveMode = isLiveMode
        )

        // Top Bar
        AnimatedVisibility(
            visible = controlsVisible || !isUrlAllowed || playbackError != null || !hasRenderedFirstFrame,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (!isLiveMode && player != null && movieId.isNotBlank() && activeStreamUrl.isNotBlank() && !isMagnetOnly) {
                            historyViewModel.saveProgress(
                                movieId,
                                currentTitle,
                                activeStreamUrl,
                                player.currentPosition,
                                player.duration,
                                currentPosterUrl,
                                itemType,
                                currentBackdropUrl,
                                currentEpisodeLabel
                            )
                        }
                        onBackClick()
                    },
                    modifier = Modifier.testTag("player_back_button")
                ) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                }
                Text(
                    text = currentTitle.ifBlank { "مشغل CineStream" },
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                )

                // Quick Channels button for Live TV
                if (isLiveMode) {
                    Surface(
                        color = PrimaryRed.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                playerViewModel.clearSwitchError()
                                showChannelsDrawer = true
                            }
                            .testTag("player_channels_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LiveTv,
                                contentDescription = "القنوات",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "القنوات",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    LiveBadgePill(modifier = Modifier.padding(end = 4.dp))
                } else if (isSeriesOrAnime && (seasons.isNotEmpty() || movieId.isNotBlank())) {
                    // Quick Episodes button for Series & Anime
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                playerViewModel.clearSwitchError()
                                showEpisodesDrawer = true
                            }
                            .testTag("player_episodes_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VideoLibrary,
                                contentDescription = "الحلقات",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "الحلقات",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (player != null) {
                    if (!isLiveMode) {
                        IconButton(
                            onClick = { showSubtitleDialog = true },
                            modifier = Modifier.testTag("player_subtitles_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Subtitles,
                                contentDescription = "الترجمة",
                                tint = if (allSubtitles.isNotEmpty() || subtitleTrackOptions.isNotEmpty()) PrimaryRed else Color.White
                            )
                        }
                        IconButton(
                            onClick = { showSpeedDialog = true },
                            modifier = Modifier.testTag("player_speed_button")
                        ) {
                            Icon(Icons.Filled.Speed, contentDescription = "السرعة", tint = Color.White)
                        }
                    }
                    IconButton(
                        onClick = { resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size },
                        modifier = Modifier.testTag("player_resize_button")
                    ) {
                        Icon(Icons.Filled.AspectRatio, contentDescription = "نسبة العرض", tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            isFullscreen = !isFullscreen
                            activity?.requestedOrientation = if (isFullscreen) {
                                ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            }
                        },
                        modifier = Modifier.testTag("player_fullscreen_button")
                    ) {
                        Icon(
                            if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                            contentDescription = "ملء الشاشة",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Persistent subtle LIVE corner badge when top controls fade out
        if (isLiveMode && !controlsVisible && playbackError == null && !showChannelsDrawer) {
            LiveBadgePill(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
            )
        }

        // Error / Magnet state
        if (isMagnetOnly) {
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                color = BackgroundSecondary,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "رابط Torrent / Magnet",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "هذا المصدر يعتمد على بروتوكول Magnet P2P. يمكنك فتحه في تطبيق تورنت خارجي أو ربط Stremio Streaming Server في الإعدادات لتشغيله مباشرة.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Magnet URI", magnetUri ?: activeStreamUrl))
                            Toast.makeText(context, "تم نسخ رابط Magnet", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = TextPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text("نسخ", color = TextPrimary)
                        }
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(magnetUri ?: activeStreamUrl))
                                runCatching { context.startActivity(intent) }.onFailure {
                                    Toast.makeText(context, "لا يوجد تطبيق مثبت لفتح Magnet", Toast.LENGTH_LONG).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                        ) {
                            Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = Color.White)
                            Spacer(Modifier.width(6.dp))
                            Text("فتح خارجياً", color = Color.White)
                        }
                    }
                }
            }
        } else if (!isUrlAllowed || playbackError != null) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = playbackError ?: "رابط البث غير صالح أو غير مدعوم.",
                    color = Color.White
                )
                if (isUrlAllowed) {
                    Button(
                        onClick = {
                            playbackError = null
                            hasRenderedFirstFrame = false
                            player?.let {
                                it.prepare()
                                it.playWhenReady = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                    ) {
                        Text("إعادة المحاولة", color = Color.White)
                    }
                }
            }
        } else {
            // Show buffering spinner mid-playback (after first frame has rendered)
            if (isBuffering && hasRenderedFirstFrame) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = PrimaryRed
                )
            }

            // Center transport buttons (once video frame is visible)
            AnimatedVisibility(
                visible = controlsVisible && hasRenderedFirstFrame && !isBuffering && !showEpisodesDrawer && !showChannelsDrawer,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    if (!isLiveMode) {
                        IconButton(
                            onClick = {
                                player?.let {
                                    it.seekTo((it.currentPosition - 10_000L).coerceAtLeast(0L))
                                }
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        ) {
                            Icon(Icons.Filled.Replay10, contentDescription = "ترجيع 10 ثوانٍ", tint = Color.White)
                        }
                    }
                    IconButton(
                        onClick = {
                            player?.let { if (it.isPlaying) it.pause() else it.play() }
                        },
                        modifier = Modifier
                            .size(64.dp)
                            .background(PrimaryRed, CircleShape)
                            .testTag("player_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    if (!isLiveMode) {
                        IconButton(
                            onClick = {
                                player?.let {
                                    val target = it.currentPosition + 10_000L
                                    it.seekTo(if (duration > 0L) target.coerceAtMost(duration) else target)
                                }
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        ) {
                            Icon(Icons.Filled.Forward10, contentDescription = "تقديم 10 ثوانٍ", tint = Color.White)
                        }
                    }
                }
            }

            // Bottom seek bar
            AnimatedVisibility(
                visible = controlsVisible && !showEpisodesDrawer && !showChannelsDrawer,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.65f))
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    if (!isLiveMode) {
                        Slider(
                            value = if (duration > 0L) (currentPosition.toFloat() / duration).coerceIn(0f, 1f) else 0f,
                            onValueChange = { fraction ->
                                if (duration > 0L) {
                                    currentPosition = (fraction * duration).toLong()
                                    player?.seekTo(currentPosition)
                                }
                            },
                            enabled = duration > 0L,
                            colors = SliderDefaults.colors(
                                thumbColor = PrimaryRed,
                                activeTrackColor = PrimaryRed,
                                inactiveTrackColor = BackgroundTertiary
                            )
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { player?.let { if (it.isPlaying) it.pause() else it.play() } }) {
                            Icon(
                                if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = "تشغيل أو إيقاف",
                                tint = Color.White
                            )
                        }
                        if (isLiveMode) {
                            TextButton(onClick = { player?.seekToDefaultPosition() }) {
                                Text(
                                    text = "• بث مباشر",
                                    color = PrimaryRed,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(Modifier.weight(1f))
                        } else {
                            Text(
                                text = "${formatTime(currentPosition)} / ${formatTime(duration)}",
                                color = Color.White,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = resizeModes[resizeModeIndex].second,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        IconButton(onClick = {
                            isMuted = !isMuted
                            player?.volume = if (isMuted) 0f else 1f
                        }) {
                            Icon(
                                if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                contentDescription = "الصوت",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Quick Episodes Overlay Drawer (Series & Anime)
        EpisodesPlayerDrawer(
            visible = showEpisodesDrawer,
            seasons = seasons,
            selectedSeason = selectedSeason,
            episodes = episodes,
            currentSeasonNumber = currentSeasonNumber,
            currentEpisodeNumber = currentEpisodeNumber,
            isLoadingEpisodes = isLoadingEpisodes,
            isSwitching = isSwitchingSource,
            switchError = switchError,
            onSelectSeason = playerViewModel::selectSeason,
            onSelectEpisode = { episode ->
                playerViewModel.switchToEpisode(episode) { switched ->
                    skipInitialResume = true
                    hasRenderedFirstFrame = false
                    playbackError = null
                    currentVideoUrl = switched.streamUrl
                    currentTitle = switched.title
                    currentPosterUrl = switched.posterUrl
                    currentBackdropUrl = switched.backdropUrl
                    currentEpisodeLabel = switched.episodeLabel
                    currentSeasonNumber = switched.seasonNumber
                    currentEpisodeNumber = switched.episodeNumber
                    currentInitialSubtitles = switched.subtitles
                    currentHeaders = switched.requestHeaders
                    currentFallbackStreams = switched.fallbackStreams
                    activeCandidateIndex = 0
                    showEpisodesDrawer = false
                }
            },
            onDismiss = { showEpisodesDrawer = false }
        )

        // Quick Live Channels Overlay Drawer (Live TV)
        ChannelsPlayerDrawer(
            visible = showChannelsDrawer,
            channels = liveChannels,
            searchQuery = channelSearchQuery,
            currentChannelId = currentChannelId,
            currentTitle = currentTitle,
            isLoadingChannels = isLoadingChannels,
            isSwitching = isSwitchingSource,
            switchError = switchError,
            onSearchChange = playerViewModel::updateChannelSearch,
            onSelectChannel = { channel ->
                playerViewModel.switchToChannel(channel) { switched ->
                    skipInitialResume = true
                    hasRenderedFirstFrame = false
                    playbackError = null
                    currentVideoUrl = switched.streamUrl
                    currentTitle = switched.channelName
                    currentPosterUrl = switched.logoUrl
                    currentBackdropUrl = switched.backdropUrl
                    currentEpisodeLabel = switched.addonName
                    currentChannelId = switched.channelId
                    currentInitialSubtitles = switched.subtitles
                    currentHeaders = switched.requestHeaders
                    currentFallbackStreams = switched.fallbackStreams
                    activeCandidateIndex = 0
                    showChannelsDrawer = false
                }
            },
            onDismiss = { showChannelsDrawer = false }
        )
    }
}

@Composable
private fun LiveBadgePill(modifier: Modifier = Modifier) {
    val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )
    Surface(
        modifier = modifier.testTag("player_live_badge"),
        color = PrimaryRed,
        shape = RoundedCornerShape(50),
        shadowElevation = 6.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(Color.White)
            )
            Text(
                text = "مباشر LIVE",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

private fun parseSeasonEpisodePair(raw: String): Pair<Int, Int>? {
    val match = Regex("S(\\d{1,2})\\s*E(\\d{1,3})", RegexOption.IGNORE_CASE).find(raw) ?: return null
    val s = match.groupValues[1].toIntOrNull() ?: return null
    val e = match.groupValues[2].toIntOrNull() ?: return null
    return s to e
}

private fun extractSubtitleTracks(tracks: Tracks): List<SubtitleTrackOption> {
    val result = mutableListOf<SubtitleTrackOption>()
    tracks.groups.forEachIndexed { groupIdx, group ->
        if (group.type == C.TRACK_TYPE_TEXT) {
            for (trackIdx in 0 until group.length) {
                val format = group.getTrackFormat(trackIdx)
                val label = format.label?.takeIf(String::isNotBlank)
                    ?: format.language?.takeIf(String::isNotBlank)
                    ?: "ترجمة ${result.size + 1}"
                result += SubtitleTrackOption(
                    id = "${groupIdx}_$trackIdx",
                    label = label,
                    groupIndex = groupIdx,
                    trackIndex = trackIdx,
                    isSelected = group.isTrackSelected(trackIdx)
                )
            }
        }
    }
    return result
}

private fun inferSubtitleMimeType(url: String): String {
    val lower = url.lowercase(Locale.ROOT)
    return when {
        ".vtt" in lower -> MimeTypes.TEXT_VTT
        ".ass" in lower || ".ssa" in lower -> MimeTypes.TEXT_SSA
        ".ttml" in lower || ".dfxp" in lower -> MimeTypes.APPLICATION_TTML
        else -> MimeTypes.APPLICATION_SUBRIP
    }
}

private fun isSafeVideoUrl(raw: String): Boolean = if (raw.isBlank() || raw.length > 4096) false else runCatching {
    val uri = Uri.parse(raw)
    (uri.scheme == "https" || uri.scheme == "http") && !uri.host.isNullOrBlank() && uri.userInfo == null
}.getOrDefault(false)

internal fun formatTime(milliseconds: Long): String {
    val safe = milliseconds.coerceAtLeast(0L)
    val seconds = safe / 1000 % 60
    val minutes = safe / 60000 % 60
    val hours = safe / 3600000
    return if (hours > 0) String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    else String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
