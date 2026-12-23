package com.budgetbuddy.sharedkernel.domain

import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

import org.junit.jupiter.api.Test

class MoneyTest {
    private fun eur(amountMinor: Long) = Money(amountMinor, Currency.EUR)

    @Test
    fun `adds, subtracts and negates`() {
        assertEquals(eur(350), eur(100) + eur(250))
        assertEquals(eur(-150), eur(100) - eur(250))
        assertEquals(eur(-100), -eur(100))
        assertTrue(eur(100) < eur(250))
    }

    @Test
    fun `does not combine currencies`() {
        val usd = Money(100, Currency.USD)
        assertFailsWith<IllegalArgumentException> { eur(100) + usd }
        assertFailsWith<IllegalArgumentException> { eur(100) - usd }
        assertFailsWith<IllegalArgumentException> { eur(100) < usd }
        assertNotEquals(eur(100), usd)
    }

    @Test
    fun `requires a positive amount where asked`() {
        assertEquals(eur(1), eur(1).requirePositive())
        assertFailsWith<IllegalArgumentException> { eur(0).requirePositive() }
        assertFailsWith<IllegalArgumentException> { eur(-1).requirePositive() }
    }

    @Test
    fun `overflow fails instead of wrapping`() {
        assertFailsWith<ArithmeticException> { eur(Long.MAX_VALUE) + eur(1) }
    }

    @Test
    fun `user ids are compared by value`() {
        assertEquals(UserId("a"), UserId("a"))
        assertNotEquals(UserId(), UserId())
        assertFailsWith<IllegalArgumentException> { UserId(" ") }
    }
}
