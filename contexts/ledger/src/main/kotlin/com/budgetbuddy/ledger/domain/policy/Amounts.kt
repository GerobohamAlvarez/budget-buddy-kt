package com.budgetbuddy.ledger.domain.policy

import com.budgetbuddy.sharedkernel.domain.Money

/** Limit of a single amount, so that adding them up can never overflow. */
object Amounts {
    const val MAX_MINOR = 100_000_000_000_00L

    fun isWithinLimits(amount: Money): Boolean = amount.amountMinor in -MAX_MINOR..MAX_MINOR

    /** Above zero and within the limits, as every movement needs. */
    fun isValidAmount(amount: Money): Boolean = amount.amountMinor in 1..MAX_MINOR
}
