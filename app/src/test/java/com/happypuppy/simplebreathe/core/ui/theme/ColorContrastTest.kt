package com.happypuppy.simplebreathe.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorContrastTest {

    private fun contrastRatio(a: Color, b: Color): Double {
        val l1 = a.luminance().toDouble()
        val l2 = b.luminance().toDouble()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    @Test
    fun `every exercise card color meets WCAG AA 4_5 contrast against white text`() {
        ExerciseColors.palette.forEach { swatch ->
            val ratio = contrastRatio(swatch.color, Color.White)
            assertTrue(
                "Swatch '${swatch.name}' contrast ratio $ratio is below WCAG AA 4.5:1",
                ratio >= 4.5,
            )
        }
    }

    @Test
    fun `light and dark theme text pairs meet WCAG AA 4_5 contrast`() {
        val pairs = listOf(
            "Light primary/onPrimary" to (LightColorScheme.primary to LightColorScheme.onPrimary),
            "Light surface/onSurface" to (LightColorScheme.surface to LightColorScheme.onSurface),
            "Light surface/onSurfaceVariant" to (LightColorScheme.surface to LightColorScheme.onSurfaceVariant),
            "Light primaryContainer/onPrimaryContainer" to (LightColorScheme.primaryContainer to LightColorScheme.onPrimaryContainer),
            "Dark primary/onPrimary" to (DarkColorScheme.primary to DarkColorScheme.onPrimary),
            "Dark surface/onSurface" to (DarkColorScheme.surface to DarkColorScheme.onSurface),
            "Dark surface/onSurfaceVariant" to (DarkColorScheme.surface to DarkColorScheme.onSurfaceVariant),
            "Dark primaryContainer/onPrimaryContainer" to (DarkColorScheme.primaryContainer to DarkColorScheme.onPrimaryContainer),
        )

        pairs.forEach { (label, pair) ->
            val ratio = contrastRatio(pair.first, pair.second)
            assertTrue("$label contrast ratio $ratio < 4.5:1", ratio >= 4.5)
        }
    }
}
