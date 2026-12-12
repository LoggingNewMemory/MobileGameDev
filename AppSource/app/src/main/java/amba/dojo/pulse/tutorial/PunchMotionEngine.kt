package amba.dojo.pulse.tutorial

import amba.dojo.pulse.vision.ExerciseStep
import amba.dojo.pulse.vision.PunchType
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** 2D point in normalized canvas coordinates [0..1] x [0..1]. */
data class Vec2(val x: Float, val y: Float) {
    operator fun plus(o: Vec2) = Vec2(x + o.x, y + o.y)
    operator fun minus(o: Vec2) = Vec2(x - o.x, y - o.y)
    operator fun times(s: Float) = Vec2(x * s, y * s)
    fun length(): Float = sqrt(x * x + y * y)
}

/** 3D point in boxer body coordinates (+X forward toward target, +Y down, +Z toward viewer). */
data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }
}

enum class ActiveSide { LEFT, RIGHT }

enum class MotionPhase(val label: String, val stepIndex: Int) {
    GUARD("GUARD", 0),
    LOAD("LOAD", 0),
    STRIKE("STRIKE", 1),
    IMPACT("IMPACT", 1),
    RETURN("SNAP BACK", 2)
}

/** Projected 2D point carrying depth [z] for layering and 2.5D glove/joint scaling. */
data class ProjectedJoint(val pos: Vec2, val z: Float) {
    val scale: Float get() = (1f + z * 0.28f).coerceIn(0.76f, 1.32f)
}

/** Complete articulated boxer pose at a single frame of a punch or stance animation. */
data class BoxerPose(
    val head: ProjectedJoint,
    val neck: ProjectedJoint,
    val leadShoulder: ProjectedJoint,
    val rearShoulder: ProjectedJoint,
    val pelvis: ProjectedJoint,
    val leadHip: ProjectedJoint,
    val rearHip: ProjectedJoint,
    val leadKnee: ProjectedJoint,
    val rearKnee: ProjectedJoint,
    val leadAnkle: ProjectedJoint,
    val rearAnkle: ProjectedJoint,
    val leadElbow: ProjectedJoint,
    val leadWrist: ProjectedJoint,
    val rearElbow: ProjectedJoint,
    val rearWrist: ProjectedJoint,
    val activeSide: ActiveSide,
    val phase: MotionPhase,
    /** True 3D anatomical angle at the active arm's elbow (degrees). */
    val activeElbowAngleDeg: Float,
    /** Normalized impact intensity [0..1] for shockwave & target ring feedback. */
    val impactStrength: Float,
    /** Normalized recovery flash [0..1] when the glove snaps back to guard. */
    val recoveryFlash: Float,
    /** Normalized pivot highlight [0..1] on lead foot (Left Hook) or rear foot (Cross/Right Hook/Right Uppercut). */
    val leadFootPivot: Float,
    val rearFootPivot: Float,
    /** Normalized hip/torso rotation cue [0..1] and direction (+1 = forward-left, -1 = rightward). */
    val hipTorque: Float,
    /** Normalized leg-drive upward arrow cue [0..1] for uppercuts. */
    val upwardDrive: Float,
    /** Target reticle position on screen. */
    val targetPos: Vec2,
    /** Sampled full punch trajectory from launch to impact for visual guide path. */
    val guidePath: List<Vec2>,
    /** Active portion of the trail up to the current progress [0..1]. */
    val trailProgress: Float
)

/** Specification metadata for each of the 6 core boxing punches. */
data class PunchTutorialSpec(
    val number: String,
    val punchType: PunchType,
    val title: String,
    val subtitle: String,
    val targetAngle: String,
    val targetAngleRange: ClosedFloatingPointRange<Float>,
    val targetRecovery: String,
    val sampleRecoverySec: Float,
    val howTo: String,
    val commonMistake: String,
    val keyCue: String
)

/**
 * Pure-Kotlin 3D kinematics engine for boxing tutorial visualizations.
 *
 * Uses analytical 2-bone 3D inverse kinematics so upper-arm and forearm lengths stay rigid
 * and elbow angles match real boxing biomechanics (140°-165° straights, 85°-110° hooks,
 * 75°-105° uppercuts) throughout the motion cycle.
 */
object PunchMotionEngine {

    private const val UPPER_ARM_LEN = 0.175f
    private const val FOREARM_LEN = 0.170f
    private const val SHOULDER_HALF_W = 0.118f
    private const val HIP_HALF_W = 0.085f

