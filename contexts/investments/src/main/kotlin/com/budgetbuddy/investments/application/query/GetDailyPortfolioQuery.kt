package com.budgetbuddy.investments.application.query

import java.time.LocalDate

import com.budgetbuddy.sharedkernel.domain.UserId

/**
 * Each day until today, from the start of the month of the first order; empty without orders. A day without a price, like a Sunday, has the last one known.
 */
data class GetDailyPortfolioQuery(
    val userId: UserId,
) : InvestmentsQuery<List<PortfolioDay>>

/** All the funds at the end of [day]. A fund without prices yet is worth what it cost. [realizedMinor] is what every sale until then gained. */
data class PortfolioDay(
    val day: LocalDate,
    val valueMinor: Long,
    val costMinor: Long,
    val realizedMinor: Long,
)
