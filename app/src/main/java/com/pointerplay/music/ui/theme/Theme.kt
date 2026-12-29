package com.pointerplay.music.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val MidnightDarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = MidnightBackground,
    primaryContainer = ElectricCyanContainer,
    onPrimaryContainer = ElectricCyanGlow,
    secondary = ElectricCyanDim,
    onSecondary = MidnightBackground,
    secondaryContainer = MidnightSurfaceElevated,
    onSecondaryContainer = CrispWhite,
    tertiary = ElectricCyanGlow,
    onTertiary = MidnightBackground,
    background = MidnightBackground,
    onBackground = CrispWhite,
    surface = MidnightSurface,
    onSurface = CrispWhite,
    surfaceVariant = MidnightSurfaceElevated,
    onSurfaceVariant = SlateMuted,
    outline = MidnightSurfaceBorder,
    outlineVariant = MidnightSurfaceBorder,
    error = ErrorCoral,
    onError = MidnightBackground,
    errorContainer = ErrorContainer,
    onErrorContainer = CrispWhite,
    surfaceContainerLowest = MidnightBackground,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = MidnightSurface,
    surfaceContainerHigh = MidnightSurfaceElevated,
    surfaceContainerHighest = MidnightSurfaceBorder
)

@Composable
fun PointerPlayTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MidnightDarkColorScheme,
        typography = PointerPlayTypography,
        content = content
    )
}
