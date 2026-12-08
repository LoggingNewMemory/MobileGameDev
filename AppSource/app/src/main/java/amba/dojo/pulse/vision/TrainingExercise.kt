package amba.dojo.pulse.vision

import androidx.compose.ui.graphics.Color
import java.util.Calendar

data class ExerciseStep(
    val id: String,
    val title: String,
    val targetCount: Int,
    val targetPunchName: String,
    val instruction: String,
    val badgeColor: Color = Color(0xFF22D3EE),
    val matches: (PunchType) -> Boolean
)

data class TrainingExerciseRoutine(
    val id: String,
    val name: String,
    val code: String,
    val subtitle: String,
    val description: String,
    val steps: List<ExerciseStep>,
    val dayOfWeek: Int? = null,
    val pointsPerRep: Int = 0,
    val targetAngleMin: Double = 0.0,
    val targetAngleMax: Double = 0.0,
    val guardMinAngle: Double = 75.0,
    val repsPerScoringUnit: Int = 1
) {
    val targetReps: Int get() = steps.sumOf { it.targetCount }
    val baseMaxPoints: Int get() = targetReps / repsPerScoringUnit * pointsPerRep
}

object PresetExercises {
    /**
     * Primary Dummy Exercise Drill requested by user:
     * - Do 20 Uppercuts
     * - Do 15 Jabs
     * - Do 10 Jabs
     * - Do 15 Left Strikes
     */
    val DRILL_PRECISION_COMBO = TrainingExerciseRoutine(
        id = "combo_precision",
        name = "Precision Striking Drill",
        code = "SYS.DRL-01",
        subtitle = "TARGET: UPPERCUTS & JAB COMBO",
        description = "Sequential guided routine: focus on uppercut elevation and rapid jab snap.",
        steps = listOf(
            ExerciseStep(
                id = "step_1_uppercut",
                title = "Do 20 Uppercuts",
                targetCount = 20,
                targetPunchName = "Uppercuts",
                instruction = "Vertical strike: bend elbow ~90°, drive upward from hips to chin.",
                badgeColor = Color(0xFFFFB3BA),
                matches = { it == PunchType.LEFT_UPPERCUT || it == PunchType.RIGHT_UPPERCUT }
            ),
            ExerciseStep(
                id = "step_2_left_jab",
                title = "Do 15 Jabs",
                targetCount = 15,
                targetPunchName = "Jabs",
                instruction = "Snap lead arm straight forward and recover quickly to guard position.",
                badgeColor = Color(0xFF64B5F6),
                matches = { it == PunchType.JAB }
            ),
            ExerciseStep(
                id = "step_3_rapid_jab",
                title = "Do 10 Jabs",
                targetCount = 10,
                targetPunchName = "Rapid Jabs",
                instruction = "Burst speed: 10 rapid jabs in succession with tight guard.",
                badgeColor = Color(0xFF81C784),
                matches = { it == PunchType.JAB }
            ),
            ExerciseStep(
                id = "step_4_strikes",
                title = "Do 15 Left Strikes",
                targetCount = 15,
                targetPunchName = "Left Strikes",
                instruction = "Straight power: drive left hand straight with full torso rotation.",
                badgeColor = Color(0xFFFFB74D),
                matches = { it == PunchType.JAB }
            )
        )
    )

    /**
     * Rotational Hook & Uppercut conditioning drill
     */
    val DRILL_HOOKS_BURNOUT = TrainingExerciseRoutine(
        id = "rotational_burnout",
        name = "Power Hook & Uppercut",
        code = "SYS.DRL-02",
        subtitle = "TARGET: ROTATIONAL MOMENTUM",
        description = "Develop rotational kinetic power transfer via horizontal hooks and rapid uppercuts.",
        steps = listOf(
            ExerciseStep(
                id = "step_1_left_hook",
                title = "Do 15 Left Hooks",
                targetCount = 15,
                targetPunchName = "Left Hooks",
                instruction = "Swing left arm horizontally at chin level with lead hip rotation.",
                badgeColor = Color(0xFFFFB3BA),
                matches = { it == PunchType.LEFT_HOOK }
            ),
            ExerciseStep(
                id = "step_2_right_hook",
                title = "Do 15 Right Hooks",
                targetCount = 15,
                targetPunchName = "Right Hooks",
                instruction = "Drive off rear foot rotation and release right hook across target.",
                badgeColor = Color(0xFFBA68C8),
                matches = { it == PunchType.RIGHT_HOOK }
            ),
            ExerciseStep(
                id = "step_3_uppercuts",
                title = "Do 20 Uppercuts",
                targetCount = 20,
                targetPunchName = "Uppercuts",
                instruction = "Drive vertical upward strikes alternating left and right.",
                badgeColor = Color(0xFF4FC3F7),
                matches = { it == PunchType.LEFT_UPPERCUT || it == PunchType.RIGHT_UPPERCUT }
            )
        )
    )

