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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.posepal.ui.theme.*

/**
 * 3-screen onboarding flow shown on first launch.
 *
 * Screen 1 — Welcome: what PosePal does
 * Screen 2 — API key: optional Claude key entry, skip = demo mode
 * Screen 3 — Permissions: plain-English explanation before the OS dialog
 *
 * [onComplete] is called with the entered API key (may be empty string for demo mode).
 */
@Composable
fun OnboardingScreen(onComplete: (apiKey: String) -> Unit) {
    var page by remember { mutableStateOf(0) }
    var apiKey by remember { mutableStateOf("") }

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
                1 -> ApiKeyPage(
                    apiKey       = apiKey,
                    onApiKeyChange = { apiKey = it },
                    onNext       = { page = 2 },
                    onSkip       = { page = 2 }
                )
                2 -> PermissionsPage(onComplete = { onComplete(apiKey) })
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
            repeat(3) { index ->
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
            text = "Your AI hype friend for better photos.\nNo more defaulting to the peace sign.",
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
            FeatureRow(icon = "🦴", text = "Live pose overlay directly on your viewfinder")
            FeatureRow(icon = "🎯", text = "Real-time alignment guide — green means go")
            FeatureRow(icon = "🤩", text = "AI hype friend keeps you loose and laughing")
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

// ── Page 2 — API Key ─────────────────────────────────────────────────────────

@Composable
private fun ApiKeyPage(
    apiKey: String,
    onApiKeyChange: (String) -> Unit,
    onNext: () -> Unit,
    onSkip: () -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var showKey by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = "🤖", fontSize = 64.sp)

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Add your Claude API key",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Powers the live encouragement engine.\nGet a free key at console.anthropic.com",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        OutlinedTextField(
            value = apiKey,
            onValueChange = onApiKeyChange,
            label = { Text("Claude API key", color = TextSecondary) },
            placeholder = { Text("sk-ant-...", color = TextHint) },
            visualTransformation = if (showKey) VisualTransformation.None
                                   else PasswordVisualTransformation(),
            trailingIcon = {
                TextButton(onClick = { showKey = !showKey }) {
                    Text(
                        text = if (showKey) "Hide" else "Show",
                        color = AccentGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = {
                keyboard?.hide()
                if (apiKey.isNotBlank()) onNext()
            }),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor   = AccentGold,
                unfocusedBorderColor = TextSecondary.copy(alpha = 0.25f),
                focusedTextColor     = TextPrimary,
                unfocusedTextColor   = TextPrimary,
                cursorColor          = AccentGold,
                focusedContainerColor   = SurfaceDark,
                unfocusedContainerColor = SurfaceDark,
            ),
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "🔒  Stored only on this device. Never backed up or logged.",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary.copy(alpha = 0.6f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        PosePalButton(
            text = "Continue  →",
            onClick = onNext,
            enabled = apiKey.isNotBlank()
        )

        Spacer(modifier = Modifier.height(14.dp))

        TextButton(onClick = onSkip) {
            Text(
                text = "Skip — use demo mode instead",
                color = TextSecondary,
                fontSize = 14.sp
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Demo mode uses a built-in bank of 40+ encouragement lines.\nYou get the full pose detection experience either way.",
            style = MaterialTheme.typography.labelSmall,
            color = TextHint,
            textAlign = TextAlign.Center
        )
    }
}

// ── Page 3 — Permissions ─────────────────────────────────────────────────────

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
            text = "No surprises.",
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
                icon        = "🌐",
                title       = "Internet",
                description = "Used only to send a small JSON context to Claude for encouragement text. No images. No personal data.",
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
