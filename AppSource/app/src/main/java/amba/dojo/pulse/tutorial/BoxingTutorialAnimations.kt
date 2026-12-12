package amba.dojo.pulse.tutorial

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import amba.dojo.pulse.ui.theme.Dojo
import amba.dojo.pulse.vision.PunchType
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sin

/** Theme-adaptive color bundle for tutorial Canvas drawings (dark cyber-dojo & Material light). */
private data class StageColors(
    val bgTop: Color,
    val bgBottom: Color,
    val grid: Color,
    val floor: Color,
    val bodyFill: Color,
    val bodyStroke: Color,
    val farLimb: Color,
    val nearLimb: Color,
    val activeGlow: Color,
    val activeCore: Color,
    val guardColor: Color,
    val accentAmber: Color,
    val impactColor: Color,
    val jointCore: Color,
    val badgeBg: Color,
    val badgeBorder: Color,
    val badgeText: Color,
    val badgeMuted: Color
)

@Composable
private fun rememberStageColors(forceDark: Boolean = false): StageColors {
    val isDark = forceDark || Dojo.isDark
    val cyan = Dojo.Cyan
    val cyanSoft = Dojo.CyanSoft
    val emerald = Dojo.Emerald
    val amber = Dojo.Amber
    val magenta = Dojo.Magenta
    val surfaceAlt = Dojo.SurfaceAlt
    val border = if (forceDark && !Dojo.isDark) Color(0xFF1D2D4A) else Dojo.Border
    val text = if (forceDark && !Dojo.isDark) Color(0xFFF1F5F9) else Dojo.Text
    val muted = if (forceDark && !Dojo.isDark) Color(0xFF94A3B8) else Dojo.Muted
    val resolvedCyanSoft = if (forceDark && !Dojo.isDark) Color(0xFF22D3EE) else cyanSoft
    val resolvedEmerald = if (forceDark && !Dojo.isDark) Color(0xFF34D399) else emerald
    val resolvedAmber = if (forceDark && !Dojo.isDark) Color(0xFFFFB74D) else amber
    val resolvedMagenta = if (forceDark && !Dojo.isDark) Color(0xFFE11D48) else magenta

    return remember(
        isDark, cyan, resolvedCyanSoft, resolvedEmerald, resolvedAmber,
        resolvedMagenta, surfaceAlt, border, text, muted
    ) {
        if (isDark) {
            StageColors(
                bgTop = Color(0xFF070F1E),
                bgBottom = Color(0xFF0A1628),
                grid = resolvedCyanSoft.copy(alpha = 0.08f),
                floor = resolvedCyanSoft.copy(alpha = 0.22f),
                bodyFill = Color(0xFF182740),
                bodyStroke = Color(0xFF64748B),
                farLimb = Color(0xFF475569),
                nearLimb = Color(0xFF94A3B8),
                activeGlow = resolvedCyanSoft.copy(alpha = 0.35f),
                activeCore = resolvedCyanSoft,
                guardColor = resolvedEmerald,
                accentAmber = resolvedAmber,
                impactColor = resolvedMagenta,
                jointCore = Color(0xFFF8FAFC),
                badgeBg = Color(0xCC0A1322),
                badgeBorder = border,
                badgeText = text,
                badgeMuted = muted
            )
        } else {
            StageColors(
                bgTop = Color(0xFFEEF3FA),
                bgBottom = Color(0xFFE3ECF8),
                grid = cyan.copy(alpha = 0.09f),
                floor = cyan.copy(alpha = 0.25f),
                bodyFill = Color(0xFFCBD5E1),
                bodyStroke = Color(0xFF475569),
                farLimb = Color(0xFF94A3B8),
                nearLimb = Color(0xFF475569),
                activeGlow = cyan.copy(alpha = 0.25f),
                activeCore = cyanSoft,
                guardColor = emerald,
                accentAmber = amber,
                impactColor = magenta,
                jointCore = Color(0xFFFFFFFF),
                badgeBg = Color(0xE6FFFFFF),
                badgeBorder = border,
                badgeText = text,
                badgeMuted = muted
            )
        }
    }
}

/**
 * Interactive animated punch instruction stage supporting single punches or alternating sequences.
 * Shows the 3/4 Orthodox boxer, live elbow angle arc, glowing strike trajectory, guard lock ring,
 * foot/hip power cues, and optional Play/Pause + 0.5x slow-motion controls.
 */
