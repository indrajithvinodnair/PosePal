package com.posepal.model

/**
 * A single detected body landmark in normalised coordinates (0f–1f).
 * x=0 is left edge, y=0 is top edge of the camera frame.
 *
 * [visibility] is a confidence score 0f–1f from MediaPipe.
 * Landmarks with visibility < 0.5 are considered unreliable and not drawn.
 */
data class PoseLandmark(
    val x: Float,
    val y: Float,
    val visibility: Float = 1f
)

/**
 * The subset of MediaPipe's 33-point model we use for pose matching and drawing.
 * Named to match MediaPipe's PoseLandmarker.PoseLandmark constants.
 */
data class PoseResult(
    val nose:           PoseLandmark? = null,
    val leftShoulder:   PoseLandmark? = null,
    val rightShoulder:  PoseLandmark? = null,
    val leftElbow:      PoseLandmark? = null,
    val rightElbow:     PoseLandmark? = null,
    val leftWrist:      PoseLandmark? = null,
    val rightWrist:     PoseLandmark? = null,
    val leftHip:        PoseLandmark? = null,
    val rightHip:       PoseLandmark? = null,
    val leftKnee:       PoseLandmark? = null,
    val rightKnee:      PoseLandmark? = null,
    val leftAnkle:      PoseLandmark? = null,
    val rightAnkle:     PoseLandmark? = null,
) {
    /** Returns all non-null landmarks as a flat list for iteration. */
    fun allLandmarks(): List<Pair<String, PoseLandmark>> = listOfNotNull(
        nose?.let          { "nose"          to it },
        leftShoulder?.let  { "leftShoulder"  to it },
        rightShoulder?.let { "rightShoulder" to it },
        leftElbow?.let     { "leftElbow"     to it },
        rightElbow?.let    { "rightElbow"    to it },
        leftWrist?.let     { "leftWrist"     to it },
        rightWrist?.let    { "rightWrist"    to it },
        leftHip?.let       { "leftHip"       to it },
        rightHip?.let      { "rightHip"      to it },
        leftKnee?.let      { "leftKnee"      to it },
        rightKnee?.let     { "rightKnee"     to it },
        leftAnkle?.let     { "leftAnkle"     to it },
        rightAnkle?.let    { "rightAnkle"    to it },
    )
}
