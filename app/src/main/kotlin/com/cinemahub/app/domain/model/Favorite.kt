package com.cinemahub.app.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorites", primaryKeys = ["id", "itemType"])
data class Favorite(
    val id: String,
    val title: String,
    val posterUrl: String = "",
    val itemType: String = "movie",
    val addedAt: Long = System.currentTimeMillis(),
    val sourceAddonUrl: String? = null
)
