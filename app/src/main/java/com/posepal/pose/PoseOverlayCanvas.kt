package com.posepal.pose

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.posepal.model.PoseLandmark
import com.posepal.model.PoseResult
import com.posepal.recommendation.PoseTemplate
import com.posepal.ui.theme.*

/**
 * Transparent Canvas overlay drawn over the CameraX preview.
 *
 * Renders two layers:
 *   1. GHOST SKELETON  — white semi-transparent target pose from the template
 *   2. LIVE SKELETON   — user's detected joints, colour-coded by alignment:
 *                          green  = within 0.15 of target (LOCKED zone)
 *                          amber  = within 0.45 of target (CLOSE zone)
 *                          red    = far from target (GUIDING zone)
 *
 * @param targetPose      The pose template to display as a ghost
 * @param currentPose     MediaPipe detection result for the user's body
 * @param alignmentResult Scored alignment result (drives colours + pulse)
 * @param isActive        If false, nothing is drawn (AI Pose toggle is off)
 */
@Composable
fun PoseOverlayCanvas(
    targetPose: PoseTemplate?,
    currentPose: PoseResult?,
    alignmentResult: AlignmentScorer.AlignmentResult?,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    // Pulse animation when pose is locked ✅
    val pulseAnim = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by pulseAnim.animateFloat(
        initialValue = 0.6f,
        targetValue  = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val isLocked = alignmentResult?.state == AlignmentScorer.AlignmentState.LOCKED

    Canvas(modifier = modifier) {
        if (!isActive) return@Canvas

        // ── Layer 1: Ghost skeleton (target pose) ─────────────────────────────
        if (targetPose != null) {
            drawSkeleton(
                landmarks  = targetPose.landmarks,
                getPoint   = { key ->
                    targetPose.landmarks[key]?.let { Offset(it.x * size.width, it.y * size.height) }
                },
                lineColor  = SkeletonGhost.copy(alpha = 0.45f),
                dotColor   = SkeletonGhost.copy(alpha = 0.6f),
                lineWidth  = 4f,
                dotRadius  = 8f
            )
        }

        // ── Layer 2: Live skeleton (user's current pose) ──────────────────────
        if (currentPose != null) {
            val baseAlpha = if (isLocked) pulseAlpha else 0.9f

            fun jointColor(key: String): Color {
                val currentLm = when (key) {
                    "LEFT_SHOULDER"  -> currentPose.leftShoulder
                    "RIGHT_SHOULDER" -> currentPose.rightShoulder
                    "LEFT_ELBOW"     -> currentPose.leftElbow
                    "RIGHT_ELBOW"    -> currentPose.rightElbow
                    "LEFT_WRIST"     -> currentPose.leftWrist
                    "RIGHT_WRIST"    -> currentPose.rightWrist
                    "LEFT_HIP"       -> currentPose.leftHip
                    "RIGHT_HIP"      -> currentPose.rightHip
                    "LEFT_KNEE"      -> currentPose.leftKnee
                    "RIGHT_KNEE"     -> currentPose.rightKnee
                    "LEFT_ANKLE"     -> currentPose.leftAnkle
                    "RIGHT_ANKLE"    -> currentPose.rightAnkle
                    else             -> currentPose.nose
                } ?: return SkeletonLive.copy(alpha = baseAlpha)

                if (currentLm.visibility < 0.5f) return Color.Transparent

                val targetLm = targetPose?.landmarks?.get(key) ?: return SkeletonLive.copy(alpha = baseAlpha)

                val dist = dist(currentLm.x, currentLm.y, targetLm.x, targetLm.y)
                return when {
                    dist < 0.06f -> SkeletonLive.copy(alpha = baseAlpha)   // green — locked
                    dist < 0.15f -> SkeletonWarn.copy(alpha = baseAlpha)   // amber — close
                    else         -> SkeletonOff.copy(alpha = baseAlpha)    // red — guiding
                }
            }

            drawSkeleton(
                landmarks  = emptyMap(),
                getPoint   = { key ->
                    when (key) {
                        "LEFT_SHOULDER"  -> currentPose.leftShoulder
                        "RIGHT_SHOULDER" -> currentPose.rightShoulder
                        "LEFT_ELBOW"     -> currentPose.leftElbow
                        "RIGHT_ELBOW"    -> currentPose.rightElbow
                        "LEFT_WRIST"     -> currentPose.leftWrist
                        "RIGHT_WRIST"    -> currentPose.rightWrist
                        "LEFT_HIP"       -> currentPose.leftHip
                        "RIGHT_HIP"      -> currentPose.rightHip
                        "LEFT_KNEE"      -> currentPose.leftKnee
                        "RIGHT_KNEE"     -> currentPose.rightKnee
                        "LEFT_ANKLE"     -> currentPose.leftAnkle
                        "RIGHT_ANKLE"    -> currentPose.rightAnkle
                        "NOSE"           -> currentPose.nose
                        else             -> null
                    }?.takeIf { it.visibility >= 0.5f }
                        ?.let { Offset(it.x * size.width, it.y * size.height) }
                },
                lineColor  = SkeletonLive.copy(alpha = baseAlpha * 0.8f),
                dotColor   = Color.Transparent, // dots drawn per-joint below with colour
                lineWidth  = 5f,
                dotRadius  = 0f
            )

            // Draw coloured dots per joint
            SKELETON_JOINTS.forEach { key ->
                val point = when (key) {
                    "LEFT_SHOULDER"  -> currentPose.leftShoulder
                    "RIGHT_SHOULDER" -> currentPose.rightShoulder
                    "LEFT_ELBOW"     -> currentPose.leftElbow
                    "RIGHT_ELBOW"    -> currentPose.rightElbow
                    "LEFT_WRIST"     -> currentPose.leftWrist
                    "RIGHT_WRIST"    -> currentPose.rightWrist
                    "LEFT_HIP"       -> currentPose.leftHip
                    "RIGHT_HIP"      -> currentPose.rightHip
                    "LEFT_KNEE"      -> currentPose.leftKnee
                    "RIGHT_KNEE"     -> currentPose.rightKnee
                    "LEFT_ANKLE"     -> currentPose.leftAnkle
                    "RIGHT_ANKLE"    -> currentPose.rightAnkle
                    else             -> null
                }?.takeIf { it.visibility >= 0.5f } ?: return@forEach

                drawCircle(
                    color  = jointColor(key),
                    radius = if (isLocked) 12f else 9f,
                    center = Offset(point.x * size.width, point.y * size.height)
                )
            }
        }
    }
}

// ── Skeleton drawing helper ───────────────────────────────────────────────────

private val SKELETON_CONNECTIONS = listOf(
    "LEFT_SHOULDER"  to "RIGHT_SHOULDER",
    "LEFT_SHOULDER"  to "LEFT_ELBOW",
    "LEFT_ELBOW"     to "LEFT_WRIST",
    "RIGHT_SHOULDER" to "RIGHT_ELBOW",
    "RIGHT_ELBOW"    to "RIGHT_WRIST",
    "LEFT_SHOULDER"  to "LEFT_HIP",
    "RIGHT_SHOULDER" to "RIGHT_HIP",
    "LEFT_HIP"       to "RIGHT_HIP",
    "LEFT_HIP"       to "LEFT_KNEE",
    "LEFT_KNEE"      to "LEFT_ANKLE",
    "RIGHT_HIP"      to "RIGHT_KNEE",
    "RIGHT_KNEE"     to "RIGHT_ANKLE",
)

private val SKELETON_JOINTS = listOf(
    "LEFT_SHOULDER", "RIGHT_SHOULDER",
    "LEFT_ELBOW", "RIGHT_ELBOW",
    "LEFT_WRIST", "RIGHT_WRIST",
    "LEFT_HIP", "RIGHT_HIP",
    "LEFT_KNEE", "RIGHT_KNEE",
    "LEFT_ANKLE", "RIGHT_ANKLE",
)

private fun DrawScope.drawSkeleton(
    landmarks: Map<String, PoseLandmark>,
    getPoint: (String) -> Offset?,
    lineColor: Color,
    dotColor: Color,
    lineWidth: Float,
    dotRadius: Float
) {
    // Draw connections
    SKELETON_CONNECTIONS.forEach { (a, b) ->
        val pa = getPoint(a) ?: return@forEach
        val pb = getPoint(b) ?: return@forEach
        drawLine(
            color     = lineColor,
            start     = pa,
            end       = pb,
            strokeWidth = lineWidth,
            cap       = StrokeCap.Round
        )
    }

    // Draw joint dots
    if (dotRadius > 0f && dotColor != Color.Transparent) {
        SKELETON_JOINTS.forEach { key ->
            val p = getPoint(key) ?: return@forEach
            drawCircle(color = dotColor, radius = dotRadius, center = p)
        }
    }
}

private fun dist(x1: Float, y1: Float, x2: Float, y2: Float): Float {
    val dx = x1 - x2
    val dy = y1 - y2
    return Math.sqrt((dx * dx + dy * dy).toDouble()).toFloat()
}
