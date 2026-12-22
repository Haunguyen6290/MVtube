package com.mvtube.car.data.extractor

import com.mvtube.car.data.model.CarCategory
import com.mvtube.car.data.model.ChannelDetails
import com.mvtube.car.data.model.ChannelSummary
import com.mvtube.car.data.model.QualityOption
import com.mvtube.car.data.model.StreamDetails
import com.mvtube.car.data.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType

class YouTubeRepository {

    private val youtubeService get() = ServiceList.YouTube

    suspend fun getCategoryVideos(
        category: CarCategory,
        personalizationSeeds: List<String> = emptyList()
    ): Result<List<VideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val allowLive = category == CarCategory.TIN_TUC
                val query = category.searchQuery
                if (query == null) {
                    loadCleanForYouFeed(personalizationSeeds)
                } else {
                    searchVideosInternal(query).filter { isCleanHomeVideo(it, allowLive = allowLive) }
                }
            }
        }

    private fun loadCleanForYouFeed(personalizationSeeds: List<String>): List<VideoItem> {
        val queries = buildList {
            personalizationSeeds
                .map { it.trim() }
                .filter { it.length >= 2 }
                .distinct()
                .take(2)
                .forEach { add(it) }
            add("MV nhạc việt nam hay nhất hiện nay")
            if (size < 2) {
                add("nhạc lái xe hay nhất thư giãn")
            }
        }

        val buckets = queries.mapNotNull { q ->
            runCatching {
                searchVideosInternal(q)
                    .filter { isCleanHomeVideo(it, allowLive = false) }
                    .take(12)
            }.getOrNull()?.takeIf { it.isNotEmpty() }
        }

        if (buckets.isEmpty()) {
            return searchVideosInternal("nhạc hay nhất việt nam")
                .filter { isCleanHomeVideo(it, allowLive = false) }
        }

        // Interleave results across buckets so personalized + fresh music mix naturally
        val merged = mutableListOf<VideoItem>()
        val seenIds = hashSetOf<String>()
        val maxLen = buckets.maxOf { it.size }
        for (i in 0 until maxLen) {
            for (bucket in buckets) {
                val item = bucket.getOrNull(i) ?: continue
                if (seenIds.add(item.id)) {
                    merged.add(item)
                }
            }
        }
        return merged.take(30)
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
                val primaryResult = runCatching { fetchStreamWithNewPipe(videoUrl) }
                val primary = primaryResult.getOrNull()
                if (primary != null && (primary.qualities.isNotEmpty() || !primary.audioOnlyUrl.isNullOrBlank() || !primary.hlsUrl.isNullOrBlank())) {
                    return@runCatching primary
                }

                // Fallback to YouTube ANDROID / IOS Innertube clients (fixes Made-for-Kids / BabyBus
                // videos that YouTube blocks on NewPipeExtractor's default ANDROID_VR client).
                val fallback = InnertubeFallbackClient.fetchStreamDetails(videoUrl)
                if (fallback != null) {
                    val related = runCatching {
                        val query = fallback.video.uploaderName.takeIf { it.isNotBlank() && it != "YouTube" }
                            ?: fallback.video.title
                        searchVideosInternal(query)
                            .filter { it.id != fallback.video.id }
                            .take(15)
                    }.getOrDefault(emptyList())
                    return@runCatching fallback.copy(relatedVideos = related)
                }

                val err = primaryResult.exceptionOrNull()
                val rawMsg = err?.message.orEmpty()
                if (rawMsg.contains("UNPLAYABLE", ignoreCase = true) ||
                    rawMsg.contains("not available", ignoreCase = true)
                ) {
                    throw IllegalStateException("YouTube đang tạm chặn phát video này. Hãy thử lại hoặc chọn video khác.")
                }
                throw err ?: IllegalStateException("Không thể tải luồng phát video.")
            }
        }

    private fun fetchStreamWithNewPipe(videoUrl: String): StreamDetails {
                val info = StreamInfo.getInfo(youtubeService, videoUrl)
                val bestThumbnail = info.thumbnails.maxByOrNull { it.width }?.url
                    ?: info.thumbnails.lastOrNull()?.url
                    ?: ""

                val videoItem = VideoItem(
                    id = info.id ?: extractVideoId(videoUrl),
                    url = info.url ?: videoUrl,
                    title = info.name ?: "Không có tiêu đề",
                    uploaderName = info.uploaderName ?: "YouTube",
                    uploaderUrl = info.uploaderUrl.orEmpty(),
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

                return StreamDetails(
                    video = videoItem,
                    audioOnlyUrl = bestAudio,
                    hlsUrl = info.hlsUrl?.takeIf { it.isNotBlank() },
                    qualities = qualityMap.values.sortedByDescending { it.height },
                    relatedVideos = related
                )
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
            uploaderUrl = uploaderUrl.orEmpty(),
            thumbnailUrl = thumb,
            durationSeconds = duration,
            viewCount = viewCount,
            isLive = streamType == StreamType.LIVE_STREAM ||
                streamType == StreamType.AUDIO_LIVE_STREAM
        )
    }

    suspend fun getChannelDetails(channelUrl: String): Result<ChannelDetails> =
        withContext(Dispatchers.IO) {
            runCatching {
                val info = ChannelInfo.getInfo(youtubeService, channelUrl)
                val avatar = info.avatars.maxByOrNull { it.width }?.url
                    ?: info.avatars.lastOrNull()?.url
                    ?: ""

                val summary = ChannelSummary(
                    url = info.url ?: channelUrl,
                    name = info.name ?: "Kênh YouTube",
                    avatarUrl = avatar,
                    subscriberCount = info.subscriberCount
                )

                val videosTab = info.tabs.firstOrNull { tab ->
                    tab.contentFilters.any { it.equals(ChannelTabs.VIDEOS, ignoreCase = true) }
                } ?: info.tabs.firstOrNull()

                if (videosTab == null) {
                    return@runCatching ChannelDetails(summary = summary, videos = emptyList())
                }

                val tabInfo = ChannelTabInfo.getInfo(youtubeService, videosTab)
                val videos = tabInfo.relatedItems
                    .filterIsInstance<StreamInfoItem>()
                    .mapNotNull { it.toVideoItemOrNull() }
                    .map { item ->
                        if (item.uploaderName == "YouTube" || item.uploaderUrl.isBlank()) {
                            item.copy(
                                uploaderName = summary.name,
                                uploaderUrl = summary.url
                            )
                        } else {
                            item
                        }
                    }

                ChannelDetails(
                    summary = summary,
                    videos = videos,
                    videosTabHandler = videosTab,
                    nextPage = tabInfo.nextPage
                )
            }
        }

    suspend fun loadMoreChannelVideos(
        summary: ChannelSummary,
        videosTabHandler: ListLinkHandler,
        nextPage: Page
    ): Result<Pair<List<VideoItem>, Page?>> = withContext(Dispatchers.IO) {
        runCatching {
            val pageInfo = ChannelTabInfo.getMoreItems(youtubeService, videosTabHandler, nextPage)
            val moreVideos = pageInfo.items
                .filterIsInstance<StreamInfoItem>()
                .mapNotNull { it.toVideoItemOrNull() }
                .map { item ->
                    if (item.uploaderName == "YouTube" || item.uploaderUrl.isBlank()) {
                        item.copy(uploaderName = summary.name, uploaderUrl = summary.url)
                    } else {
                        item
                    }
                }
            moreVideos to pageInfo.nextPage
        }
    }

    private fun parseHeight(resolution: String?): Int {
        if (resolution.isNullOrBlank()) return 0
        val digits = resolution.takeWhile { it.isDigit() }
        return digits.toIntOrNull() ?: 0
    }

    companion object {
        private val WATCH_V_REGEX = Regex("[?&]v=([^&#]+)")

        private val SPAM_HOME_KEYWORDS = listOf(
            "xổ số", "xo so", "kqxs", "xsmb", "xsmn", "xsmt",
            "soi cầu", "soi cau", "tài xỉu", "tai xiu",
            "nổ hũ", "no hu", "cá độ", "ca do", "lô đề", "lo de",
            "bắn cá", "ban ca", "vietlott", "trực tiếp xổ", "truc tiep xo"
        )

        fun isCleanHomeVideo(video: VideoItem, allowLive: Boolean = false): Boolean {
            if (video.isLive && !allowLive) return false
            val combined = "${video.title} ${video.uploaderName}".lowercase()
            if (SPAM_HOME_KEYWORDS.any { combined.contains(it) }) return false
            return true
        }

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
