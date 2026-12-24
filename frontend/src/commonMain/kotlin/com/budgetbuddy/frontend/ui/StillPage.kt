package com.budgetbuddy.frontend.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.defaultScrollbarStyle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.budgetbuddy.frontend.AppState
import com.budgetbuddy.frontend.Page
import com.budgetbuddy.frontend.theme.LocalPalette

/** On a computer, the height that every page and dialog is made for. In a lower window everything gets smaller. */
val PAGE_HEIGHT = 760.dp

/** The smallest that everything gets; below it, the text could not be read. */
const val SMALLEST_SCALE = 0.8f

/** What takes the height that the rest of a [StillPage] leaves, but no less than [least]. */
private class PageFill(
    val least: Dp,
) : ParentDataModifier {
    override fun Density.modifyParentData(parentData: Any?): Any = this@PageFill
}

/** In a [StillPage], takes the height that is left. On a phone, where the page scrolls, it does nothing. */
fun Modifier.fillsPage(least: Dp = 220.dp): Modifier = this then PageFill(least)

/**
 * A column that stays still: what grows scrolls inside its own panel, which [fillsPage].
 * Only a window too low for its content makes all of it scroll.
 */
@Composable
fun StillPage(
    modifier: Modifier = Modifier,
    spacing: Dp = 16.dp,
    tag: String = "page",
    content: @Composable () -> Unit,
) {
    BoxWithConstraints(modifier) {
        val visible = constraints.maxHeight
        Layout(content, Modifier.verticalScroll(rememberScrollState()).testTag(tag)) { children, limits ->
            val free = Constraints(maxWidth = limits.maxWidth)
            val fills = children.map { it.parentData as? PageFill }
            val fixed = children.mapIndexed { index, child -> if (fills[index] == null) child.measure(free) else null }
            // What draws nothing, like a dialog, leaves no gap either.
            val shown = fixed.indices.count { index -> fixed[index]?.let { it.height > 0 } ?: true }
            val gap = spacing.roundToPx()
            val left = visible - fixed.sumOf { it?.height ?: 0 } - gap * (shown - 1).coerceAtLeast(0)
            val share = left / fills.count { it != null }.coerceAtLeast(1)
            val placed =
                children.mapIndexed { index, child ->
                    fixed[index] ?: child.measure(
                        Constraints.fixed(
                            limits.maxWidth,
                            maxOf(share, fills[index]?.least?.roundToPx() ?: 0),
                        ),
                    )
                }
            val height = placed.sumOf { it.height } + gap * (shown - 1).coerceAtLeast(0)
            layout(limits.maxWidth, maxOf(height, visible)) {
                var y = 0
                placed.forEach {
                    it.place(0, y)
                    if (it.height > 0) y += it.height + gap
                }
            }
        }
    }
}

/** A list that scrolls on its own, with its bar at the side. It needs a parent of a known height. */
@Composable
fun ScrollArea(
    modifier: Modifier = Modifier,
    spacing: Dp = 0.dp,
    tag: String = "scroll-area",
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    Box(modifier) {
        Column(
            Modifier.verticalScroll(scroll).testTag(tag),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
        Box(Modifier.matchParentSize()) { ScrollBar(scroll, Modifier.align(Alignment.CenterEnd)) }
    }
}

/** In the margin of the panel, so it does not cover anything. */
@Composable
private fun ScrollBar(
    scroll: ScrollState,
    modifier: Modifier,
) {
    if (scroll.maxValue == 0) return
    val color = LocalPalette.current.textMuted
    val style =
        defaultScrollbarStyle().copy(
            unhoverColor = color.copy(alpha = 0.35f),
            hoverColor = color.copy(alpha = 0.7f),
        )
    VerticalScrollbar(
        rememberScrollbarAdapter(scroll),
        modifier.fillMaxHeight().offset(x = 14.dp),
        style = style,
    )
}

/** The parts of a page that does not fit in a window. Each page remembers the one in sight. */
@Composable
fun PageTabs(
    state: AppState,
    page: Page,
    tabs: List<Pair<String, String>>,
) = Pills(tabs, state.tabs[page] ?: tabs.first().first, { state.tabs[page] = it }, "tab")
