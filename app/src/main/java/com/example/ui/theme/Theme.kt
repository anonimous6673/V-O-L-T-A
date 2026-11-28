package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SkillUpDarkColorScheme = darkColorScheme(
    primary = NeonPurple,
    onPrimary = PureWhite,
    primaryContainer = NeonPurpleDark,
    onPrimaryContainer = PureWhite,
    secondary = ElectricCyan,
    onSecondary = DeepBlack,
    secondaryContainer = GraphiteHighlight,
    onSecondaryContainer = ElectricCyan,
    tertiary = NeonPink,
    onTertiary = PureWhite,
    tertiaryContainer = GraphiteElevated,
    onTertiaryContainer = NeonPinkSoft,
    background = DeepBlack,
    onBackground = PureWhite,
    surface = Graphite,
    onSurface = PureWhite,
    surfaceVariant = GraphiteElevated,
    onSurfaceVariant = SecondaryGray,
    surfaceContainerLowest = DeepBlack,
    surfaceContainerLow = Graphite,
    surfaceContainer = Graphite,
    surfaceContainerHigh = GraphiteElevated,
    surfaceContainerHighest = GraphiteHighlight,
    outline = SubtleBorder,
    outlineVariant = SubtleBorder,
    error = ErrorRose,
    onError = PureWhite,
)

val SkillUpShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SkillUpTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SkillUpDarkColorScheme,
        typography = SkillUpTypography,
        shapes = SkillUpShapes,
        content = content
    )
}
