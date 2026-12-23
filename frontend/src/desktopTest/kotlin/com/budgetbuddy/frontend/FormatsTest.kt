package com.budgetbuddy.frontend

import kotlin.test.Test
import kotlin.test.assertEquals

import com.budgetbuddy.frontend.i18n.Formats
import com.budgetbuddy.frontend.i18n.Language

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
}
