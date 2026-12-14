package com.mvtube.car

import com.mvtube.car.data.extractor.YouTubeRepository
import com.mvtube.car.data.model.QualityOption
import com.mvtube.car.data.model.StreamDetails
import com.mvtube.car.data.model.VideoItem
import com.mvtube.car.updater.AppUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {

    @Test
    fun `extractVideoId supports watch, short, shorts, live, and query params ending in v`() {
        assertEquals("dQw4w9WgXcQ", YouTubeRepository.extractVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=10"))
        assertEquals("abc123XYZ", YouTubeRepository.extractVideoId("https://youtu.be/abc123XYZ?si=test"))
        assertEquals("abc123XYZ", YouTubeRepository.extractVideoId("https://youtu.be/abc123XYZ?nav=1"))
        assertEquals("shortId99", YouTubeRepository.extractVideoId("https://www.youtube.com/shorts/shortId99?prev=1"))
        assertEquals("liveId88", YouTubeRepository.extractVideoId("https://www.youtube.com/live/liveId88"))
    }

    @Test
    fun `isNewerVersion compares semantic versions accurately`() {
        assertTrue(AppUpdater.isNewerVersion("1.3.8", "1.3.7"))
        assertTrue(AppUpdater.isNewerVersion("1.4.0", "1.3.9"))
        assertTrue(AppUpdater.isNewerVersion("2.0.0", "1.9.9"))
        assertFalse(AppUpdater.isNewerVersion("1.3.7", "1.3.7"))
        assertFalse(AppUpdater.isNewerVersion("1.3.6", "1.3.7"))
    }

    @Test
    fun `isTrustedDownloadUrl allows only Haunguyen6290 GitHub release URLs`() {
        assertTrue(AppUpdater.isTrustedDownloadUrl("https://github.com/Haunguyen6290/MVtube/releases/download/v1.3.8/MVtube-car-v1.3.8.apk"))
        assertTrue(AppUpdater.isTrustedDownloadUrl("https://objects.githubusercontent.com/github-production-release-asset/123"))
        assertFalse(AppUpdater.isTrustedDownloadUrl("https://evil.example.com/MVtube.apk"))
        assertFalse(AppUpdater.isTrustedDownloadUrl("http://github.com/Haunguyen6290/MVtube/releases/download/v1.3.8/a.apk"))
    }

    @Test
    fun `bestQualityFor defaults cleanly to 360p when available`() {
        val video = VideoItem("id", "url", "title", "channel", "", 100L)
        val details = StreamDetails(
            video = video,
            audioOnlyUrl = "audio",
            hlsUrl = null,
            qualities = listOf(
                QualityOption("1080p", 1080, "v1080", true),
                QualityOption("720p", 720, "v720", true),
                QualityOption("360p", 360, "v360", false)
            ),
            relatedVideos = emptyList()
        )
        assertEquals(360, details.bestQualityFor(360)?.height)
        assertEquals(720, details.bestQualityFor(720)?.height)
    }
}
