package com.cinemahub.app.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stremio_addons")
data class StremioAddonEntity(
    @PrimaryKey val baseUrl: String,
    val manifestUrl: String,
    val addonId: String,
    val name: String,
    val version: String = "1.0.0",
    val description: String = "",
    val logoUrl: String? = null,
    val types: List<String> = emptyList(),
    val resources: List<String> = emptyList(),
    val idPrefixes: List<String> = emptyList(),
    val isEnabled: Boolean = true,
    val addedAt: Long = System.currentTimeMillis()
)
