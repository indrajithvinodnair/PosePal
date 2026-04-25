package com.posepal

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.posepal.data.PreferencesRepository
import com.posepal.ui.camera.CameraScreen
import com.posepal.ui.onboarding.OnboardingScreen
import com.posepal.ui.theme.DarkBackground
import com.posepal.ui.theme.PosePalTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefs = PreferencesRepository(applicationContext)

        setContent {
            PosePalTheme {
                PosePalApp(prefs = prefs)
            }
        }
    }
}

/**
 * Root composable — decides whether to show onboarding or the camera screen.
 *
 * Flow:
 *   DataStore loading (null) → blank dark screen (no flash)
 *   Onboarding not done     → OnboardingScreen
 *   Onboarding done         → CameraScreen + request camera permission if needed
 */
@Composable
fun PosePalApp(prefs: PreferencesRepository) {
    val scope = rememberCoroutineScope()

    // Null while DataStore is loading — avoids flashing the wrong screen
    val onboardingDone by prefs.isOnboardingDone.collectAsStateWithLifecycle(initialValue = null)
    val apiKey         by prefs.apiKey.collectAsStateWithLifecycle(initialValue = "")

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* granted: Boolean — CameraX handles the denial gracefully */ }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        when (onboardingDone) {

            // ── Still loading from disk ───────────────────────────────────────
            null -> { /* Blank dark screen — DataStore loads in milliseconds */ }

            // ── First launch: show onboarding ─────────────────────────────────
            false -> {
                OnboardingScreen { enteredApiKey ->
                    scope.launch {
                        prefs.setApiKey(enteredApiKey)
                        prefs.setOnboardingDone(true)
                    }
                    // Request camera permission at end of onboarding
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            }

            // ── Returning user: show camera ───────────────────────────────────
            true -> {
                // Re-request permission on every app open in case it was revoked
                LaunchedEffect(Unit) {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
                CameraScreen(apiKey = apiKey)
            }
        }
    }
}
