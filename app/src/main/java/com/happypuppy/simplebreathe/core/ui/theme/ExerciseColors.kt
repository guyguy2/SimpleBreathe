package com.happypuppy.simplebreathe.core.ui.theme

import androidx.compose.ui.graphics.Color

data class NamedExerciseColor(
    val name: String,
    val argb: Long,
) {
    val color: Color get() = Color(argb)
}

/**
 * Curated calming exercise card colors. Every swatch is tuned for >= 4.5:1 WCAG contrast
 * against white (#FFFFFF) foreground text.
 */
object ExerciseColors {
    val palette: List<NamedExerciseColor> = listOf(
        NamedExerciseColor("Deep Teal", 0xFF1E5B63L),
        NamedExerciseColor("Slate Indigo", 0xFF354F7AL),
        NamedExerciseColor("Evening Plum", 0xFF5B4374L),
        NamedExerciseColor("Forest Moss", 0xFF2C6450L),
        NamedExerciseColor("Ocean Blue", 0xFF1F5678L),
        NamedExerciseColor("Warm Terracotta", 0xFF8A4535L),
        NamedExerciseColor("Deep Olive", 0xFF4C5E2DL),
        NamedExerciseColor("Storm Slate", 0xFF44525DL),
    )

    val defaultArgb: Long = palette.first().argb
}
