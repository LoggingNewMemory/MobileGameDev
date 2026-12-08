package amba.dojo.pulse.vision

/**
 * Where a fighter is in the 7-day program.
 * Each session moves to the next day; points earned in the program raise the level.
 */
data class ProgramProgress(val sessions: Int = 0, val points: Int = 0) {

    val day: Int get() = sessions % DAYS + 1

    val level: Int get() = (points / POINTS_PER_LEVEL + 1).coerceAtMost(MAX_LEVEL)

    /** A session with no punches does not count. */
    fun afterSession(strikes: Int, earnedPoints: Int): ProgramProgress =
        if (strikes <= 0) this else ProgramProgress(sessions + 1, points + earnedPoints)

    companion object {
        const val DAYS = 7
        const val POINTS_PER_LEVEL = 100
        const val MAX_LEVEL = 10
    }
}