@Composable
fun PunchMotionStage(
    punches: List<PunchType>,
    modifier: Modifier = Modifier,
    height: Dp = 196.dp,
    compact: Boolean = false,
    showControls: Boolean = true,
    forceDark: Boolean = false
) {
    val safePunches = remember(punches) { punches.ifEmpty { listOf(PunchType.JAB) } }
    var isPlaying by remember { mutableStateOf(true) }
    var slowMotion by remember { mutableStateOf(false) }
    var totalPhase by remember(safePunches) { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, slowMotion, safePunches) {
        if (!isPlaying) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (true) {
            val nowNanos = withFrameNanos { it }
            val dtSec = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
            lastNanos = nowNanos
            val cycleDurationSec = if (slowMotion) 4.4f else 2.2f
            totalPhase = (totalPhase + dtSec / cycleDurationSec) % safePunches.size.toFloat()
        }
    }

    val punchIndex = totalPhase.toInt().coerceIn(0, safePunches.lastIndex)
    val cycleT = totalPhase - punchIndex
    val activePunch = safePunches[punchIndex]
    val spec = remember(activePunch) { PunchMotionEngine.specFor(activePunch) }
    val pose = PunchMotionEngine.evaluatePunchPose(activePunch, cycleT)
    val colors = rememberStageColors(forceDark = forceDark)
    val inTargetAngle = pose.activeElbowAngleDeg in spec.targetAngleRange &&
        (pose.phase == MotionPhase.STRIKE || pose.phase == MotionPhase.IMPACT)

    val stageShape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(stageShape)
            .background(Brush.verticalGradient(listOf(colors.bgTop, colors.bgBottom)))
            .border(1.dp, colors.badgeBorder, stageShape)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = if (compact) 16.dp else 18.dp, bottom = if (compact) 14.dp else 16.dp)
        ) {
            drawStageGrid(colors)
            drawPunchTrajectory(pose, colors)
            drawStylizedBoxer(pose, colors, showAngleArc = true, inTargetAngle = inTargetAngle, showPowerCues = true)
            drawTargetAndImpact(pose, colors)
        }

        // Top-left: Phase pill + active hand tag
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val phaseColor = when (pose.phase) {
                MotionPhase.GUARD, MotionPhase.LOAD -> colors.badgeMuted
                MotionPhase.STRIKE, MotionPhase.IMPACT -> colors.activeCore
                MotionPhase.RETURN -> colors.guardColor
            }
            StagePill(
                text = pose.phase.label,
                accentColor = phaseColor,
                colors = colors
            )
            if (!compact || safePunches.size > 1) {
                StagePill(
                    text = if (pose.activeSide == ActiveSide.LEFT) "LEAD L" else "REAR R",
                    accentColor = colors.badgeText,
                    colors = colors
                )
            }
        }

        // Top-right: Live Elbow Angle readout + Play/Pause & 0.5x controls
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val angleVal = pose.activeElbowAngleDeg.roundToInt()
            StagePill(
                text = if (inTargetAngle) "${angleVal}° ✓" else "${angleVal}°",
                accentColor = if (inTargetAngle) colors.guardColor else colors.badgeText,
                colors = colors
            )
            if (showControls) {
                StageControlButton(
                    active = slowMotion,
                    colors = colors,
                    onClick = { slowMotion = !slowMotion }
                ) {
                    Text(
                        text = if (slowMotion) "0.5x" else "1x",
                        color = if (slowMotion) colors.activeCore else colors.badgeMuted,
                        fontFamily = Dojo.Mono,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                StageControlButton(
                    active = !isPlaying,
                    colors = colors,
                    onClick = { isPlaying = !isPlaying }
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause animation" else "Play animation",
                        tint = if (!isPlaying) colors.activeCore else colors.badgeText,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        // Bottom strip: Key biomechanical cue or recovery confirmation
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val bottomLabel = if (pose.recoveryFlash > 0.35f) {
                "✓ GUARD SNAP ${"%.2f".format(spec.sampleRecoverySec)}s"
            } else {
                spec.keyCue
            }
            val bottomColor = if (pose.recoveryFlash > 0.35f) colors.guardColor else colors.badgeMuted
            Text(
                text = bottomLabel,
                color = bottomColor,
                fontFamily = Dojo.Mono,
                fontSize = if (compact) 8.5.sp else 9.5.sp,
                fontWeight = if (pose.recoveryFlash > 0.35f) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )

            if (!compact) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot("STRIKE", colors.activeCore, colors.badgeMuted)
                    LegendDot("GUARD", colors.guardColor, colors.badgeMuted)
                }
            }
        }
    }
}

@Composable
fun PunchMotionStage(
    punchType: PunchType,
    modifier: Modifier = Modifier,
    height: Dp = 196.dp,
    compact: Boolean = false,
    showControls: Boolean = true,
    forceDark: Boolean = false
) {
    val list = remember(punchType) { listOf(punchType) }
    PunchMotionStage(
        punches = list,
        modifier = modifier,
        height = height,
        compact = compact,
        showControls = showControls,
        forceDark = forceDark
    )
}

/**
 * Tab 0 — Foundation 01: Orthodox Fighting Stance animation.
 * Combines a rhythmic athletic stance bounce with balance line and a top-down foot placement inset.
 */
