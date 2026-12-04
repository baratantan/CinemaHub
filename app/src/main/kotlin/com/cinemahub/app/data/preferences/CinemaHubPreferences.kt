package com.cinemahub.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.cinemaHubDataStore by preferencesDataStore(name = "cinema_hub_settings")

private const val DEFAULT_CINEMETA_URL = "https://strem.io"
private const val MANIFEST_PATH = "/manifest.json"

data class AppSettings(
    val isDarkTheme: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val wifiOnlyDownloads: Boolean = true,
    val addonUrls: List<String> = listOf(DEFAULT_CINEMETA_URL)
)

object CinemaHubPreferences {
    private val darkThemeKey = booleanPreferencesKey("dark_theme")
    private val notificationsKey = booleanPreferencesKey("notifications_enabled")
    private val wifiOnlyKey = booleanPreferencesKey("wifi_only_downloads")
    private val addonUrlsKey = stringPreferencesKey("stremio_addon_urls")

    fun observe(context: Context): Flow<AppSettings> = context.cinemaHubDataStore.data.map { preferences ->
        AppSettings(
            isDarkTheme = preferences[darkThemeKey] ?: true,
            notificationsEnabled = preferences[notificationsKey] ?: false,
            wifiOnlyDownloads = preferences[wifiOnlyKey] ?: true,
            addonUrls = preferences[addonUrlsKey]?.let(::parseAddonUrls) ?: listOf(DEFAULT_CINEMETA_URL)
        )
    }

    fun observeAddonUrls(context: Context): Flow<List<String>> = observe(context).map { it.addonUrls }

    suspend fun getAddonUrls(context: Context): List<String> = observeAddonUrls(context).first()

    suspend fun setAddonUrls(context: Context, urls: List<String>) {
        context.cinemaHubDataStore.edit {
            it[addonUrlsKey] = urls.map(::normalizeAddonUrl).filter(String::isNotBlank).distinct().joinToString("\n")
        }
    }

    suspend fun setDarkTheme(context: Context, enabled: Boolean) {
        context.cinemaHubDataStore.edit { it[darkThemeKey] = enabled }
    }

    suspend fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        context.cinemaHubDataStore.edit { it[notificationsKey] = enabled }
    }

    suspend fun setWifiOnlyDownloads(context: Context, enabled: Boolean) {
        context.cinemaHubDataStore.edit { it[wifiOnlyKey] = enabled }
    }

    private fun parseAddonUrls(value: String): List<String> =
        value.lines().map(::normalizeAddonUrl).filter(String::isNotBlank).distinct()

    private fun normalizeAddonUrl(url: String): String {
        val trimmed = url.trim().trimEnd('/')
        return if (trimmed.endsWith(MANIFEST_PATH, ignoreCase = true)) {
            trimmed.dropLast(MANIFEST_PATH.length).trimEnd('/')
        } else {
            trimmed
        }
    }
}
