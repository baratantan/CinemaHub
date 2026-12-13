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
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.media.audiofx.LoudnessEnhancer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.cinemahub.app.R
import com.cinemahub.app.data.network.stremio.AddonStream
import com.cinemahub.app.data.network.stremio.EpisodeInfo
import com.cinemahub.app.data.network.stremio.StremioSubtitle
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.data.preferences.PlaybackPositionStore
import com.cinemahub.app.data.preferences.PlaybackPrefs
import com.cinemahub.app.player.DvrRecorder
import com.cinemahub.app.player.DvrRecording
import com.cinemahub.app.player.SubtitleSyncHelper
import com.cinemahub.app.presentation.viewmodel.EpisodeSwitchResult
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
import kotlin.math.roundToInt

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

    var playingLocalDvrFile by remember(videoUrl) { mutableStateOf(false) }
    val effectivePlayUrl = if (isTorrentSource) resolvedTorrentStreamUrl.orEmpty() else activeStreamUrl
    val isUrlAllowed = remember(effectivePlayUrl, isTorrentSource, resolvedTorrentStreamUrl) {
        if (isTorrentSource) resolvedTorrentStreamUrl != null && isSafeVideoUrl(effectivePlayUrl)
        else isPlayableMediaUri(context, effectivePlayUrl)
    }
    var forceHlsMime by remember(activeStreamUrl) { mutableStateOf(false) }
    var detectedLiveWindow by remember(activeStreamUrl) { mutableStateOf(false) }
    val initialIsLiveMode = !playingLocalDvrFile && (isLiveStream || itemType.equals("tv", ignoreCase = true))
    val isLiveMode = !playingLocalDvrFile && (initialIsLiveMode || detectedLiveWindow)
    val isSeriesOrAnime = !isLiveMode && !playingLocalDvrFile && (
        itemType.equals("series", ignoreCase = true) ||
            itemType.equals("anime", ignoreCase = true) ||
            currentSeasonNumber != null
        )

    val pipHost = activity as? PipHost
    val canEnterPip = pipHost != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
    var isInPipMode by remember {
        mutableStateOf(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity?.isInPictureInPictureMode == true)
    }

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
    val playbackPrefs by CinemaHubPreferences.observePlaybackPrefs(context)
        .collectAsState(initial = PlaybackPrefs())
    var resizeModeIndex by remember { mutableIntStateOf(0) }
    var userChangedResizeMode by remember { mutableStateOf(false) }

    var localSubtitles by remember(currentVideoUrl) { mutableStateOf<List<StremioSubtitle>>(emptyList()) }
    val allSubtitles = remember(currentInitialSubtitles, localSubtitles) {
        (currentInitialSubtitles + localSubtitles).distinctBy { it.url }
    }
    var subtitleTrackOptions by remember { mutableStateOf<List<SubtitleTrackOption>>(emptyList()) }
    var audioTrackOptions by remember { mutableStateOf<List<AudioTrackOption>>(emptyList()) }
    var videoQualityOptions by remember { mutableStateOf<List<VideoQualityOption>>(emptyList()) }
    var isAutoAudioTrack by remember { mutableStateOf(true) }
    var isAutoVideoQuality by remember { mutableStateOf(true) }
    var audioBoostPercent by remember { mutableIntStateOf(100) }
    var currentAudioSessionId by remember { mutableIntStateOf(C.AUDIO_SESSION_ID_UNSET) }
    var subtitlesDisabled by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showSubtitleSettingsDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showAdvancedMenuDialog by remember { mutableStateOf(false) }
    var showQualityServerDialog by remember { mutableStateOf(false) }
    var showAudioBoostDialog by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showDvrLibraryDialog by remember { mutableStateOf(false) }
    var showEpisodesDrawer by remember { mutableStateOf(false) }
    var showChannelsDrawer by remember { mutableStateOf(false) }
    var isScreenLocked by remember { mutableStateOf(false) }
    var showUnlockPrompt by remember { mutableStateOf(false) }
    var unlockPromptToken by remember { mutableIntStateOf(0) }
    var sleepTimerOption by remember { mutableStateOf(SleepTimerOption.OFF) }
    var sleepRemainingSeconds by remember { mutableStateOf<Int?>(null) }

    val dvrRecorder = remember(context) { DvrRecorder(context) }
    val dvrState by dvrRecorder.state.collectAsState()
    var dvrRecordings by remember { mutableStateOf<List<DvrRecording>>(emptyList()) }
    val canRecordDvr = isUrlAllowed &&
        !isTorrentSource &&
        !playingLocalDvrFile &&
        (effectivePlayUrl.startsWith("http://", ignoreCase = true) ||
            effectivePlayUrl.startsWith("https://", ignoreCase = true))
    val playbackPositionKey = remember(
        movieId,
        itemType,
        imdbId,
        currentTitle,
        currentSeasonNumber,
        currentEpisodeNumber,
        currentEpisodeLabel,
        currentVideoUrl,
        initialIsLiveMode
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
            isLiveStream = initialIsLiveMode
        )
    }
    var userOverrodeSubtitlesInSession by remember(playbackPositionKey) { mutableStateOf(false) }
    var userOverrodeAudioInSession by remember(playbackPositionKey) { mutableStateOf(false) }
    var pendingResumePositionMs by remember(playbackPositionKey) { mutableStateOf<Long?>(null) }
    var resumeDecisionResolved by remember(playbackPositionKey) { mutableStateOf(false) }
    var isPlaybackEnded by remember(playbackPositionKey, activeStreamUrl, torrentRetryNonce) { mutableStateOf(false) }
    var introSkippedForKey by remember(playbackPositionKey) { mutableStateOf(false) }
    var nextEpisode by remember(playbackPositionKey) { mutableStateOf<EpisodeInfo?>(null) }
    var nextEpisodeCancelledForKey by remember(playbackPositionKey) { mutableStateOf(false) }
    var nextEpisodeAutoTriggeredForKey by remember(playbackPositionKey) { mutableStateOf(false) }
    var nextEpisodeCountdownSeconds by remember(playbackPositionKey) { mutableStateOf<Int?>(null) }
    var subtitleDelayMs by remember(playbackPositionKey) { mutableLongStateOf(0L) }
    var syncedSubtitleUris by remember(playbackPositionKey, allSubtitles) { mutableStateOf<Map<String, String>>(emptyMap()) }

    val coroutineScope = rememberCoroutineScope()
    val savedSubtitlePrefs by CinemaHubPreferences.observeSubtitleStyle(context)
        .collectAsState(initial = CinemaHubPreferences.SubtitleStyleData())
    val subtitleStyle = remember(savedSubtitlePrefs) {
        PlayerSubtitleStyle.fromPrefs(savedSubtitlePrefs)
    }

    LaunchedEffect(showDvrLibraryDialog, dvrState.lastSavedFile) {
        dvrRecordings = withContext(Dispatchers.IO) { dvrRecorder.listRecordings() }
    }

    LaunchedEffect(dvrState.lastSavedFile, dvrState.errorMessage) {
        val saved = dvrState.lastSavedFile
        val err = dvrState.errorMessage
        if (saved != null) {
            Toast.makeText(context, strings.formatDvrSavedToast(saved.name), Toast.LENGTH_SHORT).show()
            dvrRecorder.clearNoticeAndError()
        } else if (!err.isNullOrBlank()) {
            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
            dvrRecorder.clearNoticeAndError()
        }
    }

    LaunchedEffect(subtitleDelayMs, allSubtitles, activeRequestHeaders) {
        if (subtitleDelayMs == 0L || allSubtitles.isEmpty()) {
            syncedSubtitleUris = emptyMap()
        } else {
            val built = LinkedHashMap<String, String>()
            for (sub in allSubtitles) {
                val url = sub.url?.takeIf(String::isNotBlank) ?: continue
                val shifted = SubtitleSyncHelper.prepareShiftedSubtitleUri(
                    context = context,
                    sourceUrl = url,
                    offsetMs = subtitleDelayMs,
                    headers = activeRequestHeaders
                )
                if (!shifted.isNullOrBlank()) {
                    built[url] = shifted
                }
            }
            syncedSubtitleUris = built
        }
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
    val allLoadedEpisodes by playerViewModel.allEpisodes.collectAsState()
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

    LaunchedEffect(isSeriesOrAnime, isLiveMode, currentSeasonNumber, currentEpisodeNumber, allLoadedEpisodes, seasons, playbackPositionKey) {
        nextEpisode = if (isSeriesOrAnime && !isLiveMode) {
            playerViewModel.resolveNextEpisode(currentSeasonNumber, currentEpisodeNumber)
        } else {
            null
        }
    }

    val resizeModes = remember(strings) {
        listOf(
            AspectRatioFrameLayout.RESIZE_MODE_FIT to strings.playerAspectFit,
            AspectRatioFrameLayout.RESIZE_MODE_FILL to strings.playerAspectFill,
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM to strings.playerAspectZoom
        )
    }

    LaunchedEffect(playbackPrefs.defaultResizeModeIndex, resizeModes.size) {
        if (!userChangedResizeMode) {
            resizeModeIndex = playbackPrefs.defaultResizeModeIndex.coerceIn(0, resizeModes.lastIndex)
        }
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
            userOverrodeSubtitlesInSession = true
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
    LaunchedEffect(
        exoPlayer,
        playbackPrefs.preferredAudioLang,
        playbackPrefs.preferredSubtitleLang,
        userOverrodeAudioInSession,
        userOverrodeSubtitlesInSession
    ) {
        val builder = exoPlayer.trackSelectionParameters.buildUpon()
        if (!userOverrodeAudioInSession) {
            when (playbackPrefs.preferredAudioLang) {
                CinemaHubPreferences.PREF_LANG_AR -> builder.setPreferredAudioLanguage("ar")
                CinemaHubPreferences.PREF_LANG_EN -> builder.setPreferredAudioLanguage("en")
                else -> builder.setPreferredAudioLanguage(null)
            }
        }
        if (!userOverrodeSubtitlesInSession) {
            when (playbackPrefs.preferredSubtitleLang) {
                CinemaHubPreferences.PREF_SUB_OFF -> {
                    subtitlesDisabled = true
                    builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                }
                CinemaHubPreferences.PREF_LANG_AR -> {
                    subtitlesDisabled = false
                    builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setPreferredTextLanguage("ar")
                }
                CinemaHubPreferences.PREF_LANG_EN -> {
                    subtitlesDisabled = false
                    builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setPreferredTextLanguage("en")
                }
                else -> {
                    subtitlesDisabled = false
                    builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setPreferredTextLanguage(null)
                }
            }
        }
        exoPlayer.trackSelectionParameters = builder.build()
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
    val latestSleepTimerOption by rememberUpdatedState(sleepTimerOption)
    val lifecycleOwner = LocalLifecycleOwner.current

    var loudnessEnhancer by remember { mutableStateOf<LoudnessEnhancer?>(null) }
    DisposableEffect(currentAudioSessionId) {
        val sessionId = currentAudioSessionId
        val enhancer = if (sessionId != C.AUDIO_SESSION_ID_UNSET && sessionId != 0) {
            runCatching { LoudnessEnhancer(sessionId) }.getOrNull()
        } else {
            null
        }
        loudnessEnhancer = enhancer
        onDispose {
            runCatching { enhancer?.release() }
            if (loudnessEnhancer === enhancer) loudnessEnhancer = null
        }
    }

    LaunchedEffect(loudnessEnhancer, audioBoostPercent) {
        val enhancer = loudnessEnhancer ?: return@LaunchedEffect
        runCatching {
            if (audioBoostPercent <= 100) {
                enhancer.setTargetGain(0)
                enhancer.enabled = false
            } else {
                val gainMb = (((audioBoostPercent - 100) / 100f) * 1800f).roundToInt()
                enhancer.setTargetGain(gainMb)
                enhancer.enabled = true
            }
        }
    }

    LaunchedEffect(sleepTimerOption) {
        val mins = sleepTimerOption.minutes
        if (mins == null || mins <= 0) {
            sleepRemainingSeconds = null
            return@LaunchedEffect
        }
        var remaining = mins * 60
        while (remaining > 0) {
            sleepRemainingSeconds = remaining
            delay(1_000L)
            remaining -= 1
        }
        sleepRemainingSeconds = null
        sleepTimerOption = SleepTimerOption.OFF
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        }
        Toast.makeText(context, AppStrings.current().playerSleepTimerExpiredToast, Toast.LENGTH_SHORT).show()
    }

    DisposableEffect(pipHost) {
        if (pipHost != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            pipHost.setPictureInPictureCallbacks(
                onPipRequested = {
                    if (exoPlayer.isPlaying && !isInPipMode) {
                        pipHost.enterVideoPictureInPicture()
                    }
                },
                onPipModeChanged = { inPip ->
                    isInPipMode = inPip
                    if (inPip) {
                        controlsVisible = false
                        showAdvancedMenuDialog = false
                        showQualityServerDialog = false
                        showAudioBoostDialog = false
                        showSleepTimerDialog = false
                        showDvrLibraryDialog = false
                        showSubtitleDialog = false
                        showSubtitleSettingsDialog = false
                        showSpeedDialog = false
                        showEpisodesDrawer = false
                        showChannelsDrawer = false
                    }
                }
            )
        }
        onDispose {
            pipHost?.setPictureInPictureCallbacks(null, null)
        }
    }

    DisposableEffect(Unit) {
        val listener = object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                currentAudioSessionId = audioSessionId
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing && !latestIsLiveMode && latestPendingResumePositionMs == null) {
                    val posMs = exoPlayer.currentPosition
                    val durMs = exoPlayer.duration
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
            }

            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0 && exoPlayer.playbackState == Player.STATE_READY) {
                    hasRenderedFirstFrame = true
                }
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                isPlaybackEnded = state == Player.STATE_ENDED
                if (state == Player.STATE_READY || state == Player.STATE_ENDED) {
                    duration = exoPlayer.duration.coerceAtLeast(0L)
                    detectedLiveWindow = exoPlayer.isCurrentMediaItemLive
                }
                if (state == Player.STATE_ENDED && latestSleepTimerOption == SleepTimerOption.END_OF_EPISODE) {
                    exoPlayer.playWhenReady = false
                    exoPlayer.pause()
                    sleepTimerOption = SleepTimerOption.OFF
                    Toast.makeText(context, AppStrings.current().playerSleepTimerExpiredToast, Toast.LENGTH_SHORT).show()
                }
                if (state == Player.STATE_ENDED && !latestIsLiveMode && latestPendingResumePositionMs == null) {
                    PlaybackPositionStore.clearPosition(context, latestPlaybackPositionKey)
                }
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                if (exoPlayer.playbackState == Player.STATE_READY) {
                    detectedLiveWindow = exoPlayer.isCurrentMediaItemLive
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                subtitleTrackOptions = extractSubtitleTracks(tracks)
                audioTrackOptions = extractAudioTracks(tracks)
                videoQualityOptions = extractVideoQualities(tracks)
            }

            override fun onPlayerError(error: PlaybackException) {
                if (latestIsLiveMode && error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    playbackError = null
                    exoPlayer.seekToDefaultPosition()
                    exoPlayer.prepare()
                    exoPlayer.playWhenReady = true
                    return
                }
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
            val inPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                latestActivity?.isInPictureInPictureMode == true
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
                if (exoPlayer.isPlaying && (event == Lifecycle.Event.ON_STOP || !inPip)) {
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
            dvrRecorder.release()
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
        dvrRecorder.stopRecording()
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
            showDvrLibraryDialog -> showDvrLibraryDialog = false
            showQualityServerDialog -> showQualityServerDialog = false
            showAudioBoostDialog -> showAudioBoostDialog = false
            showSleepTimerDialog -> showSleepTimerDialog = false
            showAdvancedMenuDialog -> showAdvancedMenuDialog = false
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
        syncedSubtitleUris,
        forceHlsMime,
        initialIsLiveMode,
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
            if (initialIsLiveMode) {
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
                val rawSubUrl = sub.url?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                val resolvedSubUrl = syncedSubtitleUris[rawSubUrl] ?: rawSubUrl
                val mimeType = inferSubtitleMimeType(resolvedSubUrl)
                val label = listOfNotNull(
                    sub.lang?.takeIf(String::isNotBlank),
                    sub.addonName?.takeIf(String::isNotBlank)
                ).joinToString(" • ").ifBlank { strings.playerSubtitlesLabel }

                MediaItem.SubtitleConfiguration.Builder(Uri.parse(resolvedSubUrl))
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
            if (initialIsLiveMode) {
                mediaItemBuilder.setLiveConfiguration(
                    MediaItem.LiveConfiguration.Builder()
                        .setMaxPlaybackSpeed(1.02f)
                        .build()
                )
            }

            exoPlayer.setMediaItem(mediaItemBuilder.build())
            exoPlayer.prepare()
            if (midPlaybackSeekMs > 0L && !initialIsLiveMode) {
                exoPlayer.seekTo(midPlaybackSeekMs)
            }
            exoPlayer.playWhenReady = !shouldAwaitResumePrompt
        } catch (_: Exception) {
            playbackError = strings.playerErrorTitle
        }
    }

    LaunchedEffect(isPlaying, hasRenderedFirstFrame, playbackError, isPreparingTorrent, effectivePlayUrl) {
        if (isPlaying && !hasRenderedFirstFrame && playbackError == null && !isPreparingTorrent) {
            delay(1_500L)
            if (exoPlayer.isPlaying && exoPlayer.playbackState == Player.STATE_READY && playbackError == null) {
                hasRenderedFirstFrame = true
            }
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
        var persistTick = 0
        while (true) {
            currentPosition = activePlayer.currentPosition.coerceAtLeast(0L)
            duration = activePlayer.duration.coerceAtLeast(0L)
            if (activePlayer.playbackState != Player.STATE_ENDED && isPlaybackEnded) {
                isPlaybackEnded = false
            }
            if (!isLiveMode && pendingResumePositionMs == null && activePlayer.isPlaying) {
                if (persistTick % 10 == 0) {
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
                persistTick += 1
            }
            delay(500L)
        }
    }

    val applySwitchedEpisode: (EpisodeSwitchResult) -> Unit = { switched ->
        dvrRecorder.stopRecording()
        playingLocalDvrFile = false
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
        isPlaybackEnded = false
        hasRenderedFirstFrame = false
        playbackError = null
        currentPosition = 0L
        duration = 0L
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

    val isNearEpisodeEnd = hasRenderedFirstFrame &&
        duration > 10_000L &&
        currentPosition >= (duration - 10_000L)
    val shouldShowNextEpisodeCountdown = isSeriesOrAnime &&
        !isLiveMode &&
        playbackPrefs.autoPlayNextEpisode &&
        sleepTimerOption != SleepTimerOption.END_OF_EPISODE &&
        pendingResumePositionMs == null &&
        nextEpisode != null &&
        !nextEpisodeCancelledForKey &&
        !nextEpisodeAutoTriggeredForKey &&
        !isSwitchingSource &&
        playbackError == null &&
        (isPlaybackEnded || isNearEpisodeEnd)

    LaunchedEffect(shouldShowNextEpisodeCountdown, playbackPositionKey, nextEpisode) {
        val targetEpisode = nextEpisode
        if (!shouldShowNextEpisodeCountdown || targetEpisode == null) {
            nextEpisodeCountdownSeconds = null
            return@LaunchedEffect
        }
        for (sec in 5 downTo 1) {
            nextEpisodeCountdownSeconds = sec
            delay(1_000L)
        }
        nextEpisodeCountdownSeconds = null
        nextEpisodeAutoTriggeredForKey = true
        playerViewModel.switchToEpisode(targetEpisode, applySwitchedEpisode)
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
                                        userOverrodeSubtitlesInSession = true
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
                                            userOverrodeSubtitlesInSession = true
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
                    if (allSubtitles.isNotEmpty()) {
                        Surface(
                            color = BackgroundTertiary,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = strings.playerSubtitleSyncLabel,
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    TextButton(
                                        onClick = {
                                            subtitleDelayMs = (subtitleDelayMs - 500L).coerceAtLeast(-10_000L)
                                        },
                                        modifier = Modifier.testTag("subtitle_sync_minus")
                                    ) {
                                        Text("-0.5s", color = PrimaryRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        text = SubtitleSyncHelper.formatSyncOffset(subtitleDelayMs),
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(textDirection = TextDirection.Ltr)
                                    )
                                    TextButton(
                                        onClick = {
                                            subtitleDelayMs = (subtitleDelayMs + 500L).coerceAtMost(10_000L)
                                        },
                                        modifier = Modifier.testTag("subtitle_sync_plus")
                                    ) {
                                        Text("+0.5s", color = PrimaryRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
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

    val streamServerOptions = remember(playableCandidates, currentFallbackStreams, strings) {
        playableCandidates.mapIndexed { idx, (url, _) ->
            val streamMeta = currentFallbackStreams.firstOrNull { it.url == url }
            val metaLabel = listOfNotNull(
                streamMeta?.quality?.takeIf { it.isNotBlank() },
                streamMeta?.addonName?.takeIf { it.isNotBlank() } ?: streamMeta?.title?.takeIf { it.isNotBlank() }
            ).joinToString(" • ").ifBlank { strings.formatServerIndex(idx) }
            StreamServerOption(index = idx, label = metaLabel, url = url)
        }
    }
    val activeQualitySummary = if (isAutoVideoQuality) {
        strings.playerQualityAutoOption
    } else {
        videoQualityOptions.firstOrNull { it.isSelected }?.label ?: strings.playerQualityAutoOption
    }
    val activeSleepSummary = when {
        sleepTimerOption == SleepTimerOption.END_OF_EPISODE -> strings.playerSleepEndOfEpisode
        sleepRemainingSeconds != null -> formatTime((sleepRemainingSeconds ?: 0) * 1000L)
        else -> null
    }
    val toggleDvrAction: () -> Unit = {
        if (dvrState.isRecording) {
            dvrRecorder.stopRecording()
        } else if (canRecordDvr) {
            dvrRecorder.startRecording(
                streamUrl = effectivePlayUrl,
                title = currentTitle.ifBlank { strings.playerFallbackTitle },
                headers = activeRequestHeaders,
                isRtl = strings.isRtl
            )
        }
    }

    if (showAdvancedMenuDialog && player != null) {
        PlayerAdvancedMenuDialog(
            isLiveMode = isLiveMode,
            qualitySummary = activeQualitySummary,
            audioBoostPercent = audioBoostPercent,
            playbackSpeed = playbackSpeed,
            aspectLabel = resizeModes[resizeModeIndex].second,
            sleepSummary = activeSleepSummary,
            canRecordDvr = canRecordDvr,
            isDvrRecording = dvrState.isRecording,
            dvrElapsedText = formatTime(dvrState.elapsedSeconds * 1000L),
            dvrRecordingsCount = dvrRecordings.size,
            canEnterPip = canEnterPip,
            onOpenQualityServers = { showQualityServerDialog = true },
            onOpenAudioBoost = { showAudioBoostDialog = true },
            onOpenSleepTimer = { showSleepTimerDialog = true },
            onOpenSpeed = { showSpeedDialog = true },
            onCycleAspectRatio = {
                userChangedResizeMode = true
                resizeModeIndex = (resizeModeIndex + 1) % resizeModes.size
            },
            onToggleDvrRecording = toggleDvrAction,
            onOpenDvrLibrary = { showDvrLibraryDialog = true },
            onEnterPip = {
                if (canEnterPip && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    pipHost?.enterVideoPictureInPicture()
                }
            },
            onDismiss = { showAdvancedMenuDialog = false }
        )
    }

    if (showQualityServerDialog && player != null) {
        PlayerQualityAndServerDialog(
            qualityOptions = videoQualityOptions,
            isAutoQuality = isAutoVideoQuality,
            servers = streamServerOptions,
            activeServerIndex = activeCandidateIndex,
            onSelectAutoQuality = {
                isAutoVideoQuality = true
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                    .build()
            },
            onSelectQualityOption = { option ->
                val group = player.currentTracks.groups.getOrNull(option.groupIndex)
                if (group != null) {
                    isAutoVideoQuality = false
                    player.trackSelectionParameters = player.trackSelectionParameters
                        .buildUpon()
                        .setOverrideForType(
                            TrackSelectionOverride(group.mediaTrackGroup, listOf(option.trackIndex))
                        )
                        .build()
                }
            },
            onSelectServer = { serverIndex ->
                if (serverIndex in playableCandidates.indices && serverIndex != activeCandidateIndex) {
                    dvrRecorder.stopRecording()
                    resumeDecisionResolved = true
                    hasRenderedFirstFrame = false
                    playbackError = null
                    activeCandidateIndex = serverIndex
                }
            },
            onDismiss = { showQualityServerDialog = false }
        )
    }

    if (showAudioBoostDialog && player != null) {
        PlayerAudioAndBoostDialog(
            audioOptions = audioTrackOptions,
            isAutoAudio = isAutoAudioTrack,
            audioBoostPercent = audioBoostPercent,
            onSelectAutoAudio = {
                userOverrodeAudioInSession = true
                isAutoAudioTrack = true
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                    .build()
            },
            onSelectAudioOption = { option ->
                val group = player.currentTracks.groups.getOrNull(option.groupIndex)
                if (group != null) {
                    userOverrodeAudioInSession = true
                    isAutoAudioTrack = false
                    player.trackSelectionParameters = player.trackSelectionParameters
                        .buildUpon()
                        .setOverrideForType(
                            TrackSelectionOverride(group.mediaTrackGroup, listOf(option.trackIndex))
                        )
                        .build()
                }
            },
            onChangeAudioBoost = { newPercent -> audioBoostPercent = newPercent },
            onDismiss = { showAudioBoostDialog = false }
        )
    }

    if (showSleepTimerDialog) {
        PlayerSleepTimerDialog(
            isLiveMode = isLiveMode,
            selectedOption = sleepTimerOption,
            onSelectOption = { sleepTimerOption = it },
            onDismiss = { showSleepTimerDialog = false }
        )
    }

    if (showDvrLibraryDialog) {
        PlayerDvrRecordingsDialog(
            recordings = dvrRecordings,
            onPlayRecording = { rec ->
                dvrRecorder.stopRecording()
                exoPlayer.stop()
                exoPlayer.clearMediaItems()
                playingLocalDvrFile = true
                isPlaybackEnded = false
                hasRenderedFirstFrame = false
                playbackError = null
                pendingResumePositionMs = null
                resumeDecisionResolved = true
                currentPosition = 0L
                duration = 0L
                currentTitle = rec.title
                currentEpisodeLabel = strings.playerDvrRecordingsTitle
                currentInitialSubtitles = emptyList()
                currentHeaders = emptyMap()
                currentFallbackStreams = emptyList()
                activeCandidateIndex = 0
                currentVideoUrl = Uri.fromFile(rec.file).toString()
            },
            onDeleteRecording = { rec ->
                if (dvrRecorder.deleteRecording(rec.file)) {
                    dvrRecordings = dvrRecorder.listRecordings()
                }
            },
            onDismiss = { showDvrLibraryDialog = false }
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
                        isPlaybackEnded = false
                        if (!isLiveMode && movieId.isNotBlank() && activeStreamUrl.isNotBlank()) {
                            historyViewModel.saveProgress(
                                movieId,
                                currentTitle,
                                activeStreamUrl,
                                0L,
                                exoPlayer.duration,
                                currentPosterUrl,
                                itemType,
                                currentBackdropUrl,
                                currentEpisodeLabel
                            )
                        }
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
                    val view = LayoutInflater.from(viewContext)
                        .inflate(R.layout.player_texture_view, null, false) as PlayerView
                    view.apply {
                        this.player = player
                        useController = false
                        resizeMode = activeResizeMode
                        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                        applySubtitleStyleToView(subtitleView, subtitleStyle)
                        layoutParams = ViewGroup.LayoutParams(-1, -1)
                    }
                },
                update = {
                    if (it.player !== player) {
                        it.player = player
                    }
                    if (it.resizeMode != activeResizeMode) {
                        it.resizeMode = activeResizeMode
                    }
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
            enabled = !isInPipMode &&
                !isScreenLocked &&
                pendingResumePositionMs == null &&
                !showEpisodesDrawer &&
                !showChannelsDrawer &&
                !showAdvancedMenuDialog &&
                !showQualityServerDialog &&
                !showAudioBoostDialog &&
                !showSleepTimerDialog &&
                !showDvrLibraryDialog &&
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
            },
            seekStepSeconds = playbackPrefs.seekStepSeconds
        )

        // Top Bar (hidden in PiP mode)
        AnimatedVisibility(
            visible = !isInPipMode && !isScreenLocked && (controlsVisible || !isUrlAllowed || isPreparingTorrent || torrentPrepareError != null || playbackError != null || !hasRenderedFirstFrame),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .statusBarsPadding()
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Horizontal)
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = exitPlayerSafely,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("player_back_button")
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

                // Quick Channels button for Live TV (upper "مباشر" badges removed; bottom live badge retained)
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
                    if (canRecordDvr || dvrState.isRecording) {
                        val isRec = dvrState.isRecording
                        Surface(
                            onClick = toggleDvrAction,
                            shape = RoundedCornerShape(50),
                            color = if (isRec) PrimaryRed else Color.White.copy(alpha = 0.16f),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("player_dvr_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isRec) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                                    contentDescription = if (isRec) strings.playerDvrStopLabel else strings.playerDvrRecordLabel,
                                    tint = if (isRec) Color.White else PrimaryRed,
                                    modifier = Modifier.size(14.dp)
                                )
                                if (isRec) {
                                    Text(
                                        text = formatTime(dvrState.elapsedSeconds * 1000L),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(textDirection = TextDirection.Ltr)
                                    )
                                }
                            }
                        }
                    }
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
                    }
                    IconButton(
                        onClick = { showAdvancedMenuDialog = true },
                        modifier = Modifier.testTag("player_advanced_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = strings.playerAdvancedToolsTitle,
                            tint = if (!isAutoVideoQuality || !isAutoAudioTrack || audioBoostPercent > 100 || sleepTimerOption != SleepTimerOption.OFF) PrimaryRed else Color.White
                        )
                    }
                    if (canEnterPip) {
                        IconButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    pipHost?.enterVideoPictureInPicture()
                                }
                            },
                            modifier = Modifier.testTag("player_pip_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureInPictureAlt,
                                contentDescription = strings.playerPipLabel,
                                tint = Color.White
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            isFullscreen = !isFullscreen
                            activity?.requestedOrientation = if (isFullscreen) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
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

            // Center transport buttons (once video frame is visible, hidden in PiP)
            AnimatedVisibility(
                visible = !isInPipMode &&
                    !isScreenLocked &&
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
                        val stepMs = playbackPrefs.seekStepSeconds * 1_000L
                        IconButton(
                            onClick = {
                                player?.let {
                                    it.seekTo((it.currentPosition - stepMs).coerceAtLeast(0L))
                                }
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        ) {
                            if (playbackPrefs.seekStepSeconds == 10) {
                                Icon(Icons.Filled.Replay10, contentDescription = strings.playerRewindDesc, tint = Color.White)
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Filled.FastRewind,
                                        contentDescription = strings.formatSeekGestureTarget(false, playbackPrefs.seekStepSeconds),
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "${playbackPrefs.seekStepSeconds}",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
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
                        val stepMs = playbackPrefs.seekStepSeconds * 1_000L
                        IconButton(
                            onClick = {
                                player?.let {
                                    val target = it.currentPosition + stepMs
                                    it.seekTo(if (duration > 0L) target.coerceAtMost(duration) else target)
                                }
                            },
                            modifier = Modifier
                                .size(52.dp)
                                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        ) {
                            if (playbackPrefs.seekStepSeconds == 10) {
                                Icon(Icons.Filled.Forward10, contentDescription = strings.playerForwardDesc, tint = Color.White)
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        Icons.Filled.FastForward,
                                        contentDescription = strings.formatSeekGestureTarget(true, playbackPrefs.seekStepSeconds),
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "${playbackPrefs.seekStepSeconds}",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom seek bar (hidden in PiP)
            AnimatedVisibility(
                visible = !isInPipMode && !isScreenLocked && controlsVisible && !showEpisodesDrawer && !showChannelsDrawer,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.65f))
                        .navigationBarsPadding()
                        .windowInsetsPadding(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                        )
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
                        if (activeSleepSummary != null) {
                            Surface(
                                color = PrimaryRed.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .clickable { showSleepTimerDialog = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bedtime,
                                        contentDescription = strings.playerSleepTimerTitle,
                                        tint = PrimaryRed,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = activeSleepSummary,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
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
                                showAdvancedMenuDialog = false
                                showQualityServerDialog = false
                                showAudioBoostDialog = false
                                showSleepTimerDialog = false
                                showDvrLibraryDialog = false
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

        // Skip Intro button (first 90 seconds of an episode, jumps +85s forward)
        val showSkipIntroButton = !isInPipMode &&
            isSeriesOrAnime &&
            !isLiveMode &&
            playbackPrefs.showSkipIntroButton &&
            pendingResumePositionMs == null &&
            hasRenderedFirstFrame &&
            playbackError == null &&
            !isScreenLocked &&
            !showEpisodesDrawer &&
            !showChannelsDrawer &&
            !introSkippedForKey &&
            nextEpisodeCountdownSeconds == null &&
            !isPlaybackEnded &&
            currentPosition in 0L..90_000L &&
            (duration == 0L || currentPosition + 5_000L < duration)

        AnimatedVisibility(
            visible = showSkipIntroButton,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(
                    end = 20.dp,
                    bottom = if (controlsVisible) 108.dp else 28.dp
                )
        ) {
            Surface(
                onClick = {
                    val active = player ?: return@Surface
                    val basePos = active.currentPosition.coerceAtLeast(0L)
                    val rawTarget = basePos + 85_000L
                    val target = if (duration > 0L) rawTarget.coerceAtMost(duration) else rawTarget
                    active.seekTo(target)
                    currentPosition = target
                    introSkippedForKey = true
                },
                shape = RoundedCornerShape(50),
                color = Color(0xDF0D101B),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("player_skip_intro_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FastForward,
                        contentDescription = strings.playerSkipIntroButton,
                        tint = PrimaryRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.playerSkipIntroButton,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Auto-Play Next Episode countdown overlay (last 10s / episode end, 5s countdown + Cancel)
        val activeCountdownSec = nextEpisodeCountdownSeconds
        val upcomingEpisode = nextEpisode
        AnimatedVisibility(
            visible = !isInPipMode &&
                activeCountdownSec != null &&
                upcomingEpisode != null &&
                !isScreenLocked &&
                !showEpisodesDrawer &&
                !showChannelsDrawer,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(
                    horizontal = 20.dp,
                    vertical = if (controlsVisible) 108.dp else 28.dp
                )
        ) {
            if (activeCountdownSec != null && upcomingEpisode != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xEB0D101B),
                    border = BorderStroke(1.dp, PrimaryRed.copy(alpha = 0.7f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier.testTag("player_next_episode_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = null,
                            tint = PrimaryRed,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.formatPlayerNextEpisodeCountdown(activeCountdownSec),
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "S${upcomingEpisode.seasonNumber} E${upcomingEpisode.episodeNumber}" +
                                    if (upcomingEpisode.title.isNotBlank()) " • ${upcomingEpisode.title}" else "",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                nextEpisodeCancelledForKey = true
                                nextEpisodeCountdownSeconds = null
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_next_episode_cancel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = strings.cancel,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = strings.cancel,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Visual Gesture HUD & Double-Tap Seek Ripples (hidden in PiP)
        if (!isInPipMode) {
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
        }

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
                playerViewModel.switchToEpisode(episode, applySwitchedEpisode)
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
                    val sameStream = switched.streamUrl == currentVideoUrl && !playingLocalDvrFile
                    dvrRecorder.stopRecording()
                    playingLocalDvrFile = false
                    currentTitle = switched.channelName
                    currentPosterUrl = switched.logoUrl
                    currentBackdropUrl = switched.backdropUrl
                    currentEpisodeLabel = switched.addonName
                    currentChannelId = switched.channelId
                    currentInitialSubtitles = switched.subtitles
                    currentHeaders = switched.requestHeaders
                    currentFallbackStreams = switched.fallbackStreams
                    if (!sameStream) {
                        exoPlayer.stop()
                        exoPlayer.clearMediaItems()
                        hasRenderedFirstFrame = false
                        playbackError = null
                        activeCandidateIndex = 0
                        currentVideoUrl = switched.streamUrl
                    }
                    showChannelsDrawer = false
                }
            },
            onDismiss = { showChannelsDrawer = false }
        )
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

private fun extractAudioTracks(tracks: Tracks): List<AudioTrackOption> {
    val result = mutableListOf<AudioTrackOption>()
    val defaultPrefix = AppStrings.current().playerAudioLabel
    tracks.groups.forEachIndexed { groupIdx, group ->
        if (group.type == C.TRACK_TYPE_AUDIO) {
            for (trackIdx in 0 until group.length) {
                val format = group.getTrackFormat(trackIdx)
                val lang = format.language?.takeIf(String::isNotBlank)
                val baseLabel = format.label?.takeIf(String::isNotBlank)
                    ?: AppStrings.current().formatAudioTrackLabel(result.size, lang)
                val chSuffix = if (format.channelCount > 2) " (${format.channelCount}ch)" else ""
                result += AudioTrackOption(
                    id = "${groupIdx}_$trackIdx",
                    label = "$baseLabel$chSuffix".ifBlank { "$defaultPrefix ${result.size + 1}" },
                    groupIndex = groupIdx,
                    trackIndex = trackIdx,
                    isSelected = group.isTrackSelected(trackIdx)
                )
            }
        }
    }
    return result
}

private fun extractVideoQualities(tracks: Tracks): List<VideoQualityOption> {
    val result = mutableListOf<VideoQualityOption>()
    tracks.groups.forEachIndexed { groupIdx, group ->
        if (group.type == C.TRACK_TYPE_VIDEO) {
            for (trackIdx in 0 until group.length) {
                if (!group.isTrackSupported(trackIdx)) continue
                val format = group.getTrackFormat(trackIdx)
                val height = format.height
                val bitrate = format.bitrate
                val label = when {
                    height > 0 && bitrate > 0 -> "${height}p (${bitrate / 1000} kbps)"
                    height > 0 -> "${height}p"
                    bitrate > 0 -> "${bitrate / 1000} kbps"
                    else -> "Track ${result.size + 1}"
                }
                result += VideoQualityOption(
                    id = "${groupIdx}_$trackIdx",
                    label = label,
                    groupIndex = groupIdx,
                    trackIndex = trackIdx,
                    height = height,
                    bitrate = bitrate,
                    isSelected = group.isTrackSelected(trackIdx)
                )
            }
        }
    }
    return result.sortedWith(compareByDescending<VideoQualityOption> { it.height }.thenByDescending { it.bitrate })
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

private fun isPlayableMediaUri(context: Context, raw: String): Boolean =
    isSafeVideoUrl(raw) || DvrRecorder.isLocalDvrUri(context, raw)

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
