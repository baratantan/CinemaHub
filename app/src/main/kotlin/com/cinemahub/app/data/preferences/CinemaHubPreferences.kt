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

private const val DEFAULT_CINEMETA_URL = "https://v3-cinemeta.strem.io"
private const val LEGACY_CINEMETA_URL = "https://strem.io"
private const val MANIFEST_PATH = "/manifest.json"

data class AppSettings(
    val isDarkTheme: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val wifiOnlyDownloads: Boolean = true,
    val streamingServerUrl: String = "",
    val addonUrls: List<String> = listOf(DEFAULT_CINEMETA_URL)
)

object CinemaHubPreferences {
    private val darkThemeKey = booleanPreferencesKey("dark_theme")
    private val notificationsKey = booleanPreferencesKey("notifications_enabled")
    private val wifiOnlyKey = booleanPreferencesKey("wifi_only_downloads")
    private val streamingServerUrlKey = stringPreferencesKey("streaming_server_url")
    private val addonUrlsKey = stringPreferencesKey("stremio_addon_urls")

    fun observe(context: Context): Flow<AppSettings> = context.cinemaHubDataStore.data.map { preferences ->
        AppSettings(
            isDarkTheme = preferences[darkThemeKey] ?: true,
            notificationsEnabled = preferences[notificationsKey] ?: false,
            wifiOnlyDownloads = preferences[wifiOnlyKey] ?: true,
            streamingServerUrl = preferences[streamingServerUrlKey].orEmpty(),
            addonUrls = preferences[addonUrlsKey]?.let(::parseAddonUrls) ?: listOf(DEFAULT_CINEMETA_URL)
        )
    }

    suspend fun getLegacyAddonUrls(context: Context): List<String> =
        observe(context).first().addonUrls

    suspend fun getStreamingServerUrl(context: Context): String =
        observe(context).first().streamingServerUrl

    suspend fun setStreamingServerUrl(context: Context, url: String) {
        context.cinemaHubDataStore.edit {
            it[streamingServerUrlKey] = url.trim().trimEnd('/')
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
        val base = if (trimmed.endsWith(MANIFEST_PATH, ignoreCase = true)) {
            trimmed.dropLast(MANIFEST_PATH.length).trimEnd('/')
        } else {
            trimmed
        }
        return if (base.equals(LEGACY_CINEMETA_URL, ignoreCase = true)) DEFAULT_CINEMETA_URL else base
    }
}
