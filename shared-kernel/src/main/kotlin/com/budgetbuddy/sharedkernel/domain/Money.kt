package com.budgetbuddy.sharedkernel.domain

/**
 * An amount in the minor unit of its [currency] (cents), so sums are exact. It can be negative, as an
 * account balance; use [requirePositive] where only an amount above zero makes sense.
 */
data class Money(
    val amountMinor: Long,
    val currency: Currency,
) : ValueObject,
    Comparable<Money> {
    val isPositive: Boolean get() = amountMinor > 0

    val isNegative: Boolean get() = amountMinor < 0

    operator fun plus(other: Money): Money {
        requireSameCurrency(other)
        return Money(Math.addExact(amountMinor, other.amountMinor), currency)
    }

    operator fun minus(other: Money): Money {
        requireSameCurrency(other)
        return Money(Math.subtractExact(amountMinor, other.amountMinor), currency)
    }

    operator fun unaryMinus(): Money = Money(Math.negateExact(amountMinor), currency)

    override fun compareTo(other: Money): Int {
        requireSameCurrency(other)
        return amountMinor.compareTo(other.amountMinor)
    }

    /** This amount, or an [IllegalArgumentException] if it is not above zero. */
    fun requirePositive(): Money {
        require(isPositive) { "Amount must be positive but was $amountMinor" }
        return this
    }

    private fun requireSameCurrency(other: Money) {
        require(currency == other.currency) { "Cannot combine $currency with ${other.currency}" }
    }

    companion object {
        fun zero(currency: Currency): Money = Money(0, currency)
    }
}
