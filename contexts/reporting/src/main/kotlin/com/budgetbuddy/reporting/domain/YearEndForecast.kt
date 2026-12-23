package com.budgetbuddy.reporting.domain

import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.roundToLong

/** Expected balance at the end of the year with a straight line over the month-end balances. */
object YearEndForecast {
    const val MIN_MONTHS = 3

    /** Slope of the least-squares line through [balances], one for each month: what is saved each month. */
    fun monthlySaving(balances: List<Long>): Long {
        require(balances.size >= 2) { "A line needs two points" }
        val meanX = (balances.size - 1) / 2.0
        // Relative to the first one, to keep the precision with large balances.
        val y = balances.map { (it - balances.first()).toDouble() }
        val meanY = y.average()
        val covariance = y.withIndex().sumOf { (x, value) -> (x - meanX) * (value - meanY) }
        val variance = y.indices.sumOf { (it - meanX) * (it - meanX) }
        return (covariance / variance).roundToLong()
    }

    /** December of this year, or of the next one if it is already December. */
    fun target(today: YearMonth): YearMonth =
        YearMonth.of(
            if (today.monthValue ==
                DECEMBER
            ) {
                today.year + 1
            } else {
                today.year
            },
            DECEMBER,
        )

    fun monthsLeft(today: YearMonth): Long = ChronoUnit.MONTHS.between(today, target(today))

    private const val DECEMBER = 12
}
