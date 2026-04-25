package com.posepal.ui.camera

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.posepal.ui.theme.*

/**
 * Floating encouragement toast shown over the camera viewfinder.
 * Appears with a fade+slide-up, disappears with fade+slide-up.
 * Positioned in the lower-middle of the screen above the controls.
 */
@Composable
fun EncouragementToast(
    message: String?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = message != null,
            enter = fadeIn(tween(300)) + slideInVertically(
                animationSpec = tween(300),
                initialOffsetY = { it / 2 }
            ),
            exit = fadeOut(tween(400)) + slideOutVertically(
                animationSpec = tween(400),
                targetOffsetY = { -it / 3 }
            )
        ) {
            if (message != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(DarkBackground.copy(alpha = 0.82f))
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    Text(
                        text      = message,
                        color     = TextPrimary,
                        fontSize  = 15.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        lineHeight = 21.sp
                    )
                }
            }
        }
    }
}

/**
 * Locked indicator — subtle gold glow ring around the shutter when pose is matched.
 * Shows as a pulsing border effect.
 */
@Composable
fun AlignmentScoreBar(
    score: Float,
    modifier: Modifier = Modifier
) {
    val color = when {
        score >= 0.85f -> AccentGreen
        score >= 0.55f -> AccentAmber
        score >  0.1f  -> AccentRed
        else           -> TextHint
    }

    val label = when {
        score >= 0.85f -> "Perfect ✓"
        score >= 0.55f -> "Almost"
        score >  0.1f  -> "Getting there"
        else           -> "Step into frame"
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(DarkBackground.copy(alpha = 0.7f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(color)
        )
        Text(
            text     = label,
            color    = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
