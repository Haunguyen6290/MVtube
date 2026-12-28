package com.mvtube.car.data.extractor

import android.util.Log
import com.mvtube.car.data.model.QualityOption
import com.mvtube.car.data.model.StreamDetails
import com.mvtube.car.data.model.VideoItem
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Lightweight YouTube Innertube fallback for videos that NewPipeExtractor's default
 * ANDROID_VR client rejects (most notably COPPA / "Made for Kids" videos like BabyBus,
 * Cocomelon, etc., which return UNPLAYABLE on ANDROID_VR but play cleanly on ANDROID / IOS).
 */
internal object InnertubeFallbackClient {

    private const val TAG = "InnertubeFallback"
    private const val PLAYER_ENDPOINT = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false"
    private const val VISITOR_ENDPOINT = "https://www.youtube.com/youtubei/v1/visitor_id?prettyPrint=false"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private const val VISITOR_TTL_MS = 30 * 60 * 1000L

    private val fallbackClient by lazy {
        OkHttpDownloader.sharedOkHttpClient.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var cachedVisitorData: String? = null

    @Volatile
    private var cachedVisitorAtMs: Long = 0L

    private data class ClientProfile(
        val clientName: String,
        val clientNameId: String,
        val clientVersion: String,
        val userAgent: String,
        val extraFields: Map<String, Any>
    )

    private val PROFILES = listOf(
        ClientProfile(
            clientName = "ANDROID",
            clientNameId = "3",
            clientVersion = "20.10.38",
            userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14) gzip",
            extraFields = mapOf(
                "androidSdkVersion" to 34,
                "osName" to "Android",
                "osVersion" to "14"
            )
        ),
        ClientProfile(
            clientName = "IOS",
            clientNameId = "5",
            clientVersion = "20.10.4",
            userAgent = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
            extraFields = mapOf(
                "deviceMake" to "Apple",
                "deviceModel" to "iPhone16,2",
                "osName" to "iPhone",
                "osVersion" to "18.3.2.22D82"
            )
        )
    )

    fun fetchStreamDetails(videoUrl: String): StreamDetails? {
        val videoId = YouTubeRepository.extractVideoId(videoUrl)
        if (videoId.isBlank()) return null

        val visitorData = getOrFetchVisitorData()
        for (profile in PROFILES) {
            val parsed = runCatching { fetchWithProfile(videoId, videoUrl, profile, visitorData) }
                .onFailure { Log.w(TAG, "Profile ${profile.clientName} failed: ${it.message}") }
                .getOrNull()
            if (parsed != null && hasPlayableMedia(parsed)) {
                return parsed
            }
        }
        // Invalidate visitorData on total failure so next retry gets a fresh session token
        cachedVisitorData = null
        return null
    }

