package amba.dojo.pulse

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import amba.dojo.pulse.ui.theme.*
import amba.dojo.pulse.vision.PresetExercises
import amba.dojo.pulse.vision.ProgramProgress
import amba.dojo.pulse.vision.TrainingExerciseRoutine

private data class Discipline(
    val key: String,
    val title: String,
    val category: String,
    val blurb: String,
    val colors: List<Color>
)

private val Disciplines = listOf(
    Discipline(
        "boxing", "Boxing", "Boxing",
        "Combat stance, guard and punch trajectories with AI form validation.",
        listOf(Color(0xFF0A2A3B), Color(0xFF060A12))
    ),
    Discipline(
        "swim", "Swim", "Swim",
        "Aquatic endurance sets focused on stroke efficiency, breathing and pace.",
        listOf(Color(0xFF0E4A5C), Color(0xFF071318))
    )
)

/** "Latihan" - browsable list of disciplines. */
@Composable
fun LatihanScreen(
    onNavigate: (String) -> Unit = {},
    onOpenTutorial: () -> Unit = {},
    onOpenWorkout: (String) -> Unit = {},
    onOpenArenas: () -> Unit = {},
    onOpenProgram: () -> Unit = {}
) {
    val program by TrainingRepository.programProgress.collectAsState()
    val availableDisciplines = remember {
        if (MainActivity.hideFrontendOnlyUi) {
            Disciplines.filter { it.key == "boxing" }
        } else {
            Disciplines
        }
    }
    var query by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf("All") }
    val categories = listOf("All") + availableDisciplines.map { it.category }

    val filtered = availableDisciplines.filter {
        (category == "All" || it.category == category) &&
            it.title.contains(query.trim(), ignoreCase = true)
    }

    Scaffold(
        containerColor = Dojo.Bg,
        bottomBar = { DojoBottomBar("latihan", onNavigate) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Training", color = Dojo.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)

            val searchShape = RoundedCornerShape(10.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(searchShape)
                    .background(Dojo.Surface)
                    .border(1.dp, Dojo.Border, searchShape)
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Dojo.Text, fontSize = 12.sp, fontFamily = Dojo.Mono),
                    cursorBrush = SolidColor(Dojo.Red),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { isSearchFocused = it.isFocused },
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isEmpty() && !isSearchFocused) {
                                MonoLabel("Search Combos...", size = 12)
                            }
                            innerTextField()
                        }
                    }
                )
                Icon(Icons.Default.Search, contentDescription = null, tint = Dojo.Muted, modifier = Modifier.size(16.dp))
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories) { c ->
                    DojoChip(c, selected = c == category) { category = c }
                }
            }

            val showProgramCard = (category == "All" || category == "Boxing") &&
                (query.isBlank() || "7-Day Boxing Program".contains(query.trim(), ignoreCase = true))

            filtered.forEach { d ->
                DisciplineCard(d) {
                    if (d.key == "boxing") onOpenTutorial() else onOpenWorkout(d.key)
                }
            }
            if (showProgramCard) {
                DailyProgramEntryCard(
                    program = program,
                    onClick = onOpenProgram
                )
            }
            if (filtered.isEmpty() && !showProgramCard) {
                MonoLabel("No drills match your search.", size = 11, modifier = Modifier.padding(vertical = 24.dp))
            }

            if (!MainActivity.hideFrontendOnlyUi) {
                DojoCard(onClick = onOpenArenas) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Default.SportsKabaddi)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Arena AR", color = Dojo.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            MonoLabel("Guided bout with live telemetry", size = 9)
                        }
                        DojoTag("NEW")
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun DisciplineCard(d: Discipline, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(shape)
            .border(1.dp, Dojo.Border, shape)
            .background(Brush.verticalGradient(d.colors))
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(14.dp).fillMaxWidth(0.82f)
        ) {
            Text(d.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(3.dp))
            MonoLabel(d.blurb, size = 9, color = Color(0xFFC9C9D1))
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(14.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(Dojo.Red),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = "Open", tint = Color.White, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun DailyProgramEntryCard(
    program: ProgramProgress,
    onClick: () -> Unit
) {
    val isMaxLevel = program.level >= ProgramProgress.MAX_LEVEL
    val cycleProgress = (program.day - 1).coerceAtLeast(0).toFloat() / ProgramProgress.DAYS.toFloat()

    DojoCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonoLabel("7-DAY BOXING PROGRAM", size = 10, color = Dojo.CyanSoft, bold = true)
            DojoTag(
                text = if (isMaxLevel) "LVL ${program.level} MAX" else "LEVEL ${program.level}",
                color = Dojo.CyanSoft
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Day ${program.day} of ${ProgramProgress.DAYS}",
                    color = Dojo.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                MonoLabel("Guided daily drills • ${program.sessions} sessions", size = 9)
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Dojo.CyanDeep)
                    .border(1.dp, Dojo.CyanSoft.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = "Open 7-Day Program",
                    tint = Dojo.CyanSoft,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        DojoProgressBar(progress = cycleProgress, height = 5.dp)
    }
}

/** Dedicated 7-Day Boxing Program screen with level progress and all 7 daily routines. */
@Composable
fun DailyProgramScreen(
    onNavigateBack: () -> Unit = {},
    onStartDay: (Int) -> Unit = {}
) {
    val program by TrainingRepository.programProgress.collectAsState()
    val routines = remember(program.level) { PresetExercises.dailyProgram(program.level) }
    val isMaxLevel = program.level >= ProgramProgress.MAX_LEVEL
    val xpInLevel = program.points % ProgramProgress.POINTS_PER_LEVEL
    val levelProgress = if (isMaxLevel) 1f else xpInLevel.toFloat() / ProgramProgress.POINTS_PER_LEVEL.toFloat()
    val currentDayIndex = (program.day - 1).coerceIn(0, routines.lastIndex)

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
                Text("7-Day Program", color = Dojo.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                DojoTag(
                    text = if (isMaxLevel) "LVL ${program.level} MAX" else "LVL ${program.level}",
                    color = Dojo.CyanSoft
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DojoCard {
                    MonoLabel("7-DAY BOXING PROGRAM", size = 10, color = Dojo.CyanSoft, bold = true)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Day ${program.day} of ${ProgramProgress.DAYS}",
                        color = Dojo.Text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MonoLabel(
                            if (isMaxLevel) "Max level reached" else "$xpInLevel / ${ProgramProgress.POINTS_PER_LEVEL} DP to Level ${program.level + 1}",
                            size = 9
                        )
                        MonoLabel("${program.sessions} sessions", size = 9, color = Dojo.Text)
                    }
                    Spacer(Modifier.height(6.dp))
                    DojoProgressBar(progress = levelProgress, height = 6.dp)
                }

                Spacer(Modifier.height(2.dp))
                MonoLabel("PROGRAM SCHEDULE (${routines.size} DAYS)", size = 10, bold = true)

                routines.forEachIndexed { index, routine ->
                    val dayNumber = index + 1
                    val isCurrent = dayNumber == program.day
                    val isCompletedInCycle = dayNumber < program.day
                    ProgramDayCard(
                        dayNumber = dayNumber,
                        routine = routine,
                        isCurrent = isCurrent,
                        isCompleted = isCompletedInCycle,
                        onClick = { onStartDay(index) }
                    )
                }
                Spacer(Modifier.height(4.dp))
            }

            Button(
                onClick = { onStartDay(currentDayIndex) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Dojo.Red)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    "START DAY ${program.day}",
                    color = Color.White,
                    fontFamily = Dojo.Mono,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun ProgramDayCard(
    dayNumber: Int,
    routine: TrainingExerciseRoutine,
    isCurrent: Boolean,
    isCompleted: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val stepsSummary = routine.steps.joinToString(" • ") { "${it.targetCount} ${it.targetPunchName}" }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isCurrent) Dojo.CyanDeep else Dojo.Surface)
            .border(1.dp, if (isCurrent) Dojo.CyanSoft.copy(alpha = 0.7f) else Dojo.Border, shape)
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isCurrent -> Dojo.Red
                        isCompleted -> Color(0xFF166534)
                        else -> Dojo.SurfaceAlt
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isCompleted) {
                Icon(Icons.Default.Check, contentDescription = "Completed", tint = Color.White, modifier = Modifier.size(16.dp))
            } else {
                MonoLabel("D$dayNumber", size = 10, color = if (isCurrent) Color.White else Dojo.Muted, bold = true)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    routine.name,
                    color = Dojo.Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                if (isCurrent) {
                    DojoTag("TODAY", color = Dojo.CyanSoft)
                }
            }
            Spacer(Modifier.height(3.dp))
            MonoLabel(stepsSummary, size = 9, color = if (isCurrent) Dojo.Text.copy(alpha = 0.85f) else Dojo.Muted)
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                "${routine.targetReps}",
                color = if (isCurrent) Dojo.CyanSoft else Dojo.Text,
                fontFamily = Dojo.Mono,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            MonoLabel("REPS", size = 8)
        }
    }
}

