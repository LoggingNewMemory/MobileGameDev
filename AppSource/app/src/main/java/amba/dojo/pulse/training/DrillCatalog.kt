package amba.dojo.pulse.training

import androidx.compose.ui.graphics.Color
import amba.dojo.pulse.vision.ExerciseStep
import amba.dojo.pulse.vision.PunchType
import amba.dojo.pulse.vision.TrainingExerciseRoutine

/** A selectable focus mode inside a [DrillCategory] (e.g., Both Hands / Left / Right). */
data class DrillVariant(
    val id: String,
    val label: String,
    val description: String,
    val buildSteps: (reps: Int) -> List<ExerciseStep>
)

/** Top-level boxing training classification mapped directly to the Boxing dataset. */
data class DrillCategory(
    val id: String,
    val title: String,
    val group: String,
    val summary: String,
    val defaultReps: Int = 20,
    val repPresets: List<Int> = listOf(10, 20, 30, 50),
    val variants: List<DrillVariant>
)

/**
 * Central catalog of classified boxing drills built from the 6 dataset punch classes:
 * Left Jab, Strike, Left Hook, Right Hook, Left Uppercut, Right Uppercut.
 */
object DrillCatalog {

    /** Holds the most recently configured routine for launching camera training. */
    @Volatile
    var activeCustomRoutine: TrainingExerciseRoutine? = null

    /** Optional (planId, dayNumber) if the active custom routine was launched from a Custom Plan. */
    @Volatile
    var activeCustomPlanDay: Pair<String, Int>? = null

    val filterGroups: List<String> = listOf("All", "Straight", "Uppercut", "Hook", "Combo")

