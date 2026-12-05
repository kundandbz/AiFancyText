package com.example.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

object ThemePreferences {
    private const val PREFS_NAME = "studio_theme_prefs"
    private const val KEY_THEME_MODE = "theme_mode"

    fun load(context: Context): ThemeMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name)
        return ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.DARK
    }

    fun save(context: Context, mode: ThemeMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()
    }
}

private val StudioDarkColorScheme = darkColorScheme(
    primary = NeonViolet,
    onPrimary = ChalkText,
    primaryContainer = DeepVioletContainer,
    onPrimaryContainer = OnDeepViolet,
    secondary = ElectricCyan,
    onSecondary = ObsidianCanvas,
    secondaryContainer = DeepCyanContainer,
    onSecondaryContainer = OnDeepCyan,
    tertiary = SoftMagenta,
    onTertiary = ChalkText,
    tertiaryContainer = DeepMagentaContainer,
    onTertiaryContainer = OnDeepMagenta,
    background = ObsidianCanvas,
    onBackground = ChalkText,
    surface = StudioSurface,
    onSurface = ChalkText,
    surfaceVariant = StudioSurfaceElevated,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceElevated,
    surfaceContainerHigh = StudioSurfaceHighest,
    surfaceContainerHighest = StudioSurfaceHighest,
    outline = StudioOutline,
    outlineVariant = StudioOutlineSubtle,
    error = CrimsonDanger,
    onError = ChalkText,
    errorContainer = DeepDangerContainer,
    onErrorContainer = OnDangerContainer
)

private val StudioLightColorScheme = lightColorScheme(
    primary = LightPrimaryViolet,
    onPrimary = Color.White,
    primaryContainer = LightVioletContainer,
    onPrimaryContainer = OnLightVioletContainer,
    secondary = LightAccentCyan,
    onSecondary = Color.White,
    secondaryContainer = LightCyanContainer,
    onSecondaryContainer = OnLightCyanContainer,
    tertiary = LightAccentMagenta,
    onTertiary = Color.White,
    tertiaryContainer = LightMagentaContainer,
    onTertiaryContainer = OnLightMagentaContainer,
    background = PearlCanvas,
    onBackground = LightInkText,
    surface = LightStudioSurface,
    onSurface = LightInkText,
    surfaceVariant = LightStudioElevated,
    onSurfaceVariant = LightMutedSlate,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = PearlCanvas,
    surfaceContainer = LightStudioElevated,
    surfaceContainerHigh = LightStudioHighest,
    surfaceContainerHighest = LightStudioHighest,
    outline = LightStudioOutline,
    outlineVariant = LightStudioOutlineSubtle,
    error = LightCrimsonDanger,
    onError = Color.White,
    errorContainer = LightDangerContainer,
    onErrorContainer = OnLightDangerContainer
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun isDarkThemeForMode(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun AiFancyTextTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = StudioShapes,
        content = content
    )
}
