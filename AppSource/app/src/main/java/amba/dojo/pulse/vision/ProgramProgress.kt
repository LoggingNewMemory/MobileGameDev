package amba.dojo.pulse.vision

/**
 * Where a fighter is in the 7-day program.
 * Each session moves to the next day; points earned in the program raise the level.
 */
data class ProgramProgress(val sessions: Int = 0, val points: Int = 0) {

    val day: Int get() = sessions % DAYS + 1

    companion object {
        const val DAYS = 7
    }
}
