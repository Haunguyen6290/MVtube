package com.mvtube.car.player

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.mvtube.car.MVtubeApp
import com.mvtube.car.MainActivity
import kotlin.math.abs

@OptIn(UnstableApi::class)
class FloatingPlayerService : Service() {

    private var windowManager: WindowManager? = null
    private var rootView: FrameLayout? = null
    private var playerView: PlayerView? = null
    private var controlsOverlay: LinearLayout? = null
    private var playPauseBtn: ImageButton? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val hideControlsRunnable = Runnable {
        controlsOverlay?.visibility = View.GONE
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (rootView == null) {
            showFloatingWindow()
        } else {
            attachCurrentPlayer()
        }
        return START_NOT_STICKY
    }

    private fun showFloatingWindow() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val density = resources.displayMetrics.density
        val widthPx = (320 * density).toInt()
        val heightPx = (180 * density).toInt()
        val marginPx = (16 * density).toInt()

        val screenW = resources.displayMetrics.widthPixels
        val screenH = resources.displayMetrics.heightPixels

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (screenW - widthPx - marginPx).coerceAtLeast(0)
            y = (screenH - heightPx - marginPx * 2).coerceAtLeast(0)
        }
        layoutParams = params

        val container = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                setColor(Color.BLACK)
                cornerRadius = 14 * density
                setStroke((2 * density).toInt(), Color.parseColor("#3A455A"))
            }
            clipToOutline = true
        }

        val pv = PlayerView(this).apply {
            useController = false
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            keepScreenOn = true
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        playerView = pv
        container.addView(pv)

        // Overlay control bar (tap video to show, auto-hides after 3s)
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#99000000"))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            visibility = View.GONE
        }
        controlsOverlay = controls

        val btnSize = (48 * density).toInt()
        val btnMargin = (10 * density).toInt()

        fun makeBtn(iconRes: Int, desc: String, onClick: () -> Unit): ImageButton {
            return ImageButton(this).apply {
                setImageResource(iconRes)
                contentDescription = desc
                setColorFilter(Color.WHITE)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor("#CC1F2736"))
                }
                layoutParams = LinearLayout.LayoutParams(btnSize, btnSize).apply {
                    setMargins(btnMargin, 0, btnMargin, 0)
                }
                setOnClickListener {
                    onClick()
                    scheduleHideControls()
                }
            }
        }

        val expandBtn = makeBtn(
            android.R.drawable.ic_menu_crop,
            "Phóng to"
        ) {
            val openApp = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(openApp)
            stopSelf()
        }

        val toggleBtn = makeBtn(
            android.R.drawable.ic_media_pause,
            "Phát / Tạm dừng"
        ) {
            MVtubeApp.instance.playerController.togglePlayPause()
            updatePlayPauseIcon()
        }
        playPauseBtn = toggleBtn

        val closeBtn = makeBtn(
            android.R.drawable.ic_menu_close_clear_cancel,
            "Đóng cửa sổ nhỏ"
        ) {
            stopSelf()
        }

        controls.addView(expandBtn)
        controls.addView(toggleBtn)
        controls.addView(closeBtn)
        container.addView(controls)

        // Drag to move + tap to toggle controls
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var isDragging = false
        val touchSlop = (10 * density)

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                        isDragging = true
                    }
                    if (isDragging) {
                        params.x = initialX + dx
                        params.y = initialY + dy
                        runCatching { wm.updateViewLayout(container, params) }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (!isDragging) {
                        toggleControls()
                    }
                    true
                }

                else -> false
            }
        }

        rootView = container
        MVtubeApp.instance.playerController.setFloatingWindowActive(true)
        attachCurrentPlayer()

        runCatching {
            wm.addView(container, params)
        }.onFailure {
            stopSelf()
        }
    }

    private fun attachCurrentPlayer() {
        val player = MVtubeApp.instance.playerController.exoPlayerFlow.value
        playerView?.player = player
        updatePlayPauseIcon()
    }

    private fun updatePlayPauseIcon() {
        val isPlaying = MVtubeApp.instance.playerController.uiState.value.isPlaying
        playPauseBtn?.setImageResource(
            if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        )
    }

    private fun toggleControls() {
        val overlay = controlsOverlay ?: return
        if (overlay.visibility == View.VISIBLE) {
            mainHandler.removeCallbacks(hideControlsRunnable)
            overlay.visibility = View.GONE
        } else {
            updatePlayPauseIcon()
            overlay.visibility = View.VISIBLE
            scheduleHideControls()
        }
    }

    private fun scheduleHideControls() {
        mainHandler.removeCallbacks(hideControlsRunnable)
        mainHandler.postDelayed(hideControlsRunnable, 3_000L)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(hideControlsRunnable)
        playerView?.player = null
        rootView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        rootView = null
        playerView = null
        controlsOverlay = null
        MVtubeApp.instance.playerController.setFloatingWindowActive(false)
        super.onDestroy()
    }

    companion object {
        private const val ACTION_STOP = "com.mvtube.car.FLOATING_STOP"

        fun start(context: Context) {
            context.startService(Intent(context, FloatingPlayerService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingPlayerService::class.java))
        }
    }
}
