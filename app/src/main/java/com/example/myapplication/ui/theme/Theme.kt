package com.example.myapplication.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val AppDarkColorScheme = darkColorScheme(
    primary = ColorTokens.Primary,
    onPrimary = ColorTokens.OnPrimary,
    primaryContainer = ColorTokens.PrimaryContainer,
    onPrimaryContainer = ColorTokens.OnPrimaryContainer,
    secondary = ColorTokens.Primary,
    onSecondary = ColorTokens.OnPrimary,
    background = ColorTokens.Background,
    onBackground = ColorTokens.OnSurface,
    surface = ColorTokens.Surface,
    onSurface = ColorTokens.OnSurface,
    surfaceVariant = ColorTokens.SurfaceContainerHigh,
    onSurfaceVariant = ColorTokens.OnSurfaceVariant,
    surfaceContainer = ColorTokens.SurfaceContainer,
    surfaceContainerHigh = ColorTokens.SurfaceContainerHigh,
    outline = ColorTokens.Outline,
    outlineVariant = ColorTokens.OutlineVariant,
    error = ColorTokens.Error,
    onError = ColorTokens.OnError,
    errorContainer = ColorTokens.ErrorContainer,
    onErrorContainer = ColorTokens.OnErrorContainer,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(DimenTokens.CornerRadius),
    medium = RoundedCornerShape(DimenTokens.CornerRadius),
)

/**
 * App theme. The product design is dark-only, and dynamic color is intentionally not used so the
 * token palette (and its verified WCAG AA contrast) is always applied.
 */
@Composable
fun MyApplicationTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppDarkColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content,
    )
}
