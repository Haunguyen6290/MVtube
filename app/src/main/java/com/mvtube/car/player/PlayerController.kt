package com.mvtube.car.player

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.mvtube.car.data.extractor.OkHttpDownloader
import com.mvtube.car.data.extractor.UserFacingStreamException
import com.mvtube.car.data.extractor.YouTubeRepository
import com.mvtube.car.data.local.HistoryEntity
import com.mvtube.car.data.local.MVtubeDao
import com.mvtube.car.data.model.QualityOption
import com.mvtube.car.data.model.StreamDetails
import com.mvtube.car.data.model.VideoItem
import com.mvtube.car.telemetry.BoxTelemetryReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlayerUiState(
    val currentVideo: VideoItem? = null,
    val streamDetails: StreamDetails? = null,
    val selectedQuality: QualityOption? = null,
    val audioOnlyMode: Boolean = false,
    val isLoadingStream: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val durationMs: Long = 0L,
    val upNextQueue: List<VideoItem> = emptyList(),
    val errorMessage: String? = null
)

@OptIn(UnstableApi::class)
class PlayerController(
    private val context: Context,
    private val repository: YouTubeRepository,
    private val dao: MVtubeDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val _exoPlayerFlow = MutableStateFlow<ExoPlayer?>(null)
    val exoPlayerFlow: StateFlow<ExoPlayer?> = _exoPlayerFlow.asStateFlow()

    // Isolated position flow so 500ms progress ticks ONLY recompose the SeekBar, never the VideoView
    private val _positionMsFlow = MutableStateFlow(0L)
    val positionMsFlow: StateFlow<Long> = _positionMsFlow.asStateFlow()

    private val _surfaceAttachTick = MutableStateFlow(0)
    val surfaceAttachTick: StateFlow<Int> = _surfaceAttachTick.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var servicePlayer: ExoPlayer? = null
    private var pendingPlayback: (() -> Unit)? = null

    private var loadJob: Job? = null
    private var progressJob: Job? = null

    private val playedHistoryStack = ArrayDeque<VideoItem>()
    private var preferredHeight = 360
    private var isAppInBackground = false
    private var isFloatingWindowActive = false
    private var hasRetriedExpiredStream = false

    private val dataSourceFactory by lazy {
        val okHttpFactory = OkHttpDataSource.Factory(OkHttpDownloader.sharedOkHttpClient)
            .setUserAgent(OkHttpDownloader.USER_AGENT)
        YouTubeChunkedDataSource.Factory(okHttpFactory)
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _uiState.update {
                it.copy(
                    isBuffering = playbackState == Player.STATE_BUFFERING,
                    durationMs = servicePlayer?.duration?.coerceAtLeast(0L) ?: it.durationMs
                )
            }
            if (playbackState == Player.STATE_ENDED) {
                playNext()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val current = _uiState.value.currentVideo
            val isNetworkOrExpired = error.errorCode in listOf(
                PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                PlaybackException.ERROR_CODE_IO_UNSPECIFIED
            )
            if (current != null && isNetworkOrExpired && !hasRetriedExpiredStream) {
                hasRetriedExpiredStream = true
                val resumePos = if (current.isLive) 0L else _positionMsFlow.value.coerceAtLeast(0L)
                reloadCurrentStreamAt(current, resumePos)
                return
            }

            _uiState.update {
                it.copy(
                    isBuffering = false,
                    errorMessage = "Lỗi phát mạng: ${error.localizedMessage ?: "Thử lại sau"}"
                )
            }
        }
    }

    fun ensureServiceConnected() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    mediaController = future.get()
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    internal fun attachServicePlayer(player: ExoPlayer) {
        servicePlayer?.removeListener(playerListener)
        servicePlayer = player
        player.addListener(playerListener)
        _exoPlayerFlow.value = player
        startProgressTicker()
        pendingPlayback?.invoke()
        pendingPlayback = null
    }

    internal fun detachServicePlayer() {
        progressJob?.cancel()
        servicePlayer?.removeListener(playerListener)
        servicePlayer = null
        _exoPlayerFlow.value = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    private fun reloadCurrentStreamAt(video: VideoItem, seekPositionMs: Long) {
        loadJob?.cancel()
        _uiState.update { it.copy(isLoadingStream = true, errorMessage = null) }
        loadJob = scope.launch {
            repository.getStreamDetails(video.url)
                .onSuccess { details ->
                    val chosenQuality = details.bestQualityFor(preferredHeight)
                    _uiState.update {
                        it.copy(
                            currentVideo = details.video,
                            streamDetails = details,
                            selectedQuality = chosenQuality,
                            isLoadingStream = false,
                            errorMessage = null
                        )
                    }
                    startStreamPlayback(
                        details = details,
                        quality = chosenQuality,
                        audioOnly = _uiState.value.audioOnlyMode,
                        seekPositionMs = seekPositionMs
                    )
                }
                .onFailure { err ->
                    val msg = if (err is UserFacingStreamException && !err.message.isNullOrBlank()) {
                        err.message!!
                    } else {
                        "Không tải được video: ${err.localizedMessage ?: "Kiểm tra mạng"}"
                    }
                    _uiState.update {
                        it.copy(
                            isLoadingStream = false,
                            errorMessage = msg
                        )
                    }
                }
        }
    }

    fun stopAndClear() {
        loadJob?.cancel()
        pendingPlayback = null
        servicePlayer?.let { p ->
            p.playWhenReady = false
            p.stop()
            p.clearMediaItems()
        }
        _positionMsFlow.value = 0L
        _uiState.value = PlayerUiState(audioOnlyMode = _uiState.value.audioOnlyMode)
    }

    fun stopForSuspension() {
        loadJob?.cancel()
        pendingPlayback = null
        servicePlayer?.let { p ->
            p.playWhenReady = false
            p.stop()
            p.clearMediaItems()
        }
        _uiState.update {
            it.copy(
                isPlaying = false,
                isLoadingStream = false,
                isBuffering = false
            )
        }
    }

    fun playVideo(video: VideoItem, addToBackStack: Boolean = true) {
        if (BoxTelemetryReporter.isSuspended.value) return
        ensureServiceConnected()

        val previous = _uiState.value.currentVideo
        if (addToBackStack && previous != null && previous.id != video.id) {
            playedHistoryStack.addLast(previous)
            if (playedHistoryStack.size > 30) {
                playedHistoryStack.removeFirst()
            }
        }

        loadJob?.cancel()
        hasRetriedExpiredStream = false
        _positionMsFlow.value = 0L
        _uiState.update {
            it.copy(
                currentVideo = video,
                isLoadingStream = true,
                errorMessage = null,
                durationMs = video.durationSeconds.coerceAtLeast(0L) * 1000L
            )
        }

        loadJob = scope.launch {
            val result = repository.getStreamDetails(video.url)
            result.onSuccess { details ->
                val chosenQuality = details.bestQualityFor(preferredHeight)
                _uiState.update {
                    it.copy(
                        currentVideo = details.video,
                        streamDetails = details,
                        selectedQuality = chosenQuality,
                        isLoadingStream = false,
                        upNextQueue = details.relatedVideos,
                        errorMessage = null
                    )
                }

                saveToHistory(details.video)
                startStreamPlayback(
                    details = details,
                    quality = chosenQuality,
                    audioOnly = _uiState.value.audioOnlyMode,
                    seekPositionMs = 0L
                )

                // If stream came from Innertube fallback (e.g. Made-for-Kids) with empty Up Next,
                // populate related videos asynchronously without blocking playback start!
                if (details.relatedVideos.isEmpty()) {
                    val currentId = details.video.id
                    scope.launch {
                        val related = repository.fetchRelatedForFallback(details.video)
                        if (related.isNotEmpty()) {
                            _uiState.update { state ->
                                if (state.currentVideo?.id == currentId && state.upNextQueue.isEmpty()) {
                                    state.copy(upNextQueue = related)
                                } else {
                                    state
                                }
                            }
                        }
                    }
                }
            }.onFailure { err ->
                val msg = if (err is UserFacingStreamException && !err.message.isNullOrBlank()) {
                    err.message!!
                } else {
                    "Không tải được video: ${err.localizedMessage ?: "Kiểm tra kết nối mạng"}"
                }
                _uiState.update {
                    it.copy(
                        isLoadingStream = false,
                        errorMessage = msg
                    )
                }
            }
        }
    }

    fun playByUrl(url: String) {
        val placeholder = VideoItem(
            id = YouTubeRepository.extractVideoId(url),
            url = url,
            title = "Đang tải video...",
            uploaderName = "YouTube",
            thumbnailUrl = "",
            durationSeconds = 0L
        )
        playVideo(placeholder)
    }

    fun togglePlayPause() {
        if (BoxTelemetryReporter.isSuspended.value) return
        val player = servicePlayer ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    fun pause() {
        servicePlayer?.pause()
    }

    fun resume() {
        if (BoxTelemetryReporter.isSuspended.value) return
        servicePlayer?.play()
    }

    fun seekTo(positionMs: Long) {
        val player = servicePlayer ?: return
        val clamped = positionMs.coerceIn(0L, player.duration.coerceAtLeast(0L))
        player.seekTo(clamped)
        _positionMsFlow.value = clamped
    }

    fun seekRelative(deltaMs: Long) {
        val player = servicePlayer ?: return
        seekTo(player.currentPosition + deltaMs)
    }

    fun playNext() {
        if (BoxTelemetryReporter.isSuspended.value) return
        val next = _uiState.value.upNextQueue.firstOrNull() ?: return
        playVideo(next, addToBackStack = true)
    }

    fun playPrevious() {
        if (BoxTelemetryReporter.isSuspended.value) return
        val player = servicePlayer
        if (player != null && player.currentPosition > 5_000L) {
            player.seekTo(0L)
            return
        }
        val prev = if (playedHistoryStack.isNotEmpty()) playedHistoryStack.removeLast() else null
        if (prev != null) {
            playVideo(prev, addToBackStack = false)
        } else {
            player?.seekTo(0L)
        }
    }

    fun toggleAudioOnlyMode(forceValue: Boolean? = null) {
        val newMode = forceValue ?: !_uiState.value.audioOnlyMode
        if (newMode == _uiState.value.audioOnlyMode) return
        _uiState.update { it.copy(audioOnlyMode = newMode) }

        val details = _uiState.value.streamDetails ?: return
        val currentPos = servicePlayer?.currentPosition ?: 0L
        startStreamPlayback(
            details = details,
            quality = _uiState.value.selectedQuality,
            audioOnly = newMode,
            seekPositionMs = currentPos
        )
    }

    fun selectQuality(option: QualityOption) {
        preferredHeight = option.height
        _uiState.update { it.copy(selectedQuality = option, audioOnlyMode = false) }
        val details = _uiState.value.streamDetails ?: return
        val currentPos = servicePlayer?.currentPosition ?: 0L
        startStreamPlayback(
            details = details,
            quality = option,
            audioOnly = false,
            seekPositionMs = currentPos
        )
    }

    fun notifyForegroundSurfaceReady() {
        _surfaceAttachTick.update { it + 1 }
    }

    fun setAppInBackground(inBackground: Boolean) {
        if (isAppInBackground == inBackground) return
        isAppInBackground = inBackground
        // Media3 MediaLibraryService automatically manages Foreground Service when playing;
        // do NOT call startForegroundService() from onStop() to avoid Android 13-16 exceptions.
    }

    fun setFloatingWindowActive(active: Boolean) {
        if (isFloatingWindowActive == active) return
        isFloatingWindowActive = active
        if (!active) {
            notifyForegroundSurfaceReady()
        }
    }

    private fun startStreamPlayback(
        details: StreamDetails,
        quality: QualityOption?,
        audioOnly: Boolean,
        seekPositionMs: Long
    ) {
        val action = {
            val player = servicePlayer
            if (player != null && !BoxTelemetryReporter.isSuspended.value) {
                player.trackSelectionParameters = player.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, audioOnly)
                    .build()

                val metadata = MediaMetadata.Builder()
                    .setTitle(details.video.title)
                    .setArtist(details.video.uploaderName)
                    .setArtworkUri(
                        details.video.thumbnailUrl.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                    )
                    .build()

                val source = buildMediaSource(details, quality, audioOnly, metadata)
                if (source != null) {
                    player.setMediaSource(source, seekPositionMs)
                    player.prepare()
                    player.playWhenReady = true
                } else {
                    _uiState.update {
                        it.copy(errorMessage = "Không tìm thấy luồng phát phù hợp cho video này.")
                    }
                }
            }
        }

        if (servicePlayer != null) {
            action()
        } else {
            pendingPlayback = action
            ensureServiceConnected()
        }
    }

    private fun buildMediaSource(
        details: StreamDetails,
        quality: QualityOption?,
        audioOnly: Boolean,
        metadata: MediaMetadata
    ): MediaSource? {
        if (details.video.isLive && !details.hlsUrl.isNullOrBlank()) {
            val item = MediaItem.Builder()
                .setUri(details.hlsUrl)
                .setMediaMetadata(metadata)
                .build()
            return HlsMediaSource.Factory(dataSourceFactory).createMediaSource(item)
        }

        if (audioOnly && !details.audioOnlyUrl.isNullOrBlank()) {
            val audioItem = MediaItem.Builder()
                .setUri(details.audioOnlyUrl)
                .setMediaMetadata(metadata)
                .build()
            return ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(audioItem)
        }

        if (quality != null) {
            val videoItem = MediaItem.Builder()
                .setUri(quality.videoUrl)
                .setMediaMetadata(metadata)
                .build()
            val videoSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                .createMediaSource(videoItem)

            return if (quality.isVideoOnly && !details.audioOnlyUrl.isNullOrBlank()) {
                val audioItem = MediaItem.Builder()
                    .setUri(details.audioOnlyUrl)
                    .setMediaMetadata(metadata)
                    .build()
                val audioSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(audioItem)
                MergingMediaSource(true, videoSource, audioSource)
            } else {
                videoSource
            }
        }

        if (!details.audioOnlyUrl.isNullOrBlank()) {
            val audioItem = MediaItem.Builder()
                .setUri(details.audioOnlyUrl)
                .setMediaMetadata(metadata)
                .build()
            return ProgressiveMediaSource.Factory(dataSourceFactory).createMediaSource(audioItem)
        }

        if (!details.hlsUrl.isNullOrBlank()) {
            val item = MediaItem.Builder()
                .setUri(details.hlsUrl)
                .setMediaMetadata(metadata)
                .build()
            return HlsMediaSource.Factory(dataSourceFactory).createMediaSource(item)
        }

        return null
    }

    private fun saveToHistory(video: VideoItem) {
        scope.launch(Dispatchers.IO) {
            dao.upsertHistory(
                HistoryEntity(
                    videoId = video.id,
                    url = video.url,
                    title = video.title,
                    uploaderName = video.uploaderName,
                    thumbnailUrl = video.thumbnailUrl,
                    durationSeconds = video.durationSeconds,
                    playedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val player = servicePlayer
                if (player != null) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration.coerceAtLeast(0L)
                    _positionMsFlow.value = pos
                    if (dur > 0L && dur != _uiState.value.durationMs) {
                        _uiState.update { it.copy(durationMs = dur) }
                    }
                }
                delay(500L)
            }
        }
    }
}
