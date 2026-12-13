package amba.dojo.pulse.vision

import amba.dojo.pulse.TrainingRepository
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import amba.dojo.pulse.tutorial.PunchMotionEngine
import amba.dojo.pulse.tutorial.PunchMotionStage
import amba.dojo.pulse.ui.theme.GoogleSans
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainingScreen(
    initialRoutineIndex: Int? = null,
    customRoutine: TrainingExerciseRoutine? = null,
    onFinishTraining: (TrainingTelemetry) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenTutorial: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var telemetry by remember { mutableStateOf(TrainingTelemetry()) }
    val aiClassifier = remember {
        AIPoseMovementClassifier(
            context = context,
            modelFileName = "boxing_classifier_quantized.tflite",
            labelsFileName = "boxing_classifier_labels.txt"
        )
    }
    val classifier = remember { PunchClassifier(FighterStance.ORTHODOX, aiClassifier) }

    // Guided Dummy Training Routine State
    // Open on the requested routine or the fighter's current program day, with reps scaled to their level & week
    val program by TrainingRepository.programProgress.collectAsState()
    val routines = remember(program.level, program.week, customRoutine) {
        val base = PresetExercises.routinesFor(program.level, program.week)
        if (customRoutine != null) listOf(customRoutine) + base else base
    }
    val currentRoutines by rememberUpdatedState(routines)
    val programDayOffset = if (customRoutine != null) 1 else 0
    val firstLockedDayIdx = if (program.hasCompletedToday()) program.day - 1 else program.day
    fun isLockedProgramIndex(idx: Int): Boolean {
        val dayIdx = idx - programDayOffset
        return dayIdx in firstLockedDayIdx until ProgramProgress.DAYS
    }
    var selectedRoutineIndex by remember {
        mutableIntStateOf(
            if (customRoutine != null) {
                0
            } else {
                val requested = (initialRoutineIndex ?: (program.day - 1)).coerceIn(0, routines.lastIndex)
                if (requested in firstLockedDayIdx until ProgramProgress.DAYS) {
                    (firstLockedDayIdx - 1).coerceAtLeast(0)
                } else {
                    requested
                }
            }
        )
    }
    val currentRoutine = routines[selectedRoutineIndex]
    var currentStepIndex by remember { mutableIntStateOf(0) }
    var currentStepCount by remember { mutableIntStateOf(0) }
    var lastRecordedStrikes by remember { mutableIntStateOf(0) }
    var isRoutineFinished by remember { mutableStateOf(false) }
    var stepNoticeMessage by remember { mutableStateOf<String?>(null) }

    // Auto-clear step completion notice after 3 seconds
    LaunchedEffect(stepNoticeMessage) {
        if (stepNoticeMessage != null) {
            delay(3000L)
            stepNoticeMessage = null
        }
    }

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val poseDetector = remember {
        val options = PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
        PoseDetection.getClient(options)
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
            poseDetector.close()
            aiClassifier.close()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (hasCameraPermission) {
            var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
            var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }

            val imageAnalysis = remember {
                ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build().apply {
                        setAnalyzer(cameraExecutor) { imageProxy ->
                            @androidx.annotation.OptIn(ExperimentalGetImage::class)
                            val mediaImage = imageProxy.image
                            if (mediaImage != null) {
                                val rotation = imageProxy.imageInfo.rotationDegrees
                                // Sensor timestamp of THIS frame (ns → ms). Using wall-clock time at callback
                                // would fold ML Kit's variable latency into dt and corrupt velocities.
                                val frameTimestampMs = imageProxy.imageInfo.timestamp / 1_000_000L
                                val image = InputImage.fromMediaImage(mediaImage, rotation)

                                poseDetector.process(image)
                                    .addOnSuccessListener { pose ->
                                        val isRotated = rotation == 90 || rotation == 270
                                        val width = if (isRotated) imageProxy.height else imageProxy.width
                                        val height = if (isRotated) imageProxy.width else imageProxy.height

                                        val updated = classifier.processPose(pose, width, height, frameTimestampMs)
                                        telemetry = updated

                                        // Progress tracking for guided training exercise
                                        if (updated.totalStrikes > lastRecordedStrikes) {
                                            lastRecordedStrikes = updated.totalStrikes
                                            // This analyzer is created once, so read the selected drill here
                                            val routine = currentRoutines[selectedRoutineIndex]
                                            if (!isRoutineFinished && currentStepIndex < routine.steps.size) {
                                                val step = routine.steps[currentStepIndex]
                                                if (step.matches(updated.lastDetectedPunch)) {
                                                    val newCount = currentStepCount + 1
                                                    if (newCount >= step.targetCount) {
                                                        if (currentStepIndex + 1 < routine.steps.size) {
                                                            currentStepIndex++
                                                            currentStepCount = 0
                                                            stepNoticeMessage = "DRILL STEP COMPLETE! NEXT: ${routine.steps[currentStepIndex].title.uppercase()}"
                                                        } else {
                                                            currentStepCount = step.targetCount
                                                            isRoutineFinished = true
                                                            stepNoticeMessage = "OUTSTANDING! ALL TRAINING TARGETS COMPLETED!"
                                                        }
                                                    } else {
                                                        currentStepCount = newCount
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    .addOnCompleteListener {
                                        imageProxy.close()
                                    }
                            } else {
                                imageProxy.close()
                            }
                        }
                    }
            }

            DisposableEffect(cameraProviderRef) {
                onDispose {
                    cameraProviderRef?.unbindAll()
                }
            }

            LaunchedEffect(previewViewRef, cameraProviderRef) {
                val pv = previewViewRef ?: return@LaunchedEffect
                val cp = cameraProviderRef ?: return@LaunchedEffect
                classifier.resetTrackingState()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(pv.surfaceProvider)
                }
                try {
                    cp.unbindAll()
                    cp.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_FRONT_CAMERA,
                        preview,
                        imageAnalysis
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            // Live Camera Preview
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    previewViewRef = previewView

                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        cameraProviderRef = cameraProviderFuture.get()
                    }, ContextCompat.getMainExecutor(ctx))

                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )

            // Real-Time Skeleton Overlay
            PoseCanvas(
                telemetry = telemetry,
                isFrontCamera = true,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            // Permission Request State
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.Videocam,
                        contentDescription = null,
                        tint = Color(0xFF22D3EE),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        "Camera permission is required for AI Pose Tracking",
                        color = Color.White,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00B8D4))
                    ) {
                        Text("Grant Permission", color = Color.White)
                    }
                }
            }
        }

        // Cyberpunk / Tactical HUD Layer
        TrainingHudOverlay(
            telemetry = telemetry,
            currentRoutine = currentRoutine,
            currentStepIndex = currentStepIndex,
            currentStepCount = currentStepCount,
            isRoutineFinished = isRoutineFinished,
            stepNoticeMessage = stepNoticeMessage,
            onCycleRoutine = {
                var nextIdx = (selectedRoutineIndex + 1) % routines.size
                var guard = 0
                while (isLockedProgramIndex(nextIdx) && guard < routines.size) {
                    nextIdx = (nextIdx + 1) % routines.size
                    guard++
                }
                selectedRoutineIndex = nextIdx
                currentStepIndex = 0
                currentStepCount = 0
                isRoutineFinished = false
                stepNoticeMessage = "DRILL SWITCHED TO: ${routines[selectedRoutineIndex].name.uppercase()}"
            },
            onResetRoutine = {
                currentStepIndex = 0
                currentStepCount = 0
                isRoutineFinished = false
                stepNoticeMessage = "DRILL RESTARTED FROM STEP 1"
            },
            onFinish = { onFinishTraining(telemetry) },
            onBack = onNavigateBack,
            onOpenTutorial = onOpenTutorial
        )
    }
}

