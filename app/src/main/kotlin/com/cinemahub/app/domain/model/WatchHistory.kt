package com.cinemahub.app.domain.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "watch_history", indices = [Index(value = ["itemId", "itemType"], unique = true)])
data class WatchHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val itemId: String,
    val itemType: String,
    val title: String,
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val episodeLabel: String = "",
    val lastWatchedAt: Long = System.currentTimeMillis(),
    val progressInSeconds: Int = 0,
    val durationInSeconds: Int = 0,
    val videoUrl: String = "",
    val sourceAddonUrl: String? = null
)
