package com.cinemahub.app.presentation.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cinemahub.app.data.preferences.AppSettings
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.data.preferences.ParentalPrefs
import com.cinemahub.app.data.preferences.PlaybackPrefs
import com.cinemahub.app.presentation.components.ParentalPinDialog
import com.cinemahub.app.presentation.components.ParentalPinDialogMode
import com.cinemahub.app.presentation.components.SettingsAboutSection
import com.cinemahub.app.presentation.components.SettingsConfirmDialog
import com.cinemahub.app.presentation.components.SettingsDivider
import com.cinemahub.app.presentation.components.SettingsDvrManagerDialog
import com.cinemahub.app.presentation.components.SettingsGlassCard
import com.cinemahub.app.presentation.components.SettingsHeaderAndSummaryCard
import com.cinemahub.app.presentation.components.SettingsParentalSection
import com.cinemahub.app.presentation.components.SettingsPlaybackSection
import com.cinemahub.app.presentation.components.SettingsSectionTitle
import com.cinemahub.app.presentation.components.SettingsServerSection
import com.cinemahub.app.presentation.components.SettingsStorageSection
import com.cinemahub.app.presentation.components.SettingsSubtitlesPreviewSection
import com.cinemahub.app.presentation.components.SettingsToggleRow
import com.cinemahub.app.presentation.screens.player.PlayerSubtitleStyle
import com.cinemahub.app.presentation.viewmodel.AddonsViewModel
import com.cinemahub.app.presentation.viewmodel.SettingsViewModel
import com.cinemahub.app.ui.localization.AppLanguage
import com.cinemahub.app.ui.localization.LocalAppLanguage
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.localization.directionalChevronIcon
import com.cinemahub.app.ui.theme.PrimaryRed
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    addonsViewModel: AddonsViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    onOpenAddonsManager: () -> Unit = {},
    onBackClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current

    val settings by CinemaHubPreferences.observe(context).collectAsState(initial = AppSettings())
    val subtitlePrefs by CinemaHubPreferences.observeSubtitleStyle(context)
        .collectAsState(initial = CinemaHubPreferences.SubtitleStyleData())
    val subtitleStyle = remember(subtitlePrefs) { PlayerSubtitleStyle.fromPrefs(subtitlePrefs) }
    val playbackPrefs by CinemaHubPreferences.observePlaybackPrefs(context)
        .collectAsState(initial = PlaybackPrefs())
    val parentalPrefs by CinemaHubPreferences.observeParentalPrefs(context)
        .collectAsState(initial = ParentalPrefs())

    val addons by addonsViewModel.addons.collectAsState()
    val uiState by settingsViewModel.uiState.collectAsState()

    var serverUrlInput by remember(settings.streamingServerUrl) { mutableStateOf(settings.streamingServerUrl) }
    var serverSavedFeedback by remember { mutableStateOf(false) }

    var pinDialogMode by remember { mutableStateOf<ParentalPinDialogMode?>(null) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var showDvrManagerDialog by remember { mutableStateOf(false) }
    var showClearAllDvrConfirm by remember { mutableStateOf(false) }

    val enabledAddonsCount = addons.count { it.isEnabled }
    val streamAddonsCount = addons.count {
        it.isEnabled && ("stream" in it.resources || "torrent" in it.resources)
    }

    LaunchedEffect(Unit) {
        settingsViewModel.refreshStorageStats()
    }

    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            settingsViewModel.clearFeedbackMessage()
        }
    }

    BackHandler(enabled = onBackClick != null) { onBackClick?.invoke() }

    pinDialogMode?.let { activeMode ->
        ParentalPinDialog(
            initialMode = activeMode,
            onVerifyPin = settingsViewModel::verifyParentalPin,
            onSaveNewPin = settingsViewModel::setParentalPin,
            onVerifiedDisableFamily = { settingsViewModel.setFamilyModeEnabled(false) },
            onVerifiedRemovePin = settingsViewModel::clearParentalPin,
            onDismiss = { pinDialogMode = null }
        )
    }

    if (showClearHistoryConfirm) {
        SettingsConfirmDialog(
            title = strings.settingsClearHistoryConfirmTitle,
            body = strings.settingsClearHistoryConfirmBody,
            confirmLabel = strings.settingsClearHistoryButton,
            confirmTestTag = "settings_confirm_clear_history_button",
            onConfirm = { settingsViewModel.clearWatchHistoryAndResume() },
            onDismiss = { showClearHistoryConfirm = false }
        )
    }

    if (showDvrManagerDialog) {
        SettingsDvrManagerDialog(
            recordings = uiState.storageStats.dvrRecordings,
            onDeleteRecording = settingsViewModel::deleteDvrRecording,
            onRequestDeleteAll = { showClearAllDvrConfirm = true },
            onDismiss = { showDvrManagerDialog = false }
        )
    }

    if (showClearAllDvrConfirm) {
        SettingsConfirmDialog(
            title = strings.settingsClearAllDvrConfirmTitle,
            body = strings.settingsClearAllDvrConfirmBody,
            confirmLabel = strings.settingsClearAllDvrButton,
            confirmTestTag = "settings_confirm_clear_dvr_button",
            onConfirm = { settingsViewModel.clearAllDvrRecordings() },
            onDismiss = { showClearAllDvrConfirm = false }
        )
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        SettingsHeaderAndSummaryCard(
            currentLanguage = currentLanguage,
            enabledAddonsCount = enabledAddonsCount,
            familyModeEnabled = parentalPrefs.familyModeEnabled,
            hasLocalServer = settings.streamingServerUrl.isNotBlank(),
            onBackClick = onBackClick
        )

        Spacer(Modifier.height(22.dp))
        SettingsSectionTitle(strings.settingsLanguageSection)
        SettingsGlassCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(color = PrimaryRed.copy(alpha = 0.16f), shape = CircleShape) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = null,
                            tint = PrimaryRed,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(20.dp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = strings.settingsLanguageTitle,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.settingsLanguageDescription,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppLanguage.values().forEach { langOption ->
                        val selected = currentLanguage == langOption
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    scope.launch {
                                        CinemaHubPreferences.setAppLanguage(context, langOption.code)
                                    }
                                }
                                .testTag("language_option_${langOption.code}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) PrimaryRed.copy(alpha = 0.18f)
                            else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) PrimaryRed
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = PrimaryRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    text = langOption.nativeLabel,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        SettingsSectionTitle(strings.settingsPlaybackSection)
        SettingsSubtitlesPreviewSection(
            style = subtitleStyle,
            onUpdateStyle = { updated ->
                scope.launch {
                    CinemaHubPreferences.setSubtitleStyle(
                        context = context,
                        sizeName = updated.size.name,
                        colorName = updated.color.name,
                        backgroundName = updated.background.name
                    )
                }
            }
        )
        Spacer(Modifier.height(12.dp))
        SettingsPlaybackSection(
            prefs = playbackPrefs,
            onAudioLangChange = { lang ->
                scope.launch { CinemaHubPreferences.setPreferredAudioLang(context, lang) }
            },
            onSubtitleLangChange = { lang ->
                scope.launch { CinemaHubPreferences.setPreferredSubtitleLang(context, lang) }
            },
            onSeekStepChange = { seconds ->
                scope.launch { CinemaHubPreferences.setSeekStepSeconds(context, seconds) }
            },
            onDefaultAspectChange = { index ->
                scope.launch { CinemaHubPreferences.setDefaultResizeModeIndex(context, index) }
            },
            onAutoNextChange = { enabled ->
                scope.launch { CinemaHubPreferences.setAutoPlayNextEpisode(context, enabled) }
            },
            onShowSkipIntroChange = { enabled ->
                scope.launch { CinemaHubPreferences.setShowSkipIntroButton(context, enabled) }
            }
        )

        Spacer(Modifier.height(22.dp))
        SettingsSectionTitle(strings.settingsParentalSection)
        SettingsParentalSection(
            parentalPrefs = parentalPrefs,
            onToggleFamilyMode = { desiredEnabled ->
                if (!desiredEnabled && parentalPrefs.familyModeEnabled && parentalPrefs.hasPin) {
                    pinDialogMode = ParentalPinDialogMode.VERIFY_DISABLE_FAMILY
                } else {
                    settingsViewModel.setFamilyModeEnabled(desiredEnabled)
                }
            },
            onSetOrChangePin = {
                pinDialogMode = if (parentalPrefs.hasPin) {
                    ParentalPinDialogMode.CHANGE_VERIFY_CURRENT
                } else {
                    ParentalPinDialogMode.SET_NEW
                }
            },
            onRemovePin = {
                pinDialogMode = ParentalPinDialogMode.VERIFY_REMOVE_PIN
            }
        )

        Spacer(Modifier.height(22.dp))
        SettingsSectionTitle(strings.settingsAddonsSection)
        SettingsGlassCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenAddonsManager)
                    .padding(16.dp)
                    .testTag("open_addons_manager_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(color = PrimaryRed.copy(alpha = 0.16f), shape = CircleShape) {
                    Icon(
                        imageVector = Icons.Filled.Extension,
                        contentDescription = null,
                        tint = PrimaryRed,
                        modifier = Modifier
                            .padding(12.dp)
                            .size(22.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = strings.settingsAddonsManagerTitle,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.formatAddonsSummary(enabledAddonsCount, streamAddonsCount),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
                Icon(
                    imageVector = directionalChevronIcon(),
                    contentDescription = strings.settingsAddonsManagerDescOpen,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(22.dp))
        SettingsSectionTitle(strings.settingsStreamingServerSection)
        SettingsServerSection(
            serverUrlInput = serverUrlInput,
            savedFeedback = serverSavedFeedback,
            connectionStatus = uiState.serverConnectionStatus,
            onUrlChange = { updated ->
                serverUrlInput = updated
                serverSavedFeedback = false
                settingsViewModel.resetServerConnectionStatus()
            },
            onFillDefaultUrl = {
                serverUrlInput = CinemaHubPreferences.DEFAULT_STREAMING_SERVER_URL
                serverSavedFeedback = false
                settingsViewModel.resetServerConnectionStatus()
            },
            onSaveUrl = {
                scope.launch {
                    CinemaHubPreferences.setStreamingServerUrl(context, serverUrlInput)
                    serverSavedFeedback = true
                }
            },
            onTestConnection = {
                settingsViewModel.testStreamingServerConnection(serverUrlInput)
            }
        )

        Spacer(Modifier.height(22.dp))
        SettingsSectionTitle(strings.settingsStorageSection)
        SettingsStorageSection(
            stats = uiState.storageStats,
            onClearCache = { settingsViewModel.clearImageAndAppCache() },
            onRequestClearHistory = { showClearHistoryConfirm = true },
            onOpenDvrManager = {
                settingsViewModel.refreshStorageStats()
                showDvrManagerDialog = true
            }
        )

        Spacer(Modifier.height(22.dp))
        SettingsSectionTitle(strings.settingsAppearanceSection)
        SettingsGlassCard {
            SettingsToggleRow(
                icon = Icons.Filled.Palette,
                title = strings.settingsDarkThemeTitle,
                description = strings.settingsDarkThemeDesc,
                checked = settings.isDarkTheme,
                testTag = "settings_dark_theme_switch",
                onCheckedChange = { scope.launch { CinemaHubPreferences.setDarkTheme(context, it) } }
            )
            SettingsDivider()
            SettingsToggleRow(
                icon = Icons.Filled.Wifi,
                title = strings.settingsWifiOnlyTitle,
                description = strings.settingsWifiOnlyDesc,
                checked = settings.wifiOnlyDownloads,
                testTag = "settings_wifi_only_switch",
                onCheckedChange = { scope.launch { CinemaHubPreferences.setWifiOnlyDownloads(context, it) } }
            )
        }

        Spacer(Modifier.height(22.dp))
        SettingsSectionTitle(strings.settingsAboutSection)
        SettingsAboutSection(versionName = uiState.appVersionName)

        Spacer(Modifier.navigationBarsPadding().height(112.dp))
    }
}
