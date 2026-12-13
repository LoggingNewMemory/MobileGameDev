package amba.dojo.pulse

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsMma
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import amba.dojo.pulse.training.CustomStudioEntryCard
import amba.dojo.pulse.ui.theme.*
import amba.dojo.pulse.vision.PresetExercises
import amba.dojo.pulse.vision.ProgramProgress
import amba.dojo.pulse.vision.TrainingExerciseRoutine
import com.google.firebase.auth.FirebaseAuth
import java.util.Calendar

/** "Beranda" - home tab. */
@Composable
fun DashboardPage(
    onNavigate: (String) -> Unit = {},
    onStartTraining: () -> Unit = {},
    onOpenWorkout: (String) -> Unit = {},
    onOpenProgram: () -> Unit = {},
    onStartProgramDay: (Int) -> Unit = {},
    onOpenDrillSetup: (String) -> Unit = {},
    onOpenTutorial: () -> Unit = {},
    onOpenCustomStudio: () -> Unit = {},
    onOpenShadowGame: () -> Unit = {}
) {
    val user = try { FirebaseAuth.getInstance().currentUser } catch (_: Exception) { null }
    val name = user?.displayName?.takeIf { it.isNotBlank() }?.substringBefore(' ')
        ?: user?.email?.substringBefore('@')
        ?: "Fighter"

    val sessions by TrainingRepository.sessions.collectAsState()
    val dailyGoal by TrainingRepository.dailyGoalPunches.collectAsState()
    val points by TrainingRepository.points.collectAsState()
    val program by TrainingRepository.programProgress.collectAsState()
    val customTrainings by TrainingRepository.customTrainings.collectAsState()
    val customPlans by TrainingRepository.customPlans.collectAsState()
    val arcadeBestScore by TrainingRepository.arcadeBestScore.collectAsState()
    val arcadeBestRound by TrainingRepository.arcadeBestRound.collectAsState()

    val stats = remember(sessions) { TrainingRepository.weeklyStats() }
    val todayPunches = remember(sessions) { TrainingRepository.todayPunches() }
    val streakDays = remember(sessions) { computeCurrentStreak(sessions) }
    val lastSession = remember(sessions) { sessions.lastOrNull() }
    val weekRoutines = remember(program.level, program.week) {
        PresetExercises.dailyProgram(program.level, program.week)
    }
    val currentDayIndex = (program.day - 1).coerceIn(0, (weekRoutines.size - 1).coerceAtLeast(0))
    val todayRoutine = weekRoutines.getOrNull(currentDayIndex)
    val completedToday = program.hasCompletedToday()
    var showComeBackTomorrowDialog by remember { mutableStateOf(false) }

    if (showComeBackTomorrowDialog) {
        AlertDialog(
            onDismissRequest = { showComeBackTomorrowDialog = false },
            containerColor = Dojo.Surface,
            titleContentColor = Dojo.Text,
            textContentColor = Dojo.SecondaryText,
            title = {
                Text(
                    "Come Back Tomorrow",
                    fontFamily = Dojo.Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    "You have enough, come back tomorrow",
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(onClick = { showComeBackTomorrowDialog = false }) {
                    Text("OK", color = Dojo.CyanSoft, fontFamily = Dojo.Mono, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Scaffold(
        containerColor = Dojo.Bg,
        bottomBar = { DojoBottomBar("dashboard", onNavigate) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HomeHeader(
                name = name,
                streakDays = streakDays,
                level = program.level,
                points = points,
                goalReached = todayPunches >= dailyGoal && dailyGoal > 0,
                onOpenProgram = onOpenProgram
            )

            if (todayRoutine != null) {
                TodayProgramCard(
                    program = program,
                    routine = todayRoutine,
                    completedToday = completedToday,
                    onOpenProgram = onOpenProgram,
                    onStartDay = {
                        if (completedToday) {
                            showComeBackTomorrowDialog = true
                        } else {
                            onStartProgramDay(currentDayIndex)
                        }
                    }
                )
            }

            DailyTargetCard(punches = todayPunches, goal = dailyGoal)

            ActivityOverviewCard(
                stats = stats,
                onClick = { onNavigate("progres") }
            )

            QuickDrillsSection(
                onOpenDrillSetup = onOpenDrillSetup,
                onOpenTutorial = onOpenTutorial,
                onViewAll = { onNavigate("latihan") }
            )

            CustomStudioEntryCard(
                trainingsCount = customTrainings.size,
                plansCount = customPlans.size,
                onClick = onOpenCustomStudio
            )

            LastSessionCard(
                session = lastSession,
                onOpenProgress = { onNavigate("progres") }
            )

            if (!MainActivity.hideFrontendOnlyUi) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader("Recommended for you", "View All") { onNavigate("latihan") }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RecommendedCard(
                            title = "Muay Thai Sparring",
                            meta = "35 min • High Intensity",
                            tag = "Muay Thai",
                            colors = listOf(Color(0xFF0A2A3B), Color(0xFF060A12)),
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenWorkout("striking") }
                        )
                        RecommendedCard(
                            title = "Shadow Combinations",
                            meta = "20 min • Footwork Focus",
                            tag = "Drills",
                            colors = listOf(Color(0xFF1D132B), Color(0xFF060A12)),
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenWorkout("shadow") }
                        )
                    }
                }
            }

            Button(
                onClick = onStartTraining,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Dojo.Red)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Dojo.OnPrimary)
                Spacer(Modifier.width(8.dp))
                Text(
                    "START FREE TRAINING",
                    color = Dojo.OnPrimary,
                    fontFamily = Dojo.Mono,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            ShadowKoGameCard(
                bestScore = arcadeBestScore,
                bestRound = arcadeBestRound,
                onClick = onOpenShadowGame
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun HomeHeader(
    name: String,
    streakDays: Int,
    level: Int,
    points: Int,
    goalReached: Boolean,
    onOpenProgram: () -> Unit
) {
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..20 -> "Good evening"
            else -> "Ready to train"
        }
    }
    val subtitle = when {
        goalReached -> "Daily punch goal crushed — keep the momentum!"
        streakDays > 1 -> "$streakDays-day training streak active. Keep it going!"
        streakDays == 1 -> "1-day streak started. Show up again tomorrow!"
        else -> "Ready to crush your targets today?"
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column {
            Text(
                "$greeting, $name!",
                color = Dojo.Text,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = Dojo.Muted, fontSize = 12.sp)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HeaderStatusPill(
                icon = Icons.Default.LocalFireDepartment,
                label = if (streakDays > 0) "${streakDays}d Streak" else "0d Streak",
                tint = if (streakDays > 0) Dojo.Amber else Dojo.Muted
            )
            HeaderStatusPill(
                icon = Icons.Default.Star,
                label = "LVL $level",
                tint = Dojo.CyanSoft,
                onClick = onOpenProgram
            )
            HeaderStatusPill(
                icon = Icons.Default.Bolt,
                label = "%,d PTS".format(points),
                tint = Dojo.Emerald
            )
        }
    }
}

@Composable
private fun HeaderStatusPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(Dojo.Surface)
            .border(1.dp, Dojo.Border, shape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(
            text = label,
            color = Dojo.Text,
            fontFamily = Dojo.Mono,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun TodayProgramCard(
    program: ProgramProgress,
    routine: TrainingExerciseRoutine,
    completedToday: Boolean,
    onOpenProgram: () -> Unit,
    onStartDay: () -> Unit
) {
    val completedDaysInWeek = (program.day - 1).coerceIn(0, ProgramProgress.DAYS)

    DojoCard(onClick = onOpenProgram) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonoLabel(
                "7-DAY PROGRAM • WEEK ${program.week}",
                size = 10,
                color = Dojo.CyanSoft,
                bold = true
            )
            DojoTag(
                text = if (completedToday) "DONE TODAY" else "DAY ${program.day} OF ${ProgramProgress.DAYS}",
                color = if (completedToday) Dojo.Emerald else Dojo.CyanSoft
            )
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = routine.name,
            color = Dojo.Text,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = "${routine.targetReps} reps • ${routine.steps.size} sets • Level ${program.level}",
            color = Dojo.Muted,
            fontFamily = Dojo.Mono,
            fontSize = 11.sp
        )

        Spacer(Modifier.height(12.dp))

        // 7-day progress strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (d in 1..ProgramProgress.DAYS) {
                val isCompleted = d <= completedDaysInWeek
                val isCurrent = d == program.day
                val pillShape = RoundedCornerShape(8.dp)
                val bg = when {
                    isCompleted -> Dojo.Emerald.copy(alpha = 0.18f)
                    isCurrent -> Dojo.Cyan.copy(alpha = 0.22f)
                    else -> Dojo.SurfaceAlt
                }
                val borderColor = when {
                    isCompleted -> Dojo.Emerald.copy(alpha = 0.6f)
                    isCurrent -> Dojo.CyanSoft
                    else -> Dojo.Border
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(28.dp)
                        .clip(pillShape)
                        .background(bg)
                        .border(1.dp, borderColor, pillShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Day $d complete",
                            tint = Dojo.Emerald,
                            modifier = Modifier.size(13.dp)
                        )
                    } else {
                        Text(
                            "D$d",
                            color = if (isCurrent) Dojo.CyanSoft else Dojo.Muted,
                            fontFamily = Dojo.Mono,
                            fontSize = 10.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onStartDay,
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (completedToday) Dojo.SurfaceAlt else Dojo.Red
                )
            ) {
                Icon(
                    if (completedToday) Icons.Default.Lock else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = if (completedToday) Dojo.Dim else Dojo.OnPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (completedToday) "DAY ${program.day} • TOMORROW" else "START DAY ${program.day}",
                    color = if (completedToday) Dojo.Dim else Dojo.OnPrimary,
                    fontFamily = Dojo.Mono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            val planShape = RoundedCornerShape(10.dp)
            Row(
                modifier = Modifier
                    .height(42.dp)
                    .clip(planShape)
                    .background(Dojo.SurfaceAlt)
                    .border(1.dp, Dojo.Border, planShape)
                    .clickable { onOpenProgram() }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Plan",
                    color = Dojo.Text,
                    fontFamily = Dojo.Mono,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Dojo.Muted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ActivityOverviewCard(
    stats: WeeklyStats,
    onClick: () -> Unit
) {
    val calories = stats.totalStrikes * 3
    val sessionsProgress = (stats.workoutsThisWeek / 7f).coerceIn(0f, 1f)
    val caloriesProgress = (calories / 2400f).coerceIn(0f, 1f)
    val goalPct = (((sessionsProgress + caloriesProgress) / 2f) * 100f).toInt().coerceIn(0, 100)

    DojoCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonoLabel("ACTIVITY OVERVIEW", color = Dojo.Text, size = 11, bold = true)
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonoLabel("Progress", color = Dojo.CyanSoft, size = 10, bold = true)
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Dojo.CyanSoft,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(progress = goalPct / 100f, size = 92.dp, stroke = 8.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "$goalPct%",
                        color = Dojo.Text,
                        fontFamily = Dojo.Mono,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    MonoLabel("WEEKLY GOAL", size = 7)
                }
            }
            Spacer(Modifier.width(24.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OverviewRow("Sessions", "${stats.workoutsThisWeek}/7")
                OverviewRow("Calories", "%,d / 2,400".format(calories))
                OverviewRow("Train Time", stats.trainTimeLabel)
            }
        }
    }
}

@Composable
private fun OverviewRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        MonoLabel(label, size = 11)
        Text(value, color = Dojo.Text, fontFamily = Dojo.Mono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun QuickDrillsSection(
    onOpenDrillSetup: (String) -> Unit,
    onOpenTutorial: () -> Unit,
    onViewAll: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader("Quick Drills", "View All") { onViewAll() }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickDrillTile(
                title = "Jab Training",
                subtitle = "Speed & snap",
                icon = Icons.Default.Bolt,
                accent = Dojo.Sky,
                modifier = Modifier.weight(1f),
                onClick = { onOpenDrillSetup("jab") }
            )
            QuickDrillTile(
                title = "Combo Drills",
                subtitle = "Multi-punch flow",
                icon = Icons.Default.SportsMma,
                accent = Dojo.Magenta,
                modifier = Modifier.weight(1f),
                onClick = { onOpenDrillSetup("combo") }
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickDrillTile(
                title = "Hook Power",
                subtitle = "Rotational strikes",
                icon = Icons.Default.FitnessCenter,
                accent = Dojo.Amber,
                modifier = Modifier.weight(1f),
                onClick = { onOpenDrillSetup("hook") }
            )
            QuickDrillTile(
                title = "Boxing Guide",
                subtitle = "Animated form",
                icon = Icons.AutoMirrored.Filled.MenuBook,
                accent = Dojo.Emerald,
                modifier = Modifier.weight(1f),
                onClick = onOpenTutorial
            )
        }
    }
}

@Composable
private fun QuickDrillTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    DojoCard(modifier = modifier, onClick = onClick, padding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Dojo.Muted,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            title,
            color = Dojo.Text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        MonoLabel(subtitle, size = 9)
    }
}

@Composable
private fun LastSessionCard(
    session: TrainingSession?,
    onOpenProgress: () -> Unit
) {
    DojoCard(onClick = onOpenProgress) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonoLabel("LAST SESSION", color = Dojo.Text, size = 11, bold = true)
            MonoLabel(
                text = session?.dateLabel ?: "No sessions yet",
                color = Dojo.Muted,
                size = 10
            )
        }
        Spacer(Modifier.height(12.dp))

        if (session == null) {
            Text(
                "Complete your first AI-tracked round to see your strike count, duration, and form score here.",
                color = Dojo.Muted,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        } else {
            val mins = session.durationSeconds / 60
            val secs = session.durationSeconds % 60
            val durLabel = if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SessionStatTile("STRIKES", "${session.totalStrikes}", Dojo.CyanSoft, Modifier.weight(1f))
                SessionStatTile("DURATION", durLabel, Dojo.Text, Modifier.weight(1f))
                SessionStatTile("FORM", "${session.formScore}%", Dojo.Emerald, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SessionStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Dojo.SurfaceAlt)
            .border(1.dp, Dojo.Border, shape)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value,
            color = valueColor,
            fontFamily = Dojo.Mono,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(2.dp))
        MonoLabel(label, size = 8)
    }
}

@Composable
private fun RecommendedCard(
    title: String,
    meta: String,
    tag: String,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Dojo.Surface)
            .border(1.dp, Dojo.Border, shape)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .background(Brush.verticalGradient(colors)),
            contentAlignment = Alignment.TopStart
        ) {
            DojoTag(tag, modifier = Modifier.padding(8.dp), color = Dojo.Amber.copy(alpha = 0.9f))
        }
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, color = Dojo.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 17.sp)
            Spacer(Modifier.height(4.dp))
            MonoLabel(meta, size = 9)
        }
    }
}

