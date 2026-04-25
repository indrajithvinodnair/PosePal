package com.posepal.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.posepal.ui.theme.*

/**
 * 2-screen onboarding flow shown on first launch.
 *
 * Screen 1 — Welcome: what PosePal does
 * Screen 2 — Permissions: plain-English explanation before the OS dialog
 */
@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    var page by remember { mutableStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .systemBarsPadding()
    ) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                (slideInHorizontally { it } + fadeIn()) togetherWith
                (slideOutHorizontally { -it } + fadeOut())
            },
            label = "onboarding_page"
        ) { targetPage ->
            when (targetPage) {
                0 -> WelcomePage(onNext = { page = 1 })
                1 -> PermissionsPage(onComplete = onComplete)
            }
        }

        // ── Page indicator ────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(2) { index ->
                val isActive = index == page
                Box(
                    modifier = Modifier
                        .size(if (isActive) 10.dp else 6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) AccentGold
                            else TextSecondary.copy(alpha = 0.35f)
                        )
                )
            }
        }
    }
}

// ── Page 1 — Welcome ─────────────────────────────────────────────────────────

@Composable
private fun WelcomePage(onNext: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "📸", fontSize = 80.sp)

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "PosePal",
            style = MaterialTheme.typography.titleLarge,
            color = AccentGold
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "Your hype friend for better photos.\nNo more defaulting to the peace sign.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Mini feature list
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceDark)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FeatureRow(icon = "👤", text = "Step into a live pose outline on your viewfinder")
            FeatureRow(icon = "🎯", text = "Real-time alignment guide — green means go")
            FeatureRow(icon = "🤩", text = "On-device hype keeps you loose and laughing")
        }

        Spacer(modifier = Modifier.height(40.dp))

        PosePalButton(text = "Let's go  →", onClick = onNext)
    }
}

@Composable
private fun FeatureRow(icon: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = icon, fontSize = 18.sp)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

// ── Page 2 — Permissions ─────────────────────────────────────────────────────

@Composable
private fun PermissionsPage(onComplete: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "🎥", fontSize = 64.sp)

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Here's what we need",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "No surprises. Everything runs on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PermissionCard(
                icon        = "📷",
                title       = "Camera",
                description = "For the live viewfinder and pose detection. Required.",
                optional    = false
            )
            PermissionCard(
                icon        = "🗂️",
                title       = "Camera Roll",
                description = "Only asked if you choose to save a photo. Never accessed otherwise.",
                optional    = true
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        PosePalButton(text = "Allow camera & start", onClick = onComplete)
    }
}

@Composable
private fun PermissionCard(
    icon: String,
    title: String,
    description: String,
    optional: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceDark)
            .padding(16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(text = icon, fontSize = 22.sp, modifier = Modifier.padding(top = 2.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp
                )
                if (optional) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AccentGold.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "opt-in",
                            color = AccentGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                color = TextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}

// ── Shared button component ───────────────────────────────────────────────────

@Composable
fun PosePalButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor         = AccentGold,
            contentColor           = DarkBackground,
            disabledContainerColor = AccentGold.copy(alpha = 0.25f),
            disabledContentColor   = DarkBackground.copy(alpha = 0.4f)
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
    ) {
        Text(
            text       = text,
            fontWeight = FontWeight.Bold,
            fontSize   = 16.sp
        )
    }
}
