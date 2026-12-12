package amba.dojo.pulse.vision

import androidx.compose.ui.graphics.Color
import kotlin.random.Random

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
    val steps: List<ExerciseStep>
) {
    val targetReps: Int get() = steps.sumOf { it.targetCount }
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

    private val ALL_TECHNIQUES = listOf(UPPERCUTS, JABS, CROSSES, LEFT_HOOKS, RIGHT_HOOKS)

    private data class DayTemplate(
        val minTechniques: Int,
        val maxTechniques: Int,
        val baseRepChoices: List<Int>
    )

    /** Weekly intensity curve: builds from warm-up (Day 1) to peak (Day 6) and light speed recovery (Day 7). */
    private val DAY_TEMPLATES = listOf(
        DayTemplate(1, 2, listOf(10, 12, 14)),
        DayTemplate(2, 2, listOf(10, 12, 14)),
        DayTemplate(2, 3, listOf(10, 12, 14)),
        DayTemplate(3, 3, listOf(10, 12, 14, 15)),
        DayTemplate(3, 4, listOf(10, 12, 14, 15)),
        DayTemplate(4, 5, listOf(8, 10, 12)),
        DayTemplate(1, 2, listOf(12, 14, 16))
    )

    /** Each level adds a quarter of the level 1 reps. */
    private fun repsAt(level: Int, baseReps: Int): Int {
        val safeLevel = level.coerceIn(1, ProgramProgress.MAX_LEVEL)
        return baseReps + baseReps * (safeLevel - 1) / 4
    }

    /**
     * Generates a randomized 7-day boxing program for the given [week] and [level].
     * Deterministic within the same week so preview and camera training match,
     * while each new week produces a fresh set of combinations and rep targets.
     */
    fun dailyProgram(level: Int, week: Int = 1): List<TrainingExerciseRoutine> {
        val safeWeek = week.coerceAtLeast(1)
        val safeLevel = level.coerceIn(1, ProgramProgress.MAX_LEVEL)
        val rng = Random(safeWeek.toLong() * 0x9E3779B9L xor 0x517CC1B7L)
        var previousNames: List<String> = emptyList()

        return DAY_TEMPLATES.mapIndexed { index, template ->
            val day = index + 1
            val count = if (template.minTechniques == template.maxTechniques) {
                template.minTechniques
            } else {
                rng.nextInt(template.minTechniques, template.maxTechniques + 1)
            }

            var chosen = ALL_TECHNIQUES.shuffled(rng).take(count)
            if (chosen.map { it.name } == previousNames) {
                chosen = ALL_TECHNIQUES.shuffled(rng).take(count)
            }
            previousNames = chosen.map { it.name }

            val targets = chosen.map { technique ->
                val baseReps = template.baseRepChoices[rng.nextInt(template.baseRepChoices.size)]
                technique to baseReps
            }

            TrainingExerciseRoutine(
                id = "program_w${safeWeek}_day_$day",
                name = "Program Day $day",
                code = "SYS.W$safeWeek-D0$day",
                subtitle = "WEEK $safeWeek • DAY $day • LEVEL $safeLevel",
                description = targets.joinToString { it.first.name },
                steps = targets.mapIndexed { stepIndex, (technique, baseReps) ->
                    val reps = repsAt(safeLevel, baseReps)
                    ExerciseStep(
                        id = "program_w${safeWeek}_day_${day}_step_${stepIndex + 1}",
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
    }

    /** Everything the training screen can cycle through: program days first, so index = day - 1. */
    fun routinesFor(level: Int, week: Int = 1): List<TrainingExerciseRoutine> =
        dailyProgram(level, week) + listOf(DRILL_PRECISION_COMBO, DRILL_HOOKS_BURNOUT)
}
