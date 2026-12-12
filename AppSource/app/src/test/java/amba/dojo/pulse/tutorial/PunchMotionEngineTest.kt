package amba.dojo.pulse.tutorial

import amba.dojo.pulse.training.DrillCatalog
import amba.dojo.pulse.vision.PresetExercises
import amba.dojo.pulse.vision.PunchType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class PunchMotionEngineTest {

    @Test
    fun allSixPunchesHitTargetElbowAngleAtImpact() {
        PunchMotionEngine.sixPunchSpecs.forEach { spec ->
            val impactPose = PunchMotionEngine.evaluatePunchPose(spec.punchType, cycleT = 0.55f)
            assertEquals("Expected IMPACT phase for ${spec.title}", MotionPhase.IMPACT, impactPose.phase)
            assertTrue(
                "${spec.title} apex elbow angle ${impactPose.activeElbowAngleDeg}° not in target ${spec.targetAngleRange}",
                impactPose.activeElbowAngleDeg in spec.targetAngleRange
            )
            assertTrue("${spec.title} should have non-empty guide path", impactPose.guidePath.size >= 10)
            assertTrue("${spec.title} should have strong impact feedback", impactPose.impactStrength > 0.5f)
        }
    }

    @Test
    fun allFramesStayFiniteAndWithinCanvasBounds() {
        val types = PunchMotionEngine.sixPunchSpecs.map { it.punchType } + PunchType.GUARD
        for (type in types) {
            for (step in 0..40) {
                val t = step / 40f
                val pose = if (type == PunchType.GUARD) {
                    PunchMotionEngine.evaluateStancePose(t)
                } else {
                    PunchMotionEngine.evaluatePunchPose(type, t)
                }

                assertFalse("Angle NaN for $type at t=$t", pose.activeElbowAngleDeg.isNaN())
                val joints = listOf(
                    pose.head, pose.neck, pose.leadShoulder, pose.rearShoulder,
                    pose.pelvis, pose.leadHip, pose.rearHip, pose.leadKnee, pose.rearKnee,
                    pose.leadAnkle, pose.rearAnkle, pose.leadElbow, pose.leadWrist,
                    pose.rearElbow, pose.rearWrist
                )
                joints.forEach { j ->
                    assertFalse("Joint x NaN for $type", j.pos.x.isNaN())
                    assertFalse("Joint y NaN for $type", j.pos.y.isNaN())
                    assertTrue("Joint x=${j.pos.x} out of [0,1] for $type at t=$t", j.pos.x in 0.02f..0.98f)
                    assertTrue("Joint y=${j.pos.y} out of [0,1] for $type at t=$t", j.pos.y in 0.02f..0.98f)
                }
            }
        }
    }

    @Test
    fun inverseKinematicsPreservesRigidArmLengths() {
        val shoulder = Vec3(0.05f, -0.17f, -0.09f)
        val targets = listOf(
            Vec3(0.35f, -0.22f, -0.05f),
            Vec3(0.22f, -0.20f, 0.08f),
            Vec3(0.24f, -0.28f, -0.04f),
            Vec3(0.14f, -0.12f, -0.08f)
        )
        val l1 = 0.175f
        val l2 = 0.170f
        targets.forEach { wrist ->
            val elbow = PunchMotionEngine.solveElbow3D(shoulder, wrist, l1, l2, Vec3(0f, 1f, -0.3f))
            val actualL1 = (elbow - shoulder).length()
            val actualL2 = (wrist - elbow).length()
            assertTrue("Upper arm length drifted: $actualL1", abs(actualL1 - l1) < 1e-3f)
            assertTrue("Forearm length drifted: $actualL2", abs(actualL2 - l2) < 1e-3f)
        }
    }

    @Test
    fun activeHandMatchesPunchSide() {
        val leftPunches = listOf(PunchType.JAB, PunchType.LEFT_HOOK, PunchType.LEFT_UPPERCUT)
        val rightPunches = listOf(PunchType.STRIKE, PunchType.RIGHT_HOOK, PunchType.RIGHT_UPPERCUT)

        leftPunches.forEach { p ->
            assertEquals(ActiveSide.LEFT, PunchMotionEngine.evaluatePunchPose(p, 0.5f).activeSide)
        }
        rightPunches.forEach { p ->
            assertEquals(ActiveSide.RIGHT, PunchMotionEngine.evaluatePunchPose(p, 0.5f).activeSide)
        }
    }

    @Test
    fun resolvePreviewPunchesCoversEveryCatalogAndPresetStep() {
        val allRoutines = DrillCatalog.categories.flatMap { cat ->
            cat.variants.map { v -> DrillCatalog.buildRoutine(cat, v, cat.defaultReps) }
        } + PresetExercises.routinesFor(level = 1, week = 1)

        allRoutines.forEach { routine ->
            routine.steps.forEach { step ->
                val resolved = PunchMotionEngine.resolvePreviewPunches(step)
                assertTrue("Step ${step.id} should resolve at least one preview punch", resolved.isNotEmpty())
                resolved.forEach { punch ->
                    assertTrue("Resolved punch $punch should match step ${step.id}", step.matches(punch))
                }
            }
        }

        // Verify alternating uppercut step resolves both hands
        val uppercutStep = PresetExercises.DRILL_PRECISION_COMBO.steps.first()
        assertEquals(
            listOf(PunchType.LEFT_UPPERCUT, PunchType.RIGHT_UPPERCUT),
            PunchMotionEngine.resolvePreviewPunches(uppercutStep)
        )
    }
}
