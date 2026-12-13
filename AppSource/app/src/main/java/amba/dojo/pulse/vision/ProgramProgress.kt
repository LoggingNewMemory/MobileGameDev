package amba.dojo.pulse.vision

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Where a fighter is in the 7-day program.
 * Each completed day moves to the next day (at most one program day per calendar day);
 * every 7 sessions starts a new randomized week.
 * Points earned in the program raise the earned level, and fighters can also choose their own level.
 */
data class ProgramProgress(
    val sessions: Int = 0,
    val points: Int = 0,
    val selectedLevel: Int? = null,
    val lastCompletedDate: String? = null
) {
    /** 1-based day inside the current 7-day cycle (1..7). */
    val day: Int get() = sessions % DAYS + 1

    /** 1-based week number; increments every 7 completed sessions to generate a fresh program. */
    val week: Int get() = sessions / DAYS + 1

    /** Level earned automatically from Dojo Points (1..MAX_LEVEL). */
    val earnedLevel: Int get() = (points / POINTS_PER_LEVEL + 1).coerceIn(1, MAX_LEVEL)

    /** Active level used to scale workout reps (user override if set, otherwise earned level). */
    val level: Int get() = (selectedLevel ?: earnedLevel).coerceIn(1, MAX_LEVEL)

    /** True if the fighter already completed today's program day and must wait until tomorrow for the next day. */
    fun hasCompletedToday(todayKey: String = currentDayKey()): Boolean =
        lastCompletedDate != null && lastCompletedDate == todayKey

    /** Manually choose a training level (clamped to 1..MAX_LEVEL). */
    fun withLevel(newLevel: Int): ProgramProgress =
        copy(selectedLevel = newLevel.coerceIn(1, MAX_LEVEL))

    /**
     * A session with no punches does not count.
     * When [todayKey] is provided, at most one program day advances per calendar day.
     */
    fun afterSession(
        strikes: Int,
        earnedPoints: Int,
        todayKey: String? = null
    ): ProgramProgress {
        if (strikes <= 0) return this
        if (todayKey != null && hasCompletedToday(todayKey)) {
            return copy(points = points + earnedPoints)
        }
        return copy(
            sessions = sessions + 1,
            points = points + earnedPoints,
            lastCompletedDate = todayKey ?: lastCompletedDate
        )
    }

    companion object {
        const val DAYS = 7
        const val POINTS_PER_LEVEL = 100
        const val MAX_LEVEL = 10

        fun currentDayKey(nowMs: Long = System.currentTimeMillis()): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
    }
}
