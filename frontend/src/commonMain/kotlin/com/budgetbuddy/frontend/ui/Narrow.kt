package com.budgetbuddy.frontend.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/**
 * Below this width the app is the one of a phone or a tablet: a bar below instead of the menu, and one column.
 * With less than this, the panels next to the menu do not have room for their texts.
 */
val NARROW_BELOW = 1120.dp

/** In a single column, wider lines are harder to read. */
val COLUMN_WIDTH = 680.dp

/** The window only has room for one column. */
val LocalNarrow = staticCompositionLocalOf { false }

/** Goes back to the page this one was opened from; null in the main pages and on a computer. */
val LocalBack = staticCompositionLocalOf<(() -> Unit)?> { null }
