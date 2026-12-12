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
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import amba.dojo.pulse.ui.theme.*
import amba.dojo.pulse.vision.PresetExercises
import amba.dojo.pulse.vision.ProgramProgress
import amba.dojo.pulse.vision.TrainingExerciseRoutine

/** Compact entry card shown on the Training page to open the 7-Day Program screen. */
@Composable
fun DailyProgramEntryCard(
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
