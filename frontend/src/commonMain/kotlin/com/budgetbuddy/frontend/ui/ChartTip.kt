package com.budgetbuddy.frontend.ui

import kotlin.math.roundToInt

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider

import com.budgetbuddy.frontend.theme.LocalPalette

/** What a part of a chart is, next to the pointer. */
class ChartTip(
    val title: String,
    val lines: List<TipLine>,
)

/** [dot] is the colour of the chart this line is about; [color] the one of its value. */
class TipLine(
    val label: String,
    val value: String,
    val dot: Color? = null,
    val color: Color? = null,
)

/**
 * A chart that says what is under the pointer, or under the finger until it touches something else. [content] draws it
 * knowing which part that is; [partAt] finds it, and [tipOf] tells what it is. Without [tipOf] it says nothing.
 */
@Composable
internal fun PointedChart(
    data: Any,
    partAt: PointerInputScope.(Offset) -> Int?,
    tipOf: (@Composable (Int) -> ChartTip)?,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(part: Int?) -> Unit,
) {
    var pointer by remember(data) { mutableStateOf<Offset?>(null) }
    var part by remember(data) { mutableStateOf<Int?>(null) }
    val find by rememberUpdatedState(partAt)
    val pointing =
        Modifier.pointerInput(data) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.first()
                    // A finger that is lifted leaves too, and then is when what it touched can be read.
                    if (event.type != PointerEventType.Exit) {
                        pointer = change.position
                        part = this@pointerInput.find(change.position)
                    } else if (change.type != PointerType.Touch) {
                        part = null
                    }
                }
            }
        }
    Box(if (tipOf == null) modifier else modifier.then(pointing)) {
        content(part)
        val at = pointer
        val shown = part
        if (tipOf != null && at != null && shown != null) {
            val away = with(LocalDensity.current) { 14.dp.roundToPx() }
            Popup(remember(at, away) { NextToPointer(at, away) }, onDismissRequest = { part = null }) {
                TipCard(tipOf(shown))
            }
        }
    }
}

/** To the right of the pointer and over it, or on the other side if it would leave the window. */
internal class NextToPointer(
    private val pointer: Offset,
    private val away: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = anchorBounds.left + pointer.x.roundToInt()
        val y = anchorBounds.top + pointer.y.roundToInt()
        val right = x + away
        val above = y - away - popupContentSize.height
        return IntOffset(
            if (right + popupContentSize.width <= windowSize.width) right else x - away - popupContentSize.width,
            if (above >= 0) above else y + away,
        ).let { IntOffset(it.x.coerceAtLeast(0), it.y) }
    }
}

@Composable
private fun TipCard(tip: ChartTip) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier
            .testTag("chart-tip")
            .shadow(8.dp, shape)
            .background(palette.background, shape)
            .border(1.dp, palette.track, shape)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .width(IntrinsicSize.Max)
            .widthIn(max = 300.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        CellText(tip.title, weight = FontWeight.SemiBold, size = 14.sp, lines = 1)
        tip.lines.forEach { line ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                line.dot?.let { Box(Modifier.padding(end = 8.dp).size(8.dp).background(it, CircleShape)) }
                Muted(line.label, size = 13.sp)
                Spacer(Modifier.weight(1f).widthIn(min = 20.dp))
                CellText(line.value, color = line.color ?: palette.text, weight = FontWeight.SemiBold, size = 13.sp)
            }
        }
    }
}