private data class Drill(val title: String, val meta: String)

private data class WorkoutInfo(
    val title: String,
    val series: String,
    val coach: String,
    val level: String,
    val minutes: Int,
    val kcal: Int,
    val drills: List<Drill>
)

private fun workoutFor(id: String): WorkoutInfo = when (id) {
    "shadow" -> WorkoutInfo(
        "Shadow Combinations", "Footwork Flow Series", "Pro Trainer", "Beginner", 20, 190,
        listOf(
            Drill("Light Bounce Warm-up", "2 Rounds • 2:00 min each"),
            Drill("Jab-Cross Shadow", "3 Rounds • Hand speed"),
            Drill("Pivot & Slip Flow", "3 Rounds • Footwork focus"),
            Drill("Level Change Combos", "2 Rounds • Head movement"),
            Drill("Cooldown Mobility", "5 min • Recovery")
        )
    )
    else -> WorkoutInfo(
        "Heavy Bag Power Series", "Striking & Stance Power", "Coach Miller", "Intermediate", 32, 380,
        listOf(
            Drill("Shadow Boxing (Jab-Cross-Hook)", "3 Rounds • 3:00 min each"),
            Drill("Heavy Bag Combinations", "3 Rounds • Kinetic force focus"),
            Drill("Double-End Bag Reflex", "2 Rounds • Head movement"),
            Drill("Speed Bag Rhythms", "2 Rounds • Shoulder endurance"),
            Drill("Rotational Core Burnout", "5 min • Power transfer")
        )
    )
}

