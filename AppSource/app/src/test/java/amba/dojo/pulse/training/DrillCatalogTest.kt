package amba.dojo.pulse.training

import amba.dojo.pulse.vision.PunchType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrillCatalogTest {

    @Test
    fun catalogCoversAllSixDatasetPunchClasses() {
        val datasetPunches = listOf(
            PunchType.JAB,
            PunchType.STRIKE,
            PunchType.LEFT_HOOK,
            PunchType.RIGHT_HOOK,
            PunchType.LEFT_UPPERCUT,
            PunchType.RIGHT_UPPERCUT
        )
        val allRoutines = DrillCatalog.categories.flatMap { cat ->
            cat.variants.map { variant -> DrillCatalog.buildRoutine(cat, variant, cat.defaultReps) }
        }

        datasetPunches.forEach { punch ->
            assertTrue(
                "Expected at least one catalog drill matching $punch",
                allRoutines.any { routine -> routine.steps.any { it.matches(punch) } }
            )
        }
    }

    @Test
    fun buildRoutineRespectsSelectedRepCount() {
        val jab = DrillCatalog.findById("jab")
        val singleSet = jab.variants.first()
        val routine25 = DrillCatalog.buildRoutine(jab, singleSet, totalReps = 25)
        assertEquals(25, routine25.targetReps)

        val uppercut = DrillCatalog.findById("uppercut")
        val bothHands = uppercut.variants.first()
        val routine40 = DrillCatalog.buildRoutine(uppercut, bothHands, totalReps = 40)
        assertEquals(40, routine40.targetReps)
        assertEquals(2, routine40.steps.size)
    }

    @Test
    fun everyCategoryHasValidVariantsAndPresets() {
        DrillCatalog.categories.forEach { cat ->
            assertTrue("${cat.id} should have at least one variant", cat.variants.isNotEmpty())
            assertTrue("${cat.id} should have rep presets", cat.repPresets.isNotEmpty())
            assertTrue("${cat.id} group should be in filterGroups", cat.group in DrillCatalog.filterGroups)
        }
    }
}
