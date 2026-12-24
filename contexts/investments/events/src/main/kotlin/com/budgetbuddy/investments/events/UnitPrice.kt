package com.budgetbuddy.investments.events

import java.math.BigDecimal

import com.budgetbuddy.sharedkernel.domain.ValueObject

/** Euros of one unit of a fund (its NAV), with all their decimals. */
data class UnitPrice(
    val value: BigDecimal,
) : ValueObject
