package com.budgetbuddy.investments.domain.policy

import kotlin.test.assertEquals
import kotlin.test.assertNull

import org.junit.jupiter.api.Test

class IsinTest {
    @Test
    fun `accepts an ISIN with its check digit, however it is typed`() {
        listOf("IE000ZYRH0Q7", "US0378331005", "IE00B4L5Y983").forEach { assertEquals(it, Isin.valid(it)) }
        assertEquals("US0378331005", Isin.valid(" us 0378 331005 "))
    }

    @Test
    fun `rejects another check digit, length or shape`() {
        listOf("US0378331006", "US037833100", "US03783310055", "120378331005", "", "ñE000ZYRH0Q7").forEach {
            assertNull(Isin.valid(it), it)
        }
    }
}
