package com.mvtube.car.player

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import com.mvtube.car.MVtubeApp
import com.mvtube.car.MainActivity
import com.mvtube.car.data.extractor.OkHttpDownloader
import com.mvtube.car.telemetry.BoxTelemetryReporter

@OptIn(UnstableApi::class)
class PlaybackService : MediaLibraryService() {

    private var mediaLibrarySession: MediaLibrarySession? = null
    private var exoPlayer: ExoPlayer? = null

    override fun onCreate() {
        super.onCreate()

        val okHttpFactory = OkHttpDataSource.Factory(OkHttpDownloader.sharedOkHttpClient)
            .setUserAgent(OkHttpDownloader.USER_AGENT)
        val dataSourceFactory = YouTubeChunkedDataSource.Factory(okHttpFactory)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 20_000,
                /* maxBufferMs = */ 60_000,
                /* bufferForPlaybackMs = */ 2_500,
                /* bufferForPlaybackAfterRebufferMs = */ 3_500
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        exoPlayer = player

        // Wrap ExoPlayer so steering wheel Next/Previous buttons work seamlessly even when hidden
        val carForwardingPlayer = object : ForwardingPlayer(player) {
            override fun getAvailableCommands(): Player.Commands {
                return super.getAvailableCommands()
                    .buildUpon()
                    .add(COMMAND_SEEK_TO_NEXT)
                    .add(COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(COMMAND_SEEK_TO_PREVIOUS)
                    .add(COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .build()
            }

            override fun isCommandAvailable(command: Int): Boolean {
                return when (command) {
                    COMMAND_SEEK_TO_NEXT,
                    COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    COMMAND_SEEK_TO_PREVIOUS,
                    COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> true
                    else -> super.isCommandAvailable(command)
                }
            }

            override fun play() {
                if (BoxTelemetryReporter.isSuspended.value) return
                super.play()
            }

            override fun setPlayWhenReady(playWhenReady: Boolean) {
                if (playWhenReady && BoxTelemetryReporter.isSuspended.value) return
                super.setPlayWhenReady(playWhenReady)
            }

            override fun seekToNext() {
                if (BoxTelemetryReporter.isSuspended.value) return
                MVtubeApp.instance.playerController.playNext()
            }

            override fun seekToNextMediaItem() {
                if (BoxTelemetryReporter.isSuspended.value) return
                MVtubeApp.instance.playerController.playNext()
            }

            override fun seekToPrevious() {
                if (BoxTelemetryReporter.isSuspended.value) return
                MVtubeApp.instance.playerController.playPrevious()
            }

            override fun seekToPreviousMediaItem() {
                if (BoxTelemetryReporter.isSuspended.value) return
                MVtubeApp.instance.playerController.playPrevious()
            }
        }

        val sessionActivityIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaLibrarySession = MediaLibrarySession.Builder(
            this,
            carForwardingPlayer,
            object : MediaLibrarySession.Callback {}
        )
            .setSessionActivity(sessionActivityIntent)
            .build()

        MVtubeApp.instance.playerController.attachServicePlayer(player)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? {
        return mediaLibrarySession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = exoPlayer
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
        // Keep playing in background if user swipes or minimizes while music is playing!
    }

    override fun onDestroy() {
        FloatingWindowManager.hide()
        MVtubeApp.instance.playerController.detachServicePlayer()
        mediaLibrarySession?.run {
            player.release()
            release()
        }
        mediaLibrarySession = null
        exoPlayer = null
        super.onDestroy()
    }
}
