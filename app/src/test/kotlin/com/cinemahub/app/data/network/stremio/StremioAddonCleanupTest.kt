package com.cinemahub.app.data.network.stremio

import android.content.ContextWrapper
import com.cinemahub.app.data.local.dao.FavoriteDao
import com.cinemahub.app.data.local.dao.MovieDao
import com.cinemahub.app.data.local.dao.SeriesDao
import com.cinemahub.app.data.local.dao.StremioAddonDao
import com.cinemahub.app.data.local.dao.WatchHistoryDao
import com.cinemahub.app.domain.model.Favorite
import com.cinemahub.app.domain.model.Movie
import com.cinemahub.app.domain.model.Series
import com.cinemahub.app.domain.model.StremioAddonEntity
import com.cinemahub.app.domain.model.WatchHistory
import com.cinemahub.app.presentation.screens.player.PlaybackPayload
import com.cinemahub.app.presentation.screens.player.PlaybackSessionCache
import com.cinemahub.app.presentation.screens.player.StreamsLaunchPayload
import com.cinemahub.app.presentation.screens.player.StreamsSessionCache
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory

class StremioAddonCleanupTest {

    @Test
    fun `removeAddon purges Room records, session caches, temp cache files, and emits AddonRemovedEvent`() = runBlocking {
        val tempRoot = createTempDirectory("addon_cleanup_test").toFile()
        val removedBase = "https://addon-one.example.com"
        val keptBase = "https://addon-two.example.com"
        val removedManifest = "$removedBase/manifest.json"
        val removedAddonId = "org.example.addonone"

        try {
            val testContext = object : ContextWrapper(null) {
                override fun getCacheDir(): File = tempRoot
            }

            val addonDao = FakeStremioAddonDao(
                mutableListOf(
                    StremioAddonEntity(
                        baseUrl = removedBase,
                        manifestUrl = removedManifest,
                        addonId = removedAddonId,
                        name = "Addon One",
                        version = "1.0.0",
                        description = "Test addon",
                        types = listOf("movie", "tv"),
                        resources = listOf("catalog", "stream")
                    ),
                    StremioAddonEntity(
                        baseUrl = keptBase,
                        manifestUrl = "$keptBase/manifest.json",
                        addonId = "org.example.addontwo",
                        name = "Addon Two",
                        version = "1.0.0",
                        description = "Keep me",
                        types = listOf("movie"),
                        resources = listOf("catalog", "stream")
                    )
                )
            )
            val movieDao = FakeMovieDao(
                mutableListOf(
                    Movie(id = "m1", title = "Removed Movie", type = "movie", sourceAddonUrl = removedBase),
                    Movie(id = "m2", title = "Stream Prefix Movie", type = "movie", videoUrl = "$removedBase/play/2.mp4"),
                    Movie(id = "m3", title = "Kept Movie", type = "movie", sourceAddonUrl = keptBase)
                )
            )
            val seriesDao = FakeSeriesDao(
                mutableListOf(
                    Series(id = "s1", title = "Removed Series", sourceAddonUrl = removedAddonId),
                    Series(id = "s2", title = "Kept Series", sourceAddonUrl = keptBase)
                )
            )
            val favoriteDao = FakeFavoriteDao(
                mutableListOf(
                    Favorite(id = "m1", title = "Removed Fav", posterUrl = "", itemType = "movie", sourceAddonUrl = removedBase),
                    Favorite(id = "m3", title = "Kept Fav", posterUrl = "", itemType = "movie", sourceAddonUrl = keptBase)
                )
            )
            val watchHistoryDao = FakeWatchHistoryDao(
                mutableListOf(
                    WatchHistory(itemId = "m1", title = "Removed History", itemType = "movie", videoUrl = "$removedBase/v.mp4", sourceAddonUrl = removedBase),
                    WatchHistory(itemId = "m3", title = "Kept History", itemType = "movie", videoUrl = "$keptBase/v.mp4", sourceAddonUrl = keptBase)
                )
            )

            val repository = StremioAddonRepository(
                context = testContext,
                addonDao = addonDao,
                api = FakeStremioApiService(),
                movieDao = movieDao,
                seriesDao = seriesDao,
                favoriteDao = favoriteDao,
                watchHistoryDao = watchHistoryDao
            )

            // Seed session caches tied to the removed addon
            val removedStreamUrl = "$removedBase/stream/m1.mp4"
            PlaybackSessionCache.put(PlaybackPayload(streamUrl = removedStreamUrl, addonBaseUrl = removedBase))
            val removedStreamsKey = StreamsSessionCache.put(
                StreamsLaunchPayload(
                    itemId = "m1",
                    itemType = "movie",
                    title = "Removed Movie",
                    posterUrl = "",
                    backdropUrl = "",
                    addonBaseUrl = removedBase
                )
            )
            val keptStreamUrl = "$keptBase/stream/m3.mp4"
            PlaybackSessionCache.put(PlaybackPayload(streamUrl = keptStreamUrl, addonBaseUrl = keptBase))

            // Seed addon-specific temp files and unrelated temp files
            val addonTempDir = File(tempRoot, "addons/${removedAddonId}_cache").apply { mkdirs() }
            val addonTempFile = File(addonTempDir, "catalog.json").apply { writeText("{}") }
            val otherTempFile = File(tempRoot, "addons/org.example.addontwo_cache/catalog.json").apply {
                parentFile?.mkdirs()
                writeText("{}")
            }
            assertTrue(addonTempFile.exists())
            assertTrue(otherTempFile.exists())

            val eventDeferred = async { repository.addonRemovedEvents.first() }
            val emittedEvent = repository.removeAddon(removedBase)
            val receivedEvent = eventDeferred.await()

            assertEquals(removedBase, emittedEvent.baseUrl)
            assertEquals(removedAddonId, emittedEvent.addonId)
            assertEquals(emittedEvent, receivedEvent)

            // Verify addon and all related database rows were purged
            assertNull(addonDao.getAddonByBaseUrl(removedBase))
            assertEquals(1, addonDao.getAllAddons().size)
            assertEquals(listOf("m3"), movieDao.items.map { it.id })
            assertEquals(listOf("s2"), seriesDao.items.map { it.id })
            assertEquals(listOf("m3"), favoriteDao.items.map { it.id })
            assertEquals(listOf("m3"), watchHistoryDao.items.map { it.itemId })

            // Verify session caches & addon temp files purged while unrelated entries stayed intact
            assertNull(PlaybackSessionCache.get(removedStreamUrl))
            assertNull(StreamsSessionCache.get(removedStreamsKey))
            assertEquals(keptBase, PlaybackSessionCache.get(keptStreamUrl)?.addonBaseUrl)
            assertFalse(addonTempDir.exists())
            assertTrue(otherTempFile.exists())

            PlaybackSessionCache.purgeAddon(setOf(keptBase))
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    private class FakeStremioApiService : StremioApiService {
        override suspend fun getManifest(manifestUrl: String): StremioManifest = StremioManifest()
        override suspend fun getStreams(streamUrl: String): StremioStreamResponse = StremioStreamResponse()
        override suspend fun getSubtitles(subtitlesUrl: String): StremioSubtitlesResponse = StremioSubtitlesResponse()
        override suspend fun getCatalog(catalogUrl: String): StremioCatalogResponse = StremioCatalogResponse()
        override suspend fun getMeta(metaUrl: String): StremioMetaResponse = StremioMetaResponse()
    }

    private class FakeStremioAddonDao(initial: List<StremioAddonEntity>) : StremioAddonDao {
        private val state = MutableStateFlow(initial)
        override fun observeAllAddons(): Flow<List<StremioAddonEntity>> = state
        override fun observeEnabledAddons(): Flow<List<StremioAddonEntity>> =
            state.map { list -> list.filter { it.isEnabled } }
        override suspend fun getEnabledAddons(): List<StremioAddonEntity> = state.value.filter { it.isEnabled }
        override suspend fun getAllAddons(): List<StremioAddonEntity> = state.value
        override suspend fun getAddonByBaseUrl(baseUrl: String): StremioAddonEntity? =
            state.value.firstOrNull { it.baseUrl == baseUrl }
        override suspend fun countAddons(): Int = state.value.size
        override suspend fun upsertAddon(addon: StremioAddonEntity) {
            state.value = state.value.filterNot { it.baseUrl == addon.baseUrl } + addon
        }
        override suspend fun upsertAll(addons: List<StremioAddonEntity>) {
            addons.forEach { upsertAddon(it) }
        }
        override suspend fun setAddonEnabled(baseUrl: String, enabled: Boolean) {
            state.value = state.value.map { if (it.baseUrl == baseUrl) it.copy(isEnabled = enabled) else it }
        }
        override suspend fun deleteAddon(baseUrl: String) {
            state.value = state.value.filterNot { it.baseUrl == baseUrl }
        }
    }

    private class FakeMovieDao(val items: MutableList<Movie>) : MovieDao {
        private val state = MutableStateFlow(items.toList())
        override fun getAllMovies(): Flow<List<Movie>> = state
        override fun getMovie(movieId: String, itemType: String): Flow<Movie?> =
            state.map { list -> list.firstOrNull { it.id == movieId && it.type == itemType } }
        override suspend fun insertMovie(movie: Movie) {
            items.removeAll { it.id == movie.id && it.type == movie.type }
            items.add(movie)
            state.value = items.toList()
        }
        override suspend fun updateMovie(movie: Movie) = insertMovie(movie)
        override fun searchMovies(query: String): Flow<List<Movie>> = state
        override suspend fun deleteByAddon(addonKeys: List<String>, baseUrlPrefix: String) {
            items.removeAll { movie ->
                movie.sourceAddonUrl in addonKeys ||
                    (baseUrlPrefix.isNotEmpty() && movie.videoUrl?.startsWith(baseUrlPrefix) == true)
            }
            state.value = items.toList()
        }
    }

    private class FakeSeriesDao(val items: MutableList<Series>) : SeriesDao {
        private val state = MutableStateFlow(items.toList())
        override fun getAllSeries(): Flow<List<Series>> = state
        override fun getSeries(seriesId: String): Flow<Series?> =
            state.map { list -> list.firstOrNull { it.id == seriesId } }
        override suspend fun insertSeries(series: Series) {
            items.removeAll { it.id == series.id }
            items.add(series)
            state.value = items.toList()
        }
        override fun searchSeries(query: String): Flow<List<Series>> = state
        override suspend fun deleteByAddon(addonKeys: List<String>, baseUrlPrefix: String) {
            items.removeAll { s ->
                s.sourceAddonUrl in addonKeys ||
                    (baseUrlPrefix.isNotEmpty() && s.videoUrl?.startsWith(baseUrlPrefix) == true)
            }
            state.value = items.toList()
        }
    }

    private class FakeFavoriteDao(val items: MutableList<Favorite>) : FavoriteDao {
        private val state = MutableStateFlow(items.toList())
        override suspend fun addFavorite(favorite: Favorite) {
            items.removeAll { it.id == favorite.id && it.itemType == favorite.itemType }
            items.add(favorite)
            state.value = items.toList()
        }
        override suspend fun deleteFavoriteById(favoriteId: String, itemType: String) {
            items.removeAll { it.id == favoriteId && it.itemType == itemType }
            state.value = items.toList()
        }
        override fun isFavorite(itemId: String, itemType: String): Flow<Boolean> =
            state.map { list -> list.any { it.id == itemId && it.itemType == itemType } }
        override fun getFavorites(): Flow<List<Favorite>> = state
        override suspend fun deleteByAddonKeys(addonKeys: List<String>) {
            items.removeAll { it.sourceAddonUrl in addonKeys }
            state.value = items.toList()
        }
        override suspend fun deleteChannelsByIds(channelIds: List<String>) {
            val tvTypes = setOf("tv", "channel", "channels", "live", "iptv")
            items.removeAll { it.itemType in tvTypes && it.id in channelIds }
            state.value = items.toList()
        }
    }

    private class FakeWatchHistoryDao(val items: MutableList<WatchHistory>) : WatchHistoryDao {
        private val state = MutableStateFlow(items.toList())
        override fun getWatchHistory(): Flow<List<WatchHistory>> = state
        override suspend fun addHistory(item: WatchHistory) {
            items.removeAll { it.itemId == item.itemId && it.itemType == item.itemType }
            items.add(item)
            state.value = items.toList()
        }
        override suspend fun clearHistory() {
            items.clear()
            state.value = emptyList()
        }
        override fun getHistoryByItem(itemId: String, itemType: String): Flow<WatchHistory?> =
            state.map { list -> list.firstOrNull { it.itemId == itemId && it.itemType == itemType } }
        override suspend fun getHistoryByItemOnce(itemId: String, itemType: String): WatchHistory? =
            items.firstOrNull { it.itemId == itemId && it.itemType == itemType }
        override suspend fun deleteByAddon(addonKeys: List<String>, baseUrlPrefix: String) {
            items.removeAll { h ->
                h.sourceAddonUrl in addonKeys ||
                    (baseUrlPrefix.isNotEmpty() && h.videoUrl.startsWith(baseUrlPrefix))
            }
            state.value = items.toList()
        }
        override suspend fun deleteChannelsByIds(channelIds: List<String>) {
            val tvTypes = setOf("tv", "channel", "channels", "live", "iptv")
            items.removeAll { it.itemType in tvTypes && it.itemId in channelIds }
            state.value = items.toList()
        }
    }
}
