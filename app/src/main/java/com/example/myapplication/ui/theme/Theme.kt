package com.example.myapplication.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Violet600,
    onPrimary = Color.White,
    secondary = Violet200,
    onSecondary = Ink900,
    tertiary = Pink80,
    background = Ink900,
    onBackground = TextPrimary,
    surface = Ink900,
    onSurface = TextPrimary,
    surfaceVariant = Ink700,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = Ink800,
    surfaceContainerHigh = Ink650,
    surfaceContainerHighest = Ink700,
    outline = TextMuted,
    outlineVariant = Ink600,
    error = ErrorRed,
    errorContainer = ErrorContainer,
    onErrorContainer = TextPrimary,
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

/** Brand colors that have no Material 3 color-scheme slot. */
@Immutable
data class ExtendedColors(
    val accent: Color,
    val label: Color,
    val muted: Color,
    val placeholder: Color,
    val fieldIcon: Color,
    val disabledContainer: Color,
    val disabledContent: Color,
    val glow: Color,
    val logoGlow: Color,
)

private val DarkExtendedColors = ExtendedColors(
    accent = Violet200,
    label = TextLabel,
    muted = TextMuted,
    placeholder = TextPlaceholder,
    fieldIcon = TextMuted,
    disabledContainer = Ink750,
    disabledContent = TextDisabled,
    glow = IndigoGlow,
    logoGlow = VioletGlow,
)

private val LightExtendedColors = ExtendedColors(
    accent = Purple40,
    label = Color(0xFF1C1B1F),
    muted = Color(0xFF5F6068),
    placeholder = Color(0xFF5F6068),
    fieldIcon = Color(0xFF5F6068),
    disabledContainer = Color(0xFFE3E3E8),
    disabledContent = Color(0xFF55565E),
    glow = Color(0xFFEDEBFF),
    logoGlow = Purple40,
)

val LocalExtendedColors = staticCompositionLocalOf { DarkExtendedColors }

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Brand colors are used by default; dynamic color would override the designed palette.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(
        LocalExtendedColors provides if (darkTheme) DarkExtendedColors else LightExtendedColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

/** Convenience accessor: `MaterialTheme.extendedColors.accent`. */
val MaterialTheme.extendedColors: ExtendedColors
    @Composable get() = LocalExtendedColors.current
