package amba.dojo.pulse.vision

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar

class DailyProgramTest {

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
    fun dailyDrillsFollowTheOriginalDrills() {
        assertEquals(PresetExercises.DAILY_PROGRAM, PresetExercises.ALL_ROUTINES.drop(2))
    }
}
