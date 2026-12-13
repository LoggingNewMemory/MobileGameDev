package amba.dojo.pulse.training

import androidx.compose.ui.graphics.Color
import amba.dojo.pulse.vision.ExerciseStep
import amba.dojo.pulse.vision.PunchType
import amba.dojo.pulse.vision.TrainingExerciseRoutine
import java.util.UUID

/**
 * Punch targets selectable when building a custom training set or custom plan day.
 * Maps directly to the 6 boxing dataset punch classes.
 */
enum class CustomPunchOption(
    val label: String,
    val shortLabel: String,
    val instruction: String,
    val badgeColor: Color
) {
    JAB(
        label = "Left Jab",
        shortLabel = "Jabs",
        instruction = "Snap lead left hand straight out and whip back to cheek.",
        badgeColor = Color(0xFF64B5F6)
    ),
    STRIKE(
        label = "Cross Strike",
        shortLabel = "Strikes",
        instruction = "Pivot rear foot and drive right cross straight through target.",
        badgeColor = Color(0xFFFFB74D)
    ),
    LEFT_HOOK(
        label = "Left Hook",
        shortLabel = "Left Hooks",
        instruction = "Keep elbow at 90° and whip left hook horizontally at chin height.",
        badgeColor = Color(0xFFBA68C8)
    ),
    RIGHT_HOOK(
        label = "Right Hook",
        shortLabel = "Right Hooks",
        instruction = "Rotate rear hip and swing right hook cleanly at chin level.",
        badgeColor = Color(0xFF81C784)
    ),
    LEFT_UPPERCUT(
        label = "Left Uppercut",
        shortLabel = "Left Uppercuts",
        instruction = "Dip lead shoulder and drive left fist vertically upward to chin.",
        badgeColor = Color(0xFFFFB3BA)
    ),
    RIGHT_UPPERCUT(
        label = "Right Uppercut",
        shortLabel = "Right Uppercuts",
        instruction = "Drive off rear leg and thrust right uppercut straight upward.",
        badgeColor = Color(0xFF4FC3F7)
    ),
    ANY_HOOK(
        label = "Both Hooks",
        shortLabel = "Hooks",
        instruction = "Alternate left and right hooks with tight 90° elbow control.",
        badgeColor = Color(0xFFCE93D8)
    ),
    ANY_UPPERCUT(
        label = "Both Uppercuts",
        shortLabel = "Uppercuts",
        instruction = "Alternate left and right uppercuts driven from hips and legs.",
        badgeColor = Color(0xFFFF8A80)
    );

    fun matches(type: PunchType): Boolean = when (this) {
        JAB -> type == PunchType.JAB
        STRIKE -> type == PunchType.STRIKE
        LEFT_HOOK -> type == PunchType.LEFT_HOOK
        RIGHT_HOOK -> type == PunchType.RIGHT_HOOK
        LEFT_UPPERCUT -> type == PunchType.LEFT_UPPERCUT
        RIGHT_UPPERCUT -> type == PunchType.RIGHT_UPPERCUT
        ANY_HOOK -> type == PunchType.LEFT_HOOK || type == PunchType.RIGHT_HOOK
        ANY_UPPERCUT -> type == PunchType.LEFT_UPPERCUT || type == PunchType.RIGHT_UPPERCUT
    }

    companion object {
        fun fromKey(key: String): CustomPunchOption =
            entries.firstOrNull { it.name == key } ?: JAB
    }
}

data class CustomTrainingStep(
    val punchOptionKey: String,
    val reps: Int
) {
    val option: CustomPunchOption get() = CustomPunchOption.fromKey(punchOptionKey)

    fun toExerciseStep(idPrefix: String, index: Int): ExerciseStep {
        val safeReps = reps.coerceIn(5, 200)
        val opt = option
        return ExerciseStep(
            id = "${idPrefix}_step_$index",
            title = "Do $safeReps ${opt.shortLabel}",
            targetCount = safeReps,
            targetPunchName = opt.shortLabel,
            instruction = opt.instruction,
            badgeColor = opt.badgeColor,
            matches = { opt.matches(it) }
        )
    }
}

data class CustomTraining(
    val id: String = UUID.randomUUID().toString().take(12),
    val name: String,
    val steps: List<CustomTrainingStep>,
    val createdAtMs: Long = System.currentTimeMillis()
) {
    val totalReps: Int get() = steps.sumOf { it.reps }

    val summary: String
        get() = steps.joinToString(" • ") { "${it.reps} ${it.option.shortLabel}" }

    fun toRoutine(): TrainingExerciseRoutine = TrainingExerciseRoutine(
        id = "custom_training_$id",
        name = name.ifBlank { "Custom Training" },
        code = "USR.TRN",
        subtitle = "CUSTOM • ${steps.size} ${if (steps.size == 1) "SET" else "SETS"} • $totalReps REPS",
        description = summary,
        steps = steps.mapIndexed { idx, s -> s.toExerciseStep(id, idx) },
        category = "Custom",
        tag = "CUSTOM"
    )
}

data class CustomPlanDay(
    val dayNumber: Int,
    val title: String,
    val steps: List<CustomTrainingStep>
) {
    val totalReps: Int get() = steps.sumOf { it.reps }

    val summary: String
        get() = steps.joinToString(" • ") { "${it.reps} ${it.option.shortLabel}" }

    fun toRoutine(planId: String, planName: String): TrainingExerciseRoutine {
        val displayTitle = title.ifBlank { "Day $dayNumber" }
        return TrainingExerciseRoutine(
            id = "custom_plan_${planId}_d$dayNumber",
            name = "$planName • $displayTitle",
            code = "USR.D$dayNumber",
            subtitle = "DAY $dayNumber • ${steps.size} ${if (steps.size == 1) "SET" else "SETS"} • $totalReps REPS",
            description = summary,
            steps = steps.mapIndexed { idx, s -> s.toExerciseStep("${planId}_d$dayNumber", idx) },
            category = "Custom Plan",
            tag = "DAY $dayNumber"
        )
    }
}

data class CustomPlan(
    val id: String = UUID.randomUUID().toString().take(12),
    val name: String,
    val days: List<CustomPlanDay>,
    val completedDays: Set<Int> = emptySet(),
    val createdAtMs: Long = System.currentTimeMillis()
) {
    val totalReps: Int get() = days.sumOf { it.totalReps }
    val completedCount: Int get() = days.count { it.dayNumber in completedDays }
    val progress: Float get() = if (days.isEmpty()) 0f else completedCount.toFloat() / days.size.toFloat()
}
