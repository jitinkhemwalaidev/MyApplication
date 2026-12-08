package com.example.myapplication.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/*
 * Single source of design tokens for the app.
 *
 * PLACEHOLDER VALUES: the Stitch design for SCRUM-1 could not be fetched, so these colors and
 * dimensions are a hand-picked dark Material 3 palette. Swap them here once the Stitch design is
 * available; every screen reads them via MaterialTheme / these objects.
 * TODO(SCRUM-1): replace with the Stitch design tokens.
 *
 * Contrast (WCAG 2.x, verified in DesignTokensContrastTest):
 *  - OnSurface / Background ............ 15.6:1
 *  - OnSurfaceVariant (placeholder) / Background 9.2:1
 *  - Primary (links) / Background ...... 9.4:1
 *  - OnPrimary / Primary (Log in) ...... 8.4:1
 *  - DisabledContent / DisabledContainer 6.9:1 (disabled Log in button)
 *  - Outline (field borders) / Background 6.1:1 (>= 3:1 for UI components)
 *  - Error / Background ................ 11.1:1
 */
object ColorTokens {
    val Background = Color(0xFF0E1116)
    val Surface = Background
    val SurfaceContainer = Color(0xFF181C23)
    val SurfaceContainerHigh = Color(0xFF20252E)
    val OnSurface = Color(0xFFE7E9EE)
    val OnSurfaceVariant = Color(0xFFAEB5C2)
    val Outline = Color(0xFF8A93A3)
    val OutlineVariant = Color(0xFF3A414D)

    val Primary = Color(0xFF8DB8FF)
    val OnPrimary = Color(0xFF0A1D3A)
    val PrimaryContainer = Color(0xFF1E3358)
    val OnPrimaryContainer = Color(0xFFD8E5FF)

    val Error = Color(0xFFFFB4AB)
    val OnError = Color(0xFF690005)
    val ErrorContainer = Color(0xFF5C1A1A)
    val OnErrorContainer = Color(0xFFFFDAD6)

    /** Disabled button colors: kept opaque and AA-compliant instead of M3's 38% alpha default. */
    val DisabledContainer = Color(0xFF2A303A)
    val DisabledContent = Color(0xFFB4BBC7)
}

/** Spacing / sizing tokens (placeholders until the Stitch design is available). */
object DimenTokens {
    val ScreenHorizontalPadding = 24.dp
    val ScreenVerticalPadding = 24.dp
    val ContentMaxWidth = 480.dp
    val SpacingXs = 4.dp
    val SpacingS = 8.dp
    val SpacingM = 16.dp
    val SpacingL = 24.dp
    val SpacingXl = 32.dp
    val MinTouchTarget = 48.dp
    val ButtonHeight = 52.dp
    val HeaderIconContainer = 64.dp
    val HeaderIcon = 32.dp
    val InlineIcon = 18.dp
    val CornerRadius = 12.dp
}
