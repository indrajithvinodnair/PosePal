package com.posepal.recommendation

import androidx.camera.core.ImageProxy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Stub implementation — ML Kit image-labeling conflicts with MediaPipe's transitive
 * ML Kit dependency.  Always returns empty labels so PoseRecommender falls back to
 * returning any difficulty-sorted pose for the active camera direction.
 *
 * To restore scene-aware labeling: resolve the MediaPipe ↔ ML Kit version conflict
 * and re-introduce ImageLabeling/ImageLabelerOptions from com.google.mlkit:image-labeling.
 */
class SceneLabeler {

    private val _labels = MutableStateFlow<List<String>>(emptyList())
    val labels: StateFlow<List<String>> = _labels

    fun analyze(imageProxy: ImageProxy) {
        // No-op: imageProxy is closed by PoseLandmarkerManager.detect()
    }

    fun close() {}
}
