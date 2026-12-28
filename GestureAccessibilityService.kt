package com.eshara.gestures

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.accessibility.AccessibilityEvent

class GestureAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: GestureAccessibilityService? = null
            private set

        @Volatile
        var currentForegroundPackage: String = ""
            private set
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            event.packageName?.toString()?.let { currentForegroundPackage = it }
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun isTargetAppActive(): Boolean {
        if (GestureConfig.ALLOWED_PACKAGES.isEmpty()) return true
        return currentForegroundPackage in GestureConfig.ALLOWED_PACKAGES
    }

    fun performAction(action: PhoneAction) {
        if (action == PhoneAction.NONE || !isTargetAppActive()) return

        when (action) {
            PhoneAction.NEXT_REEL -> performSwipe(verticalUp = true)
            PhoneAction.PREV_REEL -> performSwipe(verticalUp = false)
            PhoneAction.LIKE -> performDoubleTap()
            PhoneAction.TOGGLE_PLAY -> performCenterTap()
            PhoneAction.VOLUME_UP -> adjustVolume(AudioManager.ADJUST_RAISE)
            PhoneAction.VOLUME_DOWN -> adjustVolume(AudioManager.ADJUST_LOWER)
            PhoneAction.TOGGLE_MUTE -> adjustVolume(AudioManager.ADJUST_TOGGLE_MUTE)
            PhoneAction.GO_BACK -> performGlobalAction(GLOBAL_ACTION_BACK)
            PhoneAction.VOLUME_CONTROL -> Unit
            PhoneAction.NONE -> Unit
        }
        vibrateFeedback()
    }

    fun setVolumePercent(percent: Int) {
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt()
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
    }

    fun getVolumePercent(): Int {
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return (current * 100) / max
    }

    private fun adjustVolume(direction: Int) {
        val audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
    }

    private fun performSwipe(verticalUp: Boolean) {
        val metrics = resources.displayMetrics
        val cx = metrics.widthPixels * 0.5f
        val startY = if (verticalUp) metrics.heightPixels * 0.78f else metrics.heightPixels * 0.24f
        val endY = if (verticalUp) metrics.heightPixels * 0.20f else metrics.heightPixels * 0.78f

        val path = Path().apply {
            moveTo(cx, startY)
            lineTo(cx, endY)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, 180)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    private fun performDoubleTap() {
        val metrics = resources.displayMetrics
        val cx = metrics.widthPixels * 0.5f
        val cy = metrics.heightPixels * 0.48f
        val tap1 = Path().apply { moveTo(cx, cy) }
        val tap2 = Path().apply { moveTo(cx, cy) }
        val builder = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(tap1, 0, 40))
            .addStroke(GestureDescription.StrokeDescription(tap2, 110, 40))
        dispatchGesture(builder.build(), null, null)
    }

    private fun performCenterTap() {
        val metrics = resources.displayMetrics
        val path = Path().apply {
            moveTo(metrics.widthPixels * 0.5f, metrics.heightPixels * 0.5f)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, 45)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    @Suppress("DEPRECATION")
    private fun vibrateFeedback() {
        if (!GestureConfig.HAPTICS_ENABLED) return
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(20, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrator.vibrate(20)
        }
    }
}
