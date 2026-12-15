package com.mvtube.car.player

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import java.io.IOException

/**
 * Splits open-ended YouTube (googlevideo.com) progressive requests into 2 MB HTTP Range chunks.
 * YouTube throttles long-lived open-ended connections after the initial ~15-30s burst;
 * requesting bounded 2 MB chunks keeps every chunk at full CDN speed with zero stutter.
 */
@OptIn(UnstableApi::class)
class YouTubeChunkedDataSource(
    private val upstream: DataSource,
    private val chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE_BYTES
) : DataSource {

    class Factory(
        private val upstreamFactory: DataSource.Factory,
        private val chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE_BYTES
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource {
            return YouTubeChunkedDataSource(upstreamFactory.createDataSource(), chunkSizeBytes)
        }
    }

    private var chunkedMode = false
    private var baseDataSpec: DataSpec? = null
    private var currentPosition = 0L
    private var totalRemaining = C.LENGTH_UNSET.toLong()
    private var currentChunkExpected = 0L
    private var currentChunkRead = 0L
    private var isOpen = false

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    @Throws(IOException::class)
    override fun open(dataSpec: DataSpec): Long {
        chunkedMode = isChunkableYouTubeStream(dataSpec.uri.toString(), dataSpec.length)
        if (!chunkedMode) {
            isOpen = true
            return upstream.open(dataSpec)
        }

        baseDataSpec = dataSpec
        currentPosition = dataSpec.position
        totalRemaining = C.LENGTH_UNSET.toLong()
        isOpen = true

        openNextChunk()
        return totalRemaining
    }

    @Throws(IOException::class)
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (!chunkedMode) {
            return upstream.read(buffer, offset, length)
        }

        while (true) {
            val bytesRead = upstream.read(buffer, offset, length)
            if (bytesRead != C.RESULT_END_OF_INPUT) {
                currentPosition += bytesRead
                currentChunkRead += bytesRead
                if (totalRemaining != C.LENGTH_UNSET.toLong()) {
                    totalRemaining = (totalRemaining - bytesRead).coerceAtLeast(0L)
                }
                return bytesRead
            }

            // Reached end of current chunk: check if we reached true EOF of the stream
            val reachedKnownEof = totalRemaining == 0L
            val chunkEndedEarly = currentChunkExpected > 0L && currentChunkRead < currentChunkExpected
            if (reachedKnownEof || chunkEndedEarly || currentChunkRead == 0L) {
                return C.RESULT_END_OF_INPUT
            }

            // Seamlessly open the next 2 MB Range chunk
            upstream.close()
            if (!openNextChunk()) {
                return C.RESULT_END_OF_INPUT
            }
        }
    }

    @Throws(IOException::class)
    private fun openNextChunk(): Boolean {
        val spec = baseDataSpec ?: return false
        if (totalRemaining == 0L) return false

        val requestLen = if (totalRemaining != C.LENGTH_UNSET.toLong()) {
            minOf(chunkSizeBytes, totalRemaining)
        } else {
            chunkSizeBytes
        }
        if (requestLen <= 0L) return false

        val chunkSpec = spec.buildUpon()
            .setPosition(currentPosition)
            .setLength(requestLen)
            .build()

        val openedLen = upstream.open(chunkSpec)
        currentChunkRead = 0L
        currentChunkExpected = if (openedLen != C.LENGTH_UNSET.toLong()) openedLen else requestLen

        if (totalRemaining == C.LENGTH_UNSET.toLong()) {
            val contentRangeHeader = upstream.responseHeaders.entries
                .firstOrNull { it.key.equals("Content-Range", ignoreCase = true) }
                ?.value
                ?.firstOrNull()
            val totalBytes = parseTotalLengthFromContentRange(contentRangeHeader)
            if (totalBytes != null && totalBytes >= currentPosition) {
                totalRemaining = totalBytes - currentPosition
            }
        }
        return true
    }

    override fun getUri(): Uri? = upstream.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    @Throws(IOException::class)
    override fun close() {
        if (isOpen) {
            isOpen = false
            upstream.close()
        }
        chunkedMode = false
        baseDataSpec = null
        totalRemaining = C.LENGTH_UNSET.toLong()
        currentChunkExpected = 0L
        currentChunkRead = 0L
    }

    companion object {
        const val DEFAULT_CHUNK_SIZE_BYTES = 2L * 1024L * 1024L // 2 MB per chunk
        private val CONTENT_RANGE_TOTAL_REGEX = Regex("/(\\d+)$")

        internal fun isChunkableYouTubeStream(url: String, dataSpecLength: Long): Boolean {
            if (dataSpecLength != C.LENGTH_UNSET.toLong()) return false
            val lower = url.lowercase()
            if (!lower.contains("googlevideo.com")) return false
            if (lower.contains(".m3u8") || lower.contains("/hls_playlist/")) return false
            return true
        }

        internal fun parseTotalLengthFromContentRange(header: String?): Long? {
            if (header.isNullOrBlank()) return null
            return CONTENT_RANGE_TOTAL_REGEX.find(header.trim())
                ?.groupValues
                ?.getOrNull(1)
                ?.toLongOrNull()
        }
    }
}
