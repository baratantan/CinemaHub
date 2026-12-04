package com.cinemahub.app.data.network.stremio

import android.content.Context
import android.net.Uri
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.domain.model.Movie
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** Stremio JSON-RPC-style HTTP addon client. Catalog, metadata and streams are sourced only from installed addons. */
@Singleton
class StremioAddonRepository @Inject constructor(@ApplicationContext private val context: Context) {
    private val gson = Gson()
    private val client = HttpClient(Android) { install(HttpTimeout) { connectTimeoutMillis = 12_000; requestTimeoutMillis = 25_000; socketTimeoutMillis = 15_000 } }

    suspend fun fetchHomeCatalogs(): List<Movie> {
        val results = mutableListOf<Movie>()
        val errors = mutableListOf<String>()
        var catalogRequests = 0
        var successfulCatalogRequests = 0

        addonBases().forEach { base ->
            try {
                val manifest = json("$base/manifest.json").getAsJsonObject("manifest")
                val catalogs = manifest?.getAsJsonArray("catalogs") ?: return@forEach
                catalogs.forEach { element ->
                    val catalog = element.asJsonObject
                    val type = catalog.string("type").ifBlank { "movie" }
                    val id = catalog.string("id")
                    if (id.isNotBlank()) {
                        catalogRequests++
                        try {
                            // Stremio catalog resources use /catalog/{type}/{id}.json.
                            val rows = json("$base/catalog/${segment(type)}/${segment(id)}.json").array("metas")
                            successfulCatalogRequests++
                            rows.forEach { row -> row.asJsonObject.toMovie(type)?.let(results::add) }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            errors += "$base catalog '$id': ${error.message ?: "request failed"}"
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errors += "$base manifest: ${error.message ?: "request failed"}"
            }
        }

        if (successfulCatalogRequests == 0 && errors.isNotEmpty()) {
            throw IllegalStateException("Unable to load Stremio catalogs: ${errors.joinToString("; ")}")
        }
        if (catalogRequests > 0 && successfulCatalogRequests == 0) {
            throw IllegalStateException("No configured Stremio catalog could be loaded.")
        }
        return results.distinctBy { "${it.type}:${it.id}" }
    }

    suspend fun search(query: String): List<Movie> {
        val results = mutableListOf<Movie>()
        addonBases().forEach { base -> runCatching {
            val manifest = json("$base/manifest.json").getAsJsonObject("manifest")
            manifest?.getAsJsonArray("catalogs")?.forEach { element ->
                val catalog = element.asJsonObject
                val type = catalog.string("type").ifBlank { "movie" }
                val id = catalog.string("id")
                if (id.isNotBlank()) {
                    val extra = catalog.getAsJsonArray("extra")?.any { it.asJsonObject.string("name") == "search" } ?: true
                    if (extra) json("$base/catalog/${segment(type)}/${segment(id)}/${queryParameter(query)}.json")
                        .array("metas").forEach { it.asJsonObject.toMovie(type)?.let(results::add) }
                }
            }
        } }
        return results.distinctBy { "${it.type}:${it.id}" }
    }

    suspend fun getMeta(id: String, type: String): Movie? {
        requireValidId(id)
        addonBases().forEach { base -> runCatching {
            json("$base/meta/${segment(type)}/${segment(id)}.json").getAsJsonObject("meta")?.toMovie(type)
        }.getOrNull()?.let { return it } }
        return null
    }

    suspend fun getStreams(id: String, type: String): List<AddonStream> {
        requireValidId(id)
        val streams = mutableListOf<AddonStream>()
        addonBases().forEach { base -> runCatching {
            json("$base/stream/${segment(type)}/${segment(id)}.json").array("streams").forEach { item ->
                val obj = item.asJsonObject
                val url = obj.string("url")
                if (isSafeHttpUrl(url)) streams += AddonStream(
                    url = url,
                    name = obj.string("name").ifBlank { obj.string("title") }.ifBlank { base },
                    description = obj.string("description"),
                    addonName = base
                )
            }
        } }
        return streams.distinctBy(AddonStream::url)
    }

    private suspend fun addonBases(): List<String> = CinemaHubPreferences.observeAddonUrls(context).first().mapNotNull(::normalizeBase)
    private suspend fun json(url: String): JsonObject {
        val response = client.get(url)
        check(response.status.value in 200..299) { "Addon request failed (${response.status.value})" }
        return JsonParser.parseString(response.bodyAsText()).asJsonObject
    }
    private fun JsonObject.string(key: String): String = get(key)?.takeUnless { it.isJsonNull }?.asString.orEmpty()
    private fun JsonObject.array(key: String) = getAsJsonArray(key) ?: com.google.gson.JsonArray()
    private fun JsonObject.toMovie(defaultType: String): Movie? {
        val id = string("id").takeIf(String::isNotBlank) ?: return null
        val title = string("name").ifBlank { string("title") }.takeIf(String::isNotBlank) ?: return null
        val videos = getAsJsonArray("videos")
        return Movie(
            id = id, title = title, type = string("type").ifBlank { defaultType },
            description = string("description"), posterUrl = string("poster"), backdropUrl = string("背景").ifBlank { string("background") },
            releaseDate = string("released").ifBlank { string("releaseInfo") },
            rating = string("imdbRating").toDoubleOrNull() ?: 0.0,
            genre = getAsJsonArray("genres")?.mapNotNull { runCatching { it.asString }.getOrNull() }.orEmpty(),
            duration = videos?.size() ?: 0
        )
    }
    private fun normalizeBase(raw: String): String? {
        val uri = runCatching { Uri.parse(raw.trim()) }.getOrNull() ?: return null
        if ((uri.scheme != "https" && uri.scheme != "http") || uri.host.isNullOrBlank() || uri.userInfo != null) return null
        return uri.buildUpon().fragment(null).query(null).path(uri.path?.trimEnd('/').orEmpty()).build().toString().trimEnd('/')
    }
    private fun isSafeHttpUrl(raw: String): Boolean {
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return false
        return (uri.scheme == "https" || uri.scheme == "http") && !uri.host.isNullOrBlank() && uri.userInfo == null
    }
    private fun requireValidId(id: String) { require(id.isNotBlank() && id.length <= 256 && id.none(Char::isISOControl)) { "Invalid Stremio item ID" } }
    private fun segment(value: String) = Uri.encode(value)
    private fun queryParameter(value: String) = "search=${Uri.encode(value)}"
}

data class AddonStream(val url: String, val name: String, val description: String, val addonName: String)
