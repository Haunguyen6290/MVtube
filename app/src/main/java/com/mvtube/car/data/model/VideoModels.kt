package com.mvtube.car.data.model

enum class CarCategory(val label: String, val searchQuery: String?) {
    TRENDING("Thịnh hành", null),
    NHAC_TRE("Nhạc trẻ", "nhạc trẻ hay nhất hiện nay"),
    BOLERO("Bolero", "nhạc vàng bolero trữ tình chọn lọc"),
    REMIX("Remix lái xe", "nhạc remix nonstop lái xe cực hay"),
    LOFI("Lofi / Chill", "nhạc lofi chill lái xe thư giãn"),
    TIN_TUC("Tin tức", "tin tức thời sự việt nam hôm nay")
}

data class VideoItem(
    val id: String,
    val url: String,
    val title: String,
    val uploaderName: String,
    val thumbnailUrl: String,
    val durationSeconds: Long,
    val viewCount: Long = -1L,
    val isLive: Boolean = false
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
    fun bestQualityFor(preferredHeight: Int = 720): QualityOption? {
        if (qualities.isEmpty()) return null
        return qualities
            .filter { it.height <= preferredHeight }
            .maxByOrNull { it.height }
            ?: qualities.minByOrNull { it.height }
    }
}
