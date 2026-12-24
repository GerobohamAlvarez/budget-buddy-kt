package com.budgetbuddy.investments.application.handler

import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

import com.budgetbuddy.investments.application.port.InvestmentsView
import com.budgetbuddy.investments.application.query.FundPosition
import com.budgetbuddy.investments.application.query.GetPortfolioHistoryQuery
import com.budgetbuddy.investments.application.query.GetPortfolioQuery
import com.budgetbuddy.investments.application.query.ListPricesQuery
import com.budgetbuddy.investments.application.query.PortfolioMonth
import com.budgetbuddy.investments.application.query.PriceStatus
import com.budgetbuddy.investments.application.query.ReviewPricesQuery
import com.budgetbuddy.investments.application.query.ReviewedPrice
import com.budgetbuddy.investments.domain.entity.FundOrder
import com.budgetbuddy.investments.domain.policy.Position
import com.budgetbuddy.investments.domain.policy.valueMinor
import com.budgetbuddy.investments.events.DatedPrice
import com.budgetbuddy.sharedkernel.application.QueryHandler

/** The aggregate never records orders that do not add up. */
private fun List<FundOrder>.position() = checkNotNull(Position.of(this)) { "More units were sold than bought" }

/**
 * The orders that had moved money by [day], as the balance of the account does. If a sale was paid before its purchase
 * was charged, those executed by then.
 */
private fun List<FundOrder>.settledBy(day: LocalDate): Position =
    Position.of(filter { it.details.date <= day }) ?: filter { it.taxDate <= day }.position()

class GetPortfolioHandler(
    private val view: InvestmentsView,
) : QueryHandler<GetPortfolioQuery, List<FundPosition>> {
    override val queryType = GetPortfolioQuery::class

    override suspend fun handle(query: GetPortfolioQuery): List<FundPosition> {
        val orders = view.orders(query.userId)
        val prices = view.prices(query.userId)
        return view.funds(query.userId).map { fund ->
            val own = orders[fund.fundId].orEmpty()
            FundPosition(
                fund,
                own.reversed().sortedByDescending { it.details.date },
                own.position(),
                prices[fund.fundId]?.lastOrNull(),
            )
        }
    }
}

class ListPricesHandler(
    private val view: InvestmentsView,
) : QueryHandler<ListPricesQuery, List<DatedPrice>> {
    override val queryType = ListPricesQuery::class

    override suspend fun handle(query: ListPricesQuery) = view.prices(query.userId)[query.fundId].orEmpty().reversed()
}

class ReviewPricesHandler(
    private val view: InvestmentsView,
) : QueryHandler<ReviewPricesQuery, List<ReviewedPrice>> {
    override val queryType = ReviewPricesQuery::class

    override suspend fun handle(query: ReviewPricesQuery): List<ReviewedPrice> {
        val known =
            view.prices(query.userId).mapValuesTo(mutableMapOf()) { (_, prices) ->
                prices.associateTo(mutableMapOf()) { it.date to it.price }
            }
        return query.prices.map { (fundId, price) ->
            val previous = known.getOrPut(fundId) { mutableMapOf() }.put(price.date, price.price)
            when {
                previous == null -> ReviewedPrice(PriceStatus.NEW)
                previous.value.compareTo(price.price.value) == 0 -> ReviewedPrice(PriceStatus.REPEATED)
                else -> ReviewedPrice(PriceStatus.CHANGED, previous)
            }
        }
    }
}

class GetPortfolioHistoryHandler(
    private val view: InvestmentsView,
    private val clock: Clock,
) : QueryHandler<GetPortfolioHistoryQuery, List<PortfolioMonth>> {
    override val queryType = GetPortfolioHistoryQuery::class

    override suspend fun handle(query: GetPortfolioHistoryQuery): List<PortfolioMonth> {
        val today = LocalDate.now(clock)
        val orders = view.orders(query.userId)
        val prices = view.prices(query.userId)
        return generateSequence(query.from) { it.plusMonths(1) }
            .takeWhile { it <= minOf(query.until, YearMonth.from(today)) }
            .map { month ->
                val day = minOf(month.atEndOfMonth(), today)
                val funds =
                    orders.map { (fundId, all) ->
                        val position = all.settledBy(day)
                        val price = prices[fundId]?.lastOrNull { it.date <= day }?.price
                        position to (price?.valueMinor(position.units) ?: position.costMinor)
                    }
                PortfolioMonth(
                    month,
                    day,
                    funds.sumOf { it.second },
                    funds.sumOf { it.first.costMinor },
                    funds.sumOf { it.first.realizedMinor },
                )
            }.toList()
    }
}
