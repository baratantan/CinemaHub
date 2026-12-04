package com.cinemahub.app.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cinemahub.app.data.preferences.AppSettings
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by CinemaHubPreferences.observe(context).collectAsState(initial = AppSettings())
    var addonText by remember { mutableStateOf("") }
    var addonError by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(BackgroundPrimary).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp)) {
        Text("الإعدادات", color = TextPrimary, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("إضافات Stremio ومظهر التطبيق", color = TextSecondary)
        Spacer(Modifier.height(24.dp))
        SectionTitle("إضافات Stremio")
        SettingsCard {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "أضف رابط manifest.json لكل إضافة. تُستخدم الإضافات المثبتة للكتالوج والبحث وبيانات العناوين ومصادر المشاهدة.",
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = addonText,
                        onValueChange = { addonText = it; addonError = null },
                        modifier = Modifier.weight(1f),
                        label = { Text("رابط الإضافة") },
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr),
                        placeholder = { Text("https://addon.example/manifest.json") }
                    )
                    Button(
                        onClick = {
                            val normalized = addonText.trim()
                                .removeSuffix("/manifest.json")
                                .trimEnd('/')
                            when {
                                normalized.isBlank() -> addonError = "أدخل رابط الإضافة"
                                !normalized.startsWith("https://") && !normalized.startsWith("http://") ->
                                    addonError = "يجب أن يبدأ الرابط بـ https:// أو http://"
                                settings.addonUrls.any { it.equals(normalized, ignoreCase = true) } -> {
                                    addonError = "هذه الإضافة مثبتة بالفعل"
                                }
                                else -> scope.launch {
                                    CinemaHubPreferences.setAddonUrls(context, settings.addonUrls + normalized)
                                    addonText = ""
                                    addonError = null
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryRed)
                    ) { Text("إضافة") }
                }
                addonError?.let { Text(it, color = ErrorColor, modifier = Modifier.padding(top = 8.dp)) }
                if (settings.addonUrls.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    settings.addonUrls.forEach { url ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${url.trimEnd('/')}/manifest.json",
                                modifier = Modifier.weight(1f),
                                color = TextPrimary,
                                fontSize = 13.sp,
                                style = LocalTextStyle.current.copy(textDirection = TextDirection.Ltr)
                            )
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        CinemaHubPreferences.setAddonUrls(context, settings.addonUrls - url)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "إزالة الإضافة",
                                    tint = ErrorColor
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        SectionTitle("المظهر والتجربة")
        SettingsCard {
            PreferenceRow(Icons.Filled.Palette, "المظهر الداكن", "استخدم ألواناً مريحة للمشاهدة ليلاً", settings.isDarkTheme) {
                scope.launch { CinemaHubPreferences.setDarkTheme(context, it) }
            }
        }
        Spacer(Modifier.height(24.dp))
        SectionTitle("التفضيلات")
        SettingsCard {
            PreferenceRow(Icons.Filled.Notifications, "التنبيهات", "التنبيهات عند توفر محتوى جديد", settings.notificationsEnabled) {
                scope.launch { CinemaHubPreferences.setNotificationsEnabled(context, it) }
            }
            PreferenceDivider()
            PreferenceRow(Icons.Filled.Wifi, "التنزيل عبر Wi-Fi فقط", "حفظ بيانات الهاتف عند التنزيل", settings.wifiOnlyDownloads) {
                scope.launch { CinemaHubPreferences.setWifiOnlyDownloads(context, it) }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(title, color = TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 10.dp, start = 4.dp))
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = BackgroundSecondary, shape = RoundedCornerShape(20.dp)) {
        Column(content = content)
    }
}

@Composable
private fun PreferenceRow(icon: ImageVector, title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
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
