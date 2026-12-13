package amba.dojo.pulse

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import amba.dojo.pulse.ui.theme.Dojo
import amba.dojo.pulse.ui.theme.DojoPulseTheme
import amba.dojo.pulse.ui.theme.ThemeManager
import amba.dojo.pulse.ui.theme.ArenasScreen
import com.google.firebase.auth.FirebaseAuth
import amba.dojo.pulse.game.ShadowKoGameScreen
import amba.dojo.pulse.market.MarketScreen
import amba.dojo.pulse.market.CartScreen
import amba.dojo.pulse.market.CheckoutScreen
import amba.dojo.pulse.market.QrisPaymentScreen
import amba.dojo.pulse.training.CustomHubScreen
import amba.dojo.pulse.training.CustomPlanBuilderScreen
import amba.dojo.pulse.training.CustomPlanDetailScreen
import amba.dojo.pulse.training.CustomTrainingBuilderScreen
import amba.dojo.pulse.training.DrillCatalog
import amba.dojo.pulse.training.DrillSetupScreen
import androidx.navigation.NavType
import androidx.navigation.navArgument

class MainActivity : FragmentActivity() {

    companion object {
        // Set to 1 to hide frontend-only / mockup UI, 0 to show all UI
        const val MODE_AMBA_PRABS = 1
        val hideFrontendOnlyUi: Boolean get() = MODE_AMBA_PRABS == 1
    }

