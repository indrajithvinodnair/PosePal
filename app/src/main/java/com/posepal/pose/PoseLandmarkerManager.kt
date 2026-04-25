package com.posepal.pose

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker.PoseLandmarkerOptions
import com.posepal.model.PoseLandmark
import com.posepal.model.PoseResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Wraps MediaPipe's PoseLandmarker for use with CameraX ImageAnalysis frames.
 *
 * THREADING:
 *   - [detect] is called on the CameraX analysis thread (background)
 *   - Results are published via [poseResult] StateFlow, collected on the UI thread
 *
 * SETUP:
 *   The MediaPipe model file (pose_landmarker_lite.task) must be placed in
 *   app/src/main/assets/ — see README for download instructions.
 *   Lite model (~9MB) is recommended for real-time use on mid-range phones.
 *
 * PRIVACY:
 *   All processing happens on-device. No frames are ever sent to a network.
 */
class PoseLandmarkerManager(private val context: Context) {

    companion object {
        // Download from:
        // https://storage.googleapis.com/mediapipe-models/pose_landmarker/pose_landmarker_lite/float16/latest/pose_landmarker_lite.task
        private const val MODEL_ASSET = "pose_landmarker_lite.task"

        // MediaPipe landmark indices for the body points we care about
        private const val IDX_NOSE            = 0
        private const val IDX_LEFT_SHOULDER   = 11
        private const val IDX_RIGHT_SHOULDER  = 12
        private const val IDX_LEFT_ELBOW      = 13
        private const val IDX_RIGHT_ELBOW     = 14
        private const val IDX_LEFT_WRIST      = 15
        private const val IDX_RIGHT_WRIST     = 16
        private const val IDX_LEFT_HIP        = 23
        private const val IDX_RIGHT_HIP       = 24
        private const val IDX_LEFT_KNEE       = 25
        private const val IDX_RIGHT_KNEE      = 26
        private const val IDX_LEFT_ANKLE      = 27
        private const val IDX_RIGHT_ANKLE     = 28
    }

    private var landmarker: PoseLandmarker? = null

    private val _poseResult = MutableStateFlow<PoseResult?>(null)
    val poseResult: StateFlow<PoseResult?> = _poseResult

    // Track if model file is present — if not, pose detection is silently disabled
    private var modelAvailable = false

    init {
        setupLandmarker()
    }

    private fun setupLandmarker() {
        try {
            // Confirm asset exists before initialising
            context.assets.open(MODEL_ASSET).close()
            modelAvailable = true

            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(MODEL_ASSET)
                .build()

            val options = PoseLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.IMAGE)   // Synchronous per-frame mode
                .setNumPoses(1)                      // One person at a time
                .setMinPoseDetectionConfidence(0.5f)
                .setMinTrackingConfidence(0.5f)
                .build()

            landmarker = PoseLandmarker.createFromOptions(context, options)

        } catch (e: Exception) {
            // Model file not yet downloaded — app runs without pose overlay
            // README instructs users to download the model asset
            modelAvailable = false
            e.printStackTrace()
        }
    }

    /**
     * Called from CameraX ImageAnalysis on the analysis background thread.
     * Converts the [ImageProxy] frame to a Bitmap, runs inference, publishes result.
     */
    fun detect(imageProxy: ImageProxy) {
        if (!modelAvailable || landmarker == null) {
            imageProxy.close()
            return
        }

        val bitmap = imageProxy.toBitmap().rotate(imageProxy.imageInfo.rotationDegrees.toFloat())
        val mpImage = BitmapImageBuilder(bitmap).build()

        val result = landmarker?.detect(mpImage)
        val landmarks = result?.landmarks()?.firstOrNull()

        if (landmarks != null) {
            _poseResult.value = PoseResult(
                nose          = landmarks.getOrNull(IDX_NOSE)?.let          { PoseLandmark(it.x(), it.y(), it.visibility().orElse(1f)) },
                leftShoulder  = landmarks.getOrNull(IDX_LEFT_SHOULDER)?.let  { PoseLandmark(it.x(), it.y(), it.visibility().orElse(1f)) },
                rightShoulder = landmarks.getOrNull(IDX_RIGHT_SHOULDER)?.let { PoseLandmark(it.x(), it.y(), it.visibility().orElse(1f)) },
                leftElbow     = landmarks.getOrNull(IDX_LEFT_ELBOW)?.let     { PoseLandmark(it.x(), it.y(), it.visibility().orElse(1f)) },
                rightElbow    = landmarks.getOrNull(IDX_RIGHT_ELBOW)?.let    { PoseLandmark(it.x(), it.y(), it.visibility().orElse(1f)) },
                leftWrist     = landmarks.getOrNull(IDX_LEFT_WRIST)?.let     { PoseLandmark(it.x(), it.y(), it.visibility().orElse(1f)) },
                rightWrist    = landmarks.getOrNull(IDX_RIGHT_WRIST)?.let    { PoseLandmark(it.x(), it.y(), it.visibility().orElse(1f)) },
                leftHip       = landmarks.getOrNull(IDX_LEFT_HIP)?.let       { PoseLandmark(it.x(), it.y(), it.visibility().orElse(1f)) },
                rightHip      = landmarks.getOrNull(IDX_RIGHT_HIP)?.let      { PoseLandmark(it.x(), it.y(), it.visibility().orElse(1f)) },
                leftKnee      = landmarks.getOrNull(IDX_LEFT_KNEE)?.let      { PoseLandmark(it.x(), it.y(), it.visibility().orElse(1f)) },
                rightKnee     = landmarks.getOrNull(IDX_RIGHT_KNEE)?.let     { PoseLandmark(it.x(), it.y(), it.visibility().orElse(1f)) },
                leftAnkle     = landmarks.getOrNull(IDX_LEFT_ANKLE)?.let     { PoseLandmark(it.x(), it.y(), it.visibility().orElse(1f)) },
                rightAnkle    = landmarks.getOrNull(IDX_RIGHT_ANKLE)?.let    { PoseLandmark(it.x(), it.y(), it.visibility().orElse(1f)) },
            )
        } else {
            _poseResult.value = null
        }

        imageProxy.close()
    }

    fun close() {
        landmarker?.close()
        landmarker = null
    }

    // ── Bitmap helpers ────────────────────────────────────────────────────────

    private fun Bitmap.rotate(degrees: Float): Bitmap {
        if (degrees == 0f) return this
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
    }
}
