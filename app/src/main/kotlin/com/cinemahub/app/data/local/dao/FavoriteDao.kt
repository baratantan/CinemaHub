package com.cinemahub.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.cinemahub.app.domain.model.Favorite
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun addFavorite(favorite: Favorite)
    @Query("DELETE FROM favorites WHERE id = :favoriteId AND itemType = :itemType") suspend fun deleteFavoriteById(favoriteId: String, itemType: String)
    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE id = :itemId AND itemType = :itemType)") fun isFavorite(itemId: String, itemType: String): Flow<Boolean>
    @Query("SELECT * FROM favorites ORDER BY addedAt DESC") fun getFavorites(): Flow<List<Favorite>>
    @Query("DELETE FROM favorites WHERE sourceAddonUrl IN (:addonKeys)")
    suspend fun deleteByAddonKeys(addonKeys: List<String>)
    @Query("DELETE FROM favorites WHERE itemType IN ('tv', 'channel', 'channels', 'live', 'iptv') AND id IN (:channelIds)")
    suspend fun deleteChannelsByIds(channelIds: List<String>)
}