@Composable
fun OrthodoxStanceAnimation(modifier: Modifier = Modifier) {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.08f)
            last = now
            phase = (phase + dt / 2.6f) % 1f
        }
    }

    val pose = PunchMotionEngine.evaluateStancePose(phase)
    val colors = rememberStageColors()
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(colors.bgTop, colors.bgBottom)))
            .border(1.dp, Dojo.Border, shape)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 18.dp, bottom = 14.dp)
        ) {
            drawStageGrid(colors)

            // Center-of-gravity plumb line (50/50 balance indicator)
            val cgX = pose.pelvis.pos.x * size.width
            val topY = pose.head.pos.y * size.height
            val floorY = size.height * 0.90f
            drawLine(
                color = colors.accentAmber.copy(alpha = 0.55f),
                start = Offset(cgX, topY),
                end = Offset(cgX, floorY),
                strokeWidth = 2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )

            // Shoulder-width stance span arrow on floor
            val rearFootX = pose.rearAnkle.pos.x * size.width
            val leadFootX = pose.leadAnkle.pos.x * size.width
            drawLine(
                color = colors.activeCore.copy(alpha = 0.7f),
                start = Offset(rearFootX, floorY + 4f),
                end = Offset(leadFootX, floorY + 4f),
                strokeWidth = 2.5f,
                cap = StrokeCap.Round
            )
            val pulse = 0.5f + 0.5f * sin(phase * 2f * PI).toFloat()
            drawCircle(
                color = colors.accentAmber.copy(alpha = 0.25f + 0.35f * pulse),
                radius = 10f + 4f * pulse,
                center = Offset(cgX, floorY),
                style = Stroke(width = 2f)
            )

            // Subtle bent-knee highlight rings
            listOf(pose.leadKnee, pose.rearKnee).forEach { knee ->
                drawCircle(
                    color = colors.guardColor.copy(alpha = 0.45f),
                    radius = 9f,
                    center = Offset(knee.pos.x * size.width, knee.pos.y * size.height),
                    style = Stroke(width = 2f)
                )
            }

            drawStylizedBoxer(
                pose = pose,
                colors = colors,
                showAngleArc = false,
                inTargetAngle = false,
                showPowerCues = false,
                highlightGuardOnly = true
            )

            // Right-side Top-Down Foot Placement inset box
            val boxW = size.width * 0.31f
            val boxH = size.height * 0.66f
            val boxLeft = size.width - boxW - 14.dp.toPx()
            val boxTop = (size.height - boxH) / 2f + 6.dp.toPx()
            drawRoundRect(
                color = colors.badgeBg,
                topLeft = Offset(boxLeft, boxTop),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(10.dp.toPx())
            )
            drawRoundRect(
                color = colors.badgeBorder,
                topLeft = Offset(boxLeft, boxTop),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(10.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )

            // Shoulder-width reference guides inside foot inset
            val guideL = boxLeft + boxW * 0.30f
            val guideR = boxLeft + boxW * 0.70f
            drawLine(
                color = colors.grid.copy(alpha = 0.35f),
                start = Offset(guideL, boxTop + 14f),
                end = Offset(guideL, boxTop + boxH - 14f),
                strokeWidth = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
            )
            drawLine(
                color = colors.grid.copy(alpha = 0.35f),
                start = Offset(guideR, boxTop + 14f),
                end = Offset(guideR, boxTop + boxH - 14f),
                strokeWidth = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
            )

            // Lead Left Foot (forward-left, pointing slightly inward ~15°)
            val footShift = sin(phase * 4f * PI).toFloat() * 2.5f
            val leftFootCenter = Offset(guideL, boxTop + boxH * 0.34f + footShift)
            rotate(degrees = 12f, pivot = leftFootCenter) {
                drawRoundRect(
                    color = colors.activeCore,
                    topLeft = Offset(leftFootCenter.x - 7.dp.toPx(), leftFootCenter.y - 14.dp.toPx()),
                    size = Size(14.dp.toPx(), 28.dp.toPx()),
                    cornerRadius = CornerRadius(7.dp.toPx())
                )
            }
            // Rear Right Foot (back-right, angled 45°)
            val rightFootCenter = Offset(guideR, boxTop + boxH * 0.68f - footShift)
            rotate(degrees = 42f, pivot = rightFootCenter) {
                drawRoundRect(
                    color = colors.guardColor,
                    topLeft = Offset(rightFootCenter.x - 7.dp.toPx(), rightFootCenter.y - 14.dp.toPx()),
                    size = Size(14.dp.toPx(), 28.dp.toPx()),
                    cornerRadius = CornerRadius(7.dp.toPx())
                )
            }
            // Center balance dot between footprints
            drawCircle(
                color = colors.accentAmber,
                radius = 3.5.dp.toPx(),
                center = Offset((guideL + guideR) / 2f, boxTop + boxH * 0.51f)
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            StagePill("50 / 50 BALANCE", colors.accentAmber, colors)
            StagePill("KNEES SOFT", colors.guardColor, colors)
        }

        StagePill(
            text = "FOOT STANCE",
            accentColor = colors.activeCore,
            colors = colors,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        )

        Text(
            text = "Lead L forward • Rear R angled 45°",
            color = colors.badgeMuted,
            fontFamily = Dojo.Mono,
            fontSize = 9.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

/**
 * Tab 0 — Foundation 02: Tight Guard & < 0.23s Snap-Back Recovery animation.
 * Demonstrates throwing a crisp strike and snapping immediately back into cheek/rib defense.
 */
@Composable
fun TightGuardAnimation(modifier: Modifier = Modifier) {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.08f)
            last = now
            phase = (phase + dt / 2.2f) % 1f
        }
    }

    val pose = PunchMotionEngine.evaluatePunchPose(PunchType.JAB, phase)
    val colors = rememberStageColors()
    val shape = RoundedCornerShape(12.dp)

    // Simulated recovery stopwatch during return phase
    val recoverySec = when {
        phase < 0.64f -> 0.00f
        phase < 0.84f -> ((phase - 0.64f) / 0.20f) * 0.18f
        else -> 0.18f
    }
    val guardSecured = phase >= 0.80f || phase < 0.27f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(colors.bgTop, colors.bgBottom)))
            .border(1.dp, Dojo.Border, shape)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 18.dp, bottom = 14.dp)
        ) {
            drawStageGrid(colors)

            // Defensive fortress shield arc in front of chin & ribs
            val shieldCenter = Offset(pose.head.pos.x * size.width + 18.dp.toPx(), pose.head.pos.y * size.height + 24.dp.toPx())
            val shieldAlpha = if (guardSecured) 0.55f else 0.22f
            drawArc(
                color = colors.guardColor.copy(alpha = shieldAlpha),
                startAngle = -55f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(shieldCenter.x - 36.dp.toPx(), shieldCenter.y - 44.dp.toPx()),
                size = Size(72.dp.toPx(), 88.dp.toPx()),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Snap-back green arrow from apex back to cheek during return phase
            if (pose.phase == MotionPhase.RETURN && pose.guidePath.size >= 2) {
                val startPx = pose.guidePath.last().toPx(size)
                val endPx = pose.guidePath.first().toPx(size)
                drawLine(
                    color = colors.guardColor,
                    start = startPx,
                    end = endPx,
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                )
                drawArrowHead(startPx, endPx, colors.guardColor, 9.dp.toPx())
            } else {
                drawPunchTrajectory(pose, colors)
            }

            drawStylizedBoxer(
                pose = pose,
                colors = colors,
                showAngleArc = false,
                inTargetAngle = false,
                showPowerCues = false
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            StagePill(
                text = if (guardSecured) "GUARD LOCKED ✓" else "SNAP BACK!",
                accentColor = if (guardSecured) colors.guardColor else colors.accentAmber,
                colors = colors
            )
        }

        StagePill(
            text = if (phase >= 0.64f) "RETURN ${"%.2f".format(recoverySec)}s ✓" else "TARGET < 0.23s",
            accentColor = if (phase >= 0.80f) colors.guardColor else colors.activeCore,
            colors = colors,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        )

        Text(
            text = "Elbows tucked to ribs • Hands snap straight back to chin",
            color = colors.badgeMuted,
            fontFamily = Dojo.Mono,
            fontSize = 9.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

/**
 * Tab 0 — Phone Camera Setup animated blueprint.
 * Visualizes phone height, 1.5–2.0m distance, camera field-of-view cone, and AI skeleton lock-on.
 */
@Composable
fun CameraSetupAnimation(modifier: Modifier = Modifier) {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.08f)
            last = now
            phase = (phase + dt / 2.8f) % 1f
        }
    }

    val colors = rememberStageColors()
    val shape = RoundedCornerShape(12.dp)
    val scanPulse = 0.5f + 0.5f * sin(phase * 2f * PI).toFloat()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(166.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(colors.bgTop, colors.bgBottom)))
            .border(1.dp, Dojo.Border, shape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawStageGrid(colors)

            val floorY = size.height * 0.83f
            drawLine(
                color = colors.floor,
                start = Offset(16.dp.toPx(), floorY),
                end = Offset(size.width - 16.dp.toPx(), floorY),
                strokeWidth = 2f
            )

            // Left: Phone stand + Phone at waist/chest height
            val phoneX = size.width * 0.16f
            val standTopY = size.height * 0.56f
            // Table/Stand
            drawRoundRect(
                color = colors.bodyFill,
                topLeft = Offset(phoneX - 18.dp.toPx(), standTopY),
                size = Size(36.dp.toPx(), floorY - standTopY),
                cornerRadius = CornerRadius(4.dp.toPx())
            )
            drawRoundRect(
                color = colors.bodyStroke,
                topLeft = Offset(phoneX - 18.dp.toPx(), standTopY),
                size = Size(36.dp.toPx(), floorY - standTopY),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = Stroke(width = 1.5f)
            )
            // Phone device tilted slightly upward
            val phoneTopY = standTopY - 26.dp.toPx()
            drawRoundRect(
                color = colors.activeCore,
                topLeft = Offset(phoneX - 5.dp.toPx(), phoneTopY),
                size = Size(10.dp.toPx(), 26.dp.toPx()),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
            val lensPos = Offset(phoneX + 5.dp.toPx(), phoneTopY + 7.dp.toPx())

            // Right: Boxer silhouette standing in frame
            val fighterX = size.width * 0.76f
            val headPos = Offset(fighterX, size.height * 0.25f)
            val shoulderL = Offset(fighterX - 14.dp.toPx(), size.height * 0.37f)
            val shoulderR = Offset(fighterX + 14.dp.toPx(), size.height * 0.37f)
            val hipL = Offset(fighterX - 9.dp.toPx(), size.height * 0.57f)
            val hipR = Offset(fighterX + 9.dp.toPx(), size.height * 0.57f)
            val ankleL = Offset(fighterX - 14.dp.toPx(), floorY)
            val ankleR = Offset(fighterX + 14.dp.toPx(), floorY)
            val elbowL = Offset(fighterX - 20.dp.toPx(), size.height * 0.49f)
            val elbowR = Offset(fighterX + 20.dp.toPx(), size.height * 0.49f)
            val wristL = Offset(fighterX - 12.dp.toPx(), size.height * 0.34f + sin(phase * 4f * PI).toFloat() * 3f)
            val wristR = Offset(fighterX + 12.dp.toPx(), size.height * 0.34f - sin(phase * 4f * PI).toFloat() * 3f)

            // Camera field-of-view cone from phone lens to fighter frame
            val conePath = Path().apply {
                moveTo(lensPos.x, lensPos.y)
                lineTo(fighterX - 30.dp.toPx(), size.height * 0.14f)
                lineTo(fighterX - 30.dp.toPx(), floorY)
                close()
            }
            drawPath(
                path = conePath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        colors.activeCore.copy(alpha = 0.24f),
                        colors.activeCore.copy(alpha = 0.04f)
                    ),
                    startX = lensPos.x,
                    endX = fighterX
                )
            )
            drawLine(colors.activeCore.copy(alpha = 0.45f), lensPos, Offset(fighterX - 30.dp.toPx(), size.height * 0.14f), 1.5f)
            drawLine(colors.activeCore.copy(alpha = 0.45f), lensPos, Offset(fighterX - 30.dp.toPx(), floorY), 1.5f)

            // Scanning vertical wave sweeping across the FOV cone
            val waveX = lensPos.x + (fighterX - 24.dp.toPx() - lensPos.x) * phase
            val waveFrac = ((waveX - lensPos.x) / (fighterX - lensPos.x)).coerceIn(0f, 1f)
            val waveTop = lensPos.y + (size.height * 0.14f - lensPos.y) * waveFrac
            val waveBot = lensPos.y + (floorY - lensPos.y) * waveFrac
            drawLine(
                color = colors.activeCore.copy(alpha = (1f - waveFrac) * 0.7f),
                start = Offset(waveX, waveTop),
                end = Offset(waveX, waveBot),
                strokeWidth = 2.dp.toPx()
            )

            // Framing bounding box around fighter
            val frameTopLeft = Offset(fighterX - 32.dp.toPx(), size.height * 0.14f)
            val frameSize = Size(64.dp.toPx(), floorY - size.height * 0.14f)
            drawRoundRect(
                color = colors.guardColor.copy(alpha = 0.35f + 0.35f * scanPulse),
                topLeft = frameTopLeft,
                size = frameSize,
                cornerRadius = CornerRadius(6.dp.toPx()),
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                )
            )

            // Draw front-facing skeleton inside framing box
            val skelStroke = 3.dp.toPx()
            drawLine(colors.bodyStroke, shoulderL, shoulderR, skelStroke, StrokeCap.Round)
            drawLine(colors.bodyStroke, shoulderL, hipL, skelStroke, StrokeCap.Round)
            drawLine(colors.bodyStroke, shoulderR, hipR, skelStroke, StrokeCap.Round)
            drawLine(colors.bodyStroke, hipL, hipR, skelStroke, StrokeCap.Round)
            drawLine(colors.bodyStroke, hipL, ankleL, skelStroke, StrokeCap.Round)
            drawLine(colors.bodyStroke, hipR, ankleR, skelStroke, StrokeCap.Round)
            drawLine(colors.activeCore, shoulderL, elbowL, skelStroke, StrokeCap.Round)
            drawLine(colors.activeCore, elbowL, wristL, skelStroke, StrokeCap.Round)
            drawLine(colors.activeCore, shoulderR, elbowR, skelStroke, StrokeCap.Round)
            drawLine(colors.activeCore, elbowR, wristR, skelStroke, StrokeCap.Round)
            drawCircle(colors.bodyFill, 9.dp.toPx(), headPos)
            drawCircle(colors.activeCore, 9.dp.toPx(), headPos, style = Stroke(2.dp.toPx()))

            // Pulsing AI lock-on landmark dots
            listOf(shoulderL, shoulderR, elbowL, elbowR).forEach { pt ->
                drawCircle(colors.jointCore, 3.dp.toPx(), pt)
            }
            listOf(wristL, wristR).forEach { w ->
                drawCircle(colors.guardColor.copy(alpha = 0.35f * scanPulse), 9.dp.toPx(), w)
                drawCircle(colors.guardColor, 4.5.dp.toPx(), w)
            }

            // Distance bar (1.5m - 2.0m) along floor
            val distY = floorY + 12.dp.toPx()
            drawLine(colors.accentAmber, Offset(phoneX, distY), Offset(fighterX, distY), 2f)
            drawLine(colors.accentAmber, Offset(phoneX, distY - 4.dp.toPx()), Offset(phoneX, distY + 4.dp.toPx()), 2f)
            drawLine(colors.accentAmber, Offset(fighterX, distY - 4.dp.toPx()), Offset(fighterX, distY + 4.dp.toPx()), 2f)
        }

        StagePill(
            text = "WAIST / CHEST HEIGHT",
            accentColor = colors.activeCore,
            colors = colors,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        )

        StagePill(
            text = "AI LOCK ✓",
            accentColor = colors.guardColor,
            colors = colors,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        )

        StagePill(
            text = "1.5m – 2.0m DISTANCE",
            accentColor = colors.accentAmber,
            colors = colors,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
        )
    }
}

