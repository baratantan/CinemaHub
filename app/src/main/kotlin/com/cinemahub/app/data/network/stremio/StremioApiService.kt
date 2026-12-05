package com.cinemahub.app.data.network.stremio

import android.net.Uri
import retrofit2.http.GET
import retrofit2.http.Url

/** Dynamic Retrofit client for querying any Stremio addon protocol endpoint. */
interface StremioApiService {
    @GET
    suspend fun getManifest(@Url manifestUrl: String): StremioManifest

    @GET
    suspend fun getStreams(@Url streamUrl: String): StremioStreamResponse

    @GET
    suspend fun getSubtitles(@Url subtitlesUrl: String): StremioSubtitlesResponse

    @GET
    suspend fun getCatalog(@Url catalogUrl: String): StremioCatalogResponse

    @GET
    suspend fun getMeta(@Url metaUrl: String): StremioMetaResponse

    companion object {
        fun buildCatalogUrl(
            baseUrl: String,
            type: String,
            id: String,
            genre: String? = null,
            searchQuery: String? = null
        ): String {
            val cleanBase = baseUrl.trimEnd('/')
            val encodedType = Uri.encode(type)
            val encodedId = Uri.encode(id)
            val extras = buildList {
                searchQuery?.trim()?.takeIf(String::isNotBlank)?.let {
                    add("search=${Uri.encode(it)}")
                }
                genre?.trim()?.takeIf(String::isNotBlank)?.let {
                    add("genre=${Uri.encode(it)}")
                }
            }
            return if (extras.isEmpty()) {
                "$cleanBase/catalog/$encodedType/$encodedId.json"
            } else {
                "$cleanBase/catalog/$encodedType/$encodedId/${extras.joinToString("&")}.json"
            }
        }

        fun buildStreamUrl(
            baseUrl: String,
            type: String,
            itemId: String
        ): String {
            val cleanBase = baseUrl.trimEnd('/')
            return "$cleanBase/stream/${Uri.encode(type)}/${Uri.encode(itemId)}.json"
        }
    }
}
