package amba.dojo.pulse.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import amba.dojo.pulse.MainActivity

data class DojoPalette(
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val border: Color,
    val cyan: Color,
    val cyanSoft: Color,
    val cyanDeep: Color,
    val magenta: Color,
    val magentaDeep: Color,
    val text: Color,
    val secondaryText: Color,
    val muted: Color,
    val dim: Color,
    val amber: Color,
    val emerald: Color,
    val sky: Color,
    val deepBg: Color,
    val softBorder: Color,
    val divider: Color,
    val iconBg: Color,
    val iconBorder: Color,
    val onPrimary: Color
)

private val DojoPulsePalette = DojoPalette(
    bg = Color(0xFF060A12),
    surface = Color(0xFF0D1524),
    surfaceAlt = Color(0xFF131E33),
    border = Color(0xFF1D2D4A),
    cyan = Color(0xFF00B8D4),
    cyanSoft = Color(0xFF22D3EE),
    cyanDeep = Color(0xFF0A2A3B),
    magenta = Color(0xFFE11D48),
    magentaDeep = Color(0xFF2B1222),
    text = Color(0xFFF1F5F9),
    secondaryText = Color(0xFFCBD5E1),
    muted = Color(0xFF94A3B8),
    dim = Color(0xFF64748B),
    amber = Color(0xFFFFB74D),
    emerald = Color(0xFF34D399),
    sky = Color(0xFF38BDF8),
    deepBg = Color(0xFF080E1A),
    softBorder = Color(0xFF202028),
    divider = Color(0xFF1E1E28),
    iconBg = Color(0xFF171B26),
    iconBorder = Color(0xFF1F2D42),
    onPrimary = Color.White
)

private val MaterialUIPalette = DojoPalette(
    bg = Color(0xFFF7F9FC),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFEEF2F8),
    border = Color(0xFFDDE3EC),
    cyan = Color(0xFF1A73E8),
    cyanSoft = Color(0xFF1557B0),
    cyanDeep = Color(0xFFD3E3FD),
    magenta = Color(0xFFD93025),
    magentaDeep = Color(0xFFFCE8E6),
    text = Color(0xFF1F1F1F),
    secondaryText = Color(0xFF44474E),
    muted = Color(0xFF5F6368),
    dim = Color(0xFF747775),
    amber = Color(0xFFE37400),
    emerald = Color(0xFF1E8E3E),
    sky = Color(0xFF1A73E8),
    deepBg = Color(0xFFE8EDF5),
    softBorder = Color(0xFFDDE3EC),
    divider = Color(0xFFE2E7F0),
    iconBg = Color(0xFFE8F0FE),
    iconBorder = Color(0xFFD2E3FC),
    onPrimary = Color.White
)

/** Theme-aware design tokens for DojoPulse and MaterialUI themes. */
object Dojo {
    private val palette: DojoPalette
        get() = when (ThemeManager.currentTheme) {
            AppTheme.DojoPulse -> DojoPulsePalette
            AppTheme.MaterialUI -> MaterialUIPalette
        }

    val isMaterial: Boolean get() = ThemeManager.isMaterialUI

    val Bg: Color get() = palette.bg
    val Surface: Color get() = palette.surface
    val SurfaceAlt: Color get() = palette.surfaceAlt
    val Border: Color get() = palette.border
    val Cyan: Color get() = palette.cyan
    val CyanSoft: Color get() = palette.cyanSoft
    val CyanDeep: Color get() = palette.cyanDeep
    val Magenta: Color get() = palette.magenta
    val MagentaDeep: Color get() = palette.magentaDeep
    // Primary accent aliases (kept for compatibility across screens)
    val Red: Color get() = palette.cyan
    val RedSoft: Color get() = palette.cyanSoft
    val RedDeep: Color get() = palette.cyanDeep
    val Text: Color get() = palette.text
    val SecondaryText: Color get() = palette.secondaryText
    val Muted: Color get() = palette.muted
    val Dim: Color get() = palette.dim
    val Amber: Color get() = palette.amber
    val Emerald: Color get() = palette.emerald
    val Sky: Color get() = palette.sky
    val DeepBg: Color get() = palette.deepBg
    val SoftBorder: Color get() = palette.softBorder
    val Divider: Color get() = palette.divider
    val IconBg: Color get() = palette.iconBg
    val IconBorder: Color get() = palette.iconBorder
    val OnPrimary: Color get() = palette.onPrimary
    val Mono = GoogleSans
    val Sans = GoogleSans
}

/** Small uppercase monospaced caption used across the telemetry UI. */
@Composable
fun MonoLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Dojo.Muted,
    size: Int = 10,
    bold: Boolean = false
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontFamily = Dojo.Mono,
        fontSize = size.sp,
        letterSpacing = if (Dojo.isMaterial) 0.5.sp else 0.8.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
    )
}

@Composable
fun DojoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    if (Dojo.isMaterial) {
        val shape = RoundedCornerShape(16.dp)
        Surface(
            modifier = modifier.then(
                if (onClick != null) Modifier.clip(shape).clickable { onClick() } else Modifier
            ),
            shape = shape,
            color = Dojo.Surface,
            border = BorderStroke(1.dp, Dojo.Border),
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(padding), content = content)
        }
    } else {
        val shape = RoundedCornerShape(14.dp)
        val base = modifier
            .clip(shape)
            .background(Dojo.Surface)
            .border(BorderStroke(1.dp, Dojo.Border), shape)
        val clickable = if (onClick != null) base.clickable { onClick() } else base
        Column(modifier = clickable.padding(padding), content = content)
    }
}

