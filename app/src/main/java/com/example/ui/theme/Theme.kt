package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = OnAmberGold,
    primaryContainer = AmberGoldContainer,
    onPrimaryContainer = AmberGoldBright,
    secondary = CyanPulse,
    onSecondary = InkObsidian,
    secondaryContainer = CyanPulseContainer,
    onSecondaryContainer = CyanPulse,
    tertiary = EmeraldSafe,
    onTertiary = InkObsidian,
    tertiaryContainer = EmeraldSafeContainer,
    onTertiaryContainer = EmeraldSafe,
    error = CrimsonAdult,
    onError = TextPrimary,
    errorContainer = CrimsonAdultContainer,
    onErrorContainer = CrimsonAdult,
    background = InkObsidian,
    onBackground = TextPrimary,
    surface = InkSurface,
    onSurface = TextPrimary,
    surfaceVariant = InkSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = InkObsidian,
    surfaceContainerLow = InkSurface,
    surfaceContainer = InkSurfaceElevated,
    surfaceContainerHigh = InkSurfaceHighest,
    surfaceContainerHighest = InkBorder,
    outline = InkBorderStrong,
    outlineVariant = InkBorder
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ComicStudioTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = StudioDarkColorScheme,
        typography = AppTypography,
        shapes = StudioShapes,
        content = content
    )
}
