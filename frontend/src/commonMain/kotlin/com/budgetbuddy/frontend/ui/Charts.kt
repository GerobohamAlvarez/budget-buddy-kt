package com.budgetbuddy.frontend.ui

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntSize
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
    tipOf: (@Composable (Int) -> ChartTip)? = null,
) = PointedChart(
    slices.map {
        it.value
    },
    { sliceAt(it, size, slices.map(DonutSlice::value)) },
    tipOf,
    modifier,
) { part ->
    val total = slices.sumOf { it.value }.coerceAtLeast(1)
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = description }) {
        val thickness = size.minDimension * RING
        val gap = if (slices.size > 1) 1.6f else 0f
        var start = -90f
        slices.forEachIndexed { index, slice ->
            val sweep = 360f * slice.value / total
            drawArc(
                slice.color.unlessAnother(part, index),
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

/** The slice under [position]: only on the ring, with some room around it. */
internal fun sliceAt(
    position: Offset,
    size: IntSize,
    values: List<Long>,
): Int? {
    val total = values.sum()
    val radius = minOf(size.width, size.height) / 2f
    val from = position - Offset(size.width / 2f, size.height / 2f)
    if (total <= 0 || from.getDistance() !in radius * (1 - 3 * RING)..radius * (1 + RING / 2)) return null
    // Clockwise from the top, as they are drawn.
    val turn = (atan2(from.x, -from.y) / (2 * PI) + 1) % 1
    var end = 0L
    return values.indexOfFirst { value -> (end + value).also { end = it } > turn * total }.takeIf { it >= 0 }
}

private fun Color.unlessAnother(
    part: Int?,
    mine: Int,
): Color = if (part == null || part == mine) this else copy(alpha = alpha * 0.35f)

private const val RING = 0.14f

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
    tipOf: (@Composable (Int) -> ChartTip)? = null,
) = PointedChart(
    groups.map { it.first to it.second },
    { (it.x / size.width * groups.size).toInt().takeIf(groups.indices::contains) },
    tipOf,
    modifier.fillMaxWidth().height(200.dp),
) { part ->
    val measurer = rememberTextMeasurer()
    val style = labelStyle()
    val top = groups.maxOfOrNull { maxOf(it.first, it.second) }?.coerceAtLeast(1) ?: 1
    Canvas(Modifier.fillMaxSize().semantics { contentDescription = description }) {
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
            draw(group.first, firstColor.unlessAnother(part, index), center - bar - gap)
            draw(group.second, secondColor.unlessAnother(part, index), center + gap)
            val text = measurer.measure(group.label, style)
            drawText(text, topLeft = Offset(center - text.size.width / 2, bottom + 9.dp.toPx()))
        }
    }
}

/**
 * Line over an area, without axes: the figure above the chart says the last value, and the pointer the rest.
 *
 * @param modifier has to give it a height.
 * @param ahead where a dashed line goes from the last value, and in how many steps.
 * @param before how many steps there are before the first value, that stay empty.
 * @param against other values to compare with, as a quiet dashed line.
 * @param tipOf what each value is; after the last one comes the end of [ahead].
 */
@Composable
fun AreaChart(
    values: List<Long>,
    color: Color,
    description: String,
    modifier: Modifier = Modifier,
    ahead: Pair<Long, Int>? = null,
    before: Int = 0,
    against: List<Long> = emptyList(),
    tipOf: (@Composable (Int) -> ChartTip)? = null,
) {
    val steps = (before + values.size - 1 + (ahead?.second ?: 0)).coerceAtLeast(1)
    val inset = 8.dp
    val quiet = LocalPalette.current.textMuted
    PointedChart(
        listOf(values, against, ahead),
        { position ->
            val nearest = (position.x / (size.width - inset.toPx()) * steps).roundToInt() - before
            val nearEnd = ahead != null && nearest - values.lastIndex > ahead.second / 2
            if (nearEnd) values.size else nearest.coerceIn(0, values.lastIndex)
        },
        tipOf,
        modifier.fillMaxWidth(),
    ) { part ->
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = description }) {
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
                step * (before + index),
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
            val end = ahead?.takeIf { part == values.size }?.let { at(values.lastIndex + it.second, it.first) }
            val marked = end ?: points[(part ?: points.lastIndex).coerceAtMost(points.lastIndex)]
            drawCircle(color.copy(alpha = 0.35f), 11.dp.toPx(), marked)
            drawCircle(color, 6.dp.toPx(), marked)
        }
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
