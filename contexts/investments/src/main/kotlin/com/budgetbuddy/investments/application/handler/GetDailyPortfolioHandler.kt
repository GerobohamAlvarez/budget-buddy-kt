package com.budgetbuddy.investments.application.handler

import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

import com.budgetbuddy.investments.application.port.InvestmentsView
import com.budgetbuddy.investments.application.query.GetDailyPortfolioQuery
import com.budgetbuddy.investments.application.query.PortfolioDay
import com.budgetbuddy.sharedkernel.application.QueryHandler

/** Handles [GetDailyPortfolioQuery]. */
class GetDailyPortfolioHandler(
    private val view: InvestmentsView,
    private val clock: Clock,
) : QueryHandler<GetDailyPortfolioQuery, List<PortfolioDay>> {
    override val queryType = GetDailyPortfolioQuery::class

    override suspend fun handle(query: GetDailyPortfolioQuery): List<PortfolioDay> {
        val today = LocalDate.now(clock)
        val orders = view.fundOrders(query.userId)
        val first = orders.values.flatten().minOfOrNull { it.details.date } ?: return emptyList()
        val prices = view.prices(query.userId)
        val from = YearMonth.from(first).atDay(1)
        return generateSequence(from) { it.plusDays(1) }
            .takeWhile { it <= today }
            .map { day ->
                val funds = orders.map { (fundId, all) -> all.valuedOn(day, prices[fundId].orEmpty()) }
                PortfolioDay(
                    day,
                    funds.sumOf { it.second },
                    funds.sumOf { it.first.costMinor },
                    funds.sumOf { it.first.realizedMinor },
                )
            }.toList()
    }
}
