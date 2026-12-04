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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.cinemahub.app.presentation.viewmodel.WatchHistoryViewModel
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextSecondary
import kotlinx.coroutines.delay

private data class VideoQualityOption(val label: String, val maxWidth: Int, val maxHeight: Int) {
    companion object {
        val options = listOf(
            VideoQualityOption("تلقائي", Int.MAX_VALUE, Int.MAX_VALUE),
            VideoQualityOption("1080p", 1920, 1080),
            VideoQualityOption("720p", 1280, 720),
            VideoQualityOption("480p", 854, 480),
            VideoQualityOption("360p", 640, 360)
        )
    }
}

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
    var selectedQuality by remember { mutableStateOf(VideoQualityOption.options.first()) }
    var showQualityMenu by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var subtitleUrl by remember { mutableStateOf("") }
    var subtitleLanguage by remember { mutableStateOf("ar") }
    var subtitleError by remember { mutableStateOf<String?>(null) }
    var subtitleEnabled by remember { mutableStateOf(true) }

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
                    if (state == Player.STATE_READY || state == Player.STATE_ENDED) duration = player.duration.coerceAtLeast(0L)
                }
                override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                    isPlaying = false
                    isBuffering = false
                    playbackError = "تعذر تشغيل هذا الفيديو. تحقق من رابط الإضافة أو جرّب مصدراً آخر."
                }
            }
            player.addListener(listener)
            onDispose {
                if (movieId.isNotBlank() && videoUrl.isNotBlank()) historyViewModel.saveProgress(movieId, movieTitle, videoUrl, player.currentPosition, player.duration, posterUrl, itemType)
                player.removeListener(listener)
                player.release()
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }

    LaunchedEffect(player, videoUrl, movieId, itemType) {
        if (player != null) try {
            player.setMediaItem(MediaItem.fromUri(Uri.parse(videoUrl)))
            player.prepare()
            val resume = if (movieId.isNotBlank()) historyViewModel.resumePositionMillis(movieId, itemType) else 0L
            if (resume > 0L) player.seekTo(resume)
            player.playWhenReady = true
        } catch (_: Exception) { playbackError = "تعذر تهيئة مشغل الفيديو." }
    }
    LaunchedEffect(player, movieId, videoUrl) {
        val active = player ?: return@LaunchedEffect
        while (true) {
            currentPosition = active.currentPosition.coerceAtLeast(0L)
            duration = active.duration.coerceAtLeast(0L)
            if (active.isPlaying && movieId.isNotBlank() && videoUrl.isNotBlank()) historyViewModel.saveProgress(movieId, movieTitle, videoUrl, currentPosition, duration, posterUrl, itemType)
            delay(5_000L)
        }
    }

    if (showSubtitleDialog) AlertDialog(
        onDismissRequest = { showSubtitleDialog = false },
        title = { Text("إضافة ملف ترجمة") },
        text = {
            Column {
                Text("أدخل رابط ترجمة بصيغة SRT أو VTT أو TTML أو SSA.", color = TextSecondary)
                OutlinedTextField(subtitleUrl, { subtitleUrl = it }, label = { Text("رابط ملف الترجمة") }, singleLine = true)
                OutlinedTextField(subtitleLanguage, { subtitleLanguage = it.take(8) }, label = { Text("رمز اللغة") }, singleLine = true)
                subtitleError?.let { Text(it, color = Color.Red) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val mime = subtitleMimeType(subtitleUrl)
                val active = player
                val current = active?.currentMediaItem
                if (!isSafeVideoUrl(subtitleUrl) || mime == null) subtitleError = "تحقق من الرابط وصيغة الترجمة."
                else if (active != null && current != null) {
                    val subtitle = MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitleUrl))
                        .setMimeType(mime).setLanguage(subtitleLanguage.ifBlank { "und" })
                        .setSelectionFlags(C.SELECTION_FLAG_DEFAULT).build()
                    active.setMediaItem(current.buildUpon().setSubtitleConfigurations(current.localConfiguration?.subtitleConfigurations.orEmpty() + subtitle).build(), active.currentPosition)
                    active.prepare()
                    active.playWhenReady = true
                    subtitleEnabled = true
                    showSubtitleDialog = false
                } else subtitleError = "المشغل غير جاهز."
            }) { Text("إضافة") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    player?.let { it.trackSelectionParameters = it.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build() }
                    subtitleEnabled = false
                    showSubtitleDialog = false
                }) { Text("إيقاف الترجمة") }
                TextButton(onClick = { showSubtitleDialog = false }) { Text("إلغاء") }
            }
        }
    )

    Box(Modifier.fillMaxSize().background(BackgroundPrimary)) {
        if (player != null) AndroidView(
            Modifier.fillMaxSize(),
            factory = { PlayerView(it).apply { this.player = player; useController = false; layoutParams = ViewGroup.LayoutParams(-1, -1) } },
            update = { it.player = player }
        )
        Column(Modifier.fillMaxWidth().align(Alignment.TopCenter).background(Color.Black.copy(alpha = .6f)).padding(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    if (player != null && movieId.isNotBlank() && videoUrl.isNotBlank()) historyViewModel.saveProgress(movieId, movieTitle, videoUrl, player.currentPosition, player.duration, posterUrl, itemType)
                    onBackClick()
                }) { Icon(Icons.Filled.ArrowBack, "رجوع", tint = Color.White) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box {
                        IconButton(onClick = { showQualityMenu = true }, enabled = player != null) { Icon(Icons.Filled.Settings, "جودة الفيديو", tint = Color.White) }
                        DropdownMenu(showQualityMenu, { showQualityMenu = false }) {
                            VideoQualityOption.options.forEach { option -> DropdownMenuItem(
                                text = { Text(if (selectedQuality == option) "✓ ${option.label}" else option.label) },
                                onClick = {
                                    selectedQuality = option
                                    player?.let { it.trackSelectionParameters = it.trackSelectionParameters.buildUpon().setMaxVideoSize(option.maxWidth, option.maxHeight).build() }
                                    showQualityMenu = false
                                }
                            ) }
                        }
                    }
                    IconButton(onClick = { showSubtitleDialog = true }, enabled = player != null) { Icon(Icons.Filled.ClosedCaption, "إعدادات الترجمة", tint = if (subtitleEnabled) PrimaryRed else Color.White) }
                    IconButton(onClick = {
                        isFullscreen = !isFullscreen
                        activity?.requestedOrientation = if (isFullscreen) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    }, enabled = player != null) { Icon(if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen, "ملء الشاشة", tint = Color.White) }
                }
            }
            if (movieTitle.isNotBlank()) Text(movieTitle, color = Color.White)
            Text("الجودة: ${selectedQuality.label}", color = TextSecondary, fontSize = 12.sp)
        }
        if (!isUrlAllowed || playbackError != null) {
            Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(playbackError ?: "رابط الفيديو غير صالح أو غير آمن.", color = Color.White)
                if (isUrlAllowed) Button(onClick = { playbackError = null; player?.let { it.prepare(); it.playWhenReady = true } }) { Text("إعادة المحاولة") }
            }
        } else {
            if (isBuffering) CircularProgressIndicator(Modifier.align(Alignment.Center), color = PrimaryRed)
            Column(Modifier.fillMaxWidth().align(Alignment.BottomCenter).background(Color.Black.copy(alpha = .6f)).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Slider(value = if (duration > 0L) (currentPosition.toFloat() / duration).coerceIn(0f, 1f) else 0f, onValueChange = { fraction ->
                    if (duration > 0L) { currentPosition = (fraction * duration).toLong(); player?.seekTo(currentPosition) }
                }, enabled = duration > 0L, colors = SliderDefaults.colors(thumbColor = PrimaryRed, activeTrackColor = PrimaryRed))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { player?.let { if (it.isPlaying) it.pause() else it.play() } }) { Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, "تشغيل/إيقاف", tint = Color.White) }
                    Text("${formatTime(currentPosition)} / ${formatTime(duration)}", color = Color.White, modifier = Modifier.weight(1f))
                    IconButton(onClick = { isMuted = !isMuted; player?.volume = if (isMuted) 0f else 1f }) { Icon(if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp, "الصوت", tint = Color.White) }
                }
            }
            if (!isPlaying && !isBuffering) IconButton(onClick = { player?.play() }, modifier = Modifier.align(Alignment.Center).background(PrimaryRed, CircleShape)) { Icon(Icons.Filled.PlayArrow, "تشغيل", tint = Color.White) }
        }
    }
}

