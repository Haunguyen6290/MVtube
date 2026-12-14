package com.mvtube.car.data.extractor

import com.mvtube.car.data.model.CarCategory
import com.mvtube.car.data.model.QualityOption
import com.mvtube.car.data.model.StreamDetails
import com.mvtube.car.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType

class YouTubeRepository {

    private val youtubeService get() = ServiceList.YouTube

    suspend fun getCategoryVideos(category: CarCategory): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val query = category.searchQuery
                if (query == null) {
                    loadTrendingOrFallback()
                } else {
                    searchVideosInternal(query)
                }
            }
        }

    suspend fun searchVideos(query: String): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                searchVideosInternal(query)
            }
        }

    suspend fun getStreamDetails(videoUrl: String): Result<StreamDetails> =
        withContext(Dispatchers.IO) {
            runCatching {
                val info = StreamInfo.getInfo(youtubeService, videoUrl)
                val bestThumbnail = info.thumbnails.maxByOrNull { it.width }?.url
                    ?: info.thumbnails.lastOrNull()?.url
                    ?: ""

                val videoItem = VideoItem(
                    id = info.id ?: extractVideoId(videoUrl),
                    url = info.url ?: videoUrl,
                    title = info.name ?: "Không có tiêu đề",
                    uploaderName = info.uploaderName ?: "YouTube",
                    thumbnailUrl = bestThumbnail,
                    durationSeconds = info.duration,
                    viewCount = info.viewCount,
                    isLive = info.streamType == StreamType.LIVE_STREAM ||
                        info.streamType == StreamType.AUDIO_LIVE_STREAM
                )

                val bestAudio = info.audioStreams
                    .filter { !it.content.isNullOrBlank() }
                    .sortedWith(
                        compareByDescending<org.schabi.newpipe.extractor.stream.AudioStream> {
                            it.format?.mimeType?.contains("mp4", ignoreCase = true) == true
                        }.thenByDescending { it.averageBitrate }
                    )
                    .firstOrNull()
                    ?.content

                val qualityMap = linkedMapOf<Int, QualityOption>()

                // Prefer muxed streams first (faster start on 4G)
                info.videoStreams
                    .filter { !it.content.isNullOrBlank() }
                    .forEach { stream ->
                        val height = parseHeight(stream.resolution)
                        if (height > 0 && !qualityMap.containsKey(height)) {
                            qualityMap[height] = QualityOption(
                                label = "${height}p",
                                height = height,
                                videoUrl = stream.content,
                                isVideoOnly = false
                            )
                        }
                    }

                // Add higher-res adaptive video-only streams (720p, 1080p) when we have audio.
                // Strongly prefer H.264 (avc1) over AV1 (av01) so Qualcomm SM6115 hardware decodes smoothly!
                if (!bestAudio.isNullOrBlank()) {
                    info.videoOnlyStreams
                        .filter { !it.content.isNullOrBlank() }
                        .sortedWith(
                            compareByDescending<org.schabi.newpipe.extractor.stream.VideoStream> {
                                it.codec?.startsWith("avc1", ignoreCase = true) == true
                            }.thenByDescending {
                                it.format?.mimeType?.contains("mp4", ignoreCase = true) == true &&
                                    it.codec?.startsWith("av01", ignoreCase = true) != true
                            }
                        )
                        .forEach { stream ->
                            val height = parseHeight(stream.resolution)
                            if (height in 360..1080 && !qualityMap.containsKey(height)) {
                                qualityMap[height] = QualityOption(
                                    label = "${height}p",
                                    height = height,
                                    videoUrl = stream.content,
                                    isVideoOnly = true
                                )
                            }
                        }
                }

                val related = info.relatedItems
                    .filterIsInstance<StreamInfoItem>()
                    .mapNotNull { it.toVideoItemOrNull() }
                    .take(20)

                StreamDetails(
                    video = videoItem,
                    audioOnlyUrl = bestAudio,
                    hlsUrl = info.hlsUrl?.takeIf { it.isNotBlank() },
                    qualities = qualityMap.values.sortedByDescending { it.height },
                    relatedVideos = related
                )
            }
        }

    private fun loadTrendingOrFallback(): List<VideoItem> {
        return try {
            val kioskList = youtubeService.kioskList
            val extractor = kioskList.defaultKioskExtractor
            extractor.fetchPage()
            val items = extractor.initialPage.items
                .filterIsInstance<StreamInfoItem>()
                .mapNotNull { it.toVideoItemOrNull() }
            if (items.isNotEmpty()) items else searchVideosInternal("nhạc hay nhất việt nam")
        } catch (_: Exception) {
            searchVideosInternal("nhạc hay nhất việt nam")
        }
    }

    private fun searchVideosInternal(query: String): List<VideoItem> {
        val extractor = youtubeService.getSearchExtractor(query)
        extractor.fetchPage()
        return extractor.initialPage.items
            .filterIsInstance<StreamInfoItem>()
            .mapNotNull { it.toVideoItemOrNull() }
    }

    private fun StreamInfoItem.toVideoItemOrNull(): VideoItem? {
        val itemUrl = url ?: return null
        val thumb = thumbnails.maxByOrNull { it.width }?.url
            ?: thumbnails.lastOrNull()?.url
            ?: ""
        return VideoItem(
            id = extractVideoId(itemUrl),
            url = itemUrl,
            title = name ?: return null,
            uploaderName = uploaderName ?: "YouTube",
            thumbnailUrl = thumb,
            durationSeconds = duration,
            viewCount = viewCount,
            isLive = streamType == StreamType.LIVE_STREAM ||
                streamType == StreamType.AUDIO_LIVE_STREAM
        )
    }

    private fun parseHeight(resolution: String?): Int {
        if (resolution.isNullOrBlank()) return 0
        val digits = resolution.takeWhile { it.isDigit() }
        return digits.toIntOrNull() ?: 0
    }

    companion object {
        private val WATCH_V_REGEX = Regex("[?&]v=([^&#]+)")

        fun extractVideoId(url: String): String {
            WATCH_V_REGEX.find(url)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }?.let {
                return it
            }
            val prefixes = listOf("youtu.be/", "/shorts/", "/live/", "/embed/")
            for (prefix in prefixes) {
                val idx = url.indexOf(prefix)
                if (idx >= 0) {
                    val id = url.substring(idx + prefix.length)
                        .takeWhile { it != '?' && it != '&' && it != '/' && it != '#' }
                    if (id.isNotBlank()) return id
                }
            }
            return url.hashCode().toString()
        }
    }
}
