package com.cinemahub.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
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
    val addonUrls: List<String> = listOf(DEFAULT_CINEMETA_URL),
    val appLanguage: String = "ar"
)

object CinemaHubPreferences {
    const val LANG_AR = "ar"
    const val LANG_EN = "en"

    @Volatile
    var cachedLanguageCode: String = LANG_AR
        private set

    private val darkThemeKey = booleanPreferencesKey("dark_theme")
    private val notificationsKey = booleanPreferencesKey("notifications_enabled")
    private val wifiOnlyKey = booleanPreferencesKey("wifi_only_downloads")
    private val streamingServerUrlKey = stringPreferencesKey("streaming_server_url")
    private val addonUrlsKey = stringPreferencesKey("stremio_addon_urls")
    private val favoriteLiveChannelsKey = stringSetPreferencesKey("favorite_live_channels")
    private val subtitleSizeKey = stringPreferencesKey("subtitle_size_option")
    private val subtitleColorKey = stringPreferencesKey("subtitle_color_option")
    private val subtitleBackgroundKey = stringPreferencesKey("subtitle_background_option")
    private val appLanguageKey = stringPreferencesKey("app_language")

    data class SubtitleStyleData(
        val sizeName: String = "MEDIUM",
        val colorName: String = "WHITE",
        val backgroundName: String = "TRANSLUCENT"
    )

    fun observe(context: Context): Flow<AppSettings> = context.cinemaHubDataStore.data.map { preferences ->
        val lang = normalizeLanguageCode(preferences[appLanguageKey])
        cachedLanguageCode = lang
        AppSettings(
            isDarkTheme = preferences[darkThemeKey] ?: true,
            notificationsEnabled = preferences[notificationsKey] ?: false,
            wifiOnlyDownloads = preferences[wifiOnlyKey] ?: true,
            streamingServerUrl = preferences[streamingServerUrlKey].orEmpty(),
            addonUrls = preferences[addonUrlsKey]?.let(::parseAddonUrls) ?: listOf(DEFAULT_CINEMETA_URL),
            appLanguage = lang
        )
    }

    fun observeAppLanguage(context: Context): Flow<String> =
        context.cinemaHubDataStore.data.map { preferences ->
            val lang = normalizeLanguageCode(preferences[appLanguageKey])
            cachedLanguageCode = lang
            lang
        }

    suspend fun getAppLanguage(context: Context): String =
        observeAppLanguage(context).first()

    suspend fun setAppLanguage(context: Context, languageCode: String) {
        val normalized = normalizeLanguageCode(languageCode)
        cachedLanguageCode = normalized
        context.cinemaHubDataStore.edit { preferences ->
            preferences[appLanguageKey] = normalized
        }
    }

    fun observeSubtitleStyle(context: Context): Flow<SubtitleStyleData> =
        context.cinemaHubDataStore.data.map { preferences ->
            SubtitleStyleData(
                sizeName = preferences[subtitleSizeKey] ?: "MEDIUM",
                colorName = preferences[subtitleColorKey] ?: "WHITE",
                backgroundName = preferences[subtitleBackgroundKey] ?: "TRANSLUCENT"
            )
        }

    suspend fun setSubtitleStyle(
        context: Context,
        sizeName: String,
        colorName: String,
        backgroundName: String
    ) {
        context.cinemaHubDataStore.edit { preferences ->
            preferences[subtitleSizeKey] = sizeName
            preferences[subtitleColorKey] = colorName
            preferences[subtitleBackgroundKey] = backgroundName
        }
    }

    fun observeFavoriteLiveChannelKeys(context: Context): Flow<Set<String>> =
        context.cinemaHubDataStore.data.map { preferences ->
            preferences[favoriteLiveChannelsKey].orEmpty()
        }

    suspend fun toggleFavoriteLiveChannel(context: Context, channelKey: String) {
        context.cinemaHubDataStore.edit { preferences ->
            val updated = preferences[favoriteLiveChannelsKey].orEmpty().toMutableSet()
            if (!updated.add(channelKey)) {
                updated.remove(channelKey)
            }
            preferences[favoriteLiveChannelsKey] = updated
        }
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

    private fun normalizeLanguageCode(code: String?): String =
        if (code.equals(LANG_EN, ignoreCase = true)) LANG_EN else LANG_AR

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
