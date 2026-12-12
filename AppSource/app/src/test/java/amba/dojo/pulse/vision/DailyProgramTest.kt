package amba.dojo.pulse.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyProgramTest {

    private fun signature(level: Int, week: Int) =
        PresetExercises.dailyProgram(level, week).map { routine ->
            routine.steps.map { it.targetCount to it.targetPunchName }
        }

    @Test
    fun programCoversSevenDaysWithValidSteps() {
        val week1 = PresetExercises.dailyProgram(level = 1, week = 1)
        assertEquals(7, week1.size)
        week1.forEach { routine ->
            assertTrue("Each day should have at least 1 step", routine.steps.isNotEmpty())
            assertEquals(
                "Each day should use distinct techniques",
                routine.steps.size,
                routine.steps.map { it.targetPunchName }.toSet().size
            )
        }
    }

    @Test
    fun sameWeekProducesDeterministicProgram() {
        assertEquals(signature(level = 2, week = 3), signature(level = 2, week = 3))
    }

    @Test
    fun nextWeekProducesDifferentRandomizedProgram() {
        val week1 = signature(level = 1, week = 1)
        val week2 = signature(level = 1, week = 2)
        val week3 = signature(level = 1, week = 3)
        assertNotEquals(week1, week2)
        assertNotEquals(week2, week3)
        assertNotEquals(week1, week3)
    }

    @Test
    fun higherLevelAsksForMorePunches() {
        PresetExercises.dailyProgram(level = 1, week = 2)
            .zip(PresetExercises.dailyProgram(level = 2, week = 2))
            .forEach { (easy, hard) ->
                assertTrue(hard.targetReps > easy.targetReps)
            }

        // Level 5 doubles level 1 reps
        val lv1 = PresetExercises.dailyProgram(level = 1, week = 1)
        val lv5 = PresetExercises.dailyProgram(level = 5, week = 1)
        lv1.zip(lv5).forEach { (easy, hard) ->
            assertEquals(easy.targetReps * 2, hard.targetReps)
        }
    }

    @Test
    fun routineListIsTheProgramThenTheOriginalDrills() {
        val routines = PresetExercises.routinesFor(level = 3, week = 2)
        assertEquals(PresetExercises.dailyProgram(3, 2).map { it.id }, routines.take(7).map { it.id })
        assertEquals(
            listOf(PresetExercises.DRILL_PRECISION_COMBO, PresetExercises.DRILL_HOOKS_BURNOUT),
            routines.drop(7)
        )
    }
}
