package com.example.myapplication.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/** Guards WCAG AA contrast for the placeholder tokens (and whatever replaces them). */
class DesignTokensContrastTest {

    private fun channel(c: Float): Double =
        if (c <= 0.04045f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun contrast(a: Color, b: Color): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun assertContrast(name: String, fg: Color, bg: Color, min: Double) {
        val ratio = contrast(fg, bg)
        assertTrue("$name contrast %.2f < $min".format(ratio), ratio >= min)
    }

    @Test
    fun `text colors meet AA (4_5 to 1)`() = with(ColorTokens) {
        assertContrast("body text", OnSurface, Background, 4.5)
        assertContrast("placeholder / subtitle", OnSurfaceVariant, Background, 4.5)
        assertContrast("links", Primary, Background, 4.5)
        assertContrast("Log in label", OnPrimary, Primary, 4.5)
        assertContrast("disabled Log in label", DisabledContent, DisabledContainer, 4.5)
        assertContrast("disabled outlined buttons", DisabledContent, Background, 4.5)
        assertContrast("field error", Error, Background, 4.5)
        assertContrast("error banner", OnErrorContainer, ErrorContainer, 4.5)
        assertContrast("info banner", OnSurface, SurfaceContainerHigh, 4.5)
        assertContrast("shield icon", Primary, PrimaryContainer, 4.5)
    }

    @Test
    fun `component boundaries meet 3 to 1`() = with(ColorTokens) {
        assertContrast("field/button outline", Outline, Background, 3.0)
    }
}
