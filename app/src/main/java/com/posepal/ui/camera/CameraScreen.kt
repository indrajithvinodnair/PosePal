package com.posepal.ui.camera

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.posepal.camera.CameraManager
import com.posepal.pose.PoseOverlayCanvas
import com.posepal.ui.theme.*

/**
 * Main camera screen — full-screen viewfinder with all pose guidance UI layered on top.
 *
 * @param apiKey The Claude API key from DataStore. Empty string = demo / offline mode.
 */
@Composable
fun CameraScreen(apiKey: String) {
    val context        = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val vm: CameraViewModel = viewModel(factory = CameraViewModel.Factory(context, apiKey))
    val uiState by vm.uiState.collectAsStateWithLifecycle()

    val cameraManager = remember { CameraManager(context) }
    val previewView   = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    // Rebind the full camera pipeline only when the direction changes
    DisposableEffect(uiState.isFrontCamera) {
        cameraManager.startCamera(
            previewView    = previewView,
            lifecycleOwner = lifecycleOwner,
            useFrontCamera = uiState.isFrontCamera,
            onFrame        = vm::processFrame
        )
        onDispose { /* startCamera calls unbindAll internally; executor released below */ }
    }

    // Shut down the analysis executor when the screen leaves composition
    DisposableEffect(Unit) {
        onDispose { cameraManager.release() }
    }

    // Observe one-shot capture events emitted by the ViewModel
    LaunchedEffect(vm) {
        vm.captureEvents.collect {
            cameraManager.takePicture(
                contentResolver = context.contentResolver,
                onSuccess       = vm::onCaptureSuccess,
                onError         = { /* camera not ready or save failed — silently ignore */ }
            )
        }
    }

    // Permission launcher for pre-Q devices (Android 9 and below)
    val storagePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) vm.confirmCaptureOptIn()
        else vm.dismissCaptureOptIn()
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {

        // ── Camera Preview ────────────────────────────────────────────────────
        AndroidView(
            factory  = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        // ── Pose skeleton overlay ─────────────────────────────────────────────
        PoseOverlayCanvas(
            targetPose      = uiState.targetTemplate,
            currentPose     = uiState.currentPose,
            alignmentResult = uiState.alignmentResult,
            isActive        = uiState.aiPoseActive,
            modifier        = Modifier.fillMaxSize()
        )

        // ── Top bar ───────────────────────────────────────────────────────────
        TopBar(
            aiPoseActive   = uiState.aiPoseActive,
            onToggleAiPose = vm::toggleAiPose,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )

        // ── Alignment score indicator (visible when AI Pose is on) ────────────
        if (uiState.aiPoseActive && uiState.alignmentResult != null) {
            AlignmentScoreBar(
                score    = uiState.alignmentResult!!.score,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp)
            )
        }

        // ── Encouragement toast ───────────────────────────────────────────────
        EncouragementToast(
            message  = uiState.encouragementLine,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp)
        )

        // ── Bottom controls ───────────────────────────────────────────────────
        BottomControls(
            aiPoseActive  = uiState.aiPoseActive,
            lastSavedUri  = uiState.lastSavedUri,
            onFlipCamera  = vm::toggleCamera,
            onCapture     = vm::onShutterTap,
            onNextPose    = vm::nextPose,
            onOpenGallery = {
                uiState.lastSavedUri?.let { uri ->
                    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION
                    }
                    context.startActivity(intent)
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 32.dp)
        )
    }

    // ── Camera-roll opt-in dialog ─────────────────────────────────────────────
    if (uiState.showCaptureOptIn) {
        AlertDialog(
            onDismissRequest = vm::dismissCaptureOptIn,
            title = { Text("Save to Camera Roll?") },
            text  = { Text("PosePal will save your captured photos to your camera roll.") },
            confirmButton = {
                TextButton(onClick = {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.WRITE_EXTERNAL_STORAGE
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) vm.confirmCaptureOptIn()
                        else storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        vm.confirmCaptureOptIn()
                    }
                }) {
                    Text("Allow")
                }
            },
            dismissButton = {
                TextButton(onClick = vm::dismissCaptureOptIn) {
                    Text("Not now")
                }
            }
        )
    }
}

// ── Top bar ───────────────────────────────────────────────────────────────────

@Composable
private fun TopBar(
    aiPoseActive: Boolean,
    onToggleAiPose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(
                text       = "PosePal",
                color      = AccentGold,
                fontWeight = FontWeight.Bold,
                fontSize   = 15.sp
            )
        }

        AiPoseToggle(active = aiPoseActive, onClick = onToggleAiPose)
    }
}

@Composable
private fun AiPoseToggle(active: Boolean, onClick: () -> Unit) {
    val bgColor by animateColorAsState(
        targetValue   = if (active) AccentGold.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.55f),
        animationSpec = tween(200),
        label         = "pose_toggle_bg"
    )
    val dotColor by animateColorAsState(
        targetValue   = if (active) AccentGreen else TextSecondary.copy(alpha = 0.5f),
        animationSpec = tween(200),
        label         = "pose_toggle_dot"
    )

    TextButton(
        onClick        = onClick,
        modifier       = Modifier.clip(RoundedCornerShape(10.dp)).background(bgColor),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Row(
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text       = "AI Pose",
                color      = if (active) AccentGold else TextSecondary,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                fontSize   = 13.sp
            )
        }
    }
}

// ── Bottom controls ───────────────────────────────────────────────────────────

@Composable
private fun BottomControls(
    aiPoseActive: Boolean,
    lastSavedUri: Uri?,
    onFlipCamera: () -> Unit,
    onCapture: () -> Unit,
    onNextPose: () -> Unit,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically
    ) {
        // Left slot priority: gallery shortcut > next-pose > empty placeholder
        when {
            lastSavedUri != null -> GalleryShortcutButton(onClick = onOpenGallery)
            aiPoseActive         -> NextPoseButton(onClick = onNextPose)
            else                 -> Spacer(modifier = Modifier.size(56.dp))
        }

        ShutterButton(onClick = onCapture)

        CameraFlipButton(onClick = onFlipCamera)
    }
}

@Composable
private fun GalleryShortcutButton(onClick: () -> Unit) {
    Surface(
        onClick  = onClick,
        modifier = Modifier.size(56.dp),
        shape    = CircleShape,
        color    = Color.Black.copy(alpha = 0.45f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = "🖼", fontSize = 22.sp)
        }
    }
}

@Composable
private fun NextPoseButton(onClick: () -> Unit) {
    Surface(
        onClick  = onClick,
        modifier = Modifier.size(56.dp),
        shape    = CircleShape,
        color    = AccentGold.copy(alpha = 0.2f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = "▶", fontSize = 18.sp, color = AccentGold)
        }
    }
}

@Composable
private fun ShutterButton(onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(84.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f))
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
        Surface(
            onClick  = onClick,
            modifier = Modifier.matchParentSize(),
            shape    = CircleShape,
            color    = Color.Transparent
        ) {}
    }
}

@Composable
private fun CameraFlipButton(onClick: () -> Unit) {
    Surface(
        onClick  = onClick,
        modifier = Modifier.size(56.dp),
        shape    = CircleShape,
        color    = Color.Black.copy(alpha = 0.45f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = "🔄", fontSize = 22.sp)
        }
    }
}
