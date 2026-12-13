package amba.dojo.pulse.game

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import amba.dojo.pulse.TrainingRepository
import amba.dojo.pulse.ui.theme.Dojo
import amba.dojo.pulse.vision.AIPoseMovementClassifier
import amba.dojo.pulse.vision.FighterStance
import amba.dojo.pulse.vision.PoseCanvas
import amba.dojo.pulse.vision.PunchClassifier
import amba.dojo.pulse.vision.PunchType
import amba.dojo.pulse.vision.TrainingTelemetry
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val MAX_HEARTS = 5

private data class EnemyArchetype(
    val title: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val maxHp: Int,
    val attackCooldownMs: Long,
    val windupDurationMs: Long
)

private fun archetypeForRound(round: Int): EnemyArchetype {
    val tier = (round - 1) % 5
    val hp = 100 + (round - 1) * 35
    val cooldown = (6200L - (round - 1) * 320L).coerceAtLeast(3000L)
    val windup = (2300L - (round - 1) * 90L).coerceAtLeast(1350L)
    return when (tier) {
        0 -> EnemyArchetype("NEON ROOKIE", Color(0xFF22D3EE), Color(0xFF0284C7), hp, cooldown, windup)
        1 -> EnemyArchetype("IRON STRIKER", Color(0xFFFFB74D), Color(0xFFD97706), hp, cooldown, windup)
        2 -> EnemyArchetype("CYBER PHANTOM", Color(0xFFC084FC), Color(0xFF7C3AED), hp, cooldown, windup)
        3 -> EnemyArchetype("CRIMSON TITAN", Color(0xFFFB7185), Color(0xFFE11D48), hp, cooldown, windup)
        else -> EnemyArchetype("APEX BOSS MK-${(round / 5).coerceAtLeast(1)}", Color(0xFFFACC15), Color(0xFFEA580C), hp + 30, cooldown, windup)
    }
}

private enum class WeakSpotTarget(
    val label: String,
    val color: Color,
    val zoneX: Float, // normalized offset from enemy center (-1..1)
    val zoneY: Float  // normalized vertical zone on enemy (-1 = head, 0 = chin/chest, +0.4 = body)
) {
    JAB("JAB", Color(0xFF64B5F6), -0.18f, -0.58f),
    STRIKE("CROSS", Color(0xFFFFB74D), 0.18f, -0.55f),
    LEFT_HOOK("LEFT HOOK", Color(0xFFBA68C8), -0.45f, -0.52f),
    RIGHT_HOOK("RIGHT HOOK", Color(0xFF81C784), 0.45f, -0.52f),
    UPPERCUT("UPPERCUT", Color(0xFFFF8A80), 0.0f, -0.22f);

    fun matches(punch: PunchType): Boolean = when (this) {
        JAB -> punch == PunchType.JAB
        STRIKE -> punch == PunchType.STRIKE
        LEFT_HOOK -> punch == PunchType.LEFT_HOOK
        RIGHT_HOOK -> punch == PunchType.RIGHT_HOOK
        UPPERCUT -> punch == PunchType.LEFT_UPPERCUT || punch == PunchType.RIGHT_UPPERCUT
    }

    companion object {
        fun randomNext(current: WeakSpotTarget?): WeakSpotTarget {
            val pool = entries.filter { it != current }
            return pool[Random.nextInt(pool.size)]
        }
    }
}

private data class FloatingHitText(
    val id: Long,
    val text: String,
    val color: Color,
    val offsetX: Float,
    val createdAtMs: Long,
    val isBig: Boolean = false
)

private data class HitSpark(
    val id: Long,
    val originX: Float,
    val originY: Float,
    val angleRad: Float,
    val speed: Float,
    val color: Color,
    val createdAtMs: Long
)

private enum class EnemyPhase {
    ACTIVE,
    WINDUP,
    KO_INTERMISSION
}

/**
 * Endless camera-tracked boxing arcade game ("Shadow KO").
 * Players fight endless waves of virtual cyber-boxers using real punches & guard defense.
 */
