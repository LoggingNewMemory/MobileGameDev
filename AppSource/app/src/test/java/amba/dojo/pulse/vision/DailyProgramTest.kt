package amba.dojo.pulse.vision

import org.junit.Assert.assertEquals
import org.junit.Test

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
}
