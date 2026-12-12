package amba.dojo.pulse

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import amba.dojo.pulse.tutorial.AiCoachHudAnimation
import amba.dojo.pulse.tutorial.CameraSetupAnimation
import amba.dojo.pulse.tutorial.OrthodoxStanceAnimation
import amba.dojo.pulse.tutorial.PunchMotionEngine
import amba.dojo.pulse.tutorial.PunchMotionStage
import amba.dojo.pulse.tutorial.PunchTutorialSpec
import amba.dojo.pulse.tutorial.TightGuardAnimation
import amba.dojo.pulse.ui.theme.Dojo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoxingTutorialScreen(
    onNavigateBack: () -> Unit,
    onStartDrill: () -> Unit
) {
    val backgroundColor = Dojo.Bg
    val surfaceColor = Dojo.Surface
    val accentPrimary = Dojo.Cyan
    val accentSoft = Dojo.CyanSoft
    val textPrimary = Dojo.Text
    val textSecondary = Dojo.SecondaryText

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabTitles = listOf("STANCE & GUARD", "6 PUNCHES", "AI COACH HUD")

    Scaffold(
        containerColor = backgroundColor,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(accentSoft)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "BOXING TUTORIAL",
                            color = textPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            letterSpacing = 1.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = textPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = backgroundColor)
            )
        },
        bottomBar = {
            Surface(
                color = surfaceColor,
                border = BorderStroke(1.dp, Dojo.Border),
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                Box(modifier = Modifier.padding(16.dp)) {
                    Button(
                        onClick = onStartDrill,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentPrimary,
                            contentColor = Dojo.OnPrimary
                        )
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = null, tint = Dojo.OnPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "START TRAINING WITH CAMERA",
                            color = Dojo.OnPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Tab Selector with animated indicator
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = backgroundColor,
                contentColor = accentSoft,
                divider = { HorizontalDivider(color = Dojo.Border, thickness = 1.dp) },
                indicator = {
                    TabRowDefaults.PrimaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(selectedTab, matchContentSize = false),
                        height = 2.5.dp,
                        color = accentSoft
                    )
                }
            ) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                title,
                                fontSize = 11.sp,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                                color = if (selectedTab == index) accentSoft else Dojo.Muted
                            )
                        }
                    )
                }
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(tween(220, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(160, easing = FastOutSlowInEasing))
                },
                label = "tutorialTabContent",
                modifier = Modifier.weight(1f)
            ) { tab ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    when (tab) {
                        0 -> StanceAndGuardSection(surfaceColor, accentPrimary, accentSoft, textPrimary, textSecondary)
                        1 -> SixPunchesSection(surfaceColor, accentPrimary, accentSoft, textPrimary, textSecondary)
                        2 -> AiCoachHudSection(surfaceColor, accentPrimary, accentSoft, textPrimary, textSecondary)
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun StanceAndGuardSection(
    surfaceColor: Color,
    accentRed: Color,
    accentPink: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Foundation 01: Fighting Stance
        Card(
            colors = CardDefaults.cardColors(containerColor = surfaceColor),
            border = BorderStroke(1.dp, Dojo.Border),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(accentRed, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("FOUNDATION 01", color = Dojo.OnPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("FIGHTING STANCE (ORTHODOX)", color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(12.dp))
                OrthodoxStanceAnimation()
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    "For right-hand dominant fighters (Orthodox):\n" +
                    "• Lead with left foot forward, right foot back (shoulder-width apart).\n" +
                    "• Keep both knees slightly bent for agility and balance.\n" +
                    "• Center your body weight evenly between both feet.",
                    color = textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }

        // Foundation 02: Tight Guard
        Card(
            colors = CardDefaults.cardColors(containerColor = surfaceColor),
            border = BorderStroke(1.dp, Dojo.Border),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(accentRed, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("FOUNDATION 02", color = Dojo.OnPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("TIGHT GUARD (DEFENSE)", color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(12.dp))
                TightGuardAnimation()
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    "Your guard is your fortress. Never drop your hands!\n" +
                    "• Lead left hand resting against your left cheek.\n" +
                    "• Rear right hand tucked tight protecting right chin.\n" +
                    "• Both elbows tucked tight to protect ribs and solar plexus.\n" +
                    "• Tuck your chin slightly down toward your chest.",
                    color = textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Dojo.CyanDeep, RoundedCornerShape(8.dp))
                        .border(1.dp, accentPink.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        "GOLDEN RULE: After every strike, hands MUST instantly snap back to Guard in < 0.23 seconds! The AI measures this recovery time.",
                        color = accentPink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Camera Placement
        Card(
            colors = CardDefaults.cardColors(containerColor = surfaceColor),
            border = BorderStroke(1.dp, Dojo.Border),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = accentPink, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("PHONE CAMERA SETUP", color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(12.dp))
                CameraSetupAnimation()
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    "1. Prop your phone at chest or waist height on a stable surface.\n" +
                    "2. Stand about 1.5 to 2 meters away from the camera.\n" +
                    "3. Ensure head, both hands, and chest are clearly visible in frame.\n" +
                    "4. AI Skeleton will immediately lock onto shoulders, elbows, and wrists.",
                    color = textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@Composable
fun SixPunchesSection(
    surfaceColor: Color,
    accentRed: Color,
    accentPink: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Quick visual guide banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Dojo.CyanDeep)
                .border(1.dp, accentPink.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.PlayCircleOutline,
                contentDescription = null,
                tint = accentPink,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Tap 0.5x on any animation for slow-motion form breakdown or Pause to inspect angles.",
                color = accentPink,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 15.sp
            )
        }

        PunchMotionEngine.sixPunchSpecs.forEach { spec ->
            PunchTutorialCard(
                spec = spec,
                surfaceColor = surfaceColor,
                accentRed = accentRed,
                accentPink = accentPink,
                textPrimary = textPrimary,
                textSecondary = textSecondary
            )
        }
    }
}

@Composable
fun PunchTutorialCard(
    spec: PunchTutorialSpec,
    surfaceColor: Color,
    accentRed: Color,
    accentPink: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        border = BorderStroke(1.dp, Dojo.Border),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(accentRed, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(spec.number, color = Dojo.OnPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(spec.title, color = textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(spec.subtitle, color = Dojo.Muted, fontSize = 10.sp)
                    }
                }

                Box(
                    modifier = Modifier
                        .background(Dojo.CyanDeep, RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("PUNCH ${spec.number}", color = accentPink, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive animated motion demonstration
            PunchMotionStage(
                punchType = spec.punchType,
                height = 196.dp,
                compact = false,
                showControls = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Metrics Targets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Dojo.SurfaceAlt, RoundedCornerShape(8.dp))
                    .border(1.dp, Dojo.Border, RoundedCornerShape(8.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("TARGET ELBOW ANGLE", color = Dojo.Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(spec.targetAngle, color = textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("TARGET GUARD RECOVERY", color = Dojo.Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(spec.targetRecovery, color = accentPink, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                "How To Perform:\n${spec.howTo}",
                color = textSecondary,
                fontSize = 11.5.sp,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = Dojo.Amber,
                    modifier = Modifier.padding(top = 1.dp).size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    "Common Mistake: ${spec.commonMistake}",
                    color = Dojo.Amber,
                    fontSize = 10.5.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
fun AiCoachHudSection(
    surfaceColor: Color,
    accentRed: Color,
    accentPink: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(
            colors = CardDefaults.cardColors(containerColor = surfaceColor),
            border = BorderStroke(1.dp, Dojo.Border),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("HOW TO READ HUD DURING TRAINING", color = textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Our AI camera tracks 33 body skeletal landmarks in real-time (60 FPS) to evaluate your form and technique.",
                    color = textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Live animated AI Coach HUD simulator
                AiCoachHudAnimation()

                Spacer(modifier = Modifier.height(16.dp))

                HudGuideItem(
                    title = "PUNCH ANGLE (Elbow Extension)",
                    desc = "Measures arm extension on Jab / Strike. Target: 140° - 165° (Hooks: 85° - 110°, Uppercuts: 75° - 105°). Incomplete extension reduces form score.",
                    accentPink = accentPink,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )

                Spacer(modifier = Modifier.height(12.dp))

                HudGuideItem(
                    title = "RETURN GUARD (Recovery Speed)",
                    desc = "Time from peak punch extension back to chin protection. Gold standard: <= 0.23 seconds.",
                    accentPink = accentPink,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )

                Spacer(modifier = Modifier.height(12.dp))

                HudGuideItem(
                    title = "FORM SCORE (Accuracy Score %)",
                    desc = "Overall technique precision score. Increases with clean extension and fast recovery; decreases with lazy guard or dropped hands.",
                    accentPink = accentPink,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )
            }
        }
    }
}

@Composable
fun HudGuideItem(
    title: String,
    desc: String,
    accentPink: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(6.dp).background(accentPink, CircleShape))
            Spacer(modifier = Modifier.width(8.dp))
            Text(title, color = textPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(desc, color = textSecondary, fontSize = 11.sp, lineHeight = 16.sp)
    }
}