    /** Canonical ordered specifications for all 6 punches taught in DojoPulse. */
    val sixPunchSpecs: List<PunchTutorialSpec> = listOf(
        PunchTutorialSpec(
            number = "1",
            punchType = PunchType.JAB,
            title = "JAB",
            subtitle = "Rapid straight lead-hand punch",
            targetAngle = "140° - 165°",
            targetAngleRange = 140f..165f,
            targetRecovery = "< 0.20s",
            sampleRecoverySec = 0.16f,
            howTo = "Snap lead left hand straight toward target. Rotate fist flat on impact. Instantly whip back to cheek like a rubber band.",
            commonMistake = "Don't drop your right hand while throwing the jab!",
            keyCue = "Straight line • Rear hand locked on chin"
        ),
        PunchTutorialSpec(
            number = "2",
            punchType = PunchType.STRIKE,
            title = "STRIKE",
            subtitle = "Powerful straight rear-hand cross",
            targetAngle = "140° - 165°",
            targetAngleRange = 140f..165f,
            targetRecovery = "< 0.23s",
            sampleRecoverySec = 0.19f,
            howTo = "Drive off rear right foot and rotate hips forward. Launch right cross straight to target with full kinetic body rotation.",
            commonMistake = "Keep lead left hand glued to your cheek to protect your face.",
            keyCue = "Pivot rear heel • Full hip rotation"
        ),
        PunchTutorialSpec(
            number = "3",
            punchType = PunchType.LEFT_HOOK,
            title = "LEFT HOOK",
            subtitle = "Lead-hand horizontal circular strike",
            targetAngle = "85° - 110° (Bent Elbow)",
            targetAngleRange = 85f..110f,
            targetRecovery = "< 0.30s",
            sampleRecoverySec = 0.22f,
            howTo = "Bend left elbow to 90°. Pivot lead heel and rotate hips to the right, driving horizontal knuckles through the target.",
            commonMistake = "Don't flare elbow too wide. Keep forearm parallel to the ground.",
            keyCue = "90° bent elbow • Horizontal arc"
        ),
        PunchTutorialSpec(
            number = "4",
            punchType = PunchType.RIGHT_HOOK,
            title = "RIGHT HOOK",
            subtitle = "Rear-hand horizontal circular strike",
            targetAngle = "85° - 110° (Bent Elbow)",
            targetAngleRange = 85f..110f,
            targetRecovery = "< 0.15s",
            sampleRecoverySec = 0.13f,
            howTo = "Full pivot on rear foot and hips. Whip right hand horizontally across target with elbow locked at 90°.",
            commonMistake = "Instantly snap right hand back to chin after rotating.",
            keyCue = "Rear hip torque • 90° forearm sweep"
        ),
        PunchTutorialSpec(
            number = "5",
            punchType = PunchType.LEFT_UPPERCUT,
            title = "LEFT UPPERCUT",
            subtitle = "Lead-hand vertical upward strike",
            targetAngle = "75° - 105°",
            targetAngleRange = 75f..105f,
            targetRecovery = "< 0.21s",
            sampleRecoverySec = 0.18f,
            howTo = "Dip lead shoulder slightly, bend knees, and explode upward driving fist toward opponent's chin from below.",
            commonMistake = "Don't drop your hand below your waist before punching!",
            keyCue = "Dip shoulder • Drive vertically to chin"
        ),
        PunchTutorialSpec(
            number = "6",
            punchType = PunchType.RIGHT_UPPERCUT,
            title = "RIGHT UPPERCUT",
            subtitle = "Rear-hand vertical upward strike",
            targetAngle = "75° - 105°",
            targetAngleRange = 75f..105f,
            targetRecovery = "< 0.31s",
            sampleRecoverySec = 0.22f,
            howTo = "Drive off rear foot and thrust hips upward. Launch right fist vertically toward opponent's chin.",
            commonMistake = "Use leg drive and hip thrust, not just arm strength.",
            keyCue = "Knee & hip thrust • Vertical snap"
        )
    )

    private val trainablePunches: List<PunchType> = listOf(
        PunchType.JAB,
        PunchType.STRIKE,
        PunchType.LEFT_HOOK,
        PunchType.RIGHT_HOOK,
        PunchType.LEFT_UPPERCUT,
        PunchType.RIGHT_UPPERCUT
    )