    private fun getOrFetchVisitorData(): String? {
        val now = System.currentTimeMillis()
        val existing = cachedVisitorData
        if (!existing.isNullOrBlank() && now - cachedVisitorAtMs < VISITOR_TTL_MS) {
            return existing
        }
        val fetched = runCatching {
            val payload = JSONObject().put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject()
                        .put("clientName", "WEB")
                        .put("clientVersion", "2.20250310.01.00")
                        .put("hl", "vi")
                        .put("gl", "VN")
                )
            )
            val request = Request.Builder()
                .url(VISITOR_ENDPOINT)
                .header("User-Agent", OkHttpDownloader.USER_AGENT)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()
            fallbackClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@runCatching null
                JSONObject(body)
                    .optJSONObject("responseContext")
                    ?.optString("visitorData")
                    ?.takeIf { it.isNotBlank() }
            }
        }.getOrNull()
        if (!fetched.isNullOrBlank()) {
            cachedVisitorData = fetched
            cachedVisitorAtMs = now
        }
        return fetched
    }

    private fun hasPlayableMedia(details: StreamDetails): Boolean {
        return details.qualities.isNotEmpty() ||
            !details.audioOnlyUrl.isNullOrBlank() ||
            !details.hlsUrl.isNullOrBlank()
    }

    private fun fetchWithProfile(
        videoId: String,
        originalUrl: String,
        profile: ClientProfile,
        visitorData: String?
    ): StreamDetails? {
        val clientJson = JSONObject().apply {
            put("clientName", profile.clientName)
            put("clientVersion", profile.clientVersion)
            put("hl", "vi")
            put("gl", "VN")
            if (!visitorData.isNullOrBlank()) {
                put("visitorData", visitorData)
            }
            profile.extraFields.forEach { (k, v) -> put(k, v) }
        }
        val payload = JSONObject().apply {
            put("videoId", videoId)
            put("context", JSONObject().put("client", clientJson))
            put("contentCheckOk", true)
            put("racyCheckOk", true)
        }

        val requestBuilder = Request.Builder()
            .url(PLAYER_ENDPOINT)
            .header("User-Agent", profile.userAgent)
            .header("Accept-Language", "vi-VN,vi;q=0.9")
            .header("X-YouTube-Client-Name", profile.clientNameId)
            .header("X-YouTube-Client-Version", profile.clientVersion)
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
        if (!visitorData.isNullOrBlank()) {
            requestBuilder.header("X-Goog-Visitor-Id", visitorData)
        }
        val request = requestBuilder.build()

        val bodyString = fallbackClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "Profile ${profile.clientName} HTTP ${resp.code}")
                return null
            }
            resp.body?.string().orEmpty()
        }
        if (bodyString.isBlank()) return null

        val root = JSONObject(bodyString)
        val playability = root.optJSONObject("playabilityStatus")
        if (playability?.optString("status") != "OK") return null

        val streamingData = root.optJSONObject("streamingData") ?: return null
        val videoDetails = root.optJSONObject("videoDetails")

        val title = videoDetails?.optString("title").orEmpty().ifBlank { "Không có tiêu đề" }
        val author = videoDetails?.optString("author").orEmpty().ifBlank { "YouTube" }
        val channelId = videoDetails?.optString("channelId").orEmpty()
        val uploaderUrl = if (channelId.isNotBlank()) "https://www.youtube.com/channel/$channelId" else ""
        val durationSeconds = videoDetails?.optString("lengthSeconds")?.toLongOrNull() ?: 0L
        val viewCount = videoDetails?.optString("viewCount")?.toLongOrNull() ?: -1L
        val isLive = videoDetails?.optBoolean("isLive", false) == true ||
            videoDetails?.optBoolean("isLiveContent", false) == true && durationSeconds == 0L

        val bestThumbnail = extractBestThumbnail(videoDetails?.optJSONObject("thumbnail")?.optJSONArray("thumbnails"))
            .ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }

        val videoItem = VideoItem(
            id = videoId,
            url = originalUrl.ifBlank { "https://www.youtube.com/watch?v=$videoId" },
            title = title,
            uploaderName = author,
            uploaderUrl = uploaderUrl,
            thumbnailUrl = bestThumbnail,
            durationSeconds = durationSeconds,
            viewCount = viewCount,
            isLive = isLive
        )

        val hlsUrl = streamingData.optString("hlsManifestUrl").takeIf { it.isNotBlank() }
        val muxedFormats = streamingData.optJSONArray("formats").toJsonObjects()
        val adaptiveFormats = streamingData.optJSONArray("adaptiveFormats").toJsonObjects()

        // Best audio stream: prefer MP4/AAC (mp4a) for broad Qualcomm hardware compatibility
        val bestAudio = adaptiveFormats
            .filter { obj ->
                val url = obj.optString("url")
                val mime = obj.optString("mimeType")
                url.isNotBlank() && mime.startsWith("audio/", ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<JSONObject> {
                    it.optString("mimeType").contains("mp4", ignoreCase = true)
                }.thenByDescending {
                    it.optInt("averageBitrate", it.optInt("bitrate", 0))
                }
            )
            .firstOrNull()
            ?.optString("url")

        val qualityMap = linkedMapOf<Int, QualityOption>()

        // 1. Prefer muxed streams if present
        muxedFormats
            .filter { it.optString("url").isNotBlank() }
            .forEach { obj ->
                val height = obj.optInt("height", 0)
                if (height > 0 && !qualityMap.containsKey(height)) {
                    qualityMap[height] = QualityOption(
                        label = "${height}p",
                        height = height,
                        videoUrl = obj.optString("url"),
                        isVideoOnly = false
                    )
                }
            }

        // 2. Adaptive video-only streams (360p..1080p) when audio is available.
        // Strongly prefer H.264 (avc1) over VP9/AV1 (av01) for smooth car box decoding.
        if (!bestAudio.isNullOrBlank()) {
            adaptiveFormats
                .filter { obj ->
                    val url = obj.optString("url")
                    val mime = obj.optString("mimeType")
                    url.isNotBlank() && mime.startsWith("video/", ignoreCase = true)
                }
                .sortedWith(
                    compareByDescending<JSONObject> {
                        it.optString("mimeType").contains("avc1", ignoreCase = true)
                    }.thenByDescending {
                        val mime = it.optString("mimeType")
                        mime.contains("mp4", ignoreCase = true) && !mime.contains("av01", ignoreCase = true)
                    }
                )
                .forEach { obj ->
                    val height = obj.optInt("height", 0)
                    if (height in 360..1080 && !qualityMap.containsKey(height)) {
                        qualityMap[height] = QualityOption(
                            label = "${height}p",
                            height = height,
                            videoUrl = obj.optString("url"),
                            isVideoOnly = true
                        )
                    }
                }
        }

        return StreamDetails(
            video = videoItem,
            audioOnlyUrl = bestAudio,
            hlsUrl = hlsUrl,
            qualities = qualityMap.values.sortedByDescending { it.height },
            relatedVideos = emptyList()
        )
    }

    private fun extractBestThumbnail(array: JSONArray?): String {
        if (array == null || array.length() == 0) return ""
        var bestUrl = ""
        var bestWidth = -1
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val url = obj.optString("url")
            val width = obj.optInt("width", 0)
            if (url.isNotBlank() && width >= bestWidth) {
                bestWidth = width
                bestUrl = url
            }
        }
        return bestUrl
    }

    private fun JSONArray?.toJsonObjects(): List<JSONObject> {
        if (this == null) return emptyList()
        val list = ArrayList<JSONObject>(length())
        for (i in 0 until length()) {
            optJSONObject(i)?.let { list.add(it) }
        }
        return list
    }
}
