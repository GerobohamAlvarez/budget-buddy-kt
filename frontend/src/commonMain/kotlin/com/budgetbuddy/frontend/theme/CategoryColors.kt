package com.budgetbuddy.frontend.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

import com.budgetbuddy.frontend.ui.color

/** Colours a user can choose for a category, as they are stored. */
val CATEGORY_COLORS =
    listOf(
        "#1F5AA6",
        "#BE185D",
        "#7C3AED",
        "#2E9BC9",
        "#0F766E",
        "#8A5A2B",
        "#15803D",
        "#B54708",
        "#E0A030",
        "#B91C1C",
        "#6B7280",
    )

/** On black the stored colours look dull: each one has a brighter version of itself. */
private val ON_DARK =
    CATEGORY_COLORS
        .zip(
            listOf(
                0xFF5B8CFF,
                0xFFFF6FB5,
                0xFFB07CFF,
                0xFF3CC8E0,
                0xFF2FCFB0,
                0xFFCF9D6B,
                0xFF3DDC84,
                0xFFFF9A5C,
                0xFFF2D14B,
                0xFFFF7A70,
                0xFFA6A6AC,
            ).map(::Color),
        ).toMap()

private const val READABLE = 4.5f
private const val STEP = 0.08f

/** The stored colour [hex], changed only as much as it needs to be read on [palette]. */
fun categoryColor(
    hex: String,
    palette: Palette,
): Color {
    if (palette.dark) ON_DARK[hex.uppercase()]?.let { return it }
    val target = if (palette.dark) Color.White else Color.Black
    var color = Color(0xFF000000 or hex.removePrefix("#").toLong(16))
    while (contrast(color, color.tint().compositeOver(palette.surface)) < READABLE) color = lerp(color, target, STEP)
    return color
}

/** Soft background for something drawn in this colour. */
fun Color.tint(): Color = copy(alpha = 0.18f)

/** How well [one] is read on [other], from 1 to 21, as WCAG defines it. */
fun contrast(
    one: Color,
    other: Color,
): Float {
    val (dark, light) = listOf(one.luminance(), other.luminance()).sorted()
    return (light + 0.05f) / (dark + 0.05f)
}
