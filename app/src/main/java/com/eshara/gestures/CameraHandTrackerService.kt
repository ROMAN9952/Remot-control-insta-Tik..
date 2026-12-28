package com.eshara.gestures

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.util.concurrent.Executors

class CameraHandTrackerService : LifecycleService() {

    private var handLandmarker: HandLandmarker? = null
    private val cameraExecutor = Executors.newSingleThreadExecutor()

    private var heldGesture: HandGesture? = null
    private var holdStartMs: Long = 0L
    private var lastTriggerMs: Long = 0L
    private var pinchStartY: Float? = null
    private var pinchStartVolume: Int = 50

    override fun onCreate() {
        super.onCreate()
        startForeground(101, createNotification())
        setupHandLandmarker()
        startCameraAnalysis()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        return START_STICKY
    }

    private fun setupHandLandmarker() {
        // Place hand_landmarker.task inside app/src/main/assets/
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath("hand_landmarker.task")
            .setDelegate(Delegate.GPU) // Fast on POCO X7 Pro Dimensity 8400-Ultra
            .build()

        val options = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumHands(1)
            .setMinHandDetectionConfidence(GestureConfig.MIN_CONFIDENCE)
            .setMinHandPresenceConfidence(GestureConfig.MIN_CONFIDENCE)
            .setResultListener { result, _ ->
                val landmarks = result.landmarks().firstOrNull()
                if (landmarks == null) {
                    heldGesture = null
                    pinchStartY = null
                    return@setResultListener
                }
                handleClassification(GestureClassifier.classify(landmarks))
            }
            .build()

        handLandmarker = HandLandmarker.createFromOptions(this, options)
    }

    private fun handleClassification(res: ClassificationResult) {
        val service = GestureAccessibilityService.instance ?: return
        val now = SystemClock.uptimeMillis()

        if (res.gesture == null || res.confidence < GestureConfig.MIN_CONFIDENCE) {
            heldGesture = null
            pinchStartY = null
            return
        }

        val action = GestureConfig.MAPPINGS[res.gesture] ?: PhoneAction.NONE

        // Continuous pinch volume control
        if (res.gesture == HandGesture.PINCH && action == PhoneAction.VOLUME_CONTROL && res.pinchY != null) {
            if (pinchStartY == null) {
                pinchStartY = res.pinchY
                pinchStartVolume = service.getVolumePercent()
            } else {
                val deltaY = pinchStartY!! - res.pinchY
                val newVol = (pinchStartVolume + deltaY * 140f * GestureConfig.VOLUME_SENSITIVITY).toInt()
                service.setVolumePercent(newVol)
            }
            return
        } else {
            pinchStartY = null
        }

        if (res.gesture != heldGesture) {
            heldGesture = res.gesture
            holdStartMs = now
            return
        }

        if (now - holdStartMs >= GestureConfig.HOLD_MS &&
            now - lastTriggerMs >= GestureConfig.COOLDOWN_MS
        ) {
            service.performAction(action)
            lastTriggerMs = now
            holdStartMs = now + 250L
        }
    }

    private fun startCameraAnalysis() {
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            val cameraProvider = providerFuture.get()
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()

            analysis.setAnalyzer(cameraExecutor) { proxy: ImageProxy ->
                val bitmap = proxy.toBitmap()
                val mpImage = BitmapImageBuilder(bitmap).build()
                handLandmarker?.detectAsync(mpImage, SystemClock.uptimeMillis())
                proxy.close()
            }

            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_FRONT_CAMERA, analysis)
        }, ContextCompat.getMainExecutor(this))
    }

    private fun createNotification(): Notification {
        val channelId = "eshara_gesture_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "خدمة التحكم بالإيماءات",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("إشارة يعمل في الخلفية")
            .setContentText("جاهز للتحكم بالريلز والصوت عبر حركات اليد")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        handLandmarker?.close()
        cameraExecutor.shutdown()
        super.onDestroy()
    }
}