    fun specFor(type: PunchType): PunchTutorialSpec =
        sixPunchSpecs.firstOrNull { it.punchType == type } ?: sixPunchSpecs.first()

    /** Resolves which punch animation(s) correspond to an [ExerciseStep] via its predicate. */
    fun resolvePreviewPunches(step: ExerciseStep): List<PunchType> {
        val matched = trainablePunches.filter { step.matches(it) }
        return matched.ifEmpty { listOf(PunchType.JAB) }
    }

    /** Evaluates the complete boxer pose for [punchType] at normalized cycle time [cycleT] in [0, 1). */
    fun evaluatePunchPose(punchType: PunchType, cycleT: Float): BoxerPose {
        val t = ((cycleT % 1f) + 1f) % 1f

        val phase = when {
            t < 0.15f -> MotionPhase.GUARD
            t < 0.27f -> MotionPhase.LOAD
            t < 0.49f -> MotionPhase.STRIKE
            t < 0.64f -> MotionPhase.IMPACT
            t < 0.84f -> MotionPhase.RETURN
            else -> MotionPhase.GUARD
        }

        // Smooth sub-progress values for each motion phase
        val loadP = when {
            t < 0.15f -> 0f
            t < 0.27f -> smoothStep((t - 0.15f) / 0.12f)
            t < 0.49f -> 1f - easeOutCubic((t - 0.27f) / 0.22f)
            else -> 0f
        }
        val strikeP = when {
            t < 0.27f -> 0f
            t < 0.49f -> easeOutCubic((t - 0.27f) / 0.22f)
            t < 0.64f -> 1f
            t < 0.84f -> 1f - easeInOutCubic((t - 0.64f) / 0.20f)
            else -> 0f
        }
        val impactStrength = when {
            t in 0.46f..0.66f -> {
                val u = (t - 0.46f) / 0.20f
                sin(u * PI).toFloat().coerceIn(0f, 1f)
            }
            else -> 0f
        }
        val recoveryFlash = when {
            t in 0.72f..0.94f -> {
                val u = (t - 0.72f) / 0.22f
                sin(u * PI).toFloat().coerceIn(0f, 1f)
            }
            else -> 0f
        }
        val trailProgress = when {
            t < 0.27f -> 0f
            t < 0.49f -> easeOutCubic((t - 0.27f) / 0.22f)
            t < 0.68f -> 1f
            t < 0.82f -> 1f - (t - 0.68f) / 0.14f
            else -> 0f
        }

        // Light athletic breathing bounce during guard
        val bounce = sin(t * 2f * PI).toFloat() * 0.008f * (1f - strikeP * 0.7f)

        val pose = buildKinematics(
            punchType = punchType,
            loadP = loadP,
            strikeP = strikeP,
            bounce = bounce,
            phase = phase,
            impactStrength = impactStrength,
            recoveryFlash = recoveryFlash,
            trailProgress = trailProgress
        )
        return pose
    }

    /** Evaluates a continuous Orthodox fighting stance animation with rhythmic footwork bounce. */
    fun evaluateStancePose(cycleT: Float): BoxerPose {
        val t = ((cycleT % 1f) + 1f) % 1f
        val bounce = sin(t * 4f * PI).toFloat() * 0.016f
        return buildKinematics(
            punchType = PunchType.GUARD,
            loadP = 0f,
            strikeP = 0f,
            bounce = bounce,
            phase = MotionPhase.GUARD,
            impactStrength = 0f,
            recoveryFlash = 0f,
            trailProgress = 0f
        )
    }

