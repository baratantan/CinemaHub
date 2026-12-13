package com.cinemahub.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.security.MessageDigest

private val Context.cinemaHubDataStore by preferencesDataStore(name = "cinema_hub_settings")

private const val DEFAULT_CINEMETA_URL = "https://v3-cinemeta.strem.io"
private const val LEGACY_CINEMETA_URL = "https://strem.io"
private const val MANIFEST_PATH = "/manifest.json"
private const val PARENTAL_PIN_SALT = "cinestream_parental_v1:"

data class AppSettings(
    val isDarkTheme: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val wifiOnlyDownloads: Boolean = true,
    val streamingServerUrl: String = "",
    val addonUrls: List<String> = listOf(DEFAULT_CINEMETA_URL),
    val appLanguage: String = "ar"
)

data class PlaybackPrefs(
    val preferredAudioLang: String = CinemaHubPreferences.PREF_LANG_AUTO,
    val preferredSubtitleLang: String = CinemaHubPreferences.PREF_LANG_AUTO,
    val seekStepSeconds: Int = 10,
    val defaultResizeModeIndex: Int = 0,
    val autoPlayNextEpisode: Boolean = true,
    val showSkipIntroButton: Boolean = true
)

data class ParentalPrefs(
    val familyModeEnabled: Boolean = false,
    val hasPin: Boolean = false
)

object CinemaHubPreferences {
    const val LANG_AR = "ar"
    const val LANG_EN = "en"
    const val PREF_LANG_AUTO = "auto"
    const val PREF_LANG_AR = "ar"
    const val PREF_LANG_EN = "en"
    const val PREF_SUB_OFF = "off"
    const val DEFAULT_STREAMING_SERVER_URL = "http://127.0.0.1:11470"

    @Volatile
    var cachedLanguageCode: String = LANG_AR
        private set

    @Volatile
    var cachedFamilyModeEnabled: Boolean = false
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

    private val preferredAudioLangKey = stringPreferencesKey("preferred_audio_lang")
    private val preferredSubtitleLangKey = stringPreferencesKey("preferred_subtitle_lang")
    private val seekStepSecondsKey = intPreferencesKey("seek_step_seconds")
    private val defaultResizeModeKey = intPreferencesKey("default_resize_mode_index")
    private val autoPlayNextEpisodeKey = booleanPreferencesKey("auto_play_next_episode")
    private val showSkipIntroKey = booleanPreferencesKey("show_skip_intro_button")

    private val familyModeKey = booleanPreferencesKey("family_mode_enabled")
    private val parentalPinHashKey = stringPreferencesKey("parental_pin_hash")

    data class SubtitleStyleData(
        val sizeName: String = "MEDIUM",
        val colorName: String = "WHITE",
        val backgroundName: String = "TRANSLUCENT"
    )

    suspend fun warmUp(context: Context) = withContext(Dispatchers.IO) {
        val prefs = context.cinemaHubDataStore.data.first()
        cachedLanguageCode = normalizeLanguageCode(prefs[appLanguageKey])
        cachedFamilyModeEnabled = prefs[familyModeKey] ?: false
    }

    fun observe(context: Context): Flow<AppSettings> = context.cinemaHubDataStore.data.map { preferences ->
        val lang = normalizeLanguageCode(preferences[appLanguageKey])
        cachedLanguageCode = lang
        cachedFamilyModeEnabled = preferences[familyModeKey] ?: false
        AppSettings(
            isDarkTheme = preferences[darkThemeKey] ?: true,
            notificationsEnabled = preferences[notificationsKey] ?: false,
            wifiOnlyDownloads = preferences[wifiOnlyKey] ?: true,
            streamingServerUrl = preferences[streamingServerUrlKey].orEmpty(),
            addonUrls = preferences[addonUrlsKey]?.let(::parseAddonUrls) ?: listOf(DEFAULT_CINEMETA_URL),
            appLanguage = lang
        )
    }.flowOn(Dispatchers.IO)

    fun observeAppLanguage(context: Context): Flow<String> =
        context.cinemaHubDataStore.data.map { preferences ->
            val lang = normalizeLanguageCode(preferences[appLanguageKey])
            cachedLanguageCode = lang
            lang
        }.flowOn(Dispatchers.IO)

    suspend fun getAppLanguage(context: Context): String = withContext(Dispatchers.IO) {
        observeAppLanguage(context).first()
    }

    suspend fun setAppLanguage(context: Context, languageCode: String) = withContext(Dispatchers.IO) {
        val normalized = normalizeLanguageCode(languageCode)
        cachedLanguageCode = normalized
        context.cinemaHubDataStore.edit { preferences ->
            preferences[appLanguageKey] = normalized
        }
        Unit
    }

