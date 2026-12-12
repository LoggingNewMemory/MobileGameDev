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
    val steps: List<ExerciseStep>,
    val category: String = "Program",
    val tag: String = "DRILL"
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
        category = "Combo",
        tag = "COMBO",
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
        category = "Combo",
        tag = "COMBO",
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

    /**
     * Standalone technique drills built around every punch class in the Boxing dataset
     * (Left Jab, Strike, Left Hook, Right Hook, Left Uppercut, Right Uppercut).
     * Rep counts scale with the fighter's selected training [level].
     */
    fun focusedDrills(level: Int = 1): List<TrainingExerciseRoutine> {
        val safeLevel = level.coerceIn(1, ProgramProgress.MAX_LEVEL)
        fun r(base: Int) = repsAt(safeLevel, base)

        return listOf(
            TrainingExerciseRoutine(
                id = "drill_jab",
                name = "Jab Training",
                code = "SYS.JAB-01",
                subtitle = "TARGET: LEAD HAND SPEED & SNAP",
                description = "Sharpen lead-hand jab extension and rapid guard recovery.",
                category = "Straight",
                tag = "JAB",
                steps = listOf(
                    ExerciseStep(
                        id = "jab_warmup",
                        title = "Do ${r(12)} Crisp Jabs",
                        targetCount = r(12),
                        targetPunchName = "Crisp Jabs",
                        instruction = "Snap lead left hand straight out and whip back to cheek.",
                        badgeColor = Color(0xFF64B5F6),
                        matches = { it == PunchType.JAB }
                    ),
                    ExerciseStep(
                        id = "jab_rapid",
                        title = "Do ${r(16)} Rapid Jabs",
                        targetCount = r(16),
                        targetPunchName = "Rapid Jabs",
                        instruction = "Keep rear guard glued to chin and fire rapid straight jabs.",
                        badgeColor = Color(0xFF22D3EE),
                        matches = { it == PunchType.JAB }
                    )
                )
            ),
            TrainingExerciseRoutine(
                id = "drill_uppercut",
                name = "Uppercut Training",
                code = "SYS.UPC-01",
                subtitle = "TARGET: VERTICAL CHIN ELEVATION",
                description = "Train left, right, and alternating uppercuts driven from the hips.",
                category = "Uppercut",
                tag = "UPPERCUT",
                steps = listOf(
                    ExerciseStep(
                        id = "uppercut_left",
                        title = "Do ${r(12)} Left Uppercuts",
                        targetCount = r(12),
                        targetPunchName = "Left Uppercuts",
                        instruction = "Dip lead shoulder slightly and drive left fist upward toward chin.",
                        badgeColor = Color(0xFFFFB3BA),
                        matches = { it == PunchType.LEFT_UPPERCUT }
                    ),
                    ExerciseStep(
                        id = "uppercut_right",
                        title = "Do ${r(12)} Right Uppercuts",
                        targetCount = r(12),
                        targetPunchName = "Right Uppercuts",
                        instruction = "Drive off rear foot and thrust right fist vertically upward.",
                        badgeColor = Color(0xFF4FC3F7),
                        matches = { it == PunchType.RIGHT_UPPERCUT }
                    ),
                    ExerciseStep(
                        id = "uppercut_alt",
                        title = "Do ${r(16)} Alternating Uppercuts",
                        targetCount = r(16),
                        targetPunchName = "Uppercuts",
                        instruction = "Flow left and right uppercuts while keeping elbows bent ~90°.",
                        badgeColor = Color(0xFF22D3EE),
                        matches = { it == PunchType.LEFT_UPPERCUT || it == PunchType.RIGHT_UPPERCUT }
                    )
                )
            ),
            TrainingExerciseRoutine(
                id = "drill_strike",
                name = "Cross Strike Training",
                code = "SYS.STR-01",
                subtitle = "TARGET: REAR HAND STRAIGHT POWER",
                description = "Full hip rotation straight crosses with fast chin recovery.",
                category = "Straight",
                tag = "STRIKE",
                steps = listOf(
                    ExerciseStep(
                        id = "strike_power",
                        title = "Do ${r(12)} Power Strikes",
                        targetCount = r(12),
                        targetPunchName = "Power Strikes",
                        instruction = "Pivot rear foot and drive right cross straight through target.",
                        badgeColor = Color(0xFFFFB74D),
                        matches = { it == PunchType.STRIKE }
                    ),
                    ExerciseStep(
                        id = "strike_rapid",
                        title = "Do ${r(14)} Rapid Strikes",
                        targetCount = r(14),
                        targetPunchName = "Rapid Strikes",
                        instruction = "Keep lead hand high in guard and snap rear strikes cleanly.",
                        badgeColor = Color(0xFFFF8A65),
                        matches = { it == PunchType.STRIKE }
                    )
                )
            ),
            TrainingExerciseRoutine(
                id = "drill_hook",
                name = "Hook Training",
                code = "SYS.HOK-01",
                subtitle = "TARGET: HORIZONTAL TORQUE",
                description = "Build rotational knockout power with left and right hooks.",
                category = "Hook",
                tag = "HOOK",
                steps = listOf(
                    ExerciseStep(
                        id = "hook_left",
                        title = "Do ${r(12)} Left Hooks",
                        targetCount = r(12),
                        targetPunchName = "Left Hooks",
                        instruction = "Lock elbow at 90° and whip left hook horizontally at chin level.",
                        badgeColor = Color(0xFFBA68C8),
                        matches = { it == PunchType.LEFT_HOOK }
                    ),
                    ExerciseStep(
                        id = "hook_right",
                        title = "Do ${r(12)} Right Hooks",
                        targetCount = r(12),
                        targetPunchName = "Right Hooks",
                        instruction = "Pivot rear hip and swing right hook cleanly across target.",
                        badgeColor = Color(0xFF81C784),
                        matches = { it == PunchType.RIGHT_HOOK }
                    ),
                    ExerciseStep(
                        id = "hook_alt",
                        title = "Do ${r(16)} Alternating Hooks",
                        targetCount = r(16),
                        targetPunchName = "Hooks",
                        instruction = "Alternate left and right hooks without dropping your guard.",
                        badgeColor = Color(0xFF22D3EE),
                        matches = { it == PunchType.LEFT_HOOK || it == PunchType.RIGHT_HOOK }
                    )
                )
            ),
            TrainingExerciseRoutine(
                id = "drill_left_uppercut",
                name = "Left Uppercut Focus",
                code = "SYS.UPC-L",
                subtitle = "TARGET: LEAD UPPERCUT PRECISION",
                description = "Isolate lead-hand uppercut mechanics and tight shoulder dip.",
                category = "Uppercut",
                tag = "UPPER L",
                steps = listOf(
                    ExerciseStep(
                        id = "l_upper_form",
                        title = "Do ${r(12)} Left Uppercuts",
                        targetCount = r(12),
                        targetPunchName = "Left Uppercuts",
                        instruction = "Bend knees slightly and explode upward with your lead hand.",
                        badgeColor = Color(0xFFFFB3BA),
                        matches = { it == PunchType.LEFT_UPPERCUT }
                    ),
                    ExerciseStep(
                        id = "l_upper_speed",
                        title = "Do ${r(15)} Rapid Left Uppercuts",
                        targetCount = r(15),
                        targetPunchName = "Rapid Left Uppercuts",
                        instruction = "Keep hand above waist and snap directly back to guard.",
                        badgeColor = Color(0xFFFF8A80),
                        matches = { it == PunchType.LEFT_UPPERCUT }
                    )
                )
            ),
            TrainingExerciseRoutine(
                id = "drill_right_uppercut",
                name = "Right Uppercut Focus",
                code = "SYS.UPC-R",
                subtitle = "TARGET: REAR UPPERCUT POWER",
                description = "Isolate rear-hand uppercut hip thrust and vertical snap.",
                category = "Uppercut",
                tag = "UPPER R",
                steps = listOf(
                    ExerciseStep(
                        id = "r_upper_form",
                        title = "Do ${r(12)} Right Uppercuts",
                        targetCount = r(12),
                        targetPunchName = "Right Uppercuts",
                        instruction = "Drive off rear foot and launch right fist vertically to chin height.",
                        badgeColor = Color(0xFF4FC3F7),
                        matches = { it == PunchType.RIGHT_UPPERCUT }
                    ),
                    ExerciseStep(
                        id = "r_upper_speed",
                        title = "Do ${r(15)} Rapid Right Uppercuts",
                        targetCount = r(15),
                        targetPunchName = "Rapid Right Uppercuts",
                        instruction = "Use hip thrust, keep lead hand glued to cheek.",
                        badgeColor = Color(0xFF22D3EE),
                        matches = { it == PunchType.RIGHT_UPPERCUT }
                    )
                )
            ),
            TrainingExerciseRoutine(
                id = "drill_left_hook",
                name = "Left Hook Focus",
                code = "SYS.HOK-L",
                subtitle = "TARGET: LEAD HOOK ROTATION",
                description = "Isolate lead-hand hook angle and forearm alignment.",
                category = "Hook",
                tag = "HOOK L",
                steps = listOf(
                    ExerciseStep(
                        id = "l_hook_form",
                        title = "Do ${r(12)} Left Hooks",
                        targetCount = r(12),
                        targetPunchName = "Left Hooks",
                        instruction = "Pivot lead heel and swing left arm across parallel to the ground.",
                        badgeColor = Color(0xFFBA68C8),
                        matches = { it == PunchType.LEFT_HOOK }
                    ),
                    ExerciseStep(
                        id = "l_hook_speed",
                        title = "Do ${r(15)} Rapid Left Hooks",
                        targetCount = r(15),
                        targetPunchName = "Rapid Left Hooks",
                        instruction = "Keep elbow at ~90° and snap straight back to guard.",
                        badgeColor = Color(0xFFCE93D8),
                        matches = { it == PunchType.LEFT_HOOK }
                    )
                )
            ),
            TrainingExerciseRoutine(
                id = "drill_right_hook",
                name = "Right Hook Focus",
                code = "SYS.HOK-R",
                subtitle = "TARGET: REAR HOOK SNAP",
                description = "Isolate rear-hand hook rotation and fast chin recovery.",
                category = "Hook",
                tag = "HOOK R",
                steps = listOf(
                    ExerciseStep(
                        id = "r_hook_form",
                        title = "Do ${r(12)} Right Hooks",
                        targetCount = r(12),
                        targetPunchName = "Right Hooks",
                        instruction = "Turn off rear foot and whip right hook across at chin height.",
                        badgeColor = Color(0xFF81C784),
                        matches = { it == PunchType.RIGHT_HOOK }
                    ),
                    ExerciseStep(
                        id = "r_hook_speed",
                        title = "Do ${r(15)} Rapid Right Hooks",
                        targetCount = r(15),
                        targetPunchName = "Rapid Right Hooks",
                        instruction = "Compact arc, full hip turn, immediate return to guard.",
                        badgeColor = Color(0xFF34D399),
                        matches = { it == PunchType.RIGHT_HOOK }
                    )
                )
            ),
            TrainingExerciseRoutine(
                id = "drill_six_punch",
                name = "6-Punch Full Gauntlet",
                code = "SYS.ALL-06",
                subtitle = "TARGET: ALL 6 DATASET PUNCHES",
                description = "Complete boxing circuit covering Jab, Strike, Hooks, and Uppercuts.",
                category = "Combo",
                tag = "ALL 6",
                steps = listOf(
                    ExerciseStep(
                        id = "gauntlet_jab",
                        title = "Do ${r(10)} Jabs",
                        targetCount = r(10),
                        targetPunchName = "Jabs",
                        instruction = "Snap lead hand straight out and back to guard.",
                        badgeColor = Color(0xFF64B5F6),
                        matches = { it == PunchType.JAB }
                    ),
                    ExerciseStep(
                        id = "gauntlet_strike",
                        title = "Do ${r(10)} Strikes",
                        targetCount = r(10),
                        targetPunchName = "Strikes",
                        instruction = "Rotate hips and drive rear cross straight.",
                        badgeColor = Color(0xFFFFB74D),
                        matches = { it == PunchType.STRIKE }
                    ),
                    ExerciseStep(
                        id = "gauntlet_l_hook",
                        title = "Do ${r(8)} Left Hooks",
                        targetCount = r(8),
                        targetPunchName = "Left Hooks",
                        instruction = "Swing lead arm horizontally at chin level.",
                        badgeColor = Color(0xFFBA68C8),
                        matches = { it == PunchType.LEFT_HOOK }
                    ),
                    ExerciseStep(
                        id = "gauntlet_r_hook",
                        title = "Do ${r(8)} Right Hooks",
                        targetCount = r(8),
                        targetPunchName = "Right Hooks",
                        instruction = "Turn off rear foot and whip right hook across.",
                        badgeColor = Color(0xFF81C784),
                        matches = { it == PunchType.RIGHT_HOOK }
                    ),
                    ExerciseStep(
                        id = "gauntlet_l_upper",
                        title = "Do ${r(8)} Left Uppercuts",
                        targetCount = r(8),
                        targetPunchName = "Left Uppercuts",
                        instruction = "Dip lead shoulder and drive left uppercut upward.",
                        badgeColor = Color(0xFFFFB3BA),
                        matches = { it == PunchType.LEFT_UPPERCUT }
                    ),
                    ExerciseStep(
                        id = "gauntlet_r_upper",
                        title = "Do ${r(8)} Right Uppercuts",
                        targetCount = r(8),
                        targetPunchName = "Right Uppercuts",
                        instruction = "Drive off rear foot and thrust right uppercut upward.",
                        badgeColor = Color(0xFF4FC3F7),
                        matches = { it == PunchType.RIGHT_UPPERCUT }
                    )
                )
            )
        )
    }

    /** Everything the training screen can cycle through: program days first, so index = day - 1. */
    fun routinesFor(level: Int, week: Int = 1): List<TrainingExerciseRoutine> =
        dailyProgram(level, week) + listOf(DRILL_PRECISION_COMBO, DRILL_HOOKS_BURNOUT) + focusedDrills(level)
}