    private fun buildKinematics(
        punchType: PunchType,
        loadP: Float,
        strikeP: Float,
        bounce: Float,
        phase: MotionPhase,
        impactStrength: Float,
        recoveryFlash: Float,
        trailProgress: Float
    ): BoxerPose {
        val activeSide = when (punchType) {
            PunchType.STRIKE, PunchType.RIGHT_HOOK, PunchType.RIGHT_UPPERCUT -> ActiveSide.RIGHT
            else -> ActiveSide.LEFT
        }

        // Torso yaw in radians: +0.72 = Orthodox lead-left forward; decreases as rear side rotates forward
        val baseYaw = 0.72f
        val yawDelta = when (punchType) {
            PunchType.JAB -> 0.16f * strikeP
            PunchType.STRIKE -> -1.08f * strikeP + 0.10f * loadP
            PunchType.LEFT_HOOK -> -0.68f * strikeP + 0.24f * loadP
            PunchType.RIGHT_HOOK -> -1.16f * strikeP + 0.16f * loadP
            PunchType.LEFT_UPPERCUT -> -0.30f * strikeP + 0.22f * loadP
            PunchType.RIGHT_UPPERCUT -> -0.82f * strikeP + 0.14f * loadP
            else -> 0f
        }
        val shoulderYaw = baseYaw + yawDelta
        val hipYaw = baseYaw + yawDelta * 0.62f

        // Vertical body dip (uppercuts bend knees & dip shoulder on load, then drive upward!)
        val bodyDipY = when (punchType) {
            PunchType.LEFT_UPPERCUT, PunchType.RIGHT_UPPERCUT -> (0.048f * loadP) - (0.022f * strikeP)
            PunchType.STRIKE, PunchType.RIGHT_HOOK -> 0.012f * strikeP
            else -> 0f
        } + bounce

        // Forward lean during offensive extension
        val leanX = when (punchType) {
            PunchType.JAB -> 0.030f * strikeP
            PunchType.STRIKE -> 0.052f * strikeP
            PunchType.LEFT_HOOK -> 0.024f * strikeP
            PunchType.RIGHT_HOOK -> 0.036f * strikeP
            PunchType.LEFT_UPPERCUT -> 0.020f * strikeP
            PunchType.RIGHT_UPPERCUT -> 0.026f * strikeP
            else -> 0f
        }

        // Shoulder tilt for uppercut dip
        val leadShoulderDip = if (punchType == PunchType.LEFT_UPPERCUT) 0.040f * loadP - 0.014f * strikeP else 0f
        val rearShoulderDip = if (punchType == PunchType.RIGHT_UPPERCUT) 0.042f * loadP - 0.014f * strikeP else 0f

        val pelvis3 = Vec3(leanX * 0.45f, 0.08f + bodyDipY, 0f)
        val neck3 = Vec3(0.012f + leanX, -0.215f + bodyDipY, 0f)
        val head3 = Vec3(0.028f + leanX * 1.05f, -0.305f + bodyDipY, 0f)

        val leadShoulder3 = Vec3(
            x = leanX + SHOULDER_HALF_W * sin(shoulderYaw),
            y = -0.175f + bodyDipY + leadShoulderDip,
            z = -SHOULDER_HALF_W * cos(shoulderYaw)
        )
        val rearShoulder3 = Vec3(
            x = leanX - SHOULDER_HALF_W * sin(shoulderYaw),
            y = -0.175f + bodyDipY + rearShoulderDip,
            z = SHOULDER_HALF_W * cos(shoulderYaw)
        )

        val leadHip3 = Vec3(
            x = pelvis3.x + HIP_HALF_W * sin(hipYaw),
            y = pelvis3.y + 0.01f,
            z = -HIP_HALF_W * cos(hipYaw)
        )
        val rearHip3 = Vec3(
            x = pelvis3.x - HIP_HALF_W * sin(hipYaw),
            y = pelvis3.y + 0.01f,
            z = HIP_HALF_W * cos(hipYaw)
        )

        // Feet & knees (Orthodox: left foot forward +X, right foot back -X; heel lifts slightly on pivot)
        val leadPivot = if (punchType == PunchType.LEFT_HOOK) strikeP else 0f
        val rearPivot = when (punchType) {
            PunchType.STRIKE, PunchType.RIGHT_HOOK, PunchType.RIGHT_UPPERCUT -> strikeP
            else -> 0f
        }

        val leadAnkle3 = Vec3(0.145f, 0.375f - 0.014f * leadPivot, -0.075f)
        val rearAnkle3 = Vec3(-0.155f, 0.382f - 0.018f * rearPivot, 0.085f)

        val kneeBendExtra = (bodyDipY - bounce).coerceAtLeast(0f) * 0.7f
        val leadKnee3 = Vec3(
            x = lerp(leadHip3.x, leadAnkle3.x, 0.52f) + 0.042f + kneeBendExtra,
            y = lerp(leadHip3.y, leadAnkle3.y, 0.50f) + 0.015f,
            z = lerp(leadHip3.z, leadAnkle3.z, 0.50f) - 0.01f
        )
        val rearKnee3 = Vec3(
            x = lerp(rearHip3.x, rearAnkle3.x, 0.52f) + 0.036f + rearPivot * 0.045f + kneeBendExtra,
            y = lerp(rearHip3.y, rearAnkle3.y, 0.50f) + 0.018f,
            z = lerp(rearHip3.z, rearAnkle3.z, 0.50f) + 0.01f
        )

        // Tight Guard baseline wrist positions (relative to head/chin, hands high!)
        val leadGuardWrist = Vec3(head3.x + 0.105f, head3.y + 0.055f, -0.055f)
        val rearGuardWrist = Vec3(head3.x + 0.025f, head3.y + 0.060f, 0.065f)

        // Compute wrist positions & elbow pole hints per punch type
        val leadPoleGuard = Vec3(-0.15f, 1.0f, -0.35f)
        val rearPoleGuard = Vec3(-0.20f, 1.0f, 0.35f)

        val leadWrist3: Vec3
        val rearWrist3: Vec3
        val leadPole: Vec3
        val rearPole: Vec3

        when (punchType) {
            PunchType.JAB -> {
                // Straight spear from lead guard straight to opponent head height (elbow ~154°)
                val apex = leadShoulder3 + Vec3(0.326f, -0.058f, 0.045f)
                leadWrist3 = lerpVec3(leadGuardWrist, apex, strikeP)
                rearWrist3 = rearGuardWrist // Locked tight to chin!
                leadPole = lerpVec3(leadPoleGuard, Vec3(0f, 0.92f, -0.38f), strikeP)
                rearPole = rearPoleGuard
            }

            PunchType.STRIKE -> {
                // Rear straight cross: drives right glove straight through target (elbow ~156°)
                val loadPos = rearGuardWrist + Vec3(-0.022f, 0.010f, 0.015f)
                val apex = rearShoulder3 + Vec3(0.328f, -0.056f, -0.055f)
                val startPos = lerpVec3(rearGuardWrist, loadPos, loadP)
                rearWrist3 = lerpVec3(startPos, apex, strikeP)
                leadWrist3 = leadGuardWrist + Vec3(-0.018f * strikeP, 0.0f, -0.010f * strikeP) // Glued to cheek
                rearPole = lerpVec3(rearPoleGuard, Vec3(0f, 0.92f, 0.38f), strikeP)
                leadPole = leadPoleGuard
            }

            PunchType.LEFT_HOOK -> {
                // Lead horizontal arc: elbow elevated parallel to floor (~96°), fist sweeps across chin height
                val loadPos = leadGuardWrist + Vec3(0.03f, 0.005f, -0.055f)
                val midArc = leadShoulder3 + Vec3(0.195f, -0.045f, -0.175f)
                val apex = leadShoulder3 + Vec3(0.205f, -0.045f, 0.145f)
                val startPos = lerpVec3(leadGuardWrist, loadPos, loadP)
                leadWrist3 = quadBezier(startPos, midArc, apex, strikeP)
                rearWrist3 = rearGuardWrist
                // Elbow flares horizontally outward (-Z) keeping forearm parallel to ground
                leadPole = lerpVec3(leadPoleGuard, Vec3(0.08f, 0.05f, -1.0f), (loadP * 0.45f + strikeP).coerceIn(0f, 1f))
                rearPole = rearPoleGuard
            }

            PunchType.RIGHT_HOOK -> {
                // Rear horizontal arc: elbow elevated parallel to floor (~96°), fist sweeps across foreground into chin
                val loadPos = rearGuardWrist + Vec3(-0.025f, 0.005f, 0.050f)
                val midArc = rearShoulder3 + Vec3(0.155f, -0.045f, 0.215f)
                val apex = rearShoulder3 + Vec3(0.215f, -0.045f, -0.125f)
                val startPos = lerpVec3(rearGuardWrist, loadPos, loadP)
                rearWrist3 = quadBezier(startPos, midArc, apex, strikeP)
                leadWrist3 = leadGuardWrist + Vec3(-0.015f * strikeP, 0f, -0.015f * strikeP)
                rearPole = lerpVec3(rearPoleGuard, Vec3(0.10f, 0.05f, 1.0f), (loadP * 0.45f + strikeP).coerceIn(0f, 1f))
                leadPole = leadPoleGuard
            }

            PunchType.LEFT_UPPERCUT -> {
                // Lead vertical J-curve: dips to chest height (above waist!), explodes vertically up to chin (~90°)
                val dipPos = Vec3(leadShoulder3.x + 0.095f, 0.005f + bodyDipY, -0.065f)
                val midRise = Vec3(leadShoulder3.x + 0.195f, -0.055f + bodyDipY, -0.030f)
                val apex = leadShoulder3 + Vec3(0.215f, -0.115f, 0.025f)
                leadWrist3 = if (strikeP <= 0.001f) {
                    lerpVec3(leadGuardWrist, dipPos, loadP)
                } else {
                    quadBezier(dipPos, midRise, apex, strikeP)
                }
                rearWrist3 = rearGuardWrist
                // Elbow stays tucked underneath the fist pointing straight down
                leadPole = lerpVec3(leadPoleGuard, Vec3(-0.10f, 1.0f, -0.20f), strikeP)
                rearPole = rearPoleGuard
            }

            PunchType.RIGHT_UPPERCUT -> {
                // Rear vertical J-curve: dips to chest/solar-plexus height, drives vertically up via legs/hips (~92°)
                val dipPos = Vec3(rearShoulder3.x + 0.085f, 0.015f + bodyDipY, 0.085f)
                val midRise = Vec3(rearShoulder3.x + 0.205f, -0.055f + bodyDipY, 0.055f)
                val apex = rearShoulder3 + Vec3(0.220f, -0.115f, -0.025f)
                rearWrist3 = if (strikeP <= 0.001f) {
                    lerpVec3(rearGuardWrist, dipPos, loadP)
                } else {
                    quadBezier(dipPos, midRise, apex, strikeP)
                }
                leadWrist3 = leadGuardWrist + Vec3(-0.015f * strikeP, 0f, -0.01f * strikeP)
                rearPole = lerpVec3(rearPoleGuard, Vec3(-0.10f, 1.0f, 0.20f), strikeP)
                leadPole = leadPoleGuard
            }

            else -> {
                leadWrist3 = leadGuardWrist
                rearWrist3 = rearGuardWrist
                leadPole = leadPoleGuard
                rearPole = rearPoleGuard
            }
        }

        // Analytical 3D 2-bone IK for both arms
        val leadElbow3 = solveElbow3D(leadShoulder3, leadWrist3, UPPER_ARM_LEN, FOREARM_LEN, leadPole)
        val rearElbow3 = solveElbow3D(rearShoulder3, rearWrist3, UPPER_ARM_LEN, FOREARM_LEN, rearPole)

        val activeElbowAngleDeg = if (activeSide == ActiveSide.LEFT) {
            elbowAngleDegrees(leadShoulder3, leadElbow3, leadWrist3)
        } else {
            elbowAngleDegrees(rearShoulder3, rearElbow3, rearWrist3)
        }

        // Pre-sample the full ideal trajectory guide curve (launch -> impact) for visual instruction clarity
        val guidePath = sampleGuidePath(punchType)
        val targetPos = guidePath.lastOrNull() ?: project(leadGuardWrist).pos

        val hipTorque = when (punchType) {
            PunchType.STRIKE, PunchType.LEFT_HOOK, PunchType.RIGHT_HOOK, PunchType.RIGHT_UPPERCUT -> strikeP
            else -> 0f
        }
        val upwardDrive = when (punchType) {
            PunchType.LEFT_UPPERCUT, PunchType.RIGHT_UPPERCUT -> strikeP
            else -> 0f
        }

        return BoxerPose(
            head = project(head3),
            neck = project(neck3),
            leadShoulder = project(leadShoulder3),
            rearShoulder = project(rearShoulder3),
            pelvis = project(pelvis3),
            leadHip = project(leadHip3),
            rearHip = project(rearHip3),
            leadKnee = project(leadKnee3),
            rearKnee = project(rearKnee3),
            leadAnkle = project(leadAnkle3),
            rearAnkle = project(rearAnkle3),
            leadElbow = project(leadElbow3),
            leadWrist = project(leadWrist3),
            rearElbow = project(rearElbow3),
            rearWrist = project(rearWrist3),
            activeSide = activeSide,
            phase = phase,
            activeElbowAngleDeg = activeElbowAngleDeg,
            impactStrength = impactStrength,
            recoveryFlash = recoveryFlash,
            leadFootPivot = leadPivot,
            rearFootPivot = rearPivot,
            hipTorque = hipTorque,
            upwardDrive = upwardDrive,
            targetPos = targetPos,
            guidePath = guidePath,
            trailProgress = trailProgress
        )
    }

