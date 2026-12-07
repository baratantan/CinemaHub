package com.cinemahub.app.data.network.stremio

import android.content.Context
import android.net.Uri
import android.util.Log
import com.cinemahub.app.data.local.dao.FavoriteDao
import com.cinemahub.app.data.local.dao.MovieDao
import com.cinemahub.app.data.local.dao.SeriesDao
import com.cinemahub.app.data.local.dao.StremioAddonDao
import com.cinemahub.app.data.local.dao.WatchHistoryDao
import com.cinemahub.app.data.network.ImageUrlUtils
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.domain.model.StremioAddonEntity
import com.cinemahub.app.presentation.screens.player.PlaybackSessionCache
import com.cinemahub.app.presentation.screens.player.StreamsSessionCache
import com.cinemahub.app.torrent.TorrentStreamer
import com.google.gson.JsonElement
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

data class SeasonInfo(
    val seasonNumber: Int,
    val name: String,
    val episodeCount: Int = 0
)

data class EpisodeInfo(
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val overview: String = "",
    val stillUrl: String = "",
    val airDate: String = ""
)

data class CastMemberInfo(
    val id: Int,
    val name: String,
    val character: String = "",
    val profileUrl: String = ""
)

data class TrailerInfo(
    val id: String,
    val name: String,
    val youtubeKey: String,
    val type: String = "Trailer"
) {
    val thumbnailUrl: String
        get() = "https://img.youtube.com/vi/$youtubeKey/hqdefault.jpg"
    val youtubeUrl: String
        get() = "https://www.youtube.com/watch?v=$youtubeKey"
}

data class MediaDetailsResult(
    val movie: Movie?,
    val imdbId: String?,
    val seasons: List<SeasonInfo> = emptyList(),
    val initialEpisodes: List<EpisodeInfo> = emptyList(),
    val allEpisodes: List<EpisodeInfo> = emptyList(),
    val cast: List<CastMemberInfo> = emptyList(),
    val trailers: List<TrailerInfo> = emptyList(),
    val recommendations: List<Movie> = emptyList(),
    val releaseInfoFormatted: String = "",
    val statusLabel: String = "",
    val originalLanguageLabel: String = "",
    val seasonsCount: Int = 0,
    val episodesCount: Int = 0
)

data class AddonRemovedEvent(
    val baseUrl: String,
    val manifestUrl: String,
    val addonId: String,
    val addonName: String,
    val addonKeys: Set<String>,
    val removedChannelIds: Set<String>
)

/** A diagnostic includes all attempted addon endpoints so failures are actionable in the UI. */
class StremioDiagnosticException(message: String) : Exception(message)

/**
 * Full Stremio Addon Protocol repository:
 * - Persists installed addons in Room (with enable/disable & manifest metadata)
 * - Queries enabled stream & subtitle addons concurrently by IMDb ID
 * - Extracts quality, file size, direct HTTP/HLS/DASH URLs, magnet URIs, and proxyHeaders
 */