    /**
     * 7-day boxing program, one drill per weekday.
     * Angles are elbow angles in degrees; points are base points before any bonus.
     */
    private fun day(
        dayOfWeek: Int,
        code: String,
        name: String,
        reps: Int,
        punchName: String,
        instruction: String,
        pointsPerRep: Int,
        angleMin: Double,
        angleMax: Double,
        badgeColor: Color,
        matches: (PunchType) -> Boolean,
        repsPerScoringUnit: Int = 1
    ) = TrainingExerciseRoutine(
        id = "daily_$dayOfWeek",
        name = name,
        code = code,
        subtitle = "TARGET: $reps ${punchName.uppercase()}",
        description = instruction,
        steps = listOf(
            ExerciseStep(
                id = "daily_${dayOfWeek}_step",
                title = "Do $reps $punchName",
                targetCount = reps,
                targetPunchName = punchName,
                instruction = instruction,
                badgeColor = badgeColor,
                matches = matches
            )
        ),
        dayOfWeek = dayOfWeek,
        pointsPerRep = pointsPerRep,
        targetAngleMin = angleMin,
        targetAngleMax = angleMax,
        repsPerScoringUnit = repsPerScoringUnit
    )

    private fun isUppercut(type: PunchType): Boolean =
        type == PunchType.LEFT_UPPERCUT || type == PunchType.RIGHT_UPPERCUT

    val DAY_MONDAY = day(
        dayOfWeek = Calendar.MONDAY,
        code = "SYS.DAY-01",
        name = "Monday Uppercuts",
        reps = 32,
        punchName = "Uppercuts",
        instruction = "Keep the elbow bent 75-105 degrees and drive up from the hips.",
        pointsPerRep = 4,
        angleMin = 75.0,
        angleMax = 105.0,
        badgeColor = Color(0xFFFFB3BA),
        matches = ::isUppercut
    )

    val DAY_TUESDAY = day(
        dayOfWeek = Calendar.TUESDAY,
        code = "SYS.DAY-02",
        name = "Tuesday Jabs",
        reps = 20,
        punchName = "Jabs",
        instruction = "Extend the lead arm to 160-178 degrees and snap back to guard.",
        pointsPerRep = 3,
        angleMin = 160.0,
        angleMax = 178.0,
        badgeColor = Color(0xFF64B5F6),
        matches = { it == PunchType.JAB }
    )

    val DAY_WEDNESDAY = day(
        dayOfWeek = Calendar.WEDNESDAY,
        code = "SYS.DAY-03",
        name = "Wednesday Uppercuts",
        reps = 35,
        punchName = "Uppercuts",
        instruction = "Alternate hands with the elbow bent 75-105 degrees.",
        pointsPerRep = 5,
        angleMin = 75.0,
        angleMax = 105.0,
        badgeColor = Color(0xFF4FC3F7),
        matches = ::isUppercut
    )

    val DAY_THURSDAY = day(
        dayOfWeek = Calendar.THURSDAY,
        code = "SYS.DAY-04",
        name = "Thursday Crosses",
        reps = 25,
        punchName = "Crosses",
        instruction = "Rotate the hips and extend the rear arm to 160-178 degrees.",
        pointsPerRep = 4,
        angleMin = 160.0,
        angleMax = 178.0,
        badgeColor = Color(0xFFFFB74D),
        matches = { it == PunchType.STRIKE }
    )

    val DAY_FRIDAY = day(
        dayOfWeek = Calendar.FRIDAY,
        code = "SYS.DAY-05",
        name = "Friday Hooks",
        reps = 28,
        punchName = "Hooks",
        instruction = "Hold the elbow at 85-100 degrees and turn through the punch.",
        pointsPerRep = 5,
        angleMin = 85.0,
        angleMax = 100.0,
        badgeColor = Color(0xFFBA68C8),
        matches = { it == PunchType.LEFT_HOOK || it == PunchType.RIGHT_HOOK }
    )

    val DAY_SATURDAY = day(
        dayOfWeek = Calendar.SATURDAY,
        code = "SYS.DAY-06",
        name = "Saturday Jab-Cross",
        reps = 30,
        punchName = "Jab-Cross Reps",
        instruction = "15 combos: jab then cross, each arm extended to 160-178 degrees.",
        pointsPerRep = 6,
        angleMin = 160.0,
        angleMax = 178.0,
        badgeColor = Color(0xFF81C784),
        matches = { it == PunchType.JAB || it == PunchType.STRIKE },
        repsPerScoringUnit = 2
    )