    /** Samples the active wrist trajectory from start of strike (t=0.27) to apex (t=0.50). */
    private fun sampleGuidePath(punchType: PunchType): List<Vec2> {
        if (punchType == PunchType.GUARD || punchType == PunchType.IDLE) return emptyList()
        val samples = 14
        return (0..samples).map { i ->
            val u = i.toFloat() / samples.toFloat()
            val t = 0.27f + u * 0.22f
            val wristPos = sampleActiveWristAt(punchType, t)
            project(wristPos).pos
        }
    }

    /** Lightweight active wrist evaluator for sampling guide curves without recursion. */
    private fun sampleActiveWristAt(punchType: PunchType, t: Float): Vec3 {
        val loadP = when {
            t < 0.27f -> 1f
            t < 0.49f -> 1f - easeOutCubic((t - 0.27f) / 0.22f)
            else -> 0f
        }
        val strikeP = easeOutCubic(((t - 0.27f) / 0.22f).coerceIn(0f, 1f))
        val baseYaw = 0.72f
        val yawDelta = when (punchType) {
            PunchType.JAB -> 0.16f * strikeP
            PunchType.STRIKE -> -1.08f * strikeP + 0.10f * loadP
            PunchType.LEFT_HOOK -> -0.68f * strikeP + 0.24f * loadP
            PunchType.RIGHT_HOOK -> -1.16f * strikeP + 0.16f * loadP
            PunchType.LEFT_UPPERCUT -> -0.30f * strikeP + 0.22f * loadP
            PunchType.RIGHT_UPPERCUT -> -0.82f * strikeP + 0.14f * loadP
            else -> 0f
        }
        val shoulderYaw = baseYaw + yawDelta
        val bodyDipY = when (punchType) {
            PunchType.LEFT_UPPERCUT, PunchType.RIGHT_UPPERCUT -> (0.048f * loadP) - (0.022f * strikeP)
            PunchType.STRIKE, PunchType.RIGHT_HOOK -> 0.012f * strikeP
            else -> 0f
        }
        val leanX = when (punchType) {
            PunchType.JAB -> 0.030f * strikeP
            PunchType.STRIKE -> 0.052f * strikeP
            PunchType.LEFT_HOOK -> 0.024f * strikeP
            PunchType.RIGHT_HOOK -> 0.036f * strikeP
            PunchType.LEFT_UPPERCUT -> 0.020f * strikeP
            PunchType.RIGHT_UPPERCUT -> 0.026f * strikeP
            else -> 0f
        }
        val leadShoulderDip = if (punchType == PunchType.LEFT_UPPERCUT) 0.040f * loadP - 0.014f * strikeP else 0f
        val rearShoulderDip = if (punchType == PunchType.RIGHT_UPPERCUT) 0.042f * loadP - 0.014f * strikeP else 0f

        val head3 = Vec3(0.028f + leanX * 1.05f, -0.305f + bodyDipY, 0f)
        val leadShoulder3 = Vec3(
            leanX + SHOULDER_HALF_W * sin(shoulderYaw),
            -0.175f + bodyDipY + leadShoulderDip,
            -SHOULDER_HALF_W * cos(shoulderYaw)
        )
        val rearShoulder3 = Vec3(
            leanX - SHOULDER_HALF_W * sin(shoulderYaw),
            -0.175f + bodyDipY + rearShoulderDip,
            SHOULDER_HALF_W * cos(shoulderYaw)
        )
        val leadGuardWrist = Vec3(head3.x + 0.105f, head3.y + 0.055f, -0.055f)
        val rearGuardWrist = Vec3(head3.x + 0.025f, head3.y + 0.060f, 0.065f)

        return when (punchType) {
            PunchType.JAB -> lerpVec3(leadGuardWrist, leadShoulder3 + Vec3(0.326f, -0.058f, 0.045f), strikeP)
            PunchType.STRIKE -> {
                val startPos = lerpVec3(rearGuardWrist, rearGuardWrist + Vec3(-0.022f, 0.010f, 0.015f), loadP)
                lerpVec3(startPos, rearShoulder3 + Vec3(0.328f, -0.056f, -0.055f), strikeP)
            }
            PunchType.LEFT_HOOK -> {
                val startPos = lerpVec3(leadGuardWrist, leadGuardWrist + Vec3(0.03f, 0.005f, -0.055f), loadP)
                quadBezier(startPos, leadShoulder3 + Vec3(0.195f, -0.045f, -0.175f), leadShoulder3 + Vec3(0.205f, -0.045f, 0.145f), strikeP)
            }
            PunchType.RIGHT_HOOK -> {
                val startPos = lerpVec3(rearGuardWrist, rearGuardWrist + Vec3(-0.025f, 0.005f, 0.050f), loadP)
                quadBezier(startPos, rearShoulder3 + Vec3(0.155f, -0.045f, 0.215f), rearShoulder3 + Vec3(0.215f, -0.045f, -0.125f), strikeP)
            }
            PunchType.LEFT_UPPERCUT -> {
                val dipPos = Vec3(leadShoulder3.x + 0.095f, 0.005f + bodyDipY, -0.065f)
                quadBezier(dipPos, Vec3(leadShoulder3.x + 0.195f, -0.055f + bodyDipY, -0.030f), leadShoulder3 + Vec3(0.215f, -0.115f, 0.025f), strikeP)
            }
            PunchType.RIGHT_UPPERCUT -> {
                val dipPos = Vec3(rearShoulder3.x + 0.085f, 0.015f + bodyDipY, 0.085f)
                quadBezier(dipPos, Vec3(rearShoulder3.x + 0.205f, -0.055f + bodyDipY, 0.055f), rearShoulder3 + Vec3(0.220f, -0.115f, -0.025f), strikeP)
            }
            else -> leadGuardWrist
        }
    }

