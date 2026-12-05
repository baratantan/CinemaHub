package com.cinemahub.app.data.network.stremio

import android.content.Context
import android.net.Uri
import android.util.Log
import com.cinemahub.app.data.preferences.CinemaHubPreferences
import com.cinemahub.app.domain.model.Movie
import com.google.gson.JsonArray
import com.google.gson.JsonElement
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

/** A diagnostic includes all attempted addon endpoints so failures are actionable in the UI. */
class StremioDiagnosticException(message: String) : Exception(message)

/** Loads catalogs, metadata, and streams from the configured Stremio addons. */
@Singleton
class StremioAddonRepository @Inject constructor(@ApplicationContext private val context: Context) {
    private val client = HttpClient(Android) {
        install(HttpTimeout) {
            connectTimeoutMillis = 12_000
            requestTimeoutMillis = 25_000
            socketTimeoutMillis = 15_000
        }
    }

    suspend fun fetchHomeCatalogs(): List<Movie> {
        val results = mutableListOf<Movie>()
        val attempted = mutableListOf<String>()
        val errors = mutableListOf<String>()
        val bases = addonBases()
        for (base in bases) {
            val manifestUrl = "$base/manifest.json"
            attempted += manifestUrl
            val manifest = attempt(manifestUrl, errors) { parseManifest(json(manifestUrl)) } ?: continue
            for (catalog in manifest.catalogs.orEmpty()) {
                val type = catalog.type.nonBlankOrEmpty()
                val id = catalog.id.nonBlankOrEmpty()
                if (type.isEmpty() || id.isEmpty()) continue
                val url = "$base/catalog/${segment(type)}/${segment(id)}.json"
                attempted += url
                val rows = attempt(url, errors) { json(url).array("metas") } ?: continue
                rows.forEach { row -> row.asSafeObject()?.toMovie(type)?.let(results::add) }
            }
        }
        val distinct = results.distinctBy { "${it.type}:${it.id}" }
        if (distinct.isEmpty()) throw diagnostic("No catalog items were returned.", attempted, errors, bases)
        return distinct
    }

    suspend fun search(query: String): List<Movie> {
        val results = mutableListOf<Movie>()
        val attempted = mutableListOf<String>()
        val errors = mutableListOf<String>()
        val bases = addonBases()
        for (base in bases) {
            val manifestUrl = "$base/manifest.json"
            attempted += manifestUrl
            val manifest = attempt(manifestUrl, errors) { parseManifest(json(manifestUrl)) } ?: continue
            for (catalog in manifest.catalogs.orEmpty()) {
                val id = catalog.id.nonBlankOrEmpty()
                val type = catalog.type.nonBlankOrEmpty()
                if (id.isEmpty() || type.isEmpty()) continue
                val supportsSearch = catalog.extra?.any { it.name == "search" } ?: true
                if (!supportsSearch) continue
                val url = "$base/catalog/${segment(type)}/${segment(id)}/search=${Uri.encode(query)}.json"
                attempted += url
                val rows = attempt(url, errors) { json(url).array("metas") } ?: continue
                rows.forEach { row -> row.asSafeObject()?.toMovie(type)?.let(results::add) }
            }
        }
        val distinct = results.distinctBy { "${it.type}:${it.id}" }
        if (distinct.isEmpty()) throw diagnostic("Search returned no items for ‘$query’.", attempted, errors, bases)
        return distinct
    }

    suspend fun getMeta(id: String, type: String): Movie? {
        requireValidId(id)
        requireValidType(type)
        val bases = addonBases()
        val attempted = mutableListOf<String>()
        val errors = mutableListOf<String>()
        for (base in bases) {
            val url = "$base/meta/${segment(type)}/${segment(id)}.json"
            attempted += url
            val meta = attempt(url, errors) { json(url).get("meta")?.asSafeObject()?.toMovie(type) }
            if (meta != null) return meta
        }
        if (errors.isNotEmpty()) throw diagnostic("No addon returned metadata for $type:$id.", attempted, errors, bases)
        return null
    }

