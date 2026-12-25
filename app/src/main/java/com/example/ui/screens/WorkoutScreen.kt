package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.UserSettings
import com.example.engine.JumpDetectionAnalyzer
import com.example.engine.TrackingStatus
import com.example.engine.VideoRecorderManager
import com.example.ui.ActiveWorkoutState
import com.example.ui.components.FireworksOverlay
import com.example.ui.components.SafetyFatigueDialog
import com.example.ui.components.formatClock
import com.example.ui.theme.BerryRed
import com.example.ui.theme.GreenBright
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.SkyBright
import com.example.ui.theme.SunnyGold
import java.util.concurrent.Executors

@Composable
fun WorkoutScreen(
    state: ActiveWorkoutState,
    settings: UserSettings,
    videoRecorder: VideoRecorderManager,
    onAiJump: () -> Unit,
    onTrackingUpdate: (TrackingStatus, Int, Boolean, com.example.engine.NormalizedSkeleton?) -> Unit,
    onAdjustJumps: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onStartRecording: (Boolean) -> Unit,
    onStopRecording: () -> Unit,
    onVideoError: (String) -> Unit,
    onOpenFatigueDialog: (Boolean) -> Unit,
    onFinishWorkout: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraBindError by remember { mutableStateOf<String?>(null) }
    var pendingAutoRecord by remember { mutableStateOf(settings.videoRecordingEnabled) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPermission = result[Manifest.permission.CAMERA] == true || hasCameraPermission
        hasAudioPermission = result[Manifest.permission.RECORD_AUDIO] == true || hasAudioPermission
    }

    val recordAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        onStartRecording(granted)
    }

    LaunchedEffect(Unit) {
        if (settings.cameraEnabled && !hasCameraPermission) {
            cameraLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    BackHandler {
        onOpenFatigueDialog(true)
    }

    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val analyzer = remember {
        JumpDetectionAnalyzer(
            isActiveProvider = { settings.aiCountingEnabled && !state.isPaused },
            onJumpDetected = onAiJump,
            onTrackingUpdate = onTrackingUpdate
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            analyzer.close()
            analyzerExecutor.shutdown()
        }
    }

    val numberScale by animateFloatAsState(
        targetValue = if (state.showMilestoneFireworks) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
        label = "jumpScale"
    )
    val progress = (state.currentSetJumps.toFloat() / state.targetPerSet.coerceAtLeast(1)).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A2433))
    ) {
        // Real Front Camera Preview + ML Kit Pose Detection + VideoCapture
        if (settings.cameraEnabled && hasCameraPermission) {
            val previewView = remember {
                PreviewView(context).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }

            DisposableEffect(lifecycleOwner, settings.aiCountingEnabled, settings.cameraEnabled) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                var cameraProvider: ProcessCameraProvider? = null
                cameraProviderFuture.addListener({
                    try {
                        cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }
                        val analysis = ImageAnalysis.Builder()
                            .setResolutionSelector(
                                ResolutionSelector.Builder()
                                    .setResolutionStrategy(
                                        ResolutionStrategy(
                                            Size(480, 640),
                                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                        )
                                    )
                                    .build()
                            )
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also { it.setAnalyzer(analyzerExecutor, analyzer) }

                        val videoCapture = videoRecorder.createVideoCapture()
                        val selector = CameraSelector.DEFAULT_FRONT_CAMERA

                        cameraProvider?.unbindAll()
                        try {
                            if (settings.aiCountingEnabled) {
                                cameraProvider?.bindToLifecycle(lifecycleOwner, selector, preview, analysis, videoCapture)
                            } else {
                                cameraProvider?.bindToLifecycle(lifecycleOwner, selector, preview, videoCapture)
                            }
                        } catch (_: IllegalArgumentException) {
                            // Mid-range fallback if all 3 streams exceed hardware limits
                            cameraProvider?.unbindAll()
                            cameraProvider?.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                            onVideoError("Thiết bị này không hỗ trợ đồng thời AI đếm và quay video.")
                        }

                        cameraBindError = null
                        if (pendingAutoRecord && !state.isRecordingVideo) {
                            pendingAutoRecord = false
                            onStartRecording(hasAudioPermission)
                        }
                    } catch (t: Throwable) {
                        cameraBindError = "Không mở được camera trước: ${t.localizedMessage ?: "lỗi thiết bị"}"
                    }
                }, ContextCompat.getMainExecutor(context))

                onDispose {
                    runCatching { cameraProvider?.unbindAll() }
                }
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            // Subtle live AI skeleton overlay
            val skel = state.skeleton
            if (settings.aiCountingEnabled && skel != null && !state.isPaused) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    skel.bones.forEach { (a, b) ->
                        drawLine(
                            color = GreenBright.copy(alpha = 0.72f),
                            start = Offset(a.first * size.width, a.second * size.height),
                            end = Offset(b.first * size.width, b.second * size.height),
                            strokeWidth = 6f,
                            cap = StrokeCap.Round
                        )
                    }
                    skel.points.forEach { (x, y) ->
                        drawCircle(
                            color = SunnyGold.copy(alpha = 0.90f),
                            radius = 9f,
                            center = Offset(x * size.width, y * size.height)
                        )
                    }
                }
            }
        } else {
            // Permission or Camera Off State — Honest UI (never simulates jumps!)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = SkyBright,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (!settings.cameraEnabled) {
                        "Camera đang tắt trong Cài đặt"
                    } else {
                        "Cần quyền camera trước để AI nhận diện nhảy dây"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Video xử lý trực tiếp trên máy, không tải lên mạng. Bạn cũng có thể bấm +1 / -1 để tự đếm.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.80f),
                    textAlign = TextAlign.Center
                )
                if (settings.cameraEnabled && !hasCameraPermission) {
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            cameraLauncher.launch(
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                            )
                        },
                        modifier = Modifier.testTag("grant_camera_button")
                    ) {
                        Text("Cấp quyền Camera")
                    }
                }
            }
        }

        // Top dark scrim for readability
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .background(
                    Brush.verticalGradient(listOf(Color(0xAA000000), Color.Transparent))
                )
        )
        // Bottom dark scrim for readability
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC051924)))
                )
        )

        // Top Bar: Set Pill + REC indicator + Safety button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xCC0F2922)
                ) {
                    Text(
                        text = "Lượt ${state.currentSetIndex}/${state.totalSetsPlanned} • ${formatClock(state.elapsedWorkoutSeconds)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.isRecordingVideo) {
                        Surface(
                            shape = CircleShape,
                            color = if (state.isRecordingPaused) OrangeBright else BerryRed
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.FiberManualRecord,
                                    null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (state.isRecordingPaused) "TẠM DỪNG QUAY" else "REC",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                    }
                    IconButton(
                        onClick = { onOpenFatigueDialog(true) },
                        modifier = Modifier.testTag("safety_fatigue_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = OrangeBright,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.HealthAndSafety, "Báo mệt hoặc đau", tint = Color.White)
                            }
                        }
                    }
                }
            }

            // AI Tracking Status Pill
            val statusBg = when {
                state.isPaused -> OrangeBright.copy(alpha = 0.9f)
                !settings.aiCountingEnabled -> Color(0xCC334155)
                state.trackingStatus == TrackingStatus.JUMPING -> GreenPrimary.copy(alpha = 0.92f)
                state.trackingStatus == TrackingStatus.IDLE -> SkyBright.copy(alpha = 0.90f)
                else -> Color(0xCC1E293B)
            }
            Surface(
                shape = CircleShape,
                color = statusBg,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = when {
                        cameraBindError != null -> cameraBindError!!
                        state.isPaused -> "Đang tạm dừng đếm"
                        !settings.aiCountingEnabled -> "AI đang tắt • Dùng nút -1 / +1"
                        state.cadencePerMinute > 0 && state.trackingStatus == TrackingStatus.JUMPING ->
                            "${state.trackingStatus.message} (${state.cadencePerMinute} nhịp/phút)"
                        else -> state.trackingStatus.message
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // GIGANTIC CENTERED JUMP COUNTER
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "${state.currentSetJumps}",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 112.sp,
                    lineHeight = 112.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = Color.White,
                modifier = Modifier
                    .scale(numberScale)
                    .testTag("live_jump_count")
            )
            Surface(
                shape = CircleShape,
                color = Color(0xCC064E3B)
            ) {
                Text(
                    text = "${state.currentSetJumps}/${state.targetPerSet}",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = SunnyGold,
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp)
                )
            }
        }

        // Bottom Controls Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Progress Bar
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(CircleShape),
                color = GreenBright,
                trackColor = Color.White.copy(alpha = 0.25f)
            )

            // Video toggle + Manual -1 / +1 adjustment
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Record Video toggle button
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (state.isRecordingVideo) BerryRed else Color(0xCC1E293B),
                    modifier = Modifier.testTag("toggle_record_video_btn")
                ) {
                    Button(
                        onClick = {
                            if (state.isRecordingVideo) {
                                onStopRecording()
                            } else {
                                if (!hasCameraPermission) {
                                    cameraLauncher.launch(
                                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                    )
                                } else if (!hasAudioPermission) {
                                    recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    onStartRecording(true)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            if (state.isRecordingVideo) Icons.Rounded.VideocamOff else Icons.Rounded.Videocam,
                            null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (state.isRecordingVideo) "TẮT GHI VIDEO" else "BẬT GHI VIDEO",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                // Manual adjustment -1 / +1
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { onAdjustJumps(-1) },
                        modifier = Modifier.testTag("adjust_minus_one")
                    ) {
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Remove, "Giảm 1 lần", tint = Color(0xFF0F2922))
                            }
                        }
                    }
                    IconButton(
                        onClick = { onAdjustJumps(1) },
                        modifier = Modifier.testTag("adjust_plus_one")
                    ) {
                        Surface(shape = CircleShape, color = SunnyGold, modifier = Modifier.size(44.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, "Tăng 1 lần", tint = Color(0xFF422006))
                            }
                        }
                    }
                }
            }

            // Pause/Resume + Stop
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onTogglePause,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isPaused) GreenBright else SkyBright,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("pause_resume_button")
                ) {
                    Icon(if (state.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (state.isPaused) "TIẾP TỤC" else "TẠM DỪNG",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }

                Button(
                    onClick = onFinishWorkout,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrangeBright,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("stop_workout_button")
                ) {
                    Icon(Icons.Rounded.Stop, null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "KẾT THÚC",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
        }

        // Milestone Fireworks Overlay
        FireworksOverlay(
            visible = state.showMilestoneFireworks,
            bannerText = state.milestoneBannerText,
            modifier = Modifier.fillMaxSize()
        )
    }

    if (state.showSafetyFatigueDialog) {
        SafetyFatigueDialog(
            onContinueLater = {
                onOpenFatigueDialog(false)
                if (!state.isPaused) onTogglePause()
            },
            onStopWorkout = {
                onOpenFatigueDialog(false)
                onFinishWorkout()
            },
            onKeepGoing = { onOpenFatigueDialog(false) }
        )
    }
}
