package com.budgetbuddy.frontend.ui

import kotlin.math.floor
import kotlin.math.roundToInt

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.frontend.theme.LocalPalette
import com.budgetbuddy.frontend.theme.tint

class DonutSlice(
    val color: Color,
    val value: Long,
)

/** Ring with the share of each slice. [description] tells it to who cannot see it. */
@Composable
fun Donut(
    slices: List<DonutSlice>,
    description: String,
    modifier: Modifier = Modifier,
) {
    val total = slices.sumOf { it.value }.coerceAtLeast(1)
    Canvas(modifier.semantics { contentDescription = description }) {
        val thickness = size.minDimension * 0.14f
        val gap = if (slices.size > 1) 1.6f else 0f
        var start = -90f
        slices.forEach { slice ->
            val sweep = 360f * slice.value / total
            drawArc(
                slice.color,
                start + gap / 2,
                (sweep - gap).coerceAtLeast(0.5f),
                useCenter = false,
                topLeft = Offset(thickness / 2, thickness / 2),
                size = Size(size.width - thickness, size.height - thickness),
                style = Stroke(thickness),
            )
            start += sweep
        }
    }
}

/** Two bars for each label: what comes in and what goes out. */
class BarGroup(
    val label: String,
    val first: Long,
    val second: Long,
)

@Composable
fun BarChart(
    groups: List<BarGroup>,
    firstColor: Color,
    secondColor: Color,
    description: String,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val style = labelStyle()
    val top = groups.maxOfOrNull { maxOf(it.first, it.second) }?.coerceAtLeast(1) ?: 1
    Canvas(modifier.fillMaxWidth().height(200.dp).semantics { contentDescription = description }) {
        val bottom = size.height - 28.dp.toPx()
        val slot = size.width / groups.size.coerceAtLeast(1)
        val bar = (slot * 0.26f).coerceAtMost(18.dp.toPx())
        val gap = 2.dp.toPx()
        groups.forEachIndexed { index, group ->
            val center = slot * (index + 0.5f)

            fun draw(
                value: Long,
                color: Color,
                x: Float,
            ) {
                val height = bottom * value / top
                if (value > 0) {
                    drawRoundRect(color, Offset(x, bottom - height), Size(bar, height), CornerRadius(4.dp.toPx()))
                }
            }
            draw(group.first, firstColor, center - bar - gap)
            draw(group.second, secondColor, center + gap)
            val text = measurer.measure(group.label, style)
            drawText(text, topLeft = Offset(center - text.size.width / 2, bottom + 9.dp.toPx()))
        }
    }
}

/**
 * Line over an area, without axes: the figure above the chart says what each point is.
 *
 * @param modifier has to give it a height.
 * @param ahead where a dashed line goes from the last value, and in how many steps.
 * @param against other values to compare with, as a quiet dashed line.
 * @param onPoint the value under the pointer, or null when it leaves.
 */
@Composable
fun AreaChart(
    values: List<Long>,
    color: Color,
    description: String,
    modifier: Modifier = Modifier,
    ahead: Pair<Long, Int>? = null,
    against: List<Long> = emptyList(),
    onPoint: (Int?) -> Unit = {},
) {
    val steps = (values.size - 1 + (ahead?.second ?: 0)).coerceAtLeast(1)
    var pointed by remember(values) { mutableStateOf<Int?>(null) }
    val report by rememberUpdatedState(onPoint)
    val inset = 8.dp
    val quiet = LocalPalette.current.textMuted

    fun point(index: Int?) {
        if (index == pointed) return
        pointed = index
        report(index)
    }
    Canvas(
        modifier
            .fillMaxWidth()
            .semantics { contentDescription = description }
            .pointerInput(values, steps) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val width = size.width - inset.toPx()
                        val nearest =
                            (
                                event.changes
                                    .first()
                                    .position.x / width * steps
                            ).roundToInt()
                        val leaves = event.type == PointerEventType.Exit || event.type == PointerEventType.Release
                        point(nearest.coerceIn(0, values.size - 1).takeIf { !leaves })
                    }
                }
            },
    ) {
        val all = values + against + listOfNotNull(ahead?.first)
        val low = all.min()
        val range = (all.max() - low).coerceAtLeast(1)
        val top = 14.dp.toPx()
        val floor = size.height - 26.dp.toPx()
        val step = (size.width - inset.toPx()) / steps

        fun at(
            index: Int,
            value: Long,
        ) = Offset(
            step * index,
            if (all.max() ==
                low
            ) {
                size.height / 2
            } else {
                floor - (floor - top) * (value - low) / range
            },
        )
        val points = values.mapIndexed(::at)

        fun lineOf(points: List<Offset>) =
            Path().apply {
                points.forEachIndexed { index, (x, y) -> if (index == 0) moveTo(x, y) else lineTo(x, y) }
            }
        val line = lineOf(points)
        val area =
            Path().apply {
                addPath(line)
                lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height)
                close()
            }
        drawPath(area, color.tint())
        if (against.isNotEmpty()) {
            val dashes = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()))
            drawPath(lineOf(against.mapIndexed(::at)), quiet, style = Stroke(2.dp.toPx(), pathEffect = dashes))
        }
        drawPath(line, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        ahead?.let { (value, count) ->
            val dashes = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 7.dp.toPx()))
            val end = at(values.size - 1 + count, value)
            drawLine(color, points.last(), end, 3.dp.toPx(), StrokeCap.Round, dashes)
            drawCircle(color, 5.dp.toPx(), end)
        }
        val marked = points[(pointed ?: points.lastIndex).coerceAtMost(points.lastIndex)]
        drawCircle(color.copy(alpha = 0.35f), 11.dp.toPx(), marked)
        drawCircle(color, 6.dp.toPx(), marked)
    }
}

/** What a line of a chart is. */
@Composable
fun LegendLine(
    text: String,
    color: Color,
    dashed: Boolean,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(Modifier.size(18.dp, 3.dp)) {
            val dashes = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 4.dp.toPx())).takeIf { dashed }
            drawLine(color, Offset(0f, center.y), Offset(size.width, center.y), 3.dp.toPx(), pathEffect = dashes)
        }
        Muted(text)
    }
}

@Composable
private fun labelStyle(): TextStyle =
    MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, color = LocalPalette.current.textMuted)
