package com.suvo.playtube.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import com.suvo.playtube.MainActivity
import com.suvo.playtube.PlayTubeApp
import com.suvo.playtube.R

@OptIn(UnstableApi::class)
class FloatingPlayerService : Service() {

    private lateinit var windowManager: WindowManager
    private var rootView: View? = null
    private var playerView: PlayerView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        startForeground(NOTIFICATION_ID, createNotification())
        attachFloatingWindow()
    }

    private fun attachFloatingWindow() {
        val density = resources.displayMetrics.density
        val widthPx = (248 * density).toInt()
        val heightPx = (140 * density).toInt()

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (16 * density).toInt()
            y = (120 * density).toInt()
        }

        val container = FrameLayout(this).apply {
            setBackgroundColor(0xFF0E0F12.toInt())
            elevation = 16f * density
        }

        val pv = PlayerView(this).apply {
            useController = false
            player = PlayTubeApp.instance.playerController.exoPlayer
        }
        playerView = pv
        container.addView(
            pv,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val controlsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.TOP
            setPadding((6 * density).toInt(), (6 * density).toInt(), (6 * density).toInt(), 0)
        }

        val playPauseBtn = ImageButton(this).apply {
            setBackgroundColor(0x88000000.toInt())
            setImageResource(android.R.drawable.ic_media_pause)
            setOnClickListener {
                PlayTubeApp.instance.playerController.togglePlayPause()
                val playing = PlayTubeApp.instance.playerController.exoPlayer.isPlaying
                setImageResource(
                    if (playing) android.R.drawable.ic_media_pause
                    else android.R.drawable.ic_media_play
                )
            }
        }

        val expandBtn = ImageButton(this).apply {
            setBackgroundColor(0x88000000.toInt())
            setImageResource(android.R.drawable.ic_menu_crop)
            setOnClickListener {
                startActivity(
                    Intent(this@FloatingPlayerService, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                )
                stopSelf()
            }
        }

        val closeBtn = ImageButton(this).apply {
            setBackgroundColor(0x88000000.toInt())
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setOnClickListener { stopSelf() }
        }

        val btnSize = (32 * density).toInt()
        controlsRow.addView(playPauseBtn, LinearLayout.LayoutParams(btnSize, btnSize))
        controlsRow.addView(expandBtn, LinearLayout.LayoutParams(btnSize, btnSize))
        controlsRow.addView(closeBtn, LinearLayout.LayoutParams(btnSize, btnSize))
        container.addView(
            controlsRow,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - touchX).toInt()
                    params.y = initialY + (event.rawY - touchY).toInt()
                    windowManager.updateViewLayout(container, params)
                    true
                }
                else -> false
            }
        }

        rootView = container
        windowManager.addView(container, params)
    }

    private fun createNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.floating_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        manager.createNotificationChannel(channel)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("PlayTube Floating Player")
            .setContentText("Playing in floating window")
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        playerView?.player = null
        rootView?.let { runCatching { windowManager.removeView(it) } }
        rootView = null
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "playtube_floating"
        private const val NOTIFICATION_ID = 4021
    }
}
