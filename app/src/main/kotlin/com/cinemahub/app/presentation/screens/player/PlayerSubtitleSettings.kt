package com.cinemahub.app.presentation.screens.player

import android.graphics.Color as AndroidColor
import android.util.TypedValue
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.ui.localization.LocalAppStrings
import com.cinemahub.app.ui.theme.BackgroundPrimary
import com.cinemahub.app.ui.theme.BackgroundSecondary
import com.cinemahub.app.ui.theme.BackgroundTertiary
import com.cinemahub.app.ui.theme.GlassBorder
import com.cinemahub.app.ui.theme.PrimaryRed
import com.cinemahub.app.ui.theme.TextPrimary
import com.cinemahub.app.ui.theme.TextSecondary

enum class SubtitleSizeOption(
    val label: String,
    val textSizeSp: Float,
    val previewSizeSp: Float
) {
    SMALL("صغير", 15f, 13f),
    MEDIUM("متوسط", 20f, 16f),
    LARGE("كبير", 26f, 20f)
}

enum class SubtitleColorOption(
    val label: String,
    val androidColor: Int,
    val composeColor: Color
) {
    WHITE("أبيض", AndroidColor.WHITE, Color.White),
    YELLOW("أصفر", 0xFFFFEB3B.toInt(), Color(0xFFFFEB3B))
}

enum class SubtitleBackgroundOption(
    val label: String,
    val androidBgColor: Int,
    val composeBgColor: Color,
    val edgeType: Int
) {
    NONE(
        label = "بدون",
        androidBgColor = AndroidColor.TRANSPARENT,
        composeBgColor = Color.Transparent,
        edgeType = CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
    ),
    TRANSLUCENT(
        label = "شفافة",
        androidBgColor = 0x91000000.toInt(),
        composeBgColor = Color(0x91000000),
        edgeType = CaptionStyleCompat.EDGE_TYPE_NONE
    ),
    BLACK(
        label = "سوداء",
        androidBgColor = AndroidColor.BLACK,
        composeBgColor = Color.Black,
        edgeType = CaptionStyleCompat.EDGE_TYPE_NONE
    )
}

data class PlayerSubtitleStyle(
    val size: SubtitleSizeOption = SubtitleSizeOption.MEDIUM,
    val color: SubtitleColorOption = SubtitleColorOption.WHITE,
    val background: SubtitleBackgroundOption = SubtitleBackgroundOption.TRANSLUCENT
) {
    companion object {
        fun fromPrefs(prefs: CinemaHubPreferences.SubtitleStyleData): PlayerSubtitleStyle =
            PlayerSubtitleStyle(
                size = SubtitleSizeOption.entries.firstOrNull { it.name == prefs.sizeName }
                    ?: SubtitleSizeOption.MEDIUM,
                color = SubtitleColorOption.entries.firstOrNull { it.name == prefs.colorName }
                    ?: SubtitleColorOption.WHITE,
                background = SubtitleBackgroundOption.entries.firstOrNull { it.name == prefs.backgroundName }
                    ?: SubtitleBackgroundOption.TRANSLUCENT
            )
    }
}

@OptIn(UnstableApi::class)
fun applySubtitleStyleToView(subtitleView: SubtitleView?, style: PlayerSubtitleStyle) {
    if (subtitleView == null) return
    subtitleView.setApplyEmbeddedStyles(false)
    subtitleView.setApplyEmbeddedFontSizes(false)
    subtitleView.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, style.size.textSizeSp)
    subtitleView.setStyle(
        CaptionStyleCompat(
            style.color.androidColor,
            style.background.androidBgColor,
            AndroidColor.TRANSPARENT,
            style.background.edgeType,
            AndroidColor.BLACK,
            null
        )
    )
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitleCustomizationDialog(
    currentStyle: PlayerSubtitleStyle,
    onUpdateStyle: (PlayerSubtitleStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BackgroundSecondary,
        title = {
            Text(
                text = strings.subtitleSettingsTitle,
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Subtitle Preview Box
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
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(currentStyle.background.composeBgColor)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = strings.subtitlePreviewText,
                            color = currentStyle.color.composeColor,
                            fontSize = currentStyle.size.previewSizeSp.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.testTag("subtitle_preview_text")
                        )
                    }
                }

                // 1. Font Size
                Text(
                    text = strings.subtitleFontSizeTitle,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubtitleSizeOption.entries.forEach { option ->
                        val selected = currentStyle.size == option
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateStyle(currentStyle.copy(size = option)) },
                            label = {
                                Text(
                                    text = strings.subtitleSizeLabel(option),
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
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
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("subtitle_size_${option.name}")
                        )
                    }
                }

                // 2. Text Color
                Text(
                    text = strings.subtitleColorTitle,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubtitleColorOption.entries.forEach { option ->
                        val selected = currentStyle.color == option
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateStyle(currentStyle.copy(color = option)) },
                            leadingIcon = {
                                Surface(
                                    modifier = Modifier.size(14.dp),
                                    shape = CircleShape,
                                    color = option.composeColor,
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
                                ) {}
                            },
                            label = {
                                Text(
                                    text = strings.subtitleColorLabel(option),
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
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
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("subtitle_color_${option.name}")
                        )
                    }
                }

                // 3. Subtitle Background
                Text(
                    text = strings.subtitleBgTitle,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubtitleBackgroundOption.entries.forEach { option ->
                        val selected = currentStyle.background == option
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateStyle(currentStyle.copy(background = option)) },
                            label = {
                                Text(
                                    text = strings.subtitleBackgroundLabel(option),
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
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
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("subtitle_bg_${option.name}")
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("subtitle_settings_close_button")
            ) {
                Text(strings.close, color = PrimaryRed, fontWeight = FontWeight.Bold)
            }
        }
    )
}
