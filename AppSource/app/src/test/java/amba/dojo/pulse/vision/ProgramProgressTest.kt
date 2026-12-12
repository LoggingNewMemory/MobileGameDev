package amba.dojo.pulse.vision

import org.junit.Assert.assertEquals
import org.junit.Test

class ProgramProgressTest {

    @Test
    fun newFighterStartsAtWeekOneDayOneLevelOne() {
        assertEquals(1, ProgramProgress().week)
        assertEquals(1, ProgramProgress().day)
        assertEquals(1, ProgramProgress().level)
    }

    @Test
    fun eachSessionWithPunchesMovesToTheNextDayAndAddsPoints() {
        val next = ProgramProgress().afterSession(strikes = 10, earnedPoints = 50)
        assertEquals(ProgramProgress(sessions = 1, points = 50), next)
        assertEquals(2, next.day)
        assertEquals(1, next.week)
    }

    @Test
    fun sessionWithoutPunchesDoesNotAdvance() {
        assertEquals(ProgramProgress(), ProgramProgress().afterSession(strikes = 0, earnedPoints = 10))
    }

    @Test
    fun dayWrapsAndWeekAdvancesAfterSevenSessions() {
        assertEquals(7, ProgramProgress(sessions = 6).day)
        assertEquals(1, ProgramProgress(sessions = 6).week)
        assertEquals(1, ProgramProgress(sessions = 7).day)
        assertEquals(2, ProgramProgress(sessions = 7).week)
    }

    @Test
    fun earnedLevelRisesEveryHundredPointsUpToTen() {
        assertEquals(1, ProgramProgress(points = 99).level)
        assertEquals(2, ProgramProgress(points = 100).level)
        assertEquals(10, ProgramProgress(points = 5000).level)
    }

    @Test
    fun userCanChangeLevelAndItPersistsAcrossSessions() {
        val custom = ProgramProgress().withLevel(6)
        assertEquals(6, custom.level)
        assertEquals(1, custom.earnedLevel)

        val after = custom.afterSession(strikes = 20, earnedPoints = 40)
        assertEquals(6, after.level)
        assertEquals(2, after.day)

        // Clamps to valid range 1..10
        assertEquals(1, custom.withLevel(0).level)
        assertEquals(10, custom.withLevel(99).level)
    }
}
