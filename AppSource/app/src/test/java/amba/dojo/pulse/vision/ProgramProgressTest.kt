package amba.dojo.pulse.vision

import org.junit.Assert.assertEquals
import org.junit.Test

class ProgramProgressTest {

    @Test
    fun newFighterStartsAtDayOneLevelOne() {
        assertEquals(1, ProgramProgress().day)
        assertEquals(1, ProgramProgress().level)
    }

    @Test
    fun eachSessionWithPunchesMovesToTheNextDayAndAddsPoints() {
        val next = ProgramProgress().afterSession(strikes = 10, earnedPoints = 50)
        assertEquals(ProgramProgress(sessions = 1, points = 50), next)
        assertEquals(2, next.day)
    }

    @Test
    fun sessionWithoutPunchesDoesNotAdvance() {
        assertEquals(ProgramProgress(), ProgramProgress().afterSession(strikes = 0, earnedPoints = 10))
    }

    @Test
    fun dayWrapsAfterSevenSessions() {
        assertEquals(7, ProgramProgress(sessions = 6).day)
        assertEquals(1, ProgramProgress(sessions = 7).day)
    }

    @Test
    fun levelRisesEveryHundredPointsUpToTen() {
        assertEquals(1, ProgramProgress(points = 99).level)
        assertEquals(2, ProgramProgress(points = 100).level)
        assertEquals(10, ProgramProgress(points = 5000).level)
    }
}