    val categories: List<DrillCategory> = listOf(
        DrillCategory(
            id = "jab",
            title = "Jab Training",
            group = "Straight",
            summary = "Lead-hand speed, straight extension, and rapid guard snap.",
            defaultReps = 20,
            variants = listOf(
                DrillVariant(
                    id = "jab_standard",
                    label = "Single Set",
                    description = "Continuous lead-hand jabs with tight guard recovery.",
                    buildSteps = { reps ->
                        listOf(
                            ExerciseStep(
                                id = "jab_single",
                                title = "Do $reps Jabs",
                                targetCount = reps,
                                targetPunchName = "Jabs",
                                instruction = "Snap lead left hand straight out and whip back to cheek.",
                                badgeColor = Color(0xFF64B5F6),
                                matches = { it == PunchType.JAB }
                            )
                        )
                    }
                ),
                DrillVariant(
                    id = "jab_intervals",
                    label = "Speed Intervals",
                    description = "Form round followed by rapid-fire jab burst.",
                    buildSteps = { reps ->
                        val first = (reps / 2).coerceAtLeast(5)
                        val second = (reps - first).coerceAtLeast(5)
                        listOf(
                            ExerciseStep(
                                id = "jab_form",
                                title = "Do $first Crisp Jabs",
                                targetCount = first,
                                targetPunchName = "Crisp Jabs",
                                instruction = "Full extension on each jab; keep rear hand on chin.",
                                badgeColor = Color(0xFF64B5F6),
                                matches = { it == PunchType.JAB }
                            ),
                            ExerciseStep(
                                id = "jab_rapid",
                                title = "Do $second Rapid Jabs",
                                targetCount = second,
                                targetPunchName = "Rapid Jabs",
                                instruction = "Burst speed with crisp retraction back to guard.",
                                badgeColor = Color(0xFF22D3EE),
                                matches = { it == PunchType.JAB }
                            )
                        )
                    }
                )
            )
        ),
        DrillCategory(
            id = "strike",
            title = "Cross Strike Training",
            group = "Straight",
            summary = "Rear-hand straight power driven by hip and foot rotation.",
            defaultReps = 20,
            variants = listOf(
                DrillVariant(
                    id = "strike_power",
                    label = "Power Strikes",
                    description = "Full hip-rotation straight crosses.",
                    buildSteps = { reps ->
                        listOf(
                            ExerciseStep(
                                id = "strike_single",
                                title = "Do $reps Strikes",
                                targetCount = reps,
                                targetPunchName = "Strikes",
                                instruction = "Pivot rear foot and drive right cross straight through target.",
                                badgeColor = Color(0xFFFFB74D),
                                matches = { it == PunchType.STRIKE }
                            )
                        )
                    }
                ),
                DrillVariant(
                    id = "strike_jab_cross",
                    label = "Jab & Cross",
                    description = "Warm up with lead jabs, finish with rear strikes.",
                    buildSteps = { reps ->
                        val first = (reps / 2).coerceAtLeast(5)
                        val second = (reps - first).coerceAtLeast(5)
                        listOf(
                            ExerciseStep(
                                id = "sc_jab",
                                title = "Do $first Jabs",
                                targetCount = first,
                                targetPunchName = "Jabs",
                                instruction = "Set range with crisp lead jabs.",
                                badgeColor = Color(0xFF64B5F6),
                                matches = { it == PunchType.JAB }
                            ),
                            ExerciseStep(
                                id = "sc_strike",
                                title = "Do $second Strikes",
                                targetCount = second,
                                targetPunchName = "Strikes",
                                instruction = "Rotate hips and fire rear cross straight.",
                                badgeColor = Color(0xFFFFB74D),
                                matches = { it == PunchType.STRIKE }
                            )
                        )
                    }
                )
            )
        ),
        DrillCategory(
            id = "uppercut",
            title = "Uppercut Training",
            group = "Uppercut",
            summary = "Vertical upward strikes driven from legs and hips to chin height.",
            defaultReps = 20,
            variants = listOf(
                DrillVariant(
                    id = "uppercut_both",
                    label = "Both Hands",
                    description = "Left uppercuts followed by right uppercuts.",
                    buildSteps = { reps ->
                        val left = (reps / 2).coerceAtLeast(5)
                        val right = (reps - left).coerceAtLeast(5)
                        listOf(
                            ExerciseStep(
                                id = "up_left",
                                title = "Do $left Left Uppercuts",
                                targetCount = left,
                                targetPunchName = "Left Uppercuts",
                                instruction = "Dip lead shoulder slightly and drive left fist upward to chin.",
                                badgeColor = Color(0xFFFFB3BA),
                                matches = { it == PunchType.LEFT_UPPERCUT }
                            ),
                            ExerciseStep(
                                id = "up_right",
                                title = "Do $right Right Uppercuts",
                                targetCount = right,
                                targetPunchName = "Right Uppercuts",
                                instruction = "Drive off rear foot and thrust right fist vertically upward.",
                                badgeColor = Color(0xFF4FC3F7),
                                matches = { it == PunchType.RIGHT_UPPERCUT }
                            )
                        )
                    }
                ),
                DrillVariant(
                    id = "uppercut_left",
                    label = "Left Only",
                    description = "Isolate lead-hand uppercut mechanics.",
                    buildSteps = { reps ->
                        listOf(
                            ExerciseStep(
                                id = "up_left_only",
                                title = "Do $reps Left Uppercuts",
                                targetCount = reps,
                                targetPunchName = "Left Uppercuts",
                                instruction = "Keep hand above waist, bend elbow ~90°, and drive upward.",
                                badgeColor = Color(0xFFFFB3BA),
                                matches = { it == PunchType.LEFT_UPPERCUT }
                            )
                        )
                    }
                ),
                DrillVariant(
                    id = "uppercut_right",
                    label = "Right Only",
                    description = "Isolate rear-hand uppercut hip thrust.",
                    buildSteps = { reps ->
                        listOf(
                            ExerciseStep(
                                id = "up_right_only",
                                title = "Do $reps Right Uppercuts",
                                targetCount = reps,
                                targetPunchName = "Right Uppercuts",
                                instruction = "Use leg drive and hip thrust to launch right uppercut.",
                                badgeColor = Color(0xFF4FC3F7),
                                matches = { it == PunchType.RIGHT_UPPERCUT }
                            )
                        )
                    }
                )
            )
        ),
        DrillCategory(
            id = "hook",
            title = "Hook Training",
            group = "Hook",
            summary = "Horizontal rotational strikes at chin level with 90° elbow lock.",
            defaultReps = 20,
            variants = listOf(
                DrillVariant(
                    id = "hook_both",
                    label = "Both Hands",
                    description = "Left hooks followed by right hooks.",
                    buildSteps = { reps ->
                        val left = (reps / 2).coerceAtLeast(5)
                        val right = (reps - left).coerceAtLeast(5)
                        listOf(
                            ExerciseStep(
                                id = "hk_left",
                                title = "Do $left Left Hooks",
                                targetCount = left,
                                targetPunchName = "Left Hooks",
                                instruction = "Pivot lead heel and swing left arm across at chin height.",
                                badgeColor = Color(0xFFBA68C8),
                                matches = { it == PunchType.LEFT_HOOK }
                            ),
                            ExerciseStep(
                                id = "hk_right",
                                title = "Do $right Right Hooks",
                                targetCount = right,
                                targetPunchName = "Right Hooks",
                                instruction = "Turn off rear foot and whip right hook across target.",
                                badgeColor = Color(0xFF81C784),
                                matches = { it == PunchType.RIGHT_HOOK }
                            )
                        )
                    }
                ),
                DrillVariant(
                    id = "hook_left",
                    label = "Left Only",
                    description = "Isolate lead-hand hook rotation and guard.",
                    buildSteps = { reps ->
                        listOf(
                            ExerciseStep(
                                id = "hk_left_only",
                                title = "Do $reps Left Hooks",
                                targetCount = reps,
                                targetPunchName = "Left Hooks",
                                instruction = "Keep forearm parallel to the floor and snap back to cheek.",
                                badgeColor = Color(0xFFBA68C8),
                                matches = { it == PunchType.LEFT_HOOK }
                            )
                        )
                    }
                ),
                DrillVariant(
                    id = "hook_right",
                    label = "Right Only",
                    description = "Isolate rear-hand hook power and recovery.",
                    buildSteps = { reps ->
                        listOf(
                            ExerciseStep(
                                id = "hk_right_only",
                                title = "Do $reps Right Hooks",
                                targetCount = reps,
                                targetPunchName = "Right Hooks",
                                instruction = "Compact arc with full hip rotation; guard snaps back immediately.",
                                badgeColor = Color(0xFF81C784),
                                matches = { it == PunchType.RIGHT_HOOK }
                            )
                        )
                    }
                )
            )
        ),
        DrillCategory(
            id = "combo",
            title = "Combo Training",
            group = "Combo",
            summary = "Multi-punch sequences combining straights, hooks, and uppercuts.",
            defaultReps = 30,
            repPresets = listOf(18, 30, 48, 60),
            variants = listOf(
                DrillVariant(
                    id = "combo_precision",
                    label = "Uppercut & Jab",
                    description = "Alternate elevation uppercuts with snappy lead jabs.",
                    buildSteps = { reps ->
                        val half = (reps / 2).coerceAtLeast(5)
                        val rest = (reps - half).coerceAtLeast(5)
                        listOf(
                            ExerciseStep(
                                id = "cp_upper",
                                title = "Do $half Uppercuts",
                                targetCount = half,
                                targetPunchName = "Uppercuts",
                                instruction = "Drive upward from hips to chin with elbow ~90°.",
                                badgeColor = Color(0xFFFFB3BA),
                                matches = { it == PunchType.LEFT_UPPERCUT || it == PunchType.RIGHT_UPPERCUT }
                            ),
                            ExerciseStep(
                                id = "cp_jab",
                                title = "Do $rest Jabs",
                                targetCount = rest,
                                targetPunchName = "Jabs",
                                instruction = "Snap lead hand straight and recover rapidly to guard.",
                                badgeColor = Color(0xFF64B5F6),
                                matches = { it == PunchType.JAB }
                            )
                        )
                    }
                ),
                DrillVariant(
                    id = "combo_hooks_upper",
                    label = "Hooks & Uppercuts",
                    description = "Rotational left/right hooks followed by vertical uppercuts.",
                    buildSteps = { reps ->
                        val third = (reps / 3).coerceAtLeast(4)
                        val last = (reps - third * 2).coerceAtLeast(4)
                        listOf(
                            ExerciseStep(
                                id = "chu_lhook",
                                title = "Do $third Left Hooks",
                                targetCount = third,
                                targetPunchName = "Left Hooks",
                                instruction = "Swing left arm horizontally with lead hip rotation.",
                                badgeColor = Color(0xFFBA68C8),
                                matches = { it == PunchType.LEFT_HOOK }
                            ),
                            ExerciseStep(
                                id = "chu_rhook",
                                title = "Do $third Right Hooks",
                                targetCount = third,
                                targetPunchName = "Right Hooks",
                                instruction = "Pivot rear foot and whip right hook across.",
                                badgeColor = Color(0xFF81C784),
                                matches = { it == PunchType.RIGHT_HOOK }
                            ),
                            ExerciseStep(
                                id = "chu_upper",
                                title = "Do $last Uppercuts",
                                targetCount = last,
                                targetPunchName = "Uppercuts",
                                instruction = "Alternate crisp left and right uppercuts.",
                                badgeColor = Color(0xFF4FC3F7),
                                matches = { it == PunchType.LEFT_UPPERCUT || it == PunchType.RIGHT_UPPERCUT }
                            )
                        )
                    }
                ),
                DrillVariant(
                    id = "combo_all_six",
                    label = "6-Punch Gauntlet",
                    description = "Full circuit across all 6 punches in the dataset.",
                    buildSteps = { reps ->
                        val perPunch = (reps / 6).coerceAtLeast(3)
                        listOf(
                            ExerciseStep(
                                id = "g_jab",
                                title = "Do $perPunch Jabs",
                                targetCount = perPunch,
                                targetPunchName = "Jabs",
                                instruction = "Snap lead hand straight out and back to guard.",
                                badgeColor = Color(0xFF64B5F6),
                                matches = { it == PunchType.JAB }
                            ),
                            ExerciseStep(
                                id = "g_strike",
                                title = "Do $perPunch Strikes",
                                targetCount = perPunch,
                                targetPunchName = "Strikes",
                                instruction = "Rotate hips and drive rear cross straight.",
                                badgeColor = Color(0xFFFFB74D),
                                matches = { it == PunchType.STRIKE }
                            ),
                            ExerciseStep(
                                id = "g_lhook",
                                title = "Do $perPunch Left Hooks",
                                targetCount = perPunch,
                                targetPunchName = "Left Hooks",
                                instruction = "Swing lead arm horizontally at chin level.",
                                badgeColor = Color(0xFFBA68C8),
                                matches = { it == PunchType.LEFT_HOOK }
                            ),
                            ExerciseStep(
                                id = "g_rhook",
                                title = "Do $perPunch Right Hooks",
                                targetCount = perPunch,
                                targetPunchName = "Right Hooks",
                                instruction = "Turn off rear foot and whip right hook across.",
                                badgeColor = Color(0xFF81C784),
                                matches = { it == PunchType.RIGHT_HOOK }
                            ),
                            ExerciseStep(
                                id = "g_lupper",
                                title = "Do $perPunch Left Uppercuts",
                                targetCount = perPunch,
                                targetPunchName = "Left Uppercuts",
                                instruction = "Dip lead shoulder and drive left uppercut upward.",
                                badgeColor = Color(0xFFFFB3BA),
                                matches = { it == PunchType.LEFT_UPPERCUT }
                            ),
                            ExerciseStep(
                                id = "g_rupper",
                                title = "Do $perPunch Right Uppercuts",
                                targetCount = perPunch,
                                targetPunchName = "Right Uppercuts",
                                instruction = "Drive off rear foot and thrust right uppercut upward.",
                                badgeColor = Color(0xFF4FC3F7),
                                matches = { it == PunchType.RIGHT_UPPERCUT }
                            )
                        )
                    }
                )
            )
        )
    )

    fun findById(id: String): DrillCategory =
        categories.firstOrNull { it.id == id } ?: categories.first()

    fun buildRoutine(
        category: DrillCategory,
        variant: DrillVariant,
        totalReps: Int
    ): TrainingExerciseRoutine {
        val safeReps = totalReps.coerceIn(5, 200)
        val steps = variant.buildSteps(safeReps)
        return TrainingExerciseRoutine(
            id = "custom_${category.id}_${variant.id}_$safeReps",
            name = "${category.title} • ${variant.label}",
            code = "SYS.${category.id.uppercase()}",
            subtitle = "TARGET: ${steps.sumOf { it.targetCount }} REPS",
            description = variant.description,
            steps = steps,
            category = category.group,
            tag = category.id.uppercase()
        )
    }
}
