package com.cinemahub.app.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.cinemahub.app.data.network.stremio.StremioAddonRepository
import com.cinemahub.app.domain.model.StremioAddonEntity
import com.cinemahub.app.presentation.viewmodel.AddonSourceType
import com.cinemahub.app.presentation.viewmodel.AddonsViewModel
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.localization.directionalBackIcon
import com.cinemahub.app.ui.theme.AccentBlue
import com.cinemahub.app.ui.theme.AccentGold
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.BackgroundTertiary
import com.cinemahub.app.ui.theme.ErrorColor
import com.cinemahub.app.ui.theme.GlassBorder
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.SuccessColor
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddonsManagerScreen(
    viewModel: AddonsViewModel = hiltViewModel(),
    onBackClick: () -> Unit = {},
    onPlayMagnet: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val addons by viewModel.addons.collectAsState()
    val selectedSourceType by viewModel.selectedSourceType.collectAsState()
    val urlInput by viewModel.urlInput.collectAsState()
    val isInstalling by viewModel.isInstalling.collectAsState()
    val refreshingBaseUrl by viewModel.refreshingBaseUrl.collectAsState()
    val removingBaseUrl by viewModel.removingBaseUrl.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

    val isTorrentMode = selectedSourceType == AddonSourceType.TORRENT
    val isDirectMagnetInput = urlInput.trim().startsWith("magnet:", ignoreCase = true)
    val enabledCount = addons.count { it.isEnabled }
    BackHandler { onBackClick() }

    Scaffold(
        containerColor = BackgroundPrimary,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = strings.addonsTitle,
                            color = TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.formatAddonsHeaderSummary(addons.size, enabledCount),
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("addons_back_button")
                    ) {
                        Icon(
                            imageVector = directionalBackIcon(),
                            contentDescription = strings.back,
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BackgroundPrimary)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(BackgroundPrimary)
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "install_card", contentType = "install_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = BackgroundSecondary,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = strings.addonsInstallCardTitle,
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = strings.addonsSourceTypeLabel,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FilterChip(
                                selected = selectedSourceType == AddonSourceType.STANDARD,
                                onClick = { viewModel.selectSourceType(AddonSourceType.STANDARD) },
                                label = {
                                    Text(
                                        text = strings.addonsStandardSourceLabel,
                                        fontWeight = if (selectedSourceType == AddonSourceType.STANDARD) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier.testTag("source_type_standard_chip"),
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryRed,
                                    selectedLabelColor = Color.White,
                                    containerColor = BackgroundTertiary,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    borderColor = GlassBorder,
                                    selectedBorderColor = PrimaryRed
                                )
                            )
                            FilterChip(
                                selected = isTorrentMode,
                                onClick = { viewModel.selectSourceType(AddonSourceType.TORRENT) },
                                label = {
                                    Text(
                                        text = strings.addonsTorrentSourceLabel,
                                        fontWeight = if (isTorrentMode) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                modifier = Modifier.testTag("source_type_torrent_chip"),
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AccentGold,
                                    selectedLabelColor = Color.Black,
                                    containerColor = BackgroundTertiary,
                                    labelColor = TextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    borderColor = GlassBorder,
                                    selectedBorderColor = AccentGold
                                )
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (isTorrentMode) strings.addonsTorrentSourceHint else strings.addonsInstallExample,
                            color = TextSecondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = viewModel::updateUrlInput,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("addon_manifest_input"),
                            label = {
                                Text(
                                    if (isTorrentMode) {
                                        if (strings.isRtl) "رابط إضافة تورنت أو رابط Magnet" else "Torrent add-on URL or Magnet link"
                                    } else {
                                        if (strings.isRtl) "رابط manifest.json" else "manifest.json URL"
                                    }
                                )
                            },
                            placeholder = {
                                Text(if (isTorrentMode) strings.addonsMagnetDirectHint else strings.addonsInstallHint)
                            },
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                focusedBorderColor = if (isTorrentMode) AccentGold else PrimaryRed,
                                unfocusedBorderColor = BackgroundTertiary,
                                focusedLabelColor = if (isTorrentMode) AccentGold else PrimaryRed,
                                unfocusedLabelColor = TextSecondary,
                                cursorColor = if (isTorrentMode) AccentGold else PrimaryRed
                            )
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (isDirectMagnetInput) {
                                    onPlayMagnet(urlInput.trim())
                                } else {
                                    viewModel.installAddon()
                                }
                            },
                            enabled = !isInstalling,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("install_addon_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isDirectMagnetInput) Color.White else PrimaryRed,
                                contentColor = if (isDirectMagnetInput) Color.Black else Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isInstalling) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(strings.loading, color = Color.White)
                            } else if (isDirectMagnetInput) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.Black)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.watchNow, color = Color.Black, fontWeight = FontWeight.ExtraBold)
                            } else {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White)
                                Spacer(Modifier.width(6.dp))
                                Text(strings.addonsInstallButton, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }

                        AnimatedVisibility(visible = errorMessage != null) {
                            Text(
                                text = errorMessage.orEmpty(),
                                color = ErrorColor,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                        AnimatedVisibility(visible = statusMessage != null) {
                            Row(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = statusMessage.orEmpty(),
                                    color = SuccessColor,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(strings.addonsQuickSuggestions, color = TextSecondary, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AssistChip(
                                onClick = {
                                    viewModel.installAddon("${StremioAddonRepository.DEFAULT_CINEMETA_BASE}/manifest.json")
                                },
                                label = { Text(if (strings.isRtl) "Cinemeta (بيانات)" else "Cinemeta (Metadata)") },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = BackgroundTertiary,
                                    labelColor = TextPrimary
                                )
                            )
                            AssistChip(
                                onClick = {
                                    viewModel.installAddon(StremioAddonRepository.DEFAULT_OPENSUBTITLES_MANIFEST)
                                },
                                label = { Text(if (strings.isRtl) "OpenSubtitles v3 (ترجمة)" else "OpenSubtitles v3 (Subtitles)") },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = BackgroundTertiary,
                                    labelColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }

            item(key = "installed_header", contentType = "header") {
                Text(
                    text = "${strings.addonsInstalledTitle} (${addons.size})",
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                )
            }

            if (addons.isEmpty()) {
                item(key = "addons_empty", contentType = "empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = BackgroundSecondary,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Extension,
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = strings.addonsEmpty,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = strings.addonsInstallExample,
                                color = TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                items(addons, key = { it.baseUrl }, contentType = { "addon_card" }) { addon ->
                    AddonItemCard(
                        addon = addon,
                        isRefreshing = refreshingBaseUrl == addon.baseUrl,
                        isRemoving = removingBaseUrl == addon.baseUrl,
                        onToggle = { enabled -> viewModel.toggleAddon(addon.baseUrl, enabled) },
                        onRefresh = { viewModel.refreshAddon(addon.baseUrl) },
                        onDelete = { viewModel.removeAddon(addon.baseUrl) }
                    )
                }
            }

            item(key = "addons_bottom_spacer", contentType = "spacer") { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddonItemCard(
    addon: StremioAddonEntity,
    isRefreshing: Boolean,
    isRemoving: Boolean,
    onToggle: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("addon_card_${addon.addonId}"),
        color = BackgroundSecondary,
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BackgroundTertiary),
                    contentAlignment = Alignment.Center
                ) {
                    if (!addon.logoUrl.isNullOrBlank()) {
                        val context = LocalContext.current
                        val logoRequest = remember(context, addon.logoUrl) {
                            ImageRequest.Builder(context)
                                .data(addon.logoUrl)
                                .size(128, 128)
                                .precision(Precision.INEXACT)
                                .crossfade(true)
                                .build()
                        }
                        AsyncImage(
                            model = logoRequest,
                            contentDescription = addon.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Extension,
                            contentDescription = addon.name,
                            tint = PrimaryRed,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column(Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = addon.name,
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = BackgroundTertiary,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "v${addon.version}",
                                color = TextSecondary,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = addon.manifestUrl,
                        color = TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr)
                    )
                }

                Switch(
                    checked = addon.isEnabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("addon_switch_${addon.addonId}"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = PrimaryRed,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = BackgroundTertiary
                    )
                )
            }

            if (addon.description.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = addon.description,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
            }

            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                addon.resources.forEach { res ->
                    val badgeColor = when (res) {
                        "stream" -> PrimaryRed.copy(alpha = 0.22f)
                        "subtitles" -> AccentBlue.copy(alpha = 0.22f)
                        "catalog" -> AccentGold.copy(alpha = 0.2f)
                        else -> BackgroundTertiary
                    }
                    val textColor = when (res) {
                        "stream" -> PrimaryRed
                        "subtitles" -> AccentBlue
                        "catalog" -> AccentGold
                        else -> TextSecondary
                    }
                    Surface(color = badgeColor, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = res,
                            color = textColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                addon.types.forEach { type ->
                    val isTorrentType = type.equals(StremioAddonRepository.TORRENT_SOURCE_TYPE, ignoreCase = true)
                    Surface(
                        color = if (isTorrentType) AccentGold.copy(alpha = 0.22f) else BackgroundTertiary,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (isTorrentType) strings.addonsTorrentSourceLabel else type,
                            color = if (isTorrentType) AccentGold else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (isTorrentType) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing && !isRemoving,
                    modifier = Modifier.testTag("addon_refresh_${addon.addonId}")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            color = PrimaryRed,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = strings.addonsRefreshDesc,
                            tint = TextSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    enabled = !isRemoving,
                    modifier = Modifier
                        .clip(CircleShape)
                        .testTag("addon_delete_${addon.addonId}")
                ) {
                    if (isRemoving) {
                        CircularProgressIndicator(
                            color = ErrorColor,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = strings.addonsDeleteDesc,
                            tint = ErrorColor
                        )
                    }
                }
            }
        }
    }
}
