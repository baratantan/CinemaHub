package com.cinemahub.app.presentation.screens.player

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.PrimaryRed
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class PlayerDragAxis {
    VOLUME,
    BRIGHTNESS,
    HORIZONTAL_SEEK,
    IGNORED
}

sealed interface GestureHudState {
    data object Hidden : GestureHudState
    data class Volume(val fraction: Float, val percent: Int) : GestureHudState
    data class Brightness(val fraction: Float, val percent: Int) : GestureHudState
    data class HorizontalSeek(
        val targetMs: Long,
        val durationMs: Long,
        val deltaMs: Long
    ) : GestureHudState
}

data class DoubleTapSeekFeedback(
    val isForward: Boolean,
    val totalSeconds: Int,
    val pulseId: Int,
    val stepSeconds: Int = 10
)

class PlayerGestureState internal constructor(
    initialBrightness: Float
) {
    var hudState by mutableStateOf<GestureHudState>(GestureHudState.Hidden)
        internal set

    var isActivelyDragging by mutableStateOf(false)
        internal set

    var hudHideToken by mutableIntStateOf(0)
        internal set

    var doubleTapFeedback by mutableStateOf<DoubleTapSeekFeedback?>(null)
        internal set

    internal var brightnessFraction by mutableFloatStateOf(initialBrightness)

    internal fun scheduleHudHide() {
        isActivelyDragging = false
        hudHideToken += 1
    }
}

@Composable
fun rememberPlayerGestureState(activity: Activity?): PlayerGestureState {
    val context = LocalContext.current
    val initialBrightness = remember(activity) {
        val windowBrightness = activity?.window?.attributes?.screenBrightness ?: -1f
        if (windowBrightness in 0.01f..1.0f) {
            windowBrightness
        } else {
            val sysVal = runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
            }.getOrDefault(128)
            (sysVal / 255f).coerceIn(0.01f, 1.0f)
        }
    }
    val initialWindowOverride = remember(activity) {
        activity?.window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }

    val state = remember(activity) { PlayerGestureState(initialBrightness) }

    // Restore window brightness when leaving the player screen so system brightness is untouched
    DisposableEffect(activity) {
        onDispose {
            activity?.window?.let { win ->
                val params = win.attributes
                params.screenBrightness = initialWindowOverride
                win.attributes = params
            }
        }
    }

    LaunchedEffect(state.hudHideToken, state.isActivelyDragging) {
        if (!state.isActivelyDragging && state.hudState != GestureHudState.Hidden) {
            delay(850L)
            if (!state.isActivelyDragging) {
                state.hudState = GestureHudState.Hidden
            }
        }
    }

    LaunchedEffect(state.doubleTapFeedback?.pulseId) {
        if (state.doubleTapFeedback != null) {
            delay(850L)
            state.doubleTapFeedback = null
        }
    }

    return state
}

