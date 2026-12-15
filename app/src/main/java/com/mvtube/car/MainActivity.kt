package com.mvtube.car

import android.Manifest
import android.app.PictureInPictureParams
import android.app.SearchManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.util.Rational
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mvtube.car.player.FloatingWindowManager
import com.mvtube.car.telemetry.BoxTelemetryReporter
import com.mvtube.car.ui.CarAppScreen
import com.mvtube.car.ui.MainViewModel
import com.mvtube.car.ui.theme.MVtubeTheme
import com.mvtube.car.voice.VoiceRecognitionManager

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private lateinit var voiceManager: VoiceRecognitionManager
    private var isInPipMode by mutableStateOf(false)
    private var isFullscreen by mutableStateOf(false)

    private val requestMicPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceManager.startListening()
        } else {
            Toast.makeText(
                this,
                "MVtube cần quyền Micro để nhận lệnh giọng nói. Hãy bật trong Cài đặt ứng dụng.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        voiceManager = VoiceRecognitionManager(this) { spokenText ->
            viewModel.handleVoiceText(spokenText, onHideToBackground = { hideToBackground() })
        }

        requestPostNotificationsIfNeeded()
        handleIncomingIntent(intent)

        setContent {
            MVtubeTheme {
                val voiceState by voiceManager.state.collectAsStateWithLifecycle()
                CarAppScreen(
                    viewModel = viewModel,
                    voiceState = voiceState,
                    isInPipMode = isInPipMode,
                    isFullscreen = isFullscreen,
                    onSetFullscreen = { enabled -> setFullscreenMode(enabled) },
                    onVoiceClick = { triggerVoiceRecognition() },
                    onCancelVoice = {
                        voiceManager.stopListening()
                        voiceManager.clearStatus()
                    },
                    onHideToBackground = { hideToBackground() },
                    onEnterPip = { enterPipIfSupported() }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        FloatingWindowManager.hide()
        viewModel.playerController.setAppInBackground(false)
    }

    override fun onResume() {
        super.onResume()
        viewModel.checkAppUpdateIfStale()
        BoxTelemetryReporter.reportIfStale(this)
    }

    override fun onStop() {
        super.onStop()
        if (!isInPictureInPictureMode && !isChangingConfigurations) {
            viewModel.playerController.setAppInBackground(true)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
        if (isInPictureInPictureMode) {
            if (isFullscreen) setFullscreenMode(false)
            viewModel.playerController.setAppInBackground(false)
        }
    }

    private fun setFullscreenMode(enabled: Boolean) {
        isFullscreen = enabled
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (enabled) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onDestroy() {
        voiceManager.stopListening()
        super.onDestroy()
    }

    private fun triggerVoiceRecognition() {
        if (BoxTelemetryReporter.isSuspended.value) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            voiceManager.startListening()
        } else {
            requestMicPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun requestPostNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun hideToBackground() {
        // Switch cleanly to audio-only background BEFORE destroying the video surface
        viewModel.playerController.setAppInBackground(true)
        moveTaskToBack(true)
    }

    private fun enterPipIfSupported() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(
                this,
                "Hãy bật quyền 'Hiển thị trên ứng dụng khác' cho MVtube rồi bấm lại",
                Toast.LENGTH_LONG
            ).show()
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            runCatching { startActivity(intent) }
            return
        }

        // Open TextureView floating window synchronously BEFORE moving activity to background
        if (FloatingWindowManager.show(this)) {
            moveTaskToBack(true)
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null || BoxTelemetryReporter.isSuspended.value) return

        when (intent.action) {
            ACTION_VOICE_SEARCH -> {
                triggerVoiceRecognition()
            }

            MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH -> {
                val query = intent.getStringExtra(SearchManager.QUERY)
                    ?: intent.getStringExtra(MediaStore.EXTRA_MEDIA_TITLE)
                    ?: intent.getStringExtra(MediaStore.EXTRA_MEDIA_ARTIST)
                if (!query.isNullOrBlank()) {
                    viewModel.handleVoiceText("phát $query", onHideToBackground = { hideToBackground() })
                }
            }

            "com.google.android.gms.actions.SEARCH_ACTION",
            Intent.ACTION_SEARCH -> {
                val query = intent.getStringExtra(SearchManager.QUERY)
                if (!query.isNullOrBlank()) {
                    viewModel.handleVoiceText(query, onHideToBackground = { hideToBackground() })
                }
            }

            Intent.ACTION_VIEW -> {
                val url = intent.dataString
                if (!url.isNullOrBlank() && (url.contains("youtube.com") || url.contains("youtu.be"))) {
                    viewModel.playUrl(url)
                }
            }
        }
    }

    companion object {
        const val ACTION_VOICE_SEARCH = "com.mvtube.car.ACTION_VOICE_SEARCH"
    }
}