    val DAY_SUNDAY = day(
        dayOfWeek = Calendar.SUNDAY,
        code = "SYS.DAY-07",
        name = "Sunday Recovery Jabs",
        reps = 18,
        punchName = "Jabs",
        instruction = "Light and relaxed: extend to 160-178 degrees and keep the guard up.",
        pointsPerRep = 2,
        angleMin = 160.0,
        angleMax = 178.0,
        badgeColor = Color(0xFF90CAF9),
        matches = { it == PunchType.JAB }
    )

    val DAILY_PROGRAM = listOf(
        DAY_MONDAY,
        DAY_TUESDAY,
        DAY_WEDNESDAY,
        DAY_THURSDAY,
        DAY_FRIDAY,
        DAY_SATURDAY,
        DAY_SUNDAY
    )

    fun forToday(calendar: Calendar = Calendar.getInstance()): TrainingExerciseRoutine {
        val today = calendar.get(Calendar.DAY_OF_WEEK)
        return DAILY_PROGRAM.first { it.dayOfWeek == today }
    }

    // ---- 7-day program: techniques build up over the days, reps grow with the level ----

    private class Technique(
        val name: String,
        val instruction: String,
        val badgeColor: Color,
        val matches: (PunchType) -> Boolean
    )

    private val UPPERCUTS = Technique(
        "Uppercuts", "Bend the elbow and drive up from the hips to chin height.", Color(0xFFFFB3BA)
    ) { it == PunchType.LEFT_UPPERCUT || it == PunchType.RIGHT_UPPERCUT }

    private val JABS = Technique(
        "Jabs", "Snap the lead hand straight out and back to guard.", Color(0xFF64B5F6)
    ) { it == PunchType.JAB }

    private val CROSSES = Technique(
        "Crosses", "Rotate the hips and drive the rear hand straight.", Color(0xFFFFB74D)
    ) { it == PunchType.STRIKE }

    private val LEFT_HOOKS = Technique(
        "Left Hooks", "Swing the left arm across at chin level.", Color(0xFFBA68C8)
    ) { it == PunchType.LEFT_HOOK }

    private val RIGHT_HOOKS = Technique(
        "Right Hooks", "Turn off the rear foot and swing the right arm across.", Color(0xFF81C784)
    ) { it == PunchType.RIGHT_HOOK }

    /** Level 1 targets for each day. */
    private val PROGRAM: List<List<Pair<Technique, Int>>> = listOf(
        listOf(UPPERCUTS to 10),
        listOf(UPPERCUTS to 12, JABS to 10),
        listOf(UPPERCUTS to 12, JABS to 12, CROSSES to 10),
        listOf(JABS to 10, CROSSES to 10, LEFT_HOOKS to 10),
        listOf(LEFT_HOOKS to 10, RIGHT_HOOKS to 10, UPPERCUTS to 15),
        listOf(JABS to 10, CROSSES to 10, LEFT_HOOKS to 10, RIGHT_HOOKS to 10, UPPERCUTS to 10),
        listOf(JABS to 15)
    )

    /** Each level adds a quarter of the level 1 reps. */
    private fun repsAt(level: Int, baseReps: Int): Int = baseReps + baseReps * (level - 1) / 4

    fun dailyProgram(level: Int): List<TrainingExerciseRoutine> = PROGRAM.mapIndexed { index, targets ->
        val day = index + 1
        TrainingExerciseRoutine(
            id = "program_day_$day",
            name = "Program Day $day",
            code = "SYS.DAY-0$day",
            subtitle = "DAY $day • LEVEL $level",
            description = targets.joinToString { it.first.name },
            steps = targets.mapIndexed { stepIndex, (technique, baseReps) ->
                val reps = repsAt(level, baseReps)
                ExerciseStep(
                    id = "program_day_${day}_step_${stepIndex + 1}",
                    title = "Do $reps ${technique.name}",
                    targetCount = reps,
                    targetPunchName = technique.name,
                    instruction = technique.instruction,
                    badgeColor = technique.badgeColor,
                    matches = technique.matches
                )
            }
        )
    }

    /** Everything the training screen can cycle through: program days first, so index = day - 1. */
    fun routinesFor(level: Int): List<TrainingExerciseRoutine> =
        dailyProgram(level) + listOf(DRILL_PRECISION_COMBO, DRILL_HOOKS_BURNOUT)

    val ALL_ROUTINES = routinesFor(1)
}
