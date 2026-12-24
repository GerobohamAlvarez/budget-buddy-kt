package com.budgetbuddy.investments.events

import java.math.BigDecimal

import com.budgetbuddy.sharedkernel.domain.ValueObject

/** Units of a fund, with all their decimals. */
data class Units(
    val value: BigDecimal,
) : ValueObject