@Composable
private fun DailyTargetCard(punches: Int, goal: Int) {
    val safeGoal = goal.coerceAtLeast(1)
    val progress = (punches.toFloat() / safeGoal).coerceIn(0f, 1f)
    val pct = (progress * 100).toInt()
    val remaining = (safeGoal - punches).coerceAtLeast(0)

    DojoCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MonoLabel("TODAY'S TARGET: PUNCHES", size = 10)
            Text(
                "%,d / %,d".format(punches, goal),
                color = if (remaining == 0) Dojo.Emerald else Dojo.Red,
                fontFamily = Dojo.Mono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(10.dp))
        DojoProgressBar(progress)
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = if (remaining == 0) "Daily goal complete!" else "%,d punches left".format(remaining),
                color = if (remaining == 0) Dojo.Emerald else Dojo.Muted,
                fontSize = 11.sp
            )
            MonoLabel("$pct%", color = Dojo.Text, size = 10, bold = true)
        }
    }
}

@Composable
private fun ShadowKoGameCard(
    bestScore: Int,
    bestRound: Int,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Dojo.MagentaDeep)
            .border(1.dp, Dojo.Magenta.copy(alpha = 0.55f), shape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "ENDLESS PUNCH",
                color = Dojo.Text,
                fontFamily = Dojo.Mono,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Spacer(Modifier.height(3.dp))
            val subtitle = if (bestRound > 0) {
                "Fight virtual opponents • Best: R$bestRound (%,d pts)".format(bestScore)
            } else {
                "Punch endless virtual opponents • Weak spots & counters"
            }
            Text(subtitle, color = Dojo.SecondaryText, fontSize = 11.sp)
        }
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = "Play Endless Punch",
            tint = Dojo.Magenta,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun computeCurrentStreak(sessions: List<TrainingSession>): Int {
    if (sessions.isEmpty()) return 0
    fun dayIndex(ts: Long): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = ts
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return c.timeInMillis / (24L * 60L * 60L * 1000L)
    }

    val uniqueDays = sessions.map { dayIndex(it.timestampMs) }.distinct().sorted()
    val today = dayIndex(System.currentTimeMillis())
    val lastTrained = uniqueDays.last()
    if (today - lastTrained > 1L) return 0

    var streak = 1
    for (i in uniqueDays.lastIndex downTo 1) {
        if (uniqueDays[i] - uniqueDays[i - 1] == 1L) streak++ else break
    }
    return streak
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0F)
@Composable
fun DashboardPreview() {
    DojoPulseTheme { DashboardPage() }
}
