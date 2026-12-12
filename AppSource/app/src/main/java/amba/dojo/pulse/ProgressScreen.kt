package amba.dojo.pulse

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import amba.dojo.pulse.ui.theme.*
import amba.dojo.pulse.vision.ProgramProgress
import amba.dojo.pulse.vision.PunchType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class ProgressRange(val label: String, val days: Int?) {
    WEEK("7D", 7),
    MONTH("30D", 30),
    ALL("ALL", null)
}

private enum class TrendMetric(val label: String) {
    DURATION("Duration"),
    STRIKES("Strikes")
}

private data class StreakSummary(
    val currentStreak: Int,
    val bestStreak: Int,
    val activeDaysThisWeek: Set<Int>, // Mon=0 .. Sun=6
    val todayWeekIndex: Int           // Mon=0 .. Sun=6
)

private data class PersonalRecords(
    val bestStrikes: Int,
    val longestDurationSec: Int
)

private data class StrikeBreakdownItem(
    val punchType: PunchType,
    val count: Int,
    val share: Float
)

/** "Progres" / Progress tab — full live analytics dashboard. */
@Composable
fun ProgresScreen(
    onNavigate: (String) -> Unit = {},
    onOpenProgram: () -> Unit = {},
    onStartTraining: () -> Unit = {}
) {
    val sessions by TrainingRepository.sessions.collectAsState()
    val goalPunches by TrainingRepository.dailyGoalPunches.collectAsState()
    val program by TrainingRepository.programProgress.collectAsState()
    val weeklyStats = remember(sessions) { TrainingRepository.weeklyStats() }
    val todayPunches = remember(sessions) { TrainingRepository.todayPunches() }

    var selectedRange by remember { mutableStateOf(ProgressRange.WEEK) }
    var selectedMetric by remember { mutableStateOf(TrendMetric.DURATION) }

    val filteredSessions = remember(sessions, selectedRange) {
        val days = selectedRange.days
        if (days == null) {
            sessions
        } else {
            val cutoff = System.currentTimeMillis() - days.toLong() * 24L * 60L * 60L * 1000L
            sessions.filter { it.timestampMs >= cutoff }
        }
    }

    val streak = remember(sessions) { computeStreakSummary(sessions) }
    val records = remember(sessions) { computePersonalRecords(sessions) }
    val strikeBreakdown = remember(filteredSessions) { computeStrikeBreakdown(filteredSessions) }

    // Aggregated metrics for selected range
    val totalStrikes = remember(filteredSessions) { filteredSessions.sumOf { it.totalStrikes } }
    val totalDurationSec = remember(filteredSessions) { filteredSessions.sumOf { it.durationSeconds } }
    val strikesPerMin = remember(totalStrikes, totalDurationSec) {
        if (totalDurationSec <= 0) 0 else ((totalStrikes * 60f) / totalDurationSec).toInt()
    }
    val energyTotal = totalStrikes * 3 // ~3 Cal / punch

    val targetProgress = (todayPunches.toFloat() / goalPunches.coerceAtLeast(1)).coerceIn(0f, 1f)
    val targetPct = (targetProgress * 100).toInt()
    val remainingPunches = (goalPunches - todayPunches).coerceAtLeast(0)

    val trendSource = remember(filteredSessions) { filteredSessions.takeLast(10) }

    val barLabels = listOf("M", "T", "W", "T", "F", "S", "S")
    val peakDayLabel = remember(weeklyStats.weeklyBarHighlights) {
        val idx = weeklyStats.weeklyBarHighlights.firstOrNull()
        val fullDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        if (idx != null && idx in fullDays.indices) "Peak: ${fullDays[idx]}" else "No data yet"
    }

    TabScaffold(
        route = "progres",
        onNavigate = onNavigate,
        title = "Progress"
    ) {
        // 1. Timeframe selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProgressRange.entries.forEach { range ->
                DojoChip(
                    text = range.label,
                    selected = selectedRange == range,
                    onClick = { selectedRange = range }
                )
            }
            Spacer(Modifier.weight(1f))
            MonoLabel(
                text = when (selectedRange) {
                    ProgressRange.WEEK -> "LAST 7 DAYS"
                    ProgressRange.MONTH -> "LAST 30 DAYS"
                    ProgressRange.ALL -> "ALL TIME"
                },
                size = 9,
                color = Dojo.Dim
            )
        }

        // 2. Consistency & Streak Card
        StreakConsistencyCard(streak = streak, rangeSessions = filteredSessions.size)

        // 3. Today's Target Card
        DojoCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonoLabel("TODAY'S TARGET", size = 9)
                DojoTag(
                    text = if (targetProgress >= 1f) "ACHIEVED" else "$targetPct%",
                    color = if (targetProgress >= 1f) Dojo.Emerald else Dojo.Red
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "%,d / %,d".format(todayPunches, goalPunches),
                    color = Dojo.Text,
                    fontFamily = Dojo.Mono,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                MonoLabel(
                    text = if (remainingPunches == 0) "Daily goal complete" else "%,d left".format(remainingPunches),
                    size = 9,
                    color = if (remainingPunches == 0) Dojo.Emerald else Dojo.Muted
                )
            }
            Spacer(Modifier.height(10.dp))
            DojoProgressBar(
                progress = targetProgress,
                color = if (targetProgress >= 1f) Dojo.Emerald else Dojo.Red
            )
        }

        // 4. Core KPI Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiStatCard(
                label = "STRIKES",
                value = "%,d".format(totalStrikes),
                sub = if (strikesPerMin > 0) "$strikesPerMin / min pace" else "0 / min pace",
                valueColor = Dojo.Red,
                modifier = Modifier.weight(1f)
            )
            KpiStatCard(
                label = "TRAIN TIME",
                value = formatDurationShort(totalDurationSec),
                sub = "${filteredSessions.size} ${if (filteredSessions.size == 1) "session" else "sessions"}",
                valueColor = Dojo.Text,
                modifier = Modifier.weight(1f)
            )
        }

        // 5. Performance Trend Summary Card (no graph)
        PerformanceTrendCard(
            sessions = trendSource,
            selectedMetric = selectedMetric,
            onSelectMetric = { selectedMetric = it },
            totalDurationSec = totalDurationSec,
            totalStrikes = totalStrikes
        )

        // 6. Energy Burned & Weekly Volume Card
        DojoCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    MonoLabel("ENERGY BURNED", size = 9)
                    Spacer(Modifier.height(2.dp))
                    MonoLabel("Weekly Mon–Sun activity", size = 8, color = Dojo.Dim)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "%,d Cal".format(energyTotal),
                        color = Dojo.Red,
                        fontFamily = Dojo.Mono,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    MonoLabel(peakDayLabel, size = 8, color = Dojo.Muted)
                }
            }
            Spacer(Modifier.height(12.dp))
            BarChart(
                values = weeklyStats.weeklyBarValues,
                labels = barLabels,
                highlight = weeklyStats.weeklyBarHighlights
            )
        }

        // 7. Strike Breakdown Card
        StrikeBreakdownCard(
            items = strikeBreakdown,
            totalStrikes = totalStrikes
        )

        // 8. 7-Day Program Progress Card
        ProgramProgressSummaryCard(
            program = program,
            onClick = onOpenProgram
        )

        // 9. Personal Records (All-Time)
        PersonalRecordsCard(
            records = records,
            hasSessions = sessions.isNotEmpty()
        )

        // 10. Recent Sessions History
        RecentSessionsCard(
            sessions = sessions.takeLast(5).reversed(),
            onStartTraining = onStartTraining
        )
    }
}

