package com.budgetbuddy.frontend.ui

import com.budgetbuddy.frontend.i18n.Formats

/** Round amounts, in cents, from one at or under [low] to one at or over [high]: some four steps, of whole units. */
internal fun amountTicks(
    low: Long,
    high: Long,
): List<Long> {
    val least = ((high - low) / STEPS).coerceAtLeast(CENTS)
    var ten = CENTS
    while (ten * 10 <= least) ten *= 10
    val step = listOf(ten, ten * 2, ten * 5, ten * 10).first { it >= least }
    val from = low.floorDiv(step) * step
    return generateSequence(from) { it + step }.takeWhile { it < high + step }.toList().let {
        if (it.size > 1) it else listOf(from, from + step)
    }
}

/** What is written under the point [index] of a chart. */
internal data class TimeMark(
    val index: Int,
    val text: String,
)

/**
 * The months under a chart whose points are of [dates], days or months: where each one starts, and January by its year.
 * With no room for all, as [fits] says of two points, every second, third, sixth or twelfth one. In up to two months,
 * some days.
 */
internal fun timeMarks(
    dates: List<String>,
    formats: Formats,
    fits: (Int, Int) -> Boolean,
): List<TimeMark> {
    val starts = dates.indices.filter { it == 0 || dates[it].take(MONTH) != dates[it - 1].take(MONTH) }
    if (starts.size <= 2 && dates.size > starts.size) {
        val every = (1..dates.size).first { it == dates.size || fits(0, it) }
        return dates.indices.step(every).map { TimeMark(it, formats.shortDay(dates[it]).substringBeforeLast(' ')) }
    }
    val every =
        generateSequence(1) { MONTH_STEPS.firstOrNull { step -> step > it } ?: (it + MONTHS) }.first { step ->
            val kept = starts.filter { dates[it].monthNumber() % step == 0 }
            step > dates.size + MONTHS || kept.zipWithNext().drop(1).all { (one, next) -> fits(one, next) }
        }
    val kept = starts.filter { dates[it].monthNumber() % every == 0 }
    // The first month can be only a few days long.
    val shown = if (kept.size > 1 && !fits(kept[0], kept[1])) kept.drop(1) else kept
    return shown.map { index ->
        val date = dates[index]
        TimeMark(index, if (date.monthNumber() % MONTHS == 0) date.take(YEAR) else formats.monthName(date))
    }
}

/** The [count] months after [month]. */
internal fun monthsAfter(
    month: String,
    count: Int,
): List<String> =
    (1..count).map {
        val number = month.monthNumber() + it
        "${number / MONTHS}-${(number % MONTHS + 1).toString().padStart(2, '0')}"
    }

private fun String.monthNumber(): Int = take(YEAR).toInt() * MONTHS + substring(YEAR + 1, MONTH).toInt() - 1

private const val STEPS = 4
private const val CENTS = 100L
private const val YEAR = 4
private const val MONTH = 7
private const val MONTHS = 12
private val MONTH_STEPS = listOf(1, 2, 3, 6, 12)
