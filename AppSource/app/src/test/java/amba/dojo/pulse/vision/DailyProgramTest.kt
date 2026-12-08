package amba.dojo.pulse.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyProgramTest {

    private fun targets(level: Int, day: Int) =
        PresetExercises.dailyProgram(level)[day - 1].steps.map { it.targetCount to it.targetPunchName }

    @Test
    fun programCoversSevenDays() {
        assertEquals(7, PresetExercises.dailyProgram(1).size)
    }

    @Test
    fun firstDayOnlyAsksForAFewUppercuts() {
        assertEquals(listOf(10 to "Uppercuts"), targets(level = 1, day = 1))
    }

    @Test
    fun secondDayAddsJabs() {
        assertEquals(listOf(12 to "Uppercuts", 10 to "Jabs"), targets(level = 1, day = 2))
    }

    @Test
    fun sixthDayUsesEveryPunch() {
        assertEquals(
            listOf("Jabs", "Crosses", "Left Hooks", "Right Hooks", "Uppercuts"),
            targets(level = 1, day = 6).map { it.second }
        )
    }

    @Test
    fun higherLevelAsksForMorePunches() {
        assertEquals(listOf(20 to "Uppercuts"), targets(level = 5, day = 1))
        PresetExercises.dailyProgram(1).zip(PresetExercises.dailyProgram(2)).forEach { (easy, hard) ->
            assertTrue(hard.targetReps > easy.targetReps)
        }
    }

    @Test
    fun routineListIsTheProgramThenTheOriginalDrills() {
        val routines = PresetExercises.routinesFor(3)
        assertEquals(PresetExercises.dailyProgram(3).map { it.id }, routines.take(7).map { it.id })
        assertEquals(
            listOf(PresetExercises.DRILL_PRECISION_COMBO, PresetExercises.DRILL_HOOKS_BURNOUT),
            routines.drop(7)
        )
    }
}
