package com.budgetbuddy.frontend.ui

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.ceil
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.frontend.i18n.LocalFormats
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
) {
    val axis = amountAxis(0, groups.maxOfOrNull { maxOf(it.first, it.second) } ?: 0)
    val gutter = axis.width
    val measurer = rememberTextMeasurer()
    val style = labelStyle()
    val lines = LocalPalette.current.track
    PointedChart(
        groups.map { it.first to it.second },
        { position ->
            val left = gutter.roundToPx()
            val slot = (size.width - left).toFloat() / groups.size.coerceAtLeast(1)
            ((position.x - left).coerceAtLeast(0f) / slot).toInt().takeIf(groups.indices::contains)
        },
        tipOf,
        modifier.fillMaxWidth().height(200.dp),
    ) { part ->
        val top = axis.ticks.last()
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = description }) {
            val bottom = size.height - 28.dp.toPx()
            val roof = 8.dp.toPx()
            val left = gutter.toPx()
            drawAmounts(axis, lines) { bottom - (bottom - roof) * it / top }
            val slot = (size.width - left) / groups.size.coerceAtLeast(1)
            val labels = groups.map { measurer.measure(it.label, style, maxLines = 1) }
            val widest = labels.maxOfOrNull { it.size.width } ?: 0
            val every = (1..groups.size).firstOrNull { slot * it >= widest + 6.dp.toPx() } ?: 1
            val bar = (slot * 0.26f).coerceAtMost(18.dp.toPx())
            val gap = 2.dp.toPx()
            groups.forEachIndexed { index, group ->
                val center = left + slot * (index + 0.5f)

                fun draw(
                    value: Long,
                    color: Color,
                    x: Float,
                ) {
                    val height = (bottom - roof) * value / top
                    if (value > 0) {
                        drawRoundRect(color, Offset(x, bottom - height), Size(bar, height), CornerRadius(4.dp.toPx()))
                    }
                }
                draw(group.first, firstColor.unlessAnother(part, index), center - bar - gap)
                draw(group.second, secondColor.unlessAnother(part, index), center + gap)
                val text = labels[index]
                // The last one is always named: it is the one people look for.
                if ((groups.lastIndex - index) % every == 0) {
                    drawText(text, topLeft = Offset(center - text.size.width / 2, bottom + 9.dp.toPx()))
                }
            }
        }
    }
}

/** Round amounts to the left of a chart, and the room they take. */
private class AmountAxis(
    val ticks: List<Long>,
    val texts: List<TextLayoutResult>,
    val width: Dp,
)

@Composable
private fun amountAxis(
    low: Long,
    high: Long,
): AmountAxis {
    val ticks = amountTicks(low, high)
    val measurer = rememberTextMeasurer()
    val style = labelStyle()
    val formats = LocalFormats.current
    val texts = ticks.map { measurer.measure(formats.roughMoney(it), style, maxLines = 1) }
    return AmountAxis(ticks, texts, with(LocalDensity.current) { texts.maxOf { it.size.width }.toDp() } + 10.dp)
}

private fun DrawScope.drawAmounts(
    axis: AmountAxis,
    color: Color,
    heightOf: (Long) -> Float,
) {
    val left = axis.width.toPx()
    // In a low chart, only some of them.
    val apart = (heightOf(axis.ticks[0]) - heightOf(axis.ticks[1])).coerceAtLeast(1f)
    val every =
        ceil(
            axis.texts
                .first()
                .size.height * 1.3f / apart,
        ).toInt().coerceAtLeast(1)
    axis.ticks.indices.step(every).forEach { index ->
        val text = axis.texts[index]
        val y = heightOf(axis.ticks[index])
        drawLine(color, Offset(left, y), Offset(size.width, y), 1.dp.toPx())
        drawText(text, topLeft = Offset(left - 10.dp.toPx() - text.size.width, y - text.size.height / 2))
    }
}

/**
 * Line over an area, with round amounts to its left and the months under it.
 *
 * @param modifier has to give it a height.
 * @param ahead where a dashed line goes from the last value, and in how many steps.
 * @param before how many steps there are before the first value, that stay empty.
 * @param against other values to compare with, as a quiet dashed line.
 * @param dates the day or the month of each step, also of those of [before] and [ahead]; without them, no axes.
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
    dates: List<String> = emptyList(),
    tipOf: (@Composable (Int) -> ChartTip)? = null,
) {
    val all = values + against + listOfNotNull(ahead?.first)
    val axis = if (dates.isEmpty()) null else amountAxis(all.min(), all.max())
    val gutter = axis?.width ?: 0.dp
    val lines = LocalPalette.current.track
    val measurer = rememberTextMeasurer()
    val style = labelStyle()
    val formats = LocalFormats.current
    val steps = (before + values.size - 1 + (ahead?.second ?: 0)).coerceAtLeast(1)
    val inset = 8.dp
    val quiet = LocalPalette.current.textMuted
    PointedChart(
        listOf(values, against, ahead),
        { position ->
            val nearest =
                ((position.x - gutter.toPx()) / (size.width - gutter.toPx() - inset.toPx()) * steps).roundToInt() -
                    before
            val nearEnd = ahead != null && nearest - values.lastIndex > ahead.second / 2
            if (nearEnd) values.size else nearest.coerceIn(0, values.lastIndex)
        },
        tipOf,
        modifier.fillMaxWidth(),
    ) { part ->
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = description }) {
            val low = axis?.ticks?.first() ?: all.min()
            val high = axis?.ticks?.last() ?: all.max()
            val left = gutter.toPx()
            val top = 14.dp.toPx()
            val floor = size.height - 26.dp.toPx()
            val step = (size.width - left - inset.toPx()) / steps

            fun heightOf(value: Long) =
                if (high == low) size.height / 2 else floor - (floor - top) * (value - low) / (high - low)

            fun at(
                index: Int,
                value: Long,
            ) = Offset(
                left + step * (before + index),
                heightOf(value),
            )
            if (axis != null) {
                drawAmounts(axis, lines, ::heightOf)
                val room = measurer.measure("0000", style).size.width + 14.dp.toPx()
                timeMarks(dates, formats) { one, next -> step * (next - one) >= room }.forEach { mark ->
                    val text = measurer.measure(mark.text, style, maxLines = 1)
                    val x = left + step * mark.index - text.size.width / 2
                    drawText(
                        text,
                        topLeft = Offset(x.coerceIn(left, size.width - text.size.width), floor + 8.dp.toPx()),
                    )
                }
            }
            val points = values.mapIndexed(::at)

            fun lineOf(points: List<Offset>) =
                Path().apply {
                    points.forEachIndexed { index, (x, y) -> if (index == 0) moveTo(x, y) else lineTo(x, y) }
                }
            val line = lineOf(points)
            val area =
                Path().apply {
                    addPath(line)
                    val under = if (axis == null) size.height else floor
                    lineTo(points.last().x, under)
                    lineTo(points.first().x, under)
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
    MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = LocalPalette.current.textMuted)
