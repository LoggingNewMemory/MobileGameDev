package amba.dojo.pulse.training

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import amba.dojo.pulse.ui.theme.Dojo
import amba.dojo.pulse.ui.theme.DojoCard
import amba.dojo.pulse.ui.theme.DojoChip
import amba.dojo.pulse.ui.theme.MonoLabel
import amba.dojo.pulse.vision.ExerciseStep

/** Reusable search input bar for filtering training drills and programs. */
@Composable
fun TrainingSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search Jab, Uppercut, Hook..."
) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Dojo.Surface)
            .border(1.dp, if (isFocused) Dojo.CyanSoft else Dojo.Border, shape)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = Dojo.Muted,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(8.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TextStyle(color = Dojo.Text, fontSize = 12.sp, fontFamily = Dojo.Mono),
            cursorBrush = SolidColor(Dojo.Red),
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { isFocused = it.isFocused },
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty() && !isFocused) {
                        MonoLabel(placeholder, size = 11)
                    }
                    innerTextField()
                }
            }
        )
        if (query.isNotEmpty()) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Clear search",
                tint = Dojo.Muted,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onQueryChange("") }
            )
        }
    }
}

/** Clean, badge-free card representing a top-level training category (e.g., Jab Training). */
@Composable
fun DrillCategoryCard(
    category: DrillCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val modeSummary = category.variants.joinToString(" • ") { it.label }

    DojoCard(modifier = modifier, onClick = onClick, padding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                MonoLabel(category.group.uppercase(), size = 9, color = Dojo.CyanSoft, bold = true)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = category.title,
                    color = Dojo.Text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(3.dp))
                MonoLabel(modeSummary, size = 9, color = Dojo.Muted)
            }
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Dojo.CyanDeep)
                    .border(1.dp, Dojo.CyanSoft.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Configure ${category.title}",
                    tint = Dojo.CyanSoft,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/** Reusable rep-count picker combining quick preset chips and a +/- stepper. */
@Composable
fun RepCountSelector(
    reps: Int,
    presets: List<Int>,
    onRepsChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    minReps: Int = 5,
    maxReps: Int = 150,
    step: Int = 5
) {
    DojoCard(modifier = modifier, padding = 14.dp) {
        MonoLabel("TARGET REPS", size = 9, color = Dojo.CyanSoft, bold = true)
        Spacer(Modifier.height(10.dp))

        val stepperShape = RoundedCornerShape(10.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(stepperShape)
                .background(Dojo.SurfaceAlt)
                .border(1.dp, Dojo.Border, stepperShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepperCircleButton(
                icon = Icons.Default.Remove,
                contentDescription = "Decrease reps",
                enabled = reps > minReps,
                onClick = { onRepsChange((reps - step).coerceAtLeast(minReps)) }
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$reps",
                    color = Dojo.Text,
                    fontFamily = Dojo.Mono,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                MonoLabel("TOTAL PUNCHES", size = 9, color = Dojo.Muted)
            }
            StepperCircleButton(
                icon = Icons.Default.Add,
                contentDescription = "Increase reps",
                enabled = reps < maxReps,
                onClick = { onRepsChange((reps + step).coerceAtMost(maxReps)) }
            )
        }

        Spacer(Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presets) { preset ->
                DojoChip(
                    text = "$preset reps",
                    selected = reps == preset,
                    onClick = { onRepsChange(preset) }
                )
            }
        }
    }
}

/** Reusable circular +/- button matching DojoPulse & MaterialUI tokens. */
@Composable
fun StepperCircleButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(34.dp)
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
            modifier = Modifier.size(18.dp)
        )
    }
}

/** Reusable row showing a single step inside a drill preview list. */
@Composable
fun RoutineStepPreviewRow(
    index: Int,
    step: ExerciseStep,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) Dojo.CyanDeep else Dojo.Surface)
            .border(1.dp, if (selected) Dojo.CyanSoft.copy(alpha = 0.7f) else Dojo.Border, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(if (selected) Dojo.Cyan else Dojo.SurfaceAlt),
            contentAlignment = Alignment.Center
        ) {
            MonoLabel(
                "$index",
                size = 10,
                color = if (selected) Dojo.OnPrimary else Dojo.CyanSoft,
                bold = true
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = step.title,
                color = Dojo.Text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            MonoLabel(
                step.instruction,
                size = 9,
                color = if (selected) Dojo.SecondaryText else Dojo.Muted
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${step.targetCount}",
                color = Dojo.CyanSoft,
                fontFamily = Dojo.Mono,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            if (selected) {
                MonoLabel("DEMO", size = 8, color = Dojo.CyanSoft, bold = true)
            }
        }
    }
}