@Composable
fun PlayerGestureCaptureSurface(
    gestureState: PlayerGestureState,
    enabled: Boolean,
    canSeek: Boolean,
    durationMs: Long,
    getCurrentPositionMs: () -> Long,
    onSingleTap: () -> Unit,
    onDoubleTapSeek: (deltaMs: Long) -> Unit,
    onHorizontalSeekCommit: (targetMs: Long) -> Unit,
    onVolumeUnmuteIfNeeded: () -> Unit,
    modifier: Modifier = Modifier,
    seekStepSeconds: Int = 10
) {
    if (!enabled) return

    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    val latestCanSeek by rememberUpdatedState(canSeek)
    val latestDurationMs by rememberUpdatedState(durationMs)
    val latestGetPosition by rememberUpdatedState(getCurrentPositionMs)
    val latestOnSingleTap by rememberUpdatedState(onSingleTap)
    val latestOnDoubleTapSeek by rememberUpdatedState(onDoubleTapSeek)
    val latestOnSeekCommit by rememberUpdatedState(onHorizontalSeekCommit)
    val latestOnUnmute by rememberUpdatedState(onVolumeUnmuteIfNeeded)
    val latestSeekStepSeconds by rememberUpdatedState(seekStepSeconds.coerceIn(5, 60))

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("player_gesture_surface")
            .pointerInput(canSeek) {
                detectTapGestures(
                    onTap = {
                        latestOnSingleTap()
                    },
                    onDoubleTap = if (canSeek) {
                        { tapOffset ->
                            val isRightHalf = tapOffset.x >= size.width / 2f
                            val stepSec = latestSeekStepSeconds
                            val stepMs = if (isRightHalf) stepSec * 1_000L else -(stepSec * 1_000L)
                            latestOnDoubleTapSeek(stepMs)
                            val prev = gestureState.doubleTapFeedback
                            val accumulated = if (prev != null && prev.isForward == isRightHalf) {
                                prev.totalSeconds + stepSec
                            } else {
                                stepSec
                            }
                            gestureState.doubleTapFeedback = DoubleTapSeekFeedback(
                                isForward = isRightHalf,
                                totalSeconds = accumulated,
                                pulseId = (prev?.pulseId ?: 0) + 1,
                                stepSeconds = stepSec
                            )
                        }
                    } else {
                        null
                    }
                )
            }
            .pointerInput(Unit) {
                var volumeFraction = 0.5f
                var lastAppliedVolumeStep = -1
                var maxVolumeSteps = 15
                var seekStartMs = 0L
                var seekDeltaAccPx = 0f
                var pendingSeekTargetMs = 0L

                fun applyVolumeDelta(deltaY: Float, containerHeightPx: Float) {
                    val sensitivityPx = (containerHeightPx * 0.65f).coerceAtLeast(180f)
                    volumeFraction = (volumeFraction - deltaY / sensitivityPx).coerceIn(0f, 1f)
                    val targetStep = (volumeFraction * maxVolumeSteps).roundToInt().coerceIn(0, maxVolumeSteps)
                    if (targetStep != lastAppliedVolumeStep) {
                        audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, targetStep, 0)
                        lastAppliedVolumeStep = targetStep
                        if (targetStep > 0) {
                            latestOnUnmute()
                        }
                    }
                    val percent = (volumeFraction * 100f).roundToInt().coerceIn(0, 100)
                    gestureState.hudState = GestureHudState.Volume(volumeFraction, percent)
                }

                fun applyBrightnessDelta(deltaY: Float, containerHeightPx: Float) {
                    val sensitivityPx = (containerHeightPx * 0.65f).coerceAtLeast(180f)
                    val nextBrightness = (gestureState.brightnessFraction - deltaY / sensitivityPx)
                        .coerceIn(0.01f, 1.0f)
                    gestureState.brightnessFraction = nextBrightness
                    activity?.window?.let { win ->
                        val params = win.attributes
                        params.screenBrightness = nextBrightness
                        win.attributes = params
                    }
                    val percent = (nextBrightness * 100f).roundToInt().coerceIn(1, 100)
                    gestureState.hudState = GestureHudState.Brightness(nextBrightness, percent)
                }

                fun applyHorizontalSeekDelta(deltaX: Float, containerWidthPx: Float) {
                    val dur = latestDurationMs
                    if (dur <= 0L) return
                    seekDeltaAccPx += deltaX
                    val widthSpan = containerWidthPx.coerceAtLeast(300f)
                    val deltaMs = ((seekDeltaAccPx / widthSpan) * 90_000f).toLong()
                    val targetMs = (seekStartMs + deltaMs).coerceIn(0L, dur)
                    pendingSeekTargetMs = targetMs
                    gestureState.hudState = GestureHudState.HorizontalSeek(
                        targetMs = targetMs,
                        durationMs = dur,
                        deltaMs = targetMs - seekStartMs
                    )
                }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    val touchSlop = viewConfiguration.touchSlop
                    var totalDx = 0f
                    var totalDy = 0f
                    var axis: PlayerDragAxis? = null
                    var pointerId = down.id
                    var finishedCleanly = false

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                                ?: event.changes.firstOrNull { it.pressed }
                                ?: break
                            pointerId = change.id
                            if (!change.pressed) {
                                finishedCleanly = true
                                break
                            }
                            val delta = change.positionChange()
                            if (delta == Offset.Zero) continue

                            if (axis == null) {
                                totalDx += delta.x
                                totalDy += delta.y
                                val absX = abs(totalDx)
                                val absY = abs(totalDy)
                                if (absX > touchSlop || absY > touchSlop) {
                                    axis = if (absX > absY) {
                                        if (latestCanSeek && latestDurationMs > 0L) {
                                            PlayerDragAxis.HORIZONTAL_SEEK
                                        } else {
                                            PlayerDragAxis.IGNORED
                                        }
                                    } else {
                                        if (startPos.x >= size.width / 2f) {
                                            PlayerDragAxis.VOLUME
                                        } else {
                                            PlayerDragAxis.BRIGHTNESS
                                        }
                                    }
                                    change.consume()
                                    if (axis != PlayerDragAxis.IGNORED) {
                                        gestureState.isActivelyDragging = true
                                    }
                                    when (axis) {
                                        PlayerDragAxis.VOLUME -> {
                                            maxVolumeSteps = audioManager
                                                ?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                                ?.coerceAtLeast(1) ?: 15
                                            val currentVol = audioManager
                                                ?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
                                            lastAppliedVolumeStep = currentVol
                                            volumeFraction = (currentVol / maxVolumeSteps.toFloat()).coerceIn(0f, 1f)
                                            applyVolumeDelta(totalDy, size.height.toFloat())
                                        }

                                        PlayerDragAxis.BRIGHTNESS -> {
                                            applyBrightnessDelta(totalDy, size.height.toFloat())
                                        }

                                        PlayerDragAxis.HORIZONTAL_SEEK -> {
                                            seekStartMs = latestGetPosition().coerceAtLeast(0L)
                                            pendingSeekTargetMs = seekStartMs
                                            seekDeltaAccPx = 0f
                                            applyHorizontalSeekDelta(totalDx, size.width.toFloat())
                                        }

                                        PlayerDragAxis.IGNORED, null -> Unit
                                    }
                                }
                            } else {
                                change.consume()
                                when (axis) {
                                    PlayerDragAxis.VOLUME -> applyVolumeDelta(delta.y, size.height.toFloat())
                                    PlayerDragAxis.BRIGHTNESS -> applyBrightnessDelta(delta.y, size.height.toFloat())
                                    PlayerDragAxis.HORIZONTAL_SEEK -> applyHorizontalSeekDelta(delta.x, size.width.toFloat())
                                    PlayerDragAxis.IGNORED -> Unit
                                }
                            }
                        }
                    } finally {
                        if (axis != null && axis != PlayerDragAxis.IGNORED) {
                            if (finishedCleanly && axis == PlayerDragAxis.HORIZONTAL_SEEK && latestDurationMs > 0L) {
                                latestOnSeekCommit(pendingSeekTargetMs)
                            }
                            gestureState.scheduleHudHide()
                        } else {
                            gestureState.isActivelyDragging = false
                        }
                    }
                }
            }
    )
}

