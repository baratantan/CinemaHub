package com.cinemahub.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

private val Context.cinemaHubDataStore by preferencesDataStore(name = "cinema_hub_settings")

// Addon URLs are stored as base URLs; the addon manifest is at this host's /manifest.json.
private const val DEFAULT_CINEMETA_URL = "https://v3-cinemeta.strem.io"
private const val LEGACY_CINEMETA_URL = "https://strem.io"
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

    fun observe(context: Context): Flow<AppSettings> = context.cinemaHubDataStore.data
        .onStart { migrateLegacyAddonUrl(context) }
        .map { preferences ->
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

    private suspend fun migrateLegacyAddonUrl(context: Context) {
        context.cinemaHubDataStore.edit { preferences ->
            val stored = preferences[addonUrlsKey] ?: return@edit
            val migrated = parseAddonUrls(stored).joinToString("\n")
            if (stored != migrated) preferences[addonUrlsKey] = migrated
        }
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