    fun observeSubtitleStyle(context: Context): Flow<SubtitleStyleData> =
        context.cinemaHubDataStore.data.map { preferences ->
            SubtitleStyleData(
                sizeName = preferences[subtitleSizeKey] ?: "MEDIUM",
                colorName = preferences[subtitleColorKey] ?: "WHITE",
                backgroundName = preferences[subtitleBackgroundKey] ?: "TRANSLUCENT"
            )
        }.flowOn(Dispatchers.IO)

    suspend fun setSubtitleStyle(
        context: Context,
        sizeName: String,
        colorName: String,
        backgroundName: String
    ) = withContext(Dispatchers.IO) {
        context.cinemaHubDataStore.edit { preferences ->
            preferences[subtitleSizeKey] = sizeName
            preferences[subtitleColorKey] = colorName
            preferences[subtitleBackgroundKey] = backgroundName
        }
        Unit
    }

    fun observePlaybackPrefs(context: Context): Flow<PlaybackPrefs> =
        context.cinemaHubDataStore.data.map { preferences ->
            PlaybackPrefs(
                preferredAudioLang = normalizeAudioPref(preferences[preferredAudioLangKey]),
                preferredSubtitleLang = normalizeSubtitlePref(preferences[preferredSubtitleLangKey]),
                seekStepSeconds = normalizeSeekStep(preferences[seekStepSecondsKey]),
                defaultResizeModeIndex = normalizeResizeIndex(preferences[defaultResizeModeKey]),
                autoPlayNextEpisode = preferences[autoPlayNextEpisodeKey] ?: true,
                showSkipIntroButton = preferences[showSkipIntroKey] ?: true
            )
        }.flowOn(Dispatchers.IO)

    suspend fun setPreferredAudioLang(context: Context, lang: String) = withContext(Dispatchers.IO) {
        context.cinemaHubDataStore.edit {
            it[preferredAudioLangKey] = normalizeAudioPref(lang)
        }
        Unit
    }

    suspend fun setPreferredSubtitleLang(context: Context, lang: String) = withContext(Dispatchers.IO) {
        context.cinemaHubDataStore.edit {
            it[preferredSubtitleLangKey] = normalizeSubtitlePref(lang)
        }
        Unit
    }

    suspend fun setSeekStepSeconds(context: Context, seconds: Int) = withContext(Dispatchers.IO) {
        context.cinemaHubDataStore.edit {
            it[seekStepSecondsKey] = normalizeSeekStep(seconds)
        }
        Unit
    }

    suspend fun setDefaultResizeModeIndex(context: Context, index: Int) = withContext(Dispatchers.IO) {
        context.cinemaHubDataStore.edit {
            it[defaultResizeModeKey] = normalizeResizeIndex(index)
        }
        Unit
    }

    suspend fun setAutoPlayNextEpisode(context: Context, enabled: Boolean) = withContext(Dispatchers.IO) {
        context.cinemaHubDataStore.edit {
            it[autoPlayNextEpisodeKey] = enabled
        }
        Unit
    }

    suspend fun setShowSkipIntroButton(context: Context, enabled: Boolean) = withContext(Dispatchers.IO) {
        context.cinemaHubDataStore.edit {
            it[showSkipIntroKey] = enabled
        }
        Unit
    }

    fun observeParentalPrefs(context: Context): Flow<ParentalPrefs> =
        context.cinemaHubDataStore.data.map { preferences ->
            val enabled = preferences[familyModeKey] ?: false
            cachedFamilyModeEnabled = enabled
            ParentalPrefs(
                familyModeEnabled = enabled,
                hasPin = !preferences[parentalPinHashKey].isNullOrBlank()
            )
        }.flowOn(Dispatchers.IO)

    suspend fun setFamilyModeEnabled(context: Context, enabled: Boolean) = withContext(Dispatchers.IO) {
        cachedFamilyModeEnabled = enabled
        context.cinemaHubDataStore.edit {
            it[familyModeKey] = enabled
        }
        Unit
    }

    suspend fun setParentalPin(context: Context, pin: String) = withContext(Dispatchers.IO) {
        val trimmed = pin.trim()
        require(trimmed.length == 4 && trimmed.all(Char::isDigit)) {
            "Parental PIN must be exactly 4 digits"
        }
        val hashed = hashPin(trimmed)
        context.cinemaHubDataStore.edit {
            it[parentalPinHashKey] = hashed
        }
        Unit
    }

    suspend fun verifyParentalPin(context: Context, pin: String): Boolean = withContext(Dispatchers.IO) {
        val stored = context.cinemaHubDataStore.data.first()[parentalPinHashKey].orEmpty()
        if (stored.isBlank()) return@withContext true
        val trimmed = pin.trim()
        if (trimmed.length != 4 || !trimmed.all(Char::isDigit)) return@withContext false
        stored == hashPin(trimmed)
    }