@Singleton
class StremioAddonRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val addonDao: StremioAddonDao,
    private val api: StremioApiService,
    private val movieDao: MovieDao,
    private val seriesDao: SeriesDao,
    private val favoriteDao: FavoriteDao,
    private val watchHistoryDao: WatchHistoryDao
) {
    private val seedMutex = Mutex()
    @Volatile
    private var seeded = false
    private val manifestCache = ConcurrentHashMap<String, StremioManifest>()

    private val _liveCatalogState = MutableStateFlow(LiveCatalogFetchResult())
    val liveCatalogState: StateFlow<LiveCatalogFetchResult> = _liveCatalogState.asStateFlow()

    private val _addonRemovedEvents = MutableSharedFlow<AddonRemovedEvent>(extraBufferCapacity = 16)
    val addonRemovedEvents: SharedFlow<AddonRemovedEvent> = _addonRemovedEvents.asSharedFlow()

    fun observeAllAddons(): Flow<List<StremioAddonEntity>> =
        addonDao.observeAllAddons().flowOn(Dispatchers.IO)

    fun observeEnabledAddons(): Flow<List<StremioAddonEntity>> =
        addonDao.observeEnabledAddons().flowOn(Dispatchers.IO)

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (seeded) return@withContext
        seedMutex.withLock {
            if (seeded) return@withLock
            if (addonDao.countAddons() == 0) {
                val legacyUrls = runCatching {
                    CinemaHubPreferences.getLegacyAddonUrls(context)
                }.getOrDefault(listOf(DEFAULT_CINEMETA_BASE))

                val targets = (legacyUrls + DEFAULT_CINEMETA_BASE).mapNotNull(::normalizeAddonUrl).distinct()
                var insertedAny = false
                for ((baseUrl, manifestUrl) in targets) {
                    val result = runCatching { api.getManifest(manifestUrl) }
                    val manifest = result.getOrNull()
                    if (manifest != null && !manifest.name.isNullOrBlank()) {
                        addonDao.upsertAddon(manifest.toEntity(baseUrl, manifestUrl))
                        insertedAny = true
                    }
                }
                if (!insertedAny) {
                    // Seed default Cinemeta metadata offline so the addon is registered immediately.
                    addonDao.upsertAddon(
                        StremioAddonEntity(
                            baseUrl = DEFAULT_CINEMETA_BASE,
                            manifestUrl = "$DEFAULT_CINEMETA_BASE/manifest.json",
                            addonId = "com.linvo.cinemeta",
                            name = "Cinemeta",
                            version = "3.0.13",
                            description = "Official Stremio catalog & metadata addon for movies and series",
                            types = listOf("movie", "series"),
                            resources = listOf("catalog", "meta"),
                            idPrefixes = listOf("tt"),
                            isEnabled = true
                        )
                    )
                }
            }
            seeded = true
        }
    }

    suspend fun installAddon(
        rawUrl: String,
        asTorrentSource: Boolean = false
    ): Result<StremioAddonEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val isArabic = CinemaHubPreferences.cachedLanguageCode == CinemaHubPreferences.LANG_AR
            val (baseUrl, manifestUrl) = normalizeAddonUrl(rawUrl)
                ?: throw IllegalArgumentException(
                    if (isArabic) "رابط الإضافة غير صالح. يجب أن يكون رابط https:// أو stremio:// ينتهي بـ manifest.json"
                    else "Invalid add-on URL. Must be an https:// or stremio:// link ending with manifest.json"
                )
            val manifest = api.getManifest(manifestUrl)
            val addonName = manifest.name?.takeIf(String::isNotBlank)
                ?: throw IllegalStateException(
                    if (isArabic) "ملف manifest.json لا يحتوي على اسم إضافة صالح."
                    else "manifest.json does not contain a valid add-on name."
                )
            val baseEntity = manifest.toEntity(baseUrl, manifestUrl, fallbackName = addonName)
            val entity = if (asTorrentSource) {
                baseEntity.copy(
                    types = (baseEntity.types + TORRENT_SOURCE_TYPE).distinct(),
                    resources = if (baseEntity.resources.isEmpty()) listOf("stream") else baseEntity.resources
                )
            } else {
                baseEntity
            }
            manifestCache[baseUrl] = manifest
            addonDao.upsertAddon(entity)
            // Automatically inspect manifest.catalogs and pre-fetch tv / custom catalogs
            if (manifest.catalogs.orEmpty().any(::isLiveTvCatalog)) {
                runCatching { fetchLiveChannels(forceRefresh = false) }
            }
            entity
        }
    }

    suspend fun refreshAddon(baseUrl: String): Result<StremioAddonEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val isArabic = CinemaHubPreferences.cachedLanguageCode == CinemaHubPreferences.LANG_AR
            val existing = addonDao.getAddonByBaseUrl(baseUrl)
                ?: throw IllegalStateException(if (isArabic) "الإضافة غير موجودة." else "Add-on not found.")
            val manifest = api.getManifest(existing.manifestUrl)
            val parsed = manifest.toEntity(
                baseUrl = existing.baseUrl,
                manifestUrl = existing.manifestUrl,
                isEnabled = existing.isEnabled,
                addedAt = existing.addedAt,
                fallbackName = existing.name
            )
            val updated = if (TORRENT_SOURCE_TYPE in existing.types && TORRENT_SOURCE_TYPE !in parsed.types) {
                parsed.copy(types = (parsed.types + TORRENT_SOURCE_TYPE).distinct())
            } else {
                parsed
            }
            manifestCache[baseUrl] = manifest
            addonDao.upsertAddon(updated)
            if (manifest.catalogs.orEmpty().any(::isLiveTvCatalog)) {
                runCatching { fetchLiveChannels(forceRefresh = true) }
            }
            updated
        }
    }

    suspend fun setAddonEnabled(baseUrl: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        addonDao.setAddonEnabled(baseUrl, enabled)
        runCatching { fetchLiveChannels(forceRefresh = false) }
        Unit
    }

    suspend fun removeAddon(baseUrl: String): AddonRemovedEvent = withContext(Dispatchers.IO) {
        val existing = addonDao.getAddonByBaseUrl(baseUrl)
        val addonKeys = buildSet {
            add(baseUrl)
            existing?.manifestUrl?.takeIf(String::isNotBlank)?.let(::add)
            existing?.addonId?.takeIf(String::isNotBlank)?.let(::add)
        }
        val currentLive = _liveCatalogState.value
        val removedChannelIds = currentLive.channels
            .filter { it.addonBaseUrl in addonKeys }
            .map { it.id }
            .toSet()

        // 1. Immediately clear in-memory manifest & live catalog state so UI never shows deleted addon data
        manifestCache.remove(baseUrl)
        existing?.manifestUrl?.let { manifestCache.remove(it) }
        val remainingChannels = currentLive.channels.filterNot { it.addonBaseUrl in addonKeys }
        _liveCatalogState.value = currentLive.copy(
            channels = remainingChannels,
            genres = remainingChannels.flatMap { it.genres }.distinct()
        )

        // 2. Delete addon record & all persisted Room data tied to its URL, ID, or channel IDs
        addonDao.deleteAddon(baseUrl)
        val addonKeyList = addonKeys.toList()
        movieDao.deleteByAddon(addonKeyList, baseUrl)
        seriesDao.deleteByAddon(addonKeyList, baseUrl)
        favoriteDao.deleteByAddonKeys(addonKeyList)
        watchHistoryDao.deleteByAddon(addonKeyList, baseUrl)
        if (removedChannelIds.isNotEmpty()) {
            val channelIdList = removedChannelIds.toList()
            favoriteDao.deleteChannelsByIds(channelIdList)
            watchHistoryDao.deleteChannelsByIds(channelIdList)
        }

        // 3. Purge preferences (favorite live channels & legacy addon URLs)
        runCatching { CinemaHubPreferences.purgeAddonData(context, addonKeys) }

        // 4. Purge in-memory playback & stream session handoff caches
        PlaybackSessionCache.purgeAddon(addonKeys, removedChannelIds)
        StreamsSessionCache.purgeAddon(addonKeys, removedChannelIds)

        // 5. Purge addon-specific temp/cache files (plus active torrent session/cache if torrent addon)
        cleanupAddonTempFiles(baseUrl = baseUrl, existing = existing)

        val event = AddonRemovedEvent(
            baseUrl = baseUrl,
            manifestUrl = existing?.manifestUrl.orEmpty(),
            addonId = existing?.addonId.orEmpty(),
            addonName = existing?.name.orEmpty(),
            addonKeys = addonKeys,
            removedChannelIds = removedChannelIds
        )
        _addonRemovedEvents.emit(event)

        // 6. Refresh remaining live TV catalogs cleanly
        runCatching { fetchLiveChannels(forceRefresh = true) }
        event
    }

    private fun cleanupAddonTempFiles(baseUrl: String, existing: StremioAddonEntity?) {
        val isTorrentAddon = existing == null ||
            TORRENT_SOURCE_TYPE in existing.types ||
            TORRENT_SOURCE_TYPE in existing.resources
        if (isTorrentAddon) {
            runCatching { TorrentStreamer.stop() }
            runCatching { TorrentStreamer.cleanCache(context.cacheDir) }
        }
        val sanitizedBase = baseUrl.hashCode().toUInt().toString(16)
        val sanitizedId = existing?.addonId?.replace(Regex("[^A-Za-z0-9._-]"), "_")?.takeIf(String::isNotBlank)
        runCatching {
            val addonCacheRoot = File(context.cacheDir, "addons")
            if (addonCacheRoot.exists()) {
                addonCacheRoot.listFiles()?.forEach { file ->
                    if (file.name.contains(sanitizedBase, ignoreCase = true) ||
                        (sanitizedId != null && file.name.contains(sanitizedId, ignoreCase = true))
                    ) {
                        file.deleteRecursively()
                    }
                }
            }
        }
    }

    suspend fun getStreams(
        imdbId: String,
        type: String,
        season: Int? = null,
        episode: Int? = null
    ): StreamFetchResult = withContext(Dispatchers.IO) {
        ensureSeeded()
        val cleanImdbId = imdbId.trim()
        require(cleanImdbId.isNotBlank()) {
            if (CinemaHubPreferences.cachedLanguageCode == CinemaHubPreferences.LANG_AR) {
                "معرّف IMDb ID مطلوب لجلب روابط البث."
            } else {
                "IMDb ID is required to fetch stream links."
            }
        }

        val stremioType = when (type.lowercase(Locale.ROOT)) {
            "series", "tv", "anime" -> "series"
            else -> "movie"
        }
        val stremioId = if (stremioType == "series" && season != null && episode != null) {
            "$cleanImdbId:$season:$episode"
        } else {
            cleanImdbId
        }

        val enabledAddons = addonDao.getEnabledAddons()
        val streamAddons = enabledAddons.filter { it.supports("stream", stremioType, cleanImdbId) }
        val subtitleAddons = enabledAddons.filter { it.supports("subtitles", stremioType, cleanImdbId) }
        val streamingServerUrl = CinemaHubPreferences.getStreamingServerUrl(context)

        val collectedStreams = mutableListOf<AddonStream>()
        val collectedSubtitles = mutableListOf<StremioSubtitle>()
        val errors = mutableListOf<String>()

        coroutineScope {
            val streamDeferred = streamAddons.map { addon ->
                async {
                    val endpoint = "${addon.baseUrl}/stream/${segment(stremioType)}/${segment(stremioId)}.json"
                    Log.d(TAG, "Fetching streams from ${addon.name}: $endpoint")
                    try {
                        val response = api.getStreams(endpoint)
                        val mapped = response.streams.orEmpty().mapIndexedNotNull { index, raw ->
                            raw.toAddonStream(
                                addon = addon,
                                index = index,
                                streamingServerUrl = streamingServerUrl
                            )
                        }
                        addon.name to Result.success(mapped)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        addon.name to Result.failure(error)
                    }
                }
            }

            val subtitleDeferred = subtitleAddons.map { addon ->
                async {
                    val endpoint = "${addon.baseUrl}/subtitles/${segment(stremioType)}/${segment(stremioId)}.json"
                    try {
                        val response = api.getSubtitles(endpoint)
                        response.subtitles.orEmpty()
                            .filter { isSafeHttpUrl(it.url.orEmpty()) }
                            .map { it.copy(addonName = addon.name) }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            }

            streamDeferred.awaitAll().forEach { (addonName, result) ->
                result.onSuccess { list ->
                    collectedStreams += list
                }.onFailure { err ->
                    errors += "$addonName: ${err.message ?: err::class.java.simpleName}"
                }
            }

            subtitleDeferred.awaitAll().forEach { subs ->
                collectedSubtitles += subs
            }
        }

        // Include inline subtitles attached directly to stream objects as well
        collectedStreams.forEach { stream ->
            stream.subtitles.filter { isSafeHttpUrl(it.url.orEmpty()) }.forEach { sub ->
                collectedSubtitles += sub.copy(addonName = sub.addonName ?: stream.addonName)
            }
        }

        val sortedStreams = collectedStreams
            .distinctBy { it.url ?: it.magnetUri ?: it.id }
            .sortedWith(
                compareByDescending<AddonStream> { it.isDirectPlayable }
                    .thenByDescending { qualityRank(it.quality) }
                    .thenBy { it.addonName }
            )

        return@withContext StreamFetchResult(
            streams = sortedStreams,
            subtitles = collectedSubtitles.distinctBy { it.url },
            queriedStreamAddons = streamAddons.size,
            errors = errors
        )
    }

    /**
     * Fetches all Live TV / IPTV channels from enabled Stremio addons supporting `tv` or custom catalogs
     * via `/catalog/{type}/{id}.json` (with optional `genre=` and `search=` catalog extra support).
     */
    suspend fun fetchLiveChannels(
        genre: String? = null,
        searchQuery: String? = null,
        forceRefresh: Boolean = false
    ): LiveCatalogFetchResult = withContext(Dispatchers.IO) {
        ensureSeeded()
        val enabledAddons = addonDao.getEnabledAddons()
        val streamingServerUrl = CinemaHubPreferences.getStreamingServerUrl(context)

        val candidateAddons = enabledAddons.filter { addon ->
            "catalog" in addon.resources || addon.types.any { it.lowercase(Locale.ROOT) in LIVE_TV_CATALOG_TYPES }
        }

        val collectedChannels = mutableListOf<LiveChannel>()
        val collectedGenres = linkedSetOf<String>()
        val errors = mutableListOf<String>()
        var hasTvAddons = false
        var supportsSearch = false

        coroutineScope {
            val addonTasks = candidateAddons.map { addon ->
                async {
                    val manifest = if (forceRefresh) {
                        runCatching { api.getManifest(addon.manifestUrl) }
                            .onSuccess { manifestCache[addon.baseUrl] = it }
                            .getOrNull()
                    } else {
                        manifestCache[addon.baseUrl] ?: runCatching { api.getManifest(addon.manifestUrl) }
                            .onSuccess { manifestCache[addon.baseUrl] = it }
                            .getOrNull()
                    } ?: return@async Triple(false, false, emptyList<LiveChannel>() to emptyList<String>())

                    val tvCatalogs = manifest.catalogs.orEmpty().filter(::isLiveTvCatalog)
                    if (tvCatalogs.isEmpty()) {
                        return@async Triple(false, false, emptyList<LiveChannel>() to emptyList<String>())
                    }

                    val localChannels = mutableListOf<LiveChannel>()
                    val localGenres = linkedSetOf<String>()
                    var localSearchSupported = false

                    for (catalog in tvCatalogs) {
                        val catType = catalog.type?.trim()?.takeIf(String::isNotBlank) ?: continue
                        val catId = catalog.id?.trim()?.takeIf(String::isNotBlank) ?: continue

                        val extraNames = buildSet {
                            catalog.extra.orEmpty().mapNotNullTo(this) { it.name?.trim()?.lowercase(Locale.ROOT) }
                            catalog.extraSupported.orEmpty().mapTo(this) { it.trim().lowercase(Locale.ROOT) }
                        }
                        val catalogSupportsSearch = "search" in extraNames
                        val catalogSupportsGenre = "genre" in extraNames
                        if (catalogSupportsSearch) localSearchSupported = true

                        val declaredGenreOptions = catalog.extra.orEmpty()
                            .firstOrNull { it.name.equals("genre", ignoreCase = true) }
                            ?.options.orEmpty()
                            .mapNotNull { it.safeString().trim().takeIf(String::isNotBlank) }
                        localGenres.addAll(declaredGenreOptions)

                        val requiredExtras = buildSet {
                            catalog.extra.orEmpty().filter { it.isRequired == true }
                                .mapNotNullTo(this) { it.name?.trim()?.lowercase(Locale.ROOT) }
                            catalog.extraRequired.orEmpty().mapTo(this) { it.trim().lowercase(Locale.ROOT) }
                        }

                        // Skip catalog only if it requires an unsupported parameter
                        val hasBlockingRequired = requiredExtras.any { req ->
                            when (req) {
                                "search" -> searchQuery.isNullOrBlank()
                                "genre" -> genre.isNullOrBlank() && declaredGenreOptions.isEmpty()
                                else -> true
                            }
                        }
                        if (hasBlockingRequired) continue

                        val effectiveGenre = when {
                            !genre.isNullOrBlank() && catalogSupportsGenre -> genre
                            "genre" in requiredExtras && declaredGenreOptions.isNotEmpty() -> declaredGenreOptions.first()
                            else -> null
                        }
                        val effectiveSearch = searchQuery?.takeIf { it.isNotBlank() && catalogSupportsSearch }

                        val url = StremioApiService.buildCatalogUrl(
                            baseUrl = addon.baseUrl,
                            type = catType,
                            id = catId,
                            genre = effectiveGenre,
                            searchQuery = effectiveSearch
                        )
                        try {
                            val response = api.getCatalog(url)
                            response.metas.orEmpty().forEach { meta ->
                                val channel = meta.toLiveChannel(
                                    addon = addon,
                                    catalogId = catId,
                                    catalogName = catalog.name.orEmpty(),
                                    defaultType = catType,
                                    streamingServerUrl = streamingServerUrl
                                )
                                if (channel != null && !isBackupChannelName(channel.name)) {
                                    localChannels += channel
                                    localGenres.addAll(channel.genres)
                                }
                            }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            synchronized(errors) {
                                errors += "${addon.name}: ${error.message ?: error::class.java.simpleName}"
                            }
                        }
                    }

                    Triple(true, localSearchSupported, localChannels to localGenres.toList())
                }
            }

            addonTasks.awaitAll().forEach { (addonHasTv, addonSearch, pair) ->
                if (addonHasTv) hasTvAddons = true
                if (addonSearch) supportsSearch = true
                collectedChannels += pair.first
                collectedGenres += pair.second
            }
        }

        val normalizedSearch = searchQuery?.trim().orEmpty()
        val normalizedGenre = genre?.trim().orEmpty()
        val filteredChannels = collectedChannels
            .distinctBy { "${it.addonBaseUrl}:${it.catalogType}:${it.id}" }
            .filter { ch ->
                val notBackup = !isBackupChannelName(ch.name)
                val genreOk = normalizedGenre.isBlank() ||
                    ch.genres.any { it.equals(normalizedGenre, ignoreCase = true) } ||
                    ch.catalogName.equals(normalizedGenre, ignoreCase = true)
                val searchOk = normalizedSearch.isBlank() ||
                    ch.name.contains(normalizedSearch, ignoreCase = true) ||
                    ch.addonName.contains(normalizedSearch, ignoreCase = true) ||
                    ch.genres.any { it.contains(normalizedSearch, ignoreCase = true) }
                notBackup && genreOk && searchOk
            }

        val result = LiveCatalogFetchResult(
            channels = filteredChannels,
            genres = collectedGenres.toList(),
            supportsSearch = supportsSearch || filteredChannels.isNotEmpty(),
            hasTvAddons = hasTvAddons,
            errors = errors
        )
        if (normalizedSearch.isBlank() && normalizedGenre.isBlank()) {
            _liveCatalogState.value = result
        }
        return@withContext result
    }

    private fun isBackupChannelName(name: String): Boolean =
        name.trim().endsWith("(BACKUP)", ignoreCase = true)

    /**
     * Fetches playable Live TV stream URLs from `/stream/{type}/{channelId}.json` (typically `/stream/tv/{channelId}.json`)
     * across the channel's source addon and all other enabled addons supporting `tv` streams.
     */
    suspend fun getLiveChannelStreams(channel: LiveChannel): StreamFetchResult = withContext(Dispatchers.IO) {
        ensureSeeded()
        val streamingServerUrl = CinemaHubPreferences.getStreamingServerUrl(context)
        val enabledAddons = addonDao.getEnabledAddons()
        val targetType = channel.catalogType.ifBlank { "tv" }

        val candidateAddons = enabledAddons.filter { addon ->
            val isSourceAddon = addon.baseUrl == channel.addonBaseUrl
            val hasStreamResource = "stream" in addon.resources
            when {
                isSourceAddon && hasStreamResource -> true
                !hasStreamResource -> false
                else -> addon.supports("stream", targetType, channel.id) ||
                    (targetType != "tv" && addon.supports("stream", "tv", channel.id))
            }
        }.sortedByDescending { it.baseUrl == channel.addonBaseUrl }

        val collectedStreams = mutableListOf<AddonStream>()
        val collectedSubtitles = mutableListOf<StremioSubtitle>()
        val errors = mutableListOf<String>()

        coroutineScope {
            val tasks = candidateAddons.map { addon ->
                async {
                    val endpoint = StremioApiService.buildStreamUrl(addon.baseUrl, targetType, channel.id)
                    Log.d(TAG, "Fetching live TV streams from ${addon.name}: $endpoint")
                    try {
                        val response = api.getStreams(endpoint)
                        val mapped = response.streams.orEmpty().mapIndexedNotNull { index, raw ->
                            raw.toAddonStream(
                                addon = addon,
                                index = index,
                                streamingServerUrl = streamingServerUrl
                            )
                        }
                        addon.name to Result.success(mapped)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (err: Exception) {
                        addon.name to Result.failure(err)
                    }
                }
            }

            tasks.awaitAll().forEach { (addonName, res) ->
                res.onSuccess { list -> collectedStreams += list }
                    .onFailure { err -> errors += "$addonName: ${err.message ?: err::class.java.simpleName}" }
            }
        }

        // Merge any inline streams that came directly in the catalog meta item
        collectedStreams += channel.inlineStreams

        // Fallback: if /stream returned nothing and source addon declares meta resource, inspect /meta/{type}/{id}.json
        if (collectedStreams.none { it.isDirectPlayable }) {
            val sourceAddon = candidateAddons.firstOrNull { it.baseUrl == channel.addonBaseUrl }
            if (sourceAddon != null && "meta" in sourceAddon.resources) {
                val metaUrl = "${sourceAddon.baseUrl}/meta/${segment(targetType)}/${segment(channel.id)}.json"
                runCatching { api.getMeta(metaUrl).meta?.streams.orEmpty() }
                    .getOrNull()
                    ?.mapIndexedNotNull { index, raw ->
                        raw.toAddonStream(sourceAddon, index, streamingServerUrl)
                    }
                    ?.let { collectedStreams += it }
            }
        }

        collectedStreams.forEach { stream ->
            stream.subtitles.filter { isSafeHttpUrl(it.url.orEmpty()) }.forEach { sub ->
                collectedSubtitles += sub.copy(addonName = sub.addonName ?: stream.addonName)
            }
        }

        val sorted = collectedStreams
            .distinctBy { it.url ?: it.magnetUri ?: it.id }
            .sortedWith(
                compareByDescending<AddonStream> { it.isDirectPlayable }
                    .thenByDescending { it.url?.contains(".m3u8", ignoreCase = true) == true }
                    .thenByDescending { qualityRank(it.quality) }
                    .thenBy { it.addonName }
            )

        return@withContext StreamFetchResult(
            streams = sorted,
            subtitles = collectedSubtitles.distinctBy { it.url },
            queriedStreamAddons = candidateAddons.size,
            errors = errors
        )
    }

    suspend fun fetchHomeCatalogs(): List<Movie> = withContext(Dispatchers.IO) {
        ensureSeeded()
        val isArabic = CinemaHubPreferences.cachedLanguageCode == CinemaHubPreferences.LANG_AR
        val catalogAddons = addonDao.getEnabledAddons().filter { "catalog" in it.resources }
        if (catalogAddons.isEmpty()) {
            throw StremioDiagnosticException(
                if (isArabic) "لا توجد إضافات كتالوج مفعلة. أضف أو فعّل إضافة من مدير الإضافات."
                else "No catalog add-ons enabled. Add or enable one in the Add-ons Manager."
            )
        }

        val results = mutableListOf<Movie>()
        val errors = mutableListOf<String>()

        for (addon in catalogAddons) {
            val manifest = runCatching { api.getManifest(addon.manifestUrl) }.getOrNull() ?: continue
            for (catalog in manifest.catalogs.orEmpty()) {
                val type = catalog.type?.takeIf(String::isNotBlank) ?: continue
                val id = catalog.id?.takeIf(String::isNotBlank) ?: continue
                // Skip catalogs with required extra parameters
                val hasRequiredExtra = catalog.extra.orEmpty().any { it.isRequired == true }
                if (hasRequiredExtra) continue
                val url = "${addon.baseUrl}/catalog/${segment(type)}/${segment(id)}.json"
                try {
                    val response = api.getCatalog(url)
                    response.metas.orEmpty()
                        .mapNotNull { it.toMovie(defaultType = type, sourceAddonUrl = addon.baseUrl) }
                        .forEach(results::add)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    errors += "${addon.name}: ${error.message}"
                }
            }
        }

        val distinct = results.distinctBy { "${it.type}:${it.id}" }
        if (distinct.isEmpty()) {
            val prefix = if (isArabic) "تعذر تحميل الكتالوج من إضافات Stremio." else "Unable to load catalog from Stremio add-ons."
            throw StremioDiagnosticException(
                prefix + if (errors.isNotEmpty()) "\n${errors.joinToString(" | ")}" else ""
            )
        }
        return@withContext distinct
    }

    suspend fun searchCatalogs(query: String): List<Movie> = withContext(Dispatchers.IO) {
        ensureSeeded()
        val catalogAddons = addonDao.getEnabledAddons().filter { "catalog" in it.resources }
        val results = mutableListOf<Movie>()
        val errors = mutableListOf<String>()

        for (addon in catalogAddons) {
            val manifest = runCatching { api.getManifest(addon.manifestUrl) }.getOrNull() ?: continue
            for (catalog in manifest.catalogs.orEmpty()) {
                val type = catalog.type?.takeIf(String::isNotBlank) ?: continue
                val id = catalog.id?.takeIf(String::isNotBlank) ?: continue
                val supportsSearch = catalog.extra?.any { it.name == "search" } ?: false
                if (!supportsSearch) continue
                val url = "${addon.baseUrl}/catalog/${segment(type)}/${segment(id)}/search=${Uri.encode(query)}.json"
                try {
                    val response = api.getCatalog(url)
                    response.metas.orEmpty()
                        .mapNotNull { it.toMovie(defaultType = type, sourceAddonUrl = addon.baseUrl) }
                        .forEach(results::add)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    errors += "${addon.name}: ${error.message}"
                }
            }
        }
        return@withContext results.distinctBy { "${it.type}:${it.id}" }
    }

    suspend fun getMetaWithEpisodes(id: String, type: String): MediaDetailsResult? = withContext(Dispatchers.IO) {
        ensureSeeded()
        val stremioType = if (type.equals("movie", ignoreCase = true)) "movie" else "series"
        val metaAddons = addonDao.getEnabledAddons().filter { it.supports("meta", stremioType, id) }
        val isArabic = CinemaHubPreferences.cachedLanguageCode == CinemaHubPreferences.LANG_AR
        for (addon in metaAddons) {
            val url = "${addon.baseUrl}/meta/${segment(stremioType)}/${segment(id)}.json"
            val meta = runCatching { api.getMeta(url).meta }.getOrNull() ?: continue
            val movie = meta.toMovie(defaultType = type, sourceAddonUrl = addon.baseUrl) ?: continue
            val videos = meta.videos.orEmpty()
            val episodes = videos.mapNotNull { video ->
                val season = video.season ?: return@mapNotNull null
                val ep = video.episode ?: return@mapNotNull null
                if (season <= 0) return@mapNotNull null
                val epFallback = if (isArabic) "الحلقة $ep" else "Episode $ep"
                EpisodeInfo(
                    seasonNumber = season,
                    episodeNumber = ep,
                    title = video.title?.ifBlank { video.name.orEmpty() }.orEmpty().ifBlank { epFallback },
                    overview = video.overview.orEmpty(),
                    stillUrl = ImageUrlUtils.upgradeHeroImageUrl(video.thumbnail.orEmpty()),
                    airDate = video.released.orEmpty()
                )
            }.sortedWith(compareBy(EpisodeInfo::seasonNumber, EpisodeInfo::episodeNumber))

            val seasons = episodes.groupBy { it.seasonNumber }
                .entries
                .sortedBy { it.key }
                .map { (seasonNum, eps) ->
                    SeasonInfo(
                        seasonNumber = seasonNum,
                        name = if (isArabic) "الموسم $seasonNum" else "Season $seasonNum",
                        episodeCount = eps.size
                    )
                }

            val firstSeason = seasons.firstOrNull()?.seasonNumber
            return@withContext MediaDetailsResult(
                movie = movie,
                imdbId = movie.imdbId ?: id.takeIf { it.startsWith("tt") },
                seasons = seasons,
                initialEpisodes = if (firstSeason != null) episodes.filter { it.seasonNumber == firstSeason } else emptyList(),
                allEpisodes = episodes
            )
        }
        return@withContext null
    }

    private fun StremioAddonEntity.supports(resource: String, type: String, id: String): Boolean {
        val hasResource = resource in resources || (resource == "stream" && TORRENT_SOURCE_TYPE in resources)
        if (!hasResource) return false
        if (types.isNotEmpty() && type !in types && !(resource == "stream" && TORRENT_SOURCE_TYPE in types)) return false
        if (idPrefixes.isNotEmpty() && idPrefixes.none { id.startsWith(it) }) return false
        return true
    }

    private fun StremioManifest.toEntity(
        baseUrl: String,
        manifestUrl: String,
        isEnabled: Boolean = true,
        addedAt: Long = System.currentTimeMillis(),
        fallbackName: String = baseUrl
    ): StremioAddonEntity {
        val mergedTypes = (
            types.orEmpty() +
                catalogs.orEmpty().mapNotNull { it.type } +
                extractResourceTypes("catalog") +
                extractResourceTypes("stream")
            ).filter(String::isNotBlank).distinct()

        return StremioAddonEntity(
            baseUrl = baseUrl,
            manifestUrl = manifestUrl,
            addonId = id?.takeIf(String::isNotBlank) ?: baseUrl,
            name = name?.takeIf(String::isNotBlank) ?: fallbackName,
            version = version?.takeIf(String::isNotBlank) ?: "1.0.0",
            description = description.orEmpty(),
            logoUrl = logo?.takeIf { isSafeHttpUrl(it) },
            types = mergedTypes,
            resources = extractResourceNames(),
            idPrefixes = idPrefixes.orEmpty().filter(String::isNotBlank).distinct(),
            isEnabled = isEnabled,
            addedAt = addedAt
        )
    }

    private fun StremioStream.toAddonStream(
        addon: StremioAddonEntity,
        index: Int,
        streamingServerUrl: String
    ): AddonStream? {
        val rawTitle = name?.takeIf(String::isNotBlank)
            ?: title?.takeIf(String::isNotBlank)
            ?: behaviorHints?.filename?.takeIf(String::isNotBlank)
            ?: addon.name
        val rawDesc = listOfNotNull(
            title?.takeIf { it.isNotBlank() && it != rawTitle },
            description?.takeIf(String::isNotBlank),
            behaviorHints?.filename?.takeIf { it.isNotBlank() && it != rawTitle && title?.contains(it) != true }
        ).joinToString("\n")

        val directHttpUrl = url?.takeIf(::isSafeHttpUrl)
        val directMagnetUri = listOfNotNull(url, externalUrl)
            .map(String::trim)
            .firstOrNull { it.startsWith("magnet:", ignoreCase = true) }
        val extractedHashFromMagnet = directMagnetUri?.let { mag ->
            MAGNET_BTIH_REGEX.find(mag)?.groupValues?.getOrNull(1)
        }
        val cleanHash = (infoHash?.trim() ?: extractedHashFromMagnet)
            ?.takeIf { it.length in 32..64 && it.all(Char::isLetterOrDigit) }
        val resolvedServerUrl = if (directHttpUrl == null && cleanHash != null && isSafeHttpUrl(streamingServerUrl)) {
            "${streamingServerUrl.trimEnd('/')}/$cleanHash/${fileIdx ?: 0}"
        } else {
            null
        }
        val playableUrl = directHttpUrl ?: resolvedServerUrl
        val magnetUri = directMagnetUri ?: cleanHash?.let { hash ->
            buildMagnetUri(hash, sources.orEmpty(), behaviorHints?.filename ?: rawTitle)
        }

        if (playableUrl == null && magnetUri == null) return null

        val combinedText = "$rawTitle\n$rawDesc"
        val quality = extractQuality(combinedText)
        val fileSize = formatByteSize(behaviorHints?.videoSize) ?: extractFileSizeText(combinedText)

        return AddonStream(
            id = "${addon.baseUrl}_${index}_${playableUrl ?: magnetUri}",
            addonName = addon.name,
            addonBaseUrl = addon.baseUrl,
            title = rawTitle.replace("\n", " • ").trim(),
            description = rawDesc.trim(),
            url = playableUrl,
            magnetUri = magnetUri,
            infoHash = cleanHash,
            fileIdx = fileIdx,
            quality = quality,
            fileSize = fileSize,
            isDirectPlayable = playableUrl != null,
            isTorrent = cleanHash != null || directMagnetUri != null,
            subtitles = subtitles.orEmpty().filter { isSafeHttpUrl(it.url.orEmpty()) },
            requestHeaders = behaviorHints?.proxyHeaders?.request.orEmpty()
        )
    }

    private fun StremioMeta.toMovie(defaultType: String, sourceAddonUrl: String? = null): Movie? {
        val rawId = id?.takeIf(String::isNotBlank) ?: return null
        val movieTitle = name?.takeIf(String::isNotBlank)
            ?: title?.takeIf(String::isNotBlank)
            ?: return null
        val resolvedImdbId = imdbId?.takeIf { it.startsWith("tt") }
            ?: rawId.takeIf { it.startsWith("tt") }
        val ratingVal = imdbRating.safeDouble()
        val release = released?.takeIf(String::isNotBlank)
            ?: releaseInfo?.takeIf(String::isNotBlank)
            ?: year.safeString()
        val genreList = genres.orEmpty().mapNotNull { it.safeString().takeIf(String::isNotBlank) }
        return Movie(
            id = rawId,
            title = movieTitle,
            type = type?.takeIf(String::isNotBlank) ?: defaultType,
            description = description.orEmpty(),
            posterUrl = ImageUrlUtils.upgradePosterCardUrl(poster.orEmpty()),
            backdropUrl = ImageUrlUtils.upgradeHeroImageUrl(background.orEmpty()),
            releaseDate = release,
            rating = ratingVal,
            duration = videos?.size ?: 0,
            genre = genreList,
            imdbId = resolvedImdbId,
            sourceAddonUrl = sourceAddonUrl
        )
    }

    private fun StremioMeta.toLiveChannel(
        addon: StremioAddonEntity,
        catalogId: String,
        catalogName: String,
        defaultType: String,
        streamingServerUrl: String
    ): LiveChannel? {
        val rawId = id?.trim()?.takeIf(String::isNotBlank) ?: return null
        val channelName = name?.trim()?.takeIf(String::isNotBlank)
            ?: title?.trim()?.takeIf(String::isNotBlank)
            ?: return null
        val resolvedLogo = listOfNotNull(
            logo?.takeIf(::isSafeHttpUrl),
            poster?.takeIf(::isSafeHttpUrl),
            background?.takeIf(::isSafeHttpUrl)
        ).firstOrNull().orEmpty()
        val resolvedBackdrop = background?.takeIf(::isSafeHttpUrl)
            ?: poster?.takeIf(::isSafeHttpUrl)
            ?: resolvedLogo
        val genreList = genres.orEmpty()
            .mapNotNull { it.safeString().trim().takeIf(String::isNotBlank) }
            .distinct()
        val mappedInlineStreams = streams.orEmpty().mapIndexedNotNull { idx, raw ->
            raw.toAddonStream(addon = addon, index = idx, streamingServerUrl = streamingServerUrl)
        }
        return LiveChannel(
            id = rawId,
            name = channelName,
            logoUrl = resolvedLogo,
            backdropUrl = resolvedBackdrop,
            description = description.orEmpty(),
            addonName = addon.name,
            addonBaseUrl = addon.baseUrl,
            catalogId = catalogId,
            catalogName = catalogName,
            catalogType = type?.trim()?.takeIf(String::isNotBlank) ?: defaultType,
            genres = genreList,
            inlineStreams = mappedInlineStreams
        )
    }

    private fun isLiveTvCatalog(catalog: StremioCatalog): Boolean {
        val catType = catalog.type?.trim()?.lowercase(Locale.ROOT) ?: return false
        if (catType in LIVE_TV_CATALOG_TYPES) return true
        return catType !in STANDARD_VOD_TYPES
    }

    private fun buildMagnetUri(infoHash: String, sources: List<String>, displayName: String): String {
        val trackers = sources
            .filter { it.startsWith("tracker:", ignoreCase = true) }
            .map { it.removePrefix("tracker:").trim() }
            .filter(String::isNotBlank)
        return buildString {
            append("magnet:?xt=urn:btih:")
            append(infoHash)
            if (displayName.isNotBlank()) {
                append("&dn=")
                append(Uri.encode(displayName.take(120)))
            }
            trackers.forEach { tracker ->
                append("&tr=")
                append(Uri.encode(tracker))
            }
        }
    }

    private fun extractQuality(text: String): String {
        val lower = text.lowercase(Locale.ROOT)
        return when {
            "2160p" in lower || "4k" in lower || "uhd" in lower -> "4K"
            "1080p" in lower || "fhd" in lower -> "1080p"
            "720p" in lower || " hd" in lower -> "720p"
            "480p" in lower -> "480p"
            "360p" in lower -> "360p"
            "remux" in lower -> "4K"
            "hdr" in lower -> "HDR"
            else -> "Auto"
        }
    }

    private fun qualityRank(quality: String): Int = when (quality) {
        "4K" -> 5
        "HDR" -> 4
        "1080p" -> 3
        "720p" -> 2
        "480p" -> 1
        else -> 0
    }

    private fun formatByteSize(bytes: Long?): String? {
        if (bytes == null || bytes <= 0L) return null
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        return if (gb >= 1.0) {
            String.format(Locale.US, "%.2f GB", gb)
        } else {
            val mb = bytes / (1024.0 * 1024.0)
            String.format(Locale.US, "%.0f MB", mb)
        }
    }

    private fun extractFileSizeText(text: String): String? {
        val match = FILE_SIZE_REGEX.find(text) ?: return null
        return match.value.uppercase(Locale.US).replace("GIB", "GB").replace("MIB", "MB")
    }

    fun normalizeAddonUrl(raw: String): Pair<String, String>? {
        var trimmed = raw.trim()
        if (trimmed.startsWith("stremio://", ignoreCase = true)) {
            trimmed = "https://" + trimmed.removePrefix("stremio://").removePrefix("STREMIO://")
        }
        val baseUrl = trimmed.removeSuffix("/manifest.json").trimEnd('/')
        val uri = runCatching { Uri.parse(baseUrl) }.getOrNull() ?: return null
        if ((uri.scheme != "https" && uri.scheme != "http") || uri.host.isNullOrBlank() || uri.userInfo != null) {
            return null
        }
        val cleanBase = uri.buildUpon().fragment(null).query(null).build().toString().trimEnd('/')
        return cleanBase to "$cleanBase/manifest.json"
    }

    private fun isSafeHttpUrl(raw: String): Boolean {
        if (raw.isBlank()) return false
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return false
        return (uri.scheme == "https" || uri.scheme == "http") && !uri.host.isNullOrBlank() && uri.userInfo == null
    }

    private fun JsonElement?.safeString(): String = try {
        if (this == null || isJsonNull || !isJsonPrimitive) "" else asString
    } catch (_: Exception) {
        ""
    }

    private fun JsonElement?.safeDouble(): Double = try {
        if (this == null || isJsonNull || !isJsonPrimitive) 0.0 else asString.toDoubleOrNull() ?: 0.0
    } catch (_: Exception) {
        0.0
    }

    private fun segment(value: String): String = Uri.encode(value)

    companion object {
        private const val TAG = "StremioAddonRepository"
        const val TORRENT_SOURCE_TYPE = "torrent"
        const val DEFAULT_CINEMETA_BASE = "https://v3-cinemeta.strem.io"
        const val DEFAULT_OPENSUBTITLES_MANIFEST = "https://opensubtitles-v3.strem.io/manifest.json"
        private val FILE_SIZE_REGEX = Regex("""\b\d+(?:\.\d+)?\s?(?:GB|MB|GiB|MiB)\b""", RegexOption.IGNORE_CASE)
        private val MAGNET_BTIH_REGEX = Regex("""btih:([A-Za-z0-9]{32,64})""", RegexOption.IGNORE_CASE)
        private val LIVE_TV_CATALOG_TYPES = setOf("tv", "channel", "channels", "live", "iptv")
        private val STANDARD_VOD_TYPES = setOf("movie", "series", "anime")
    }
}