    /** Query only addons whose manifest advertises the stream resource for this content type and ID. */
    suspend fun getStreams(id: String, type: String): List<AddonStream> {
        requireValidId(id)
        requireValidType(type)
        val streams = mutableListOf<AddonStream>()
        val bases = addonBases()
        val attempted = mutableListOf<String>()
        val errors = mutableListOf<String>()
        for (base in bases) {
            val manifestUrl = "$base/manifest.json"
            attempted += manifestUrl
            val manifest = attempt(manifestUrl, errors) { parseManifest(json(manifestUrl)) } ?: continue
            if (!manifest.supports("stream", type, id)) continue

            val url = "$base/stream/${segment(type)}/${segment(id)}.json"
            attempted += url
            Log.d(TAG, "Stremio stream request: $url")
            val rows = attempt(url, errors) { json(url).array("streams") } ?: continue
            rows.forEach { item ->
                val obj = item.asSafeObject() ?: return@forEach
                val streamUrl = obj.string("url").ifBlank { obj.string("ytUrl") }
                if (isSafeHttpUrl(streamUrl)) {
                    Log.d(TAG, "Stremio stream URL: $streamUrl")
                    streams += AddonStream(
                        url = streamUrl,
                        name = obj.string("name").ifBlank { obj.string("title") }.ifBlank { base },
                        description = obj.string("description"),
                        addonName = base
                    )
                }
            }
        }
        val distinct = streams.distinctBy(AddonStream::url)
        if (distinct.isEmpty()) throw diagnostic("No streams were returned for $type:$id.", attempted, errors, bases)
        return distinct
    }

