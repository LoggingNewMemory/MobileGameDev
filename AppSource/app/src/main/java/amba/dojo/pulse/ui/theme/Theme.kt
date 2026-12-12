package amba.dojo.pulse.ui.theme

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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
        displayName = "MaterialUI",
        subtitle = "Clean Material Design 3 light surfaces"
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

private val DojoColorScheme = darkColorScheme(
    primary = Color(0xFF00B8D4),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF0A2A3B),
    onPrimaryContainer = Color(0xFF22D3EE),
    secondary = Color(0xFF22D3EE),
    onSecondary = Color(0xFF060A12),
    tertiary = Color(0xFFFFB74D),
    background = Color(0xFF060A12),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0D1524),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF131E33),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF1D2D4A),
    error = Color(0xFFE11D48),
    onError = Color.White
)

private val MaterialUIColorScheme = lightColorScheme(
    primary = Color(0xFF1A73E8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E3FD),
    onPrimaryContainer = Color(0xFF041E49),
    secondary = Color(0xFF1557B0),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8F0FE),
    onSecondaryContainer = Color(0xFF041E49),
    tertiary = Color(0xFFE37400),
    onTertiary = Color.White,
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF1F1F1F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1F1F1F),
    surfaceVariant = Color(0xFFEEF2F8),
    onSurfaceVariant = Color(0xFF5F6368),
    outline = Color(0xFF747775),
    outlineVariant = Color(0xFFDDE3EC),
    error = Color(0xFFD93025),
    onError = Color.White,
    errorContainer = Color(0xFFFCE8E6),
    onErrorContainer = Color(0xFF410E0B)
)

@Composable
fun DojoPulseTheme(
    appTheme: AppTheme = ThemeManager.currentTheme,
    darkTheme: Boolean = appTheme == AppTheme.DojoPulse,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when (appTheme) {
        AppTheme.DojoPulse -> DojoColorScheme
        AppTheme.MaterialUI -> MaterialUIColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