/**
 * Tab 2 — AI Coach HUD live animated simulator.
 * Cycles through Jab → Right Hook → Left Uppercut while updating live Angle, Return Guard,
 * and Form Score gauges in sync with the animated boxer & PoseCanvas-style skeleton overlay.
 */
@Composable
fun AiCoachHudAnimation(modifier: Modifier = Modifier) {
    val demoSequence = remember {
        listOf(PunchType.JAB, PunchType.RIGHT_HOOK, PunchType.LEFT_UPPERCUT)
    }
    var totalPhase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.08f)
            last = now
            totalPhase = (totalPhase + dt / 2.3f) % demoSequence.size.toFloat()
        }
    }

    val idx = totalPhase.toInt().coerceIn(0, demoSequence.lastIndex)
    val cycleT = totalPhase - idx
    val currentPunch = demoSequence[idx]
    val spec = remember(currentPunch) { PunchMotionEngine.specFor(currentPunch) }
    val pose = PunchMotionEngine.evaluatePunchPose(currentPunch, cycleT)
    val colors = rememberStageColors()

    val isStrikeOrImpact = pose.phase == MotionPhase.STRIKE || pose.phase == MotionPhase.IMPACT
    val inTargetAngle = pose.activeElbowAngleDeg in spec.targetAngleRange && isStrikeOrImpact
    val simulatedReturnSec = when {
        cycleT < 0.64f -> spec.sampleRecoverySec
        cycleT < 0.84f -> ((cycleT - 0.64f) / 0.20f) * spec.sampleRecoverySec
        else -> spec.sampleRecoverySec
    }
    val formScore = if (inTargetAngle || pose.recoveryFlash > 0.2f) 96 else 92
    val shape = RoundedCornerShape(12.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(colors.bgTop, colors.bgBottom)))
            .border(1.dp, Dojo.Border, shape)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Simulated live camera top bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(colors.guardColor)
                )
                Text(
                    text = "LIVE AI TRACKER • 60 FPS",
                    color = colors.badgeText,
                    fontFamily = Dojo.Mono,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            StagePill(
                text = if (isStrikeOrImpact) currentPunch.displayName.uppercase() else "GUARD ACTIVE",
                accentColor = if (isStrikeOrImpact) colors.activeCore else colors.guardColor,
                colors = colors
            )
        }

        // Animated skeleton viewfinder canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.bgTop)
                .border(1.dp, colors.badgeBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawStageGrid(colors)
                drawPunchTrajectory(pose, colors)
                drawStylizedBoxer(
                    pose = pose,
                    colors = colors,
                    showAngleArc = true,
                    inTargetAngle = inTargetAngle,
                    showPowerCues = false,
                    poseOverlayStyle = true
                )
                drawTargetAndImpact(pose, colors)
            }
        }

        // 3 Live Synced HUD Metric Tiles matching the 3 HudGuideItems below
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HudSimMetricTile(
                label = "PUNCH ANGLE",
                value = "${pose.activeElbowAngleDeg.roundToInt()}°",
                accent = if (inTargetAngle) colors.guardColor else colors.activeCore,
                progress = ((pose.activeElbowAngleDeg - 40f) / 130f).coerceIn(0f, 1f),
                colors = colors,
                modifier = Modifier.weight(1f)
            )
            HudSimMetricTile(
                label = "RETURN GUARD",
                value = "${"%.2f".format(simulatedReturnSec)}s",
                accent = if (simulatedReturnSec <= 0.23f) colors.guardColor else colors.accentAmber,
                progress = (1f - (simulatedReturnSec / 0.35f)).coerceIn(0.2f, 1f),
                colors = colors,
                modifier = Modifier.weight(1f)
            )
            HudSimMetricTile(
                label = "FORM SCORE",
                value = "$formScore%",
                accent = colors.activeCore,
                progress = formScore / 100f,
                colors = colors,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HudSimMetricTile(
    label: String,
    value: String,
    accent: Color,
    progress: Float,
    colors: StageColors,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.badgeBg)
            .border(1.dp, colors.badgeBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            color = colors.badgeMuted,
            fontFamily = Dojo.Mono,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = accent,
            fontFamily = Dojo.Mono,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(colors.badgeBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress)
                    .background(accent)
            )
        }
    }
}

