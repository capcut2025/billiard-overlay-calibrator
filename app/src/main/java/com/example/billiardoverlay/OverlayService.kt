package com.example.billiardoverlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var overlayView: LinesOnlyView? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundCompact()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)
        OverlayStore.screenW = metrics.widthPixels
        OverlayStore.screenH = metrics.heightPixels

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        overlayView = LinesOnlyView(this)
        OverlayStore.onUpdate = { overlayView?.postInvalidate() }
        wm.addView(overlayView, params)
    }

    private fun startForegroundCompact() {
        val chId = "overlay_channel"
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(chId, "Overlay", NotificationManager.IMPORTANCE_MIN)
        )
        val notif = Notification.Builder(this, chId)
            .setContentTitle("Overlay نشط")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .build()
        startForeground(1, notif)
    }

    override fun onDestroy() {
        overlayView?.let { wm.removeView(it) }
        OverlayStore.onUpdate = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private class LinesOnlyView(context: android.content.Context) : View(context) {
        private val tablePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.GREEN
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        private val cuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.YELLOW
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        private val aimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.MAGENTA
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.CYAN
            style = Paint.Style.FILL
        }

        init {
            setBackgroundColor(Color.TRANSPARENT)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (OverlayStore.mode == OverlayStore.Mode.VIEW_ONLY) return false
            if (event.action == MotionEvent.ACTION_DOWN) {
                val x = event.rawX
                val y = event.rawY
                when (OverlayStore.mode) {
                    OverlayStore.Mode.TABLE_CORNERS -> {
                        if (OverlayStore.tableCorners.size >= 4) OverlayStore.tableCorners.clear()
                        OverlayStore.tableCorners.add(Pt(x, y))
                    }
                    OverlayStore.Mode.CUE_BALL -> {
                        OverlayStore.balls.removeAll { it.isCue }
                        OverlayStore.balls.add(BallPoint("cue", x, y, isCue = true))
                    }
                    OverlayStore.Mode.TARGET_BALLS -> {
                        OverlayStore.balls.add(BallPoint("b_${OverlayStore.balls.size}", x, y, isCue = false))
                    }
                    OverlayStore.Mode.VIEW_ONLY -> {}
                }
                invalidate()
                return true
            }
            return super.onTouchEvent(event)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val corners = OverlayStore.tableCorners
            if (corners.size >= 2) {
                for (i in 0 until corners.size - 1) {
                    canvas.drawLine(corners[i].x, corners[i].y, corners[i + 1].x, corners[i + 1].y, tablePaint)
                }
                if (corners.size == 4) {
                    canvas.drawLine(corners[3].x, corners[3].y, corners[0].x, corners[0].y, tablePaint)
                }
            }
            OverlayStore.balls.forEach { b ->
                canvas.drawCircle(b.x, b.y, 12f, dotPaint)
            }
            OverlayStore.shotLine?.let { s ->
                canvas.drawLine(s.cueStart.x, s.cueStart.y, s.ghostEnd.x, s.ghostEnd.y, cuePaint)
                canvas.drawLine(s.ballStart.x, s.ballStart.y, s.pocketEnd.x, s.pocketEnd.y, aimPaint)
            }
        }
    }
}
