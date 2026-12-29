package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NeonDarkColorScheme = darkColorScheme(
    primary = NeonEmerald,
    onPrimary = VoidObsidian,
    primaryContainer = SlateSurfaceHigh,
    onPrimaryContainer = NeonEmerald,
    secondary = NeonCyan,
    onSecondary = VoidObsidian,
    secondaryContainer = SlateSurface,
    onSecondaryContainer = NeonCyan,
    tertiary = NeonMagenta,
    onTertiary = VoidObsidian,
    background = VoidObsidian,
    onBackground = InkPrimary,
    surface = SlateSurface,
    onSurface = InkPrimary,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = InkSecondary,
    outline = OutlineSubtle,
    outlineVariant = GridLineMajor,
    error = NeonCrimson,
    onError = VoidObsidian
)

private val NeonShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NeonSnakeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NeonDarkColorScheme,
        typography = NeonTypography,
        shapes = NeonShapes,
        content = content
    )
}
