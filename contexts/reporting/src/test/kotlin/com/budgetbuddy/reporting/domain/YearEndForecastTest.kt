package com.budgetbuddy.reporting.domain

import java.time.YearMonth
import kotlin.test.assertEquals

import org.junit.jupiter.api.Test

class YearEndForecastTest {
    @Test
    fun `the slope of a straight line is exact, and constant balances save nothing`() {
        assertEquals(80_000, YearEndForecast.monthlySaving(List(12) { 1_000_000_000_000L + it * 80_000L }))
        assertEquals(-500, YearEndForecast.monthlySaving(listOf(1_000, 500, 0, -500)))
        assertEquals(0, YearEndForecast.monthlySaving(List(3) { 700 }))
    }

    @Test
    fun `fits the line that is nearest to every point`() =
        assertEquals(150, YearEndForecast.monthlySaving(listOf(0, 0, 300)))

    @Test
    fun `goes to December, and in December to the next one`() {
        assertEquals(YearMonth.of(2026, 12), YearEndForecast.target(YearMonth.of(2026, 7)))
        assertEquals(5, YearEndForecast.monthsLeft(YearMonth.of(2026, 7)))
        assertEquals(YearMonth.of(2027, 12), YearEndForecast.target(YearMonth.of(2026, 12)))
        assertEquals(12, YearEndForecast.monthsLeft(YearMonth.of(2026, 12)))
    }
}