@Composable
private fun PerformanceTrendCard(
    sessions: List<TrainingSession>,
    selectedMetric: TrendMetric,
    onSelectMetric: (TrendMetric) -> Unit,
    totalDurationSec: Int,
    totalStrikes: Int
) {
    val hasData = sessions.isNotEmpty()
    val latest = sessions.lastOrNull()
    val previous = if (sessions.size >= 2) sessions[sessions.lastIndex - 1] else null

    val (headline, unit) = when (selectedMetric) {
        TrendMetric.DURATION -> {
            val mins = if (totalDurationSec > 0) (totalDurationSec / 60).coerceAtLeast(1) else 0
            "$mins" to "min total"
        }
        TrendMetric.STRIKES -> "%,d".format(totalStrikes) to "strikes"
    }

    val latestLabel = if (latest == null) "--" else when (selectedMetric) {
        TrendMetric.DURATION -> formatDurationShort(latest.durationSeconds)
        TrendMetric.STRIKES -> "%,d".format(latest.totalStrikes)
    }

    val avgLabel = if (!hasData) "--" else when (selectedMetric) {
        TrendMetric.DURATION -> formatDurationShort(sessions.map { it.durationSeconds }.average().toInt())
        TrendMetric.STRIKES -> "%,d".format(sessions.map { it.totalStrikes }.average().toInt())
    }

    val bestLabel = if (!hasData) "--" else when (selectedMetric) {
        TrendMetric.DURATION -> formatDurationShort(sessions.maxOf { it.durationSeconds })
        TrendMetric.STRIKES -> "%,d".format(sessions.maxOf { it.totalStrikes })
    }

    val deltaText: String
    val deltaColor: Color
    if (latest != null && previous != null) {
        val diff = when (selectedMetric) {
            TrendMetric.DURATION -> latest.durationSeconds - previous.durationSeconds
            TrendMetric.STRIKES -> latest.totalStrikes - previous.totalStrikes
        }
        val sign = if (diff >= 0) "+" else ""
        deltaText = when (selectedMetric) {
            TrendMetric.DURATION -> "$sign${diff / 60}m vs prev"
            TrendMetric.STRIKES -> "$sign$diff vs prev"
        }
        deltaColor = if (diff >= 0) Dojo.Emerald else Dojo.Amber
    } else {
        deltaText = "${sessions.size} ${if (sessions.size == 1) "session" else "sessions"}"
        deltaColor = Dojo.Muted
    }

    DojoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonoLabel("PERFORMANCE TREND", size = 9)
            MonoLabel(
                text = deltaText,
                size = 9,
                color = deltaColor,
                bold = true
            )
        }
        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TrendMetric.entries.forEach { metric ->
                val active = selectedMetric == metric
                val shape = RoundedCornerShape(6.dp)
                Box(
                    modifier = Modifier
                        .clip(shape)
                        .background(if (active) Dojo.CyanDeep else Dojo.SurfaceAlt)
                        .border(1.dp, if (active) Dojo.Red else Dojo.Border, shape)
                        .clickable { onSelectMetric(metric) }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    MonoLabel(
                        text = metric.label.uppercase(),
                        size = 9,
                        color = if (active) Dojo.CyanSoft else Dojo.Muted,
                        bold = active
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = headline,
                color = Dojo.Text,
                fontFamily = Dojo.Mono,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(6.dp))
            MonoLabel(unit, size = 10, modifier = Modifier.padding(bottom = 4.dp))
        }
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrendMiniStat("LATEST", latestLabel, Dojo.CyanSoft, Modifier.weight(1f))
            TrendMiniStat("AVERAGE", avgLabel, Dojo.Text, Modifier.weight(1f))
            TrendMiniStat("BEST", bestLabel, Dojo.Emerald, Modifier.weight(1f))
        }
    }
}

