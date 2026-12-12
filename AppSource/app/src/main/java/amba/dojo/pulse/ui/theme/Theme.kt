package amba.dojo.pulse.ui.theme

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

enum class AppTheme(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    DojoPulse(
        id = "dojopulse",
        displayName = "DojoPulse",
        subtitle = "Dark cyber-dojo HUD with cyan accents"
    ),
    MaterialUI(
        id = "materialui",
        displayName = "Simple UI",
        subtitle = "Simple Design 3 adaptive light & dark"
    );

    companion object {
        fun fromId(id: String?): AppTheme =
            entries.firstOrNull { it.id == id } ?: DojoPulse
    }
}

object ThemeManager {
    private const val PREFS_NAME = "dojopulse_theme_prefs"
    private const val KEY_THEME = "selected_theme"

    var currentTheme by mutableStateOf(AppTheme.DojoPulse)
        private set

    var activePalette by mutableStateOf(DojoPulsePalette)
        internal set

    var isDarkActive by mutableStateOf(true)
        internal set

    val isMaterialUI: Boolean
        get() = currentTheme == AppTheme.MaterialUI

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        currentTheme = AppTheme.fromId(prefs.getString(KEY_THEME, AppTheme.DojoPulse.id))
    }

    fun setTheme(context: Context, theme: AppTheme) {
        currentTheme = theme
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, theme.id)
            .apply()
    }
}

private const val THEME_ANIM_DURATION_MS = 380

@Composable
private fun animateThemeColor(target: Color, label: String): Color {
    val color by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = THEME_ANIM_DURATION_MS, easing = FastOutSlowInEasing),
        label = label
    )
    return color
}

@Composable
private fun animatePalette(target: DojoPalette): DojoPalette {
    return DojoPalette(
        bg = animateThemeColor(target.bg, "bg"),
        surface = animateThemeColor(target.surface, "surface"),
        surfaceAlt = animateThemeColor(target.surfaceAlt, "surfaceAlt"),
        border = animateThemeColor(target.border, "border"),
        cyan = animateThemeColor(target.cyan, "cyan"),
        cyanSoft = animateThemeColor(target.cyanSoft, "cyanSoft"),
        cyanDeep = animateThemeColor(target.cyanDeep, "cyanDeep"),
        magenta = animateThemeColor(target.magenta, "magenta"),
        magentaDeep = animateThemeColor(target.magentaDeep, "magentaDeep"),
        text = animateThemeColor(target.text, "text"),
        secondaryText = animateThemeColor(target.secondaryText, "secondaryText"),
        muted = animateThemeColor(target.muted, "muted"),
        dim = animateThemeColor(target.dim, "dim"),
        amber = animateThemeColor(target.amber, "amber"),
        emerald = animateThemeColor(target.emerald, "emerald"),
        sky = animateThemeColor(target.sky, "sky"),
        deepBg = animateThemeColor(target.deepBg, "deepBg"),
        softBorder = animateThemeColor(target.softBorder, "softBorder"),
        divider = animateThemeColor(target.divider, "divider"),
        iconBg = animateThemeColor(target.iconBg, "iconBg"),
        iconBorder = animateThemeColor(target.iconBorder, "iconBorder"),
        onPrimary = animateThemeColor(target.onPrimary, "onPrimary")
    )
}

private fun buildColorScheme(palette: DojoPalette, isDark: Boolean): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = palette.cyan,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.cyanDeep,
            onPrimaryContainer = palette.cyanSoft,
            secondary = palette.cyanSoft,
            onSecondary = palette.onPrimary,
            tertiary = palette.amber,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceAlt,
            onSurfaceVariant = palette.muted,
            outline = palette.border,
            error = palette.magenta,
            onError = Color.White,
            errorContainer = palette.magentaDeep
        )
    } else {
        lightColorScheme(
            primary = palette.cyan,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.cyanDeep,
            onPrimaryContainer = palette.cyanSoft,
            secondary = palette.cyanSoft,
            onSecondary = palette.onPrimary,
            tertiary = palette.amber,
            background = palette.bg,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceAlt,
            onSurfaceVariant = palette.muted,
            outline = palette.dim,
            outlineVariant = palette.border,
            error = palette.magenta,
            onError = Color.White,
            errorContainer = palette.magentaDeep
        )
    }
}

@Composable
fun DojoPulseTheme(
    appTheme: AppTheme = ThemeManager.currentTheme,
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val effectiveDark = when (appTheme) {
        AppTheme.DojoPulse -> true
        AppTheme.MaterialUI -> darkTheme
    }

    val targetPalette = when (appTheme) {
        AppTheme.DojoPulse -> DojoPulsePalette
        AppTheme.MaterialUI -> if (darkTheme) MaterialUIDarkPalette else MaterialUILightPalette
    }

    val animatedPalette = animatePalette(targetPalette)

    SideEffect {
        ThemeManager.activePalette = animatedPalette
        ThemeManager.isDarkActive = effectiveDark
    }

    val colorScheme = buildColorScheme(animatedPalette, effectiveDark)

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
