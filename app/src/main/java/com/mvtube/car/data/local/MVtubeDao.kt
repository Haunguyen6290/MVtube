package com.mvtube.car.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MVtubeDao {
    @Query("SELECT * FROM watch_history ORDER BY playedAtMillis DESC LIMIT 100")
    fun observeHistory(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM watch_history ORDER BY playedAtMillis DESC LIMIT :limit")
    suspend fun getRecentHistory(limit: Int = 10): List<HistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(entity: HistoryEntity)

    @Query("DELETE FROM watch_history")
    suspend fun clearHistory()

    @Query("SELECT * FROM favorites ORDER BY savedAtMillis DESC")
    fun observeFavorites(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE videoId = :videoId)")
    fun observeIsFavorite(videoId: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE videoId = :videoId)")
    suspend fun isFavorite(videoId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE videoId = :videoId")
    suspend fun removeFavorite(videoId: String)

    // Favorite Channels
    @Query("SELECT * FROM favorite_channels ORDER BY savedAtMillis DESC")
    fun observeFavoriteChannels(): Flow<List<FavoriteChannelEntity>>

    @Query("SELECT * FROM favorite_channels ORDER BY savedAtMillis DESC LIMIT :limit")
    suspend fun getFavoriteChannelsList(limit: Int = 10): List<FavoriteChannelEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_channels WHERE channelUrl = :channelUrl)")
    suspend fun isFavoriteChannel(channelUrl: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavoriteChannel(entity: FavoriteChannelEntity)

    @Query("DELETE FROM favorite_channels WHERE channelUrl = :channelUrl")
    suspend fun removeFavoriteChannel(channelUrl: String)
}
