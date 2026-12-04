package com.cinemahub.app.presentation.screens.player

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.cinemahub.app.presentation.viewmodel.WatchHistoryViewModel
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    videoUrl: String,
    movieTitle: String = "",
    movieId: String = "",
    itemType: String = "movie",
    posterUrl: String = "",
    onBackClick: () -> Unit = {},
    historyViewModel: WatchHistoryViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val isUrlAllowed = remember(videoUrl) { isSafeVideoUrl(videoUrl) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var playbackError by remember(videoUrl) { mutableStateOf<String?>(null) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }

    val player = remember(videoUrl, isUrlAllowed) {
        if (isUrlAllowed) ExoPlayer.Builder(context).build() else null
    }

    DisposableEffect(player, activity) {
        if (player == null) {
            onDispose { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
        } else {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
                override fun onPlaybackStateChanged(state: Int) {
                    isBuffering = state == Player.STATE_BUFFERING
                    if (state == Player.STATE_READY || state == Player.STATE_ENDED) {
                        duration = player.duration.coerceAtLeast(0L)
                    }
                }
                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    isPlaying = false
                    isBuffering = false
                    playbackError = "تعذر تشغيل هذا الفيديو. تحقق من رابط الإضافة أو جرّب مصدراً آخر."
                }
            }
            player.addListener(listener)
            onDispose {
                if (movieId.isNotBlank() && videoUrl.isNotBlank()) {
                    historyViewModel.saveProgress(movieId, movieTitle, videoUrl, player.currentPosition, player.duration, posterUrl, itemType)
                }
                player.removeListener(listener)
                player.release()
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    LaunchedEffect(player, videoUrl, movieId, itemType) {
        if (player != null) {
            try {
                player.setMediaItem(MediaItem.fromUri(Uri.parse(videoUrl)))
                player.prepare()
                val resumePosition = if (movieId.isNotBlank()) historyViewModel.resumePositionMillis(movieId, itemType) else 0L
                if (resumePosition > 0L) player.seekTo(resumePosition)
                player.playWhenReady = true
            } catch (_: Exception) {
                playbackError = "تعذر تهيئة مشغل الفيديو."
            }
        }
    }

    LaunchedEffect(player, movieId, videoUrl) {
        val activePlayer = player ?: return@LaunchedEffect
        while (true) {
            currentPosition = activePlayer.currentPosition.coerceAtLeast(0L)
            duration = activePlayer.duration.coerceAtLeast(0L)
            if (activePlayer.isPlaying && movieId.isNotBlank() && videoUrl.isNotBlank()) {
                historyViewModel.saveProgress(movieId, movieTitle, videoUrl, currentPosition, duration, posterUrl, itemType)
            }
            delay(5_000L)
        }
    }

    Box(Modifier.fillMaxSize().background(BackgroundPrimary)) {
        if (player != null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        useController = false
                        layoutParams = ViewGroup.LayoutParams(-1, -1)
                    }
                },
                update = { it.player = player }
            )
        }
        Column(Modifier.fillMaxWidth().align(Alignment.TopCenter).background(Color.Black.copy(alpha = .6f)).padding(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    if (player != null && movieId.isNotBlank() && videoUrl.isNotBlank()) {
                        historyViewModel.saveProgress(movieId, movieTitle, videoUrl, player.currentPosition, player.duration, posterUrl, itemType)
                    }
                    onBackClick()
                }) { Icon(Icons.Filled.ArrowBack, "رجوع", tint = Color.White) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        isFullscreen = !isFullscreen
                        activity?.requestedOrientation = if (isFullscreen) {
                            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        }
                    }, enabled = player != null) {
                        Icon(if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen, "ملء الشاشة", tint = Color.White)
                    }
                }
            }
            if (movieTitle.isNotBlank()) Text(movieTitle, color = Color.White)
        }
        if (!isUrlAllowed || playbackError != null) {
            Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(playbackError ?: "رابط الفيديو غير صالح أو غير آمن.", color = Color.White)
                if (isUrlAllowed) {
                    Button(onClick = { playbackError = null; player?.let { it.prepare(); it.playWhenReady = true } }) {
                        Text("إعادة المحاولة")
                    }
                }
            }
        } else {
            if (isBuffering) CircularProgressIndicator(Modifier.align(Alignment.Center), color = PrimaryRed)
            Column(Modifier.fillMaxWidth().align(Alignment.BottomCenter).background(Color.Black.copy(alpha = .6f)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Slider(
                    value = if (duration > 0L) (currentPosition.toFloat() / duration).coerceIn(0f, 1f) else 0f,
                    onValueChange = { fraction ->
                        if (duration > 0L) {
                            currentPosition = (fraction * duration).toLong()
                            player?.seekTo(currentPosition)
                        }
                    },
                    enabled = duration > 0L,
                    colors = SliderDefaults.colors(thumbColor = PrimaryRed, activeTrackColor = PrimaryRed)
                )
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { player?.let { if (it.isPlaying) it.pause() else it.play() } }) {
                        Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, "تشغيل أو إيقاف", tint = Color.White)
                    }
                    Text("${formatTime(currentPosition)} / ${formatTime(duration)}", color = Color.White, modifier = Modifier.weight(1f))
                    IconButton(onClick = { isMuted = !isMuted; player?.volume = if (isMuted) 0f else 1f }) {
                        Icon(if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp, "الصوت", tint = Color.White)
                    }
                }
            }
            if (!isPlaying && !isBuffering) {
                IconButton(
                    onClick = { player?.play() },
                    modifier = Modifier.align(Alignment.Center).background(PrimaryRed, CircleShape)
                ) { Icon(Icons.Filled.PlayArrow, "تشغيل", tint = Color.White) }
            }
        }
    }
}

private fun isSafeVideoUrl(raw: String): Boolean = if (raw.isBlank() || raw.length > 4096) false else runCatching {
    val uri = Uri.parse(raw)
    (uri.scheme == "https" || uri.scheme == "http") && !uri.host.isNullOrBlank() && uri.userInfo == null
}.getOrDefault(false)

private fun formatTime(milliseconds: Long): String {
    val safe = milliseconds.coerceAtLeast(0L)
    val seconds = safe / 1000 % 60
    val minutes = safe / 60000 % 60
    val hours = safe / 3600000
    return if (hours > 0) String.format("%02d:%02d:%02d", hours, minutes, seconds)
    else String.format("%02d:%02d", minutes, seconds)
}