    /** Projects 3D boxer body coordinates into normalized 2D stage coordinates [0..1]. */
    internal fun project(p: Vec3): ProjectedJoint {
        val depthScale = 1f + p.z * 0.16f
        val u = 0.36f + p.x * depthScale - p.z * 0.13f
        val v = 0.51f + p.y * depthScale + p.z * 0.075f
        return ProjectedJoint(Vec2(u, v), p.z)
    }

    /** Analytical 3D 2-bone IK solver preserving rigid bone lengths [l1] and [l2]. */
    internal fun solveElbow3D(
        shoulder: Vec3,
        wrist: Vec3,
        l1: Float,
        l2: Float,
        poleHint: Vec3
    ): Vec3 {
        val diff = wrist - shoulder
        val rawDist = diff.length()
        val minDist = kotlin.math.abs(l1 - l2) + 0.008f
        val maxDist = (l1 + l2) - 0.004f
        val d = rawDist.coerceIn(minDist, maxDist)
        val dir = if (rawDist > 1e-5f) diff * (1f / rawDist) else Vec3(1f, 0f, 0f)

        val poleNorm = poleHint.normalized()
        val proj = poleNorm - dir * poleNorm.dot(dir)
        val perp = if (proj.length() > 1e-4f) proj.normalized() else Vec3(0f, 1f, 0f)

        val a = (l1 * l1 - l2 * l2 + d * d) / (2f * d)
        val h = sqrt(max(0f, l1 * l1 - a * a))
        return shoulder + dir * a + perp * h
    }

