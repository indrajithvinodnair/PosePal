package com.posepal.camera

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Size
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Wraps the CameraX setup and lifecycle binding.
 *
 * Binds three use-cases per session:
 *   - [Preview]       — live viewfinder
 *   - [ImageAnalysis] — per-frame callback for MediaPipe + ML Kit
 *   - [ImageCapture]  — single-shot photo save via [takePicture]
 *
 * Usage:
 *   val manager = CameraManager(context)
 *   manager.startCamera(previewView, lifecycleOwner, useFrontCamera = true, onFrame = vm::processFrame)
 *   manager.takePicture(contentResolver, onSuccess = { uri -> ... }, onError = { ... })
 *   // on screen exit:
 *   manager.release()
 */
class CameraManager(private val context: Context) {

    private var cameraProvider: ProcessCameraProvider? = null
    private var imageCapture: ImageCapture? = null
    private val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    /**
     * Binds the camera pipeline to the given lifecycle.
     * Safe to call again when switching cameras — unbinds the previous session first.
     *
     * @param onFrame Called on the analysis background thread for each camera frame.
     *                Pass [com.posepal.ui.camera.CameraViewModel.processFrame] here.
     */
    fun startCamera(
        previewView: PreviewView,
        lifecycleOwner: LifecycleOwner,
        useFrontCamera: Boolean,
        onFrame: (ImageProxy) -> Unit = {}
    ) {
        val future = ProcessCameraProvider.getInstance(context)

        future.addListener({
            cameraProvider = future.get()

            val preview = Preview.Builder()
                .build()
                .apply { setSurfaceProvider(previewView.surfaceProvider) }

            val cameraSelector = if (useFrontCamera) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }

            @Suppress("DEPRECATION")
            val imageAnalysis = ImageAnalysis.Builder()
                .setTargetResolution(Size(640, 480))
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .apply { setAnalyzer(analysisExecutor) { imageProxy -> onFrame(imageProxy) } }

            val capture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            imageCapture = capture

            runCatching {
                cameraProvider?.unbindAll()
                cameraProvider?.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageAnalysis,
                    capture
                )
            }.onFailure { e ->
                e.printStackTrace()
            }

        }, ContextCompat.getMainExecutor(context))
    }

    /**
     * Saves a photo to [MediaStore.Images].
     * On Android 10+ uses scoped storage (no permission required).
     * On Android 9 and below the caller must ensure [android.Manifest.permission.WRITE_EXTERNAL_STORAGE]
     * is granted before calling this.
     */
    fun takePicture(
        contentResolver: ContentResolver,
        onSuccess: (Uri) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val capture = imageCapture ?: run {
            onError(IllegalStateException("Camera not ready — startCamera not yet called"))
            return
        }

        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "PosePal_${System.currentTimeMillis()}")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PosePal")
            }
        }

        val outputOptions = ImageCapture.OutputFileOptions
            .Builder(contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            .build()

        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    output.savedUri?.let { onSuccess(it) }
                }
                override fun onError(exc: ImageCaptureException) {
                    onError(exc)
                }
            }
        )
    }

    /** Unbinds all use-cases without shutting down the analysis executor. */
    fun unbind() {
        cameraProvider?.unbindAll()
    }

    /** Unbinds all use-cases and shuts down the analysis thread. Call on screen exit. */
    fun release() {
        unbind()
        analysisExecutor.shutdown()
    }
}
