package com.cinemahub.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.cinemahub.app.domain.model.StremioAddonEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StremioAddonDao {
    @Query("SELECT * FROM stremio_addons ORDER BY addedAt ASC")
    fun observeAllAddons(): Flow<List<StremioAddonEntity>>

    @Query("SELECT * FROM stremio_addons WHERE isEnabled = 1 ORDER BY addedAt ASC")
    fun observeEnabledAddons(): Flow<List<StremioAddonEntity>>

    @Query("SELECT * FROM stremio_addons WHERE isEnabled = 1 ORDER BY addedAt ASC")
    suspend fun getEnabledAddons(): List<StremioAddonEntity>

    @Query("SELECT * FROM stremio_addons ORDER BY addedAt ASC")
    suspend fun getAllAddons(): List<StremioAddonEntity>

    @Query("SELECT * FROM stremio_addons WHERE baseUrl = :baseUrl LIMIT 1")
    suspend fun getAddonByBaseUrl(baseUrl: String): StremioAddonEntity?

    @Query("SELECT COUNT(*) FROM stremio_addons")
    suspend fun countAddons(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAddon(addon: StremioAddonEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(addons: List<StremioAddonEntity>)

    @Query("UPDATE stremio_addons SET isEnabled = :enabled WHERE baseUrl = :baseUrl")
    suspend fun setAddonEnabled(baseUrl: String, enabled: Boolean)

    @Query("DELETE FROM stremio_addons WHERE baseUrl = :baseUrl")
    suspend fun deleteAddon(baseUrl: String)
}
