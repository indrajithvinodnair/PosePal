package com.posepal.ui.camera

import android.content.Context
import android.net.Uri
import androidx.camera.core.ImageProxy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.posepal.data.PreferencesRepository
import com.posepal.encouragement.EncouragementEngine
import com.posepal.pose.AlignmentScorer
import com.posepal.pose.PoseLandmarkerManager
import com.posepal.model.PoseResult
import com.posepal.recommendation.PoseLibrary
import com.posepal.recommendation.PoseRecommender
import com.posepal.recommendation.PoseTemplate
import com.posepal.recommendation.SceneLabeler
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * ViewModel for the camera screen.
 * Owns the lifecycle of all active subsystems:
 *   - [PoseLandmarkerManager]  (MediaPipe pose detection)
 *   - [SceneLabeler]           (ML Kit scene classification)
 *   - [PoseRecommender]        (scene → template selection)
 *   - [AlignmentScorer]        (score current vs target)
 *   - [EncouragementEngine]    (timing + Claude API + offline bank)
 *
 * Exposes [UiState] as a single StateFlow for the composable to collect.
 */
class CameraViewModel(
    context: Context,
    apiKey: String
) : ViewModel() {

    data class UiState(
        val isFrontCamera: Boolean = true,
        val aiPoseActive: Boolean = false,
        val currentPose: PoseResult? = null,
        val targetTemplate: PoseTemplate? = null,
        val alignmentResult: AlignmentScorer.AlignmentResult? = null,
        val encouragementLine: String? = null,
        val showCaptureOptIn: Boolean = false,
        val lastSavedUri: Uri? = null
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    val poseLandmarker   = PoseLandmarkerManager(context)
    private val sceneLabeler     = SceneLabeler()
    private val poseLibrary      = PoseLibrary(context)
    private val poseRecommender  = PoseRecommender(poseLibrary)
    private val prefsRepository  = PreferencesRepository(context)

    private val encouragementEngine = EncouragementEngine(
        apiKey = apiKey,
        scope  = viewModelScope
    )

    // One-shot event: tells the Screen to invoke CameraManager.takePicture()
    private val _captureChannel = Channel<Unit>(Channel.CONFLATED)
    val captureEvents: Flow<Unit> = _captureChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            poseLandmarker.poseResult.collect { poseResult ->
                val state = _uiState.value
                if (!state.aiPoseActive || poseResult == null) {
                    _uiState.update { it.copy(currentPose = poseResult, alignmentResult = null) }
                    return@collect
                }

                val target    = state.targetTemplate
                val alignment = if (target != null) AlignmentScorer.score(poseResult, target) else null

                _uiState.update { it.copy(currentPose = poseResult, alignmentResult = alignment) }

                if (alignment != null && target != null) {
                    encouragementEngine.onAlignmentUpdate(
                        score        = alignment.score,
                        poseName     = target.name,
                        weakestJoint = alignment.weakestJoint
                    )
                }
            }
        }

        viewModelScope.launch {
            encouragementEngine.currentLine.collect { line ->
                _uiState.update { it.copy(encouragementLine = line) }
            }
        }
    }

    // ── Frame processing ──────────────────────────────────────────────────────

    /**
     * Called from CameraManager's analysis thread for every camera frame.
     * [SceneLabeler] throttles itself to ~1 inference per 1.5 s.
     * [PoseLandmarkerManager.detect] runs MediaPipe and closes the [imageProxy].
     */
    fun processFrame(imageProxy: ImageProxy) {
        sceneLabeler.analyze(imageProxy)   // throttled; does NOT close imageProxy
        poseLandmarker.detect(imageProxy)  // runs inference, then closes imageProxy
    }

    // ── Camera / pose controls ────────────────────────────────────────────────

    fun toggleCamera() {
        _uiState.update { it.copy(isFrontCamera = !it.isFrontCamera) }
        if (_uiState.value.aiPoseActive) refreshRecommendation()
    }

    fun toggleAiPose() {
        val nowActive = !_uiState.value.aiPoseActive
        _uiState.update { it.copy(aiPoseActive = nowActive) }
        if (nowActive) refreshRecommendation()
    }

    fun nextPose() {
        val state       = _uiState.value
        val newTemplate = poseRecommender.recommend(
            sceneLabels   = sceneLabeler.labels.value,
            isFrontCamera = state.isFrontCamera,
            forceRefresh  = true
        )
        encouragementEngine.resetForNewPose()
        _uiState.update { it.copy(targetTemplate = newTemplate) }
    }

    // ── Shutter / capture ─────────────────────────────────────────────────────

    /**
     * Called when the shutter button is tapped.
     * Checks the camera-roll opt-in preference and either triggers capture immediately
     * or shows the opt-in sheet.
     */
    fun onShutterTap() {
        viewModelScope.launch {
            val optedIn = prefsRepository.isCameraRollOptIn.first()
            if (optedIn) {
                _captureChannel.trySend(Unit)
            } else {
                _uiState.update { it.copy(showCaptureOptIn = true) }
            }
        }
    }

    /** Called after the user grants permission and confirms the opt-in sheet. */
    fun confirmCaptureOptIn() {
        viewModelScope.launch {
            prefsRepository.setCameraRollOptIn(true)
            _uiState.update { it.copy(showCaptureOptIn = false) }
            _captureChannel.trySend(Unit)
        }
    }

    fun dismissCaptureOptIn() {
        _uiState.update { it.copy(showCaptureOptIn = false) }
    }

    /** Called by the Screen after [CameraManager.takePicture] succeeds. */
    fun onCaptureSuccess(uri: Uri) {
        _uiState.update { it.copy(lastSavedUri = uri) }
    }

    // ── Internal ──────────────────────────────────────────────────────────────

    private fun refreshRecommendation() {
        val state    = _uiState.value
        val template = poseRecommender.recommend(
            sceneLabels   = sceneLabeler.labels.value,
            isFrontCamera = state.isFrontCamera,
            forceRefresh  = false
        )
        _uiState.update { it.copy(targetTemplate = template) }
    }

    override fun onCleared() {
        super.onCleared()
        poseLandmarker.close()
        sceneLabeler.close()
    }

    // ── Factory ───────────────────────────────────────────────────────────────

    class Factory(
        private val context: Context,
        private val apiKey: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CameraViewModel(context.applicationContext, apiKey) as T
    }
}