@Composable
fun DojoChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    if (Dojo.isMaterial) {
        val shape = RoundedCornerShape(8.dp)
        Box(
            modifier = modifier
                .clip(shape)
                .background(if (selected) Dojo.CyanDeep else Dojo.Surface)
                .border(
                    BorderStroke(1.dp, if (selected) Dojo.Cyan.copy(alpha = 0.35f) else Dojo.Border),
                    shape
                )
                .clickable { onClick() }
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(
                text = text,
                color = if (selected) Dojo.CyanSoft else Dojo.Muted,
                fontFamily = Dojo.Sans,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    } else {
        val shape = RoundedCornerShape(50)
        Box(
            modifier = modifier
                .clip(shape)
                .background(if (selected) Dojo.Red else Dojo.Surface)
                .border(BorderStroke(1.dp, if (selected) Dojo.Red else Dojo.Border), shape)
                .clickable { onClick() }
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = text,
                color = if (selected) Color.White else Dojo.Text,
                fontFamily = Dojo.Mono,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
fun DojoTag(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Dojo.Red
) {
    val shape = RoundedCornerShape(if (Dojo.isMaterial) 6.dp else 4.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(color.copy(alpha = if (Dojo.isMaterial) 0.12f else 0.15f))
            .border(
                BorderStroke(1.dp, color.copy(alpha = if (Dojo.isMaterial) 0.25f else 0.5f)),
                shape
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontFamily = Dojo.Mono,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Dojo.Text
) {
    DojoCard(modifier = modifier, padding = 12.dp) {
        MonoLabel(label, size = 9)
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            color = valueColor,
            fontFamily = Dojo.Mono,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun IconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    onClick: () -> Unit = {}
) {
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Dojo.SurfaceAlt)
            .border(BorderStroke(1.dp, Dojo.Border), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Dojo.Text,
            modifier = Modifier.size(size * 0.5f)
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionText: String? = null,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {}
) {
    val resolvedAction = action ?: actionText
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = Dojo.Text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        if (resolvedAction != null) {
            Text(
                text = resolvedAction,
                color = Dojo.Red,
                fontFamily = Dojo.Mono,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onAction() }
            )
        }
    }
}

@Composable
fun DojoProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    color: Color = Dojo.Red,
    trackColor: Color = Dojo.SurfaceAlt
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(shape)
                .background(color)
        )
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp,
    stroke: Dp = 8.dp,
    color: Color = Dojo.Red,
    trackColor: Color = Dojo.SurfaceAlt,
    content: @Composable BoxScope.() -> Unit = {}
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = stroke.toPx()
            val arcSize = Size(size.toPx() - strokePx, size.toPx() - strokePx)
            val topLeft = Offset(strokePx / 2, strokePx / 2)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        content()
    }
}

private data class DojoNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun DojoBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = buildList {
        add(DojoNavItem("dashboard", "Home", Icons.Default.Home))
        add(DojoNavItem("latihan", "Training", Icons.Default.FitnessCenter))
        add(DojoNavItem("progres", "Progress", Icons.Default.BarChart))
        if (!MainActivity.hideFrontendOnlyUi) {
            add(DojoNavItem("market", "Market", Icons.Default.ShoppingCart))
        }
        add(DojoNavItem("profil", "Profile", Icons.Default.Person))
    }

    if (Dojo.isMaterial) {
        Column(modifier = modifier.fillMaxWidth()) {
            HorizontalDivider(color = Dojo.Border, thickness = 1.dp)
            NavigationBar(
                containerColor = Dojo.Surface,
                tonalElevation = 0.dp
            ) {
                items.forEach { item ->
                    val isSelected = currentRoute == item.route || (item.route == "progres" && currentRoute == "aktivitas")
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { onNavigate(item.route) },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        label = {
                            Text(
                                text = item.label,
                                fontFamily = Dojo.Sans,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Dojo.CyanSoft,
                            selectedTextColor = Dojo.Text,
                            indicatorColor = Dojo.CyanDeep,
                            unselectedIconColor = Dojo.Muted,
                            unselectedTextColor = Dojo.Muted
                        )
                    )
                }
            }
        }
        return
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xF20D1524),
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, Color(0xFF1D2D4A)),
            shadowElevation = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = currentRoute == item.route || (item.route == "progres" && currentRoute == "aktivitas")
                    val activeBg = if (isSelected) Dojo.CyanDeep else Color.Transparent
                    val activeBorder = if (isSelected) BorderStroke(1.dp, Dojo.CyanSoft.copy(alpha = 0.45f)) else null
                    val contentColor = if (isSelected) Dojo.CyanSoft else Dojo.Muted

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .then(if (activeBorder != null) Modifier.border(activeBorder, RoundedCornerShape(20.dp)) else Modifier)
                            .background(activeBg)
                            .clickable { onNavigate(item.route) }
                            .padding(vertical = 8.dp, horizontal = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = contentColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = item.label,
                                color = if (isSelected) Dojo.Text else contentColor,
                                fontFamily = Dojo.Sans,
                                fontSize = 10.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                letterSpacing = 0.2.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
