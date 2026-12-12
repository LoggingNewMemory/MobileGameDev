package amba.dojo.pulse.training

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import amba.dojo.pulse.tutorial.PunchMotionEngine
import amba.dojo.pulse.tutorial.PunchMotionStage
import amba.dojo.pulse.ui.theme.Dojo
import amba.dojo.pulse.ui.theme.DojoCard
import amba.dojo.pulse.ui.theme.DojoChip
import amba.dojo.pulse.ui.theme.IconBadge
import amba.dojo.pulse.ui.theme.MonoLabel
import amba.dojo.pulse.vision.TrainingExerciseRoutine

/**
 * Configuration menu for a chosen [DrillCategory]:
 * lets the user pick a focus mode, choose how many reps to do, preview the steps, and start.
 */
@Composable
fun DrillSetupScreen(
    categoryId: String,
    onNavigateBack: () -> Unit = {},
    onStartDrill: (TrainingExerciseRoutine) -> Unit = {}
) {
    val category = remember(categoryId) { DrillCatalog.findById(categoryId) }
    var selectedVariantIndex by remember(categoryId) { mutableIntStateOf(0) }
    var targetReps by remember(categoryId) { mutableIntStateOf(category.defaultReps) }

    val selectedVariant = category.variants[selectedVariantIndex.coerceIn(0, category.variants.lastIndex)]
    val previewRoutine = remember(category, selectedVariant, targetReps) {
        DrillCatalog.buildRoutine(category, selectedVariant, targetReps)
    }
    var previewStepIndex by remember(categoryId, selectedVariantIndex) { mutableIntStateOf(0) }
    val activePreviewStep = previewRoutine.steps[previewStepIndex.coerceIn(0, previewRoutine.steps.lastIndex)]
    val previewPunches = remember(activePreviewStep.id) {
        PunchMotionEngine.resolvePreviewPunches(activePreviewStep)
    }

    Scaffold(containerColor = Dojo.Bg) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top bar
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
                    text = category.title,
                    color = Dojo.Text,
                    fontSize = 16.sp,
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
                // Overview
                DojoCard(padding = 14.dp) {
                    MonoLabel(category.group.uppercase(), size = 9, color = Dojo.CyanSoft, bold = true)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = category.title,
                        color = Dojo.Text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    MonoLabel(category.summary, size = 10, color = Dojo.SecondaryText)
                }

                // Animated Technique Preview for the selected drill / step
                DojoCard(padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonoLabel("FORM DEMO • ${activePreviewStep.targetPunchName.uppercase()}", size = 9, color = Dojo.CyanSoft, bold = true)
                        if (previewRoutine.steps.size > 1) {
                            MonoLabel("Tap a set below", size = 9, color = Dojo.Muted)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    PunchMotionStage(
                        punches = previewPunches,
                        height = 172.dp,
                        compact = true,
                        showControls = true
                    )
                    Spacer(Modifier.height(8.dp))
                    MonoLabel(activePreviewStep.instruction, size = 9, color = Dojo.SecondaryText)
                }

                // Focus / Mode selector (when multiple variants exist)
                if (category.variants.size > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MonoLabel("TRAINING MODE", size = 10, color = Dojo.CyanSoft, bold = true)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(category.variants.indices.toList()) { idx ->
                                val variant = category.variants[idx]
                                DojoChip(
                                    text = variant.label,
                                    selected = idx == selectedVariantIndex,
                                    onClick = { selectedVariantIndex = idx }
                                )
                            }
                        }
                        MonoLabel(selectedVariant.description, size = 9, color = Dojo.Muted)
                    }
                }

                // Rep count picker
                RepCountSelector(
                    reps = targetReps,
                    presets = category.repPresets,
                    onRepsChange = { targetReps = it }
                )

                // Step sequence preview
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MonoLabel(
                        text = "SESSION BREAKDOWN (${previewRoutine.steps.size} ${if (previewRoutine.steps.size == 1) "SET" else "SETS"})",
                        size = 10,
                        color = Dojo.Muted,
                        bold = true
                    )
                    previewRoutine.steps.forEachIndexed { index, step ->
                        RoutineStepPreviewRow(
                            index = index + 1,
                            step = step,
                            selected = previewRoutine.steps.size > 1 && index == previewStepIndex,
                            onClick = if (previewRoutine.steps.size > 1) {
                                { previewStepIndex = index }
                            } else null
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
            }

            // Start button
            Button(
                onClick = { onStartDrill(previewRoutine) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Dojo.Red,
                    contentColor = Dojo.OnPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = Dojo.OnPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "START (${previewRoutine.targetReps} REPS)",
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
