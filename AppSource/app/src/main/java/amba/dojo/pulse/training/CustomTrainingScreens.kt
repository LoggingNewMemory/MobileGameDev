package amba.dojo.pulse.training

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import amba.dojo.pulse.TrainingRepository
import amba.dojo.pulse.ui.theme.*
import amba.dojo.pulse.vision.TrainingExerciseRoutine

/** Compact entry card for Training and Home screens to open Custom Studio. */
@Composable
fun CustomStudioEntryCard(
    trainingsCount: Int,
    plansCount: Int,
    onClick: () -> Unit
) {
    DojoCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonoLabel("CUSTOM STUDIO", size = 10, color = Dojo.Amber, bold = true)
            DojoTag(
                text = if (trainingsCount + plansCount == 0) "CREATE" else "${trainingsCount + plansCount} SAVED",
                color = Dojo.Amber
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Custom Trainings & Plans",
                    color = Dojo.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                val meta = if (trainingsCount == 0 && plansCount == 0) {
                    "Build your own punch combos & multi-day schedules"
                } else {
                    "$trainingsCount ${if (trainingsCount == 1) "training" else "trainings"} • $plansCount ${if (plansCount == 1) "plan" else "plans"}"
                }
                MonoLabel(meta, size = 9)
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Dojo.Amber.copy(alpha = 0.16f))
                    .border(1.dp, Dojo.Amber.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Tune,
                    contentDescription = "Open Custom Studio",
                    tint = Dojo.Amber,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/** Hub screen to browse, launch, edit, or delete user-created Custom Trainings and Custom Plans. */
@Composable
fun CustomHubScreen(
    onNavigateBack: () -> Unit = {},
    onCreateTraining: () -> Unit = {},
    onEditTraining: (String) -> Unit = {},
    onStartRoutine: (TrainingExerciseRoutine) -> Unit = {},
    onCreatePlan: () -> Unit = {},
    onEditPlan: (String) -> Unit = {},
    onOpenPlan: (String) -> Unit = {}
) {
    val trainings by TrainingRepository.customTrainings.collectAsState()
    val plans by TrainingRepository.customPlans.collectAsState()
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Trainings, 1 = Plans
    var pendingDeleteTraining by remember { mutableStateOf<CustomTraining?>(null) }
    var pendingDeletePlan by remember { mutableStateOf<CustomPlan?>(null) }

    pendingDeleteTraining?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Training?",
            message = "Remove \"${target.name}\" from your custom trainings?",
            onDismiss = { pendingDeleteTraining = null },
            onConfirm = {
                TrainingRepository.deleteCustomTraining(target.id)
                pendingDeleteTraining = null
            }
        )
    }

    pendingDeletePlan?.let { target ->
        ConfirmDeleteDialog(
            title = "Delete Plan?",
            message = "Remove \"${target.name}\" and its progress?",
            onDismiss = { pendingDeletePlan = null },
            onConfirm = {
                TrainingRepository.deleteCustomPlan(target.id)
                pendingDeletePlan = null
            }
        )
    }

    Scaffold(containerColor = Dojo.Bg) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge(
                    icon = Icons.Default.ArrowBackIosNew,
                    size = 34.dp,
                    onClick = onNavigateBack
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    "Custom Studio",
                    color = Dojo.Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Segmented tab selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudioTabButton(
                    label = "Trainings (${trainings.size})",
                    selected = activeTab == 0,
                    modifier = Modifier.weight(1f),
                    onClick = { activeTab = 0 }
                )
                StudioTabButton(
                    label = "Plans (${plans.size})",
                    selected = activeTab == 1,
                    modifier = Modifier.weight(1f),
                    onClick = { activeTab = 1 }
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activeTab == 0) {
                    CreateActionCard(
                        title = "New Custom Training",
                        subtitle = "Combine any punch types and rep counts into your own drill",
                        onClick = onCreateTraining
                    )

                    if (trainings.isEmpty()) {
                        EmptyStudioCard(
                            title = "No custom trainings yet",
                            body = "Tap \"New Custom Training\" above to design your first punch sequence."
                        )
                    } else {
                        trainings.forEach { training ->
                            SavedCustomTrainingCard(
                                training = training,
                                onStart = { onStartRoutine(training.toRoutine()) },
                                onEdit = { onEditTraining(training.id) },
                                onDelete = { pendingDeleteTraining = training }
                            )
                        }
                    }
                } else {
                    CreateActionCard(
                        title = "New Custom Plan",
                        subtitle = "Design a 2–7 day boxing schedule tailored to your goals",
                        onClick = onCreatePlan
                    )

                    if (plans.isEmpty()) {
                        EmptyStudioCard(
                            title = "No custom plans yet",
                            body = "Tap \"New Custom Plan\" above to build your own multi-day training schedule."
                        )
                    } else {
                        plans.forEach { plan ->
                            SavedCustomPlanCard(
                                plan = plan,
                                onOpen = { onOpenPlan(plan.id) },
                                onEdit = { onEditPlan(plan.id) },
                                onDelete = { pendingDeletePlan = plan }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/** Builder screen to create or edit a [CustomTraining]. */
@Composable
fun CustomTrainingBuilderScreen(
    trainingId: String? = null,
    onNavigateBack: () -> Unit = {},
    onSaved: () -> Unit = {},
    onSaveAndStart: (TrainingExerciseRoutine) -> Unit = {}
) {
    val existing = remember(trainingId) {
        trainingId?.let { id -> TrainingRepository.customTrainings.value.firstOrNull { it.id == id } }
    }

    var name by remember(trainingId) { mutableStateOf(existing?.name ?: "") }
    var steps by remember(trainingId) {
        mutableStateOf(
            existing?.steps ?: listOf(
                CustomTrainingStep(CustomPunchOption.JAB.name, 15),
                CustomTrainingStep(CustomPunchOption.STRIKE.name, 15)
            )
        )
    }
    var selectedPunch by remember { mutableStateOf(CustomPunchOption.JAB) }
    var newStepReps by remember { mutableIntStateOf(15) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun buildAndSave(): CustomTraining? {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            errorMsg = "Please enter a name for your training."
            return null
        }
        if (steps.isEmpty()) {
            errorMsg = "Add at least one set before saving."
            return null
        }
        errorMsg = null
        val item = CustomTraining(
            id = existing?.id ?: java.util.UUID.randomUUID().toString().take(12),
            name = cleanName,
            steps = steps,
            createdAtMs = existing?.createdAtMs ?: System.currentTimeMillis()
        )
        TrainingRepository.saveCustomTraining(item)
        return item
    }

    Scaffold(containerColor = Dojo.Bg) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge(
                    icon = Icons.Default.ArrowBackIosNew,
                    size = 34.dp,
                    onClick = onNavigateBack
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    if (existing != null) "Edit Custom Training" else "New Custom Training",
                    color = Dojo.Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DojoCard(padding = 14.dp) {
                    MonoLabel("TRAINING NAME", size = 10, color = Dojo.CyanSoft, bold = true)
                    Spacer(Modifier.height(8.dp))
                    DojoTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            errorMsg = null
                        },
                        placeholder = "e.g. Morning Speed Combo"
                    )
                }

                // Current sets
                DojoCard(padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonoLabel("YOUR SETS (${steps.size})", size = 10, color = Dojo.CyanSoft, bold = true)
                        MonoLabel("${steps.sumOf { it.reps }} TOTAL REPS", size = 10, color = Dojo.Text, bold = true)
                    }
                    Spacer(Modifier.height(10.dp))
                    if (steps.isEmpty()) {
                        Text(
                            "No sets yet. Add a punch set below.",
                            color = Dojo.Muted,
                            fontSize = 12.sp
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            steps.forEachIndexed { idx, step ->
                                EditableStepRow(
                                    index = idx + 1,
                                    step = step,
                                    onAdjustReps = { delta ->
                                        steps = steps.toMutableList().apply {
                                            val updated = (step.reps + delta).coerceIn(5, 200)
                                            set(idx, step.copy(reps = updated))
                                        }
                                    },
                                    onDelete = {
                                        steps = steps.toMutableList().apply { removeAt(idx) }
                                    }
                                )
                            }
                        }
                    }
                }

                // Add set builder
                AddSetBuilderCard(
                    selectedPunch = selectedPunch,
                    onSelectPunch = { selectedPunch = it },
                    reps = newStepReps,
                    onRepsChange = { newStepReps = it },
                    onAddSet = {
                        steps = steps + CustomTrainingStep(selectedPunch.name, newStepReps)
                        errorMsg = null
                    }
                )

                if (errorMsg != null) {
                    Text(
                        errorMsg ?: "",
                        color = Dojo.Magenta,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(Modifier.height(4.dp))
            }

            // Bottom action bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val saveShape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(saveShape)
                        .background(Dojo.SurfaceAlt)
                        .border(1.dp, Dojo.Border, saveShape)
                        .clickable {
                            if (buildAndSave() != null) onSaved()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "SAVE",
                        color = Dojo.Text,
                        fontFamily = Dojo.Mono,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = {
                        val saved = buildAndSave()
                        if (saved != null) onSaveAndStart(saved.toRoutine())
                    },
                    modifier = Modifier.weight(1.4f).height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Dojo.Red)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Dojo.OnPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "SAVE & START",
                        color = Dojo.OnPrimary,
                        fontFamily = Dojo.Mono,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/** Builder screen to create or edit a multi-day [CustomPlan]. */
@Composable
fun CustomPlanBuilderScreen(
    planId: String? = null,
    onNavigateBack: () -> Unit = {},
    onSaved: (String) -> Unit = {}
) {
    val existing = remember(planId) {
        planId?.let { id -> TrainingRepository.customPlans.value.firstOrNull { it.id == id } }
    }
    val savedTrainings by TrainingRepository.customTrainings.collectAsState()

    var planName by remember(planId) { mutableStateOf(existing?.name ?: "") }
    var days by remember(planId) {
        mutableStateOf(
            existing?.days ?: (1..3).map { d ->
                CustomPlanDay(
                    dayNumber = d,
                    title = "Day $d",
                    steps = listOf(CustomTrainingStep(CustomPunchOption.JAB.name, 15))
                )
            }
        )
    }
    var activeDayIdx by remember(planId) { mutableIntStateOf(0) }
    var selectedPunch by remember { mutableStateOf(CustomPunchOption.JAB) }
    var newStepReps by remember { mutableIntStateOf(15) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val safeDayIdx = activeDayIdx.coerceIn(0, (days.size - 1).coerceAtLeast(0))
    val activeDay = days[safeDayIdx]

    fun setDayCount(targetCount: Int) {
        val clamped = targetCount.coerceIn(2, 7)
        days = if (clamped > days.size) {
            days + ((days.size + 1)..clamped).map { d ->
                CustomPlanDay(
                    dayNumber = d,
                    title = "Day $d",
                    steps = listOf(CustomTrainingStep(CustomPunchOption.JAB.name, 15))
                )
            }
        } else {
            days.take(clamped)
        }
        if (activeDayIdx >= days.size) activeDayIdx = days.lastIndex
    }

    fun updateActiveDay(transform: (CustomPlanDay) -> CustomPlanDay) {
        days = days.toMutableList().apply { set(safeDayIdx, transform(days[safeDayIdx])) }
    }

    Scaffold(containerColor = Dojo.Bg) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge(
                    icon = Icons.Default.ArrowBackIosNew,
                    size = 34.dp,
                    onClick = onNavigateBack
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    if (existing != null) "Edit Custom Plan" else "New Custom Plan",
                    color = Dojo.Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DojoCard(padding = 14.dp) {
                    MonoLabel("PLAN NAME", size = 10, color = Dojo.CyanSoft, bold = true)
                    Spacer(Modifier.height(8.dp))
                    DojoTextField(
                        value = planName,
                        onValueChange = {
                            planName = it
                            errorMsg = null
                        },
                        placeholder = "e.g. 5-Day Power Camp"
                    )
                    Spacer(Modifier.height(12.dp))
                    MonoLabel("PLAN LENGTH (${days.size} DAYS)", size = 10, color = Dojo.Muted, bold = true)
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(2, 3, 4, 5, 6, 7)) { count ->
                            DojoChip(
                                text = "$count Days",
                                selected = days.size == count,
                                onClick = { setDayCount(count) }
                            )
                        }
                    }
                }

                // Day selector strip
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonoLabel("SELECT DAY TO EDIT", size = 10, color = Dojo.CyanSoft, bold = true)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(days.indices.toList()) { idx ->
                            val d = days[idx]
                            DojoChip(
                                text = "Day ${d.dayNumber} (${d.steps.size})",
                                selected = idx == safeDayIdx,
                                onClick = { activeDayIdx = idx }
                            )
                        }
                    }
                }

                // Active day editor
                DojoCard(padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonoLabel("DAY ${activeDay.dayNumber} DETAILS", size = 10, color = Dojo.CyanSoft, bold = true)
                        MonoLabel("${activeDay.totalReps} REPS", size = 10, color = Dojo.Text, bold = true)
                    }
                    Spacer(Modifier.height(8.dp))
                    DojoTextField(
                        value = activeDay.title,
                        onValueChange = { newTitle -> updateActiveDay { it.copy(title = newTitle) } },
                        placeholder = "Day ${activeDay.dayNumber} Focus"
                    )

                    if (savedTrainings.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        MonoLabel("IMPORT FROM SAVED TRAINING", size = 9, color = Dojo.Muted, bold = true)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(savedTrainings) { saved ->
                                DojoChip(
                                    text = saved.name,
                                    selected = false,
                                    onClick = {
                                        updateActiveDay {
                                            it.copy(
                                                title = saved.name,
                                                steps = saved.steps
                                            )
                                        }
                                        errorMsg = null
                                    }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    if (activeDay.steps.isEmpty()) {
                        Text(
                            "No sets on Day ${activeDay.dayNumber} yet. Add a set below.",
                            color = Dojo.Muted,
                            fontSize = 12.sp
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            activeDay.steps.forEachIndexed { idx, step ->
                                EditableStepRow(
                                    index = idx + 1,
                                    step = step,
                                    onAdjustReps = { delta ->
                                        updateActiveDay { d ->
                                            val updatedSteps = d.steps.toMutableList().apply {
                                                set(idx, step.copy(reps = (step.reps + delta).coerceIn(5, 200)))
                                            }
                                            d.copy(steps = updatedSteps)
                                        }
                                    },
                                    onDelete = {
                                        updateActiveDay { d ->
                                            val updatedSteps = d.steps.toMutableList().apply { removeAt(idx) }
                                            d.copy(steps = updatedSteps)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                AddSetBuilderCard(
                    selectedPunch = selectedPunch,
                    onSelectPunch = { selectedPunch = it },
                    reps = newStepReps,
                    onRepsChange = { newStepReps = it },
                    onAddSet = {
                        updateActiveDay { d ->
                            d.copy(steps = d.steps + CustomTrainingStep(selectedPunch.name, newStepReps))
                        }
                        errorMsg = null
                    }
                )

                if (errorMsg != null) {
                    Text(
                        errorMsg ?: "",
                        color = Dojo.Magenta,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(Modifier.height(4.dp))
            }

            Button(
                onClick = {
                    val cleanName = planName.trim()
                    if (cleanName.isEmpty()) {
                        errorMsg = "Please enter a name for your plan."
                        return@Button
                    }
                    val emptyDay = days.firstOrNull { it.steps.isEmpty() }
                    if (emptyDay != null) {
                        errorMsg = "Day ${emptyDay.dayNumber} needs at least one set."
                        activeDayIdx = emptyDay.dayNumber - 1
                        return@Button
                    }
                    val validDayNums = days.map { it.dayNumber }.toSet()
                    val plan = CustomPlan(
                        id = existing?.id ?: java.util.UUID.randomUUID().toString().take(12),
                        name = cleanName,
                        days = days,
                        completedDays = (existing?.completedDays ?: emptySet()).intersect(validDayNums),
                        createdAtMs = existing?.createdAtMs ?: System.currentTimeMillis()
                    )
                    TrainingRepository.saveCustomPlan(plan)
                    onSaved(plan.id)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Dojo.Red)
            ) {
                Text(
                    if (existing != null) "UPDATE PLAN" else "SAVE PLAN",
                    color = Dojo.OnPrimary,
                    fontFamily = Dojo.Mono,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

/** Detail screen for a saved [CustomPlan] showing progress and letting the user start each day. */
@Composable
fun CustomPlanDetailScreen(
    planId: String,
    onNavigateBack: () -> Unit = {},
    onEditPlan: (String) -> Unit = {},
    onStartPlanDay: (planId: String, dayNumber: Int, routine: TrainingExerciseRoutine) -> Unit = { _, _, _ -> }
) {
    val plans by TrainingRepository.customPlans.collectAsState()
    val plan = plans.firstOrNull { it.id == planId }

    Scaffold(containerColor = Dojo.Bg) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge(
                    icon = Icons.Default.ArrowBackIosNew,
                    size = 34.dp,
                    onClick = onNavigateBack
                )
                Text(
                    plan?.name ?: "Custom Plan",
                    color = Dojo.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
                )
                if (plan != null) {
                    IconBadge(
                        icon = Icons.Default.Edit,
                        size = 34.dp,
                        onClick = { onEditPlan(plan.id) }
                    )
                }
            }

            if (plan == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    MonoLabel("Plan not found.", size = 12)
                }
                return@Scaffold
            }

            val nextDay = plan.days.firstOrNull { it.dayNumber !in plan.completedDays } ?: plan.days.first()

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DojoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonoLabel("CUSTOM PLAN PROGRESS", size = 10, color = Dojo.CyanSoft, bold = true)
                        if (plan.completedDays.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { TrainingRepository.resetCustomPlanProgress(plan.id) }
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = Dojo.Muted, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                MonoLabel("Reset", size = 9, color = Dojo.Muted, bold = true)
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${plan.completedCount} / ${plan.days.size} Days Completed",
                        color = Dojo.Text,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    MonoLabel("${plan.totalReps} total reps across ${plan.days.size} days", size = 10)
                    Spacer(Modifier.height(10.dp))
                    DojoProgressBar(progress = plan.progress, height = 6.dp)
                }

                MonoLabel("SCHEDULE", size = 10, color = Dojo.Muted, bold = true)

                plan.days.forEach { day ->
                    val isDone = day.dayNumber in plan.completedDays
                    val isNext = day.dayNumber == nextDay.dayNumber && !isDone
                    val shape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (isNext) Dojo.CyanDeep else Dojo.Surface)
                            .border(
                                1.dp,
                                if (isNext) Dojo.CyanSoft.copy(alpha = 0.7f) else Dojo.Border,
                                shape
                            )
                            .clickable {
                                onStartPlanDay(plan.id, day.dayNumber, day.toRoutine(plan.id, plan.name))
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isDone -> Dojo.Emerald.copy(alpha = 0.2f)
                                        isNext -> Dojo.Red
                                        else -> Dojo.SurfaceAlt
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isDone) {
                                Icon(Icons.Default.Check, contentDescription = "Done", tint = Dojo.Emerald, modifier = Modifier.size(16.dp))
                            } else {
                                MonoLabel(
                                    "D${day.dayNumber}",
                                    size = 10,
                                    color = if (isNext) Dojo.OnPrimary else Dojo.Muted,
                                    bold = true
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    day.title.ifBlank { "Day ${day.dayNumber}" },
                                    color = Dojo.Text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isNext) {
                                    DojoTag("NEXT", color = Dojo.CyanSoft)
                                } else if (isDone) {
                                    DojoTag("DONE", color = Dojo.Emerald)
                                }
                            }
                            Spacer(Modifier.height(3.dp))
                            MonoLabel(day.summary, size = 9)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "${day.totalReps}",
                                color = if (isNext) Dojo.CyanSoft else Dojo.Text,
                                fontFamily = Dojo.Mono,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            MonoLabel("REPS", size = 8)
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            Button(
                onClick = {
                    onStartPlanDay(plan.id, nextDay.dayNumber, nextDay.toRoutine(plan.id, plan.name))
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Dojo.Red)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Dojo.OnPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "START DAY ${nextDay.dayNumber}",
                    color = Dojo.OnPrimary,
                    fontFamily = Dojo.Mono,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

// ── Shared UI Building Blocks ────────────────────────────────────────────────

@Composable
private fun StudioTabButton(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) Dojo.Red else Dojo.Surface)
            .border(1.dp, if (selected) Dojo.Red else Dojo.Border, shape)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) Dojo.OnPrimary else Dojo.Text,
            fontFamily = Dojo.Mono,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CreateActionCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Dojo.CyanDeep)
            .border(1.dp, Dojo.CyanSoft.copy(alpha = 0.5f), shape)
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Dojo.Red),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Dojo.OnPrimary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Dojo.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = Dojo.SecondaryText, fontSize = 11.sp)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Dojo.CyanSoft)
    }
}

@Composable
private fun EmptyStudioCard(title: String, body: String) {
    DojoCard {
        Text(title, color = Dojo.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(body, color = Dojo.Muted, fontSize = 12.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun SavedCustomTrainingCard(
    training: CustomTraining,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    DojoCard(onClick = onStart) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    training.name,
                    color = Dojo.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                MonoLabel("${training.steps.size} sets • ${training.totalReps} reps", size = 9, color = Dojo.CyanSoft, bold = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallActionIcon(Icons.Default.Edit, "Edit", Dojo.Muted, onEdit)
                SmallActionIcon(Icons.Default.Delete, "Delete", Dojo.Magenta, onDelete)
            }
        }
        Spacer(Modifier.height(8.dp))
        MonoLabel(training.summary, size = 9)
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth().height(38.dp),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Dojo.Red)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Dojo.OnPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("START TRAINING", color = Dojo.OnPrimary, fontFamily = Dojo.Mono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SavedCustomPlanCard(
    plan: CustomPlan,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    DojoCard(onClick = onOpen) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    plan.name,
                    color = Dojo.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                MonoLabel(
                    "${plan.days.size} days • ${plan.completedCount}/${plan.days.size} completed",
                    size = 9,
                    color = Dojo.CyanSoft,
                    bold = true
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SmallActionIcon(Icons.Default.Edit, "Edit", Dojo.Muted, onEdit)
                SmallActionIcon(Icons.Default.Delete, "Delete", Dojo.Magenta, onDelete)
            }
        }
        Spacer(Modifier.height(10.dp))
        DojoProgressBar(progress = plan.progress, height = 5.dp)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonoLabel("${plan.totalReps} total reps", size = 9)
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel("Open Plan", size = 9, color = Dojo.CyanSoft, bold = true)
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Dojo.CyanSoft, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun SmallActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Dojo.SurfaceAlt)
            .border(1.dp, Dojo.Border, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun EditableStepRow(
    index: Int,
    step: CustomTrainingStep,
    onAdjustReps: (Int) -> Unit,
    onDelete: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val opt = step.option
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Dojo.SurfaceAlt)
            .border(1.dp, Dojo.Border, shape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(opt.badgeColor.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "$index",
                color = opt.badgeColor,
                fontFamily = Dojo.Mono,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(opt.label, color = Dojo.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            MonoLabel("${step.reps} ${opt.shortLabel}", size = 9)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SmallActionIcon(Icons.Default.Remove, "Decrease reps", Dojo.Text) { onAdjustReps(-5) }
            Text(
                "${step.reps}",
                color = Dojo.Text,
                fontFamily = Dojo.Mono,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            SmallActionIcon(Icons.Default.Add, "Increase reps", Dojo.Text) { onAdjustReps(5) }
            SmallActionIcon(Icons.Default.Delete, "Remove set", Dojo.Magenta, onDelete)
        }
    }
}

@Composable
private fun AddSetBuilderCard(
    selectedPunch: CustomPunchOption,
    onSelectPunch: (CustomPunchOption) -> Unit,
    reps: Int,
    onRepsChange: (Int) -> Unit,
    onAddSet: () -> Unit
) {
    DojoCard(padding = 14.dp) {
        MonoLabel("ADD A SET", size = 10, color = Dojo.CyanSoft, bold = true)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CustomPunchOption.entries) { option ->
                DojoChip(
                    text = option.label,
                    selected = option == selectedPunch,
                    onClick = { onSelectPunch(option) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonoLabel("REPS", size = 10, color = Dojo.Muted, bold = true)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallActionIcon(Icons.Default.Remove, "Less reps", Dojo.Text) {
                    onRepsChange((reps - 5).coerceAtLeast(5))
                }
                Text(
                    "$reps",
                    color = Dojo.Text,
                    fontFamily = Dojo.Mono,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                SmallActionIcon(Icons.Default.Add, "More reps", Dojo.Text) {
                    onRepsChange((reps + 5).coerceAtMost(200))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf(10, 15, 20, 30, 50)) { preset ->
                DojoChip(
                    text = "$preset",
                    selected = reps == preset,
                    onClick = { onRepsChange(preset) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        val addShape = RoundedCornerShape(10.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(addShape)
                .background(Dojo.CyanDeep)
                .border(1.dp, Dojo.CyanSoft.copy(alpha = 0.6f), addShape)
                .clickable { onAddSet() },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Dojo.CyanSoft, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                "ADD ${selectedPunch.label.uppercase()} ($reps)",
                color = Dojo.CyanSoft,
                fontFamily = Dojo.Mono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DojoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = Dojo.Dim, fontSize = 13.sp) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Dojo.Text,
            unfocusedTextColor = Dojo.Text,
            focusedContainerColor = Dojo.SurfaceAlt,
            unfocusedContainerColor = Dojo.SurfaceAlt,
            focusedBorderColor = Dojo.CyanSoft,
            unfocusedBorderColor = Dojo.Border,
            cursorColor = Dojo.CyanSoft
        )
    )
}

@Composable
private fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Dojo.Surface,
        titleContentColor = Dojo.Text,
        textContentColor = Dojo.SecondaryText,
        title = {
            Text(title, fontFamily = Dojo.Mono, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Text(message, fontSize = 13.sp)
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("DELETE", color = Dojo.Magenta, fontFamily = Dojo.Mono, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = Dojo.Muted, fontFamily = Dojo.Mono)
            }
        }
    )
}
