package amba.dojo.pulse.vision

import org.junit.Assert.assertEquals
import org.junit.Test

class ProgramProgressTest {

    @Test
    fun newFighterStartsAtDayOneLevelOne() {
        assertEquals(1, ProgramProgress().day)
    }

    @Test
    fun dayWrapsAfterSevenSessions() {
        assertEquals(7, ProgramProgress(sessions = 6).day)
        assertEquals(1, ProgramProgress(sessions = 7).day)
    }
}
