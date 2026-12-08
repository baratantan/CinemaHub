package com.cinemahub.app.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.cinemahub.app.data.preferences.AppSettings
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.presentation.viewmodel.AddonsViewModel
import com.cinemahub.app.ui.localization.AppLanguage
import com.cinemahub.app.ui.localization.LocalAppLanguage
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.localization.directionalBackIcon
import com.cinemahub.app.ui.localization.directionalChevronIcon
import com.cinemahub.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    addonsViewModel: AddonsViewModel = hiltViewModel(),
    onOpenAddonsManager: () -> Unit = {},
    onBackClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val currentLanguage = LocalAppLanguage.current
    val settings by CinemaHubPreferences.observe(context).collectAsState(initial = AppSettings())
    val addons by addonsViewModel.addons.collectAsState()
    var serverUrlInput by remember(settings.streamingServerUrl) { mutableStateOf(settings.streamingServerUrl) }
    var serverSavedFeedback by remember { mutableStateOf(false) }

    val enabledAddonsCount = addons.count { it.isEnabled }
    val streamAddonsCount = addons.count {
        it.isEnabled && ("stream" in it.resources || "torrent" in it.resources)
    }
    BackHandler(enabled = onBackClick != null) { onBackClick?.invoke() }

    Column(
        Modifier
            .fillMaxSize()
            .background(BackgroundPrimary)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onBackClick != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(directionalBackIcon(), contentDescription = strings.back, tint = TextPrimary)
                }
            }
            Column {
                Text(strings.settingsTitle, color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(strings.settingsSubtitle, color = TextSecondary, fontSize = 14.sp)
            }
        }
        Spacer(Modifier.height(24.dp))

        SectionTitle(strings.settingsLanguageSection)
        SettingsCard {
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
                            modifier = Modifier.padding(10.dp).size(20.dp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = strings.settingsLanguageTitle,
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.settingsLanguageDescription,
                            color = TextSecondary,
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
                            color = if (selected) PrimaryRed.copy(alpha = 0.18f) else BackgroundTertiary,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) PrimaryRed else GlassBorder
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
                                    color = if (selected) TextPrimary else TextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle(strings.settingsAddonsSection)
        SettingsCard {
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
                        modifier = Modifier.padding(12.dp).size(22.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = strings.settingsAddonsManagerTitle,
                        color = TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.formatAddonsSummary(enabledAddonsCount, streamAddonsCount),
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Icon(
                    imageVector = directionalChevronIcon(),
                    contentDescription = strings.settingsAddonsManagerDescOpen,
                    tint = TextSecondary
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle(strings.settingsStreamingServerSection)
        SettingsCard {
            Column(Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(color = BackgroundTertiary, shape = CircleShape) {
                        Icon(
                            imageVector = Icons.Filled.Dns,
                            contentDescription = null,
                            tint = PrimaryRed,
                            modifier = Modifier.padding(10.dp).size(18.dp)
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            strings.settingsStreamingServerTitle,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            strings.settingsStreamingServerDesc,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = serverUrlInput,
                        onValueChange = {
                            serverUrlInput = it
                            serverSavedFeedback = false
                        },
                        modifier = Modifier.weight(1f).testTag("streaming_server_input"),
                        placeholder = { Text("http://127.0.0.1:11470") },
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedBorderColor = PrimaryRed,
                            unfocusedBorderColor = BackgroundTertiary,
                            cursorColor = PrimaryRed
                        )
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                CinemaHubPreferences.setStreamingServerUrl(context, serverUrlInput)
                                serverSavedFeedback = true
                            }
                        },
                        modifier = Modifier.height(52.dp).testTag("save_streaming_server_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                    ) {
                        Text(strings.save, color = Color.White)
                    }
                }
                if (serverSavedFeedback) {
                    Text(
                        strings.settingsStreamingServerSaved,
                        color = SuccessColor,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle(strings.settingsAppearanceSection)
        SettingsCard {
            PreferenceRow(
                Icons.Filled.Palette,
                strings.settingsDarkThemeTitle,
                strings.settingsDarkThemeDesc,
                settings.isDarkTheme
            ) {
                scope.launch { CinemaHubPreferences.setDarkTheme(context, it) }
            }
        }

        Spacer(Modifier.height(24.dp))
        SectionTitle(strings.settingsPreferencesSection)
        SettingsCard {
            PreferenceRow(
                Icons.Filled.Notifications,
                strings.settingsNotificationsTitle,
                strings.settingsNotificationsDesc,
                settings.notificationsEnabled
            ) {
                scope.launch { CinemaHubPreferences.setNotificationsEnabled(context, it) }
            }
            PreferenceDivider()
            PreferenceRow(
                Icons.Filled.Wifi,
                strings.settingsWifiOnlyTitle,
                strings.settingsWifiOnlyDesc,
                settings.wifiOnlyDownloads
            ) {
                scope.launch { CinemaHubPreferences.setWifiOnlyDownloads(context, it) }
            }
        }
        Spacer(Modifier.navigationBarsPadding().height(112.dp))
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title,
        color = TextSecondary,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 10.dp, start = 4.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = BackgroundSecondary, shape = RoundedCornerShape(20.dp)) {
        Column(content = content)
    }
}

@Composable
private fun PreferenceRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(color = BackgroundTertiary, shape = CircleShape) {
            Icon(icon, null, tint = PrimaryRed, modifier = Modifier.padding(10.dp).size(20.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontWeight = FontWeight.SemiBold)
            Text(description, color = TextSecondary, fontSize = 12.sp)
        }
        Switch(checked, onCheckedChange)
    }
}

@Composable
private fun PreferenceDivider() {
    Divider(
        Modifier.padding(start = 60.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .5f)
    )
}
