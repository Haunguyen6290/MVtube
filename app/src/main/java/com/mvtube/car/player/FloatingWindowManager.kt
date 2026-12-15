package com.mvtube.car.player

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.TextureView
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.mvtube.car.MVtubeApp
import com.mvtube.car.MainActivity
import kotlin.math.abs

@OptIn(UnstableApi::class)
object FloatingWindowManager {

    private var windowManager: WindowManager? = null
    private var rootView: FrameLayout? = null
    private var textureView: TextureView? = null
    private var controlsOverlay: LinearLayout? = null
    private var playPauseBtn: ImageButton? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val hideControlsRunnable = Runnable {
        controlsOverlay?.visibility = View.GONE
    }

    val isShowing: Boolean get() = rootView != null

    fun show(context: Context): Boolean {
        val appContext = context.applicationContext
        if (rootView != null) {
            attachPlayerToTexture()
            return true
        }

        val wm = appContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val dm = appContext.resources.displayMetrics
        val density = dm.density
        val widthPx = (320 * density).toInt().coerceAtMost((dm.widthPixels * 0.45f).toInt())
        val heightPx = (widthPx * 9 / 16)
        val marginPx = (16 * density).toInt()

        if (MVtubeApp.instance.playerController.uiState.value.audioOnlyMode) {
            MVtubeApp.instance.playerController.toggleAudioOnlyMode(forceValue = false)
        }

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (dm.widthPixels - widthPx - marginPx).coerceAtLeast(0)
            y = (dm.heightPixels - heightPx - marginPx * 2).coerceAtLeast(0)
        }

        val container = FrameLayout(appContext).apply {
            background = GradientDrawable().apply {
                setColor(Color.BLACK)
                cornerRadius = 14 * density
                setStroke((2 * density).toInt(), Color.parseColor("#3A455A"))
            }
            clipToOutline = true
        }

        val tv = TextureView(appContext).apply {
            keepScreenOn = true
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        textureView = tv
        container.addView(tv)

        val controls = LinearLayout(appContext).apply {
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
            return ImageButton(appContext).apply {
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
            android.R.drawable.ic_menu_zoom,
            "Phóng to"
        ) {
            hide()
            val openApp = Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            appContext.startActivity(openApp)
        }

        val toggleBtn = makeBtn(
            android.R.drawable.ic_media_pause,
            "Phát / Tạm dừng"
        ) {
            val wasPlaying = MVtubeApp.instance.playerController.uiState.value.isPlaying
            MVtubeApp.instance.playerController.togglePlayPause()
            playPauseBtn?.setImageResource(
                if (wasPlaying) android.R.drawable.ic_media_play else android.R.drawable.ic_media_pause
            )
            mainHandler.postDelayed({ updatePlayPauseIcon() }, 180L)
        }
        playPauseBtn = toggleBtn

        val closeBtn = makeBtn(
            android.R.drawable.ic_menu_close_clear_cancel,
            "Đóng cửa sổ nhỏ"
        ) {
            hide()
        }

        controls.addView(expandBtn)
        controls.addView(toggleBtn)
        controls.addView(closeBtn)
        container.addView(controls)

        // Smooth drag-to-move + tap-to-toggle controls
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
                        val maxX = (dm.widthPixels - widthPx).coerceAtLeast(0)
                        val maxY = (dm.heightPixels - heightPx).coerceAtLeast(0)
                        params.x = (initialX + dx).coerceIn(0, maxX)
                        params.y = (initialY + dy).coerceIn(0, maxY)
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

        return runCatching {
            wm.addView(container, params)
            rootView = container
            MVtubeApp.instance.playerController.setFloatingWindowActive(true)
            attachPlayerToTexture()
            true
        }.onFailure { err ->
            textureView = null
            controlsOverlay = null
            playPauseBtn = null
            Toast.makeText(
                appContext,
                "Không mở được cửa sổ nhỏ: ${err.localizedMessage ?: "Thiếu quyền hiển thị"}",
                Toast.LENGTH_LONG
            ).show()
        }.getOrDefault(false)
    }

    fun hide() {
        mainHandler.removeCallbacks(hideControlsRunnable)
        val player = MVtubeApp.instance.playerController.exoPlayerFlow.value
        textureView?.let { tv ->
            runCatching { player?.clearVideoTextureView(tv) }
        }
        rootView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        rootView = null
        textureView = null
        controlsOverlay = null
        playPauseBtn = null
        MVtubeApp.instance.playerController.setFloatingWindowActive(false)
    }

    private fun attachPlayerToTexture() {
        val tv = textureView ?: return
        val player = MVtubeApp.instance.playerController.exoPlayerFlow.value ?: return
        player.setVideoTextureView(tv)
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
}
