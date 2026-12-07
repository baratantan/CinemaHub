package com.cinemahub.app.data.network.stremio

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

/**
 * Stremio Addon Protocol wire models.
 * Third-party addon payloads may omit fields or vary between primitive/object representations.
 */
data class StremioManifest(
    @SerializedName("id") val id: String? = null,
    @SerializedName("version") val version: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("logo") val logo: String? = null,
    @SerializedName("background") val background: String? = null,
    @SerializedName("resources") val resources: List<JsonElement>? = null,
    @SerializedName("types") val types: List<String>? = null,
    @SerializedName("idPrefixes") val idPrefixes: List<String>? = null,
    @SerializedName("catalogs") val catalogs: List<StremioCatalog>? = null
) {
    fun extractResourceNames(): List<String> = resources.orEmpty().mapNotNull { element ->
        when {
            element.isJsonPrimitive && element.asJsonPrimitive.isString -> element.asString
            element.isJsonObject -> element.asJsonObject.get("name")?.takeIf { it.isJsonPrimitive }?.asString
            else -> null
        }?.takeIf(String::isNotBlank)
    }.distinct()

    fun extractResourceIdPrefixes(resourceName: String): List<String> {
        val prefixes = mutableListOf<String>()
        resources.orEmpty().forEach { element ->
            if (element.isJsonObject) {
                val obj = element.asJsonObject
                val name = obj.get("name")?.takeIf { it.isJsonPrimitive }?.asString
                if (name == resourceName) {
                    obj.get("idPrefixes")?.takeIf { it.isJsonArray }?.asJsonArray?.forEach { prefixEl ->
                        if (prefixEl.isJsonPrimitive) {
                            prefixEl.asString.takeIf(String::isNotBlank)?.let(prefixes::add)
                        }
                    }
                }
            }
        }
        if (prefixes.isNotEmpty()) return prefixes.distinct()
        return idPrefixes.orEmpty().filter(String::isNotBlank).distinct()
    }

    fun extractResourceTypes(resourceName: String): List<String> {
        val resourceTypes = mutableListOf<String>()
        resources.orEmpty().forEach { element ->
            if (element.isJsonObject) {
                val obj = element.asJsonObject
                val name = obj.get("name")?.takeIf { it.isJsonPrimitive }?.asString
                if (name == resourceName) {
                    obj.get("types")?.takeIf { it.isJsonArray }?.asJsonArray?.forEach { typeEl ->
                        if (typeEl.isJsonPrimitive) {
                            typeEl.asString.takeIf(String::isNotBlank)?.let(resourceTypes::add)
                        }
                    }
                }
            }
        }
        if (resourceTypes.isNotEmpty()) return resourceTypes.distinct()
        return types.orEmpty().filter(String::isNotBlank).distinct()
    }
}

data class StremioCatalog(
    @SerializedName("type") val type: String? = null,
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("extra") val extra: List<StremioExtra>? = null,
    @SerializedName("extraSupported") val extraSupported: List<String>? = null,
    @SerializedName("extraRequired") val extraRequired: List<String>? = null
)

data class StremioExtra(
    @SerializedName("name") val name: String? = null,
    @SerializedName("isRequired") val isRequired: Boolean? = null,
    @SerializedName("options") val options: List<JsonElement>? = null
)

data class StremioCatalogResponse(
    @SerializedName("metas") val metas: List<StremioMeta>? = null
)

data class StremioMetaResponse(
    @SerializedName("meta") val meta: StremioMeta? = null
)

data class StremioMeta(
    @SerializedName("id") val id: String? = null,
    @SerializedName("imdb_id") val imdbId: String? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("poster") val poster: String? = null,
    @SerializedName("logo") val logo: String? = null,
    @SerializedName("background") val background: String? = null,
    @SerializedName("posterShape") val posterShape: String? = null,
    @SerializedName("released") val released: String? = null,
    @SerializedName("releaseInfo") val releaseInfo: String? = null,
    @SerializedName("runtime") val runtime: String? = null,
    @SerializedName("year") val year: JsonElement? = null,
    @SerializedName("imdbRating") val imdbRating: JsonElement? = null,
    @SerializedName("genres") val genres: List<JsonElement>? = null,
    @SerializedName("videos") val videos: List<StremioMetaVideo>? = null,
    @SerializedName("streams") val streams: List<StremioStream>? = null
)

