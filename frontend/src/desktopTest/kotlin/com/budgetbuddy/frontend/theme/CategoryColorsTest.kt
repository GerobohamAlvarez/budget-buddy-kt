package com.budgetbuddy.frontend.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

class CategoryColorsTest {
    private val stored = CATEGORY_COLORS + listOf("#000000", "#FFFFFF", "#FFFF00", "#123456")

    @Test
    fun `every category colour is read on its own background in both themes`() {
        for (palette in listOf(LightPalette, DarkPalette)) {
            for (hex in stored) {
                val color = categoryColor(hex, palette)
                val ratio = contrast(color, color.tint().compositeOver(palette.surface))
                assertTrue(ratio >= 4.5f, "$hex dark=${palette.dark}: $ratio")
            }
        }
    }

    @Test
    fun `texts and states are read on every surface in both themes`() {
        for (palette in listOf(LightPalette, DarkPalette)) {
            val surfaces = listOf(palette.background, palette.surface, palette.control)
            val colors = listOf(palette.text, palette.textMuted, palette.positive, palette.warning, palette.danger)
            for (surface in surfaces) {
                colors.forEach {
                    assertTrue(
                        contrast(it, surface) >= 4.5f,
                        "$it on $surface: ${contrast(it, surface)}",
                    )
                }
            }
            assertTrue(contrast(palette.onPrimary, palette.primary) >= 4.5f)
        }
    }

    @Test
    fun `a colour that is already readable does not change`() {
        assertEquals(Color(0xFF1F5AA6), categoryColor("#1F5AA6", LightPalette))
    }
}
