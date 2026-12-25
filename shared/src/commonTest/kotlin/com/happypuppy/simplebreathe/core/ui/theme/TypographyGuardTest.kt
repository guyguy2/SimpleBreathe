package com.happypuppy.simplebreathe.core.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Fast JVM/KMP unit guards enforcing the HappyPuppyApps Typography Standard:
 * - Complete 15/15 M3 slot coverage with explicit FontFamily (no silent FontFamily.Default fallback)
 * - Unspecified colors so M3 LocalContentColor works across surfaces and themes
 * - Minimum 12.sp floor across all 15 slots (no 11.sp micro labels)
 * - Safe line-height ratios (>= 1.12x display/headline/titleLarge, >= 1.20x body/label/titleMedium/Small)
 * - Dark-mode readable weights (>= 400) across all 15 slots
 * - Tabular numerals (tnum) on numeric display and label slots
 */
class TypographyGuardTest {

    private val displaySlots: List<Pair<String, TextStyle>> = listOf(
        "displayLarge" to SimpleBreatheTypography.displayLarge,
        "displayMedium" to SimpleBreatheTypography.displayMedium,
        "displaySmall" to SimpleBreatheTypography.displaySmall,
        "headlineLarge" to SimpleBreatheTypography.headlineLarge,
        "headlineMedium" to SimpleBreatheTypography.headlineMedium,
        "headlineSmall" to SimpleBreatheTypography.headlineSmall,
        "titleLarge" to SimpleBreatheTypography.titleLarge,
    )

    private val bodyAndLabelSlots: List<Pair<String, TextStyle>> = listOf(
        "titleMedium" to SimpleBreatheTypography.titleMedium,
        "titleSmall" to SimpleBreatheTypography.titleSmall,
        "bodyLarge" to SimpleBreatheTypography.bodyLarge,
        "bodyMedium" to SimpleBreatheTypography.bodyMedium,
        "bodySmall" to SimpleBreatheTypography.bodySmall,
        "labelLarge" to SimpleBreatheTypography.labelLarge,
        "labelMedium" to SimpleBreatheTypography.labelMedium,
        "labelSmall" to SimpleBreatheTypography.labelSmall,
    )

    private val allSlots: List<Pair<String, TextStyle>> = displaySlots + bodyAndLabelSlots

    @Test
    fun all15Slots_areExplicitlyPopulatedWithoutDefaultFallback() {
        assertEquals(15, allSlots.size, "Must verify all 15 Material 3 typography slots")
        allSlots.forEach { (name, style) ->
            assertEquals(
                FontFamily.SansSerif,
                style.fontFamily,
                "$name should explicitly use FontFamily.SansSerif",
            )
            assertNotEquals(
                FontFamily.Default,
                style.fontFamily,
                "$name must not silently fall back to FontFamily.Default",
            )
        }
    }

    @Test
    fun all15Slots_doNotHardcodeColor() {
        allSlots.forEach { (name, style) ->
            assertEquals(
                Color.Unspecified,
                style.color,
                "$name must leave color as Color.Unspecified so LocalContentColor works",
            )
        }
    }

    @Test
    fun all15Slots_meetMinimum12SpFloorAndSafeLineHeightRatios() {
        displaySlots.forEach { (name, style) ->
            assertTrue(style.fontSize.isSp, "$name must define explicit sp fontSize")
            assertTrue(style.lineHeight.isSp, "$name must define explicit sp lineHeight")
            assertTrue(
                style.fontSize.value >= 12f,
                "$name fontSize (${style.fontSize}) must be >= 12.sp",
            )
            assertTrue(
                style.lineHeight.value >= style.fontSize.value * 1.12f,
                "$name lineHeight (${style.lineHeight}) should be >= 1.12x fontSize (${style.fontSize})",
            )
        }
        bodyAndLabelSlots.forEach { (name, style) ->
            assertTrue(style.fontSize.isSp, "$name must define explicit sp fontSize")
            assertTrue(style.lineHeight.isSp, "$name must define explicit sp lineHeight")
            assertTrue(
                style.fontSize.value >= 12f,
                "$name fontSize (${style.fontSize}) must be >= 12.sp",
            )
            assertTrue(
                style.lineHeight.value >= style.fontSize.value * 1.20f,
                "$name lineHeight (${style.lineHeight}) should be >= 1.20x fontSize (${style.fontSize})",
            )
        }
    }

    @Test
    fun all15Slots_useDarkModeReadableFontWeights() {
        allSlots.forEach { (name, style) ->
            val weight = assertNotNull(style.fontWeight, "$name must define an explicit FontWeight").weight
            assertTrue(
                weight >= FontWeight.Normal.weight,
                "$name weight ($weight) must be >= 400 to prevent dark-mode legibility loss",
            )
        }
    }

    @Test
    fun numericDisplayAndLabelSlots_enableTabularFigures() {
        val numericSlots = listOf(
            "displayLarge" to SimpleBreatheTypography.displayLarge,
            "displayMedium" to SimpleBreatheTypography.displayMedium,
            "displaySmall" to SimpleBreatheTypography.displaySmall,
            "labelLarge" to SimpleBreatheTypography.labelLarge,
            "labelMedium" to SimpleBreatheTypography.labelMedium,
            "labelSmall" to SimpleBreatheTypography.labelSmall,
        )
        numericSlots.forEach { (name, style) ->
            assertEquals(
                "tnum",
                style.fontFeatureSettings,
                "$name must set tabular numerals (tnum) so ticking timers and counters stay stable",
            )
        }
    }
}
