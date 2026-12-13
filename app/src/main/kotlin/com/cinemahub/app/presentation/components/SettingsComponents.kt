package com.cinemahub.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinemahub.app.R
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.data.preferences.ParentalPrefs
import com.cinemahub.app.data.preferences.PlaybackPrefs
import com.cinemahub.app.presentation.screens.player.PlayerSubtitleStyle
import com.cinemahub.app.presentation.screens.player.SubtitleBackgroundOption
import com.cinemahub.app.presentation.screens.player.SubtitleColorOption
import com.cinemahub.app.presentation.screens.player.SubtitleSizeOption
import com.cinemahub.app.presentation.viewmodel.ServerConnectionStatus
import com.cinemahub.app.presentation.viewmodel.SettingsStorageStats
import com.cinemahub.app.ui.localization.AppLanguage
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.localization.directionalBackIcon
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.ErrorColor
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.SuccessColor

@Composable
fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 10.dp, start = 4.dp)
    )
}

@Composable
fun SettingsGlassCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f)
        )
    ) {
        Column(content = content)
    }
}

@Composable
fun SettingsDivider() {
    Divider(
        modifier = Modifier.padding(start = 60.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    )
}

@Composable
fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PrimaryRed,
                modifier = Modifier
                    .padding(10.dp)
                    .size(20.dp)
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PrimaryRed
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsHeaderAndSummaryCard(
    currentLanguage: AppLanguage,
    enabledAddonsCount: Int,
    familyModeEnabled: Boolean,
    hasLocalServer: Boolean,
    onBackClick: (() -> Unit)?
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onBackClick != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = directionalBackIcon(),
                        contentDescription = strings.back,
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            Column {
                Text(
                    text = strings.settingsTitle,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.settingsSubtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, PrimaryRed.copy(alpha = 0.25f))
        ) {
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                PrimaryRed.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryBadge(label = currentLanguage.nativeLabel, accent = PrimaryRed)
                SummaryBadge(
                    label = strings.formatSettingsSummaryAddons(enabledAddonsCount),
                    accent = AccentGold
                )
                SummaryBadge(
                    label = if (familyModeEnabled) strings.settingsFamilyBadgeOn else strings.settingsFamilyBadgeOff,
                    accent = if (familyModeEnabled) SuccessColor else MaterialTheme.colorScheme.onSurfaceVariant
                )
                SummaryBadge(
                    label = if (hasLocalServer) strings.settingsServerBadgeConnected else strings.settingsServerBadgeUnset,
                    accent = if (hasLocalServer) SuccessColor else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SummaryBadge(label: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSubtitlesPreviewSection(
    style: PlayerSubtitleStyle,
    onUpdateStyle: (PlayerSubtitleStyle) -> Unit
) {
    val strings = LocalAppStrings.current
    SettingsGlassCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(color = PrimaryRed.copy(alpha = 0.15f), shape = CircleShape) {
                    Icon(
                        imageVector = Icons.Filled.Subtitles,
                        contentDescription = null,
                        tint = PrimaryRed,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = strings.settingsSubtitlesStyleTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.settingsSubtitlesStyleDesc,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF1A2236), BackgroundPrimary, Color(0xFF231824))
                        )
                    )
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(style.background.composeBgColor)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = strings.subtitlePreviewText,
                        color = style.color.composeColor,
                        fontSize = style.size.previewSizeSp.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("settings_subtitle_preview_text")
                    )
                }
            }

            Text(
                text = strings.subtitleFontSizeTitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SubtitleSizeOption.entries.forEach { option ->
                    SettingsOptionChip(
                        label = strings.subtitleSizeLabel(option),
                        selected = style.size == option,
                        onClick = { onUpdateStyle(style.copy(size = option)) },
                        modifier = Modifier.weight(1f),
                        testTag = "settings_sub_size_${option.name}"
                    )
                }
            }

            Text(
                text = strings.subtitleColorTitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SubtitleColorOption.entries.forEach { option ->
                    SettingsOptionChip(
                        label = strings.subtitleColorLabel(option),
                        selected = style.color == option,
                        leadingDotColor = option.composeColor,
                        onClick = { onUpdateStyle(style.copy(color = option)) },
                        modifier = Modifier.weight(1f),
                        testTag = "settings_sub_color_${option.name}"
                    )
                }
            }

            Text(
                text = strings.subtitleBgTitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SubtitleBackgroundOption.entries.forEach { option ->
                    SettingsOptionChip(
                        label = strings.subtitleBackgroundLabel(option),
                        selected = style.background == option,
                        onClick = { onUpdateStyle(style.copy(background = option)) },
                        modifier = Modifier.weight(1f),
                        testTag = "settings_sub_bg_${option.name}"
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsPlaybackSection(
    prefs: PlaybackPrefs,
    onAudioLangChange: (String) -> Unit,
    onSubtitleLangChange: (String) -> Unit,
    onSeekStepChange: (Int) -> Unit,
    onDefaultAspectChange: (Int) -> Unit,
    onAutoNextChange: (Boolean) -> Unit,
    onShowSkipIntroChange: (Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    SettingsGlassCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ChipOptionGroup(
                icon = Icons.Filled.RecordVoiceOver,
                title = strings.settingsAudioLangTitle,
                options = listOf(
                    CinemaHubPreferences.PREF_LANG_AUTO to strings.settingsPrefLangAuto,
                    CinemaHubPreferences.PREF_LANG_AR to strings.settingsPrefLangArabic,
                    CinemaHubPreferences.PREF_LANG_EN to strings.settingsPrefLangEnglish
                ),
                selectedKey = prefs.preferredAudioLang,
                onSelect = onAudioLangChange,
                testTagPrefix = "settings_audio_lang"
            )

            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            ChipOptionGroup(
                icon = Icons.Filled.Subtitles,
                title = strings.settingsSubLangTitle,
                options = listOf(
                    CinemaHubPreferences.PREF_LANG_AUTO to strings.settingsPrefLangAuto,
                    CinemaHubPreferences.PREF_LANG_AR to strings.settingsPrefLangArabic,
                    CinemaHubPreferences.PREF_LANG_EN to strings.settingsPrefLangEnglish,
                    CinemaHubPreferences.PREF_SUB_OFF to strings.settingsPrefSubOff
                ),
                selectedKey = prefs.preferredSubtitleLang,
                onSelect = onSubtitleLangChange,
                testTagPrefix = "settings_sub_lang"
            )

            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            ChipOptionGroup(
                icon = Icons.Filled.FastForward,
                title = strings.settingsSeekStepTitle,
                options = listOf(
                    10 to strings.formatSeekSecondsOption(10),
                    15 to strings.formatSeekSecondsOption(15),
                    30 to strings.formatSeekSecondsOption(30)
                ),
                selectedKey = prefs.seekStepSeconds,
                onSelect = onSeekStepChange,
                testTagPrefix = "settings_seek_step"
            )

            Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            ChipOptionGroup(
                icon = Icons.Filled.AspectRatio,
                title = strings.settingsDefaultAspectTitle,
                options = listOf(
                    0 to strings.playerAspectFit,
                    1 to strings.playerAspectFill,
                    2 to strings.playerAspectZoom
                ),
                selectedKey = prefs.defaultResizeModeIndex,
                onSelect = onDefaultAspectChange,
                testTagPrefix = "settings_aspect"
            )
        }

        SettingsDivider()
        SettingsToggleRow(
            icon = Icons.Filled.SkipNext,
            title = strings.settingsAutoNextEpisodeTitle,
            description = strings.settingsAutoNextEpisodeDesc,
            checked = prefs.autoPlayNextEpisode,
            testTag = "settings_auto_next_switch",
            onCheckedChange = onAutoNextChange
        )
        SettingsDivider()
        SettingsToggleRow(
            icon = Icons.Filled.SkipPrevious,
            title = strings.settingsShowSkipIntroTitle,
            description = strings.settingsShowSkipIntroDesc,
            checked = prefs.showSkipIntroButton,
            testTag = "settings_skip_intro_switch",
            onCheckedChange = onShowSkipIntroChange
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipOptionGroup(
    icon: ImageVector,
    title: String,
    options: List<Pair<T, String>>,
    selectedKey: T,
    onSelect: (T) -> Unit,
    testTagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PrimaryRed,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { (key, label) ->
                SettingsOptionChip(
                    label = label,
                    selected = selectedKey == key,
                    onClick = { onSelect(key) },
                    testTag = "${testTagPrefix}_${key}"
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingDotColor: Color? = null,
    testTag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = leadingDotColor?.let { dot ->
            {
                Surface(
                    modifier = Modifier.size(12.dp),
                    shape = CircleShape,
                    color = dot,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                ) {}
            }
        },
        label = {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = PrimaryRed,
            selectedLabelColor = Color.White,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = FilterChipDefaults.filterChipBorder(
            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            selectedBorderColor = PrimaryRed
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    )
}

@Composable
fun SettingsParentalSection(
    parentalPrefs: ParentalPrefs,
    onToggleFamilyMode: (Boolean) -> Unit,
    onSetOrChangePin: () -> Unit,
    onRemovePin: () -> Unit
) {
    val strings = LocalAppStrings.current
    SettingsGlassCard {
        SettingsToggleRow(
            icon = Icons.Filled.FamilyRestroom,
            title = strings.settingsFamilyModeTitle,
            description = strings.settingsFamilyModeDesc,
            checked = parentalPrefs.familyModeEnabled,
            testTag = "settings_family_mode_switch",
            onCheckedChange = onToggleFamilyMode
        )
        SettingsDivider()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape) {
                    Icon(
                        imageVector = if (parentalPrefs.hasPin) Icons.Filled.Lock else Icons.Filled.Key,
                        contentDescription = null,
                        tint = PrimaryRed,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = strings.settingsPinProtectTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (parentalPrefs.hasPin) strings.settingsPinProtectActiveDesc else strings.settingsPinProtectUnsetDesc,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSetOrChangePin,
                    border = BorderStroke(1.dp, PrimaryRed.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("settings_pin_action_button")
                ) {
                    Text(
                        text = if (parentalPrefs.hasPin) strings.settingsChangePinButton else strings.settingsSetPinButton,
                        color = PrimaryRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (parentalPrefs.hasPin) {
                    TextButton(
                        onClick = onRemovePin,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("settings_remove_pin_button")
                    ) {
                        Text(
                            text = strings.settingsRemovePinButton,
                            color = ErrorColor,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsServerSection(
    serverUrlInput: String,
    savedFeedback: Boolean,
    connectionStatus: ServerConnectionStatus,
    onUrlChange: (String) -> Unit,
    onFillDefaultUrl: () -> Unit,
    onSaveUrl: () -> Unit,
    onTestConnection: () -> Unit
) {
    val strings = LocalAppStrings.current
    SettingsGlassCard {
        Column(Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape) {
                    Icon(
                        imageVector = Icons.Filled.Dns,
                        contentDescription = null,
                        tint = PrimaryRed,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(18.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = strings.settingsStreamingServerTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = strings.settingsStreamingServerDesc,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = serverUrlInput,
                onValueChange = onUrlChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("streaming_server_input"),
                placeholder = { Text(CinemaHubPreferences.DEFAULT_STREAMING_SERVER_URL) },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                trailingIcon = {
                    if (serverUrlInput.isNotEmpty()) {
                        IconButton(
                            onClick = { onUrlChange("") },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("clear_streaming_server_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = strings.settingsClearServerDesc,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    focusedBorderColor = PrimaryRed,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    cursorColor = PrimaryRed
                )
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onSaveUrl,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("save_streaming_server_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                ) {
                    Text(strings.save, color = Color.White, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onTestConnection,
                    enabled = connectionStatus != ServerConnectionStatus.Testing,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("test_streaming_server_button")
                ) {
                    if (connectionStatus == ServerConnectionStatus.Testing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = PrimaryRed
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(strings.settingsTestingConnection, fontSize = 12.sp)
                    } else {
                        Text(strings.settingsTestConnectionButton, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                TextButton(
                    onClick = onFillDefaultUrl,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("default_streaming_server_button")
                ) {
                    Text(strings.settingsUseDefaultServerButton, fontSize = 12.sp, color = PrimaryRed)
                }
            }

            if (savedFeedback) {
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = SuccessColor, modifier = Modifier.size(16.dp))
                    Text(strings.settingsStreamingServerSaved, color = SuccessColor, fontSize = 12.sp)
                }
            }

            when (connectionStatus) {
                is ServerConnectionStatus.Reachable -> {
                    Text(
                        text = strings.formatServerConnectionSuccess(connectionStatus.httpCode),
                        color = SuccessColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .testTag("server_status_reachable")
                    )
                }
                is ServerConnectionStatus.Unreachable -> {
                    Text(
                        text = strings.formatServerConnectionFailed(connectionStatus.detail),
                        color = ErrorColor,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .testTag("server_status_unreachable")
                    )
                }
                ServerConnectionStatus.InvalidUrl -> {
                    Text(
                        text = strings.settingsConnectionInvalidUrl,
                        color = ErrorColor,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .testTag("server_status_invalid")
                    )
                }
                else -> Unit
            }
        }
    }
}

@Composable
fun SettingsStorageSection(
    stats: SettingsStorageStats,
    onClearCache: () -> Unit,
    onRequestClearHistory: () -> Unit,
    onOpenDvrManager: () -> Unit
) {
    val strings = LocalAppStrings.current
    SettingsGlassCard {
        StorageActionRow(
            icon = Icons.Filled.Cached,
            title = strings.settingsCacheTitle,
            subtitle = stats.formattedCacheSize,
            actionLabel = strings.settingsClearCacheButton,
            actionEnabled = !stats.isClearingCache && stats.cacheBytes > 0L,
            isLoading = stats.isClearingCache,
            testTag = "settings_clear_cache_button",
            onActionClick = onClearCache
        )
        SettingsDivider()
        StorageActionRow(
            icon = Icons.Filled.History,
            title = strings.settingsHistoryTitle,
            subtitle = strings.formatHistorySummary(stats.watchHistoryCount, stats.resumePositionsCount),
            actionLabel = strings.settingsClearHistoryButton,
            actionEnabled = !stats.isClearingHistory && (stats.watchHistoryCount > 0 || stats.resumePositionsCount > 0),
            isLoading = stats.isClearingHistory,
            testTag = "settings_clear_history_button",
            onActionClick = onRequestClearHistory
        )
        SettingsDivider()
        StorageActionRow(
            icon = Icons.Filled.VideoLibrary,
            title = strings.settingsDvrTitle,
            subtitle = strings.formatDvrSummary(stats.dvrRecordings.size, stats.formattedDvrSize),
            actionLabel = strings.settingsManageDvrButton,
            actionEnabled = true,
            isLoading = false,
            testTag = "settings_manage_dvr_button",
            onActionClick = onOpenDvrManager
        )
    }
}

@Composable
private fun StorageActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    actionEnabled: Boolean,
    isLoading: Boolean,
    testTag: String,
    onActionClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PrimaryRed,
                modifier = Modifier
                    .padding(10.dp)
                    .size(20.dp)
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        }
        OutlinedButton(
            onClick = onActionClick,
            enabled = actionEnabled,
            border = BorderStroke(
                width = 1.dp,
                color = if (actionEnabled) PrimaryRed.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            ),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(testTag)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = PrimaryRed
                )
            } else {
                Text(
                    text = actionLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (actionEnabled) PrimaryRed else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SettingsAboutSection(versionName: String) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsGlassCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.cinestream_icon_fg),
                    contentDescription = strings.splashLogoDescription,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${strings.settingsAppVersionTitle} v$versionName",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.settingsAppTagline,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tmdb_attribution_card"),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = Color(0xFF0D253F),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_tmdb_logo),
                        contentDescription = "TMDB",
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .height(14.dp)
                            .width(110.dp),
                        contentScale = ContentScale.Fit
                    )
                }
                Text(
                    text = strings.tmdbAttributionDisclaimer,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                    modifier = Modifier.testTag("tmdb_attribution_disclaimer")
                )
            }
        }
    }
}