@Composable
fun ShadowKoGameScreen(
    onFinishGame: (TrainingTelemetry) -> Unit = {},
    onNavigateBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPermission = granted }
    )
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Camera + ML Kit + TFLite pose/punch detection
    var telemetry by remember { mutableStateOf(TrainingTelemetry()) }
    val aiClassifier = remember {
        AIPoseMovementClassifier(
            context = context,
            modelFileName = "boxing_classifier_quantized.tflite",
            labelsFileName = "boxing_classifier_labels.txt"
        )
    }
    val classifier = remember { PunchClassifier(FighterStance.ORTHODOX, aiClassifier) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val poseDetector = remember {
        val options = PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build()
        PoseDetection.getClient(options)
    }

    // Optional arcade sound FX
    var soundEnabled by remember { mutableStateOf(true) }
    val toneGen = remember {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 70)
        } catch (_: Exception) {
            null
        }
    }
    fun playSfx(tone: Int, durationMs: Int) {
        if (!soundEnabled) return
        try {
            toneGen?.startTone(tone, durationMs)
        } catch (_: Exception) {
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
            poseDetector.close()
            aiClassifier.close()
            try {
                toneGen?.release()
            } catch (_: Exception) {
            }
        }
    }

    // ── Game State ───────────────────────────────────────────────────────────
    val bestScore by TrainingRepository.arcadeBestScore.collectAsState()
    val bestRound by TrainingRepository.arcadeBestRound.collectAsState()

    var round by remember { mutableIntStateOf(1) }
    var archetype by remember { mutableStateOf(archetypeForRound(1)) }
    var enemyHp by remember { mutableIntStateOf(archetype.maxHp) }
    var hearts by remember { mutableIntStateOf(MAX_HEARTS) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var maxCombo by remember { mutableIntStateOf(0) }
    var kos by remember { mutableIntStateOf(0) }
    var isGameOver by remember { mutableStateOf(false) }

    var enemyPhase by remember { mutableStateOf(EnemyPhase.ACTIVE) }
    var phaseStartMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastAttackEndMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var weakSpot by remember { mutableStateOf(WeakSpotTarget.JAB) }
    var weakSpotSetMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastHitMs by remember { mutableLongStateOf(0L) }
    var lastHitDir by remember { mutableFloatStateOf(0f) } // -1 left, +1 right, 0 center
    var lastPlayerDamagedMs by remember { mutableLongStateOf(0L) }
    var bannerText by remember { mutableStateOf<String?>("ROUND 1 • FIGHT!") }
    var bannerColor by remember { mutableStateOf(Color(0xFF22D3EE)) }
    var bannerUntilMs by remember { mutableLongStateOf(System.currentTimeMillis() + 1700L) }

    var popups by remember { mutableStateOf<List<FloatingHitText>>(emptyList()) }
    var sparks by remember { mutableStateOf<List<HitSpark>>(emptyList()) }
    var nextId by remember { mutableLongStateOf(1L) }
    var lastProcessedStrikes by remember { mutableIntStateOf(0) }

    fun spawnPopup(text: String, color: Color, offsetX: Float = 0f, isBig: Boolean = false) {
        val id = nextId++
        popups = (popups + FloatingHitText(id, text, color, offsetX, System.currentTimeMillis(), isBig)).takeLast(8)
    }

    fun spawnSparks(originX: Float, originY: Float, color: Color, count: Int = 10) {
        val ts = System.currentTimeMillis()
        val created = (0 until count).map {
            HitSpark(
                id = nextId++,
                originX = originX,
                originY = originY,
                angleRad = Random.nextFloat() * (2f * PI.toFloat()),
                speed = 0.25f + Random.nextFloat() * 0.55f,
                color = color,
                createdAtMs = ts
            )
        }
        sparks = (sparks + created).takeLast(32)
    }

    fun showBanner(text: String, color: Color, durationMs: Long = 1600L) {
        bannerText = text
        bannerColor = color
        bannerUntilMs = System.currentTimeMillis() + durationMs
    }

    fun restartGame() {
        val first = archetypeForRound(1)
        round = 1
        archetype = first
        enemyHp = first.maxHp
        hearts = MAX_HEARTS
        score = 0
        combo = 0
        maxCombo = 0
        kos = 0
        isGameOver = false
        enemyPhase = EnemyPhase.ACTIVE
        val t = System.currentTimeMillis()
        phaseStartMs = t
        lastAttackEndMs = t
        weakSpot = WeakSpotTarget.JAB
        weakSpotSetMs = t
        popups = emptyList()
        sparks = emptyList()
        showBanner("ROUND 1 • FIGHT!", first.primaryColor, 1700L)
    }

    // Keep fresh references for the camera analyzer & game tick
    val currentTelemetry by rememberUpdatedState(telemetry)

    fun handlePlayerPunch(punch: PunchType) {
        if (isGameOver || enemyPhase == EnemyPhase.KO_INTERMISSION) return
        val t = System.currentTimeMillis()

        val isCounter = enemyPhase == EnemyPhase.WINDUP
        val isCrit = weakSpot.matches(punch)

        val baseDmg = when (punch) {
            PunchType.JAB -> 14
            PunchType.STRIKE -> 18
            PunchType.LEFT_HOOK, PunchType.RIGHT_HOOK -> 20
            PunchType.LEFT_UPPERCUT, PunchType.RIGHT_UPPERCUT -> 22
            else -> 14
        }

        val comboBonus = (combo.coerceAtMost(15) * 1)
        val dmg = when {
            isCounter -> ((baseDmg + comboBonus) * 2.1f).toInt()
            isCrit -> ((baseDmg + comboBonus) * 1.85f).toInt()
            else -> baseDmg + comboBonus
        }

        combo++
        if (combo > maxCombo) maxCombo = combo
        val pts = dmg * (1 + (combo / 5))
        score += pts
        TrainingRepository.recordArcadeResult(score, round)

        // Impact direction & juice
        lastHitMs = t
        lastHitDir = when (punch) {
            PunchType.JAB, PunchType.LEFT_HOOK, PunchType.LEFT_UPPERCUT -> 1f
            PunchType.STRIKE, PunchType.RIGHT_HOOK, PunchType.RIGHT_UPPERCUT -> -1f
            else -> 0f
        }
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)

        val hitColor = when {
            isCounter -> Color(0xFFFACC15)
            isCrit -> Color(0xFF22D3EE)
            else -> Color.White
        }
        val label = when {
            isCounter -> "COUNTER! -$dmg"
            isCrit -> "CRIT! -$dmg"
            else -> "-$dmg"
        }
        spawnPopup(label, hitColor, offsetX = (Random.nextFloat() - 0.5f) * 0.35f, isBig = isCounter || isCrit)
        spawnSparks(weakSpot.zoneX * 0.35f, weakSpot.zoneY * 0.25f, hitColor, if (isCounter || isCrit) 16 else 9)

        if (isCounter) {
            // Cancel enemy's incoming attack!
            enemyPhase = EnemyPhase.ACTIVE
            lastAttackEndMs = t
            phaseStartMs = t
            playSfx(ToneGenerator.TONE_PROP_ACK, 110)
        } else if (isCrit) {
            playSfx(ToneGenerator.TONE_PROP_BEEP2, 95)
        } else {
            playSfx(ToneGenerator.TONE_PROP_BEEP, 60)
        }

        if (isCrit || isCounter) {
            weakSpot = WeakSpotTarget.randomNext(weakSpot)
            weakSpotSetMs = t
        }

        val remainingHp = (enemyHp - dmg).coerceAtLeast(0)
        enemyHp = remainingHp

        if (remainingHp <= 0) {
            kos++
            score += 200 * round
            hearts = (hearts + 1).coerceAtMost(MAX_HEARTS)
            TrainingRepository.recordArcadeResult(score, round)
            enemyPhase = EnemyPhase.KO_INTERMISSION
            phaseStartMs = t
            spawnPopup("K.O.! +${200 * round}", Color(0xFFFACC15), isBig = true)
            spawnSparks(0f, -0.2f, archetype.primaryColor, 24)
            showBanner("K.O.! ROUND $round CLEARED!", Color(0xFFFACC15), 2200L)
            playSfx(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 260)
        }
    }

    // Process newly detected punches on the main thread
    LaunchedEffect(telemetry.totalStrikes) {
        if (telemetry.totalStrikes > lastProcessedStrikes) {
            val delta = (telemetry.totalStrikes - lastProcessedStrikes).coerceAtMost(2)
            lastProcessedStrikes = telemetry.totalStrikes
            repeat(delta) {
                handlePlayerPunch(telemetry.lastDetectedPunch)
            }
        }
    }

    // 60 FPS game clock & enemy AI loop
    LaunchedEffect(isGameOver) {
        if (isGameOver) return@LaunchedEffect
        while (!isGameOver) {
            delay(16L)
            val t = System.currentTimeMillis()
            nowMs = t

            // Prune expired popups & sparks
            if (popups.isNotEmpty()) popups = popups.filter { t - it.createdAtMs < 950L }
            if (sparks.isNotEmpty()) sparks = sparks.filter { t - it.createdAtMs < 480L }
            if (bannerText != null && t > bannerUntilMs) bannerText = null

            when (enemyPhase) {
                EnemyPhase.ACTIVE -> {
                    // Rotate weak spot periodically so gameplay stays dynamic
                    if (t - weakSpotSetMs > 4600L) {
                        weakSpot = WeakSpotTarget.randomNext(weakSpot)
                        weakSpotSetMs = t
                    }
                    // Start an enemy attack telegraph
                    if (t - lastAttackEndMs >= archetype.attackCooldownMs) {
                        enemyPhase = EnemyPhase.WINDUP
                        phaseStartMs = t
                        playSfx(ToneGenerator.TONE_SUP_PIP, 90)
                    }
                }
                EnemyPhase.WINDUP -> {
                    if (t - phaseStartMs >= archetype.windupDurationMs) {
                        // Attack resolves! Check if player's guard is up
                        if (currentTelemetry.isGuardActive) {
                            score += 35
                            TrainingRepository.recordArcadeResult(score, round)
                            spawnPopup("BLOCKED! +35", Color(0xFF34D399), isBig = true)
                            playSfx(ToneGenerator.TONE_PROP_NACK, 80)
                        } else {
                            hearts = (hearts - 1).coerceAtLeast(0)
                            combo = 0
                            lastPlayerDamagedMs = t
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            spawnPopup("HIT! GUARD UP!", Color(0xFFE11D48), isBig = true)
                            playSfx(ToneGenerator.TONE_CDMA_ABBR_ALERT, 160)
                            if (hearts <= 0) {
                                isGameOver = true
                                TrainingRepository.recordArcadeResult(score, round)
                            }
                        }
                        enemyPhase = EnemyPhase.ACTIVE
                        lastAttackEndMs = t
                        phaseStartMs = t
                    }
                }
                EnemyPhase.KO_INTERMISSION -> {
                    if (t - phaseStartMs >= 2400L) {
                        val nextRound = round + 1
                        val nextArch = archetypeForRound(nextRound)
                        round = nextRound
                        archetype = nextArch
                        enemyHp = nextArch.maxHp
                        enemyPhase = EnemyPhase.ACTIVE
                        phaseStartMs = t
                        lastAttackEndMs = t
                        weakSpot = WeakSpotTarget.randomNext(weakSpot)
                        weakSpotSetMs = t
                        showBanner("ROUND $nextRound • ${nextArch.title}", nextArch.primaryColor, 1800L)
                    }
                }
            }
        }
    }

    // ── Layout ───────────────────────────────────────────────────────────────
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
                                val frameTimestampMs = imageProxy.imageInfo.timestamp / 1_000_000L
                                val image = InputImage.fromMediaImage(mediaImage, rotation)
                                poseDetector.process(image)
                                    .addOnSuccessListener { pose ->
                                        val isRotated = rotation == 90 || rotation == 270
                                        val width = if (isRotated) imageProxy.height else imageProxy.width
                                        val height = if (isRotated) imageProxy.width else imageProxy.height
                                        telemetry = classifier.processPose(pose, width, height, frameTimestampMs)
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
                onDispose { cameraProviderRef?.unbindAll() }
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

            AndroidView(
                factory = { ctx ->
                    val pv = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    previewViewRef = pv
                    val future = ProcessCameraProvider.getInstance(ctx)
                    future.addListener({
                        cameraProviderRef = future.get()
                    }, ContextCompat.getMainExecutor(ctx))
                    pv
                },
                modifier = Modifier.fillMaxSize()
            )

            // Subtle dark arena vignette over camera so the virtual enemy pops cleanly
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xAA040812),
                                Color(0x55040812),
                                Color(0xBB040812)
                            )
                        )
                    )
            )

            // Subtle user skeleton overlay
            PoseCanvas(
                telemetry = telemetry,
                isFrontCamera = true,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Videocam, contentDescription = null, tint = Color(0xFF22D3EE), modifier = Modifier.size(64.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Camera permission required to play Endless Punch", color = Color.White, fontSize = 14.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00B8D4))
                    ) {
                        Text("Grant Permission", color = Color.White)
                    }
                }
            }
        }

        // Virtual Cyber-Opponent + Sparks + Impact Layer
        val windupProgress = if (enemyPhase == EnemyPhase.WINDUP) {
            ((nowMs - phaseStartMs).toFloat() / archetype.windupDurationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f

        VirtualEnemyCanvas(
            archetype = archetype,
            enemyPhase = enemyPhase,
            windupProgress = windupProgress,
            weakSpot = weakSpot,
            nowMs = nowMs,
            lastHitMs = lastHitMs,
            lastHitDir = lastHitDir,
            sparks = sparks,
            modifier = Modifier.fillMaxSize()
        )

        // Red damage flash when player takes a hit
        val damageFlashAlpha = ((360L - (nowMs - lastPlayerDamagedMs)).coerceAtLeast(0L) / 360f) * 0.45f
        if (damageFlashAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFE11D48).copy(alpha = damageFlashAlpha))
            )
        }

        // Floating damage & combat popups
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            popups.forEach { p ->
                val age = ((nowMs - p.createdAtMs).coerceAtLeast(0L) / 950f).coerceIn(0f, 1f)
                val riseDp = (-40f - age * 110f).dp
                val xDp = (p.offsetX * 160f).dp
                Text(
                    text = p.text,
                    color = p.color.copy(alpha = (1f - age).coerceIn(0f, 1f)),
                    fontFamily = Dojo.Mono,
                    fontSize = if (p.isBig) 22.sp else 17.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.offset(x = xDp, y = riseDp)
                )
            }
        }

        // ── Arcade HUD ───────────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top HUD: controls + Enemy HP + Score
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Close / Exit
                    HudCircleButton(
                        icon = Icons.Default.Close,
                        contentDescription = "Exit",
                        onClick = {
                            if (telemetry.totalStrikes > 0) onFinishGame(telemetry) else onNavigateBack()
                        }
                    )

                    // Round & Score pill
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xCC0B1324))
                            .border(1.dp, archetype.primaryColor.copy(alpha = 0.6f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "R$round",
                            color = archetype.primaryColor,
                            fontFamily = Dojo.Mono,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            "%,d PTS".format(score),
                            color = Color.White,
                            fontFamily = Dojo.Mono,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Sound toggle
                    HudCircleButton(
                        icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = "Toggle Sound",
                        onClick = { soundEnabled = !soundEnabled }
                    )
                }

                // Enemy Name + HP Bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xCC091120))
                        .border(1.dp, archetype.primaryColor.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            archetype.title,
                            color = archetype.primaryColor,
                            fontFamily = Dojo.Mono,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text(
                            "$enemyHp / ${archetype.maxHp} HP",
                            color = Color.White,
                            fontFamily = Dojo.Mono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    val hpFrac = (enemyHp.toFloat() / archetype.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF1E293B))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(hpFrac)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(archetype.secondaryColor, archetype.primaryColor)
                                    )
                                )
                        )
                    }
                }

                // Active Callout: Incoming Attack Warning OR Weak Spot Target
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (enemyPhase == EnemyPhase.WINDUP) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xDDE11D48))
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(
                                "INCOMING! GUARD OR COUNTER!",
                                color = Color.White,
                                fontFamily = Dojo.Mono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    } else if (enemyPhase == EnemyPhase.ACTIVE) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xCC091120))
                                .border(1.dp, weakSpot.color.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(weakSpot.color)
                            )
                            Text(
                                "WEAK SPOT: ${weakSpot.label} (2x)",
                                color = weakSpot.color,
                                fontFamily = Dojo.Mono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    // Combo Pill
                    if (combo >= 2) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xDD7C2D12))
                                .border(1.dp, Color(0xFFFACC15), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = Color(0xFFFACC15), modifier = Modifier.size(15.dp))
                            Text(
                                "${combo}x",
                                color = Color(0xFFFACC15),
                                fontFamily = Dojo.Mono,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }

            // Bottom HUD: Player Hearts, Guard indicator, Punch count, Finish button
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xCC091120))
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Hearts
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (h in 1..MAX_HEARTS) {
                            Icon(
                                imageVector = if (h <= hearts) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = null,
                                tint = if (h <= hearts) Color(0xFFE11D48) else Color(0xFF475569),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Guard status badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = null,
                            tint = if (telemetry.isGuardActive) Color(0xFF34D399) else Color(0xFF64748B),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            if (telemetry.isGuardActive) "GUARD UP" else "GUARD LOW",
                            color = if (telemetry.isGuardActive) Color(0xFF34D399) else Color(0xFF94A3B8),
                            fontFamily = Dojo.Mono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // KOs & Punches
                    Text(
                        "${kos} KO • ${telemetry.totalStrikes} HIT",
                        color = Color(0xFFCBD5E1),
                        fontFamily = Dojo.Mono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = { onFinishGame(telemetry) },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                ) {
                    Text(
                        "FINISH & SAVE PUNCHES (${telemetry.totalStrikes})",
                        color = Color.White,
                        fontFamily = Dojo.Mono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
            }
        }

        // Center Round / KO Banner
        AnimatedVisibility(
            visible = bannerText != null && !isGameOver,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 1.05f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xE6060A12))
                    .border(2.dp, bannerColor, RoundedCornerShape(14.dp))
                    .padding(horizontal = 22.dp, vertical = 14.dp)
            ) {
                Text(
                    text = bannerText ?: "",
                    color = bannerColor,
                    fontFamily = Dojo.Mono,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    letterSpacing = 1.sp
                )
            }
        }

        // Game Over Overlay
        if (isGameOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xDD040812))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF0D1524))
                        .border(1.5.dp, Color(0xFFE11D48), RoundedCornerShape(18.dp))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "KNOCKED OUT!",
                        color = Color(0xFFE11D48),
                        fontFamily = Dojo.Mono,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        "Reached Round $round • Best: R${maxOf(bestRound, round)}",
                        color = Color(0xFF94A3B8),
                        fontFamily = Dojo.Mono,
                        fontSize = 12.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GameOverStat("SCORE", "%,d".format(score), Color(0xFF22D3EE), Modifier.weight(1f))
                        GameOverStat("K.O.s", "$kos", Color(0xFFFACC15), Modifier.weight(1f))
                        GameOverStat("MAX COMBO", "${maxCombo}x", Color(0xFF34D399), Modifier.weight(1f))
                    }

                    Text(
                        "Best Score: %,d • Punches Landed: ${telemetry.totalStrikes}".format(maxOf(bestScore, score)),
                        color = Color(0xFFCBD5E1),
                        fontFamily = Dojo.Mono,
                        fontSize = 11.sp
                    )

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = { restartGame() },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00B8D4))
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PLAY AGAIN", color = Color.White, fontFamily = Dojo.Mono, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { onFinishGame(telemetry) },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                    ) {
                        Text("SAVE & EXIT", color = Color.White, fontFamily = Dojo.Mono, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun HudCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color(0xCC0B1324))
            .border(1.dp, Color(0xFF334155), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun GameOverStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF131E33))
            .border(1.dp, Color(0xFF1D2D4A), RoundedCornerShape(12.dp))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = color, fontFamily = Dojo.Mono, fontSize = 16.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(2.dp))
        Text(label, color = Color(0xFF94A3B8), fontFamily = Dojo.Mono, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * Stylized neon cyber-boxer opponent drawn directly over the live arena feed,
 * complete with bobbing guard, hit recoil, weak-spot reticle, attack telegraph, and impact sparks.
 */
@Composable
private fun VirtualEnemyCanvas(
    archetype: EnemyArchetype,
    enemyPhase: EnemyPhase,
    windupProgress: Float,
    weakSpot: WeakSpotTarget,
    nowMs: Long,
    lastHitMs: Long,
    lastHitDir: Float,
    sparks: List<HitSpark>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val tSec = (nowMs % 60_000L) / 1000f

        val hitAge = ((nowMs - lastHitMs).coerceAtLeast(0L) / 220f).coerceIn(0f, 1f)
        val isHitFlash = (nowMs - lastHitMs) in 0L..160L
        val hitRecoil = (1f - hitAge) * (1f - hitAge)

        val bobX = sin(tSec * 2.4f) * (w * 0.032f)
        val bobY = cos(tSec * 4.8f) * (h * 0.011f)
        val shakeX = if (hitRecoil > 0.01f) lastHitDir * hitRecoil * (w * 0.07f) else 0f
        val koDropY = if (enemyPhase == EnemyPhase.KO_INTERMISSION) h * 0.12f else 0f
        val enemyAlpha = if (enemyPhase == EnemyPhase.KO_INTERMISSION) 0.42f else 0.92f

        val cx = w * 0.5f + bobX + shakeX
        val cy = h * 0.46f + bobY + koDropY
        val unit = minOf(w, h) * 0.28f

        val mainColor = when {
            isHitFlash -> Color.White
            enemyPhase == EnemyPhase.WINDUP -> Color(0xFFE11D48)
            else -> archetype.primaryColor
        }
        val bodyFill = Color(0xFF0A1222).copy(alpha = enemyAlpha * 0.78f)

        // Outer neon aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(mainColor.copy(alpha = 0.28f * enemyAlpha), Color.Transparent),
                center = Offset(cx, cy - unit * 0.1f),
                radius = unit * 1.45f
            ),
            radius = unit * 1.45f,
            center = Offset(cx, cy - unit * 0.1f)
        )

        withTransform({
            rotate(degrees = lastHitDir * hitRecoil * 10f, pivot = Offset(cx, cy + unit * 0.5f))
            scale(
                scaleX = 1f - hitRecoil * 0.06f,
                scaleY = 1f - hitRecoil * 0.06f,
                pivot = Offset(cx, cy)
            )
        }) {
            // Torso trapezoid
            val torso = Path().apply {
                moveTo(cx - unit * 0.62f, cy - unit * 0.05f)
                lineTo(cx + unit * 0.62f, cy - unit * 0.05f)
                lineTo(cx + unit * 0.42f, cy + unit * 0.85f)
                lineTo(cx - unit * 0.42f, cy + unit * 0.85f)
                close()
            }
            drawPath(torso, color = bodyFill)
            drawPath(torso, color = mainColor.copy(alpha = enemyAlpha), style = Stroke(width = 4f))

            // Chest energy core
            drawCircle(
                color = mainColor.copy(alpha = 0.35f * enemyAlpha),
                radius = unit * 0.18f,
                center = Offset(cx, cy + unit * 0.30f)
            )
            drawCircle(
                color = mainColor.copy(alpha = enemyAlpha),
                radius = unit * 0.18f,
                center = Offset(cx, cy + unit * 0.30f),
                style = Stroke(width = 3f)
            )

            // Head / Cyber Helmet
            val headY = cy - unit * 0.58f
            val headR = unit * 0.36f
            drawCircle(color = bodyFill, radius = headR, center = Offset(cx, headY))
            drawCircle(color = mainColor.copy(alpha = enemyAlpha), radius = headR, center = Offset(cx, headY), style = Stroke(width = 4.5f))

            // Glowing visor
            val visorW = headR * 1.25f
            val visorH = headR * 0.34f
            if (enemyPhase == EnemyPhase.KO_INTERMISSION) {
                // X eyes on KO
                val eyeY = headY - headR * 0.04f
                listOf(-headR * 0.35f, headR * 0.35f).forEach { dx ->
                    drawLine(mainColor, Offset(cx + dx - 10f, eyeY - 10f), Offset(cx + dx + 10f, eyeY + 10f), strokeWidth = 4f, cap = StrokeCap.Round)
                    drawLine(mainColor, Offset(cx + dx + 10f, eyeY - 10f), Offset(cx + dx - 10f, eyeY + 10f), strokeWidth = 4f, cap = StrokeCap.Round)
                }
            } else {
                drawRoundRect(
                    color = mainColor.copy(alpha = 0.88f * enemyAlpha),
                    topLeft = Offset(cx - visorW / 2f, headY - visorH / 2f),
                    size = Size(visorW, visorH),
                    cornerRadius = CornerRadius(14f, 14f)
                )
            }

            // Boxing Gloves (bobbing guard; right glove cocks back & enlarges during WINDUP!)
            val gloveR = unit * 0.24f
            val leftGloveX = cx - unit * 0.58f
            val leftGloveY = cy - unit * 0.18f + sin(tSec * 5.2f) * 8f
            val windupScale = if (enemyPhase == EnemyPhase.WINDUP) 1f + windupProgress * 0.45f else 1f
            val rightGloveX = cx + unit * (0.58f + if (enemyPhase == EnemyPhase.WINDUP) windupProgress * 0.18f else 0f)
            val rightGloveY = cy - unit * 0.16f + cos(tSec * 5.2f) * 8f - (if (enemyPhase == EnemyPhase.WINDUP) windupProgress * unit * 0.25f else 0f)

            // Left glove
            drawCircle(color = bodyFill, radius = gloveR, center = Offset(leftGloveX, leftGloveY))
            drawCircle(color = mainColor.copy(alpha = enemyAlpha), radius = gloveR, center = Offset(leftGloveX, leftGloveY), style = Stroke(width = 4f))

            // Right glove (attack hand)
            val rightColor = if (enemyPhase == EnemyPhase.WINDUP) Color(0xFFE11D48) else mainColor
            drawCircle(color = if (enemyPhase == EnemyPhase.WINDUP) Color(0x66E11D48) else bodyFill, radius = gloveR * windupScale, center = Offset(rightGloveX, rightGloveY))
            drawCircle(color = rightColor.copy(alpha = enemyAlpha), radius = gloveR * windupScale, center = Offset(rightGloveX, rightGloveY), style = Stroke(width = if (enemyPhase == EnemyPhase.WINDUP) 6f else 4f))

            // Telegraph countdown ring on attacking glove
            if (enemyPhase == EnemyPhase.WINDUP) {
                val ringRadius = gloveR * (2.6f - windupProgress * 1.4f)
                drawCircle(
                    color = Color(0xFFE11D48).copy(alpha = 0.85f),
                    radius = ringRadius,
                    center = Offset(rightGloveX, rightGloveY),
                    style = Stroke(width = 5f)
                )
            }
        }

        // Weak-Spot Target Reticle (when enemy is active)
        if (enemyPhase == EnemyPhase.ACTIVE) {
            val targetX = cx + weakSpot.zoneX * unit * 0.72f
            val targetY = cy + weakSpot.zoneY * unit * 0.95f
            val pulse = 1f + 0.14f * sin(tSec * 7f)
            val r = unit * 0.25f * pulse
            drawCircle(
                color = weakSpot.color.copy(alpha = 0.18f),
                radius = r,
                center = Offset(targetX, targetY)
            )
            drawCircle(
                color = weakSpot.color.copy(alpha = 0.9f),
                radius = r,
                center = Offset(targetX, targetY),
                style = Stroke(width = 3.5f)
            )
            // Crosshair ticks
            val tick = r * 0.45f
            drawLine(weakSpot.color, Offset(targetX - r - tick, targetY), Offset(targetX - r * 0.55f, targetY), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(weakSpot.color, Offset(targetX + r * 0.55f, targetY), Offset(targetX + r + tick, targetY), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(weakSpot.color, Offset(targetX, targetY - r - tick), Offset(targetX, targetY - r * 0.55f), strokeWidth = 3f, cap = StrokeCap.Round)
            drawLine(weakSpot.color, Offset(targetX, targetY + r * 0.55f), Offset(targetX, targetY + r + tick), strokeWidth = 3f, cap = StrokeCap.Round)
        }

        // Impact shockwave ring
        if (hitRecoil > 0.02f) {
            val waveR = unit * (0.3f + hitAge * 1.25f)
            drawCircle(
                color = Color.White.copy(alpha = (1f - hitAge) * 0.75f),
                radius = waveR,
                center = Offset(cx, cy - unit * 0.25f),
                style = Stroke(width = 5f * (1f - hitAge))
            )
        }

        // Flying impact sparks
        sparks.forEach { s ->
            val age = ((nowMs - s.createdAtMs).coerceAtLeast(0L) / 480f).coerceIn(0f, 1f)
            val dist = age * unit * 1.6f * s.speed
            val sx = cx + s.originX * unit + cos(s.angleRad) * dist
            val sy = cy + s.originY * unit + sin(s.angleRad) * dist
            drawCircle(
                color = s.color.copy(alpha = (1f - age).coerceIn(0f, 1f)),
                radius = (7f * (1f - age * 0.6f)).coerceAtLeast(2f),
                center = Offset(sx, sy)
            )
        }
    }
}
