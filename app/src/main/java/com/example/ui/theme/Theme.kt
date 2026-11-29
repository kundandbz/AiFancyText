package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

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

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AiFancyTextTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StudioDarkColorScheme,
        typography = AppTypography,
        shapes = StudioShapes,
        content = content
    )
}