private fun subtitleMimeType(url: String): String? = when {
    url.substringBefore('?').endsWith(".srt", true) -> MimeTypes.APPLICATION_SUBRIP
    url.substringBefore('?').endsWith(".vtt", true) -> MimeTypes.TEXT_VTT
    url.substringBefore('?').endsWith(".ttml", true) || url.substringBefore('?').endsWith(".xml", true) -> MimeTypes.APPLICATION_TTML
    url.substringBefore('?').endsWith(".ssa", true) || url.substringBefore('?').endsWith(".ass", true) -> MimeTypes.TEXT_SSA
    else -> null
}
private fun isSafeVideoUrl(raw: String): Boolean = if (raw.isBlank() || raw.length > 4096) false else runCatching {
    val uri = Uri.parse(raw)
    (uri.scheme == "https" || uri.scheme == "http") && !uri.host.isNullOrBlank() && uri.userInfo == null
}.getOrDefault(false)
fun formatTime(milliseconds: Long): String {
    val safe = milliseconds.coerceAtLeast(0L)
    val seconds = safe / 1000 % 60
    val minutes = safe / 60000 % 60
    val hours = safe / 3600000
    return if (hours > 0) String.format("%02d:%02d:%02d", hours, minutes, seconds) else String.format("%02d:%02d", minutes, seconds)
}
