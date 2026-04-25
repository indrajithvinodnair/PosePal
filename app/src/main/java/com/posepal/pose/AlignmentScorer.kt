package com.posepal.pose

import com.posepal.model.PoseLandmark
import com.posepal.model.PoseResult
import com.posepal.recommendation.PoseTemplate
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

/**
 * Computes an alignment score (0f–1f) between the user's detected pose
 * and the active pose template.
 *
 * ALGORITHM:
 *   1. Extract joint angles for 6 key body segments from both poses
 *   2. Compute normalised angular difference per segment (0=perfect, 1=opposite)
 *   3. Weighted average — upper body segments weighted 2x for selfie poses
 *   4. Return 1 - average_diff so 1.0 = perfect match, 0.0 = completely off
 *
 * Score thresholds used across the app:
 *   >= 0.85  →  LOCKED  (pose matched — trigger shutter glow + celebration)
 *   >= 0.55  →  CLOSE   (almost there — amber overlay + gentle nudge)
 *   <  0.55  →  GUIDING (active nudge mode — red joints + directional hints)
 */
object AlignmentScorer {

    enum class AlignmentState { LOCKED, CLOSE, GUIDING }

    data class AlignmentResult(
        val score: Float,           // 0f–1f
        val state: AlignmentState,
        val weakestJoint: String?   // Which joint is furthest off — used for nudge hints
    )

    /**
     * Score the user's [current] pose against the [target] template.
     * Returns null if there are insufficient landmarks to score.
     */
    fun score(current: PoseResult?, target: PoseTemplate): AlignmentResult? {
        current ?: return null

        // Build angle vectors from both poses
        val currentAngles = extractAngles(current) ?: return null
        val targetAngles  = extractAnglesFromTemplate(target)

        if (currentAngles.size != targetAngles.size) return null

        // Per-joint angular difference, normalised 0–1
        val diffs = currentAngles.zip(targetAngles).map { (c, t) ->
            normaliseAngleDiff(c, t)
        }

        // Weighted average — shoulder/elbow angles count double
        val weights = listOf(2f, 2f, 2f, 2f, 1f, 1f, 1f, 1f) // upper body × 2
        val weightedDiff = diffs.zip(weights).sumOf { (d, w) -> (d * w).toDouble() }.toFloat() /
                           weights.sum()

        val rawScore = 1f - weightedDiff
        val score    = rawScore.coerceIn(0f, 1f)

        val state = when {
            score >= 0.85f -> AlignmentState.LOCKED
            score >= 0.55f -> AlignmentState.CLOSE
            else           -> AlignmentState.GUIDING
        }

        // Identify the worst-performing joint for targeted nudge hints
        val jointNames = listOf(
            "LEFT_SHOULDER", "RIGHT_SHOULDER", "LEFT_ELBOW", "RIGHT_ELBOW",
            "LEFT_WRIST", "RIGHT_WRIST", "LEFT_HIP", "RIGHT_HIP"
        )
        val weakestJoint = diffs.zip(jointNames).maxByOrNull { it.first }
            ?.takeIf { it.first > 0.3f }?.second

        return AlignmentResult(score = score, state = state, weakestJoint = weakestJoint)
    }

    // ── Angle extraction ──────────────────────────────────────────────────────

    /**
     * Extract 8 joint angles from a live [PoseResult].
     * Each angle is the bearing from one landmark to its neighbour.
     */
    private fun extractAngles(pose: PoseResult): List<Float>? {
        val ls = pose.leftShoulder  ?: return null
        val rs = pose.rightShoulder ?: return null
        val le = pose.leftElbow     ?: return null
        val re = pose.rightElbow    ?: return null
        val lw = pose.leftWrist     ?: return null
        val rw = pose.rightWrist    ?: return null
        val lh = pose.leftHip       ?: return null
        val rh = pose.rightHip      ?: return null

        return listOf(
            angle(ls, le),  // left upper arm
            angle(rs, re),  // right upper arm
            angle(le, lw),  // left forearm
            angle(re, rw),  // right forearm
            angle(ls, lh),  // left torso
            angle(rs, rh),  // right torso
            angle(lh, rh),  // hip line
            angle(ls, rs),  // shoulder line
        )
    }

    private fun extractAnglesFromTemplate(template: PoseTemplate): List<Float> {
        fun lm(key: String) = template.landmarks[key]
        val ls = lm("LEFT_SHOULDER")  ?: PoseLandmark(0.35f, 0.35f)
        val rs = lm("RIGHT_SHOULDER") ?: PoseLandmark(0.65f, 0.35f)
        val le = lm("LEFT_ELBOW")     ?: PoseLandmark(0.28f, 0.55f)
        val re = lm("RIGHT_ELBOW")    ?: PoseLandmark(0.72f, 0.55f)
        val lw = lm("LEFT_WRIST")     ?: PoseLandmark(0.22f, 0.72f)
        val rw = lm("RIGHT_WRIST")    ?: PoseLandmark(0.78f, 0.72f)
        val lh = lm("LEFT_HIP")       ?: PoseLandmark(0.40f, 0.65f)
        val rh = lm("RIGHT_HIP")      ?: PoseLandmark(0.60f, 0.65f)

        return listOf(
            angle(ls, le), angle(rs, re), angle(le, lw), angle(re, rw),
            angle(ls, lh), angle(rs, rh), angle(lh, rh), angle(ls, rs),
        )
    }

    // ── Math helpers ──────────────────────────────────────────────────────────

    /** Bearing angle in degrees from point [a] to point [b]. */
    private fun angle(a: PoseLandmark, b: PoseLandmark): Float =
        Math.toDegrees(atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())).toFloat()

    /**
     * Normalised difference between two angles.
     * Returns 0 for identical, 1 for 180° apart.
     */
    private fun normaliseAngleDiff(a: Float, b: Float): Float {
        var diff = abs(a - b) % 360f
        if (diff > 180f) diff = 360f - diff
        return diff / 180f
    }
}
