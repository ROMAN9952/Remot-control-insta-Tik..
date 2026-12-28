package com.eshara.gestures

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.abs
import kotlin.math.hypot

enum class HandGesture {
    POINT_UP, POINT_DOWN, THUMBS_UP, OPEN_PALM, CLOSED_FIST, PINCH, VICTORY
}

enum class PhoneAction {
    NEXT_REEL, PREV_REEL, LIKE, TOGGLE_PLAY,
    VOLUME_CONTROL, VOLUME_UP, VOLUME_DOWN, TOGGLE_MUTE,
    GO_BACK, NONE
}

object GestureConfig {
    const val HOLD_MS: Long = 320L
    const val MIN_CONFIDENCE: Float = 0.65f
    const val COOLDOWN_MS: Long = 750L
    const val VOLUME_SENSITIVITY: Float = 1.50f
    const val HAPTICS_ENABLED: Boolean = true

    val ALLOWED_PACKAGES = setOf(
        "com.zhiliaoapp.musically", // TikTok
        "com.instagram.android", // Instagram
        "com.google.android.youtube", // YouTube
        "com.facebook.katana", // Facebook
    )

    val MAPPINGS: Map<HandGesture, PhoneAction> = mapOf(
        HandGesture.POINT_UP to PhoneAction.NEXT_REEL,
        HandGesture.POINT_DOWN to PhoneAction.PREV_REEL,
        HandGesture.THUMBS_UP to PhoneAction.LIKE,
        HandGesture.OPEN_PALM to PhoneAction.TOGGLE_PLAY,
        HandGesture.CLOSED_FIST to PhoneAction.GO_BACK,
        HandGesture.PINCH to PhoneAction.VOLUME_CONTROL,
        HandGesture.VICTORY to PhoneAction.TOGGLE_MUTE,
    )
}

data class ClassificationResult(
    val gesture: HandGesture?,
    val confidence: Float,
    val pinchY: Float? = null
)

object GestureClassifier {
    private fun dist(a: NormalizedLandmark, b: NormalizedLandmark): Float =
        hypot(a.x() - b.x(), a.y() - b.y())

    private fun isExtended(lm: List<NormalizedLandmark>, tip: Int, pip: Int, mcp: Int): Boolean {
        val w = lm[0]
        return dist(w, lm[tip]) > dist(w, lm[pip]) * 1.12f &&
               dist(w, lm[pip]) > dist(w, lm[mcp]) * 0.92f
    }

    private fun isCurled(lm: List<NormalizedLandmark>, tip: Int, pip: Int): Boolean {
        val w = lm[0]
        return dist(w, lm[tip]) < dist(w, lm[pip]) * 1.04f
    }

    fun classify(lm: List<NormalizedLandmark>): ClassificationResult {
        if (lm.size < 21) return ClassificationResult(null, 0f)

        val palm = maxOf(0.05f, dist(lm[0], lm[9]), dist(lm[5], lm[17]) * 1.1f)
        val pinchDist = dist(lm[4], lm[8]) / palm

        val indexExt = isExtended(lm, 8, 6, 5)
        val middleExt = isExtended(lm, 12, 10, 9)
        val ringExt = isExtended(lm, 16, 14, 13)
        val pinkyExt = isExtended(lm, 20, 18, 17)

        val indexCurled = isCurled(lm, 8, 6)
        val middleCurled = isCurled(lm, 12, 10)
        val ringCurled = isCurled(lm, 16, 14)
        val pinkyCurled = isCurled(lm, 20, 18)

        val thumbExt = dist(lm[4], lm[17]) > dist(lm[3], lm[17]) * 1.08f &&
                       dist(lm[4], lm[5]) > palm * 0.48f

        if (pinchDist < 0.36f) {
            return ClassificationResult(HandGesture.PINCH, 0.92f, (lm[4].y() + lm[8].y()) / 2f)
        }

        val thumbUp = lm[4].y() < lm[3].y() - palm * 0.14f &&
                      lm[4].y() < lm[2].y() - palm * 0.25f &&
                      lm[4].y() < lm[5].y() - palm * 0.08f

        if (thumbUp && indexCurled && middleCurled && ringCurled && pinkyCurled) {
            return ClassificationResult(HandGesture.THUMBS_UP, 0.92f)
        }
        if (indexCurled && middleCurled && ringCurled && pinkyCurled && !thumbUp) {
            return ClassificationResult(HandGesture.CLOSED_FIST, 0.90f)
        }
        if (indexExt && middleExt && ringExt && pinkyExt && thumbExt) {
            return ClassificationResult(HandGesture.OPEN_PALM, 0.94f)
        }
        if (indexExt && middleExt && ringCurled && pinkyCurled) {
            return ClassificationResult(HandGesture.VICTORY, 0.89f)
        }
        if (indexExt && middleCurled && ringCurled && pinkyCurled) {
            val dy = lm[8].y() - lm[5].y()
            val dx = abs(lm[8].x() - lm[5].x())
            if (abs(dy) > dx * 1.15f) {
                return ClassificationResult(
                    if (dy < 0f) HandGesture.POINT_UP else HandGesture.POINT_DOWN,
                    0.90f
                )
            }
        }
        return ClassificationResult(null, 0f)
    }
}
