package com.cinemahub.app.presentation.screens.player

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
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
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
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
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.data.preferences.PlaybackPositionStore
import com.cinemahub.app.presentation.viewmodel.PlayerViewModel
import com.cinemahub.app.presentation.viewmodel.WatchHistoryViewModel
import com.cinemahub.app.torrent.TorrentMetadataException
import com.cinemahub.app.torrent.TorrentNetworkGuard
import com.cinemahub.app.torrent.TorrentService
import com.cinemahub.app.torrent.TorrentStreamer
import com.cinemahub.app.ui.localization.AppStrings
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.localization.directionalBackIcon
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.BackgroundTertiary
import com.cinemahub.app.ui.theme.ErrorColor
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    val strings = LocalAppStrings.current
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

    val activeMagnetSource = remember(activeStreamUrl, magnetUri) {
        when {
            activeStreamUrl.startsWith("magnet:", ignoreCase = true) -> activeStreamUrl
            activeStreamUrl.isBlank() && !magnetUri.isNullOrBlank() &&
                magnetUri.startsWith("magnet:", ignoreCase = true) -> magnetUri
            else -> null
        }
    }
    val isTorrentSource = activeMagnetSource != null

    var resolvedTorrentStreamUrl by remember(activeMagnetSource) { mutableStateOf<String?>(null) }
    var isPreparingTorrent by remember(activeMagnetSource) { mutableStateOf(false) }
    var torrentProgress by remember(activeMagnetSource) { mutableFloatStateOf(0f) }
    var torrentPrepareError by remember(activeMagnetSource) { mutableStateOf<String?>(null) }
    var torrentRetryNonce by remember(activeMagnetSource) { mutableIntStateOf(0) }
    var notificationPermissionRequested by remember(activeMagnetSource) { mutableStateOf(false) }

    val effectivePlayUrl = if (isTorrentSource) resolvedTorrentStreamUrl.orEmpty() else activeStreamUrl
    val isUrlAllowed = remember(effectivePlayUrl, isTorrentSource, resolvedTorrentStreamUrl) {
        if (isTorrentSource) resolvedTorrentStreamUrl != null && isSafeVideoUrl(effectivePlayUrl)
        else isSafeVideoUrl(effectivePlayUrl)
    }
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
    var hasRenderedFirstFrame by remember(activeStreamUrl, torrentRetryNonce) { mutableStateOf(false) }
    var playbackError by remember(activeStreamUrl, torrentRetryNonce) { mutableStateOf<String?>(null) }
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
    var showSubtitleSettingsDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showEpisodesDrawer by remember { mutableStateOf(false) }
    var showChannelsDrawer by remember { mutableStateOf(false) }
    var isScreenLocked by remember { mutableStateOf(false) }
    var showUnlockPrompt by remember { mutableStateOf(false) }
    var unlockPromptToken by remember { mutableIntStateOf(0) }
    val playbackPositionKey = remember(
        movieId,
        itemType,
        imdbId,
        currentTitle,
        currentSeasonNumber,
        currentEpisodeNumber,
        currentEpisodeLabel,
        currentVideoUrl,
        isLiveMode
    ) {
        PlaybackPositionStore.buildKey(
            itemId = movieId,
            itemType = itemType,
            seasonNumber = currentSeasonNumber,
            episodeNumber = currentEpisodeNumber,
            episodeLabel = currentEpisodeLabel,
            title = currentTitle,
            imdbId = imdbId,
            videoUrl = currentVideoUrl,
            isLiveStream = isLiveMode
        )
    }
    var pendingResumePositionMs by remember(playbackPositionKey) { mutableStateOf<Long?>(null) }
    var resumeDecisionResolved by remember(playbackPositionKey) { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val savedSubtitlePrefs by CinemaHubPreferences.observeSubtitleStyle(context)
        .collectAsState(initial = CinemaHubPreferences.SubtitleStyleData())
    val subtitleStyle = remember(savedSubtitlePrefs) {
        PlayerSubtitleStyle.fromPrefs(savedSubtitlePrefs)
    }

    val currentView = LocalView.current
    val shouldKeepScreenOn = isPlaying || (isBuffering && playbackError == null)
    DisposableEffect(currentView, shouldKeepScreenOn) {
        currentView.keepScreenOn = shouldKeepScreenOn
        onDispose {
            currentView.keepScreenOn = false
        }
    }

    val gestureState = rememberPlayerGestureState(activity)

    LaunchedEffect(isScreenLocked, showUnlockPrompt, unlockPromptToken) {
        if (isScreenLocked && showUnlockPrompt) {
            delay(2_500L)
            showUnlockPrompt = false
        }
    }

    val seasons by playerViewModel.seasons.collectAsState()
    val selectedSeason by playerViewModel.selectedSeason.collectAsState()
    val episodes by playerViewModel.filteredEpisodes.collectAsState()
    val seriesBackdropUrl by playerViewModel.seriesBackdropUrl.collectAsState()
    val seriesPosterUrl by playerViewModel.seriesPosterUrl.collectAsState()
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

    val resizeModes = remember(strings) {
        listOf(
            AspectRatioFrameLayout.RESIZE_MODE_FIT to strings.playerAspectFit,
            AspectRatioFrameLayout.RESIZE_MODE_FILL to strings.playerAspectFill,
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM to strings.playerAspectZoom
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
                lang = strings.playerLocalFileLabel,
                addonName = if (strings.isRtl) "ملف خارجي" else "External"
            )
            subtitlesDisabled = false
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Continue preparing torrent regardless of permission outcome so playback stays unblocked
        torrentRetryNonce += 1
    }

    val httpDataSourceFactory = remember {
        DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(25_000)
    }

    val exoPlayer = remember(context) {
        val dataSourceFactory = DefaultDataSource.Factory(context, httpDataSourceFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
    }
    val canPrepareStream = isUrlAllowed
    val player: ExoPlayer? = if (canPrepareStream) exoPlayer else null

    val latestIsLiveMode by rememberUpdatedState(isLiveMode)
    val latestPlayableCandidates by rememberUpdatedState(playableCandidates)
    val latestActiveCandidateIndex by rememberUpdatedState(activeCandidateIndex)
    val latestForceHlsMime by rememberUpdatedState(forceHlsMime)
    val latestMovieId by rememberUpdatedState(movieId)
    val latestActiveStreamUrl by rememberUpdatedState(activeStreamUrl)
    val latestIsTorrentSource by rememberUpdatedState(isTorrentSource)
    val latestCurrentTitle by rememberUpdatedState(currentTitle)
    val latestCurrentPosterUrl by rememberUpdatedState(currentPosterUrl)
    val latestCurrentBackdropUrl by rememberUpdatedState(currentBackdropUrl)
    val latestCurrentEpisodeLabel by rememberUpdatedState(currentEpisodeLabel)
    val latestItemType by rememberUpdatedState(itemType)
    val latestPlaybackPositionKey by rememberUpdatedState(playbackPositionKey)
    val latestPendingResumePositionMs by rememberUpdatedState(pendingResumePositionMs)
    val latestActivity by rememberUpdatedState(activity)
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(Unit) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing && !latestIsLiveMode && latestPendingResumePositionMs == null) {
                    PlaybackPositionStore.savePosition(
                        context = context,
                        key = latestPlaybackPositionKey,
                        positionMs = exoPlayer.currentPosition,
                        durationMs = exoPlayer.duration
                    )
                }
            }

            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY || state == Player.STATE_ENDED) {
                    duration = exoPlayer.duration.coerceAtLeast(0L)
                    detectedLiveWindow = exoPlayer.isCurrentMediaItemLive
                }
                if (state == Player.STATE_ENDED && !latestIsLiveMode && latestPendingResumePositionMs == null) {
                    PlaybackPositionStore.clearPosition(context, latestPlaybackPositionKey)
                }
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                detectedLiveWindow = exoPlayer.isCurrentMediaItemLive
            }

            override fun onTracksChanged(tracks: Tracks) {
                subtitleTrackOptions = extractSubtitleTracks(tracks)
            }

            override fun onPlayerError(error: PlaybackException) {
                if (latestIsLiveMode && !latestForceHlsMime && (
                        error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED ||
                            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED
                        )
                ) {
                    forceHlsMime = true
                    playbackError = null
                    return
                }
                if (latestActiveCandidateIndex + 1 < latestPlayableCandidates.size) {
                    activeCandidateIndex = latestActiveCandidateIndex + 1
                    playbackError = null
                    return
                }
                isPlaying = false
                isBuffering = false
                playbackError = "${AppStrings.current().playerErrorTitle} (${error.errorCodeName})"
            }
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                val posMs = exoPlayer.currentPosition
                val durMs = exoPlayer.duration
                if (!latestIsLiveMode && latestPendingResumePositionMs == null) {
                    PlaybackPositionStore.savePosition(
                        context = context,
                        key = latestPlaybackPositionKey,
                        positionMs = posMs,
                        durationMs = durMs
                    )
                    if (latestMovieId.isNotBlank() && latestActiveStreamUrl.isNotBlank()) {
                        historyViewModel.saveProgress(
                            latestMovieId,
                            latestCurrentTitle,
                            latestActiveStreamUrl,
                            posMs,
                            durMs,
                            latestCurrentPosterUrl,
                            latestItemType,
                            latestCurrentBackdropUrl,
                            latestCurrentEpisodeLabel
                        )
                    }
                }
                if (exoPlayer.isPlaying) {
                    exoPlayer.pause()
                }
            }
        }
        exoPlayer.addListener(listener)
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            val posMs = exoPlayer.currentPosition
            val durMs = exoPlayer.duration
            if (!latestIsLiveMode && latestPendingResumePositionMs == null) {
                PlaybackPositionStore.savePosition(
                    context = context,
                    key = latestPlaybackPositionKey,
                    positionMs = posMs,
                    durationMs = durMs
                )
                if (latestMovieId.isNotBlank() && latestActiveStreamUrl.isNotBlank()) {
                    historyViewModel.saveProgress(
                        latestMovieId,
                        latestCurrentTitle,
                        latestActiveStreamUrl,
                        posMs,
                        durMs,
                        latestCurrentPosterUrl,
                        latestItemType,
                        latestCurrentBackdropUrl,
                        latestCurrentEpisodeLabel
                    )
                }
            }
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            exoPlayer.release()
            TorrentStreamer.stop()
            runCatching { context.stopService(Intent(context, TorrentService::class.java)) }
            playerViewModel.cancelOngoingLoads()
            latestActivity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    var isExiting by remember { mutableStateOf(false) }
    val exitPlayerSafely: () -> Unit = exit@{
        if (isExiting) return@exit
        isExiting = true
        val posMs = exoPlayer.currentPosition
        val durMs = exoPlayer.duration
        if (!isLiveMode && pendingResumePositionMs == null) {
            PlaybackPositionStore.savePosition(
                context = context,
                key = playbackPositionKey,
                positionMs = posMs,
                durationMs = durMs
            )
            if (movieId.isNotBlank() && activeStreamUrl.isNotBlank()) {
                historyViewModel.saveProgress(
                    movieId,
                    currentTitle,
                    activeStreamUrl,
                    posMs,
                    durMs,
                    currentPosterUrl,
                    itemType,
                    currentBackdropUrl,
                    currentEpisodeLabel
                )
            }
        }
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        TorrentStreamer.stop()
        runCatching { context.stopService(Intent(context, TorrentService::class.java)) }
        playerViewModel.cancelOngoingLoads()
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        onBackClick()
    }

    BackHandler {
        when {
            isScreenLocked -> {
                showUnlockPrompt = true
                unlockPromptToken += 1
            }
            showChannelsDrawer -> showChannelsDrawer = false
            showEpisodesDrawer -> showEpisodesDrawer = false
            showSubtitleSettingsDialog -> showSubtitleSettingsDialog = false
            showSubtitleDialog -> showSubtitleDialog = false
            showSpeedDialog -> showSpeedDialog = false
            else -> exitPlayerSafely()
        }
    }

    LaunchedEffect(activeMagnetSource, torrentRetryNonce) {
        val magnet = activeMagnetSource
        if (magnet == null) {
            isPreparingTorrent = false
            torrentPrepareError = null
            resolvedTorrentStreamUrl = null
            TorrentStreamer.stop()
            runCatching { context.stopService(Intent(context, TorrentService::class.java)) }
            return@LaunchedEffect
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationPermissionRequested &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionRequested = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return@LaunchedEffect
        }

        torrentPrepareError = null
        resolvedTorrentStreamUrl = null
        torrentProgress = 0f
        isPreparingTorrent = true

        val wifiOnly = CinemaHubPreferences.isWifiOnlyDownloads(context)
        if (wifiOnly && !TorrentNetworkGuard.isOnWifiOrUnmeteredLan(context)) {
            isPreparingTorrent = false
            torrentPrepareError = AppStrings.current().torrentWifiOnlyBlockedError
            TorrentStreamer.stop()
            runCatching { context.stopService(Intent(context, TorrentService::class.java)) }
            return@LaunchedEffect
        }

        runCatching {
            ContextCompat.startForegroundService(context, Intent(context, TorrentService::class.java))
        }

        val prepareJob = lifecycleOwner.lifecycleScope.launch {
            try {
                val localStreamUrl = withContext(Dispatchers.IO) {
                    TorrentStreamer.prepare(magnet, context.cacheDir)
                }
                resolvedTorrentStreamUrl = localStreamUrl
                isPreparingTorrent = false
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (metaError: TorrentMetadataException) {
                isPreparingTorrent = false
                val currentStrings = AppStrings.current()
                torrentPrepareError = if (metaError.isTimeout) {
                    currentStrings.torrentTimeoutError
                } else {
                    metaError.message?.takeIf(String::isNotBlank) ?: currentStrings.torrentMetadataFailedError
                }
                TorrentStreamer.stop()
                runCatching { context.stopService(Intent(context, TorrentService::class.java)) }
            } catch (err: Exception) {
                isPreparingTorrent = false
                torrentPrepareError = err.message?.takeIf(String::isNotBlank)
                    ?: AppStrings.current().torrentMetadataFailedError
                TorrentStreamer.stop()
                runCatching { context.stopService(Intent(context, TorrentService::class.java)) }
            }
        }

        try {
            while (prepareJob.isActive) {
                torrentProgress = TorrentStreamer.progress()
                delay(300L)
            }
            prepareJob.join()
            while (torrentPrepareError == null && !hasRenderedFirstFrame) {
                torrentProgress = TorrentStreamer.progress()
                delay(400L)
            }
        } finally {
            if (prepareJob.isActive) {
                prepareJob.cancel()
            }
        }
    }

    LaunchedEffect(
        effectivePlayUrl,
        playbackPositionKey,
        activeRequestHeaders,
        allSubtitles,
        forceHlsMime,
        isLiveMode,
        isUrlAllowed,
        isTorrentSource
    ) {
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        if (!isUrlAllowed || effectivePlayUrl.isBlank()) {
            return@LaunchedEffect
        }
        try {
            val defaultUa = activeRequestHeaders["User-Agent"]
                ?: activeRequestHeaders["user-agent"]
                ?: "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
            httpDataSourceFactory.setUserAgent(defaultUa)
            httpDataSourceFactory.setDefaultRequestProperties(activeRequestHeaders)
            httpDataSourceFactory.setReadTimeoutMs(if (isTorrentSource) 130_000 else 25_000)

            var midPlaybackSeekMs = 0L
            var shouldAwaitResumePrompt = false
            if (isLiveMode) {
                pendingResumePositionMs = null
                resumeDecisionResolved = true
            } else if (resumeDecisionResolved) {
                midPlaybackSeekMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            } else if (pendingResumePositionMs != null) {
                shouldAwaitResumePrompt = true
            } else {
                val storedMs = withContext(Dispatchers.IO) {
                    PlaybackPositionStore.getPositionMs(context, playbackPositionKey)
                }
                val savedPos = if (storedMs >= PlaybackPositionStore.MIN_RESUME_POSITION_MS) {
                    storedMs
                } else if (movieId.isNotBlank()) {
                    historyViewModel.resumePositionMillisForEpisode(
                        itemId = movieId,
                        itemType = itemType,
                        seasonNumber = currentSeasonNumber,
                        episodeNumber = currentEpisodeNumber,
                        episodeLabel = currentEpisodeLabel
                    ).takeIf { it >= PlaybackPositionStore.MIN_RESUME_POSITION_MS } ?: 0L
                } else {
                    0L
                }
                if (savedPos >= PlaybackPositionStore.MIN_RESUME_POSITION_MS) {
                    pendingResumePositionMs = savedPos
                    shouldAwaitResumePrompt = true
                } else {
                    resumeDecisionResolved = true
                }
            }

            val subtitleConfigs = allSubtitles.mapNotNull { sub ->
                val subUrl = sub.url?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                val mimeType = inferSubtitleMimeType(subUrl)
                val label = listOfNotNull(
                    sub.lang?.takeIf(String::isNotBlank),
                    sub.addonName?.takeIf(String::isNotBlank)
                ).joinToString(" • ").ifBlank { strings.playerSubtitlesLabel }

                MediaItem.SubtitleConfiguration.Builder(Uri.parse(subUrl))
                    .setMimeType(mimeType)
                    .setLanguage(sub.lang?.take(12) ?: "ar")
                    .setLabel(label)
                    .setSelectionFlags(
                        if (sub.lang?.contains("ar", ignoreCase = true) == true) C.SELECTION_FLAG_DEFAULT else 0
                    )
                    .build()
            }

            val mediaItemBuilder = MediaItem.fromUri(Uri.parse(effectivePlayUrl)).buildUpon()
            if (subtitleConfigs.isNotEmpty()) {
                mediaItemBuilder.setSubtitleConfigurations(subtitleConfigs)
            }

            val lowerUrl = effectivePlayUrl.lowercase(Locale.ROOT)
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

            exoPlayer.setMediaItem(mediaItemBuilder.build())
            exoPlayer.prepare()
            if (midPlaybackSeekMs > 0L && !isLiveMode) {
                exoPlayer.seekTo(midPlaybackSeekMs)
            }
            exoPlayer.playWhenReady = !shouldAwaitResumePrompt
        } catch (_: Exception) {
            playbackError = strings.playerErrorTitle
        }
    }

    LaunchedEffect(controlsVisible, isPlaying, showEpisodesDrawer, showChannelsDrawer) {
        if (controlsVisible && isPlaying && !showEpisodesDrawer && !showChannelsDrawer) {
            delay(4_000L)
            controlsVisible = false
        }
    }

    LaunchedEffect(player, playbackPositionKey, movieId, activeStreamUrl, isLiveMode, currentTitle, currentEpisodeLabel) {
        val activePlayer = player ?: return@LaunchedEffect
        while (true) {
            currentPosition = activePlayer.currentPosition.coerceAtLeast(0L)
            duration = activePlayer.duration.coerceAtLeast(0L)
            if (!isLiveMode && pendingResumePositionMs == null && activePlayer.isPlaying) {
                PlaybackPositionStore.savePosition(
                    context = context,
                    key = playbackPositionKey,
                    positionMs = currentPosition,
                    durationMs = duration
                )
                if (movieId.isNotBlank() && activeStreamUrl.isNotBlank()) {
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
            }
            delay(5_000L)
        }
    }

    if (showSubtitleDialog && player != null) {
        AlertDialog(
            onDismissRequest = { showSubtitleDialog = false },
            containerColor = BackgroundSecondary,
            title = { Text(strings.playerSubtitlesSheetTitle, color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(240.dp)) {
                        item(key = "sub_disable", contentType = "subtitle_action") {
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
                                Text(strings.playerDisableSubtitles, color = TextPrimary, modifier = Modifier.weight(1f))
                                if (subtitlesDisabled) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = PrimaryRed)
                                }
                            }
                        }
                        if (subtitleTrackOptions.isEmpty()) {
                            item(key = "sub_empty", contentType = "subtitle_empty") {
                                Text(
                                    text = if (strings.isRtl) {
                                        "لا توجد مسارات ترجمة محملة حالياً. يمكنك اختيار ملف ترجمة من جهازك أدناه."
                                    } else {
                                        "No subtitle tracks loaded yet. You can open a subtitle file from your device below."
                                    },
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
                        Text(strings.playerOpenSubtitleFile, color = TextPrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            showSubtitleDialog = false
                            showSubtitleSettingsDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subtitle_dialog_open_appearance")
                    ) {
                        Icon(Icons.Filled.FormatSize, contentDescription = null, tint = PrimaryRed)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.subtitleSettingsTitle, color = TextPrimary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSubtitleDialog = false }) {
                    Text(strings.close, color = PrimaryRed)
                }
            }
        )
    }

    if (showSubtitleSettingsDialog && player != null) {
        SubtitleCustomizationDialog(
            currentStyle = subtitleStyle,
            onUpdateStyle = { updated ->
                coroutineScope.launch {
                    CinemaHubPreferences.setSubtitleStyle(
                        context = context,
                        sizeName = updated.size.name,
                        colorName = updated.color.name,
                        backgroundName = updated.background.name
                    )
                }
            },
            onDismiss = { showSubtitleSettingsDialog = false }
        )
    }

    if (showSpeedDialog && player != null) {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = BackgroundSecondary,
            title = { Text(strings.playerSpeedLabel, color = TextPrimary, fontWeight = FontWeight.Bold) },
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
                    Text(strings.close, color = PrimaryRed)
                }
            }
        )
    }

    val activeResumePromptMs = pendingResumePositionMs
    if (activeResumePromptMs != null &&
        !isLiveMode &&
        isUrlAllowed &&
        !isPreparingTorrent &&
        torrentPrepareError == null &&
        playbackError == null
    ) {
        val formattedResumeTime = remember(activeResumePromptMs) {
            PlaybackPositionStore.formatTimestamp(activeResumePromptMs)
        }
        AlertDialog(
            onDismissRequest = {
                pendingResumePositionMs = null
                resumeDecisionResolved = true
                exoPlayer.playWhenReady = true
                exoPlayer.play()
            },
            modifier = Modifier.testTag("player_resume_dialog"),
            containerColor = BackgroundSecondary,
            title = {
                Text(
                    text = strings.formatPlayerResumeQuestion(formattedResumeTime),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingResumePositionMs = null
                        resumeDecisionResolved = true
                        exoPlayer.seekTo(activeResumePromptMs)
                        currentPosition = activeResumePromptMs
                        exoPlayer.playWhenReady = true
                        exoPlayer.play()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed),
                    modifier = Modifier.testTag("player_resume_confirm_button")
                ) {
                    Text(strings.playerResumeConfirmButton, color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingResumePositionMs = null
                        resumeDecisionResolved = true
                        PlaybackPositionStore.clearPosition(context, playbackPositionKey)
                        exoPlayer.seekTo(0L)
                        currentPosition = 0L
                        exoPlayer.playWhenReady = true
                        exoPlayer.play()
                    },
                    modifier = Modifier.testTag("player_resume_restart_button")
                ) {
                    Text(strings.playerStartOverButton, color = TextPrimary)
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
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
                        applySubtitleStyleToView(subtitleView, subtitleStyle)
                        layoutParams = ViewGroup.LayoutParams(-1, -1)
                    }
                },
                update = {
                    it.player = player
                    it.resizeMode = activeResizeMode
                    applySubtitleStyleToView(it.subtitleView, subtitleStyle)
                },
                onRelease = {
                    it.player = null
                }
            )
        }

        // Blurred Poster / Channel Logo Backdrop while video loads before first frame
        PlayerLoadingBackdrop(
            visible = (isUrlAllowed || isTorrentSource) && torrentPrepareError == null && playbackError == null && !hasRenderedFirstFrame,
            title = currentTitle,
            posterUrl = currentPosterUrl,
            backdropUrl = currentBackdropUrl,
            episodeLabel = currentEpisodeLabel,
            isLiveMode = isLiveMode
        )

        // Touch Gesture Capture Layer (above video/backdrop, below transport controls & drawers)
        PlayerGestureCaptureSurface(
            gestureState = gestureState,
            enabled = !isScreenLocked &&
                pendingResumePositionMs == null &&
                !showEpisodesDrawer &&
                !showChannelsDrawer &&
                !showSubtitleDialog &&
                !showSubtitleSettingsDialog &&
                !showSpeedDialog &&
                !isPreparingTorrent &&
                torrentPrepareError == null &&
                isUrlAllowed &&
                playbackError == null,
            canSeek = !isLiveMode && canPrepareStream && playbackError == null,
            durationMs = duration,
            getCurrentPositionMs = { exoPlayer.currentPosition.coerceAtLeast(0L) },
            onSingleTap = { controlsVisible = !controlsVisible },
            onDoubleTapSeek = { deltaMs ->
                val active = player ?: return@PlayerGestureCaptureSurface
                val basePos = active.currentPosition.coerceAtLeast(0L)
                val rawTarget = (basePos + deltaMs).coerceAtLeast(0L)
                val clamped = if (duration > 0L) rawTarget.coerceAtMost(duration) else rawTarget
                active.seekTo(clamped)
                currentPosition = clamped
            },
            onHorizontalSeekCommit = { targetMs ->
                val active = player ?: return@PlayerGestureCaptureSurface
                val clamped = if (duration > 0L) targetMs.coerceIn(0L, duration) else targetMs.coerceAtLeast(0L)
                active.seekTo(clamped)
                currentPosition = clamped
            },
            onVolumeUnmuteIfNeeded = {
                if (isMuted) {
                    isMuted = false
                    exoPlayer.volume = 1f
                }
            }
        )

        // Top Bar
        AnimatedVisibility(
            visible = !isScreenLocked && (controlsVisible || !isUrlAllowed || isPreparingTorrent || torrentPrepareError != null || playbackError != null || !hasRenderedFirstFrame),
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
                    onClick = exitPlayerSafely,
                    modifier = Modifier.testTag("player_back_button")
                ) {
                    Icon(directionalBackIcon(), contentDescription = strings.back, tint = Color.White)
                }
                Text(
                    text = currentTitle.ifBlank { strings.playerFallbackTitle },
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
                                contentDescription = strings.playerChannelsButton,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.playerChannelsButton,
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
                                contentDescription = strings.playerEpisodesButton,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.playerEpisodesButton,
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
                                contentDescription = strings.playerSubtitlesLabel,
                                tint = if (allSubtitles.isNotEmpty() || subtitleTrackOptions.isNotEmpty()) PrimaryRed else Color.White
                            )
                        }
                        IconButton(
                            onClick = { showSpeedDialog = true },
                            modifier = Modifier.testTag("player_speed_button")
                        ) {
                            Icon(Icons.Filled.Speed, contentDescription = strings.playerSpeedLabel, tint = Color.White)
                        }
                    }
                    IconButton(
                        onClick = { resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size },
                        modifier = Modifier.testTag("player_resize_button")
                    ) {
                        Icon(Icons.Filled.AspectRatio, contentDescription = strings.playerAspectSheetTitle, tint = Color.White)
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
                            contentDescription = if (strings.isRtl) "ملء الشاشة" else "Fullscreen",
                            tint = Color.White
                        )
                    }
                }
            }
        }

        // Persistent subtle LIVE corner badge when top controls fade out
        if (isLiveMode && !controlsVisible && !isScreenLocked && playbackError == null && !showChannelsDrawer) {
            LiveBadgePill(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(16.dp)
            )
        }

        // Torrent Preparation Progress / Error / Playback Error states
        if (isTorrentSource && torrentPrepareError != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .testTag("torrent_error_card"),
                color = BackgroundSecondary,
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.addonsTorrentSourceLabel,
                        color = ErrorColor,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = torrentPrepareError.orEmpty(),
                        color = TextPrimary,
                        fontSize = 14.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                torrentPrepareError = null
                                torrentRetryNonce += 1
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                        ) {
                            Text(strings.retry, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Magnet URI", activeMagnetSource ?: activeStreamUrl))
                            Toast.makeText(context, strings.magnetCopiedToast, Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = TextPrimary)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.copyMagnetLabel, color = TextPrimary)
                        }
                    }
                }
            }
        } else if (isTorrentSource && (isPreparingTorrent || (!hasRenderedFirstFrame && playbackError == null))) {
            Surface(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .testTag("torrent_preparing_card"),
                color = BackgroundSecondary.copy(alpha = 0.92f),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.18f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = PrimaryRed)
                    Text(
                        text = strings.torrentPreparingTitle,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.torrentFetchingMetadataStep,
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    LinearProgressIndicator(
                        progress = (torrentProgress / 100f).coerceIn(0f, 1f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = PrimaryRed,
                        trackColor = BackgroundTertiary
                    )
                    Text(
                        text = strings.formatTorrentProgress(torrentProgress),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("torrent_progress_text")
                    )
                }
            }
        } else if (!isUrlAllowed || playbackError != null) {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = playbackError ?: strings.playerErrorTitle,
                    color = Color.White
                )
                if (isUrlAllowed || isTorrentSource) {
                    Button(
                        onClick = {
                            playbackError = null
                            hasRenderedFirstFrame = false
                            if (isTorrentSource) {
                                torrentPrepareError = null
                                torrentRetryNonce += 1
                            } else {
                                player?.let {
                                    it.prepare()
                                    it.playWhenReady = true
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                    ) {
                        Text(strings.retry, color = Color.White)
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
                visible = !isScreenLocked &&
                    controlsVisible &&
                    hasRenderedFirstFrame &&
                    !isBuffering &&
                    !showEpisodesDrawer &&
                    !showChannelsDrawer &&
                    gestureState.hudState == GestureHudState.Hidden,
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
                            Icon(Icons.Filled.Replay10, contentDescription = strings.playerRewindDesc, tint = Color.White)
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
                            contentDescription = if (isPlaying) strings.playerPauseDesc else strings.playerPlayDesc,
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
                            Icon(Icons.Filled.Forward10, contentDescription = strings.playerForwardDesc, tint = Color.White)
                        }
                    }
                }
            }

            // Bottom seek bar
            AnimatedVisibility(
                visible = !isScreenLocked && controlsVisible && !showEpisodesDrawer && !showChannelsDrawer,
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
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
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
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { player?.let { if (it.isPlaying) it.pause() else it.play() } }) {
                            Icon(
                                if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) strings.playerPauseDesc else strings.playerPlayDesc,
                                tint = Color.White
                            )
                        }
                        if (isLiveMode) {
                            TextButton(onClick = { player?.seekToDefaultPosition() }) {
                                Text(
                                    text = "• ${strings.playerDirectLiveBadge}",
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
                                style = TextStyle(textDirection = TextDirection.Ltr),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = resizeModes[resizeModeIndex].second,
                            color = TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        if (!isLiveMode && player != null) {
                            IconButton(
                                onClick = { showSubtitleSettingsDialog = true },
                                modifier = Modifier.testTag("player_subtitle_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.FormatSize,
                                    contentDescription = strings.subtitleSettingsTitle,
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                isScreenLocked = true
                                controlsVisible = false
                                showSubtitleDialog = false
                                showSubtitleSettingsDialog = false
                                showSpeedDialog = false
                                showEpisodesDrawer = false
                                showChannelsDrawer = false
                                showUnlockPrompt = true
                                unlockPromptToken += 1
                            },
                            modifier = Modifier.testTag("player_lock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = strings.playerLockDesc,
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = {
                            isMuted = !isMuted
                            player?.volume = if (isMuted) 0f else 1f
                        }) {
                            Icon(
                                if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                                contentDescription = strings.gestureVolume,
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Visual Gesture HUD & Double-Tap Seek Ripples (above video/controls, below side drawers)
        PlayerGestureFeedbackOverlay(gestureState = gestureState)

        // Screen Lock Overlay (intercepts all touches & shows small unlock button on tap)
        PlayerScreenLockOverlay(
            locked = isScreenLocked,
            showUnlockPrompt = showUnlockPrompt,
            onScreenTap = {
                showUnlockPrompt = !showUnlockPrompt
                unlockPromptToken += 1
            },
            onUnlock = {
                isScreenLocked = false
                showUnlockPrompt = false
                controlsVisible = true
            }
        )

        // Quick Episodes Overlay Drawer (Series & Anime)
        EpisodesPlayerDrawer(
            visible = showEpisodesDrawer,
            seasons = seasons,
            selectedSeason = selectedSeason,
            episodes = episodes,
            currentSeasonNumber = currentSeasonNumber,
            currentEpisodeNumber = currentEpisodeNumber,
            seriesBackdropUrl = seriesBackdropUrl.ifBlank { currentBackdropUrl },
            seriesPosterUrl = seriesPosterUrl.ifBlank { currentPosterUrl },
            isLoadingEpisodes = isLoadingEpisodes,
            isSwitching = isSwitchingSource,
            switchError = switchError,
            onSelectSeason = playerViewModel::selectSeason,
            onSelectEpisode = { episode ->
                playerViewModel.switchToEpisode(episode) { switched ->
                    val posMs = exoPlayer.currentPosition
                    val durMs = exoPlayer.duration
                    if (!isLiveMode && pendingResumePositionMs == null) {
                        PlaybackPositionStore.savePosition(
                            context = context,
                            key = playbackPositionKey,
                            positionMs = posMs,
                            durationMs = durMs
                        )
                        if (movieId.isNotBlank() && activeStreamUrl.isNotBlank()) {
                            historyViewModel.saveProgress(
                                movieId,
                                currentTitle,
                                activeStreamUrl,
                                posMs,
                                durMs,
                                currentPosterUrl,
                                itemType,
                                currentBackdropUrl,
                                currentEpisodeLabel
                            )
                        }
                    }
                    exoPlayer.stop()
                    exoPlayer.clearMediaItems()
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
                    exoPlayer.stop()
                    exoPlayer.clearMediaItems()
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
    val strings = LocalAppStrings.current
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
                text = if (strings.isRtl) "مباشر LIVE" else strings.drawerLiveBadge,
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
    val defaultPrefix = AppStrings.current().playerSubtitlesLabel
    tracks.groups.forEachIndexed { groupIdx, group ->
        if (group.type == C.TRACK_TYPE_TEXT) {
            for (trackIdx in 0 until group.length) {
                val format = group.getTrackFormat(trackIdx)
                val label = format.label?.takeIf(String::isNotBlank)
                    ?: format.language?.takeIf(String::isNotBlank)
                    ?: "$defaultPrefix ${result.size + 1}"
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