@Composable
private fun TrendMiniStat(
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
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        MonoLabel(label, size = 8, color = Dojo.Muted)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            color = valueColor,
            fontFamily = Dojo.Mono,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun StreakConsistencyCard(streak: StreakSummary, rangeSessions: Int) {
    val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")
    DojoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Dojo.Amber.copy(alpha = 0.14f))
                        .border(1.dp, Dojo.Amber.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = Dojo.Amber,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    MonoLabel("TRAINING STREAK", size = 9)
                    Text(
                        text = "${streak.currentStreak} ${if (streak.currentStreak == 1) "Day" else "Days"}",
                        color = Dojo.Text,
                        fontFamily = Dojo.Mono,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(horizontalAlignment = Alignment.End) {
                    MonoLabel("BEST", size = 8)
                    Text(
                        text = "${streak.bestStreak}d",
                        color = Dojo.Amber,
                        fontFamily = Dojo.Mono,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    MonoLabel("THIS WEEK", size = 8)
                    Text(
                        text = "${streak.activeDaysThisWeek.size}/7",
                        color = Dojo.CyanSoft,
                        fontFamily = Dojo.Mono,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            dayLetters.forEachIndexed { index, letter ->
                val trained = index in streak.activeDaysThisWeek
                val isToday = index == streak.todayWeekIndex
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    trained -> Dojo.Red
                                    isToday -> Dojo.CyanDeep
                                    else -> Dojo.SurfaceAlt
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = when {
                                    trained -> Dojo.Red
                                    isToday -> Dojo.CyanSoft
                                    else -> Dojo.Border
                                },
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        MonoLabel(
                            text = letter,
                            size = 9,
                            color = when {
                                trained -> Dojo.OnPrimary
                                isToday -> Dojo.CyanSoft
                                else -> Dojo.Muted
                            },
                            bold = trained || isToday
                        )
                    }
                }
            }
        }
        if (rangeSessions == 0) {
            Spacer(Modifier.height(8.dp))
            MonoLabel("Complete a training session to start your streak.", size = 9, color = Dojo.Dim)
        }
    }
}

@Composable
private fun KpiStatCard(
    label: String,
    value: String,
    sub: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    DojoCard(modifier = modifier, padding = 12.dp) {
        MonoLabel(label, size = 9)
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            color = valueColor,
            fontFamily = Dojo.Mono,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        MonoLabel(sub, size = 8, color = Dojo.Dim)
    }
}

@Composable
private fun StrikeBreakdownCard(
    items: List<StrikeBreakdownItem>,
    totalStrikes: Int
) {
    DojoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonoLabel("STRIKE BREAKDOWN", size = 9)
            MonoLabel(
                text = if (totalStrikes > 0) "%,d punches".format(totalStrikes) else "No punches",
                size = 9,
                color = Dojo.Muted
            )
        }
        Spacer(Modifier.height(10.dp))

        if (items.isEmpty()) {
            MonoLabel(
                text = "Your Jab, Hook, Uppercut, and Strike distribution will appear here after your next drill.",
                size = 10,
                color = Dojo.Dim
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.forEachIndexed { idx, item ->
                    val barColor = when (idx) {
                        0 -> Dojo.Red
                        1 -> Dojo.CyanSoft
                        2 -> Dojo.Amber
                        3 -> Dojo.Emerald
                        else -> Dojo.Sky
                    }
                    val pct = (item.share * 100).toInt()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.punchType.displayName,
                                color = Dojo.Text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${"%,d".format(item.count)} ($pct%)",
                                color = Dojo.SecondaryText,
                                fontFamily = Dojo.Mono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        DojoProgressBar(
                            progress = item.share,
                            height = 6.dp,
                            color = barColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgramProgressSummaryCard(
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
            MonoLabel("7-DAY PROGRAM PROGRESS", size = 9, color = Dojo.CyanSoft, bold = true)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DojoTag(
                    text = if (isMaxLevel) "LVL ${program.level} MAX" else "LEVEL ${program.level}",
                    color = Dojo.CyanSoft
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Open Program",
                    tint = Dojo.Muted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Week ${program.week} • Day ${program.day}/${ProgramProgress.DAYS}",
            color = Dojo.Text,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(2.dp))
        MonoLabel(
            text = "${program.sessions} program sessions completed",
            size = 9,
            color = Dojo.Muted
        )
        Spacer(Modifier.height(10.dp))
        DojoProgressBar(
            progress = cycleProgress.coerceAtLeast(if (program.sessions > 0) 0.14f else 0f),
            height = 6.dp,
            color = Dojo.CyanSoft
        )
    }
}

@Composable
private fun PersonalRecordsCard(
    records: PersonalRecords,
    hasSessions: Boolean
) {
    DojoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonoLabel("PERSONAL RECORDS", size = 9)
            MonoLabel("ALL-TIME", size = 8, color = Dojo.Amber, bold = true)
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RecordTile(
                icon = Icons.Default.LocalFireDepartment,
                tint = Dojo.Red,
                label = "BEST SESSION",
                value = if (hasSessions) "%,d".format(records.bestStrikes) else "--",
                modifier = Modifier.weight(1f)
            )
            RecordTile(
                icon = Icons.Default.Timer,
                tint = Dojo.CyanSoft,
                label = "LONGEST DRILL",
                value = if (hasSessions) formatDurationShort(records.longestDurationSec) else "--",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RecordTile(
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(Dojo.SurfaceAlt)
            .border(1.dp, Dojo.Border, shape)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Column {
            MonoLabel(label, size = 8, color = Dojo.Muted)
            Text(
                text = value,
                color = Dojo.Text,
                fontFamily = Dojo.Mono,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RecentSessionsCard(
    sessions: List<TrainingSession>,
    onStartTraining: () -> Unit
) {
    DojoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MonoLabel("RECENT SESSIONS", size = 9)
            MonoLabel("LAST ${sessions.size}", size = 8, color = Dojo.Dim)
        }
        Spacer(Modifier.height(10.dp))

        if (sessions.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "No training sessions logged yet",
                    color = Dojo.Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                MonoLabel("Start a camera drill to track your strikes and training time.", size = 9, color = Dojo.Muted)
                val btnShape = RoundedCornerShape(10.dp)
                Row(
                    modifier = Modifier
                        .clip(btnShape)
                        .background(Dojo.Red)
                        .clickable { onStartTraining() }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Dojo.OnPrimary, modifier = Modifier.size(16.dp))
                    Text("START TRAINING", color = Dojo.OnPrimary, fontFamily = Dojo.Mono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            val timeFormat = remember { SimpleDateFormat("dd MMM • HH:mm", Locale.US) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                sessions.forEachIndexed { idx, s ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "%,d strikes".format(s.totalStrikes),
                                color = Dojo.Text,
                                fontFamily = Dojo.Mono,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            MonoLabel(
                                text = timeFormat.format(Date(s.timestampMs)),
                                size = 9,
                                color = Dojo.Muted
                            )
                        }
                        MonoLabel(
                            text = formatDurationShort(s.durationSeconds),
                            size = 10,
                            color = Dojo.CyanSoft,
                            bold = true
                        )
                    }
                    if (idx < sessions.lastIndex) {
                        HorizontalDivider(color = Dojo.Divider, thickness = 1.dp)
                    }
                }
            }
        }
    }
}

private fun formatDurationShort(seconds: Int): String {
    if (seconds <= 0) return "0m"
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return when {
        h > 0 -> "${h}h ${m}m"
        m > 0 -> "${m}m"
        else -> "${s}s"
    }
}

private fun dayEpochIndex(timestampMs: Long): Long {
    val cal = Calendar.getInstance().apply {
        timeInMillis = timestampMs
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return cal.timeInMillis / (24L * 60L * 60L * 1000L)
}

private fun computeStreakSummary(sessions: List<TrainingSession>): StreakSummary {
    val now = Calendar.getInstance()
    val todayWeekIndex = (now.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Mon=0 .. Sun=6

    // Start of current week (Monday 00:00)
    val weekStart = (now.clone() as Calendar).apply {
        add(Calendar.DAY_OF_MONTH, -todayWeekIndex)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val activeThisWeek = sessions
        .filter { it.timestampMs >= weekStart }
        .map { s ->
            val c = Calendar.getInstance().apply { timeInMillis = s.timestampMs }
            (c.get(Calendar.DAY_OF_WEEK) + 5) % 7
        }
        .toSet()

    if (sessions.isEmpty()) {
        return StreakSummary(0, 0, emptySet(), todayWeekIndex)
    }

    val uniqueDays = sessions.map { dayEpochIndex(it.timestampMs) }.distinct().sorted()

    // Best streak across all recorded sessions
    var best = 1
    var run = 1
    for (i in 1 until uniqueDays.size) {
        if (uniqueDays[i] - uniqueDays[i - 1] == 1L) {
            run++
            if (run > best) best = run
        } else {
            run = 1
        }
    }

    // Current streak (counts if trained today or yesterday)
    val todayEpoch = dayEpochIndex(System.currentTimeMillis())
    val lastTrained = uniqueDays.last()
    val current = if (todayEpoch - lastTrained <= 1L) {
        var streakCount = 1
        for (i in uniqueDays.lastIndex downTo 1) {
            if (uniqueDays[i] - uniqueDays[i - 1] == 1L) {
                streakCount++
            } else {
                break
            }
        }
        streakCount
    } else {
        0
    }

    return StreakSummary(
        currentStreak = current,
        bestStreak = best,
        activeDaysThisWeek = activeThisWeek,
        todayWeekIndex = todayWeekIndex
    )
}

private fun computePersonalRecords(sessions: List<TrainingSession>): PersonalRecords {
    if (sessions.isEmpty()) return PersonalRecords(0, 0)
    return PersonalRecords(
        bestStrikes = sessions.maxOf { it.totalStrikes },
        longestDurationSec = sessions.maxOf { it.durationSeconds }
    )
}

private fun computeStrikeBreakdown(sessions: List<TrainingSession>): List<StrikeBreakdownItem> {
    val totals = mutableMapOf<PunchType, Int>()
    val punchTypes = listOf(
        PunchType.JAB,
        PunchType.STRIKE,
        PunchType.LEFT_HOOK,
        PunchType.RIGHT_HOOK,
        PunchType.LEFT_UPPERCUT,
        PunchType.RIGHT_UPPERCUT
    )
    sessions.forEach { s ->
        s.strikeCounts.forEach { (key, count) ->
            if (count > 0) {
                val type = punchTypes.find { it.name == key }
                if (type != null) {
                    totals[type] = (totals[type] ?: 0) + count
                }
            }
        }
    }
    val grandTotal = totals.values.sum()
    if (grandTotal <= 0) return emptyList()

    return totals.entries
        .sortedByDescending { it.value }
        .map { (type, count) ->
            StrikeBreakdownItem(
                punchType = type,
                count = count,
                share = count.toFloat() / grandTotal.toFloat()
            )
        }
}