/** Workout detail with the drill sequence and a start button. */
@Composable
fun WorkoutDetailScreen(
    workoutId: String = "striking",
    onNavigateBack: () -> Unit = {},
    onStartRound: () -> Unit = {}
) {
    val info = workoutFor(workoutId)
    Scaffold(containerColor = Dojo.Bg) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge(
                    icon = Icons.Default.ArrowBackIosNew,
                    size = 34.dp,
                    onClick = onNavigateBack
                )
                Text(info.series, color = Dojo.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                IconBadge(Icons.Default.MoreHoriz, size = 34.dp)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val shape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(shape)
                        .background(Brush.verticalGradient(listOf(Color(0xFF0A2A3B), Color(0xFF060A12))))
                ) {
                    Column(modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DojoTag("COACH ${info.coach.substringAfterLast(' ').uppercase()}")
                            Spacer(Modifier.width(8.dp))
                            MonoLabel(info.coach, size = 9, color = Dojo.Amber)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(info.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    MonoLabel("${info.minutes} min", size = 11, color = Dojo.Text)
                    MonoLabel(info.level, size = 11, color = Dojo.Text)
                    MonoLabel("${info.kcal} Cal", size = 11, color = Dojo.Amber)
                }

                MonoLabel("COMBAT DRILLS SEQUENCE (${info.drills.size} ROUNDS)", size = 10, bold = true)

                info.drills.forEachIndexed { index, drill ->
                    DrillRow(index + 1, drill, done = index == 0, next = index == 1)
                }
                Spacer(Modifier.height(4.dp))
            }

            Button(
                onClick = onStartRound,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Dojo.Red)
            ) {
                Text("START ROUND  →", color = Color.White, fontFamily = Dojo.Mono, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }
    }
}

@Composable
private fun DrillRow(index: Int, drill: Drill, done: Boolean, next: Boolean) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (done) Dojo.RedDeep else Dojo.Surface)
            .border(1.dp, if (done) Dojo.Red.copy(alpha = 0.6f) else Dojo.Border, shape)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (done) Dojo.Red else Dojo.SurfaceAlt),
            contentAlignment = Alignment.Center
        ) {
            if (done) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            } else {
                MonoLabel("$index", size = 10, color = Dojo.Muted)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text("$index. ${drill.title}", color = Dojo.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            MonoLabel(drill.meta, size = 9)
        }
        if (done) MonoLabel("DONE", size = 9, color = Dojo.Red, bold = true)
        else if (next) MonoLabel("NEXT", size = 9, color = Dojo.Muted)
    }
}
