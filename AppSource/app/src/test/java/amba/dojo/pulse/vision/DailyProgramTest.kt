package amba.dojo.pulse.vision

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar

class DailyProgramTest {

    private fun targets(level: Int, day: Int) =
        PresetExercises.dailyProgram(level)[day - 1].steps.map { it.targetCount to it.targetPunchName }

    @Test
    fun programCoversSevenDays() {
        assertEquals(7, PresetExercises.DAILY_PROGRAM.size)
        assertEquals(7, PresetExercises.DAILY_PROGRAM.map { it.dayOfWeek }.distinct().size)
    }

    @Test
    fun baseMaxPointsMatchTheProgram() {
        assertEquals(
            listOf(128, 60, 175, 100, 140, 90, 36),
            PresetExercises.DAILY_PROGRAM.map { it.baseMaxPoints }
        )
    }

    @Test
    fun todaysDrillFollowsTheCalendar() {
        // 7 December 2026 is a Monday.
        val monday = GregorianCalendar(2026, Calendar.DECEMBER, 7)
        assertEquals(PresetExercises.DAY_MONDAY, PresetExercises.forToday(monday))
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
