package com.budgetbuddy.frontend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

import com.budgetbuddy.frontend.i18n.Formats
import com.budgetbuddy.frontend.i18n.Language
import com.budgetbuddy.frontend.i18n.calendarWeeks
import com.budgetbuddy.frontend.i18n.dayOfWeek
import com.budgetbuddy.frontend.i18n.plusMonths

class FormatsTest {
    @Test
    fun `money follows the language`() {
        val spanish = Formats()
        assertEquals("1.234.567,89 €", spanish.money(123_456_789))
        assertEquals("−0,05 €", spanish.money(-5))
        assertEquals("+3.250,00 €", spanish.money(325_000, signed = true))
        assertEquals("0,00 €", spanish.money(0, signed = true))
        assertEquals("−$1,234.50", Formats(Language.ENGLISH, currency = "USD").money(-123_450))
    }

    @Test
    fun `dates follow the pattern and months the language`() {
        assertEquals("23/12/2026", Formats().date("2026-12-23"))
        assertEquals("2026-12-23", Formats(datePattern = "yyyy-MM-dd").date("2026-12-23"))
        assertEquals("Diciembre 2026", Formats().month("2026-12"))
        assertEquals("December 2026", Formats(Language.ENGLISH).month("2026-12"))
    }

    @Test
    fun `reads amounts with either separator`() {
        val formats = Formats()
        val expected =
            mapOf(
                "12,50" to 1_250L,
                "12.5" to 1_250L,
                "1.234,50 €" to 123_450L,
                "1,234.50" to 123_450L,
                "1.234" to 123_400L,
                "−7" to -700L,
                "0,05" to 5L,
            )
        expected.forEach { (typed, minor) -> assertEquals(minor, formats.readAmount(typed), typed) }
        listOf("", "abc", "1,2,3", "12,", "1.23.456", "9".repeat(30)).forEach { assertNull(formats.readAmount(it), it) }
    }

    @Test
    fun `reads dates in the format of the user`() {
        assertEquals("2026-12-05", Formats().readDate("5/12/2026"))
        assertEquals("2026-05-12", Formats(datePattern = "MM/dd/yyyy").readDate("5/12/2026"))
        assertEquals("2024-02-29", Formats(datePattern = "yyyy-MM-dd").readDate("2024-02-29"))
        listOf("29/02/2026", "1/1/26", "hoy", "1/13/2026", "").forEach { assertNull(Formats().readDate(it), it) }
    }

    @Test
    fun `adds months across years`() {
        assertEquals("2027-01", plusMonths("2026-12", 1))
        assertEquals("2025-11", plusMonths("2026-12", -13))
    }

    @Test
    fun `knows the day of the week`() {
        assertEquals(0, dayOfWeek("2026-12-21"))
        assertEquals(6, dayOfWeek("2024-02-25"))
        assertEquals(3, dayOfWeek("2024-02-29"))
        assertEquals(5, dayOfWeek("2000-01-01"))
    }

    @Test
    fun `rounds what is only an estimate`() {
        assertEquals("−1.235 €", Formats().roughMoney(-123_450))
        assertEquals("dic 26", Formats().shortMonth("2026-12"))
        assertEquals("Dec 26", Formats(Language.ENGLISH).shortMonth("2026-12"))
    }

    @Test
    fun `the calendar starts on the first day of the week of the user`() {
        val monday = calendarWeeks("2026-12", "monday")
        assertEquals(listOf(null, "2026-12-01", "2026-12-02"), monday.first().take(3))
        assertEquals(5, monday.size)
        assertEquals("2026-12-01", calendarWeeks("2026-12", "sunday").first()[2])
        assertEquals(List(6) { null } + "2026-08-01", calendarWeeks("2026-08", "sunday").first())
        assertEquals(4, calendarWeeks("2027-02", "monday").size)
    }

    @Test
    fun `units and prices keep their decimals`() {
        assertEquals("1.249,8511", Formats().units("1249.8511"))
        assertEquals("30,0000", Formats().units("30"))
        assertEquals("16,123 €", Formats().price("16.123"))
        assertEquals("15,00 €", Formats().price("15"))
        assertEquals("€1,016.123", Formats(Language.ENGLISH).price("1016.123"))
        assertEquals("16.1031", Formats().each(20_000, "12.42"))
        assertEquals("+3,15 %", Formats().share(2_455, 77_920))
        assertEquals("−50,00 %", Formats().share(-50, 100))
        assertEquals("0,00 %", Formats().share(5, 0))
    }

    @Test
    fun `reads numbers with decimals`() {
        val expected =
            mapOf(
                "12,4200" to "12.4200",
                "16.123" to "16.123",
                "16,123 €" to "16.123",
                "1.234,5" to "1234.5",
                "1,234.5" to "1234.5",
                "1.234.567" to "1234567",
                "007" to "7",
                ",5" to "0.5",
            )
        expected.forEach { (typed, plain) -> assertEquals(plain, Formats().readDecimal(typed), typed) }
        listOf("", "0", "0,00", "-3", "abc", "1e3", ",").forEach { assertNull(Formats().readDecimal(it), it) }
    }
}
