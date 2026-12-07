package com.cinemahub.app.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Catalog metadata from TMDB or a Stremio addon. Stores IMDb ID for Stremio stream resolution. */
@Entity(tableName = "movies")
data class Movie(
    @PrimaryKey val id: String,
    val title: String,
    val type: String = "movie",
    val description: String = "",
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val releaseDate: String = "",
    val rating: Double = 0.0,
    val duration: Int = 0,
    val genre: List<String> = emptyList(),
    val videoUrl: String? = null,
    val imdbId: String? = null,
    val runtimeMinutes: Int = 0,
    val sourceAddonUrl: String? = null
)
