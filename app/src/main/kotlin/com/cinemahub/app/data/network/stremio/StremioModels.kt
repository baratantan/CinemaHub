package com.cinemahub.app.data.network.stremio

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

/** Nullable wire models: addon manifests are third-party input and may omit or mistype fields. */
data class StremioManifest(
    @SerializedName("id") val id: String? = null,
    @SerializedName("version") val version: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("resources") val resources: List<JsonElement>? = null,
    @SerializedName("types") val types: List<JsonElement>? = null,
    @SerializedName("idPrefixes") val idPrefixes: List<JsonElement>? = null,
    @SerializedName("catalogs") val catalogs: List<StremioCatalog>? = null
)

data class StremioCatalog(
    @SerializedName("type") val type: String? = null,
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("extra") val extra: List<StremioExtra>? = null
)

data class StremioExtra(
    @SerializedName("name") val name: String? = null,
    @SerializedName("isRequired") val isRequired: Boolean? = null,
    @SerializedName("options") val options: List<JsonElement>? = null
)

data class StremioMeta(
    @SerializedName("id") val id: String? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("poster") val poster: String? = null,
    @SerializedName("background") val background: String? = null,
    @SerializedName("released") val released: String? = null,
    @SerializedName("releaseInfo") val releaseInfo: String? = null,
    @SerializedName("year") val year: JsonElement? = null,
    @SerializedName("imdbRating") val imdbRating: JsonElement? = null,
    @SerializedName("genres") val genres: List<JsonElement>? = null,
    @SerializedName("videos") val videos: List<JsonElement>? = null
)

data class StremioStream(
    @SerializedName("url") val url: String? = null,
    @SerializedName(" ytUrl") val ytUrl: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null
)