    private suspend fun <T> attempt(url: String, errors: MutableList<String>, block: suspend () -> T): T? = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        errors += "$url: ${error.message ?: error::class.java.simpleName}"
        null
    }

    private fun diagnostic(reason: String, attempted: List<String>, errors: List<String>, bases: List<String>) =
        StremioDiagnosticException(buildString {
            append(reason)
            append("\nAddon URLs queried: ")
            append(if (attempted.isEmpty()) bases.ifEmpty { listOf("<none configured>") }.joinToString() else attempted.joinToString())
            if (errors.isNotEmpty()) {
                append("\nErrors: ")
                append(errors.joinToString(" | "))
            } else {
                append("\nNo request error was reported; the addon response contained no usable items.")
            }
        })

    private suspend fun addonBases(): List<String> =
        CinemaHubPreferences.observeAddonUrls(context).first().mapNotNull(::normalizeBase).distinct()

    private suspend fun json(url: String): JsonObject {
        val response = client.get(url)
        check(response.status.value in 200..299) { "HTTP ${response.status.value}" }
        val parsed = JsonParser.parseString(response.bodyAsText())
        return parsed.asSafeObject() ?: error("Expected a JSON object")
    }

    private fun parseManifest(root: JsonObject): StremioManifest {
        val resources = root.get("resources")?.takeIf { it.isJsonArray }?.asJsonArray?.toList().orEmpty()
        val types = root.get("types")?.takeIf { it.isJsonArray }?.asJsonArray?.mapNotNull { it.safeString().takeIf(String::isNotBlank) }.orEmpty()
        val idPrefixes = root.get("idPrefixes")?.takeIf { it.isJsonArray }?.asJsonArray?.mapNotNull { it.safeString().takeIf(String::isNotBlank) }.orEmpty()
        val catalogs = root.get("catalogs")?.takeIf { it.isJsonArray }?.asJsonArray
            ?.mapNotNull { element -> element.asSafeObject()?.let { catalog ->
                StremioCatalog(
                    type = catalog.string("type").ifBlank { null },
                    id = catalog.string("id").ifBlank { null },
                    name = catalog.string("name").ifBlank { null },
                    extra = catalog.get("extra")?.takeIf { it.isJsonArray }?.asJsonArray?.mapNotNull { extra ->
                        extra.asSafeObject()?.let { StremioExtra(name = it.string("name").ifBlank { null }) }
                    }
                )
            } }.orEmpty()
        return StremioManifest(resources = resources, types = types, idPrefixes = idPrefixes, catalogs = catalogs)
    }

    private fun StremioManifest.supports(resource: String, type: String, id: String): Boolean {
        val resourceNames = resources.orEmpty().mapNotNull { value ->
            when {
                value.isJsonPrimitive -> value.safeString()
                value.isJsonObject -> value.asJsonObject.string("name")
                else -> ""
            }
        }
        if (resourceNames.none { it == resource }) return false
        if (!types.isNullOrEmpty() && type !in types) return false
        if (!idPrefixes.isNullOrEmpty() && idPrefixes.none(id::startsWith)) return false
        return true
    }

    private fun JsonObject.string(key: String): String = get(key).safeString()
    private fun JsonElement?.safeString(): String = try {
        if (this == null || isJsonNull || !isJsonPrimitive) "" else asString
    } catch (_: Exception) { "" }
    private fun JsonObject.array(key: String): JsonArray = get(key)?.takeIf { it.isJsonArray }?.asJsonArray ?: JsonArray()
    private fun JsonElement.asSafeObject(): JsonObject? = try { takeIf { it.isJsonObject }?.asJsonObject } catch (_: Exception) { null }

    private fun JsonObject.toMovie(defaultType: String): Movie? {
        val id = string("id").takeIf(String::isNotBlank) ?: return null
        val title = string("name").ifBlank { string("title") }.takeIf(String::isNotBlank) ?: return null
        val genres = get("genres")?.takeIf { it.isJsonArray }?.asJsonArray
            ?.mapNotNull { it.safeString().takeIf(String::isNotBlank) }.orEmpty()
        val videos = get("videos")?.takeIf { it.isJsonArray }?.asJsonArray
        val release = string("released").ifBlank { string("releaseInfo") }.ifBlank { get("year").safeString() }
        val rating = get("imdbRating").safeString().toDoubleOrNull() ?: 0.0
        return Movie(
            id = id,
            title = title,
            type = string("type").ifBlank { defaultType },
            description = string("description"),
            posterUrl = string("poster"),
            backdropUrl = string("background"),
            releaseDate = release,
            rating = rating,
            genre = genres,
            duration = videos?.size() ?: 0
        )
    }

    private fun normalizeBase(raw: String): String? {
        val addonUrl = raw.trim()
        val baseUrl = addonUrl.removeSuffix("/manifest.json").trimEnd('/')
        val uri = runCatching { Uri.parse(baseUrl) }.getOrNull() ?: return null
        if ((uri.scheme != "https" && uri.scheme != "http") || uri.host.isNullOrBlank() || uri.userInfo != null) return null
        return uri.buildUpon().fragment(null).query(null).build().toString().trimEnd('/')
    }

    private fun isSafeHttpUrl(raw: String): Boolean {
        val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: return false
        return (uri.scheme == "https" || uri.scheme == "http") && !uri.host.isNullOrBlank() && uri.userInfo == null
    }

    private fun requireValidId(id: String) {
        require(id.isNotBlank() && id.length <= 256 && id.none(Char::isISOControl)) { "Invalid Stremio item ID" }
    }

    private fun requireValidType(type: String) {
        require(type.isNotBlank() && type.length <= 64 && type.none(Char::isISOControl)) { "Invalid Stremio content type" }
    }

    private fun segment(value: String) = Uri.encode(value)
    private fun String?.nonBlankOrEmpty() = this?.takeIf(String::isNotBlank).orEmpty()

    private companion object {
        const val TAG = "StremioAddonRepository"
    }
}

data class StremioManifest(
    val resources: List<JsonElement>? = null,
    val types: List<String>? = null,
    val idPrefixes: List<String>? = null,
    val catalogs: List<StremioCatalog>? = null
)

data class StremioCatalog(
    val type: String? = null,
    val id: String? = null,
    val name: String? = null,
    val extra: List<StremioExtra>? = null
)

data class StremioExtra(val name: String? = null)

data class AddonStream(val url: String, val name: String, val description: String, val addonName: String)