@Composable
fun TrainingHudOverlay(
    telemetry: TrainingTelemetry,
    currentRoutine: TrainingExerciseRoutine,
    currentStepIndex: Int,
    currentStepCount: Int,
    isRoutineFinished: Boolean,
    stepNoticeMessage: String?,
    onCycleRoutine: () -> Unit,
    onResetRoutine: () -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit,
    onOpenTutorial: () -> Unit = {}
) {
    val accentRed = Color(0xFF0A2A3B)
    val accentPink = Color(0xFF22D3EE)
    val currentStep = if (currentStepIndex < currentRoutine.steps.size) currentRoutine.steps[currentStepIndex] else null
    var showStepDemo by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top HUD Bar
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(0x88121212), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Live Tracking Status & Detected Punch Strip
            val framingColor = when (telemetry.framingMode) {
                FramingMode.FULL_BODY -> Color(0xFF4CAF50)
                FramingMode.HALF_BODY -> Color(0xFF29B6F6)
                FramingMode.TOO_CLOSE -> Color(0xFFFFB74D)
                FramingMode.NONE -> Color(0xFF9E9E9E)
            }
            val isStrikeNow = telemetry.detectedPunch != PunchType.IDLE && telemetry.detectedPunch != PunchType.GUARD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xBB12121A), RoundedCornerShape(8.dp))
                    .border(
                        1.dp,
                        if (isStrikeNow) accentPink else Color(0x44FFFFFF),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(framingColor.copy(alpha = 0.22f), RoundedCornerShape(4.dp))
                            .border(1.dp, framingColor.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = telemetry.framingMode.label,
                            color = framingColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = GoogleSans
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isStrikeNow) telemetry.detectedPunch.displayName.uppercase() else telemetry.feedbackMessage,
                        color = if (isStrikeNow) accentPink else Color.White,
                        fontSize = 12.sp,
                        fontWeight = if (isStrikeNow) FontWeight.Black else FontWeight.Medium,
                        maxLines = 1
                    )
                }
                Text(
                    text = "${telemetry.totalStrikes} HITS",
                    color = accentPink,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = GoogleSans
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Guided Exercise Target Card (Precision Striking Drill)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xDD0D1524)),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isRoutineFinished) Color(0xFF81C784) else accentPink.copy(alpha = 0.6f)
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (isRoutineFinished) Color(0xFF2E7D32) else accentRed,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    if (isRoutineFinished) "FINISHED" else "STEP ${currentStepIndex + 1}/${currentRoutine.steps.size}",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = GoogleSans
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (isRoutineFinished) "ALL DRILLS COMPLETE" else currentRoutine.subtitle,
                                color = if (isRoutineFinished) Color(0xFF81C784) else accentPink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Inline animated visual demo toggle for the active step
                            if (!isRoutineFinished && currentStep != null) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (showStepDemo) accentPink.copy(alpha = 0.22f) else Color(0x44FFFFFF))
                                        .border(
                                            1.dp,
                                            if (showStepDemo) accentPink else Color(0x55FFFFFF),
                                            RoundedCornerShape(6.dp)
                                        )
                                        .clickable { showStepDemo = !showStepDemo }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showStepDemo) Icons.Default.ExpandLess else Icons.Default.PlayCircleOutline,
                                        contentDescription = "Toggle exercise demo",
                                        tint = if (showStepDemo) accentPink else Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (showStepDemo) "HIDE" else "DEMO",
                                        color = if (showStepDemo) accentPink else Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = GoogleSans
                                    )
                                }
                            }

                            // Cycle routine button
                            IconButton(
                                onClick = onCycleRoutine,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Ganti Drill",
                                    tint = Color.LightGray,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (isRoutineFinished) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    "ALL TRAINING TARGETS COMPLETED!",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    "All drill steps successfully completed with solid technique.",
                                    color = Color(0xFFB0BEC5),
                                    fontSize = 11.sp
                                )
                            }
                        }
                    } else if (currentStep != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = currentStep.title.uppercase(),
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "$currentStepCount / ${currentStep.targetCount}",
                                color = currentStep.badgeColor,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = GoogleSans
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        val stepProgress = (currentStepCount.toFloat() / currentStep.targetCount.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { stepProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = currentStep.badgeColor,
                            trackColor = Color(0xFF1D2D4A)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = currentStep.instruction,
                            color = Color(0xFFCCCCCC),
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )

                        AnimatedVisibility(visible = showStepDemo) {
                            val demoPunches = remember(currentStep.id) {
                                PunchMotionEngine.resolvePreviewPunches(currentStep)
                            }
                            Column(modifier = Modifier.padding(top = 8.dp)) {
                                PunchMotionStage(
                                    punches = demoPunches,
                                    height = 136.dp,
                                    compact = true,
                                    showControls = true,
                                    forceDark = true
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Text(
                                        text = "OPEN FULL TUTORIAL →",
                                        color = accentPink,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = GoogleSans,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable { onOpenTutorial() }
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Temporary step transition notice
                    stepNoticeMessage?.let { notice ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF1B5E20), RoundedCornerShape(4.dp))
                                .padding(vertical = 4.dp, horizontal = 8.dp)
                        ) {
                            Text(
                                text = notice,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }


        // Bottom HUD: Finish Button
        Button(
            onClick = onFinish,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accentRed)
        ) {
            Text(
                "FINISH TRAINING",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
    }
}