    suspend fun clearParentalPin(context: Context) = withContext(Dispatchers.IO) {
        context.cinemaHubDataStore.edit {
            it.remove(parentalPinHashKey)
        }
        Unit
    }

    internal fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((PARENTAL_PIN_SALT + pin).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }

    fun observeFavoriteLiveChannelKeys(context: Context): Flow<Set<String>> =
        context.cinemaHubDataStore.data.map { preferences ->
            preferences[favoriteLiveChannelsKey].orEmpty()
        }.flowOn(Dispatchers.IO)

    suspend fun toggleFavoriteLiveChannel(context: Context, channelKey: String) = withContext(Dispatchers.IO) {
        context.cinemaHubDataStore.edit { preferences ->
            val updated = preferences[favoriteLiveChannelsKey].orEmpty().toMutableSet()
            if (!updated.add(channelKey)) {
                updated.remove(channelKey)
            }
            preferences[favoriteLiveChannelsKey] = updated
        }
        Unit
    }

    suspend fun purgeAddonData(context: Context, addonKeys: Set<String>) = withContext(Dispatchers.IO) {
        if (addonKeys.isEmpty()) return@withContext
        val normalizedTargets = addonKeys
            .flatMap { key -> listOf(key.trim().trimEnd('/'), normalizeAddonUrl(key)) }
            .filter(String::isNotBlank)
            .toSet()

        context.cinemaHubDataStore.edit { preferences ->
            val currentFavs = preferences[favoriteLiveChannelsKey].orEmpty()
            if (currentFavs.isNotEmpty()) {
                val filteredFavs = currentFavs.filterNot { favKey ->
                    normalizedTargets.any { target ->
                        favKey.equals(target, ignoreCase = true) ||
                            favKey.startsWith("$target:", ignoreCase = true)
                    }
                }.toSet()
                if (filteredFavs.size != currentFavs.size) {
                    preferences[favoriteLiveChannelsKey] = filteredFavs
                }
            }

            val rawAddonUrls = preferences[addonUrlsKey]
            if (!rawAddonUrls.isNullOrBlank()) {
                val remainingUrls = parseAddonUrls(rawAddonUrls).filterNot { stored ->
                    stored in normalizedTargets
                }
                preferences[addonUrlsKey] = remainingUrls.joinToString("\n")
            }
        }
        Unit
    }

    suspend fun getLegacyAddonUrls(context: Context): List<String> = withContext(Dispatchers.IO) {
        observe(context).first().addonUrls
    }

    suspend fun getStreamingServerUrl(context: Context): String = withContext(Dispatchers.IO) {
        observe(context).first().streamingServerUrl
    }

    suspend fun setStreamingServerUrl(context: Context, url: String) = withContext(Dispatchers.IO) {
        context.cinemaHubDataStore.edit {
            it[streamingServerUrlKey] = url.trim().trimEnd('/')
        }
        Unit
    }

    suspend fun setDarkTheme(context: Context, enabled: Boolean) = withContext(Dispatchers.IO) {
        context.cinemaHubDataStore.edit { it[darkThemeKey] = enabled }
        Unit
    }

    suspend fun setNotificationsEnabled(context: Context, enabled: Boolean) = withContext(Dispatchers.IO) {
        context.cinemaHubDataStore.edit { it[notificationsKey] = enabled }
        Unit
    }

    suspend fun isWifiOnlyDownloads(context: Context): Boolean = withContext(Dispatchers.IO) {
        observe(context).first().wifiOnlyDownloads
    }

    suspend fun setWifiOnlyDownloads(context: Context, enabled: Boolean) = withContext(Dispatchers.IO) {
        context.cinemaHubDataStore.edit { it[wifiOnlyKey] = enabled }
        Unit
    }

    private fun normalizeLanguageCode(code: String?): String =
        if (code.equals(LANG_EN, ignoreCase = true)) LANG_EN else LANG_AR

    private fun normalizeAudioPref(code: String?): String = when (code?.lowercase()) {
        PREF_LANG_AR -> PREF_LANG_AR
        PREF_LANG_EN -> PREF_LANG_EN
        else -> PREF_LANG_AUTO
    }

    private fun normalizeSubtitlePref(code: String?): String = when (code?.lowercase()) {
        PREF_LANG_AR -> PREF_LANG_AR
        PREF_LANG_EN -> PREF_LANG_EN
        PREF_SUB_OFF -> PREF_SUB_OFF
        else -> PREF_LANG_AUTO
    }

    private fun normalizeSeekStep(seconds: Int?): Int = when (seconds) {
        15 -> 15
        30 -> 30
        else -> 10
    }

    private fun normalizeResizeIndex(index: Int?): Int = (index ?: 0).coerceIn(0, 2)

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
