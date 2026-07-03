package com.example.tiktokautoswipe

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Watches for TikTok being in the foreground and, while enabled, swipes up
 * automatically every N seconds (N configured in MainActivity / PrefsStore).
 *
 * Note on resolution: there is no public Android API that exposes the actual
 * streaming resolution TikTok is decoding internally. What we log here is the
 * device's screen resolution/orientation, which is the closest signal
 * available to a third-party app without root access.
 */
class AutoSwipeAccessibilityService : AccessibilityService() {

    companion object {
        private val TIKTOK_PACKAGES = setOf(
            "com.zhiliaoapp.musically", // TikTok (international)
            "com.ss.android.ugc.trill"  // TikTok (some regions)
        )
    }

    private val handler = Handler(Looper.getMainLooper())
    private var isLoopRunning = false
    private var isInTikTok = false

    private val swipeRunnable = object : Runnable {
        override fun run() {
            if (!isInTikTok || !PrefsStore.isEnabled(applicationContext)) {
                isLoopRunning = false
                return
            }
            performSwipeUp()
            logResolution()
            val intervalMs = PrefsStore.getIntervalSeconds(applicationContext) * 1000L
            handler.postDelayed(this, intervalMs)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val nowInTikTok = TIKTOK_PACKAGES.contains(packageName)
        isInTikTok = nowInTikTok

        if (nowInTikTok && PrefsStore.isEnabled(applicationContext)) {
            startLoopIfNeeded()
        } else {
            stopLoop()
        }
    }

    override fun onInterrupt() {
        stopLoop()
    }

    private fun startLoopIfNeeded() {
        if (isLoopRunning) return
        isLoopRunning = true
        val intervalMs = PrefsStore.getIntervalSeconds(applicationContext) * 1000L
        handler.postDelayed(swipeRunnable, intervalMs)
    }

    private fun stopLoop() {
        isLoopRunning = false
        handler.removeCallbacks(swipeRunnable)
    }

    private fun performSwipeUp() {
        val metrics = getScreenMetrics()
        val startX = metrics.widthPixels / 2f
        val startY = metrics.heightPixels * 0.75f
        val endY = metrics.heightPixels * 0.25f

        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(startX, endY)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 250))
            .build()

        dispatchGesture(gesture, null, null)
    }

    private fun logResolution() {
        val metrics = getScreenMetrics()
        val orientation = if (metrics.widthPixels > metrics.heightPixels) "landscape" else "portrait"
        val timestamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val line = "[$timestamp] swipe up · screen ${metrics.widthPixels}x${metrics.heightPixels} ($orientation)"
        PrefsStore.appendLog(applicationContext, line)
        CsvLogger.appendRow(applicationContext, metrics.widthPixels, metrics.heightPixels)
    }

    private fun getScreenMetrics(): DisplayMetrics {
        val windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        return metrics
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isInTikTok = false
        isLoopRunning = false
    }
}
