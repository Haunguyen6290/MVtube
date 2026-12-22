package com.mvtube.car.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.mvtube.car.data.model.ChannelSummary
import com.mvtube.car.data.model.VideoItem

@Entity(tableName = "watch_history")
data class HistoryEntity(
    @PrimaryKey val videoId: String,
    val url: String,
    val title: String,
    val uploaderName: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val playedAtMillis: Long
) {
    fun toVideoItem() = VideoItem(
        id = videoId,
        url = url,
        title = title,
        uploaderName = uploaderName,
        thumbnailUrl = thumbnailUrl,
        durationSeconds = durationSeconds
    )
}

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val videoId: String,
    val url: String,
    val title: String,
    val uploaderName: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val savedAtMillis: Long
) {
    fun toVideoItem() = VideoItem(
        id = videoId,
        url = url,
        title = title,
        uploaderName = uploaderName,
        thumbnailUrl = thumbnailUrl,
        durationSeconds = durationSeconds
    )
}

@Entity(tableName = "favorite_channels")
data class FavoriteChannelEntity(
    @PrimaryKey val channelUrl: String,
    val name: String,
    val avatarUrl: String,
    val subscriberCount: Long,
    val savedAtMillis: Long
) {
    fun toChannelSummary() = ChannelSummary(
        url = channelUrl,
        name = name,
        avatarUrl = avatarUrl,
        subscriberCount = subscriberCount
    )
}
