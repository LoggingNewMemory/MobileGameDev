package amba.dojo.pulse.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import amba.dojo.pulse.TrainingRepository
import amba.dojo.pulse.training.StepperCircleButton
import amba.dojo.pulse.ui.theme.Dojo
import amba.dojo.pulse.ui.theme.DojoChip
import amba.dojo.pulse.ui.theme.MonoLabel

private val TARGET_PUNCH_PRESETS = listOf(100, 250, 500, 1_000, 2_500, 5_000, 10_000)

/** Dialog on the Profile screen to customize the user's daily target punches. */
@Composable
fun TargetPunchesDialog(
    currentGoal: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit
) {
    val minGoal = TrainingRepository.MIN_DAILY_GOAL_PUNCHES
    val maxGoal = TrainingRepository.MAX_DAILY_GOAL_PUNCHES

    var inputText by remember(currentGoal) { mutableStateOf(currentGoal.toString()) }
    val parsedValue = inputText.toIntOrNull()
    val isValid = parsedValue != null && parsedValue in minGoal..maxGoal
    val stepSize = when {
        (parsedValue ?: currentGoal) >= 2_000 -> 500
        (parsedValue ?: currentGoal) >= 500 -> 100
        else -> 50
    }

    Dialog(onDismissRequest = onDismiss) {
        val cardShape = RoundedCornerShape(16.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(Dojo.Surface)
                .border(1.dp, Dojo.Border, cardShape)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                MonoLabel("DAILY TRAINING GOAL", size = 9, color = Dojo.CyanSoft, bold = true)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Target Punches",
                    color = Dojo.Text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                MonoLabel(
                    "Set how many punches you aim to throw each day ($minGoal–${"%,d".format(maxGoal)}).",
                    size = 9,
                    color = Dojo.Muted
                )
            }

            // Input + Stepper row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StepperCircleButton(
                    icon = Icons.Default.Remove,
                    contentDescription = "Decrease target punches",
                    enabled = (parsedValue ?: currentGoal) > minGoal,
                    onClick = {
                        val base = parsedValue ?: currentGoal
                        inputText = (base - stepSize).coerceAtLeast(minGoal).toString()
                    }
                )
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(6)
                        inputText = digits
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Punches / day", fontSize = 11.sp) },
                    isError = !isValid,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Dojo.CyanSoft,
                        unfocusedBorderColor = Dojo.Border,
                        focusedTextColor = Dojo.Text,
                        unfocusedTextColor = Dojo.Text,
                        focusedLabelColor = Dojo.CyanSoft,
                        unfocusedLabelColor = Dojo.Muted
                    ),
                    modifier = Modifier.weight(1f)
                )
                StepperCircleButton(
                    icon = Icons.Default.Add,
                    contentDescription = "Increase target punches",
                    enabled = (parsedValue ?: currentGoal) < maxGoal,
                    onClick = {
                        val base = parsedValue ?: currentGoal
                        inputText = (base + stepSize).coerceAtMost(maxGoal).toString()
                    }
                )
            }

            if (!isValid) {
                MonoLabel(
                    "Enter a number between $minGoal and ${"%,d".format(maxGoal)}.",
                    size = 9,
                    color = Dojo.Magenta
                )
            }

            // Quick presets
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MonoLabel("QUICK PRESETS", size = 9, color = Dojo.Muted, bold = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TARGET_PUNCH_PRESETS) { preset ->
                        DojoChip(
                            text = "%,d".format(preset),
                            selected = parsedValue == preset,
                            onClick = { inputText = preset.toString() }
                        )
                    }
                }
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Cancel", color = Dojo.Muted, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { parsedValue?.let(onSave) },
                    enabled = isValid,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Dojo.Red,
                        contentColor = Dojo.OnPrimary
                    )
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
