package com.cinemahub.app.presentation.screens.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinemahub.app.player.DvrRecorder
import com.cinemahub.app.player.DvrRecording
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.BackgroundTertiary
import com.cinemahub.app.ui.theme.ErrorColor
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class AudioTrackOption(
    val id: String,
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSelected: Boolean
)

data class VideoQualityOption(
    val id: String,
    val label: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val height: Int,
    val bitrate: Int,
    val isSelected: Boolean
)

data class StreamServerOption(
    val index: Int,
    val label: String,
    val url: String
)

enum class SleepTimerOption(val minutes: Int?) {
    OFF(null),
    MIN_15(15),
    MIN_30(30),
    MIN_45(45),
    MIN_60(60),
    END_OF_EPISODE(-1)
}

@Composable
fun PlayerAdvancedMenuDialog(
    isLiveMode: Boolean,
    qualitySummary: String,
    audioBoostPercent: Int,
    playbackSpeed: Float,
    aspectLabel: String,
    sleepSummary: String?,
    canRecordDvr: Boolean,
    isDvrRecording: Boolean,
    dvrElapsedText: String,
    dvrRecordingsCount: Int,
    canEnterPip: Boolean,
    onOpenQualityServers: () -> Unit,
    onOpenAudioBoost: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenSpeed: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onToggleDvrRecording: () -> Unit,
    onOpenDvrLibrary: () -> Unit,
    onEnterPip: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BackgroundSecondary,
        modifier = Modifier.testTag("player_advanced_menu_dialog"),
        title = {
            Text(
                text = strings.playerAdvancedToolsTitle,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item(key = "quality_servers") {
                    AdvancedMenuRow(
                        icon = Icons.Filled.HighQuality,
                        title = strings.playerQualityServersTitle,
                        value = qualitySummary,
                        testTag = "advanced_menu_quality",
                        onClick = {
                            onDismiss()
                            onOpenQualityServers()
                        }
                    )
                }
                item(key = "audio_boost") {
                    AdvancedMenuRow(
                        icon = Icons.Filled.GraphicEq,
                        title = "${strings.playerAudioLabel} • ${strings.playerAudioBoostLabel}",
                        value = "${audioBoostPercent}%",
                        testTag = "advanced_menu_audio",
                        onClick = {
                            onDismiss()
                            onOpenAudioBoost()
                        }
                    )
                }
                item(key = "sleep_timer") {
                    AdvancedMenuRow(
                        icon = Icons.Filled.Bedtime,
                        title = strings.playerSleepTimerTitle,
                        value = sleepSummary ?: strings.playerSleepOff,
                        testTag = "advanced_menu_sleep_timer",
                        onClick = {
                            onDismiss()
                            onOpenSleepTimer()
                        }
                    )
                }
                if (!isLiveMode) {
                    item(key = "speed") {
                        AdvancedMenuRow(
                            icon = Icons.Filled.Speed,
                            title = strings.playerSpeedLabel,
                            value = "${playbackSpeed}x",
                            testTag = "advanced_menu_speed",
                            onClick = {
                                onDismiss()
                                onOpenSpeed()
                            }
                        )
                    }
                }
                item(key = "aspect") {
                    AdvancedMenuRow(
                        icon = Icons.Filled.AspectRatio,
                        title = strings.playerAspectSheetTitle,
                        value = aspectLabel,
                        testTag = "advanced_menu_aspect",
                        onClick = {
                            onCycleAspectRatio()
                            onDismiss()
                        }
                    )
                }
                if (canRecordDvr || isDvrRecording) {
                    item(key = "dvr_toggle") {
                        AdvancedMenuRow(
                            icon = Icons.Filled.FiberManualRecord,
                            iconTint = if (isDvrRecording) PrimaryRed else Color(0xFFFF6B6B),
                            title = if (isDvrRecording) strings.playerDvrStopLabel else strings.playerDvrRecordLabel,
                            value = if (isDvrRecording) dvrElapsedText else null,
                            highlightValue = isDvrRecording,
                            testTag = "advanced_menu_dvr_toggle",
                            onClick = {
                                onToggleDvrRecording()
                                onDismiss()
                            }
                        )
                    }
                }
                item(key = "dvr_library") {
                    AdvancedMenuRow(
                        icon = Icons.Filled.VideoLibrary,
                        title = strings.playerDvrRecordingsTitle,
                        value = dvrRecordingsCount.takeIf { it > 0 }?.toString(),
                        testTag = "advanced_menu_dvr_library",
                        onClick = {
                            onDismiss()
                            onOpenDvrLibrary()
                        }
                    )
                }
                if (canEnterPip) {
                    item(key = "pip") {
                        AdvancedMenuRow(
                            icon = Icons.Filled.PictureInPictureAlt,
                            title = strings.playerPipLabel,
                            value = null,
                            testTag = "advanced_menu_pip",
                            onClick = {
                                onDismiss()
                                onEnterPip()
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = PrimaryRed)
            }
        }
    )
}

@Composable
private fun AdvancedMenuRow(
    icon: ImageVector,
    title: String,
    value: String?,
    testTag: String,
    iconTint: Color = TextPrimary,
    highlightValue: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!value.isNullOrBlank()) {
            Surface(
                color = if (highlightValue) PrimaryRed.copy(alpha = 0.22f) else BackgroundTertiary,
                shape = RoundedCornerShape(50),
                border = if (highlightValue) BorderStroke(1.dp, PrimaryRed) else null
            ) {
                Text(
                    text = value,
                    color = if (highlightValue) PrimaryRed else TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun PlayerQualityAndServerDialog(
    qualityOptions: List<VideoQualityOption>,
    isAutoQuality: Boolean,
    servers: List<StreamServerOption>,
    activeServerIndex: Int,
    onSelectAutoQuality: () -> Unit,
    onSelectQualityOption: (VideoQualityOption) -> Unit,
    onSelectServer: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BackgroundSecondary,
        modifier = Modifier.testTag("player_quality_server_dialog"),
        title = {
            Text(
                text = strings.playerQualityServersTitle,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item(key = "quality_header") {
                    Text(
                        text = strings.playerQualitySheetTitle,
                        color = PrimaryRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 4.dp, horizontal = 6.dp)
                    )
                }
                item(key = "quality_auto") {
                    SelectableCheckRow(
                        label = strings.playerQualityAutoOption,
                        selected = isAutoQuality,
                        testTag = "quality_option_auto",
                        onClick = {
                            onSelectAutoQuality()
                            onDismiss()
                        }
                    )
                }
                items(qualityOptions, key = { it.id }) { option ->
                    SelectableCheckRow(
                        label = option.label,
                        selected = !isAutoQuality && option.isSelected,
                        testTag = "quality_option_${option.id}",
                        onClick = {
                            onSelectQualityOption(option)
                            onDismiss()
                        }
                    )
                }
                if (servers.size > 1) {
                    item(key = "servers_divider") {
                        Divider(
                            color = BackgroundTertiary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        Text(
                            text = strings.playerStreamServersTitle,
                            color = PrimaryRed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 6.dp)
                        )
                    }
                    items(servers, key = { "srv_${it.index}" }) { server ->
                        SelectableCheckRow(
                            label = server.label,
                            selected = server.index == activeServerIndex,
                            testTag = "stream_server_${server.index}",
                            onClick = {
                                onSelectServer(server.index)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = PrimaryRed)
            }
        }
    )
}

@Composable
fun PlayerAudioAndBoostDialog(
    audioOptions: List<AudioTrackOption>,
    isAutoAudio: Boolean,
    audioBoostPercent: Int,
    onSelectAutoAudio: () -> Unit,
    onSelectAudioOption: (AudioTrackOption) -> Unit,
    onChangeAudioBoost: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BackgroundSecondary,
        modifier = Modifier.testTag("player_audio_boost_dialog"),
        title = {
            Text(
                text = strings.playerAudioSheetTitle,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.playerAudioBoostLabel,
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${audioBoostPercent}%",
                        color = if (audioBoostPercent > 100) PrimaryRed else TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (audioBoostPercent != 100) {
                        TextButton(onClick = { onChangeAudioBoost(100) }) {
                            Text(strings.reset, color = PrimaryRed, fontSize = 12.sp)
                        }
                    }
                }
                Slider(
                    value = audioBoostPercent.toFloat(),
                    onValueChange = { raw ->
                        val stepped = ((raw / 10f).roundToInt() * 10).coerceIn(100, 200)
                        onChangeAudioBoost(stepped)
                    },
                    valueRange = 100f..200f,
                    steps = 9,
                    colors = SliderDefaults.colors(
                        thumbColor = PrimaryRed,
                        activeTrackColor = PrimaryRed,
                        inactiveTrackColor = BackgroundTertiary
                    ),
                    modifier = Modifier.testTag("audio_boost_slider")
                )
                Divider(color = BackgroundTertiary, modifier = Modifier.padding(vertical = 8.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    item(key = "audio_auto") {
                        SelectableCheckRow(
                            label = strings.playerAudioAutoOption,
                            selected = isAutoAudio,
                            testTag = "audio_option_auto",
                            onClick = {
                                onSelectAutoAudio()
                                onDismiss()
                            }
                        )
                    }
                    items(audioOptions, key = { it.id }) { option ->
                        SelectableCheckRow(
                            label = option.label,
                            selected = !isAutoAudio && option.isSelected,
                            testTag = "audio_option_${option.id}",
                            onClick = {
                                onSelectAudioOption(option)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = PrimaryRed)
            }
        }
    )
}

@Composable
fun PlayerSleepTimerDialog(
    isLiveMode: Boolean,
    selectedOption: SleepTimerOption,
    onSelectOption: (SleepTimerOption) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val options = if (isLiveMode) {
        listOf(
            SleepTimerOption.OFF,
            SleepTimerOption.MIN_15,
            SleepTimerOption.MIN_30,
            SleepTimerOption.MIN_45,
            SleepTimerOption.MIN_60
        )
    } else {
        SleepTimerOption.entries
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BackgroundSecondary,
        modifier = Modifier.testTag("player_sleep_timer_dialog"),
        title = {
            Text(
                text = strings.playerSleepTimerTitle,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEach { option ->
                    val label = when (option) {
                        SleepTimerOption.OFF -> strings.playerSleepOff
                        SleepTimerOption.END_OF_EPISODE -> strings.playerSleepEndOfEpisode
                        else -> strings.formatSleepMinutes(option.minutes ?: 15)
                    }
                    SelectableCheckRow(
                        label = label,
                        selected = option == selectedOption,
                        testTag = "sleep_option_${option.name.lowercase(Locale.ROOT)}",
                        onClick = {
                            onSelectOption(option)
                            onDismiss()
                        }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = PrimaryRed)
            }
        }
    )
}

@Composable
fun PlayerDvrRecordingsDialog(
    recordings: List<DvrRecording>,
    onPlayRecording: (DvrRecording) -> Unit,
    onDeleteRecording: (DvrRecording) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BackgroundSecondary,
        modifier = Modifier.testTag("player_dvr_recordings_dialog"),
        title = {
            Text(
                text = strings.playerDvrRecordingsTitle,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (recordings.isEmpty()) {
                Text(
                    text = strings.playerDvrEmpty,
                    color = TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(recordings, key = { it.file.absolutePath }) { rec ->
                        Surface(
                            color = BackgroundTertiary,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rec.title,
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${DvrRecorder.formatBytes(rec.sizeBytes)} • ${dateFormat.format(Date(rec.createdAtMs))}",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onPlayRecording(rec)
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryRed.copy(alpha = 0.2f))
                                        .testTag("dvr_play_${rec.file.name}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = strings.playerDvrPlayLabel,
                                        tint = PrimaryRed
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteRecording(rec) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("dvr_delete_${rec.file.name}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = strings.playerDvrDeleteLabel,
                                        tint = ErrorColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close, color = PrimaryRed)
            }
        }
    )
}

@Composable
private fun SelectableCheckRow(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (selected) PrimaryRed else TextPrimary,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Filled.Check, contentDescription = null, tint = PrimaryRed)
        }
    }
}