@Composable
fun PlayerGestureFeedbackOverlay(
    gestureState: PlayerGestureState,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Box(modifier = modifier.fillMaxSize()) {
        // Left & Right Double-Tap Ripple Animations (always physical left/right)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(modifier = Modifier.fillMaxSize()) {
                val tapFeedback = gestureState.doubleTapFeedback
                DoubleTapSideRipple(
                    visible = tapFeedback != null && !tapFeedback.isForward,
                    isForward = false,
                    seconds = tapFeedback?.totalSeconds ?: 10,
                    pulseId = tapFeedback?.pulseId ?: 0,
                    stepSeconds = tapFeedback?.stepSeconds ?: 10,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth(0.42f)
                        .fillMaxHeight()
                )
                DoubleTapSideRipple(
                    visible = tapFeedback != null && tapFeedback.isForward,
                    isForward = true,
                    seconds = tapFeedback?.totalSeconds ?: 10,
                    pulseId = tapFeedback?.pulseId ?: 0,
                    stepSeconds = tapFeedback?.stepSeconds ?: 10,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxWidth(0.42f)
                        .fillMaxHeight()
                )
            }
        }

        // Centered Gesture HUD (Volume / Brightness / Horizontal Seek)
        AnimatedVisibility(
            visible = gestureState.hudState != GestureHudState.Hidden,
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.92f, animationSpec = tween(140)),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.94f, animationSpec = tween(160)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            when (val hud = gestureState.hudState) {
                is GestureHudState.Volume -> VolumeOrBrightnessHud(
                    icon = when {
                        hud.percent <= 0 -> Icons.Filled.VolumeOff
                        hud.percent < 50 -> Icons.Filled.VolumeDown
                        else -> Icons.Filled.VolumeUp
                    },
                    label = strings.gestureVolume,
                    percent = hud.percent,
                    fraction = hud.fraction,
                    accentColor = PrimaryRed,
                    testTag = "player_volume_hud"
                )

                is GestureHudState.Brightness -> VolumeOrBrightnessHud(
                    icon = when {
                        hud.percent < 35 -> Icons.Filled.BrightnessLow
                        hud.percent < 75 -> Icons.Filled.BrightnessMedium
                        else -> Icons.Filled.BrightnessHigh
                    },
                    label = strings.gestureBrightness,
                    percent = hud.percent,
                    fraction = hud.fraction,
                    accentColor = AccentGold,
                    testTag = "player_brightness_hud"
                )

                is GestureHudState.HorizontalSeek -> HorizontalSeekHud(
                    targetMs = hud.targetMs,
                    durationMs = hud.durationMs,
                    deltaMs = hud.deltaMs
                )

                GestureHudState.Hidden -> Unit
            }
        }
    }
}