    /** Computes interior angle at [elbow] between [shoulder] and [wrist] in degrees. */
    internal fun elbowAngleDegrees(shoulder: Vec3, elbow: Vec3, wrist: Vec3): Float {
        val u = (shoulder - elbow).normalized()
        val v = (wrist - elbow).normalized()
        val cosTheta = u.dot(v).coerceIn(-1f, 1f)
        return (acos(cosTheta.toDouble()) * 180.0 / PI).toFloat()
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    private fun lerpVec3(a: Vec3, b: Vec3, t: Float): Vec3 =
        Vec3(lerp(a.x, b.x, t), lerp(a.y, b.y, t), lerp(a.z, b.z, t))

    private fun quadBezier(p0: Vec3, p1: Vec3, p2: Vec3, t: Float): Vec3 {
        val inv = 1f - t
        return p0 * (inv * inv) + p1 * (2f * inv * t) + p2 * (t * t)
    }

    private fun smoothStep(x: Float): Float {
        val c = x.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c)
    }

    private fun easeOutCubic(x: Float): Float {
        val c = x.coerceIn(0f, 1f)
        val inv = 1f - c
        return 1f - inv * inv * inv
    }

    private fun easeInOutCubic(x: Float): Float {
        val c = x.coerceIn(0f, 1f)
        return if (c < 0.5f) 4f * c * c * c else {
            val f = -2f * c + 2f
            1f - (f * f * f) / 2f
        }
    }
}
