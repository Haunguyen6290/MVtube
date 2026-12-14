package com.mvtube.car.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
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