@Composable
private fun DoubleTapSideRipple(
    visible: Boolean,
    isForward: Boolean,
    seconds: Int,
    pulseId: Int,
    stepSeconds: Int,
    modifier: Modifier = Modifier
) {
    val rippleScale = remember { Animatable(0.65f) }
    val rippleAlpha = remember { Animatable(0f) }

    LaunchedEffect(visible, pulseId) {
        if (visible) {
            rippleScale.snapTo(0.6f)
            rippleAlpha.snapTo(0.95f)
            rippleScale.animateTo(
                targetValue = 1.15f,
                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing)
            )
            rippleAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 280)
            )
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(100)),
        exit = fadeOut(tween(200)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.22f),
                            PrimaryRed.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .testTag(if (isForward) "double_tap_forward_overlay" else "double_tap_rewind_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .scale(rippleScale.value)
                    .alpha(rippleAlpha.value.coerceAtLeast(0.25f))
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f))
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = Color(0xAA0C101B),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                ) {
                    val iconVector = when {
                        stepSeconds == 10 && isForward -> Icons.Filled.Forward10
                        stepSeconds == 10 && !isForward -> Icons.Filled.Replay10
                        isForward -> Icons.Filled.FastForward
                        else -> Icons.Filled.FastRewind
                    }
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .padding(14.dp)
                            .size(32.dp)
                    )
                }
                val strings = LocalAppStrings.current
                Text(
                    text = strings.formatDoubleTapFeedback(if (isForward) seconds else -seconds),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = TextStyle(textDirection = TextDirection.Ltr)
                )
            }
        }
    }
}

@Composable
private fun VolumeOrBrightnessHud(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    percent: Int,
    fraction: Float,
    accentColor: Color,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .width(210.dp)
            .testTag(testTag),
        color = Color(0xD90D101B),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = label,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = "$percent%",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = TextStyle(textDirection = TextDirection.Ltr)
                )
            }

            // Progress capsule bar (LTR for consistent left-to-right fill)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(accentColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun HorizontalSeekHud(
    targetMs: Long,
    durationMs: Long,
    deltaMs: Long
) {
    val isForward = deltaMs >= 0L
    val signedPrefix = if (isForward) "+" else "-"
    val deltaFormatted = "$signedPrefix${formatTime(abs(deltaMs))}"
    val progress = if (durationMs > 0L) (targetMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    Surface(
        modifier = Modifier
            .width(236.dp)
            .testTag("player_seek_hud"),
        color = Color(0xD90D101B),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isForward) Icons.Filled.FastForward else Icons.Filled.FastRewind,
                    contentDescription = null,
                    tint = if (isForward) PrimaryRed else AccentGold,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = deltaFormatted,
                    color = if (isForward) PrimaryRed else AccentGold,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = TextStyle(textDirection = TextDirection.Ltr)
                )
            }

            Text(
                text = "${formatTime(targetMs)} / ${formatTime(durationMs)}",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(textDirection = TextDirection.Ltr)
            )

            Spacer(Modifier.height(2.dp))

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.16f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(PrimaryRed)
                    )
                }
            }
        }
    }
}

@Composable
fun PlayerScreenLockOverlay(
    locked: Boolean,
    showUnlockPrompt: Boolean,
    onScreenTap: () -> Unit,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!locked) return

    val strings = LocalAppStrings.current
    val latestOnScreenTap by rememberUpdatedState(onScreenTap)

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val touchSlop = viewConfiguration.touchSlop
                    var moved = false
                    var finishedCleanly = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull { it.pressed }
                            ?: break
                        if (!change.pressed) {
                            finishedCleanly = true
                            break
                        }
                        if ((change.position - down.position).getDistance() > touchSlop) {
                            moved = true
                        }
                        change.consume()
                    }
                    if (finishedCleanly && !moved) {
                        latestOnScreenTap()
                    }
                }
            }
            .testTag("player_locked_overlay")
    ) {
        AnimatedVisibility(
            visible = showUnlockPrompt,
            enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.9f, animationSpec = tween(150)),
            exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.9f, animationSpec = tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 32.dp)
        ) {
            Surface(
                color = Color(0xD90D101B),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, PrimaryRed.copy(alpha = 0.7f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onUnlock)
                    .testTag("player_unlock_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LockOpen,
                        contentDescription = strings.playerUnlockDesc,
                        tint = PrimaryRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.playerUnlockLabel,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

