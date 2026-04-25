package com.posepal.recommendation

import com.posepal.model.PoseLandmark

data class PoseTemplate(
    val id: String,
    val name: String,
    val sceneTags: List<String>,
    val camera: String,
    val difficulty: String,
    val landmarks: Map<String, PoseLandmark>,
    val nudgeHints: Map<String, String> = emptyMap()
)

object SceneTag {
    const val SELFIE   = "selfie"
    const val PORTRAIT = "portrait"
    const val OUTDOOR  = "outdoor"
    const val INDOOR   = "indoor"
    const val BEACH    = "beach"
    const val URBAN    = "urban"
    const val GROUP    = "group"
    const val ACTION   = "action"
    const val FORMAL   = "formal"
}