    // Track training start time to compute duration
    private var trainingStartMs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Init repository and theme once — loads persisted sessions & theme
        TrainingRepository.init(this)
        ThemeManager.init(this)
        enableEdgeToEdge(
            statusBarStyle = if (ThemeManager.isMaterialUI) {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            } else {
                SystemBarStyle.dark(Color.TRANSPARENT)
            },
            navigationBarStyle = if (ThemeManager.isMaterialUI) {
                SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            } else {
                SystemBarStyle.dark(Color.TRANSPARENT)
            }
        )
        setContent {
            val isLightBars = ThemeManager.isMaterialUI && !isSystemInDarkTheme()
            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = if (isLightBars) {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isLightBars) {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    }
                )
            }
            DojoPulseTheme {
                val navController = rememberNavController()
                val navigateTab: (String) -> Unit = { route ->
                    navController.navigate(route) {
                        popUpTo("dashboard") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                // Determine starting destination
                val auth = FirebaseAuth.getInstance()
                val startDestination = if (auth.currentUser != null) "dashboard" else "login"
                var biometricLocked by remember {
                    mutableStateOf(
                        auth.currentUser != null &&
                            BiometricAuthHelper.isBiometricEnabled(this@MainActivity) &&
                            BiometricAuthHelper.isBiometricAvailable(this@MainActivity)
                    )
                }
                var bioError by remember { mutableStateOf<String?>(null) }

                if (biometricLocked) {
                    val triggerBiometric = {
                        BiometricAuthHelper.authenticate(
                            context = this@MainActivity,
                            title = "Unlock DojoPulse",
                            subtitle = "Verify your fingerprint to continue",
                            onSuccess = { biometricLocked = false },
                            onError = { err -> bioError = err }
                        )
                    }
                    LaunchedEffect(Unit) { triggerBiometric() }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Dojo.Bg)
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                Icons.Default.Fingerprint,
                                contentDescription = "Fingerprint",
                                tint = Dojo.Red,
                                modifier = Modifier.size(64.dp)
                            )
                            Text(
                                "DOJO PULSE LOCKED",
                                color = Dojo.Text,
                                fontFamily = Dojo.Mono,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (bioError != null) {
                                Text(bioError ?: "", color = Dojo.RedSoft, fontSize = 12.sp)
                            }
                            Spacer(Modifier.height(6.dp))
                            Button(
                                onClick = triggerBiometric,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Dojo.Red)
                            ) {
                                Text("Unlock with Fingerprint", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = {
                                    auth.signOut()
                                    biometricLocked = false
                                }
                            ) {
                                Text("Sign in with Password Instead", color = Dojo.Muted, fontSize = 12.sp)
                            }
                        }
                    }
                    return@DojoPulseTheme
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0.dp)
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        NavHost(
                            navController = navController,
                            startDestination = startDestination,
                            enterTransition = { fadeIn(animationSpec = tween(200)) },
                            exitTransition = { fadeOut(animationSpec = tween(200)) },
                            popEnterTransition = { fadeIn(animationSpec = tween(200)) },
                            popExitTransition = { fadeOut(animationSpec = tween(200)) }
                        ) {
                            composable("login") {
                                LoginPage(
                                    onLoginSuccess = {
                                        navController.navigate("dashboard") {
                                            popUpTo("login") { inclusive = true }
                                        }
                                    },
                                    onNavigateToRegister = {
                                        navController.navigate("register")
                                    }
                                )
                            }
                            composable("register") {
                                RegisterPage(
                                    onRegisterSuccess = {
                                        navController.navigate("dashboard") {
                                            popUpTo("login") { inclusive = true }
                                        }
                                    },
                                    onNavigateToLogin = {
                                        navController.popBackStack()
                                    }
                                )
                            }
                            composable("dashboard") {
                                DashboardPage(
                                    onNavigate = navigateTab,
                                    onStartTraining = { navController.navigate("training") },
                                    onOpenWorkout = { id -> navController.navigate("workout/$id") },
                                    onOpenProgram = { navController.navigate("daily_program") },
                                    onStartProgramDay = { dayIndex -> navController.navigate("training/$dayIndex") },
                                    onOpenDrillSetup = { categoryId -> navController.navigate("drill_setup/$categoryId") },
                                    onOpenTutorial = { navController.navigate("tutorial") },
                                    onOpenCustomStudio = { navController.navigate("custom_hub") },
                                    onOpenShadowGame = { navController.navigate("shadow_ko_game") }
                                )
                            }
                            composable("latihan") {
                                LatihanScreen(
                                    onNavigate = navigateTab,
                                    onOpenTutorial = { navController.navigate("tutorial") },
                                    onOpenWorkout = { id -> navController.navigate("workout/$id") },
                                    onOpenArenas = { navController.navigate("arenas") },
                                    onOpenProgram = { navController.navigate("daily_program") },
                                    onOpenDrillSetup = { categoryId -> navController.navigate("drill_setup/$categoryId") },
                                    onOpenCustomStudio = { navController.navigate("custom_hub") }
                                )
                            }
                            composable("custom_hub") {
                                CustomHubScreen(
                                    onNavigateBack = { navController.popBackStack() },
                                    onCreateTraining = { navController.navigate("custom_training_builder") },
                                    onEditTraining = { id -> navController.navigate("custom_training_builder/$id") },
                                    onStartRoutine = { routine ->
                                        DrillCatalog.activeCustomRoutine = routine
                                        DrillCatalog.activeCustomPlanDay = null
                                        navController.navigate("training/custom")
                                    },
                                    onCreatePlan = { navController.navigate("custom_plan_builder") },
                                    onEditPlan = { id -> navController.navigate("custom_plan_builder/$id") },
                                    onOpenPlan = { planId -> navController.navigate("custom_plan/$planId") }
                                )
                            }
                            composable("custom_training_builder") {
                                CustomTrainingBuilderScreen(
                                    onNavigateBack = { navController.popBackStack() },
                                    onSaved = { navController.popBackStack() },
                                    onSaveAndStart = { routine ->
                                        DrillCatalog.activeCustomRoutine = routine
                                        DrillCatalog.activeCustomPlanDay = null
                                        navController.popBackStack()
                                        navController.navigate("training/custom")
                                    }
                                )
                            }
                            composable("custom_training_builder/{id}") { entry ->
                                val id = entry.arguments?.getString("id")
                                CustomTrainingBuilderScreen(
                                    trainingId = id,
                                    onNavigateBack = { navController.popBackStack() },
                                    onSaved = { navController.popBackStack() },
                                    onSaveAndStart = { routine ->
                                        DrillCatalog.activeCustomRoutine = routine
                                        DrillCatalog.activeCustomPlanDay = null
                                        navController.popBackStack()
                                        navController.navigate("training/custom")
                                    }
                                )
                            }
                            composable("custom_plan_builder") {
                                CustomPlanBuilderScreen(
                                    onNavigateBack = { navController.popBackStack() },
                                    onSaved = { planId ->
                                        navController.popBackStack()
                                        navController.navigate("custom_plan/$planId")
                                    }
                                )
                            }
                            composable("custom_plan_builder/{id}") { entry ->
                                val id = entry.arguments?.getString("id")
                                CustomPlanBuilderScreen(
                                    planId = id,
                                    onNavigateBack = { navController.popBackStack() },
                                    onSaved = { navController.popBackStack() }
                                )
                            }
                            composable("custom_plan/{planId}") { entry ->
                                val planId = entry.arguments?.getString("planId") ?: ""
                                CustomPlanDetailScreen(
                                    planId = planId,
                                    onNavigateBack = { navController.popBackStack() },
                                    onEditPlan = { id -> navController.navigate("custom_plan_builder/$id") },
                                    onStartPlanDay = { pid, dayNum, routine ->
                                        DrillCatalog.activeCustomRoutine = routine
                                        DrillCatalog.activeCustomPlanDay = pid to dayNum
                                        navController.navigate("training/custom")
                                    }
                                )
                            }
                            composable("drill_setup/{categoryId}") { entry ->
                                val categoryId = entry.arguments?.getString("categoryId") ?: "jab"
                                DrillSetupScreen(
                                    categoryId = categoryId,
                                    onNavigateBack = { navController.popBackStack() },
                                    onStartDrill = { routine ->
                                        DrillCatalog.activeCustomRoutine = routine
                                        DrillCatalog.activeCustomPlanDay = null
                                        navController.navigate("training/custom")
                                    }
                                )
                            }
                            composable("daily_program") {
                                DailyProgramScreen(
                                    onNavigateBack = { navController.popBackStack() },
                                    onStartDay = { dayIndex -> navController.navigate("training/$dayIndex") }
                                )
                            }
                            composable("progres") {
                                ProgresScreen(
                                    onNavigate = navigateTab,
                                    onOpenProgram = { navController.navigate("daily_program") },
                                    onStartTraining = { navController.navigate("training") }
                                )
                            }
                            composable("market") {
                                MarketScreen(
                                    onNavigate = navigateTab,
                                    onOpenCart = { navController.navigate("cart")}
                                )
                            }
                            composable("aktivitas") {
                                AktivitasScreen(
                                    onNavigate = navigateTab,
                                    onStartTraining = { navController.navigate("training") }
                                )
                            }
                            composable("profil") {
                                ProfileScreen(
                                    onNavigate = navigateTab,
                                    onLogout = {
                                        navController.navigate("login") {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable("profile") {
                                ProfileScreen(
                                    onNavigateBack = {
                                        navController.popBackStack()
                                    },
                                    onLogout = {
                                        navController.navigate("login") {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable("workout/{id}") { entry ->
                                WorkoutDetailScreen(
                                    workoutId = entry.arguments?.getString("id") ?: "striking",
                                    onNavigateBack = { navController.popBackStack() },
                                    onStartRound = { navController.navigate("training") }
                                )
                            }
                            composable("arenas") {
                                ArenasScreen(
                                    onNavigateToDashboard = {
                                        navController.navigate("dashboard") {
                                            popUpTo("dashboard") { inclusive = true }
                                        }
                                    },
                                    onStartTraining = {
                                        navController.navigate("training")
                                    }
                                )
                            }
                            composable("shadow_ko_game") {
                                ShadowKoGameScreen(
                                    onFinishGame = { telemetry ->
                                        val durationSecs = ((System.currentTimeMillis() - trainingStartMs) / 1000).toInt()
                                        if (telemetry.totalStrikes > 0) {
                                            TrainingRepository.save(telemetry, durationSecs)
                                        }
                                        navController.popBackStack()
                                    },
                                    onNavigateBack = {
                                        navController.popBackStack()
                                    }
                                )
                                LaunchedEffect(Unit) { trainingStartMs = System.currentTimeMillis() }
                            }
                            composable("training") {
                                amba.dojo.pulse.vision.TrainingScreen(
                                    onFinishTraining = { telemetry ->
                                        // Save session result into the repository
                                        val durationSecs = ((System.currentTimeMillis() - trainingStartMs) / 1000).toInt()
                                        TrainingRepository.save(telemetry, durationSecs)
                                        navController.popBackStack()
                                    },
                                    onNavigateBack = {
                                        navController.popBackStack()
                                    },
                                    onOpenTutorial = {
                                        navController.navigate("tutorial")
                                    }
                                )
                                // Record start time when training composable enters
                                LaunchedEffect(Unit) { trainingStartMs = System.currentTimeMillis() }
                            }
                            composable("training/custom") {
                                val customRoutine = remember { DrillCatalog.activeCustomRoutine }
                                val customPlanDay = remember { DrillCatalog.activeCustomPlanDay }
                                amba.dojo.pulse.vision.TrainingScreen(
                                    customRoutine = customRoutine,
                                    onFinishTraining = { telemetry ->
                                        val durationSecs = ((System.currentTimeMillis() - trainingStartMs) / 1000).toInt()
                                        TrainingRepository.save(telemetry, durationSecs)
                                        if (telemetry.totalStrikes > 0 && customPlanDay != null) {
                                            TrainingRepository.markCustomPlanDayCompleted(
                                                customPlanDay.first,
                                                customPlanDay.second
                                            )
                                        }
                                        DrillCatalog.activeCustomPlanDay = null
                                        navController.popBackStack()
                                    },
                                    onNavigateBack = {
                                        DrillCatalog.activeCustomPlanDay = null
                                        navController.popBackStack()
                                    },
                                    onOpenTutorial = {
                                        navController.navigate("tutorial")
                                    }
                                )
                                LaunchedEffect(Unit) { trainingStartMs = System.currentTimeMillis() }
                            }
                            composable(
                                route = "training/{routineIndex}",
                                arguments = listOf(navArgument("routineIndex") { type = NavType.IntType })
                            ) { entry ->
                                val routineIndex = entry.arguments?.getInt("routineIndex")
                                amba.dojo.pulse.vision.TrainingScreen(
                                    initialRoutineIndex = routineIndex,
                                    onFinishTraining = { telemetry ->
                                        val durationSecs = ((System.currentTimeMillis() - trainingStartMs) / 1000).toInt()
                                        TrainingRepository.save(telemetry, durationSecs)
                                        navController.popBackStack()
                                    },
                                    onNavigateBack = {
                                        navController.popBackStack()
                                    },
                                    onOpenTutorial = {
                                        navController.navigate("tutorial")
                                    }
                                )
                                LaunchedEffect(Unit) { trainingStartMs = System.currentTimeMillis() }
                            }
                            composable("tutorial") {
                                BoxingTutorialScreen(
                                    onNavigateBack = {
                                        navController.popBackStack()
                                    },
                                    onStartDrill = {
                                        navController.navigate("training") {
                                            popUpTo("tutorial") { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable("cart") {
                                CartScreen(
                                    onNavigateBack = { navController.popBackStack() },
                                    onCheckout = { navController.navigate("checkout") }
                                )
                            }

                            composable("checkout") {
                                CheckoutScreen(
                                    onNavigateBack = { navController.popBackStack() }, // Cancel -> balik ke CartScreen
                                    onProceedToPayment = { totalAmount ->
                                        navController.navigate("qris_payment/$totalAmount")
                                    }
                                )
                            }
                            composable(
                                route = "qris_payment/{totalAmount}",
                                arguments = listOf(navArgument("totalAmount") { type = NavType.IntType })
                            ) { backStackEntry ->
                                val totalAmount = backStackEntry.arguments?.getInt("totalAmount") ?: 780_000
                                QrisPaymentScreen(
                                    totalAmount = totalAmount,
                                    onNavigateBack = { navController.popBackStack() }, // Cancel -> balik ke CheckoutScreen
                                    onPaymentSuccess = {
                                        navController.navigate("dashboard") {
                                            popUpTo("dashboard") { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}