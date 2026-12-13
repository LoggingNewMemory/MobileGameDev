package amba.dojo.pulse

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
                    "Week ${program.week} • Day ${program.day} of ${ProgramProgress.DAYS}",
                    color = Dojo.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                MonoLabel("Randomized weekly drills • ${program.sessions} sessions", size = 9)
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
    var previewingNextWeek by remember { mutableStateOf(false) }
    var showComeBackTomorrowDialog by remember { mutableStateOf(false) }
    val completedToday = program.hasCompletedToday()
    val currentWeekRoutines = remember(program.level, program.week) {
        PresetExercises.dailyProgram(program.level, program.week)
    }
    val nextWeekRoutines = remember(program.level, program.week) {
        PresetExercises.dailyProgram(program.level, program.week + 1)
    }
    val isMaxEarned = program.earnedLevel >= ProgramProgress.MAX_LEVEL
    val xpInLevel = program.points % ProgramProgress.POINTS_PER_LEVEL
    val levelProgress = if (isMaxEarned) 1f else xpInLevel.toFloat() / ProgramProgress.POINTS_PER_LEVEL.toFloat()
    val currentDayIndex = (program.day - 1).coerceIn(0, currentWeekRoutines.lastIndex)
    val repMultiplier = 1f + (program.level - 1) * 0.25f
    val repMultiplierLabel = if (repMultiplier % 1f == 0f) {
        "${repMultiplier.toInt()}.0x reps"
    } else {
        "${"%.2f".format(repMultiplier).trimEnd('0')}x reps"
    }

    val ctaLocked = previewingNextWeek || completedToday
    val buttonContainerColor by animateColorAsState(
        targetValue = if (ctaLocked) Dojo.SurfaceAlt else Dojo.Red,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "ctaContainerColor"
    )
    val buttonContentColor by animateColorAsState(
        targetValue = if (ctaLocked) Dojo.Dim else Color.White,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "ctaContentColor"
    )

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
                AnimatedContent(
                    targetState = previewingNextWeek,
                    transitionSpec = {
                        fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(180, easing = FastOutSlowInEasing))
                    },
                    label = "weekHeaderTag"
                ) { isPreview ->
                    val weekNum = if (isPreview) program.week + 1 else program.week
                    DojoTag(
                        text = if (isPreview) "WEEK $weekNum PREVIEW" else "WEEK $weekNum",
                        color = if (isPreview) Dojo.Muted else Dojo.CyanSoft
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DojoCard {
                    MonoLabel("WEEK ${program.week} • 7-DAY BOXING PROGRAM", size = 10, color = Dojo.CyanSoft, bold = true)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Day ${program.day} of ${ProgramProgress.DAYS}",
                        color = Dojo.Text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(Modifier.height(12.dp))

                    // Interactive level selector — directly scales drill reps and persists to TrainingRepository
                    val selectorShape = RoundedCornerShape(10.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(selectorShape)
                            .background(Dojo.SurfaceAlt)
                            .border(1.dp, Dojo.Border, selectorShape)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            MonoLabel("TRAINING LEVEL", size = 9, color = Dojo.CyanSoft, bold = true)
                            Spacer(Modifier.height(2.dp))
                            MonoLabel(repMultiplierLabel, size = 10, color = Dojo.Text)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LevelStepButton(
                                icon = Icons.Default.Remove,
                                contentDescription = "Decrease level",
                                enabled = program.level > 1,
                                onClick = { TrainingRepository.setProgramLevel(program.level - 1) }
                            )
                            Text(
                                "LVL ${program.level}",
                                color = Dojo.Text,
                                fontFamily = Dojo.Mono,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            LevelStepButton(
                                icon = Icons.Default.Add,
                                contentDescription = "Increase level",
                                enabled = program.level < ProgramProgress.MAX_LEVEL,
                                onClick = { TrainingRepository.setProgramLevel(program.level + 1) }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MonoLabel(
                            if (isMaxEarned) "Earned LVL ${program.earnedLevel} MAX" else "$xpInLevel / ${ProgramProgress.POINTS_PER_LEVEL} DP • Earned LVL ${program.earnedLevel}",
                            size = 9
                        )
                        MonoLabel("${program.sessions} sessions", size = 9, color = Dojo.Text)
                    }
                    Spacer(Modifier.height(6.dp))
                    DojoProgressBar(progress = levelProgress, height = 6.dp)
                }

                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedContent(
                        targetState = previewingNextWeek,
                        transitionSpec = {
                            val dir = if (targetState) 1 else -1
                            (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { (it * 0.15f * dir).toInt() } +
                                fadeIn(tween(260, easing = FastOutSlowInEasing))) togetherWith
                                (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { (-it * 0.15f * dir).toInt() } +
                                    fadeOut(tween(180, easing = FastOutSlowInEasing)))
                        },
                        label = "scheduleHeader"
                    ) { isPreview ->
                        val weekNum = if (isPreview) program.week + 1 else program.week
                        val count = if (isPreview) nextWeekRoutines.size else currentWeekRoutines.size
                        MonoLabel(
                            "WEEK $weekNum SCHEDULE ($count DAYS)",
                            size = 10,
                            color = if (isPreview) Dojo.Dim else Dojo.Muted,
                            bold = true
                        )
                    }
                    AnimatedContent(
                        targetState = previewingNextWeek,
                        transitionSpec = {
                            fadeIn(tween(220, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(160, easing = FastOutSlowInEasing))
                        },
                        label = "previewToggle"
                    ) { isPreview ->
                        MonoLabel(
                            text = if (isPreview) "Back to Week ${program.week}" else "Preview next week drills",
                            size = 9,
                            color = Dojo.CyanSoft,
                            bold = true,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { previewingNextWeek = !previewingNextWeek }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }

                AnimatedContent(
                    targetState = previewingNextWeek,
                    transitionSpec = {
                        val direction = if (targetState) 1 else -1
                        (slideInHorizontally(
                            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                            initialOffsetX = { fullWidth -> (fullWidth * 0.22f * direction).toInt() }
                        ) + fadeIn(
                            animationSpec = tween(durationMillis = 280, delayMillis = 40, easing = FastOutSlowInEasing)
                        )) togetherWith (slideOutHorizontally(
                            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                            targetOffsetX = { fullWidth -> (-fullWidth * 0.22f * direction).toInt() }
                        ) + fadeOut(
                            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                        )) using SizeTransform(clip = true)
                    },
                    label = "weekDrillsTransition"
                ) { isPreview ->
                    val weekRoutines = if (isPreview) nextWeekRoutines else currentWeekRoutines
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        weekRoutines.forEachIndexed { index, routine ->
                            val dayNumber = index + 1
                            val isWaitingTomorrow = !isPreview && dayNumber == program.day && completedToday
                            val isCurrent = !isPreview && dayNumber == program.day && !completedToday
                            val isCompletedInCycle = !isPreview && dayNumber < program.day
                            val isLocked = isPreview || dayNumber > program.day || isWaitingTomorrow
                            ProgramDayCard(
                                dayNumber = dayNumber,
                                routine = routine,
                                isCurrent = isCurrent,
                                isCompleted = isCompletedInCycle,
                                isLocked = isLocked,
                                lockedLabel = if (isWaitingTomorrow) "TOMORROW" else "LOCKED",
                                onLockedClick = if (!isPreview && completedToday && dayNumber >= program.day) {
                                    { showComeBackTomorrowDialog = true }
                                } else null,
                                onClick = { if (!isLocked) onStartDay(index) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            Button(
                onClick = {
                    if (completedToday) {
                        showComeBackTomorrowDialog = true
                    } else {
                        onStartDay(currentDayIndex)
                    }
                },
                enabled = !previewingNextWeek,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = buttonContainerColor,
                    contentColor = buttonContentColor,
                    disabledContainerColor = buttonContainerColor,
                    disabledContentColor = buttonContentColor
                )
            ) {
                AnimatedContent(
                    targetState = previewingNextWeek,
                    transitionSpec = {
                        fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(180, easing = FastOutSlowInEasing))
                    },
                    label = "ctaButtonContent"
                ) { isPreview ->
                    val weekNum = if (isPreview) program.week + 1 else program.week
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isPreview || completedToday) Icons.Default.Lock else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = buttonContentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                isPreview -> "PREVIEW ONLY • WEEK $weekNum"
                                completedToday -> "DAY ${program.day} • TOMORROW"
                                else -> "START DAY ${program.day}"
                            },
                            color = buttonContentColor,
                            fontFamily = Dojo.Mono,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelStepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (enabled) Dojo.CyanDeep else Dojo.Surface)
            .border(
                1.dp,
                if (enabled) Dojo.CyanSoft.copy(alpha = 0.6f) else Dojo.Border,
                CircleShape
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) Dojo.CyanSoft else Dojo.Dim,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun ProgramDayCard(
    dayNumber: Int,
    routine: TrainingExerciseRoutine,
    isCurrent: Boolean,
    isCompleted: Boolean,
    isLocked: Boolean = false,
    lockedLabel: String = "LOCKED",
    onLockedClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val stepsSummary = routine.steps.joinToString(" • ") { "${it.targetCount} ${it.targetPunchName}" }

    val cardBg = when {
        isLocked -> Dojo.Surface.copy(alpha = 0.55f)
        isCurrent -> Dojo.CyanDeep
        else -> Dojo.Surface
    }
    val cardBorder = when {
        isLocked -> Dojo.Dim.copy(alpha = 0.35f)
        isCurrent -> Dojo.CyanSoft.copy(alpha = 0.7f)
        else -> Dojo.Border
    }

    val clickModifier = when {
        !isLocked -> Modifier.clickable { onClick() }
        onLockedClick != null -> Modifier.clickable { onLockedClick() }
        else -> Modifier
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardBg)
            .border(1.dp, cardBorder, shape)
            .then(clickModifier)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isLocked -> Dojo.SurfaceAlt.copy(alpha = 0.7f)
                        isCurrent -> Dojo.Red
                        isCompleted -> Color(0xFF166534)
                        else -> Dojo.SurfaceAlt
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLocked -> Icon(Icons.Default.Lock, contentDescription = "Locked", tint = Dojo.Dim, modifier = Modifier.size(15.dp))
                isCompleted -> Icon(Icons.Default.Check, contentDescription = "Completed", tint = Color.White, modifier = Modifier.size(16.dp))
                else -> MonoLabel("D$dayNumber", size = 10, color = if (isCurrent) Color.White else Dojo.Muted, bold = true)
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
                    color = if (isLocked) Dojo.Muted else Dojo.Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                if (isCurrent) {
                    DojoTag("TODAY", color = Dojo.CyanSoft)
                } else if (isLocked) {
                    DojoTag(lockedLabel, color = Dojo.Dim)
                }
            }
            Spacer(Modifier.height(3.dp))
            MonoLabel(
                stepsSummary,
                size = 9,
                color = when {
                    isLocked -> Dojo.Dim
                    isCurrent -> Dojo.Text.copy(alpha = 0.85f)
                    else -> Dojo.Muted
                }
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                "${routine.targetReps}",
                color = when {
                    isLocked -> Dojo.Dim
                    isCurrent -> Dojo.CyanSoft
                    else -> Dojo.Text
                },
                fontFamily = Dojo.Mono,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            MonoLabel("REPS", size = 8, color = if (isLocked) Dojo.Dim else Dojo.Muted)
        }
    }
}