data class StremioMetaVideo(
    @SerializedName("id") val id: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("season") val season: Int? = null,
    @SerializedName("episode") val episode: Int? = null,
    @SerializedName("overview") val overview: String? = null,
    @SerializedName("thumbnail") val thumbnail: String? = null,
    @SerializedName("released") val released: String? = null
)

data class StremioStreamResponse(
    @SerializedName("streams") val streams: List<StremioStream>? = null
)

data class StremioStream(
    @SerializedName("url") val url: String? = null,
    @SerializedName("externalUrl") val externalUrl: String? = null,
    @SerializedName("ytId") val ytId: String? = null,
    @SerializedName("infoHash") val infoHash: String? = null,
    @SerializedName("fileIdx") val fileIdx: Int? = null,
    @SerializedName("sources") val sources: List<String>? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("subtitles") val subtitles: List<StremioSubtitle>? = null,
    @SerializedName("behaviorHints") val behaviorHints: StremioStreamBehaviorHints? = null
)

data class StremioStreamBehaviorHints(
    @SerializedName("notWebReady") val notWebReady: Boolean? = null,
    @SerializedName("bingeGroup") val bingeGroup: String? = null,
    @SerializedName("filename") val filename: String? = null,
    @SerializedName("videoSize") val videoSize: Long? = null,
    @SerializedName("proxyHeaders") val proxyHeaders: StremioProxyHeaders? = null
)

data class StremioProxyHeaders(
    @SerializedName("request") val request: Map<String, String>? = null,
    @SerializedName("response") val response: Map<String, String>? = null
)

data class StremioSubtitlesResponse(
    @SerializedName("subtitles") val subtitles: List<StremioSubtitle>? = null
)

data class StremioSubtitle(
    @SerializedName("id") val id: String? = null,
    @SerializedName("url") val url: String? = null,
    @SerializedName("lang") val lang: String? = null,
    @SerializedName("subEncoding") val subEncoding: String? = null,
    val addonName: String? = null
)

/** Normalized stream entry ready for UI presentation and ExoPlayer/external playback. */
data class AddonStream(
    val id: String,
    val addonName: String,
    val addonBaseUrl: String,
    val title: String,
    val description: String,
    val url: String?,
    val magnetUri: String?,
    val infoHash: String?,
    val fileIdx: Int?,
    val quality: String,
    val fileSize: String?,
    val isDirectPlayable: Boolean,
    val isTorrent: Boolean,
    val subtitles: List<StremioSubtitle> = emptyList(),
    val requestHeaders: Map<String, String> = emptyMap()
) {
    val canStreamInApp: Boolean
        get() = isDirectPlayable || !magnetUri.isNullOrBlank()
}

data class StreamFetchResult(
    val streams: List<AddonStream>,
    val subtitles: List<StremioSubtitle>,
    val queriedStreamAddons: Int,
    val errors: List<String> = emptyList()
)

/** Live TV / IPTV channel discovered from a Stremio addon catalog (type = tv or custom catalog). */
data class LiveChannel(
    val id: String,
    val name: String,
    val logoUrl: String,
    val backdropUrl: String = "",
    val description: String = "",
    val addonName: String,
    val addonBaseUrl: String,
    val catalogId: String,
    val catalogName: String = "",
    val catalogType: String = "tv",
    val genres: List<String> = emptyList(),
    val inlineStreams: List<AddonStream> = emptyList()
)

data class LiveCatalogFetchResult(
    val channels: List<LiveChannel> = emptyList(),
    val genres: List<String> = emptyList(),
    val supportsSearch: Boolean = false,
    val hasTvAddons: Boolean = false,
    val errors: List<String> = emptyList()
)
