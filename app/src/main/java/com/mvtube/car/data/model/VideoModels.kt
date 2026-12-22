package com.mvtube.car.data.model

import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler

enum class CarCategory(val label: String, val searchQuery: String?) {
    FOR_YOU("Đề xuất", null),
    NHAC_TRE("Nhạc trẻ", "MV nhạc trẻ việt nam hay nhất hiện nay"),
    BOLERO("Bolero", "nhạc vàng bolero trữ tình chọn lọc"),
    REMIX("Remix lái xe", "nhạc remix nonstop lái xe cực hay"),
    THIEU_NHI("Thiếu nhi", "hoạt hình thiếu nhi babybus wolfoo nhạc thiếu nhi"),
    PODCAST("Podcast / Sách nói", "podcast sách nói phát triển bản thân nghe khi lái xe"),
    LOFI("Lofi / Chill", "nhạc lofi chill lái xe thư giãn"),
    TIN_TUC("Tin tức", "tin tức thời sự vtv hôm nay")
}

data class VideoItem(
    val id: String,
    val url: String,
    val title: String,
    val uploaderName: String,
    val uploaderUrl: String = "",
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val viewCount: Long = -1L,
    val isLive: Boolean = false
)

data class ChannelSummary(
    val url: String,
    val name: String,
    val avatarUrl: String = "",
    val subscriberCount: Long = -1L
)

data class ChannelDetails(
    val summary: ChannelSummary,
    val videos: List<VideoItem>,
    val videosTabHandler: ListLinkHandler? = null,
    val nextPage: Page? = null
)

data class QualityOption(
    val label: String,
    val height: Int,
    val videoUrl: String,
    val isVideoOnly: Boolean
)

data class StreamDetails(
    val video: VideoItem,
    val audioOnlyUrl: String?,
    val hlsUrl: String?,
    val qualities: List<QualityOption>,
    val relatedVideos: List<VideoItem>
) {
    fun bestQualityFor(preferredHeight: Int = 360): QualityOption? {
        if (qualities.isEmpty()) return null
        return qualities
            .filter { it.height <= preferredHeight }
            .maxByOrNull { it.height }
            ?: qualities.minByOrNull { it.height }
    }
}