@Composable
private fun StagePill(
    text: String,
    accentColor: Color,
    colors: StageColors,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(colors.badgeBg)
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = accentColor,
            fontFamily = Dojo.Mono,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp
        )
    }
}

@Composable
private fun StageControlButton(
    active: Boolean,
    colors: StageColors,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .height(22.dp)
            .defaultMinSize(minWidth = 24.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) colors.activeCore.copy(alpha = 0.18f) else colors.badgeBg)
            .border(
                1.dp,
                if (active) colors.activeCore.copy(alpha = 0.65f) else colors.badgeBorder,
                RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun LegendDot(label: String, dotColor: Color, textColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
        Text(
            text = label,
            color = textColor,
            fontFamily = Dojo.Mono,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// ============================================================================
// Canvas Drawing Primitives
// ============================================================================

private fun Vec2.toPx(size: Size): Offset = Offset(x * size.width, y * size.height)

private fun DrawScope.drawStageGrid(colors: StageColors) {
    val cols = 10
    val rows = 6
    for (i in 1 until cols) {
        val x = size.width * (i.toFloat() / cols)
        drawLine(colors.grid, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
    }
    for (j in 1 until rows) {
        val y = size.height * (j.toFloat() / rows)
        drawLine(colors.grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
    }

    // Subtle horizon floor line
    val floorY = size.height * 0.90f
    drawLine(
        brush = Brush.horizontalGradient(
            listOf(Color.Transparent, colors.floor, colors.floor, Color.Transparent)
        ),
        start = Offset(0f, floorY),
        end = Offset(size.width, floorY),
        strokeWidth = 2f
    )
}

private fun DrawScope.drawPunchTrajectory(pose: BoxerPose, colors: StageColors) {
    val pts = pose.guidePath
    if (pts.size < 2) return

    // 1. Subtle full dashed guide path so user always sees the exact motion shape
    val fullPath = Path().apply {
        val p0 = pts.first().toPx(size)
        moveTo(p0.x, p0.y)
        for (i in 1 until pts.size) {
            val p = pts[i].toPx(size)
            lineTo(p.x, p.y)
        }
    }
    drawPath(
        path = fullPath,
        color = colors.activeCore.copy(alpha = 0.25f),
        style = Stroke(
            width = 2.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
        )
    )

    // 2. Animated glowing active trail up to current trailProgress
    if (pose.trailProgress > 0.04f) {
        val activeLastFloat = pose.trailProgress * (pts.size - 1)
        val lastIdx = activeLastFloat.toInt().coerceIn(0, pts.lastIndex - 1)
        val frac = activeLastFloat - lastIdx

        val canvasSize = size
        val activePoints = buildList {
            for (i in 0..lastIdx) add(pts[i].toPx(canvasSize))
            val a = pts[lastIdx].toPx(canvasSize)
            val b = pts[(lastIdx + 1).coerceAtMost(pts.lastIndex)].toPx(canvasSize)
            add(Offset(a.x + (b.x - a.x) * frac, a.y + (b.y - a.y) * frac))
        }

        if (activePoints.size >= 2) {
            val trailPath = Path().apply {
                moveTo(activePoints.first().x, activePoints.first().y)
                for (i in 1 until activePoints.size) {
                    lineTo(activePoints[i].x, activePoints[i].y)
                }
            }
            // Outer glow
            drawPath(
                path = trailPath,
                color = colors.activeGlow,
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Crisp inner core
            drawPath(
                path = trailPath,
                color = colors.activeCore,
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Directional arrowhead at trail tip
            val tip = activePoints.last()
            val prev = activePoints[activePoints.lastIndex - 1]
            drawArrowHead(prev, tip, colors.activeCore, 7.dp.toPx())
        }
    }
}

private fun DrawScope.drawTargetAndImpact(pose: BoxerPose, colors: StageColors) {
    if (pose.guidePath.isEmpty()) return
    val center = pose.targetPos.toPx(size)
    val baseRadius = 11.dp.toPx()

    // Subtle target reticle
    drawCircle(
        color = colors.activeCore.copy(alpha = 0.25f + 0.35f * pose.impactStrength),
        radius = baseRadius,
        center = center,
        style = Stroke(width = 1.5.dp.toPx())
    )
    val cross = 4.dp.toPx()
    drawLine(colors.activeCore.copy(alpha = 0.4f), Offset(center.x - cross, center.y), Offset(center.x + cross, center.y), 1.5f)
    drawLine(colors.activeCore.copy(alpha = 0.4f), Offset(center.x, center.y - cross), Offset(center.x, center.y + cross), 1.5f)

    // Impact shockwave burst
    if (pose.impactStrength > 0.05f) {
        val shockRadius = baseRadius + 18.dp.toPx() * (1f - pose.impactStrength * 0.4f)
        drawCircle(
            color = colors.impactColor.copy(alpha = 0.45f * pose.impactStrength),
            radius = shockRadius,
            center = center,
            style = Stroke(width = 2.5.dp.toPx())
        )
        drawCircle(
            color = colors.activeCore.copy(alpha = 0.22f * pose.impactStrength),
            radius = baseRadius * 0.9f,
            center = center
        )
    }
}

private fun DrawScope.drawStylizedBoxer(
    pose: BoxerPose,
    colors: StageColors,
    showAngleArc: Boolean,
    inTargetAngle: Boolean,
    showPowerCues: Boolean,
    highlightGuardOnly: Boolean = false,
    poseOverlayStyle: Boolean = false
) {
    val head = pose.head.pos.toPx(size)
    val neck = pose.neck.pos.toPx(size)
    val leadS = pose.leadShoulder.pos.toPx(size)
    val rearS = pose.rearShoulder.pos.toPx(size)
    val leadH = pose.leadHip.pos.toPx(size)
    val rearH = pose.rearHip.pos.toPx(size)
    val leadK = pose.leadKnee.pos.toPx(size)
    val rearK = pose.rearKnee.pos.toPx(size)
    val leadA = pose.leadAnkle.pos.toPx(size)
    val rearA = pose.rearAnkle.pos.toPx(size)
    val leadE = pose.leadElbow.pos.toPx(size)
    val leadW = pose.leadWrist.pos.toPx(size)
    val rearE = pose.rearElbow.pos.toPx(size)
    val rearW = pose.rearWrist.pos.toPx(size)

    val unitScale = (size.height / 200.dp.toPx()).coerceIn(0.68f, 1.25f)
    val limbStroke = 5.5.dp.toPx() * unitScale
    val activeStroke = 6.2.dp.toPx() * unitScale

    // Floor shadow ellipse
    val floorY = size.height * 0.90f
    val midFootX = (leadA.x + rearA.x) / 2f
    drawOval(
        color = colors.floor.copy(alpha = 0.35f),
        topLeft = Offset(midFootX - 42.dp.toPx() * unitScale, floorY - 5.dp.toPx() * unitScale),
        size = Size(84.dp.toPx() * unitScale, 10.dp.toPx() * unitScale)
    )

    // Biomechanical power cues (foot pivots, hip torque, uppercut upward drive)
    if (showPowerCues) {
        if (pose.leadFootPivot > 0.15f) {
            drawPivotRing(leadA, pose.leadFootPivot, colors.accentAmber, unitScale)
        }
        if (pose.rearFootPivot > 0.15f) {
            drawPivotRing(rearA, pose.rearFootPivot, colors.accentAmber, unitScale)
        }
        if (pose.hipTorque > 0.25f) {
            val pelvisPx = pose.pelvis.pos.toPx(size)
            val r = 22.dp.toPx() * unitScale
            drawArc(
                color = colors.accentAmber.copy(alpha = 0.75f * pose.hipTorque),
                startAngle = 140f,
                sweepAngle = -100f,
                useCenter = false,
                topLeft = Offset(pelvisPx.x - r, pelvisPx.y - r * 0.45f),
                size = Size(r * 2f, r * 0.9f),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        if (pose.upwardDrive > 0.20f) {
            val base = Offset(pose.pelvis.pos.x * size.width + 26.dp.toPx() * unitScale, pose.pelvis.pos.y * size.height + 16.dp.toPx() * unitScale)
            val top = Offset(base.x, base.y - 36.dp.toPx() * unitScale * pose.upwardDrive)
            drawLine(
                color = colors.accentAmber.copy(alpha = 0.85f * pose.upwardDrive),
                start = base,
                end = top,
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawArrowHead(base, top, colors.accentAmber.copy(alpha = 0.85f * pose.upwardDrive), 6.5.dp.toPx())
        }
    }

    val isLeftActive = !highlightGuardOnly && pose.activeSide == ActiveSide.LEFT
    val isRightActive = !highlightGuardOnly && pose.activeSide == ActiveSide.RIGHT

    // 1. Far-side leg (Lead/Left leg is further in -Z)
    drawLimbSegment(leadH, leadK, colors.farLimb, limbStroke)
    drawLimbSegment(leadK, leadA, colors.farLimb, limbStroke * 0.92f)
    drawFootShape(leadA, facingRight = true, color = colors.farLimb, scale = unitScale)

    // 2. Far-side arm (if inactive, draw behind torso)
    if (!isLeftActive) {
        drawArmWithGlove(
            shoulder = leadS,
            elbow = leadE,
            wrist = leadW,
            wristScale = pose.leadWrist.scale * unitScale,
            isActive = false,
            isGuardLocked = true,
            colors = colors,
            strokeW = limbStroke,
            poseOverlayStyle = poseOverlayStyle
        )
    }

    // 3. Athletic torso silhouette (trapezoid from shoulders to hips)
    val torsoPath = Path().apply {
        moveTo(rearS.x, rearS.y)
        lineTo(leadS.x, leadS.y)
        lineTo(leadH.x, leadH.y)
        lineTo(rearH.x, rearH.y)
        close()
    }
    if (!poseOverlayStyle) {
        drawPath(torsoPath, color = colors.bodyFill)
    }
    drawPath(
        torsoPath,
        color = if (poseOverlayStyle) colors.activeCore.copy(alpha = 0.65f) else colors.bodyStroke,
        style = Stroke(width = 2.2.dp.toPx() * unitScale, join = StrokeJoin.Round)
    )

    // Spine & neck line
    drawLine(
        color = if (poseOverlayStyle) colors.activeCore.copy(alpha = 0.5f) else colors.bodyStroke,
        start = neck,
        end = head,
        strokeWidth = 3.dp.toPx() * unitScale,
        cap = StrokeCap.Round
    )

    // 4. Near-side leg (Rear/Right leg is closer in +Z)
    drawLimbSegment(rearH, rearK, colors.nearLimb, limbStroke)
    drawLimbSegment(rearK, rearA, colors.nearLimb, limbStroke * 0.92f)
    drawFootShape(rearA, facingRight = true, color = colors.nearLimb, scale = unitScale)

    // 5. Head with directional visor facing target (+X)
    val headR = 12.5.dp.toPx() * unitScale
    drawCircle(color = colors.bodyFill, radius = headR, center = head)
    drawCircle(
        color = if (poseOverlayStyle) colors.activeCore else colors.bodyStroke,
        radius = headR,
        center = head,
        style = Stroke(width = 2.2.dp.toPx() * unitScale)
    )
    // Visor / eye line facing right to show fighter direction clearly
    drawLine(
        color = colors.activeCore,
        start = Offset(head.x + headR * 0.28f, head.y - headR * 0.14f),
        end = Offset(head.x + headR * 0.85f, head.y - headR * 0.08f),
        strokeWidth = 2.4.dp.toPx() * unitScale,
        cap = StrokeCap.Round
    )

    // 6. Inactive rear arm (if left is active)
    if (!isRightActive) {
        drawArmWithGlove(
            shoulder = rearS,
            elbow = rearE,
            wrist = rearW,
            wristScale = pose.rearWrist.scale * unitScale,
            isActive = false,
            isGuardLocked = true,
            colors = colors,
            strokeW = limbStroke,
            poseOverlayStyle = poseOverlayStyle
        )
    }

    // 7. Active punching arm drawn crisp on top + live elbow angle arc!
    if (isLeftActive) {
        if (showAngleArc) {
            drawElbowAngleArc(leadS, leadE, leadW, inTargetAngle, colors, unitScale)
        }
        drawArmWithGlove(
            shoulder = leadS,
            elbow = leadE,
            wrist = leadW,
            wristScale = pose.leadWrist.scale * unitScale,
            isActive = true,
            isGuardLocked = false,
            colors = colors,
            strokeW = activeStroke,
            poseOverlayStyle = poseOverlayStyle
        )
    } else if (isRightActive) {
        if (showAngleArc) {
            drawElbowAngleArc(rearS, rearE, rearW, inTargetAngle, colors, unitScale)
        }
        drawArmWithGlove(
            shoulder = rearS,
            elbow = rearE,
            wrist = rearW,
            wristScale = pose.rearWrist.scale * unitScale,
            isActive = true,
            isGuardLocked = false,
            colors = colors,
            strokeW = activeStroke,
            poseOverlayStyle = poseOverlayStyle
        )
    }

    // Key skeletal joints (clean technical look matching PoseCanvas)
    val jointR = 3.2.dp.toPx() * unitScale
    listOf(leadS, rearS, leadH, rearH, leadK, rearK).forEach { pt ->
        drawCircle(colors.jointCore, jointR * 0.85f, pt)
    }
    if (poseOverlayStyle) {
        // PoseCanvas-style green tracked wrist badges
        drawCircle(colors.guardColor, 6.5.dp.toPx() * unitScale, leadW)
        drawCircle(colors.guardColor, 6.5.dp.toPx() * unitScale, rearW)
    }
}

private fun DrawScope.drawArmWithGlove(
    shoulder: Offset,
    elbow: Offset,
    wrist: Offset,
    wristScale: Float,
    isActive: Boolean,
    isGuardLocked: Boolean,
    colors: StageColors,
    strokeW: Float,
    poseOverlayStyle: Boolean
) {
    if (isActive) {
        // Luminous outer glow
        drawLine(colors.activeGlow, shoulder, elbow, strokeW * 2.1f, StrokeCap.Round)
        drawLine(colors.activeGlow, elbow, wrist, strokeW * 2.1f, StrokeCap.Round)
        // Crisp inner striking bones
        drawLine(colors.activeCore, shoulder, elbow, strokeW, StrokeCap.Round)
        drawLine(colors.activeCore, elbow, wrist, strokeW, StrokeCap.Round)
        drawCircle(colors.jointCore, strokeW * 0.65f, elbow)
    } else {
        val armCol = if (poseOverlayStyle) colors.activeCore.copy(alpha = 0.7f) else colors.nearLimb
        drawLine(armCol, shoulder, elbow, strokeW * 0.92f, StrokeCap.Round)
        drawLine(armCol, elbow, wrist, strokeW * 0.92f, StrokeCap.Round)
        drawCircle(colors.jointCore, strokeW * 0.5f, elbow)
    }

    // Boxing glove at wrist
    val gloveR = (if (isActive) 9.5.dp.toPx() else 8.2.dp.toPx()) * wristScale
    val gloveColor = when {
        isActive -> colors.activeCore
        isGuardLocked -> colors.guardColor
        else -> colors.nearLimb
    }

    if (isGuardLocked && !poseOverlayStyle) {
        // Subtle green defensive halo showing non-punching hand stays locked at chin/cheek
        drawCircle(
            color = colors.guardColor.copy(alpha = 0.25f),
            radius = gloveR * 1.45f,
            center = wrist,
            style = Stroke(width = 1.6.dp.toPx())
        )
    }

    // Stylized rounded boxing mitt aligned with forearm direction
    val forearmAngleDeg = (atan2((wrist.y - elbow.y).toDouble(), (wrist.x - elbow.x).toDouble()) * 180.0 / PI).toFloat()
    rotate(degrees = forearmAngleDeg, pivot = wrist) {
        drawRoundRect(
            color = gloveColor,
            topLeft = Offset(wrist.x - gloveR * 0.7f, wrist.y - gloveR * 0.75f),
            size = Size(gloveR * 1.75f, gloveR * 1.5f),
            cornerRadius = CornerRadius(gloveR * 0.75f)
        )
        // Wrist tape cuff detail
        drawLine(
            color = colors.jointCore.copy(alpha = 0.85f),
            start = Offset(wrist.x - gloveR * 0.45f, wrist.y - gloveR * 0.55f),
            end = Offset(wrist.x - gloveR * 0.45f, wrist.y + gloveR * 0.55f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawElbowAngleArc(
    shoulder: Offset,
    elbow: Offset,
    wrist: Offset,
    inTargetAngle: Boolean,
    colors: StageColors,
    scale: Float
) {
    val a1 = (atan2((shoulder.y - elbow.y).toDouble(), (shoulder.x - elbow.x).toDouble()) * 180.0 / PI).toFloat()
    val a2 = (atan2((wrist.y - elbow.y).toDouble(), (wrist.x - elbow.x).toDouble()) * 180.0 / PI).toFloat()
    var sweep = a2 - a1
    while (sweep > 180f) sweep -= 360f
    while (sweep < -180f) sweep += 360f

    val arcR = 16.dp.toPx() * scale
    val arcColor = if (inTargetAngle) colors.guardColor else colors.accentAmber
    drawArc(
        color = arcColor.copy(alpha = 0.22f),
        startAngle = a1,
        sweepAngle = sweep,
        useCenter = true,
        topLeft = Offset(elbow.x - arcR, elbow.y - arcR),
        size = Size(arcR * 2f, arcR * 2f)
    )
    drawArc(
        color = arcColor,
        startAngle = a1,
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(elbow.x - arcR, elbow.y - arcR),
        size = Size(arcR * 2f, arcR * 2f),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawPivotRing(ankle: Offset, strength: Float, color: Color, scale: Float) {
    val rx = 14.dp.toPx() * scale
    val ry = 5.5.dp.toPx() * scale
    drawOval(
        color = color.copy(alpha = 0.28f * strength),
        topLeft = Offset(ankle.x - rx, ankle.y - ry + 3.dp.toPx()),
        size = Size(rx * 2f, ry * 2f)
    )
    drawArc(
        color = color.copy(alpha = 0.85f * strength),
        startAngle = 10f,
        sweepAngle = 220f,
        useCenter = false,
        topLeft = Offset(ankle.x - rx, ankle.y - ry + 3.dp.toPx()),
        size = Size(rx * 2f, ry * 2f),
        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawLimbSegment(a: Offset, b: Offset, color: Color, strokeWidth: Float) {
    drawLine(color = color, start = a, end = b, strokeWidth = strokeWidth, cap = StrokeCap.Round)
}

private fun DrawScope.drawFootShape(ankle: Offset, facingRight: Boolean, color: Color, scale: Float) {
    val dir = if (facingRight) 1f else -1f
    val toe = Offset(ankle.x + dir * 11.dp.toPx() * scale, ankle.y + 1.5.dp.toPx() * scale)
    drawLine(color = color, start = ankle, end = toe, strokeWidth = 5.dp.toPx() * scale, cap = StrokeCap.Round)
}

private fun DrawScope.drawArrowHead(from: Offset, to: Offset, color: Color, headSize: Float) {
    val dx = to.x - from.x
    val dy = to.y - from.y
    val len = kotlin.math.sqrt(dx * dx + dy * dy)
    if (len < 1e-3f) return
    val ux = dx / len
    val uy = dy / len
    val px = -uy
    val py = ux

    val left = Offset(to.x - ux * headSize + px * headSize * 0.55f, to.y - uy * headSize + py * headSize * 0.55f)
    val right = Offset(to.x - ux * headSize - px * headSize * 0.55f, to.y - uy * headSize - py * headSize * 0.55f)
    val path = Path().apply {
        moveTo(left.x, left.y)
        lineTo(to.x, to.y)
        lineTo(right.x, right.y)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}
