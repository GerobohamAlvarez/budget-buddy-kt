package com.budgetbuddy.frontend.ui

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import com.budgetbuddy.frontend.theme.LocalPalette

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
        val thickness = size.minDimension * 0.2f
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
    axisText: (Long) -> String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val measurer = rememberTextMeasurer()
    val style = axisStyle()
    val top = groups.maxOfOrNull { maxOf(it.first, it.second) } ?: 0
    Canvas(modifier.fillMaxWidth().height(220.dp).semantics { contentDescription = description }) {
        val scale = Scale(0, top)
        val plot = plotArea(measurer, style, scale, axisText)
        drawAxis(measurer, style, plot, scale, axisText, palette.border)
        val slot = plot.width / groups.size.coerceAtLeast(1)
        val bar = (slot * 0.3f).coerceAtMost(22.dp.toPx())
        groups.forEachIndexed { index, group ->
            val center = plot.left + slot * (index + 0.5f)
            listOf(group.first to firstColor, group.second to secondColor).forEachIndexed { side, (value, color) ->
                val y = scale.y(value, plot)
                val x = center + if (side == 0) -bar - 1.dp.toPx() else 1.dp.toPx()
                drawRoundRect(color, Offset(x, y), Size(bar, plot.bottom - y), CornerRadius(3.dp.toPx()))
            }
            drawLabel(measurer, style, group.label, center, plot.bottom)
        }
    }
}

/** Line over the labels of a chart: a null value has no point. */
class LineSeries(
    val color: Color,
    val values: List<Long?>,
    val dashed: Boolean = false,
)

/** @param labels of the horizontal axis; an empty one is not drawn. */
@Composable
fun LineChart(
    labels: List<String>,
    series: List<LineSeries>,
    description: String,
    axisText: (Long) -> String,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val measurer = rememberTextMeasurer()
    val style = axisStyle()
    val values = series.flatMap { it.values }.filterNotNull()
    Canvas(modifier.fillMaxWidth().height(220.dp).semantics { contentDescription = description }) {
        val scale = Scale(minOf(0, values.minOrNull() ?: 0), maxOf(0, values.maxOrNull() ?: 0))
        val plot = plotArea(measurer, style, scale, axisText)
        drawAxis(measurer, style, plot, scale, axisText, palette.border)
        val step = plot.width / (labels.size - 1).coerceAtLeast(1)
        labels.forEachIndexed {
            index,
            label,
            ->
            drawLabel(measurer, style, label, plot.left + step * index, plot.bottom)
        }
        series.forEach { line ->
            val points =
                line.values.mapIndexedNotNull { index, value ->
                    value?.let { Offset(plot.left + step * index, scale.y(it, plot)) }
                }
            val dash = if (line.dashed) PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx())) else null
            points.zipWithNext().forEach { (from, to) ->
                drawLine(line.color, from, to, 2.5.dp.toPx(), StrokeCap.Round, dash)
            }
            points.lastOrNull()?.let { drawCircle(line.color, 4.dp.toPx(), it) }
        }
    }
}

@Composable
private fun axisStyle(): TextStyle =
    MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, color = LocalPalette.current.textMuted)

/** Values of the vertical axis: from [bottom] to [top] in round steps. */
private class Scale(
    low: Long,
    high: Long,
) {
    val step: Long = roundStep((high - low).coerceAtLeast(400) / 4.0)
    val bottom: Long = floor(low / step.toDouble()).toLong() * step
    val top: Long = (ceil(high / step.toDouble()).toLong() * step).coerceAtLeast(bottom + step)
    val marks: List<Long> get() = (0..((top - bottom) / step)).map { bottom + it * step }

    fun y(
        value: Long,
        plot: Rect,
    ): Float = plot.bottom - (value - bottom).toFloat() / (top - bottom) * plot.height

    private fun roundStep(raw: Double): Long {
        val magnitude = 10.0.pow(floor(log10(raw)))
        return (listOf(1.0, 2.0, 2.5, 5.0, 10.0).first { it * magnitude >= raw * 0.999 } * magnitude).toLong()
    }
}

private fun DrawScope.plotArea(
    measurer: TextMeasurer,
    style: TextStyle,
    scale: Scale,
    axisText: (Long) -> String,
): Rect {
    val widest = scale.marks.maxOf { measurer.measure(axisText(it), style).size.width }
    return Rect(widest + 12.dp.toPx(), 8.dp.toPx(), size.width - 24.dp.toPx(), size.height - 26.dp.toPx())
}

private fun DrawScope.drawAxis(
    measurer: TextMeasurer,
    style: TextStyle,
    plot: Rect,
    scale: Scale,
    axisText: (Long) -> String,
    lineColor: Color,
) = scale.marks.forEach { mark ->
    val y = scale.y(mark, plot)
    drawLine(lineColor, Offset(plot.left, y), Offset(plot.right, y), 1.dp.toPx())
    val text = measurer.measure(axisText(mark), style)
    drawText(text, topLeft = Offset(plot.left - text.size.width - 8.dp.toPx(), y - text.size.height / 2))
}

private fun DrawScope.drawLabel(
    measurer: TextMeasurer,
    style: TextStyle,
    label: String,
    center: Float,
    bottom: Float,
) {
    if (label.isEmpty()) return
    val text = measurer.measure(label, style)
    drawText(text, topLeft = Offset(center - text.size.width / 2, bottom + 7.dp.toPx()))
}
